package com.food.expiring.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.food.expiring.dto.OrderRequest;
import com.food.expiring.dto.PayBatchRequest;
import com.food.expiring.dto.Result;
import com.food.expiring.entity.*;
import com.food.expiring.mapper.*;
import com.food.expiring.util.ImageJsonUtil;
import com.food.expiring.service.WebSocketService;
import com.food.expiring.service.SkuService;
import com.food.expiring.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/orders")

public class OrderController {

    private final OrdersMapper ordersMapper;
    private final OrderItemsMapper orderItemsMapper;
    private final CartItemsMapper cartItemsMapper;
    private final ProductsMapper productsMapper;
    private final UsersMapper usersMapper;
    private final OrderReturnsMapper orderReturnsMapper;
    private final MerchantsMapper merchantsMapper;
    private final MessagesMapper messagesMapper;
    private final UserAddressesMapper addressMapper;
    private final SkuService skuService;

    @Autowired
    private WebSocketService webSocketService;
    private final NotificationService notificationService;

    public OrderController(OrdersMapper ordersMapper, OrderItemsMapper orderItemsMapper,
                        CartItemsMapper cartItemsMapper, ProductsMapper productsMapper,
                        UsersMapper usersMapper, OrderReturnsMapper orderReturnsMapper,
                        MerchantsMapper merchantsMapper,
                        MessagesMapper messagesMapper,
                        UserAddressesMapper addressMapper,
                        SkuService skuService,
                        NotificationService notificationService) {
        this.ordersMapper = ordersMapper;
        this.orderItemsMapper = orderItemsMapper;
        this.cartItemsMapper = cartItemsMapper;
        this.productsMapper = productsMapper;
        this.usersMapper = usersMapper;
        this.orderReturnsMapper = orderReturnsMapper;
        this.merchantsMapper = merchantsMapper;
        this.messagesMapper = messagesMapper;
        this.addressMapper = addressMapper;
        this.skuService = skuService;
        this.notificationService = notificationService;
    }

    // 根据商家ID获取用户ID
    private Long getUserIdByMerchantId(Long merchantId) {
        if (merchantId == null) return null;
        Merchants merchant = merchantsMapper.selectById(merchantId);
        return merchant != null ? merchant.getUserId() : null;
    }

    @PostMapping
    public Result<Map<String, Object>> create(@RequestBody OrderRequest request, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();
        System.out.println("=== DEBUG create order, remark: " + request.getRemark() + " ===");

        if (request.getItems() == null || request.getItems().isEmpty()) {
            return Result.error("购物车为空");
        }

        // 如果没有提供地址，自动获取默认地址
        if ((request.getShippingAddress() == null || request.getShippingAddress().isEmpty())
                && (request.getContactPhone() == null || request.getContactPhone().isEmpty())) {
            try {
                UserAddresses defaultAddr = addressMapper.selectOne(
                        new QueryWrapper<UserAddresses>()
                                .eq("user_id", userId)
                                .eq("is_default", 1)
                );
                if (defaultAddr == null) {
                    List<UserAddresses> addresses = addressMapper.selectList(
                            new QueryWrapper<UserAddresses>().eq("user_id", userId).orderByDesc("created_at").last("LIMIT 1")
                    );
                    if (!addresses.isEmpty()) {
                        defaultAddr = addresses.get(0);
                    }
                }
                if (defaultAddr != null) {
                    String fullAddress = "";
                    String province = defaultAddr.getProvince() != null ? defaultAddr.getProvince() : "";
                    String city = defaultAddr.getCity() != null ? defaultAddr.getCity() : "";
                    String district = defaultAddr.getDistrict() != null ? defaultAddr.getDistrict() : "";
                    String detail = defaultAddr.getAddress() != null ? defaultAddr.getAddress() : "";
                    // 如果详细地址已经以省或省市开头，说明用户填的就是完整地址，直接用
                    if (detail.startsWith(province) && detail.startsWith(city) && !city.isEmpty()) {
                        fullAddress = detail;
                    } else if (detail.startsWith(province) && !province.isEmpty()) {
                        fullAddress = detail;
                    } else if (province.equals(city)) {
                        // 直辖市等情况：省和市相同，不重复拼接
                        fullAddress = province + district + detail;
                    } else {
                        fullAddress = province + city + district + detail;
                    }
                    request.setShippingAddress(fullAddress);
                    request.setContactName(defaultAddr.getReceiverName());
                    request.setContactPhone(defaultAddr.getPhone());
                } else {
                    return Result.error("请先设置收货地址");
                }
            } catch (Exception e) {
                return Result.error("请先设置收货地址");
            }
        }

        // 第一步：按商家分组，同时进行库存校验和扣减
        Map<Long, List<OrderRequest.CartItemRequest>> itemsByMerchant = new LinkedHashMap<>();

        for (OrderRequest.CartItemRequest itemReq : request.getItems()) {
            Products product = productsMapper.selectById(itemReq.getProductId());
            if (product == null) {
                return Result.error("商品不存在: " + itemReq.getProductId());
            }
            if ("off_sale".equals(product.getStatus())) {
                return Result.error("提交失败，该商品已下架: " + product.getName());
            }

            Long merchantId = product.getMerchantId();
            if (merchantId == null) {
                return Result.error("商品未关联商家: " + product.getName());
            }

            // 库存扣减
            BigDecimal itemPrice = product.getCurrentPrice();
            if (itemReq.getSkuId() != null) {
                ProductSkus sku = skuService.getSkuById(itemReq.getSkuId());
                if (sku == null) {
                    return Result.error("规格不存在: " + itemReq.getSkuId());
                }
                if (!Boolean.TRUE.equals(sku.getOnSale())) {
                    return Result.error("该规格已下架: " + product.getName());
                }
                if (sku.getStock() < itemReq.getQuantity()) {
                    return Result.error("商品库存不足: " + product.getName() + " (" + sku.getSpec() + " " + sku.getManufacturer() + ")");
                }
                itemPrice = sku.getCurrentPrice();
                skuService.stockOut(itemReq.getSkuId(), itemReq.getQuantity());
            } else {
                if (product.getStock() < itemReq.getQuantity()) {
                    return Result.error("商品库存不足: " + product.getName());
                }
                product.setStock(product.getStock() - itemReq.getQuantity());
                productsMapper.updateById(product);
            }

            // 按商家分组
            itemsByMerchant.computeIfAbsent(merchantId, k -> new ArrayList<>()).add(itemReq);
        }

        // 第二步：生成支付流水号（主订单号）
        String userIdSuffix = String.format("%04d", userId % 10000);
        String dateStr = new SimpleDateFormat("yyyyMMdd").format(new Date());
        String paymentNo = dateStr + userIdSuffix;

        // 单商家：不拆分，直接创建统一订单
        if (itemsByMerchant.size() == 1) {
            Map.Entry<Long, List<OrderRequest.CartItemRequest>> entry = itemsByMerchant.entrySet().iterator().next();
            Long merchantId = entry.getKey();
            List<OrderRequest.CartItemRequest> merchantItems = entry.getValue();

            BigDecimal orderTotal = BigDecimal.ZERO;
            int itemCount = 0;
            List<OrderItems> orderItems = new ArrayList<>();

            for (OrderRequest.CartItemRequest itemReq : merchantItems) {
                Products product = productsMapper.selectById(itemReq.getProductId());
                BigDecimal itemPrice = product.getCurrentPrice();
                if (itemReq.getSkuId() != null) {
                    ProductSkus sku = skuService.getSkuById(itemReq.getSkuId());
                    if (sku != null) itemPrice = sku.getCurrentPrice();
                }
                BigDecimal itemTotal = itemPrice.multiply(new BigDecimal(itemReq.getQuantity()));
                orderTotal = orderTotal.add(itemTotal);
                itemCount += itemReq.getQuantity();

                OrderItems orderItem = new OrderItems();
                orderItem.setProductId(product.getId());
                orderItem.setProductName(product.getName());
                orderItem.setPrice(itemPrice);
                orderItem.setQuantity(itemReq.getQuantity());
                orderItem.setRemark(itemReq.getRemark());
                if (itemReq.getSkuId() != null) {
                    orderItem.setSkuId(itemReq.getSkuId());
                    orderItem.setSpec(itemReq.getSpec());
                    orderItem.setManufacturer(itemReq.getManufacturer());
                }
                orderItems.add(orderItem);
            }

            Orders order = new Orders();
            order.setUserId(userId);
            order.setMerchantId(merchantId);
            order.setOrderNo(paymentNo);
            order.setPaymentNo(paymentNo);
            order.setTotalAmount(orderTotal);
            order.setStatus("pending_payment");
            order.setShippingAddress(request.getShippingAddress());
            order.setContactName(request.getContactName());
            order.setContactPhone(request.getContactPhone());
            order.setRemark(request.getRemark());
            order.setPaymentMethod(request.getPaymentMethod());
            order.setCreatedAt(LocalDateTime.now());
            order.setUpdatedAt(LocalDateTime.now());
            ordersMapper.insert(order);
            order.setOrderNo(dateStr + userIdSuffix + String.format("%04d", order.getId()));
            ordersMapper.updateById(order);

            for (OrderItems item : orderItems) {
                item.setOrderId(order.getId());
                orderItemsMapper.insert(item);
            }

            // 返回结果
            Merchants merchant = merchantsMapper.selectById(merchantId);
            String merchantName = merchant != null ? merchant.getShopName() : "未知商家";

            Map<String, Object> result = new HashMap<>();
            result.put("parentOrderId", null);
            result.put("paymentNo", paymentNo);
            result.put("totalAmount", orderTotal);
            result.put("subOrders", List.of(Map.of(
                    "subOrderId", order.getId(),
                    "subOrderNo", order.getOrderNo(),
                    "merchantId", merchantId,
                    "merchantName", merchantName,
                    "totalAmount", orderTotal,
                    "itemCount", itemCount
            )));
            result.put("merchantCount", 1);

            System.out.println("=== DEBUG: created single unified order " + order.getId() + " for 1 merchant ===");

            return Result.success(result);
        }

        // 多商家：直接为每个商家创建独立订单，共享 paymentNo
        List<Map<String, Object>> subOrders = new ArrayList<>();
        BigDecimal grandTotalAmount = BigDecimal.ZERO;

        for (Map.Entry<Long, List<OrderRequest.CartItemRequest>> entry : itemsByMerchant.entrySet()) {
            Long merchantId = entry.getKey();
            List<OrderRequest.CartItemRequest> merchantItems = entry.getValue();

            // 计算该商家商品小计
            BigDecimal subTotalAmount = BigDecimal.ZERO;
            int merchantItemCount = 0;
            List<OrderItems> orderItems = new ArrayList<>();

            for (OrderRequest.CartItemRequest itemReq : merchantItems) {
                Products product = productsMapper.selectById(itemReq.getProductId());
                BigDecimal itemPrice = product.getCurrentPrice();
                if (itemReq.getSkuId() != null) {
                    ProductSkus sku = skuService.getSkuById(itemReq.getSkuId());
                    if (sku != null) {
                        itemPrice = sku.getCurrentPrice();
                    }
                }
                BigDecimal itemTotal = itemPrice.multiply(new BigDecimal(itemReq.getQuantity()));
                subTotalAmount = subTotalAmount.add(itemTotal);
                merchantItemCount += itemReq.getQuantity();

                OrderItems orderItem = new OrderItems();
                orderItem.setProductId(product.getId());
                orderItem.setProductName(product.getName());
                orderItem.setPrice(itemPrice);
                orderItem.setQuantity(itemReq.getQuantity());
                orderItem.setRemark(itemReq.getRemark());
                if (itemReq.getSkuId() != null) {
                    orderItem.setSkuId(itemReq.getSkuId());
                    orderItem.setSpec(itemReq.getSpec());
                    orderItem.setManufacturer(itemReq.getManufacturer());
                }
                orderItems.add(orderItem);
            }

            // 订单总金额
            BigDecimal orderTotal = subTotalAmount;
            grandTotalAmount = grandTotalAmount.add(orderTotal);

            // 创建订单
            Orders order = new Orders();
            order.setUserId(userId);
            order.setMerchantId(merchantId);
            order.setPaymentNo(paymentNo);
            order.setOrderNo(paymentNo);
            order.setTotalAmount(orderTotal);
            order.setStatus("pending_payment");
            order.setShippingAddress(request.getShippingAddress());
            order.setContactName(request.getContactName());
            order.setContactPhone(request.getContactPhone());
            order.setRemark(request.getRemark());
            order.setPaymentMethod(request.getPaymentMethod());
            order.setCreatedAt(LocalDateTime.now());
            order.setUpdatedAt(LocalDateTime.now());
            ordersMapper.insert(order);
            // 用数据库自增ID更新订单号：日期+用户ID后4位+商家ID+ID后4位
            order.setOrderNo(dateStr + userIdSuffix + merchantId + String.format("%04d", order.getId()));
            ordersMapper.updateById(order);

            // 保存订单明细
            for (OrderItems item : orderItems) {
                item.setOrderId(order.getId());
                orderItemsMapper.insert(item);
            }

            // 获取商家信息用于返回
            Merchants merchant = merchantsMapper.selectById(merchantId);
            String merchantName = merchant != null ? merchant.getShopName() : "未知商家";

            subOrders.add(Map.of(
                    "subOrderId", order.getId(),
                    "subOrderNo", order.getOrderNo(),
                    "merchantId", merchantId,
                    "merchantName", merchantName,
                    "totalAmount", orderTotal,
                    "itemCount", merchantItemCount
            ));
        }

        // 返回结果
        Map<String, Object> result = new HashMap<>();
        result.put("parentOrderId", null);
        result.put("paymentNo", paymentNo);
        result.put("totalAmount", grandTotalAmount);
        result.put("subOrders", subOrders);
        result.put("merchantCount", itemsByMerchant.size());

        System.out.println("=== DEBUG: created " + subOrders.size() + " orders for " + itemsByMerchant.size() + " merchants, paymentNo=" + paymentNo + " ===");

        return Result.success(result);
    }

    // 计算商家运费
    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            Authentication auth
    ) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();
        System.out.println("=== DEBUG list orders, userId: " + userId + ", status: " + status + " ===");

        QueryWrapper<Orders> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);

        if (status != null && !status.isEmpty()) {
            // 退款/售后标签：查询所有有退款/退货申请的订单
            if ("refund".equals(status)) {
                // 获取有退款/退货记录的订单ID列表
                QueryWrapper<OrderReturns> returnWrapper = new QueryWrapper<>();
                List<OrderReturns> allReturns = orderReturnsMapper.selectList(returnWrapper);
                List<Long> orderIdsWithReturn = new ArrayList<>();
                for (OrderReturns ret : allReturns) {
                    Orders ord = ordersMapper.selectById(ret.getOrderId());
                    if (ord != null && ord.getUserId() != null && ord.getUserId().equals(userId)) {
                        orderIdsWithReturn.add(ret.getOrderId());
                    }
                }
                orderIdsWithReturn = orderIdsWithReturn.stream().distinct().collect(Collectors.toList());

                if (!orderIdsWithReturn.isEmpty()) {
                    wrapper.in("id", orderIdsWithReturn);
                } else {
                    wrapper.eq("id", -1L);
                }
            } else {
                wrapper.eq("status", status);
            }
        }
        wrapper.orderByDesc("created_at");

        // 查询总记录数（使用完整的查询条件）
        Long totalCount = ordersMapper.selectCount(wrapper);
        System.out.println("=== Total orders for user " + userId + " with current filters: " + totalCount + " ===");

        // 使用分页
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Orders> pageResult =
                ordersMapper.selectPage(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, pageSize), wrapper);
        List<Orders> orders = pageResult.getRecords();

        List<Map<String, Object>> result = new ArrayList<>();
        for (Orders order : orders) {
            // 获取退款状态
            String refundStatus = null;
            String refundType = null;  // 退款类型：refund-仅退款，return-退货退款
            String refundRemark = null;
            String refundShippingNo = null;
            String refundShippingCompany = null;
            Long refundId = null;
            try {
                QueryWrapper<OrderReturns> refundWrapper = new QueryWrapper<>();
                refundWrapper.eq("order_id", order.getId());
                OrderReturns orderReturn = orderReturnsMapper.selectOne(refundWrapper);
                if (orderReturn != null) {
                    refundStatus = orderReturn.getStatus();
                    // 添加null检查，避免空指针
                    if (orderReturn.getType() != null) {
                        refundType = orderReturn.getType();
                    }
                    refundRemark = orderReturn.getRemark();
                    refundShippingNo = orderReturn.getShippingNo();
                    refundShippingCompany = orderReturn.getShippingCompany();
                    refundId = orderReturn.getId();
                }
            } catch (Exception e) {
                // 忽略查询错误
                e.printStackTrace();
            }

            // 将订单和额外状态字段放到一个Map中（只复制存在的字段）
            Map<String, Object> orderMap = new HashMap<>();
            orderMap.put("id", order.getId());
            orderMap.put("orderNo", order.getOrderNo());
            orderMap.put("userId", order.getUserId());
            orderMap.put("merchantId", order.getMerchantId());
            orderMap.put("totalAmount", order.getTotalAmount());
            orderMap.put("paymentMethod", order.getPaymentMethod());
            orderMap.put("status", order.getStatus());
            orderMap.put("shippingAddress", order.getShippingAddress());
            orderMap.put("contactPhone", order.getContactPhone());
            orderMap.put("contactName", order.getContactName());
            orderMap.put("shippingNo", order.getShippingNo());
            orderMap.put("expressCompany", order.getExpressCompany());
            orderMap.put("paidAt", order.getPaidAt());
            orderMap.put("shippedAt", order.getShippedAt());
            orderMap.put("receivedAt", order.getReceivedAt());
            orderMap.put("createdAt", order.getCreatedAt());
            orderMap.put("updatedAt", order.getUpdatedAt());
            orderMap.put("refundStatus", refundStatus);
            orderMap.put("refundType", refundType);  // 退款类型
            orderMap.put("refundRemark", refundRemark);
            orderMap.put("refundShippingNo", refundShippingNo);
            orderMap.put("refundShippingCompany", refundShippingCompany);
            orderMap.put("refundId", refundId);

            // 添加商家退货收货信息
            if (order.getMerchantId() != null) {
                Merchants merchant = merchantsMapper.selectById(order.getMerchantId());
                if (merchant != null) {
                    orderMap.put("returnName", merchant.getReturnName());
                    orderMap.put("returnPhone", merchant.getReturnPhone());
                    orderMap.put("returnAddress", merchant.getReturnAddress());
                }
            }

            Map<String, Object> map = new HashMap<>();
            map.put("order", orderMap);

            // 获取订单明细
            List<OrderItems> items = orderItemsMapper.selectList(
                    new QueryWrapper<OrderItems>().eq("order_id", order.getId())
            );

            // 为每个订单项添加商品图片
            for (OrderItems item : items) {
                Products p = productsMapper.selectById(item.getProductId());
                List<Map<String, Object>> images = ImageJsonUtil.parseImages(p != null ? p.getImages() : null);
                item.setRemark(images.isEmpty() ? null : (String) images.get(0).get("imageUrl"));
            }

            // 手动构建带图片的items列表
            List<Map<String, Object>> itemsWithImages = new ArrayList<>();
            for (OrderItems item : items) {
                Map<String, Object> itemMap = new HashMap<>();
                itemMap.put("id", item.getId());
                itemMap.put("orderId", item.getOrderId());
                itemMap.put("productId", item.getProductId());
                itemMap.put("productName", item.getProductName());
                itemMap.put("price", item.getPrice());
                itemMap.put("quantity", item.getQuantity());
                itemMap.put("spec", item.getSpec());
                itemMap.put("manufacturer", item.getManufacturer());
                itemMap.put("remark", item.getRemark());
                // 添加商品图片和临期信息
                if (item.getProductId() != null) {
                    Products product = productsMapper.selectById(item.getProductId());
                    if (product != null) {
                        List<Map<String, Object>> images = ImageJsonUtil.parseImages(product.getImages());
                        if (!images.isEmpty()) {
                            itemMap.put("image", (String) images.get(0).get("imageUrl"));
                        }
                        itemMap.put("remainingDays", product.getRemainingDays());
                        itemMap.put("expiryDate", product.getExpiryDate());
                    }
                }
                itemsWithImages.add(itemMap);
            }
            map.put("items", itemsWithImages);

            // 获取用户信息
            Users user = usersMapper.selectById(order.getUserId());
            map.put("username", user != null ? user.getUsername() : null);

            result.add(map);
        }

        // 返回分页数据
        Map<String, Object> response = new HashMap<>();
        response.put("list", result);
        response.put("total", pageResult.getTotal());
        response.put("page", page);
        response.put("pageSize", pageSize);

        return Result.success(response);
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> getById(@PathVariable Long id) {
        Orders order = ordersMapper.selectById(id);
        if (order == null) {
            return Result.error("订单不存在");
        }

        // 获取退款状态
        QueryWrapper<OrderReturns> refundWrapper = new QueryWrapper<>();
        refundWrapper.eq("order_id", id);
        OrderReturns orderReturn = orderReturnsMapper.selectOne(refundWrapper);

        // 构建订单Map，包含所有字段
        Map<String, Object> orderMap = new HashMap<>();
        orderMap.put("id", order.getId());
        orderMap.put("orderNo", order.getOrderNo());
        orderMap.put("userId", order.getUserId());
        orderMap.put("merchantId", order.getMerchantId());
        orderMap.put("totalAmount", order.getTotalAmount());
        orderMap.put("paymentMethod", order.getPaymentMethod());
        orderMap.put("status", order.getStatus());
        orderMap.put("shippingAddress", order.getShippingAddress());
        orderMap.put("contactPhone", order.getContactPhone());
        orderMap.put("contactName", order.getContactName());
        orderMap.put("shippingNo", order.getShippingNo());
        orderMap.put("expressCompany", order.getExpressCompany());
        orderMap.put("paidAt", order.getPaidAt());
        orderMap.put("shippedAt", order.getShippedAt());
        orderMap.put("receivedAt", order.getReceivedAt());
        orderMap.put("createdAt", order.getCreatedAt());
        orderMap.put("updatedAt", order.getUpdatedAt());
        orderMap.put("refundStatus", orderReturn != null ? orderReturn.getStatus() : null);
        orderMap.put("refundType", orderReturn != null ? orderReturn.getType() : null);  // 退款类型
        orderMap.put("refundRemark", orderReturn != null ? orderReturn.getRemark() : null);
        // 添加商家信息到订单Map
        if (order.getMerchantId() != null) {
            Merchants merchant = merchantsMapper.selectById(order.getMerchantId());
            if (merchant != null) {
                orderMap.put("merchantName", merchant.getShopName());
                orderMap.put("merchantPhone", merchant.getPhone());
                orderMap.put("merchantAddress", merchant.getAddress());
                orderMap.put("merchantLogo", merchant.getShopLogo());
                // 添加商家退货收货信息
                orderMap.put("returnName", merchant.getReturnName());
                orderMap.put("returnPhone", merchant.getReturnPhone());
                orderMap.put("returnAddress", merchant.getReturnAddress());
            }
        }

        // 构建时间线数据
        List<Map<String, Object>> timeline = new ArrayList<>();

        // 1. 创建订单（下单时间）
        Map<String, Object> step1 = new HashMap<>();
        step1.put("status", "pending_payment");
        step1.put("time", order.getCreatedAt());
        step1.put("desc", "订单已创建");
        step1.put("completed", true);
        step1.put("type", "normal");
        timeline.add(step1);

        // 已取消订单时间线
        if ("cancelled".equals(order.getStatus())) {
            Map<String, Object> cancelStep = new HashMap<>();
            cancelStep.put("status", "cancelled");
            cancelStep.put("time", order.getUpdatedAt());
            cancelStep.put("desc", "订单已取消");
            cancelStep.put("completed", true);
            cancelStep.put("type", "cancelled");
            timeline.add(cancelStep);
            orderMap.put("timelineType", "cancelled");
        }
        // 退款/退货订单时间线
        else if (orderReturn != null) {
            // 2. 支付成功
            if (order.getPaidAt() != null) {
                Map<String, Object> step2 = new HashMap<>();
                step2.put("status", "pending_shipment");
                step2.put("time", order.getPaidAt());
                step2.put("desc", "支付成功");
                step2.put("completed", true);
                step2.put("type", "normal");
                timeline.add(step2);
            }

            // 3. 已发货
            if (order.getShippedAt() != null) {
                Map<String, Object> step3 = new HashMap<>();
                step3.put("status", "shipped");
                step3.put("time", order.getShippedAt());
                step3.put("desc", "已发货");
                step3.put("completed", true);
                step3.put("type", "normal");
                timeline.add(step3);
            }

            // 4. 已确认收货
            if (order.getReceivedAt() != null) {
                Map<String, Object> step4 = new HashMap<>();
                step4.put("status", "completed");
                step4.put("time", order.getReceivedAt());
                step4.put("desc", "已确认收货");
                step4.put("completed", true);
                step4.put("type", "normal");
                timeline.add(step4);
            }

            // 5. 申请售后
            Map<String, Object> refundStep1 = new HashMap<>();
            refundStep1.put("status", "refund_apply");
            refundStep1.put("time", orderReturn.getCreatedAt());
            String refundTypeDesc = "return".equals(orderReturn.getType()) ? "申请退货退款" : "申请仅退款";
            refundStep1.put("desc", refundTypeDesc);
            refundStep1.put("completed", true);
            refundStep1.put("type", "refund");
            timeline.add(refundStep1);

            // 6. 商家审核
            Map<String, Object> refundStep2 = new HashMap<>();
            refundStep2.put("status", "refund_review");
            refundStep2.put("time", orderReturn.getUpdatedAt());
            if ("approved".equals(orderReturn.getStatus()) || "returning".equals(orderReturn.getStatus())
                || "success".equals(orderReturn.getStatus()) || "completed".equals(orderReturn.getStatus()) || "refunded".equals(orderReturn.getStatus())) {
                refundStep2.put("completed", true);
            } else if ("rejected".equals(orderReturn.getStatus())) {
                refundStep2.put("completed", true);
            } else {
                refundStep2.put("completed", false);
            }
            if ("approved".equals(orderReturn.getStatus())) {
                refundStep2.put("desc", "商家审核通过，等待处理");
            } else if ("rejected".equals(orderReturn.getStatus())) {
                refundStep2.put("desc", "商家已拒绝退款申请");
            } else {
                refundStep2.put("desc", "商家审核中");
            }
            refundStep2.put("type", "refund");
            timeline.add(refundStep2);

            // 仅退款类型：approved → refunded/completed
            if ("refund".equals(orderReturn.getType())) {
                if ("approved".equals(orderReturn.getStatus()) || "returning".equals(orderReturn.getStatus())
                    || "success".equals(orderReturn.getStatus()) || "completed".equals(orderReturn.getStatus()) || "refunded".equals(orderReturn.getStatus())) {
                    Map<String, Object> refundStep3 = new HashMap<>();
                    refundStep3.put("status", "refund_success");
                    refundStep3.put("time", orderReturn.getUpdatedAt());
                    if ("success".equals(orderReturn.getStatus()) || "completed".equals(orderReturn.getStatus()) || "refunded".equals(orderReturn.getStatus())) {
                        refundStep3.put("desc", "退款成功，金额已退回");
                        refundStep3.put("completed", true);
                    } else {
                        refundStep3.put("desc", "退款处理中");
                        refundStep3.put("completed", false);
                    }
                    refundStep3.put("type", "refund");
                    timeline.add(refundStep3);
                }
            }
            // 退货退款类型：approved → returning → success/refunded
            else if ("return".equals(orderReturn.getType())) {
                // 填写物流
                if (orderReturn.getShippingNo() != null && !orderReturn.getShippingNo().isEmpty()) {
                    Map<String, Object> returnStep = new HashMap<>();
                    returnStep.put("status", "return_shipping");
                    returnStep.put("time", orderReturn.getUpdatedAt());
                    returnStep.put("desc", "已填写退货物流");
                    returnStep.put("completed", true);
                    returnStep.put("shippingNo", orderReturn.getShippingNo());
                    returnStep.put("shippingCompany", orderReturn.getShippingCompany());
                    returnStep.put("type", "refund");
                    timeline.add(returnStep);
                }
                // 退货完成 + 退款
                if ("success".equals(orderReturn.getStatus()) || "completed".equals(orderReturn.getStatus()) || "refunded".equals(orderReturn.getStatus())) {
                    Map<String, Object> returnStep = new HashMap<>();
                    returnStep.put("status", "return_success");
                    returnStep.put("time", orderReturn.getUpdatedAt());
                    returnStep.put("desc", "退货成功，退款处理中");
                    returnStep.put("completed", true);
                    returnStep.put("type", "refund");
                    timeline.add(returnStep);
                } else if ("returning".equals(orderReturn.getStatus())) {
                    Map<String, Object> returnStep = new HashMap<>();
                    returnStep.put("status", "return_shipping");
                    returnStep.put("time", orderReturn.getUpdatedAt());
                    returnStep.put("desc", "退货中，等待商家收货");
                    returnStep.put("completed", false);
                    returnStep.put("shippingNo", orderReturn.getShippingNo());
                    returnStep.put("shippingCompany", orderReturn.getShippingCompany());
                    returnStep.put("type", "refund");
                    timeline.add(returnStep);
                }
            }

            orderMap.put("timelineType", "refund");
        }
        // 正常订单时间线（无售后）
        else {
            // 2. 支付成功
            if (order.getPaidAt() != null) {
                Map<String, Object> step2 = new HashMap<>();
                step2.put("status", "pending_shipment");
                step2.put("time", order.getPaidAt());
                step2.put("desc", "支付成功");
                step2.put("completed", true);
                step2.put("type", "normal");
                timeline.add(step2);
            }

            // 3. 已发货
            if (order.getShippedAt() != null) {
                Map<String, Object> step3 = new HashMap<>();
                step3.put("status", "shipped");
                step3.put("time", order.getShippedAt());
                step3.put("desc", "已发货");
                step3.put("completed", true);
                step3.put("type", "normal");
                timeline.add(step3);
            }

            // 4. 已确认收货
            if (order.getReceivedAt() != null || "completed".equals(order.getStatus())) {
                Map<String, Object> step4 = new HashMap<>();
                step4.put("status", "completed");
                step4.put("time", order.getReceivedAt() != null ? order.getReceivedAt() : order.getUpdatedAt());
                step4.put("desc", "已确认收货");
                step4.put("completed", "completed".equals(order.getStatus()));
                step4.put("type", "normal");
                timeline.add(step4);
            }

            orderMap.put("timelineType", "normal");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("order", orderMap);
        result.put("timeline", timeline);

        List<OrderItems> items = orderItemsMapper.selectList(
                new QueryWrapper<OrderItems>().eq("order_id", id)
        );

        // 手动构建带图片的items列表
        List<Map<String, Object>> itemsWithImages = new ArrayList<>();
        for (OrderItems item : items) {
            Map<String, Object> itemMap = new HashMap<>();
            itemMap.put("id", item.getId());
            itemMap.put("orderId", item.getOrderId());
            itemMap.put("productId", item.getProductId());
            itemMap.put("productName", item.getProductName());
            itemMap.put("price", item.getPrice());
            itemMap.put("quantity", item.getQuantity());
            itemMap.put("spec", item.getSpec());
            itemMap.put("manufacturer", item.getManufacturer());
            itemMap.put("remark", item.getRemark());
            // 添加图片URL
            if (item.getProductId() != null) {
                Products p = productsMapper.selectById(item.getProductId());
                List<Map<String, Object>> images = ImageJsonUtil.parseImages(p != null ? p.getImages() : null);
                if (!images.isEmpty()) {
                    itemMap.put("image", (String) images.get(0).get("imageUrl"));
                }
            }
            // 添加商品临期信息
            if (item.getProductId() != null) {
                Products product = productsMapper.selectById(item.getProductId());
                if (product != null) {
                    itemMap.put("remainingDays", product.getRemainingDays());
                    itemMap.put("expiryDate", product.getExpiryDate());
                }
            }
            itemsWithImages.add(itemMap);
        }
        result.put("items", itemsWithImages);

        Users user = usersMapper.selectById(order.getUserId());
        result.put("username", user != null ? user.getUsername() : null);

        // 获取商家信息
        if (order.getMerchantId() != null) {
            Merchants merchant = merchantsMapper.selectById(order.getMerchantId());
            if (merchant != null) {
                result.put("merchantName", merchant.getShopName());
            }
        }

        return Result.success(result);
    }

    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        Orders order = ordersMapper.selectById(id);
        if (order == null) {
            return Result.error("订单不存在");
        }

        // 允许取消待付款和待发货状态的订单
        if (!"pending_payment".equals(order.getStatus()) && !"pending_shipment".equals(order.getStatus())) {
            return Result.error("订单状态不允许取消");
        }

        // 恢复库存并删除收藏记录
        List<OrderItems> items = orderItemsMapper.selectList(
                new QueryWrapper<OrderItems>().eq("order_id", id)
        );
        for (OrderItems item : items) {
            if (item.getSkuId() != null) {
                skuService.stockIn(item.getSkuId(), item.getQuantity());
            } else {
                Products product = productsMapper.selectById(item.getProductId());
                if (product != null) {
                    product.setStock(product.getStock() + item.getQuantity());
                    productsMapper.updateById(product);
                }
            }
        }

        order.setStatus("cancelled");
        order.setUpdatedAt(LocalDateTime.now());
        ordersMapper.updateById(order);

        // 发送消息通知顾客订单已取消
        try {
            Messages message = new Messages();
            message.setUserId(order.getUserId());
            message.setType("order_cancel");
            message.setCategory("order");
            message.setTitle("订单已取消");
            // 待付款状态订单未支付，无需退款
            if ("pending_payment".equals(order.getStatus())) {
                message.setContent("您的订单（单号：" + order.getOrderNo() + "）已取消。");
            } else {
                // 根据支付方式显示退款说明
                String paymentName = "微信支付";
                if ("alipay".equals(order.getPaymentMethod())) {
                    paymentName = "支付宝";
                } else if ("balance".equals(order.getPaymentMethod())) {
                    paymentName = "账户余额";
                }
                message.setContent("您的订单（单号：" + order.getOrderNo() + "）已取消，" + paymentName + "支付金额将原路退回。");
            }
            message.setRelatedId(order.getId());
            message.setIsRead("unread");
            messagesMapper.insert(message);

            // 发送 WebSocket 实时通知
            webSocketService.sendOrderNotification(order.getUserId(), "订单已取消", message.getContent(), order.getId());
        } catch (Exception e) {
            e.printStackTrace();
        }

        return Result.success();
    }

    // 取消单个子订单
    @PutMapping("/{id}/cancel-sub")
    public Result<Void> cancelSubOrder(@PathVariable Long id, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        Orders subOrder = ordersMapper.selectById(id);
        if (subOrder == null) {
            return Result.error("订单不存在");
        }

        // 只能取消待付款状态
        if (!"pending_payment".equals(subOrder.getStatus())) {
            return Result.error("订单状态不允许取消");
        }

        // 恢复该子订单的库存
        List<OrderItems> items = orderItemsMapper.selectList(
                new QueryWrapper<OrderItems>().eq("order_id", id)
        );
        for (OrderItems item : items) {
            if (item.getSkuId() != null) {
                skuService.stockIn(item.getSkuId(), item.getQuantity());
            } else {
                Products product = productsMapper.selectById(item.getProductId());
                if (product != null) {
                    product.setStock(product.getStock() + item.getQuantity());
                    productsMapper.updateById(product);
                }
            }
        }

        // 更新子订单状态为取消
        subOrder.setStatus("cancelled");
        subOrder.setUpdatedAt(LocalDateTime.now());
        ordersMapper.updateById(subOrder);

        // 发送消息通知顾客订单已取消
        try {
            Messages message = new Messages();
            message.setUserId(userId);
            message.setType("order_cancel");
            message.setCategory("order");
            message.setTitle("子订单已取消");
            message.setContent("您的子订单（单号：" + subOrder.getOrderNo() + "）已取消。");
            message.setRelatedId(subOrder.getId());
            message.setIsRead("unread");
            messagesMapper.insert(message);

            webSocketService.sendOrderNotification(userId, "子订单已取消", message.getContent(), subOrder.getId());
        } catch (Exception e) {
            e.printStackTrace();
        }

        return Result.success();
    }

    // 删除订单
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        Orders order = ordersMapper.selectById(id);
        if (order == null) {
            return Result.error("订单不存在");
        }

        // 只能删除自己的订单
        if (!order.getUserId().equals(userId)) {
            return Result.error("无权操作");
        }

        // 只有已取消或已完成订单可以删除
        if (!"cancelled".equals(order.getStatus()) && !"completed".equals(order.getStatus())) {
            return Result.error("只有已取消或已完成的订单可以删除");
        }

        // 先删除订单明细
        orderItemsMapper.delete(new QueryWrapper<OrderItems>().eq("order_id", id));

        // 再删除订单
        ordersMapper.deleteById(id);

        return Result.success();
    }

    @PutMapping("/{id}/ship")
    public Result<Void> ship(@PathVariable Long id,
                              @RequestParam(required = false) String shippingNo,
                              @RequestParam(required = false) String expressCompany) {
        Orders order = ordersMapper.selectById(id);
        if (order == null) {
            return Result.error("订单不存在");
        }

        // 如果没有提供快递单号，自动生成
        if (shippingNo == null || shippingNo.trim().isEmpty()) {
            // 获取订单商品信息
            List<OrderItems> items = orderItemsMapper.selectList(
                new QueryWrapper<OrderItems>().eq("order_id", order.getId())
            );
            if (items != null && !items.isEmpty()) {
                Long productId = items.get(0).getProductId();
                Long merchantId = order.getMerchantId();
                String dateStr = java.time.LocalDate.now().toString().replace("-", "");
                // 生成规则：商品ID + 日期 + 商家ID
                shippingNo = productId + dateStr + merchantId;
            } else {
                // 备用生成方式：订单ID + 时间戳
                shippingNo = "ORD" + order.getId() + System.currentTimeMillis();
            }
        }

        // 发货后状态变为"已发货"，记录发货时间
        // 使用 UpdateWrapper 直接指定值，避免 MyBatis-Plus 代理对象问题
        com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<Orders> shipWrapper = new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<>();
        shipWrapper.eq("id", order.getId());
        shipWrapper.set("status", "shipped");
        shipWrapper.set("shipping_no", shippingNo);
        shipWrapper.set("express_company", expressCompany);
        shipWrapper.set("shipped_at", LocalDateTime.now());
        ordersMapper.update(null, shipWrapper);

        // 发送消息通知顾客
        try {
            Messages message = new Messages();
            message.setUserId(order.getUserId());
            message.setType("announcement");
            message.setCategory("order");
            message.setTitle("订单已发货");
            message.setContent("您的订单（单号：" + order.getOrderNo() + "）已发货，快递单号：" + shippingNo + "，请注意查收！");
            message.setRelatedId(order.getId());
            message.setIsRead("unread");
            messagesMapper.insert(message);

            // 发送 WebSocket 实时通知
            webSocketService.sendOrderNotification(order.getUserId(), "订单已发货", message.getContent(), order.getId());
        } catch (Exception e) {
            // 发送消息失败不影响主流程
            e.printStackTrace();
        }

        return Result.success();
    }

    @PutMapping("/{id}/confirm")
    public Result<Void> confirm(@PathVariable Long id) {
        Orders order = ordersMapper.selectById(id);
        if (order == null) {
            return Result.error("订单不存在");
        }

        // 确认收货时记录收货时间
        com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<Orders> confirmWrapper = new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<>();
        confirmWrapper.eq("id", order.getId());
        confirmWrapper.set("status", "completed");
        confirmWrapper.set("received_at", LocalDateTime.now());
        ordersMapper.update(null, confirmWrapper);

        // 发送消息通知顾客已确认收货
        try {
            Messages message = new Messages();
            message.setUserId(order.getUserId());
            message.setType("order_completed");
            message.setCategory("order");
            message.setTitle("订单已完成");
            message.setContent("您的订单（单号：" + order.getOrderNo() + "）已确认收货，感谢您的购买，欢迎下次光临！");
            message.setRelatedId(order.getId());
            message.setIsRead("unread");
            messagesMapper.insert(message);

            // 发送 WebSocket 实时通知
            webSocketService.sendOrderNotification(order.getUserId(), "订单已完成", message.getContent(), order.getId());
        } catch (Exception e) {
            e.printStackTrace();
        }

        return Result.success();
    }

    // Test endpoint
    @GetMapping("/test")
    public Result<String> test() {
        return Result.success("test works");
    }

    // Test new endpoint - xyz123
    @GetMapping("/xyz123")
    public Result<String> testXyz123() {
        return Result.success("xyz123 endpoint works!");
    }

    // 支付订单
    @PutMapping("/{id}/pay")
    public Result<Void> pay(@PathVariable Long id, @RequestBody(required = false) Map<String, String> params, Authentication auth) {
        Orders order = ordersMapper.selectById(id);
        if (order == null) {
            return Result.error("订单不存在");
        }

        if (!"pending_payment".equals(order.getStatus())) {
            return Result.error("订单状态不允许支付");
        }

        // 获取支付方式，默认为微信支付
        String paymentMethod = params != null ? params.get("paymentMethod") : "wechat";

        // 如果使用余额支付，需要校验余额
        if ("balance".equals(paymentMethod)) {
            // 获取用户ID
            Long userId = order.getUserId();
            Users user = usersMapper.selectById(userId);
            if (user == null) {
                return Result.error("用户不存在");
            }

            BigDecimal balance = user.getBalance();
            if (balance == null) {
                balance = BigDecimal.ZERO;
            }

            BigDecimal orderAmount = order.getTotalAmount();
            if (orderAmount == null) {
                orderAmount = BigDecimal.ZERO;
            }

            // 检查余额是否充足
            if (balance.compareTo(orderAmount) < 0) {
                return Result.error("余额不足，请充值或选择其他支付方式");
            }

            // 扣除余额
            user.setBalance(balance.subtract(orderAmount));
            usersMapper.updateById(user);
        }

        order.setStatus("pending_shipment");
        order.setPaidAt(LocalDateTime.now());
        order.setPaymentMethod(paymentMethod);
        ordersMapper.updateById(order);

        // 清空购物车中对应商品
        QueryWrapper<CartItems> cartWrapper = new QueryWrapper<>();
        cartWrapper.eq("user_id", order.getUserId());
        cartItemsMapper.delete(cartWrapper);

        // 发送消息通知顾客支付成功
        try {
            Messages message = new Messages();
            message.setUserId(order.getUserId());
            message.setType("payment_success");
            message.setCategory("order");
            message.setTitle("支付成功");
            message.setContent("您的订单（单号：" + order.getOrderNo() + "）已支付成功，商家将尽快为您发货！");
            message.setRelatedId(order.getId());
            message.setIsRead("unread");
            messagesMapper.insert(message);

            // 发送 WebSocket 实时通知
            webSocketService.sendOrderNotification(order.getUserId(), "支付成功", message.getContent(), order.getId());
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 发送消息通知商家有新订单
        try {
            Long merchantUserId = getUserIdByMerchantId(order.getMerchantId());
            if (merchantUserId != null) {
                Messages merchantMessage = new Messages();
                merchantMessage.setUserId(merchantUserId);
                merchantMessage.setType("new_order");
                merchantMessage.setCategory("order");
                merchantMessage.setTitle("新订单提醒");
                merchantMessage.setContent("您有新订单（单号：" + order.getOrderNo() + "），请尽快处理！");
                merchantMessage.setRelatedId(order.getId());
                merchantMessage.setIsRead("unread");
                messagesMapper.insert(merchantMessage);

                // 发送 WebSocket 实时通知
                webSocketService.sendOrderNotification(merchantUserId, "新订单提醒", merchantMessage.getContent(), order.getId());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return Result.success();
    }

    // 批量支付（通过 paymentNo 一次性支付多笔订单）
    @PostMapping("/pay-batch")
    public Result<Void> payBatch(@RequestBody PayBatchRequest request, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        String paymentNo = request.getPaymentNo();
        if (paymentNo == null || paymentNo.isEmpty()) {
            return Result.error("支付流水号不能为空");
        }

        // 1. 按 paymentNo 查所有待支付订单
        QueryWrapper<Orders> wrapper = new QueryWrapper<>();
        wrapper.eq("payment_no", paymentNo)
               .eq("user_id", userId)
               .eq("status", "pending_payment");
        List<Orders> orders = ordersMapper.selectList(wrapper);

        if (orders.isEmpty()) {
            return Result.error("没有待支付的订单");
        }

        // 2. 计算总金额并校验余额（如使用余额支付）
        BigDecimal totalAmount = orders.stream()
                .map(Orders::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        String paymentMethod = request.getPaymentMethod();

        if ("balance".equals(paymentMethod)) {
            Users user = usersMapper.selectById(userId);
            if (user == null) {
                return Result.error("用户不存在");
            }
            BigDecimal balance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
            if (balance.compareTo(totalAmount) < 0) {
                return Result.error("余额不足，请充值或选择其他支付方式");
            }
            user.setBalance(balance.subtract(totalAmount));
            usersMapper.updateById(user);
        }

        // 3. 更新所有订单状态为 pending_shipment
        for (Orders order : orders) {
            order.setStatus("pending_shipment");
            order.setPaidAt(LocalDateTime.now());
            order.setPaymentMethod(paymentMethod);
            ordersMapper.updateById(order);

            // 通知商家有新订单
            try {
                Long merchantUserId = getUserIdByMerchantId(order.getMerchantId());
                if (merchantUserId != null) {
                    notificationService.notifyOrder(merchantUserId, "新订单提醒",
                        "您有新订单（单号：" + order.getOrderNo() + "），请尽快处理！", order.getId());
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // 4. 通知买家支付成功
        try {
            notificationService.notifyOrder(userId, "支付成功",
                "您的订单（支付流水号：" + paymentNo + "）已支付成功，商家将尽快为您发货！共" + orders.size() + "笔订单。", orders.get(0).getId());
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 清空购物车
        QueryWrapper<CartItems> cartWrapper = new QueryWrapper<>();
        cartWrapper.eq("user_id", userId);
        cartItemsMapper.delete(cartWrapper);

        System.out.println("=== DEBUG: pay-batch completed for paymentNo: " + paymentNo + ", " + orders.size() + " orders ===");

        return Result.success();
    }

    /** 支付单商家订单（无需拆单的情况） */
    private Result<Void> paySingleOrder(Orders order, String paymentMethod, Long userId) {
        // 余额支付校验
        if ("balance".equals(paymentMethod)) {
            Users user = usersMapper.selectById(userId);
            if (user == null) {
                return Result.error("用户不存在");
            }
            BigDecimal balance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
            if (balance.compareTo(order.getTotalAmount()) < 0) {
                return Result.error("余额不足，请充值或选择其他支付方式");
            }
            user.setBalance(balance.subtract(order.getTotalAmount()));
            usersMapper.updateById(user);
        }

        // 更新订单状态
        order.setStatus("pending_shipment");
        order.setPaidAt(LocalDateTime.now());
        order.setPaymentMethod(paymentMethod);
        ordersMapper.updateById(order);

        // 通知商家
        try {
            Long merchantUserId = getUserIdByMerchantId(order.getMerchantId());
            if (merchantUserId != null) {
                notificationService.notifyOrder(merchantUserId, "新订单提醒",
                    "您有新订单（单号：" + order.getOrderNo() + "），请尽快处理！", order.getId());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 通知买家
        try {
            notificationService.notifyOrder(userId, "支付成功",
                "您的订单已支付成功，商家将尽快为您发货！", order.getId());
        } catch (Exception e) {
            e.printStackTrace();
        }

        return Result.success();
    }

    // 退款申请
    @PostMapping("/{id}/refund")
    public Result<Void> refund(@PathVariable Long id, @RequestBody Map<String, String> params) {
        try {
            Orders order = ordersMapper.selectById(id);
            if (order == null) {
                return Result.error("订单不存在");
            }

            if (!"pending_receipt".equals(order.getStatus()) && !"completed".equals(order.getStatus())) {
                return Result.error("订单状态不允许申请退款");
            }

            // 检查是否已有退款申请
            QueryWrapper<OrderReturns> wrapper = new QueryWrapper<>();
            wrapper.eq("order_id", id);
            OrderReturns existingReturn = orderReturnsMapper.selectOne(wrapper);
            if (existingReturn != null) {
                return Result.error("该订单已有退款申请");
            }

            // 创建退款申请
            OrderReturns orderReturn = new OrderReturns();
            orderReturn.setUserId(order.getUserId());
            orderReturn.setOrderId(id);
            orderReturn.setType("refund");
            System.out.println("=== DEBUG: setType(refund) for order " + id + " ===");
            orderReturn.setReason(params.get("reason"));
            orderReturn.setDetail(params.get("detail"));
            orderReturn.setStatus("pending");
            orderReturn.setAmount(order.getTotalAmount()); // 设置退款金额为订单总金额
            orderReturn.setCreatedAt(LocalDateTime.now());
            orderReturn.setUpdatedAt(LocalDateTime.now());
            orderReturnsMapper.insert(orderReturn);
            System.out.println("=== DEBUG: order_return inserted, id=" + orderReturn.getId() + ", type=" + orderReturn.getType() + " ===");

            // 更新订单状态
            order.setStatus("refunding");
            order.setRefundStatus("pending");
            ordersMapper.updateById(order);

            // 发送消息通知商家有新的退款申请
            try {
                Long merchantUserId = getUserIdByMerchantId(order.getMerchantId());
                if (merchantUserId != null) {
                    Messages merchantMessage = new Messages();
                    merchantMessage.setUserId(merchantUserId);
                    merchantMessage.setType("refund_apply");
                    merchantMessage.setCategory("order");
                    merchantMessage.setTitle("收到新的仅退款申请");
                    merchantMessage.setContent("您有一笔仅退款申请，订单号：" + order.getOrderNo() + "，退款金额：¥" + orderReturn.getAmount() + "，请及时处理！");
                    merchantMessage.setRelatedId(orderReturn.getId());
                    merchantMessage.setIsRead("unread");
                    messagesMapper.insert(merchantMessage);

                    // 发送 WebSocket 实时通知
                    webSocketService.sendRefundNotification(merchantUserId, "收到新的仅退款申请", merchantMessage.getContent(), orderReturn.getId());
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("申请失败: " + e.getMessage());
        }
    }

    // 顾客取消退货申请
    @PutMapping("/{id}/refund/cancel")
    public Result<Void> cancelRefund(@PathVariable Long id, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        Orders order = ordersMapper.selectById(id);
        if (order == null) {
            return Result.error("订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            return Result.error("无权操作");
        }

        // 查找该订单的退货申请
        QueryWrapper<OrderReturns> wrapper = new QueryWrapper<>();
        wrapper.eq("order_id", id);
        OrderReturns orderReturn = orderReturnsMapper.selectOne(wrapper);
        if (orderReturn == null) {
            return Result.error("该订单没有退货申请");
        }

        // 检查状态，只有 pending 和 approved 可以取消
        if ("returning".equals(orderReturn.getStatus()) || "success".equals(orderReturn.getStatus()) || "completed".equals(orderReturn.getStatus())) {
            return Result.error("该状态无法取消退货申请");
        }

        // 更新退货申请状态为 cancelled
        orderReturn.setStatus("cancelled");
        orderReturn.setUpdatedAt(java.time.LocalDateTime.now());
        orderReturnsMapper.updateById(orderReturn);

        // 恢复订单状态为已完成
        order.setStatus("completed");
        order.setRefundStatus(null);
        ordersMapper.updateById(order);

        return Result.success();
    }

    // 获取退款信息
    @GetMapping("/{id}/refund")
    public Result<Map<String, Object>> getRefundInfo(@PathVariable Long id) {
        Orders order = ordersMapper.selectById(id);
        if (order == null) {
            return Result.error("订单不存在");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("orderId", order.getId());
        result.put("status", order.getStatus());
        result.put("refundStatus", order.getRefundStatus());
        result.put("totalAmount", order.getTotalAmount());

        QueryWrapper<OrderReturns> wrapper = new QueryWrapper<>();
        wrapper.eq("order_id", id);
        OrderReturns orderReturn = orderReturnsMapper.selectOne(wrapper);
        result.put("return", orderReturn);

        return Result.success(result);
    }

    // 顾客填写退货物流单号
    @PutMapping("/{id}/return/shipping")
    public Result<Void> submitReturnShipping(@PathVariable Long id,
            @RequestParam String shippingNo,
            @RequestParam(required = false) String shippingCompany,
            Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        // 查找该订单的退货申请
        QueryWrapper<OrderReturns> wrapper = new QueryWrapper<>();
        wrapper.eq("order_id", id);
        OrderReturns orderReturn = orderReturnsMapper.selectOne(wrapper);
        if (orderReturn == null) {
            return Result.error("该订单没有退货申请");
        }
        if (!orderReturn.getUserId().equals(userId)) {
            return Result.error("无权操作");
        }
        // 商家审核通过后才能填写物流单号
        if (!"approved".equals(orderReturn.getStatus())) {
            return Result.error("请等待商家审核通过后再填写物流单号");
        }

        // 更新物流信息，并更新状态为"退货中"
        orderReturn.setShippingNo(shippingNo);
        if (shippingCompany != null && !shippingCompany.isEmpty()) {
            orderReturn.setShippingCompany(shippingCompany);
        }
        orderReturn.setStatus("returning"); // 退货中
        orderReturn.setUpdatedAt(LocalDateTime.now());
        orderReturnsMapper.updateById(orderReturn);

        // 通知商家顾客已寄回商品
        try {
            Orders order = ordersMapper.selectById(id);
            Long merchantUserId = getUserIdByMerchantId(order.getMerchantId());
            if (merchantUserId != null) {
                String companyInfo = (shippingCompany != null && !shippingCompany.isEmpty()) ? shippingCompany + " " : "";
                Messages message = new Messages();
                message.setUserId(merchantUserId);
                message.setType("return_shipping");
                message.setCategory("order");
                message.setTitle("顾客已寄回商品");
                message.setContent("顾客已寄回商品，" + companyInfo + "快递单号：" + shippingNo + "，请注意查收！");
                message.setRelatedId(orderReturn.getId());
                message.setIsRead("unread");
                messagesMapper.insert(message);

                // 发送 WebSocket 实时通知
                webSocketService.sendRefundNotification(merchantUserId, "顾客已寄回商品", message.getContent(), orderReturn.getId());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return Result.success();
    }

    // 申请退货退款
    @PostMapping("/{id}/return")
    public Result<Void> requestReturn(@PathVariable Long id, @RequestBody Map<String, String> params) {
        try {
            Orders order = ordersMapper.selectById(id);
            if (order == null) {
                return Result.error("订单不存在");
            }

            if (!"pending_receipt".equals(order.getStatus()) && !"completed".equals(order.getStatus())) {
                return Result.error("订单状态不允许申请退款");
            }

            // 创建退款申请
            OrderReturns orderReturn = new OrderReturns();
            orderReturn.setUserId(order.getUserId());
            orderReturn.setOrderId(id);
            orderReturn.setType("return");
            System.out.println("=== DEBUG: setType(return) for order " + id + " ===");
            orderReturn.setReason(params.get("reason"));
            orderReturn.setDetail(params.get("detail"));
            orderReturn.setStatus("pending");
            orderReturn.setAmount(order.getTotalAmount());
            orderReturn.setCreatedAt(LocalDateTime.now());
            orderReturn.setUpdatedAt(LocalDateTime.now());
            orderReturnsMapper.insert(orderReturn);
            System.out.println("=== DEBUG: order_return inserted, id=" + orderReturn.getId() + ", type=" + orderReturn.getType() + " ===");

            // 更新订单状态
            order.setStatus("returning");
            ordersMapper.updateById(order);

            // 发送消息通知商家有新的退货退款申请
            try {
                Long merchantUserId = getUserIdByMerchantId(order.getMerchantId());
                if (merchantUserId != null) {
                    Messages merchantMessage = new Messages();
                    merchantMessage.setUserId(merchantUserId);
                    merchantMessage.setType("return_apply");
                    merchantMessage.setCategory("order");
                    merchantMessage.setTitle("收到新的退货退款申请");
                    merchantMessage.setContent("您有一笔退货退款申请，订单号：" + order.getOrderNo() + "，退款金额：¥" + orderReturn.getAmount() + "，请及时处理！");
                    merchantMessage.setRelatedId(orderReturn.getId());
                    merchantMessage.setIsRead("unread");
                    messagesMapper.insert(merchantMessage);

                    // 发送 WebSocket 实时通知
                    webSocketService.sendRefundNotification(merchantUserId, "收到新的退货退款申请", merchantMessage.getContent(), orderReturn.getId());
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("申请失败: " + e.getMessage());
        }
    }

    // 获取订单退款状态
    @GetMapping("/{id}/return")
    public Result<OrderReturns> getReturnStatus(@PathVariable Long id) {
        QueryWrapper<OrderReturns> wrapper = new QueryWrapper<>();
        wrapper.eq("order_id", id);
        OrderReturns orderReturn = orderReturnsMapper.selectOne(wrapper);
        return Result.success(orderReturn);
    }

    // 再次购买（将商品加入购物车）
    @PostMapping("/{id}/repurchase")
    public Result<Void> repurchase(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        Orders order = ordersMapper.selectById(id);

        if (order == null) {
            return Result.error("订单不存在");
        }

        List<OrderItems> items = orderItemsMapper.selectList(
            new QueryWrapper<OrderItems>().eq("order_id", id)
        );

        for (OrderItems item : items) {
            // 检查商品是否还有库存
            Products product = productsMapper.selectById(item.getProductId());
            if (product != null && product.getStock() > 0) {
                // 检查购物车是否已有该商品
                QueryWrapper<CartItems> cartWrapper = new QueryWrapper<>();
                cartWrapper.eq("user_id", userId).eq("product_id", item.getProductId());
                CartItems existingCart = cartItemsMapper.selectOne(cartWrapper);

                if (existingCart != null) {
                    existingCart.setQuantity(existingCart.getQuantity() + item.getQuantity());
                    cartItemsMapper.updateById(existingCart);
                } else {
                    CartItems cartItem = new CartItems();
                    cartItem.setUserId(userId);
                    cartItem.setProductId(item.getProductId());
                    cartItem.setQuantity(item.getQuantity());
                    cartItemsMapper.insert(cartItem);
                }
            }
        }

        return Result.success();
    }

    // 测试用：清空指定用户的订单
    @DeleteMapping("/clear/{userId}")
    public Result<Void> clearByUserId(@PathVariable Long userId) {
        // 先删除订单明细
        List<Orders> orders = ordersMapper.selectList(new QueryWrapper<Orders>().eq("user_id", userId));
        for (Orders order : orders) {
            orderItemsMapper.delete(new QueryWrapper<OrderItems>().eq("order_id", order.getId()));
        }
        // 再删除订单
        ordersMapper.delete(new QueryWrapper<Orders>().eq("user_id", userId));
        return Result.success();
    }
}
