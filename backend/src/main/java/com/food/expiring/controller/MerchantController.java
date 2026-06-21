package com.food.expiring.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.food.expiring.dto.ProductRequest;
import com.food.expiring.dto.Result;
import com.food.expiring.dto.SkuRequest;
import com.food.expiring.entity.Merchants;
import com.food.expiring.entity.Orders;
import com.food.expiring.entity.Products;
import com.food.expiring.entity.ProductSkus;
import com.food.expiring.entity.OrderReturns;
import com.food.expiring.entity.OrderItems;
import com.food.expiring.entity.Messages;
import com.food.expiring.entity.Users;

import com.food.expiring.entity.CsApplications;
import com.food.expiring.mapper.MerchantsMapper;
import com.food.expiring.mapper.OrdersMapper;
import com.food.expiring.mapper.ProductsMapper;
import com.food.expiring.mapper.OrderReturnsMapper;
import com.food.expiring.mapper.OrderItemsMapper;
import com.food.expiring.mapper.MessagesMapper;
import com.food.expiring.mapper.UsersMapper;

import com.food.expiring.mapper.CsApplicationsMapper;
import com.food.expiring.util.ImageJsonUtil;
import com.food.expiring.service.PricingService;
import com.food.expiring.service.BatchNumberService;
import com.food.expiring.service.RiskControlService;
import com.food.expiring.service.SkuService;
import com.food.expiring.mapper.ProductSkusMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.food.expiring.service.WebSocketService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import java.time.LocalDateTime;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/merchant")

public class MerchantController {

    private final MerchantsMapper merchantsMapper;
    private final ProductsMapper productsMapper;
    private final OrdersMapper ordersMapper;
    private final OrderReturnsMapper orderReturnsMapper;
    private final OrderItemsMapper orderItemsMapper;
    private final MessagesMapper messagesMapper;
    private final UsersMapper usersMapper;

    private final CsApplicationsMapper csApplicationsMapper;
    private final PasswordEncoder passwordEncoder;
    private final PricingService pricingService;
    private final RiskControlService riskControlService;
    private final BatchNumberService batchNumberService;
    private final SkuService skuService;
    private final ProductSkusMapper productSkusMapper;

    @Autowired
    private WebSocketService webSocketService;

    public MerchantController(MerchantsMapper merchantsMapper, ProductsMapper productsMapper,
                             OrdersMapper ordersMapper, OrderReturnsMapper orderReturnsMapper,
                             OrderItemsMapper orderItemsMapper, MessagesMapper messagesMapper,
                             UsersMapper usersMapper,
                             CsApplicationsMapper csApplicationsMapper,
                             PasswordEncoder passwordEncoder,
                             PricingService pricingService,
                             RiskControlService riskControlService,
                             BatchNumberService batchNumberService,
                             SkuService skuService,
                             ProductSkusMapper productSkusMapper) {
        this.merchantsMapper = merchantsMapper;
        this.productsMapper = productsMapper;
        this.ordersMapper = ordersMapper;
        this.orderReturnsMapper = orderReturnsMapper;
        this.orderItemsMapper = orderItemsMapper;
        this.messagesMapper = messagesMapper;
        this.usersMapper = usersMapper;

        this.csApplicationsMapper = csApplicationsMapper;
        this.passwordEncoder = passwordEncoder;
        this.pricingService = pricingService;
        this.riskControlService = riskControlService;
        this.batchNumberService = batchNumberService;
        this.skuService = skuService;
        this.productSkusMapper = productSkusMapper;
    }

    // 生成SKU编码：分类(2位) + 商家(3位) + 商品序号(4位) + 批次(2位)
    private String generateSku(Long merchantId, Long categoryId, Long productId) {
        // 分类2位：取分类ID后2位，不足补0
        String catPart = String.format("%02d", (categoryId != null ? categoryId % 100 : 0));
        // 商家3位：取商家ID后3位，不足补0
        String merchantPart = String.format("%03d", merchantId % 1000);
        // 商品序号4位：取商品ID后4位
        String productPart = String.format("%04d", productId % 10000);
        // 批次2位：默认01（后续可以根据同一商品的批次累加）
        String batchPart = "01";

        return catPart + merchantPart + productPart + batchPart;
    }

    // 从Authentication中安全提取用户ID
    private Long extractUserId(Authentication auth) {
        if (auth == null) {
            return null;
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof Long) {
            return (Long) principal;
        } else if (principal instanceof Integer) {
            return ((Integer) principal).longValue();
        } else if (principal != null) {
            try {
                return Long.parseLong(principal.toString());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    // 获取支付方式名称
    private String getPaymentMethodName(String paymentMethod) {
        if (paymentMethod == null) return "原支付方式";
        switch (paymentMethod) {
            case "wechat": return "微信支付";
            case "alipay": return "支付宝";
            case "balance": return "余额";
            default: return "原支付方式";
        }
    }

    // 获取已认证商家列表（公开接口）
    @GetMapping("/list")
    public Result<List<Merchants>> listApprovedMerchants() {
        QueryWrapper<Merchants> wrapper = new QueryWrapper<>();
        wrapper.eq("approval_status", "approved");
        wrapper.eq("status", "active");
        wrapper.orderByDesc("created_at");
        List<Merchants> merchants = merchantsMapper.selectList(wrapper);
        return Result.success(merchants);
    }

    // 获取单个商家详情（公开接口）
    @GetMapping("/{id:\\d+}")
    public Result<Merchants> getMerchantById(@PathVariable Long id) {
        Merchants merchant = merchantsMapper.selectById(id);
        if (merchant == null) {
            return Result.error("商家不存在");
        }
        return Result.success(merchant);
    }

    @GetMapping("/info")
    public Result<Merchants> getInfo(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.success(new Merchants());
        }
        return Result.success(merchant);
    }

    @PutMapping("/info")
    public Result<Void> updateInfo(@RequestBody Merchants merchant, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        Merchants existing = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (existing != null) {
            existing.setShopName(merchant.getShopName());
            existing.setShopLogo(merchant.getShopLogo());
            existing.setDescription(merchant.getDescription());
            existing.setAddress(merchant.getAddress());
            existing.setPhone(merchant.getPhone());
            existing.setEmail(merchant.getEmail());
            existing.setBusinessHours(merchant.getBusinessHours());
            merchantsMapper.updateById(existing);
        } else {
            // Create new merchant record
            merchant.setUserId(userId);
            merchant.setApprovalStatus("pending");
            merchantsMapper.insert(merchant);
        }
        return Result.success();
    }

    @GetMapping("/products")
    public Result<Map<String, Object>> products(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder,
            Authentication auth
    ) {
        Long userId = (Long) auth.getPrincipal();

        // 先通过 userId 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );

        if (merchant == null) {
            Map<String, Object> data = new HashMap<>();
            data.put("records", new ArrayList<>());
            data.put("total", 0);
            return Result.success(data);
        }

        Long merchantId = merchant.getId();

        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Products> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        wrapper.eq("merchant_id", merchantId);

        // 搜索关键字
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like("name", keyword);
        }

        // 分类筛选
        if (categoryId != null) {
            wrapper.eq("category_id", categoryId);
        }

        // 排序
        if (sortField != null && !sortField.isEmpty() && sortOrder != null && !sortOrder.isEmpty()) {
            boolean isAsc = "asc".equalsIgnoreCase(sortOrder);
            switch (sortField) {
                case "current_price":
                    wrapper.orderBy(true, isAsc, "current_price");
                    break;
                case "stock":
                    wrapper.orderBy(true, isAsc, "stock");
                    break;
                case "expiry_date":
                    wrapper.orderBy(true, isAsc, "expiry_date");
                    break;
                case "updated_at":
                    wrapper.orderBy(true, isAsc, "updated_at");
                    break;
                default:
                    wrapper.orderByDesc("updated_at");
            }
        } else {
            wrapper.orderByDesc("updated_at");
        }

        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Products> result =
                productsMapper.selectPage(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, pageSize), wrapper);

        // 为每个商品加载图片
        List<Products> records = result.getRecords();
        List<Map<String, Object>> recordMaps = new ArrayList<>();
        for (Products product : records) {
            // 如果商品有SKU，则展开为多个SKU记录，每个SKU单独一行
            if (Boolean.TRUE.equals(product.getHasSkus())) {
                List<ProductSkus> skus = skuService.getSkusByProductId(product.getId());
                // 获取图片（所有SKU共用商品图片）
                List<Map<String, Object>> images = ImageJsonUtil.parseImages(product.getImages());

                for (ProductSkus sku : skus) {
                    Map<String, Object> skuMap = new HashMap<>();
                    skuMap.put("id", sku.getId());  // 使用SKU ID
                    skuMap.put("productId", product.getId());  // 保留商品ID
                    skuMap.put("merchantId", product.getMerchantId());
                    skuMap.put("categoryId", product.getCategoryId());
                    skuMap.put("name", product.getName());
                    skuMap.put("description", product.getDescription());
                    // SKU级别的价格
                    skuMap.put("originalPrice", sku.getOriginalPrice());
                    skuMap.put("currentPrice", sku.getCurrentPrice());
                    // SKU级别的库存
                    skuMap.put("stock", sku.getStock());
                                        skuMap.put("manufactureDate", sku.getProductionDate());
                    skuMap.put("expiryDate", sku.getExpiryDate());
                    skuMap.put("remainingDays", sku.getExpiryDate() != null
                        ? java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.now(), sku.getExpiryDate())
                        : product.getRemainingDays());
                    // 上下架状态使用SKU的状态
                    skuMap.put("status", Boolean.TRUE.equals(sku.getOnSale()) ? "on_sale" : "off_sale");
                    skuMap.put("updatedAt", sku.getUpdatedAt() != null ? sku.getUpdatedAt() : product.getUpdatedAt());
                    skuMap.put("shelfLife", product.getShelfLife());
                    // SKU的批次号
                    skuMap.put("batchNumber", sku.getBatchNumber());
                    skuMap.put("remainingShipDays", product.getRemainingShipDays());
                    skuMap.put("useSuggestedPrice", product.getUseSuggestedPrice());
                    skuMap.put("hasSkus", true);
                    // SKU特定字段
                    skuMap.put("skuId", sku.getId());
                    skuMap.put("spec", sku.getSpec());
                    skuMap.put("specUnit", sku.getSpecUnit());
                    skuMap.put("manufacturer", sku.getManufacturer());
                    skuMap.put("factoryManufacturer", sku.getFactoryManufacturer());
                    // SKU的图片
                    skuMap.put("images", images);

                    recordMaps.add(skuMap);
                }
            } else {
                // 无SKU的商品，正常返回
                Map<String, Object> productMap = new HashMap<>();
                productMap.put("id", product.getId());
                productMap.put("merchantId", product.getMerchantId());
                productMap.put("categoryId", product.getCategoryId());
                productMap.put("name", product.getName());
                productMap.put("description", product.getDescription());
                productMap.put("originalPrice", product.getOriginalPrice());
                productMap.put("currentPrice", product.getCurrentPrice());
                productMap.put("stock", product.getStock());
                                productMap.put("manufactureDate", product.getManufactureDate());
                productMap.put("expiryDate", product.getExpiryDate());
                productMap.put("remainingDays", product.getRemainingDays());
                productMap.put("status", product.getStatus());
                productMap.put("updatedAt", product.getUpdatedAt());
                productMap.put("shelfLife", product.getShelfLife());
                productMap.put("batchNumber", product.getBatchNumber());
                productMap.put("sku", product.getSku());
                productMap.put("remainingShipDays", product.getRemainingShipDays());
                productMap.put("useSuggestedPrice", product.getUseSuggestedPrice());
                productMap.put("hasSkus", false);

                List<Map<String, Object>> images = ImageJsonUtil.parseImages(product.getImages());
                productMap.put("images", images);

                recordMaps.add(productMap);
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", recordMaps);
        data.put("total", result.getTotal());
        return Result.success(data);
    }

    // 获取商品图片
    @GetMapping("/products/{id}/images")
    public Result<List<Map<String, Object>>> getProductImages(@PathVariable Long id, Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("未登录或登录已过期");
        }
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }

        // 检查商品是否属于当前商家
        Products product = productsMapper.selectById(id);
        if (product == null || !product.getMerchantId().equals(merchant.getId())) {
            return Result.error("商品不存在");
        }

        List<Map<String, Object>> images = ImageJsonUtil.parseImages(product.getImages());
        return Result.success(images);
    }

    // 获取商品库存状态（商品管理模块查询库存中的真实库存量）
    @GetMapping("/products/{id}/inventory-status")
    public Result<Map<String, Object>> getProductInventoryStatus(@PathVariable Long id, Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("未登录或登录已过期");
        }
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }

        Products product = productsMapper.selectById(id);
        if (product == null || !product.getMerchantId().equals(merchant.getId())) {
            return Result.error("商品不存在");
        }

        Map<String, Object> status = new HashMap<>();
        status.put("productId", product.getId());
        status.put("productName", product.getName());
        status.put("stock", product.getStock() != null ? product.getStock() : 0);
        status.put("batchNumber", product.getBatchNumber());
        status.put("expiryDate", product.getExpiryDate());
        status.put("remainingDays", product.getRemainingDays());
        status.put("currentStatus", product.getStatus());

        // 判断是否可以上架（库存>0）
        boolean canList = product.getStock() != null && product.getStock() > 0;
        status.put("canList", canList);

        // 如果不能上架，给出原因
        if (!canList) {
            if (product.getStock() == null || product.getStock() == 0) {
                status.put("cannotListReason", "【库存不足】请先在库存管理中入库");
            } else {
                status.put("cannotListReason", "【库存不足】当前库存为" + product.getStock());
            }
        }

        // 效期状态检查
        if (product.getExpiryDate() != null) {
            long remainingDays = product.getRemainingDays() != null ? product.getRemainingDays() : 0;
            if (remainingDays <= 7 && remainingDays > 0) {
                status.put("expiryWarning", "【即将过期】剩余" + remainingDays + "天，系统将自动下架");
            } else if (remainingDays <= 0) {
                status.put("expiryWarning", "【已过期】商品已过期，请立即处理");
            }
        }

        return Result.success(status);
    }

    // 更新商品状态
    @PutMapping("/products/{id}")
    public Result<Map<String, Object>> updateProduct(@PathVariable Long id, @RequestBody ProductRequest request, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }

        Products product = productsMapper.selectById(id);
        if (product == null || !product.getMerchantId().equals(merchant.getId())) {
            return Result.error("商品不存在");
        }

        // 判断是否正在上架（状态变为"销售中"）
        boolean isListing = "on_sale".equals(request.getStatus())
                && !"on_sale".equals(product.getStatus());

        // 更新所有字段，无论是否为null都更新
        if (request.getName() != null) product.setName(request.getName());
        if (request.getDescription() != null) product.setDescription(request.getDescription());
        if (request.getOriginalPrice() != null) product.setOriginalPrice(request.getOriginalPrice());
        if (request.getCurrentPrice() != null) product.setCurrentPrice(request.getCurrentPrice());
        if (request.getStock() != null) product.setStock(request.getStock());
        if (request.getCategoryId() != null) product.setCategoryId(request.getCategoryId());
        if (request.getStatus() != null) product.setStatus(request.getStatus());
        // 日期字段更新：如果商品有SKU，则不更新products表的日期（SKU有独立的批次日期）
        if (!Boolean.TRUE.equals(product.getHasSkus())) {
            product.setManufactureDate(request.getManufactureDate());
            product.setExpiryDate(request.getExpiryDate());
            product.setRemainingDays(request.getRemainingDays());
        }

        // 新增字段更新
        if (request.getShelfLife() != null) product.setShelfLife(request.getShelfLife());
        if (request.getBatchNumber() != null) product.setBatchNumber(request.getBatchNumber());
        if (request.getUseSuggestedPrice() != null) product.setUseSuggestedPrice(request.getUseSuggestedPrice());
        if (request.getRemainingShipDays() != null) product.setRemainingShipDays(request.getRemainingShipDays());

        // 重新计算效期分级
        long remainingDays = pricingService.calculateRemainingDays(product.getExpiryDate());
        product.setExpiryTier(pricingService.determineExpiryTier(remainingDays));

        // 重新计算建议价
        if (product.getShelfLife() != null && product.getOriginalPrice() != null) {
            product.setSuggestedPrice(pricingService.calculateSuggestedPrice(product));
            // 如果启用建议价，则自动应用
            if (Boolean.TRUE.equals(product.getUseSuggestedPrice())) {
                product.setCurrentPrice(product.getSuggestedPrice());
            }
        }

        // 如果是上架操作，进行风控验证
        if (isListing) {
            // 先检查库存（库存是唯一真实来源，支持SKU）
            var stockErrors = riskControlService.validateStockForListing(product, skuService);
            if (!stockErrors.isEmpty()) {
                return Result.error(stockErrors.get(0));
            }
            // 再进行完整的风控验证（效期、临期标识等，支持SKU库存）
            var errors = riskControlService.validateForPublishing(product, true, skuService);
            if (!errors.isEmpty()) {
                return Result.error("上架验证失败: " + String.join("; ", errors));
            }
        }

        productsMapper.updateById(product);

        // 如果指定了skuId，只更新那个特定的SKU；否则同步所有SKU的原价和现价
        if (Boolean.TRUE.equals(product.getHasSkus())) {
            if (request.getSkuId() != null) {
                // 只更新指定的SKU
                ProductSkus sku = productSkusMapper.selectById(request.getSkuId());
                if (sku != null && sku.getProductId().equals(product.getId())) {
                    if (request.getOriginalPrice() != null) {
                        sku.setOriginalPrice(request.getOriginalPrice());
                    }
                    if (request.getCurrentPrice() != null) {
                        sku.setCurrentPrice(request.getCurrentPrice());
                    }
                    // 更新SKU的批次日期
                    sku.setProductionDate(request.getManufactureDate());
                    sku.setExpiryDate(request.getExpiryDate());
                    sku.setUpdatedAt(LocalDateTime.now());
                    productSkusMapper.updateById(sku);
                }
            } else {
                // 未指定skuId时，同步更新所有SKU
                List<ProductSkus> skus = skuService.getSkusByProductId(product.getId());
                if (skus != null && !skus.isEmpty()) {
                    for (ProductSkus sku : skus) {
                        if (request.getOriginalPrice() != null) {
                            sku.setOriginalPrice(request.getOriginalPrice());
                        }
                        if (request.getCurrentPrice() != null) {
                            sku.setCurrentPrice(request.getCurrentPrice());
                        }
                        sku.setUpdatedAt(LocalDateTime.now());
                        productSkusMapper.updateById(sku);
                    }
                }
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("suggestedPrice", product.getSuggestedPrice());
        return Result.success(result);
    }

    // 获取定价计算器
    @GetMapping("/products/{id}/pricing-calculator")
    public Result<Map<String, Object>> getPricingCalculator(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }

        Products product = productsMapper.selectById(id);
        if (product == null || !product.getMerchantId().equals(merchant.getId())) {
            return Result.error("商品不存在");
        }

        long remainingDays = pricingService.calculateRemainingDays(product.getExpiryDate());
        String expiryTier = pricingService.determineExpiryTier(remainingDays);
        String expiryTierLabel = pricingService.getExpiryTierLabel(remainingDays);

        Map<String, Object> calculator = new HashMap<>();
        calculator.put("productId", product.getId());
        calculator.put("productName", product.getName());
        calculator.put("originalPrice", product.getOriginalPrice());
        calculator.put("currentPrice", product.getCurrentPrice());
        calculator.put("shelfLife", product.getShelfLife());
        calculator.put("remainingDays", remainingDays);
        calculator.put("expiryDate", product.getExpiryDate());
        calculator.put("expiryTier", expiryTier);
        calculator.put("expiryTierLabel", expiryTierLabel);
        calculator.put("useSuggestedPrice", product.getUseSuggestedPrice());

        // 计算建议价
        BigDecimal suggestedPrice = pricingService.calculateSuggestedPrice(product);
        calculator.put("suggestedPrice", suggestedPrice);

        // 计算价格比例
        BigDecimal priceRatio = pricingService.calculatePriceRatio(product);
        calculator.put("priceRatio", priceRatio.multiply(new BigDecimal("100")).setScale(1, java.math.RoundingMode.HALF_UP));

        // 计算多个折扣场景
        List<Map<String, Object>> priceScenarios = new ArrayList<>();
        if (product.getShelfLife() != null && product.getShelfLife() > 0 && remainingDays > 0) {
            for (int i = 7; i <= 10; i++) {
                Map<String, Object> scenario = new HashMap<>();
                BigDecimal multiplier = new BigDecimal(i).divide(new BigDecimal("10"), 1, java.math.RoundingMode.HALF_UP);
                scenario.put("label", i + "折");
                scenario.put("multiplier", multiplier);

                BigDecimal ratio = BigDecimal.valueOf(remainingDays)
                        .divide(BigDecimal.valueOf(product.getShelfLife()), 4, java.math.RoundingMode.HALF_UP);
                BigDecimal minPrice = product.getOriginalPrice().multiply(new BigDecimal("0.2"));
                BigDecimal price = product.getOriginalPrice().multiply(ratio).multiply(multiplier).setScale(2, java.math.RoundingMode.HALF_UP);
                scenario.put("calculatedPrice", price.max(minPrice));

                priceScenarios.add(scenario);
            }
        } else {
            // 如果没有总保质期，只显示原价
            Map<String, Object> scenario = new HashMap<>();
            scenario.put("label", "原价");
            scenario.put("multiplier", BigDecimal.ONE);
            scenario.put("calculatedPrice", product.getOriginalPrice());
            priceScenarios.add(scenario);
        }
        calculator.put("priceScenarios", priceScenarios);

        // 风险警告
        String riskWarning = riskControlService.getRiskWarningMessage(product);
        calculator.put("riskWarning", riskWarning);
        calculator.put("shouldAutoTakeOffSale", riskControlService.shouldAutoTakeOffSaleByExpiry(product));

        return Result.success(calculator);
    }

    // 删除商品
    @DeleteMapping("/products/{id}")
    public Result<Void> deleteProduct(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }

        Products product = productsMapper.selectById(id);
        if (product == null || !product.getMerchantId().equals(merchant.getId())) {
            return Result.error("商品不存在");
        }

        // 1. 获取并删除商品图片文件
        List<Map<String, Object>> images = ImageJsonUtil.parseImages(product.getImages());
        for (Map<String, Object> img : images) {
            if (img.get("imageUrl") != null && !((String) img.get("imageUrl")).isEmpty()) {
                String imagePath = (String) img.get("imageUrl");
                // 处理可能的URL前缀，转为本地文件路径
                if (imagePath.startsWith("/uploads/")) {
                    imagePath = imagePath.substring(9);
                }
                File file = new File("uploads/" + imagePath);
                if (file.exists()) {
                    file.delete();
                }
            }
        }
        // 2. 删除商品图片记录
        // 3. 将SKU的product_id置空（不删除SKU，只是解除关联）
        productSkusMapper.update(null,
                new UpdateWrapper<ProductSkus>().eq("product_id", id).set("product_id", null));
        // 5. 彻底删除商品记录（库存管理的删除操作）
        productsMapper.deleteById(id);
        return Result.success();
    }

    // 添加商品
    @PostMapping("/products")
    public Result<Map<String, Object>> addProduct(@RequestBody ProductRequest request, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }

        // 重要：商品管理添加商品必须是库存中已存在的商品
        // 库存管理是商品档案的唯一创建入口
        // 如果name和categoryId提供，则尝试查找或创建商品档案
        // 否则如果productId提供，则直接使用该商品

        Products product;
        boolean isNewProduct = false;

        if (request.getProductId() != null) {
            // 通过productId直接添加（商品档案已存在）
            product = productsMapper.selectById(request.getProductId());
            if (product == null) {
                // 商品已被删除，回退到用name查找SKU并重建商品档案
                if (request.getName() != null && !request.getName().isEmpty()) {
                    product = productsMapper.selectOne(
                            new QueryWrapper<Products>()
                                    .eq("merchant_id", merchant.getId())
                                    .eq("name", request.getName())
                                    .last("LIMIT 1")
                    );
                    if (product == null) {
                        // 商品档案也不存在，检查是否有同名的SKU存在
                        QueryWrapper<ProductSkus> skuWrapper = new QueryWrapper<>();
                        skuWrapper.eq("merchant_id", merchant.getId());
                        skuWrapper.eq("name", request.getName());
                        skuWrapper.last("LIMIT 1");
                        ProductSkus sku = productSkusMapper.selectOne(skuWrapper);

                        if (sku != null) {
                            // 自动从SKU创建商品档案
                            product = new Products();
                            product.setMerchantId(merchant.getId());
                            product.setName(request.getName());
                            product.setOriginalPrice(sku.getOriginalPrice());
                            product.setCurrentPrice(sku.getCurrentPrice());
                            product.setStock(sku.getStock());
                            product.setManufactureDate(sku.getProductionDate());
                            product.setExpiryDate(sku.getExpiryDate());
                            if (sku.getBatchNumber() != null && !sku.getBatchNumber().isEmpty()) {
                                product.setBatchNumber(sku.getBatchNumber());
                            }
                            product.setHasSkus(true);
                            product.setStatus("on_sale");
                                                        productsMapper.insert(product);
                            isNewProduct = true;

                            // 将SKU的product_id更新为新创建的商品ID
                            sku.setProductId(product.getId());
                            productSkusMapper.updateById(sku);
                        } else {
                            return Result.error("商品不存在，请先在【库存管理】中入库创建商品档案");
                        }
                    }
                } else {
                    return Result.error("商品不存在");
                }
            } else if (!product.getMerchantId().equals(merchant.getId())) {
                return Result.error("商品不存在");
            }
        } else if (request.getName() != null && !request.getName().isEmpty()) {
            // 尝试查找同名商品（由库存模块创建的档案）
            product = productsMapper.selectOne(
                    new QueryWrapper<Products>()
                            .eq("merchant_id", merchant.getId())
                            .eq("name", request.getName())
                            .last("LIMIT 1")
            );

            if (product == null) {
                // 商品不存在，检查是否有同名的SKU存在（精确匹配name字段）
                QueryWrapper<ProductSkus> skuWrapper = new QueryWrapper<>();
                skuWrapper.eq("merchant_id", merchant.getId());
                skuWrapper.eq("name", request.getName());
                skuWrapper.last("LIMIT 1");
                ProductSkus sku = productSkusMapper.selectOne(skuWrapper);

                if (sku != null) {
                    // 自动从SKU创建商品档案
                    product = new Products();
                    product.setMerchantId(merchant.getId());
                    product.setName(request.getName());
                    product.setOriginalPrice(sku.getOriginalPrice());
                    product.setCurrentPrice(sku.getCurrentPrice());
                    product.setStock(sku.getStock());
                    product.setManufactureDate(sku.getProductionDate());
                    product.setExpiryDate(sku.getExpiryDate());
                    // 只有SKU有批次号时才设置
                    if (sku.getBatchNumber() != null && !sku.getBatchNumber().isEmpty()) {
                        product.setBatchNumber(sku.getBatchNumber());
                    }
                    product.setHasSkus(true);
                    product.setStatus("on_sale");
                                        productsMapper.insert(product);
                    isNewProduct = true;

                    // 重要：将SKU的product_id更新为新创建的商品ID
                    sku.setProductId(product.getId());
                    productSkusMapper.updateById(sku);
                } else {
                    // 商品不存在，需要先在库存管理中入库创建
                    return Result.error("商品不存在，请先在【库存管理】中入库创建商品档案");
                }
            }
        } else {
            return Result.error("请提供商品名称或选择已有商品");
        }

        // 更新商品展示信息
        if (request.getDescription() != null) {
            product.setDescription(request.getDescription());
        }
        if (request.getOriginalPrice() != null) {
            product.setOriginalPrice(request.getOriginalPrice());
        }
        if (request.getCurrentPrice() != null) {
            product.setCurrentPrice(request.getCurrentPrice());
        }
        if (request.getCategoryId() != null) {
            product.setCategoryId(request.getCategoryId());
        }

        // 新增字段
        if (request.getShelfLife() != null) {
            product.setShelfLife(request.getShelfLife());
        }
        if (request.getBatchNumber() != null && !request.getBatchNumber().isEmpty()) {
            product.setBatchNumber(request.getBatchNumber());
        }
        if (request.getUseSuggestedPrice() != null) {
            product.setUseSuggestedPrice(request.getUseSuggestedPrice());
        }
        if (request.getRemainingShipDays() != null) {
            product.setRemainingShipDays(request.getRemainingShipDays());
        }
        if (request.getManufactureDate() != null) {
            product.setManufactureDate(request.getManufactureDate());
        }
        if (request.getExpiryDate() != null) {
            product.setExpiryDate(request.getExpiryDate());
        }

        // 重新计算效期分级
        long remainingDays = pricingService.calculateRemainingDays(product.getExpiryDate());
        product.setExpiryTier(pricingService.determineExpiryTier(remainingDays));
        product.setRemainingDays((int) remainingDays);

        // 计算建议价
        if (product.getShelfLife() != null && product.getOriginalPrice() != null) {
            product.setSuggestedPrice(pricingService.calculateSuggestedPrice(product));
            // 如果启用建议价，则自动应用
            if (Boolean.TRUE.equals(product.getUseSuggestedPrice())) {
                product.setCurrentPrice(product.getSuggestedPrice());
            }
        }

        // 设置为上架状态（但风控验证会检查库存是否充足）
        product.setStatus("on_sale");
        
        // 风控验证（会检查库存和效期）
        var errors = riskControlService.validateForPublishing(product);
        if (!errors.isEmpty()) {
            return Result.error("上架验证失败: " + String.join("; ", errors));
        }

        // 保存更新
        if (product.getId() == null) {
            productsMapper.insert(product);
            isNewProduct = true;
        } else {
            productsMapper.updateById(product);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("id", product.getId());
        result.put("suggestedPrice", product.getSuggestedPrice());
        result.put("created", isNewProduct);
        return Result.success(result);
    }

    // 删除商品图片
    @DeleteMapping("/products/{id}/images")
    public Result<Void> deleteProductImage(@PathVariable Long id, @RequestParam String imageUrl, Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("未登录或登录已过期");
        }
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }

        Products product = productsMapper.selectById(id);
        if (product == null || !product.getMerchantId().equals(merchant.getId())) {
            return Result.error("商品不存在");
        }

        return Result.success();
    }

    // 添加商品图片URL
    @PostMapping("/products/{id}/image-url")
    public Result<Void> addProductImageUrl(@PathVariable Long id, @RequestBody Map<String, String> body, Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("未登录或登录已过期");
        }
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }

        Products product = productsMapper.selectById(id);
        if (product == null || !product.getMerchantId().equals(merchant.getId())) {
            return Result.error("商品不存在");
        }

        product.setImages(ImageJsonUtil.addImage(product.getImages(), body.get("imageUrl").toString()));
        productsMapper.updateById(product);
        return Result.success();
    }

    // 上传商品图片（multipart格式）
    @PostMapping("/products/{id}/upload-image")
    public Result<String> uploadProductImage(@PathVariable Long id, @RequestParam("file") MultipartFile file, Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("未登录或登录已过期");
        }
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }

        Products product = productsMapper.selectById(id);
        if (product == null || !product.getMerchantId().equals(merchant.getId())) {
            return Result.error("商品不存在");
        }

        if (file.isEmpty()) {
            return Result.error("请选择图片");
        }

        try {
            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename != null && originalFilename.contains(".")
                    ? originalFilename.substring(originalFilename.lastIndexOf("."))
                    : ".jpg";
            String newFilename = UUID.randomUUID().toString() + extension;

            String uploadDir = System.getProperty("user.dir") + "/uploads";
            File dir = new File(uploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            File destFile = new File(uploadDir, newFilename);
            file.transferTo(destFile);

            String imageUrl = "/uploads/" + newFilename;

            // 保存图片URL到产品JSON
            product.setImages(ImageJsonUtil.addImage(product.getImages(), imageUrl));
            productsMapper.updateById(product);
            return Result.success(imageUrl);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("上传失败: " + e.getMessage());
        }
    }

    @GetMapping("/orders")
    public Result<Map<String, Object>> orders(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String status,
            Authentication auth
    ) {
        Long userId = (Long) auth.getPrincipal();

        // 获取商家ID
        // 先检查用户是否是客服（客服的merchantId存在Users表中）
        Users currentUser = usersMapper.selectById(userId);
        Long merchantId = null;
        if (currentUser != null && currentUser.getMerchantId() != null) {
            // 客服用户：从Users表获取merchantId
            merchantId = currentUser.getMerchantId();
        } else {
            // 商家用户：从Merchants表获取
            Merchants merchant = merchantsMapper.selectOne(
                    new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
            );
            if (merchant == null) {
                Map<String, Object> data = new HashMap<>();
                data.put("records", new ArrayList<>());
                data.put("total", 0);
                return Result.success(data);
            }
            merchantId = merchant.getId();
        }

        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Orders> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        wrapper.eq("merchant_id", merchantId);
        if (status != null && !status.isEmpty()) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("created_at");

        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Orders> result =
                ordersMapper.selectPage(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, pageSize), wrapper);

        // 为每个订单获取订单明细
        List<Map<String, Object>> records = new ArrayList<>();
        for (Orders order : result.getRecords()) {
            Map<String, Object> orderMap = new HashMap<>();
            orderMap.put("order", order);
            // 显式添加物流信息，确保前端能拿到
            orderMap.put("shippingNo", order.getShippingNo());
            orderMap.put("expressCompany", order.getExpressCompany());
            // 添加收货人信息
            orderMap.put("contactName", order.getContactName());
            orderMap.put("contactPhone", order.getContactPhone());
            orderMap.put("shippingAddress", order.getShippingAddress());

            // 获取订单明细
            List<OrderItems> items = orderItemsMapper.selectList(
                    new QueryWrapper<OrderItems>().eq("order_id", order.getId())
            );

            // 为每个订单明细补充商品信息（临期日）
            List<Map<String, Object>> itemsWithProduct = new ArrayList<>();
            for (OrderItems item : items) {
                Map<String, Object> itemMap = new HashMap<>();
                itemMap.put("id", item.getId());
                itemMap.put("orderId", item.getOrderId());
                itemMap.put("productId", item.getProductId());
                itemMap.put("productName", item.getProductName());
                itemMap.put("price", item.getPrice());
                itemMap.put("quantity", item.getQuantity());
                itemMap.put("remark", item.getRemark());
                itemMap.put("skuId", item.getSkuId());
                itemMap.put("spec", item.getSpec());
                itemMap.put("manufacturer", item.getManufacturer());
                // 补充商品临期信息
                if (item.getProductId() != null) {
                    Products product = productsMapper.selectById(item.getProductId());
                    if (product != null) {
                        itemMap.put("remainingDays", product.getRemainingDays());
                        itemMap.put("expiryDate", product.getExpiryDate());
                    }
                }
                itemsWithProduct.add(itemMap);
            }
            orderMap.put("items", itemsWithProduct);

            // 获取用户信息
            Users user = usersMapper.selectById(order.getUserId());
            orderMap.put("user", user);

            records.add(orderMap);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", result.getTotal());
        return Result.success(data);
    }

    @PostMapping("/register")
    public Result<Void> register(@RequestBody Merchants merchant, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        merchant.setUserId(userId);
        merchant.setApprovalStatus("pending");
        merchantsMapper.insert(merchant);
        return Result.success();
    }

    // 获取退款申请列表（商家）
    @GetMapping("/returns")
    public Result<Map<String, Object>> returns(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type,
            Authentication auth
    ) {
        if (auth == null || auth.getPrincipal() == null) {
            Map<String, Object> data = new HashMap<>();
            data.put("records", new ArrayList<>());
            data.put("total", 0);
            return Result.success(data);
        }
        Long userId = (Long) auth.getPrincipal();

        // 先通过 userId 获取商家ID
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Merchants> merchantWrapper =
            new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        merchantWrapper.eq("user_id", userId).orderByAsc("id").last("LIMIT 1");
        Merchants merchant = merchantsMapper.selectOne(merchantWrapper);
        if (merchant == null) {
            Map<String, Object> data = new HashMap<>();
            data.put("records", new ArrayList<>());
            data.put("total", 0);
            return Result.success(data);
        }
        Long merchantId = merchant.getId();

        // 先获取该商家的所有订单ID
        QueryWrapper<Orders> orderWrapper = new QueryWrapper<>();
        orderWrapper.eq("merchant_id", merchantId);
        orderWrapper.select("id");
        List<Orders> merchantOrders = ordersMapper.selectList(orderWrapper);
        if (merchantOrders.isEmpty()) {
            Map<String, Object> data = new HashMap<>();
            data.put("records", new ArrayList<>());
            data.put("total", 0);
            return Result.success(data);
        }
        List<Long> orderIds = merchantOrders.stream().map(Orders::getId).collect(Collectors.toList());

        // 获取这些订单的退款申请
        QueryWrapper<OrderReturns> returnsWrapper = new QueryWrapper<>();
        returnsWrapper.in("order_id", orderIds);
        if (status != null && !status.isEmpty()) {
            returnsWrapper.eq("status", status);
        }
        if (type != null && !type.isEmpty()) {
            returnsWrapper.eq("type", type);
        }
        returnsWrapper.orderByDesc("created_at");

        com.baomidou.mybatisplus.extension.plugins.pagination.Page<OrderReturns> returnsPage =
            orderReturnsMapper.selectPage(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, pageSize), returnsWrapper);

        // 填充订单和商品信息
        List<Map<String, Object>> resultList = new ArrayList<>();
        for (OrderReturns orderReturn : returnsPage.getRecords()) {
            Orders order = ordersMapper.selectById(orderReturn.getOrderId());
            List<OrderItems> items = orderItemsMapper.selectList(
                new QueryWrapper<OrderItems>().eq("order_id", order.getId())
            );
            Map<String, Object> map = new HashMap<>();

            // 如果退款金额为空，从订单中获取
            if (orderReturn.getAmount() == null && order != null) {
                orderReturn.setAmount(order.getTotalAmount());
            }

            map.put("return", orderReturn);
            map.put("order", order);
            map.put("items", items);
            resultList.add(map);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", resultList);
        data.put("total", returnsPage.getTotal());
        return Result.success(data);
    }

    // 处理退款申请（商家同意/拒绝）
    @PutMapping("/returns/{id}/process")
    public Result<Void> processReturn(@PathVariable Long id, @RequestBody Map<String, String> params) {
        String status = params.get("status");
        String remark = params.get("remark");

        OrderReturns orderReturn = orderReturnsMapper.selectById(id);
        if (orderReturn == null) {
            return Result.error("退款申请不存在");
        }

        orderReturn.setStatus(status);
        if (remark != null && !remark.isEmpty()) {
            orderReturn.setRemark(remark);
        }
        orderReturn.setUpdatedAt(LocalDateTime.now());
        orderReturnsMapper.updateById(orderReturn);

        // 更新订单状态
        Orders order = ordersMapper.selectById(orderReturn.getOrderId());
        if (order != null) {
            if ("approved".equals(status)) {
                // 判断退款类型
                if ("refund".equals(orderReturn.getType())) {
                    // 仅退款：商家同意后直接完成退款
                    order.setStatus("refunded");
                    order.setRefundStatus("completed");
                    // 更新退款申请状态为已完成
                    orderReturn.setStatus("completed");
                    orderReturnsMapper.updateById(orderReturn);

                    // 退还余额（如果是余额支付）
                    if ("balance".equals(order.getPaymentMethod())) {
                        Users user = usersMapper.selectById(orderReturn.getUserId());
                        if (user != null) {
                            BigDecimal balance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
                            user.setBalance(balance.add(orderReturn.getAmount()));
                            usersMapper.updateById(user);
                        }
                    }
                } else {
                    // 退货退款：商家同意，等待顾客寄回商品
                    order.setRefundStatus("approved");
                    // 确保订单状态保持为 refunding，不是 refunded
                    if (!"refunding".equals(order.getStatus())) {
                        order.setStatus("refunding");
                    }
                }
            } else if ("rejected".equals(status)) {
                // 商家拒绝，订单状态恢复已完成
                order.setStatus("completed");
                order.setRefundStatus("rejected");
            }
            ordersMapper.updateById(order);
        }

        // 发送消息通知顾客
        Messages message = new Messages();
        message.setUserId(orderReturn.getUserId());
        message.setType("return_reply");
        message.setCategory("order");
        message.setRelatedId(orderReturn.getId());

        if ("approved".equals(status)) {
            if ("refund".equals(orderReturn.getType())) {
                String payMethodName = getPaymentMethodName(order.getPaymentMethod());
                message.setTitle("仅退款申请已通过");
                message.setContent("您的仅退款申请已通过，退款金额 ¥" + orderReturn.getAmount() + " 已退回" + payMethodName + "，请注意查收！");
            } else {
                message.setTitle("退货退款申请已通过");
                message.setContent("您的退货退款申请已通过，请寄回商品，商家确认收货后将为您退款。");
            }
        } else {
            if ("refund".equals(orderReturn.getType())) {
                message.setTitle("仅退款被拒绝");
                message.setContent("您的仅退款申请被拒绝" + (remark != null && !remark.isEmpty() ? "，原因：" + remark : ""));
            } else {
                message.setTitle("退货退款被拒绝");
                message.setContent("您的退货退款申请被拒绝" + (remark != null && !remark.isEmpty() ? "，原因：" + remark : ""));
            }
        }
        message.setIsRead("unread");
        messagesMapper.insert(message);

        // 发送 WebSocket 实时通知
        webSocketService.sendRefundNotification(orderReturn.getUserId(), message.getTitle(), message.getContent(), orderReturn.getId());

        return Result.success();
    }

    // 商家确认收到退货商品
    @PutMapping("/returns/{id}/confirm")
    public Result<Void> confirmReturnReceive(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();

        // 获取商家信息
        QueryWrapper<Merchants> merchantWrapper = new QueryWrapper<>();
        merchantWrapper.eq("user_id", userId);
        Merchants merchant = merchantsMapper.selectOne(merchantWrapper);
        if (merchant == null) {
            return Result.error("您还不是商家");
        }

        OrderReturns orderReturn = orderReturnsMapper.selectById(id);
        if (orderReturn == null) {
            return Result.error("退货申请不存在");
        }

        // 验证订单属于该商家
        Orders order = ordersMapper.selectById(orderReturn.getOrderId());
        if (order == null || !order.getMerchantId().equals(merchant.getId())) {
            return Result.error("无权操作此退货申请");
        }

        // 确认收货后，完成退款，更新订单状态为已退款
        orderReturn.setStatus("completed");
        orderReturn.setUpdatedAt(LocalDateTime.now());
        orderReturnsMapper.updateById(orderReturn);

        // 更新订单状态为已退款，并退还余额（如果是余额支付）
        // 退还余额（如果是余额支付）
        if ("balance".equals(order.getPaymentMethod())) {
            Users user = usersMapper.selectById(orderReturn.getUserId());
            if (user != null) {
                BigDecimal balance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
                user.setBalance(balance.add(orderReturn.getAmount()));
                usersMapper.updateById(user);
            }
        }
        order.setStatus("refunded");
        order.setRefundStatus("completed");
        ordersMapper.updateById(order);

        // 发送消息通知顾客
        String payMethodName = getPaymentMethodName(order != null ? order.getPaymentMethod() : null);
        Messages message = new Messages();
        message.setUserId(orderReturn.getUserId());
        message.setType("return_reply");
        message.setCategory("order");
        message.setTitle("退款成功");
        message.setContent("您的退货退款已完成，退款金额 ¥" + orderReturn.getAmount() + " 已退回" + payMethodName + "，请注意查收！");
        message.setRelatedId(orderReturn.getId());
        message.setIsRead("unread");
        messagesMapper.insert(message);

        // 发送 WebSocket 实时通知
        webSocketService.sendRefundNotification(orderReturn.getUserId(), message.getTitle(), message.getContent(), orderReturn.getId());

        return Result.success();
    }

    // ===== 客户管理API =====

    // 获取客户列表
    @GetMapping("/customers")
    public Result<Map<String, Object>> getCustomers(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            Authentication auth) {
        Long userId = (Long) auth.getPrincipal();

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            Map<String, Object> data = new HashMap<>();
            data.put("records", new ArrayList<>());
            data.put("total", 0);
            return Result.success(data);
        }
        Long merchantId = merchant.getId();

        // 查询该商家有过订单的客户
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Orders> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        wrapper.eq("merchant_id", merchantId);
        wrapper.select("DISTINCT user_id");
        List<Orders> distinctOrders = ordersMapper.selectList(wrapper);
        Set<Long> customerUserIds = distinctOrders.stream()
                .map(Orders::getUserId)
                .collect(Collectors.toSet());

        if (customerUserIds.isEmpty()) {
            Map<String, Object> data = new HashMap<>();
            data.put("records", new ArrayList<>());
            data.put("total", 0);
            return Result.success(data);
        }

        // 查询客户信息
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Users> userWrapper =
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        userWrapper.in("id", customerUserIds);
        if (keyword != null && !keyword.isEmpty()) {
            userWrapper.and(w -> w.like("username", keyword).or().like("phone", keyword));
        }

        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Users> userPage =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, pageSize);
        com.baomidou.mybatisplus.core.metadata.IPage<Users> userResult =
                usersMapper.selectPage(userPage, userWrapper);

        // 计算每个客户的订单数和消费总额
        List<Map<String, Object>> records = new ArrayList<>();
        for (Users user : userResult.getRecords()) {
            Map<String, Object> customer = new HashMap<>();
            customer.put("id", user.getId());
            customer.put("username", user.getUsername());
            customer.put("phone", user.getPhone());
            customer.put("avatar", user.getAvatar());
            customer.put("createdAt", user.getCreatedAt());

            // 查询该客户的订单数和消费总额
            com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Orders> orderWrapper =
                    new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
            orderWrapper.eq("user_id", user.getId());
            orderWrapper.eq("merchant_id", merchantId);
            List<Orders> customerOrders = ordersMapper.selectList(orderWrapper);

            int orderCount = customerOrders.size();
            double totalSpent = customerOrders.stream()
                    .mapToDouble(o -> o.getTotalAmount() != null ? o.getTotalAmount().doubleValue() : 0)
                    .sum();

            customer.put("orderCount", orderCount);
            customer.put("totalSpent", totalSpent);
            records.add(customer);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", userResult.getTotal());
        return Result.success(data);
    }

    // 获取客户订单
    @GetMapping("/customers/{id}/orders")
    public Result<Map<String, Object>> getCustomerOrders(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }
        Long merchantId = merchant.getId();

        // 查询该客户的订单
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Orders> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        wrapper.eq("user_id", id);
        wrapper.eq("merchant_id", merchantId);
        wrapper.orderByDesc("created_at");
        List<Orders> orders = ordersMapper.selectList(wrapper);

        List<Map<String, Object>> orderList = new ArrayList<>();
        for (Orders order : orders) {
            Map<String, Object> orderMap = new HashMap<>();
            orderMap.put("id", order.getId());
            orderMap.put("orderNo", order.getOrderNo());
            orderMap.put("totalAmount", order.getTotalAmount());
            orderMap.put("status", order.getStatus());
            orderMap.put("createdAt", order.getCreatedAt());
            orderList.add(orderMap);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("orders", orderList);
        return Result.success(data);
    }

    // 获取客户售后记录
    @GetMapping("/customers/{id}/returns")
    public Result<Map<String, Object>> getCustomerReturns(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }
        Long merchantId = merchant.getId();

        // 查询该客户在该商家的售后记录
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<OrderReturns> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        wrapper.eq("user_id", id);
        wrapper.orderByDesc("created_at");
        List<OrderReturns> returns = orderReturnsMapper.selectList(wrapper);

        // 过滤出属于该商家的售后记录
        List<Map<String, Object>> returnList = new ArrayList<>();
        for (OrderReturns orderReturn : returns) {
            Orders order = ordersMapper.selectById(orderReturn.getOrderId());
            if (order != null && merchantId.equals(order.getMerchantId())) {
                Map<String, Object> returnMap = new HashMap<>();
                returnMap.put("id", orderReturn.getId());
                returnMap.put("type", orderReturn.getType());
                returnMap.put("status", orderReturn.getStatus());
                returnMap.put("amount", orderReturn.getAmount());
                returnMap.put("reason", orderReturn.getReason());
                returnMap.put("createdAt", orderReturn.getCreatedAt());
                returnList.add(returnMap);
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("returns", returnList);
        return Result.success(data);
    }

    // ===== 店铺设置API =====

    // 获取店铺设置
    @GetMapping("/settings")
    public Result<Map<String, Object>> getSettings(Authentication auth) {
        Object principal = auth.getPrincipal();
        Long userId;
        try {
            if (principal instanceof Long) {
                userId = (Long) principal;
            } else if (principal instanceof Integer) {
                userId = ((Integer) principal).longValue();
            } else {
                userId = Long.parseLong(principal.toString());
            }
        } catch (Exception e) {
            userId = 1L; // 默认测试用户
        }

        System.out.println("加载设置 - userId: " + userId);

        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );

        System.out.println("加载设置 - merchant: " + (merchant != null ? "id=" + merchant.getId() + ", shopName=" + merchant.getShopName() : "null"));

        Map<String, Object> settings = new HashMap<>();
        if (merchant != null) {
            settings.put("shopName", merchant.getShopName() != null ? merchant.getShopName() : "");
            settings.put("description", merchant.getDescription() != null ? merchant.getDescription() : "");
            settings.put("phone", merchant.getPhone() != null ? merchant.getPhone() : "");
            settings.put("email", merchant.getEmail() != null ? merchant.getEmail() : "");
            settings.put("address", merchant.getAddress() != null ? merchant.getAddress() : "");
            settings.put("businessHours", merchant.getBusinessHours() != null ? merchant.getBusinessHours() : "");
            settings.put("returnName", merchant.getReturnName());
            settings.put("returnPhone", merchant.getReturnPhone());
            settings.put("returnAddress", merchant.getReturnAddress());
            settings.put("shopLogo", merchant.getShopLogo() != null ? merchant.getShopLogo() : "");
        } else {
            settings.put("shopName", "");
            settings.put("description", "");
            settings.put("phone", "");
            settings.put("email", "");
            settings.put("address", "");
            settings.put("businessHours", "");
            settings.put("returnName", "");
            settings.put("returnPhone", "");
            settings.put("returnAddress", "");
            settings.put("shopLogo", "");
        }

        return Result.success(settings);
    }

    // 更新店铺设置
    @PutMapping("/settings")
    public Result<Void> updateSettings(@RequestBody Map<String, String> params, Authentication auth) {
        try {
            Object principal = auth.getPrincipal();
            Long userId;
            if (principal instanceof Long) {
                userId = (Long) principal;
            } else if (principal instanceof Integer) {
                userId = ((Integer) principal).longValue();
            } else {
                userId = Long.parseLong(principal.toString());
            }

            System.out.println("保存设置 - userId: " + userId);
            System.out.println("保存设置 - params: " + params);

            Merchants merchant = merchantsMapper.selectOne(
                    new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
            );

            System.out.println("保存设置 - 查询结果 merchant: " + (merchant != null ? "id=" + merchant.getId() : "null"));

            // 如果商家记录不存在，则创建一个
            if (merchant == null) {
                System.out.println("保存设置 - 商家记录不存在，创建新的");
                merchant = new Merchants();
                merchant.setUserId(userId);
                merchant.setApprovalStatus("approved");
                merchant.setStatus("active");
                merchantsMapper.insert(merchant);
                System.out.println("保存设置 - 插入后的ID: " + merchant.getId());
                // 重新查询获取完整对象
                merchant = merchantsMapper.selectOne(
                        new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
                );
                System.out.println("保存设置 - 重新查询: id=" + merchant.getId());
            }

            if (params.containsKey("shopName")) {
                merchant.setShopName(params.get("shopName"));
            }
            if (params.containsKey("description")) {
                merchant.setDescription(params.get("description"));
            }
            if (params.containsKey("phone")) {
                merchant.setPhone(params.get("phone"));
            }
            if (params.containsKey("email")) {
                merchant.setEmail(params.get("email"));
            }
            if (params.containsKey("address")) {
                merchant.setAddress(params.get("address"));
            }
            if (params.containsKey("businessHours")) {
                merchant.setBusinessHours(params.get("businessHours"));
            }
            if (params.containsKey("shopLogo")) {
                merchant.setShopLogo(params.get("shopLogo"));
            }
            // 使用 update wrapper 方式更新，直接从 params 取值避免 MyBatis-Plus 代理对象问题
            com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<Merchants> updateWrapper = new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<>();
            updateWrapper.eq("id", merchant.getId());
            updateWrapper.set("shop_name", params.get("shopName"));
            updateWrapper.set("description", params.get("description"));
            updateWrapper.set("phone", params.get("phone"));
            updateWrapper.set("email", params.get("email"));
            updateWrapper.set("address", params.get("address"));
            updateWrapper.set("business_hours", params.get("businessHours"));
            updateWrapper.set("return_name", params.get("returnName"));
            updateWrapper.set("return_phone", params.get("returnPhone"));
            updateWrapper.set("return_address", params.get("returnAddress"));
            updateWrapper.set("shop_logo", params.get("shopLogo"));

            merchantsMapper.update(null, updateWrapper);

            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("保存失败: " + e.getMessage());
        }
    }

    // 上传店铺Logo
    @PostMapping("/settings/logo")
    public Result<String> uploadLogo(@RequestParam("file") MultipartFile file, Authentication auth) {
        try {
            Object principal = auth.getPrincipal();
            Long userId;
            if (principal instanceof Long) {
                userId = (Long) principal;
            } else if (principal instanceof Integer) {
                userId = ((Integer) principal).longValue();
            } else {
                userId = Long.parseLong(principal.toString());
            }

            if (file.isEmpty()) {
                return Result.error("请选择图片");
            }

            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            String newFilename = UUID.randomUUID().toString() + extension;

            String uploadDir = System.getProperty("user.dir") + "/uploads";
            File dir = new File(uploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            File destFile = new File(uploadDir, newFilename);
            file.transferTo(destFile);

            String imageUrl = "/uploads/" + newFilename;
            return Result.success(imageUrl);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("上传失败: " + e.getMessage());
        }
    }

    // ===== 统计API =====

    // 获取销售趋势
    @GetMapping("/stats/sales-trend")
    public Result<Map<String, Object>> getSalesTrend(
            @RequestParam(required = false) Integer days,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            Authentication auth) {
        Long userId = (Long) auth.getPrincipal();

        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }
        Long merchantId = merchant.getId();

        // 计算日期范围
        int queryDays = 7;
        if (days != null && days > 0) {
            queryDays = days;
        }
        LocalDate today = LocalDate.now();
        LocalDate queryStart = today.minusDays(queryDays - 1);
        LocalDate queryEnd = today;

        // 如果传入了自定义日期范围，优先使用
        if (startDate != null && !startDate.isEmpty()) {
            queryStart = LocalDate.parse(startDate);
        }
        if (endDate != null && !endDate.isEmpty()) {
            queryEnd = LocalDate.parse(endDate);
        }

        LocalDateTime startDateTime = queryStart.atStartOfDay();

        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Orders> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        wrapper.eq("merchant_id", merchantId);
        wrapper.ge("created_at", startDateTime);
        wrapper.le("created_at", queryEnd.atTime(23, 59, 59));
        // 只统计已完成的订单（顾客确认收货后）
        wrapper.eq("status", "completed");
        List<Orders> orders = ordersMapper.selectList(wrapper);

        // 按日期分组
        Map<String, Double> salesByDate = new HashMap<>();
        Map<String, Integer> ordersByDate = new HashMap<>();
        for (Orders order : orders) {
            String date = order.getCreatedAt().toLocalDate().toString();
            salesByDate.merge(date, order.getTotalAmount() != null ? order.getTotalAmount().doubleValue() : 0.0, Double::sum);
            ordersByDate.merge(date, 1, Integer::sum);
        }

        // 生成日期列表
        List<String> dates = new ArrayList<>();
        List<Double> sales = new ArrayList<>();
        List<Integer> orderCounts = new ArrayList<>();
        List<Double> avgPrices = new ArrayList<>();
        for (LocalDate date = queryStart; !date.isAfter(queryEnd); date = date.plusDays(1)) {
            String dateStr = date.toString();
            dates.add(dateStr);
            double daySales = salesByDate.getOrDefault(dateStr, 0.0);
            int dayOrders = ordersByDate.getOrDefault(dateStr, 0);
            sales.add(daySales);
            orderCounts.add(dayOrders);
            // 计算客单价
            avgPrices.add(dayOrders > 0 ? daySales / dayOrders : 0.0);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("dates", dates);
        data.put("sales", sales);
        data.put("orderCounts", orderCounts);
        data.put("avgPrices", avgPrices);
        return Result.success(data);
    }

    // 获取订单状态分布
    @GetMapping("/stats/order-status")
    public Result<Map<String, Object>> getOrderStatus(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();

        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }
        Long merchantId = merchant.getId();

        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Orders> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        wrapper.eq("merchant_id", merchantId);
        List<Orders> orders = ordersMapper.selectList(wrapper);

        Map<String, Integer> statusCount = new HashMap<>();
        statusCount.put("pendingPayment", 0);
        statusCount.put("pendingShipment", 0);
        statusCount.put("completed", 0);
        statusCount.put("cancelled", 0);

        for (Orders order : orders) {
            String status = order.getStatus();
            if ("pending_payment".equals(status)) {
                statusCount.merge("pendingPayment", 1, Integer::sum);
            } else if ("pending_shipment".equals(status)) {
                statusCount.merge("pendingShipment", 1, Integer::sum);
            } else if ("completed".equals(status)) {
                statusCount.merge("completed", 1, Integer::sum);
            } else if ("cancelled".equals(status) || "refunded".equals(status)) {
                statusCount.merge("cancelled", 1, Integer::sum);
            }
        }

        return Result.success((Map<String, Object>) (Map<?, ?>) statusCount);
    }

    // 获取热销商品
    @GetMapping("/stats/hot-products")
    public Result<Map<String, Object>> getHotProducts(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();

        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }
        Long merchantId = merchant.getId();

        // 先获取该商家的所有商品ID
        QueryWrapper<Products> productWrapper = new QueryWrapper<>();
        productWrapper.eq("merchant_id", merchantId);
        productWrapper.select("id");
        List<Products> merchantProducts = productsMapper.selectList(productWrapper);
        List<Long> merchantProductIds = merchantProducts.stream().map(Products::getId).collect(Collectors.toList());

        if (merchantProductIds.isEmpty()) {
            Map<String, Object> data = new HashMap<>();
            data.put("products", new ArrayList<>());
            return Result.success(data);
        }

        // 查询该商家商品的订单项
        QueryWrapper<OrderItems> itemWrapper = new QueryWrapper<>();
        itemWrapper.in("product_id", merchantProductIds);
        List<OrderItems> items = orderItemsMapper.selectList(itemWrapper);

        // 统计每个商品的销量
        Map<Long, Integer> productSales = new HashMap<>();
        for (OrderItems item : items) {
            productSales.merge(item.getProductId(), item.getQuantity(), Integer::sum);
        }

        // 按销量排序，取前10
        List<Map.Entry<Long, Integer>> sorted = productSales.entrySet().stream()
                .sorted(Map.Entry.<Long, Integer>comparingByValue().reversed())
                .limit(10)
                .collect(Collectors.toList());

        List<Map<String, Object>> products = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : sorted) {
            Products product = productsMapper.selectById(entry.getKey());
            if (product != null) {
                Map<String, Object> productMap = new HashMap<>();
                productMap.put("id", product.getId());
                productMap.put("name", product.getName());
                productMap.put("sales", entry.getValue());
                products.add(productMap);
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("products", products);
        return Result.success(data);
    }

    // 获取首页统计数据
    @GetMapping("/stats/summary")
    public Result<Map<String, Object>> getStatsSummary(Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("用户未登录");
        }

        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }
        Long merchantId = merchant.getId();

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().plusDays(1).atStartOfDay();

        // 今日销售额
        QueryWrapper<Orders> todayWrapper = new QueryWrapper<>();
        todayWrapper.eq("merchant_id", merchantId);
        todayWrapper.eq("status", "completed");
        todayWrapper.ge("updated_at", todayStart);
        todayWrapper.lt("updated_at", todayEnd);
        List<Orders> todayOrders = ordersMapper.selectList(todayWrapper);
        double todaySales = todayOrders.stream().mapToDouble(o -> o.getTotalAmount() != null ? o.getTotalAmount().doubleValue() : 0).sum();

        // 今日订单数
        long todayOrderCount = todayOrders.size();

        // 待发货订单数
        QueryWrapper<Orders> pendingShipWrapper = new QueryWrapper<>();
        pendingShipWrapper.eq("merchant_id", merchantId);
        pendingShipWrapper.eq("status", "pending_shipment");
        long pendingShipCount = ordersMapper.selectCount(pendingShipWrapper);

        // 昨日数据用于对比
        LocalDateTime yesterdayStart = LocalDate.now().minusDays(1).atStartOfDay();
        LocalDateTime yesterdayEnd = todayStart;
        QueryWrapper<Orders> yesterdayWrapper = new QueryWrapper<>();
        yesterdayWrapper.eq("merchant_id", merchantId);
        yesterdayWrapper.eq("status", "completed");
        yesterdayWrapper.ge("updated_at", yesterdayStart);
        yesterdayWrapper.lt("updated_at", yesterdayEnd);
        List<Orders> yesterdayOrders = ordersMapper.selectList(yesterdayWrapper);
        double yesterdaySales = yesterdayOrders.stream().mapToDouble(o -> o.getTotalAmount() != null ? o.getTotalAmount().doubleValue() : 0).sum();

        // 计算销售额趋势
        double salesTrend = 0;
        if (yesterdaySales > 0) {
            salesTrend = ((todaySales - yesterdaySales) / yesterdaySales) * 100;
        }

        // 客单价
        double avgOrderValue = todayOrderCount > 0 ? todaySales / todayOrderCount : 0;

        // 未读消息数
        QueryWrapper<Messages> msgWrapper = new QueryWrapper<>();
        msgWrapper.eq("user_id", userId);
        msgWrapper.eq("is_read", 0);
        long unreadMessages = messagesMapper.selectCount(msgWrapper);

        Map<String, Object> data = new HashMap<>();
        data.put("todaySales", Math.round(todaySales * 100) / 100.0);
        data.put("todayOrders", todayOrderCount);
        data.put("pendingShipments", pendingShipCount);
        data.put("avgOrderValue", Math.round(avgOrderValue * 100) / 100.0);
        data.put("salesTrend", Math.round(salesTrend * 10) / 10.0);
        data.put("goodRate", 0.0);
        data.put("unreadMessages", unreadMessages);
        data.put("shopName", merchant.getShopName());

        return Result.success(data);
    }

    // 获取未读消息数量
    @GetMapping("/messages/unread-count")
    public Result<Long> getUnreadMessageCount(Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("用户未登录");
        }

        QueryWrapper<Messages> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.eq("is_read", "unread");
        long count = messagesMapper.selectCount(wrapper);

        return Result.success(count);
    }

    // ==================== 客服员工管理 ====================

    // 获取当前商家的客服员工列表
    @GetMapping("/employees")
    public Result<Map<String, Object>> getEmployees(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("用户未登录");
        }

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            Map<String, Object> data = new HashMap<>();
            data.put("records", new ArrayList<>());
            data.put("total", 0);
            return Result.success(data);
        }
        Long merchantId = merchant.getId();

        // 查询该商家的客服员工
        QueryWrapper<Users> wrapper = new QueryWrapper<>();
        wrapper.eq("role", "cs");
        wrapper.eq("merchant_id", merchantId);
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like("username", keyword).or().like("nickname", keyword).or().like("phone", keyword));
        }
        if (status != null) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("created_at");

        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Users> pageResult =
                usersMapper.selectPage(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, pageSize), wrapper);

        List<Map<String, Object>> records = new ArrayList<>();
        for (Users user : pageResult.getRecords()) {
            Map<String, Object> emp = new HashMap<>();
            emp.put("id", user.getId());
            emp.put("username", user.getUsername());
            emp.put("nickname", user.getNickname());
            emp.put("csNumber", user.getCsNumber());
            emp.put("phone", user.getPhone());
            emp.put("email", user.getEmail());
            emp.put("avatar", user.getAvatar());
            emp.put("status", user.getStatus());
            emp.put("createdAt", user.getCreatedAt());
            emp.put("bio", user.getBio());
            emp.put("skills", user.getSkills());
            records.add(emp);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", pageResult.getTotal());
        return Result.success(data);
    }

    // 添加客服员工（商家创建客服账号）
    @PostMapping("/employees")
    public Result<Void> addEmployee(@RequestBody Map<String, String> params, Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("用户未登录");
        }

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }
        Long merchantId = merchant.getId();

        String username = params.get("username");
        String password = params.get("password");
        String nickname = params.get("nickname");
        String csNumber = params.get("csNumber");
        String email = params.get("email");

        if (username == null || username.trim().isEmpty()) {
            return Result.error("用户名不能为空");
        }
        if (password == null || password.trim().isEmpty()) {
            return Result.error("密码不能为空");
        }

        // 检查用户名是否已存在
        Users existUser = usersMapper.selectOne(
                new QueryWrapper<Users>().eq("username", username)
        );
        if (existUser != null) {
            return Result.error("用户名已存在");
        }

        // 创建客服用户
        Users employee = new Users();
        employee.setUsername(username);
        employee.setPassword(passwordEncoder.encode(password));
        employee.setRole("cs");
        employee.setNickname(nickname);
        employee.setCsNumber(csNumber);
        employee.setEmail(email);
        employee.setStatus(1);
        employee.setMerchantId(merchantId);
        employee.setCreatedAt(LocalDateTime.now());
        usersMapper.insert(employee);

        // 创建客服申请记录（设置为approved，这样客服就可以直接登录）
        CsApplications csApp = new CsApplications();
        csApp.setUserId(employee.getId());
        csApp.setRealName(nickname != null ? nickname : username);
        csApp.setPhone(csNumber);
        csApp.setEmail(email);
        csApp.setApprovalStatus("approved");
        csApp.setCreatedAt(LocalDateTime.now());
        csApp.setUpdatedAt(LocalDateTime.now());
        csApplicationsMapper.insert(csApp);

        return Result.success();
    }

    // 更新客服员工信息
    @PutMapping("/employees/{id}")
    public Result<Void> updateEmployee(@PathVariable Long id, @RequestBody Map<String, String> params, Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("用户未登录");
        }

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }
        Long merchantId = merchant.getId();

        // 查询员工
        Users employee = usersMapper.selectById(id);
        if (employee == null) {
            return Result.error("员工不存在");
        }
        // 验证是否是该商家的员工
        if (!merchantId.equals(employee.getMerchantId())) {
            return Result.error("无权操作此员工");
        }

        // 更新字段
        if (params.containsKey("nickname")) {
            employee.setNickname(params.get("nickname"));
        }
        if (params.containsKey("csNumber")) {
            employee.setCsNumber(params.get("csNumber"));
        }
        if (params.containsKey("email")) {
            employee.setEmail(params.get("email"));
        }
        if (params.containsKey("status")) {
            employee.setStatus(Integer.parseInt(params.get("status")));
        }
        if (params.containsKey("password") && params.get("password") != null && !params.get("password").isEmpty()) {
            employee.setPassword(passwordEncoder.encode(params.get("password")));
        }

        usersMapper.updateById(employee);

        return Result.success();
    }

    // 删除客服员工
    @DeleteMapping("/employees/{id}")
    public Result<Void> deleteEmployee(@PathVariable Long id, Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("用户未登录");
        }

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }
        Long merchantId = merchant.getId();

        // 查询员工
        Users employee = usersMapper.selectById(id);
        if (employee == null) {
            return Result.error("员工不存在");
        }
        // 验证是否是该商家的员工
        if (!merchantId.equals(employee.getMerchantId())) {
            return Result.error("无权操作此员工");
        }

        // 删除员工及其客服申请记录
        csApplicationsMapper.delete(new QueryWrapper<CsApplications>().eq("user_id", id));
        usersMapper.deleteById(id);

        return Result.success();
    }

    // ==================== 商家审核客服申请 ====================

    // 获取待商家审核的客服入驻申请列表
    @GetMapping("/cs-applications")
    public Result<Map<String, Object>> getCsApplications(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String status,
            Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("用户未登录");
        }

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            Map<String, Object> data = new HashMap<>();
            data.put("records", new ArrayList<>());
            data.put("total", 0);
            return Result.success(data);
        }
        Long merchantId = merchant.getId();

        // 查询申请本商家的客服申请（数据隔离：只能看到本商家的申请）
        QueryWrapper<CsApplications> wrapper = new QueryWrapper<>();
        wrapper.eq("merchant_id", merchantId);
        // 按商家审核状态筛选
        if (status != null && !status.isEmpty()) {
            wrapper.eq("merchant_approved", status);
        }
        wrapper.orderByDesc("created_at");

        com.baomidou.mybatisplus.extension.plugins.pagination.Page<CsApplications> pageResult =
                csApplicationsMapper.selectPage(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, pageSize), wrapper);

        List<Map<String, Object>> records = new ArrayList<>();
        for (CsApplications csApp : pageResult.getRecords()) {
            Map<String, Object> app = new HashMap<>();
            app.put("id", csApp.getId());
            app.put("userId", csApp.getUserId());
            app.put("realName", csApp.getRealName());
            app.put("phone", csApp.getPhone());
            app.put("email", csApp.getEmail());
            app.put("experience", csApp.getExperience());
            app.put("approvalStatus", csApp.getApprovalStatus());
            app.put("merchantApproved", csApp.getMerchantApproved());
            app.put("createdAt", csApp.getCreatedAt());

            // 获取申请人用户信息
            Users user = usersMapper.selectById(csApp.getUserId());
            if (user != null) {
                app.put("username", user.getUsername());
                app.put("avatar", user.getAvatar());
                app.put("csNumber", user.getCsNumber());
                app.put("nickname", user.getNickname());
                app.put("bio", user.getBio());
                app.put("skills", user.getSkills());
            }
            // 获取证件照片
            app.put("photo", csApp.getPhoto());
            app.put("idCard", csApp.getIdCard());

            records.add(app);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", pageResult.getTotal());
        return Result.success(data);
    }

    // 商家审核客服申请（通过/拒绝）
    @PutMapping("/cs-applications/{id}/approve")
    public Result<Void> approveCsApplication(
            @PathVariable Long id,
            @RequestBody Map<String, String> params,
            Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("用户未登录");
        }

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }
        Long merchantId = merchant.getId();

        // 查询申请
        CsApplications csApp = csApplicationsMapper.selectById(id);
        if (csApp == null) {
            return Result.error("申请记录不存在");
        }
        // 验证是否申请本商家
        if (!merchantId.equals(csApp.getMerchantId())) {
            return Result.error("无权操作此申请");
        }
        // 管理员未通过审核
        if (!"approved".equals(csApp.getApprovalStatus())) {
            return Result.error("管理员尚未通过审核");
        }

        String approved = params.get("approved"); // "approved" or "rejected"
        csApp.setMerchantApproved(approved);
        csApp.setUpdatedAt(LocalDateTime.now());
        csApplicationsMapper.updateById(csApp);

        // 更新用户的 merchantId
        Users user = usersMapper.selectById(csApp.getUserId());
        if (user != null && "approved".equals(approved)) {
            user.setMerchantId(merchantId);
            usersMapper.updateById(user);
        }

        // 通知客服审核结果
        Messages message = new Messages();
        message.setUserId(csApp.getUserId());
        message.setType("merchant_approval");
        message.setCategory("cs");
        message.setRelatedId(csApp.getId());
        message.setIsRead("unread");

        if ("approved".equals(approved)) {
            message.setTitle("商家审核已通过");
            message.setContent("恭喜！商家已审核通过您的入驻申请，您现在可以登录客服端开始工作了。");
        } else {
            message.setTitle("商家审核未通过");
            message.setContent("很遗憾，商家拒绝了您的入驻申请。如有疑问请联系平台客服。");
        }
        messagesMapper.insert(message);

        return Result.success();
    }

    // 分配/更新客服工号
    @PutMapping("/cs/{userId}/cs-number")
    public Result<Void> assignCsNumber(
            @PathVariable Long userId,
            @RequestBody Map<String, String> params,
            Authentication auth) {
        Long loginUserId = extractUserId(auth);
        if (loginUserId == null) {
            return Result.error("用户未登录");
        }

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", loginUserId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }
        Long merchantId = merchant.getId();

        // 查询用户
        Users user = usersMapper.selectById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }

        // 验证该用户是否属于本商家
        if (!merchantId.equals(user.getMerchantId())) {
            return Result.error("无权操作此用户");
        }

        String csNumber = params.get("csNumber");
        if (csNumber == null || csNumber.trim().isEmpty()) {
            return Result.error("工号不能为空");
        }

        user.setCsNumber(csNumber.trim());
        usersMapper.updateById(user);

        return Result.success();
    }

    // ==================== 库存管理 API ====================

    // 获取库存列表
    @GetMapping("/inventory")
    public Result<Map<String, Object>> getInventory(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("用户未登录");
        }

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            Map<String, Object> data = new HashMap<>();
            data.put("records", new ArrayList<>());
            data.put("total", 0);
            return Result.success(data);
        }
        Long merchantId = merchant.getId();

        // 构建查询条件
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Products> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        wrapper.eq("merchant_id", merchantId);

        // 关键字搜索
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like("name", keyword).or().like("batch_number", keyword));
        }

        // 分类筛选
        if (categoryId != null) {
            wrapper.eq("category_id", categoryId);
        }


        wrapper.orderByDesc("updated_at");

        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Products> pageResult =
                productsMapper.selectPage(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, pageSize), wrapper);

        List<Map<String, Object>> records = new ArrayList<>();
        for (Products product : pageResult.getRecords()) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", product.getId());
            item.put("name", product.getName());
            item.put("sku", "规格" + String.format("%04d", product.getId()));
            item.put("batchNumber", product.getBatchNumber());
            item.put("manufactureDate", product.getManufactureDate());
            item.put("expiryDate", product.getExpiryDate());
            item.put("stock", product.getStock() != null ? product.getStock() : 0);
            item.put("remainingDays", product.getRemainingDays());
            item.put("updatedAt", product.getUpdatedAt());
            item.put("categoryId", product.getCategoryId());

            // 获取商品首图
            List<Map<String, Object>> images = ImageJsonUtil.parseImages(product.getImages());
            if (images.size() > 0) {
                item.put("imageUrl", (String) images.get(0).get("imageUrl"));
            }

            records.add(item);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", pageResult.getTotal());
        return Result.success(data);
    }

    // 获取库存统计
    @GetMapping("/inventory/stats")
    public Result<Map<String, Object>> getInventoryStats(Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("用户未登录");
        }

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.success(new HashMap<>());
        }
        Long merchantId = merchant.getId();

        // 总SKU数（库存商品种类数，每个批次/SKU算一个）
        QueryWrapper<ProductSkus> skuWrapper = new QueryWrapper<>();
        skuWrapper.eq("merchant_id", merchantId);
        long totalSkus = productSkusMapper.selectCount(skuWrapper);

        // 临期SKU数（剩余天数 <= 30天）
        QueryWrapper<ProductSkus> expiringSkuWrapper = new QueryWrapper<>();
        expiringSkuWrapper.eq("merchant_id", merchantId);
        expiringSkuWrapper.apply("expiry_date IS NOT NULL AND DATEDIFF(expiry_date, CURDATE()) <= 30 AND DATEDIFF(expiry_date, CURDATE()) > 0");
        long expiringCount = productSkusMapper.selectCount(expiringSkuWrapper);

        // 计算本月周转率（销售数量/平均库存）
        List<Long> productIds = productsMapper.selectList(new QueryWrapper<Products>().eq("merchant_id", merchantId).select("id"))
                .stream().map(Products::getId).collect(Collectors.toList());
        List<OrderItems> monthSales = new ArrayList<>();
        if (!productIds.isEmpty()) {
            QueryWrapper<OrderItems> orderItemsWrapper = new QueryWrapper<>();
            orderItemsWrapper.in("product_id", productIds);
            monthSales = orderItemsMapper.selectList(orderItemsWrapper);
        }
        // 简化计算：销售订单项数量 / SKU种类数
        double turnoverRate = totalSkus > 0 ? Math.round((double) monthSales.size() / totalSkus * 10) / 10.0 : 0;

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalProducts", totalSkus);
        stats.put("expiringCount", expiringCount);
        stats.put("turnoverRate", turnoverRate);

        return Result.success(stats);
    }

    // 入库操作
    // 核心逻辑：库存管理是商品档案的唯一创建入口
    // 如果没有productId但有name，则创建新商品档案
    // 支持规格(spec)和厂家(manufacturer)维度创建SKU
    @PostMapping("/inventory/in")
    public Result<Map<String, Object>> inventoryIn(@RequestBody Map<String, Object> params, Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("用户未登录");
        }

        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }

        Long productId = params.get("productId") != null ? Long.parseLong(params.get("productId").toString()) : null;
        String name = params.get("name") != null ? params.get("name").toString() : null;
        Long categoryId = params.get("categoryId") != null ? Long.parseLong(params.get("categoryId").toString()) : null;
        Integer quantity = params.get("quantity") != null ? Integer.parseInt(params.get("quantity").toString()) : 0;
        String batchNumber = params.get("batchNumber") != null ? params.get("batchNumber").toString() : null;
        String manufactureDateStr = params.get("manufactureDate") != null ? params.get("manufactureDate").toString() : null;
        String expiryDateStr = params.get("expiryDate") != null ? params.get("expiryDate").toString() : null;
        // SKU相关参数
        String spec = params.get("spec") != null ? params.get("spec").toString() : null;
        String specUnit = params.get("specUnit") != null ? params.get("specUnit").toString() : null;
        String manufacturer = params.get("manufacturer") != null ? params.get("manufacturer").toString() : null;
        String factoryManufacturer = params.get("factoryManufacturer") != null ? params.get("factoryManufacturer").toString() : null;
        BigDecimal price = params.get("price") != null ? new BigDecimal(params.get("price").toString()) : null;

        // 批次信息预处理（用于SKU）
        LocalDate manufactureDate = null;
        LocalDate expiryDate = null;
        if (manufactureDateStr != null && !manufactureDateStr.isEmpty()) {
            manufactureDate = LocalDate.parse(manufactureDateStr);
        }
        if (expiryDateStr != null && !expiryDateStr.isEmpty()) {
            expiryDate = LocalDate.parse(expiryDateStr);
        }

        if (quantity <= 0) {
            return Result.error("入库数量必须大于0");
        }

        // 校验：禁止入库已过期的食品
        if (expiryDate != null && !expiryDate.isAfter(LocalDate.now())) {
            return Result.error("入库失败，该食品已过期");
        }

        Products product = null;

        // 如果有productId，使用已有商品
        if (productId != null) {
            product = productsMapper.selectById(productId);
            if (product == null) {
                return Result.error("商品不存在");
            }
            if (!product.getMerchantId().equals(merchant.getId())) {
                return Result.error("无权操作此商品");
            }
        } else if (name != null && !name.isEmpty()) {
            // 新建食品档案时，检查是否已存在同名商品
            Products existProduct = productsMapper.selectOne(
                    new QueryWrapper<Products>()
                            .eq("merchant_id", merchant.getId())
                            .eq("name", name)
                            .last("LIMIT 1")
            );
            if (existProduct != null) {
                return Result.error("已入库过同名称临期食品，不能再通过新建食品档案入库");
            }
            // 同时检查SKU表中是否已有同名食品
            QueryWrapper<ProductSkus> skuNameWrapper = new QueryWrapper<>();
            skuNameWrapper.eq("merchant_id", merchant.getId()).eq("name", name).last("LIMIT 1");
            ProductSkus existSku = productSkusMapper.selectOne(skuNameWrapper);
            if (existSku != null) {
                return Result.error("已入库过同名称临期食品，不能再通过新建食品档案入库");
            }
        } else {
            return Result.error("入库商品必须提供商品名称或选择已有商品");
        }

        // 选择已有食品入库时，从已有SKU继承规格和品牌
        if (product != null && (spec == null || spec.isEmpty() || manufacturer == null || manufacturer.isEmpty())) {
            QueryWrapper<ProductSkus> skuQuery = new QueryWrapper<>();
            skuQuery.eq("product_id", product.getId()).last("LIMIT 1");
            ProductSkus existingSku = productSkusMapper.selectOne(skuQuery);
            if (existingSku != null) {
                spec = existingSku.getSpec();
                specUnit = existingSku.getSpecUnit();
                manufacturer = existingSku.getManufacturer();
                factoryManufacturer = existingSku.getFactoryManufacturer();
            }
        }

        // 如果提供了spec和manufacturer，则创建/更新SKU
        String finalBatchNumber = batchNumber;
        if (spec != null && !spec.isEmpty() && manufacturer != null && !manufacturer.isEmpty()) {
            String skuProductName = (name != null && !name.isEmpty()) ? name : (product != null ? product.getName() : "");

            // 自动生成批次号：如果未提供批次号，且有生产日期，则生成批次号
            if ((finalBatchNumber == null || finalBatchNumber.isEmpty()) && manufactureDate != null) {
                finalBatchNumber = batchNumberService.generateBatchNumber(skuProductName, spec, manufacturer, manufactureDate, merchant.getId());
            }

            // 使用SkuService创建或更新SKU
            SkuRequest skuRequest = new SkuRequest();
            skuRequest.setProductId(product != null ? product.getId() : null);
            skuRequest.setName(skuProductName);
            skuRequest.setSpec(spec);
            skuRequest.setSpecUnit(specUnit);
            skuRequest.setManufacturer(manufacturer);
            skuRequest.setFactoryManufacturer(factoryManufacturer);
            skuRequest.setStock(quantity);
            if (price != null) {
                skuRequest.setOriginalPrice(price);
                skuRequest.setCurrentPrice(price);
            }
            // 设置批次信息
            skuRequest.setBatchNumber(finalBatchNumber);
            if (manufactureDateStr != null && !manufactureDateStr.isEmpty()) {
                skuRequest.setProductionDate(LocalDate.parse(manufactureDateStr));
            }
            if (expiryDateStr != null && !expiryDateStr.isEmpty()) {
                skuRequest.setExpiryDate(LocalDate.parse(expiryDateStr));
            }
            ProductSkus sku = skuService.createOrGetSku(merchant.getId(), skuRequest);

            // 如果没有商品档案，自动创建
            if (product == null) {
                product = new Products();
                product.setMerchantId(merchant.getId());
                product.setCategoryId(categoryId);
                product.setName(skuProductName);
                product.setHasSkus(true);
                product.setStatus("on_sale");
                if (price != null) {
                    product.setOriginalPrice(price);
                    product.setCurrentPrice(price);
                }
                productsMapper.insert(product);
                // 将新product的ID关联到SKU
                sku.setProductId(product.getId());
                productSkusMapper.updateById(sku);
            } else {
                if (product.getHasSkus() == null || !product.getHasSkus()) {
                    product.setHasSkus(true);
                }
            }
        }

        // 只有存在商品档案时才更新
        if (product != null) {
            // 更新批次信息（如果提供）
            LocalDate mfgDate = null;
            LocalDate expDate = null;
            if (batchNumber != null && !batchNumber.isEmpty()) {
                product.setBatchNumber(batchNumber);
            }
            if (manufactureDateStr != null && !manufactureDateStr.isEmpty()) {
                mfgDate = LocalDate.parse(manufactureDateStr);
                product.setManufactureDate(mfgDate);
            }
            if (expiryDateStr != null && !expiryDateStr.isEmpty()) {
                expDate = LocalDate.parse(expiryDateStr);
                product.setExpiryDate(expDate);
                long remainingDays = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), expDate);
                product.setRemainingDays((int) remainingDays);
                product.setExpiryTier(pricingService.determineExpiryTier(remainingDays));
                // 计算总保质期
                if (mfgDate != null) {
                    long shelfLife = java.time.temporal.ChronoUnit.DAYS.between(mfgDate, expDate);
                    product.setShelfLife((int) shelfLife);
                }
            }

            // 如果没有SKU编码且不是SKU模式，则生成简单的SKU
            if ((product.getSku() == null || product.getSku().isEmpty()) && !Boolean.TRUE.equals(product.getHasSkus())) {
                product.setSku(generateSku(merchant.getId(), categoryId, product.getId()));
            }

            // 如果传入了categoryId，更新商品的分类
            if (categoryId != null) {
                product.setCategoryId(categoryId);
            }

            product.setUpdatedAt(LocalDateTime.now());
            productsMapper.updateById(product);
        }

        // 返回商品信息
        Map<String, Object> result = new HashMap<>();
        result.put("spec", spec);
        result.put("manufacturer", manufacturer);
        if (product != null) {
            result.put("id", product.getId());
            result.put("name", product.getName());
        } else {
            result.put("name", name);
            result.put("message", "商品档案未建立，请在商品管理页面添加");
        }
        result.put("created", productId == null);  // 是否新建
        return Result.success(result);
    }

    // 出库操作
    @PostMapping("/inventory/out")
    public Result<Void> inventoryOut(@RequestBody Map<String, Object> params, Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("用户未登录");
        }

        Long productId = params.get("productId") != null ? Long.parseLong(params.get("productId").toString()) : null;
        Long skuId = params.get("skuId") != null ? Long.parseLong(params.get("skuId").toString()) : null;
        Integer quantity = params.get("quantity") != null ? Integer.parseInt(params.get("quantity").toString()) : 0;

        if (productId == null || quantity <= 0) {
            return Result.error("参数错误");
        }

        Products product = productsMapper.selectById(productId);
        if (product == null) {
            return Result.error("商品不存在");
        }

        // 如果有skuId，优先从SKU库存出库
        if (skuId != null) {
            boolean success = skuService.stockOut(skuId, quantity);
            if (!success) {
                return Result.error("规格库存不足");
            }
        } else {
            // 否则从商品库存出库
            int currentStock = product.getStock() != null ? product.getStock() : 0;
            if (currentStock < quantity) {
                return Result.error("库存不足，当前库存: " + currentStock);
            }
            int newStock = currentStock - quantity;
            product.setStock(newStock);
            product.setUpdatedAt(LocalDateTime.now());
            productsMapper.updateById(product);
        }

        return Result.success();
    }

    // 导出库存报表
    @GetMapping("/inventory/export")
    public Result<List<Map<String, Object>>> exportInventory(Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("用户未登录");
        }

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.success(new ArrayList<>());
        }
        Long merchantId = merchant.getId();

        // 查询所有商品
        QueryWrapper<Products> wrapper = new QueryWrapper<>();
        wrapper.eq("merchant_id", merchantId);
        wrapper.orderByDesc("updated_at");
        List<Products> products = productsMapper.selectList(wrapper);

        List<Map<String, Object>> records = new ArrayList<>();
        for (Products product : products) {
            Map<String, Object> item = new HashMap<>();
            item.put("商品名称", product.getName());
            item.put("SKU", "规格" + String.format("%04d", product.getId()));
            item.put("批次号", product.getBatchNumber() != null ? product.getBatchNumber() : "-");
            item.put("保质期至", product.getExpiryDate() != null ? product.getExpiryDate().toString() : "-");
            item.put("库存", product.getStock() != null ? product.getStock() : 0);
            // 库存状态
            String status = "充足";
            if (product.getStock() != null && product.getStock() == 0) {
                status = "缺货";
            }
            item.put("状态", status);
            item.put("最后更新", product.getUpdatedAt() != null ? product.getUpdatedAt().toLocalDate().toString() : "-");

            records.add(item);
        }

        return Result.success(records);
    }

    // ==================== SKU管理 API ====================

    // 获取商家所有SKU（带商品信息，用于库存管理页面）
    @GetMapping("/sku-list")
    public Result<List<Map<String, Object>>> getAllSkus(Authentication auth,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
            new QueryWrapper<Merchants>()
                .eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }

        List<Map<String, Object>> skus = skuService.getAllSkusWithProductInfo(merchant.getId(), keyword, categoryId);
        return Result.success(skus);
    }

    // 获取商品的所有SKU
    @GetMapping("/sku-list/product/{productId}")
    public Result<List<ProductSkus>> getSkusByProductId(@PathVariable Long productId) {
        List<ProductSkus> skus = skuService.getSkusByProductId(productId);
        return Result.success(skus);
    }

    // 删除SKU
    @DeleteMapping("/sku-list/{id}")
    public Result<Void> deleteSku(@PathVariable Long id) {
        skuService.deleteSku(id);
        return Result.success();
    }

    // 禁用/启用员工
    @PutMapping("/employees/{id}/status")
    public Result<Void> updateEmployeeStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Integer> params,
            Authentication auth) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("用户未登录");
        }

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家不存在");
        }
        Long merchantId = merchant.getId();

        // 查询员工
        Users employee = usersMapper.selectById(id);
        if (employee == null) {
            return Result.error("员工不存在");
        }
        if (!merchantId.equals(employee.getMerchantId())) {
            return Result.error("无权操作该员工");
        }

        Integer newStatus = params.get("status");
        if (newStatus == null) {
            return Result.error("状态参数不能为空");
        }

        employee.setStatus(newStatus);
        usersMapper.updateById(employee);

        return Result.success();
    }
}
