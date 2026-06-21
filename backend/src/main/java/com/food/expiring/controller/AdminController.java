package com.food.expiring.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.food.expiring.dto.Result;
import com.food.expiring.entity.*;
import com.food.expiring.mapper.*;
import com.food.expiring.util.ImageJsonUtil;
import com.food.expiring.service.LogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")

public class AdminController {

    private final UsersMapper usersMapper;
    private final MerchantsMapper merchantsMapper;
    private final ProductsMapper productsMapper;
    private final OrdersMapper ordersMapper;
    private final OrderItemsMapper orderItemsMapper;
    private final ProductCategoriesMapper categoryMapper;
    private final AnnouncementsMapper announcementsMapper;
    private final MessagesMapper messagesMapper;
    private final OrderReturnsMapper orderReturnsMapper;
    private final CsApplicationsMapper csApplicationsMapper;
    private final ProductSkusMapper productSkusMapper;
    private final JdbcTemplate jdbcTemplate;
    private final LogService logService;

    public AdminController(UsersMapper usersMapper, MerchantsMapper merchantsMapper,
                        ProductsMapper productsMapper, OrdersMapper ordersMapper,
                        OrderItemsMapper orderItemsMapper,
                        ProductCategoriesMapper categoryMapper, AnnouncementsMapper announcementsMapper,
                        MessagesMapper messagesMapper, OrderReturnsMapper orderReturnsMapper,
                        CsApplicationsMapper csApplicationsMapper,
                        ProductSkusMapper productSkusMapper,
                        JdbcTemplate jdbcTemplate, LogService logService) {
        this.usersMapper = usersMapper;
        this.merchantsMapper = merchantsMapper;
        this.productsMapper = productsMapper;
        this.ordersMapper = ordersMapper;
        this.orderItemsMapper = orderItemsMapper;
        this.categoryMapper = categoryMapper;
        this.announcementsMapper = announcementsMapper;
        this.messagesMapper = messagesMapper;
        this.orderReturnsMapper = orderReturnsMapper;
        this.csApplicationsMapper = csApplicationsMapper;
        this.productSkusMapper = productSkusMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.logService = logService;
    }

    // 获取当前管理员信息的辅助方法
    private Map<String, Object> getAdminInfo(Authentication auth) {
        Map<String, Object> info = new HashMap<>();
        if (auth != null && auth.getPrincipal() != null) {
            String username = auth.getName();
            info.put("username", username);
            info.put("role", "admin");
            // 查找管理员用户ID
            QueryWrapper<Users> wrapper = new QueryWrapper<>();
            wrapper.eq("username", username);
            Users admin = usersMapper.selectOne(wrapper);
            if (admin != null) {
                info.put("userId", admin.getId());
            }
        }
        return info;
    }

    // 获取客户端IP地址
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }

    // 用户管理
    @GetMapping("/users")
    public Result<Map<String, Object>> users(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword
    ) {
        QueryWrapper<Users> wrapper = new QueryWrapper<>();
        wrapper.eq("role", "customer");
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like("username", keyword).or().like("phone", keyword));
        }
        wrapper.orderByDesc("created_at");

        Page<Users> result = usersMapper.selectPage(new Page<>(page, pageSize), wrapper);
        Map<String, Object> data = new HashMap<>();
        data.put("records", result.getRecords());
        data.put("total", result.getTotal());
        return Result.success(data);
    }

    @PutMapping("/users/{id}/status")
    public Result<Void> updateUserStatus(@PathVariable Long id, @RequestParam Integer status,
            @RequestParam(required = false) String reason,
            Authentication auth, HttpServletRequest request) {
        String adminName = auth != null ? auth.getName() : "system";
        String ip = getClientIp(request);

        Users user = usersMapper.selectById(id);
        if (user != null) {
            user.setStatus(status);
            // 当禁用时保存原因，启用时清空原因
            if (status == 0) {
                user.setDisableReason(reason);
            } else {
                user.setDisableReason(null);
            }
            usersMapper.updateById(user);
            // 记录操作日志
            logService.logUserOperation(null, adminName, status == 1 ? "启用" : "禁用",
                    user.getUsername(), "用户账号" + (status == 1 ? "启用" : "禁用"));
        }
        return Result.success();
    }

    // 获取用户消费统计
    @GetMapping("/users/{id}/stats")
    public Result<Map<String, Object>> getUserStats(@PathVariable Long id) {
        Map<String, Object> stats = new HashMap<>();

        // 累计订单数
        QueryWrapper<Orders> orderWrapper = new QueryWrapper<>();
        orderWrapper.eq("user_id", id);
        Long orderCount = ordersMapper.selectCount(orderWrapper);
        stats.put("orderCount", orderCount);

        // 消费总额
        List<Orders> orders = ordersMapper.selectList(orderWrapper);
        double totalSpent = orders.stream()
                .mapToDouble(o -> o.getTotalAmount() != null ? o.getTotalAmount().doubleValue() : 0)
                .sum();
        stats.put("totalSpent", Math.round(totalSpent * 100) / 100.0);

        // 平均客单价
        double avgOrder = orderCount > 0 ? totalSpent / orderCount : 0;
        stats.put("avgOrder", Math.round(avgOrder * 100) / 100.0);

        return Result.success(stats);
    }

    // 获取用户订单列表
    @GetMapping("/users/{id}/orders")
    public Result<Map<String, Object>> getUserOrders(@PathVariable Long id) {
        QueryWrapper<Orders> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", id);
        wrapper.orderByDesc("created_at");
        wrapper.last("LIMIT 10");

        List<Orders> orders = ordersMapper.selectList(wrapper);
        List<Map<String, Object>> records = new ArrayList<>();
        for (Orders order : orders) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", order.getId());
            map.put("orderNo", order.getOrderNo());
            map.put("totalAmount", order.getTotalAmount());
            map.put("status", order.getStatus());
            map.put("createdAt", order.getCreatedAt());
            records.add(map);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        return Result.success(data);
    }

    // 商家管理
    @GetMapping("/merchants")
    public Result<Map<String, Object>> merchants(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String businessStatus,
            @RequestParam(required = false) String keyword
    ) {
        QueryWrapper<Merchants> wrapper = new QueryWrapper<>();
        // 默认只显示已通过审核的商家，待审核/已拒绝的商家只在"注册申请审核"页面显示
        wrapper.eq("approval_status", "approved");
        // 按营业状态筛选
        if (businessStatus != null && !businessStatus.isEmpty()) {
            wrapper.eq("status", businessStatus);
        }
        // 关键词搜索（店铺名称）
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.like("shop_name", keyword.trim());
        }
        wrapper.orderByDesc("created_at");

        Page<Merchants> result = merchantsMapper.selectPage(new Page<>(page, pageSize), wrapper);

        // 关联用户信息
        List<Map<String, Object>> records = new ArrayList<>();
        for (Merchants merchant : result.getRecords()) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", merchant.getId());
            map.put("userId", merchant.getUserId());
            map.put("shopName", merchant.getShopName());
            map.put("shopLogo", merchant.getShopLogo());
            map.put("description", merchant.getDescription());
            map.put("address", merchant.getAddress());
            map.put("phone", merchant.getPhone());
            map.put("email", merchant.getEmail());
            map.put("businessHours", merchant.getBusinessHours());
            map.put("approvalStatus", merchant.getApprovalStatus());
            map.put("status", merchant.getStatus() != null ? merchant.getStatus() : "active");
            map.put("createdAt", merchant.getCreatedAt());
            map.put("licenseImage", merchant.getLicenseImage());
            map.put("contactName", merchant.getContactName());
            Users user = usersMapper.selectById(merchant.getUserId());
            if (user != null) {
                map.put("username", user.getUsername());
                map.put("userStatus", user.getStatus());
            }
            records.add(map);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", result.getTotal());
        return Result.success(data);
    }

    // 获取待审核申请数量（商家 + 客服）
    @GetMapping("/merchants/pending-count")
    public Result<Long> getPendingMerchantCount() {
        QueryWrapper<Merchants> merchantWrapper = new QueryWrapper<>();
        merchantWrapper.eq("approval_status", "pending");
        long merchantCount = merchantsMapper.selectCount(merchantWrapper);

        QueryWrapper<CsApplications> csWrapper = new QueryWrapper<>();
        csWrapper.eq("approval_status", "pending");
        long csCount = csApplicationsMapper.selectCount(csWrapper);

        return Result.success(merchantCount + csCount);
    }

    @PutMapping("/merchants/{id}/approve")
    public Result<Void> approveMerchant(@PathVariable Long id, @RequestParam String status) {
        Merchants merchant = merchantsMapper.selectById(id);
        if (merchant != null) {
            merchant.setApprovalStatus(status);
            // 审核通过时设置商家状态为启用
            if ("approved".equals(status)) {
                merchant.setStatus("active");
            }
            merchantsMapper.updateById(merchant);

            // 审核通过时启用用户账号
            if ("approved".equals(status)) {
                Users user = usersMapper.selectById(merchant.getUserId());
                if (user != null) {
                    user.setStatus(1);
                    usersMapper.updateById(user);
                }
            }
        }
        return Result.success();
    }

    // 商家状态管理（启用/禁用）
    @PutMapping("/merchants/{id}/status")
    public Result<Void> updateMerchantStatus(@PathVariable Long id, @RequestParam String status,
            Authentication auth, HttpServletRequest request) {
        String adminName = auth != null ? auth.getName() : "system";
        String ip = getClientIp(request);

        Merchants merchant = merchantsMapper.selectById(id);
        if (merchant != null) {
            merchant.setStatus(status);
            merchantsMapper.updateById(merchant);

            // 禁用商家时同时禁用用户账号
            Users user = usersMapper.selectById(merchant.getUserId());
            if (user != null) {
                user.setStatus("disabled".equals(status) ? 0 : 1);
                usersMapper.updateById(user);
            }
            // 记录操作日志
            logService.logMerchantStatusChange(null, adminName, merchant.getShopName(), !"disabled".equals(status));
        }
        return Result.success();
    }

    // 客服申请管理
    @GetMapping("/cs-applications")
    public Result<Map<String, Object>> csApplications(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String status
    ) {
        QueryWrapper<CsApplications> wrapper = new QueryWrapper<>();
        if (status != null && !status.isEmpty()) {
            wrapper.eq("approval_status", status);
        }
        wrapper.orderByDesc("created_at");

        Page<CsApplications> result = csApplicationsMapper.selectPage(new Page<>(page, pageSize), wrapper);

        // 关联用户信息
        List<Map<String, Object>> records = new ArrayList<>();
        for (CsApplications csApp : result.getRecords()) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", csApp.getId());
            map.put("userId", csApp.getUserId());
            map.put("realName", csApp.getRealName());
            map.put("idCard", csApp.getIdCard());
            map.put("phone", csApp.getPhone());
            map.put("email", csApp.getEmail());
            map.put("experience", csApp.getExperience());
            map.put("approvalStatus", csApp.getApprovalStatus());
            map.put("createdAt", csApp.getCreatedAt());
            Users user = usersMapper.selectById(csApp.getUserId());
            if (user != null) {
                Map<String, Object> userMap = new HashMap<>();
                userMap.put("id", user.getId());
                userMap.put("username", user.getUsername());
                userMap.put("phone", user.getPhone());
                userMap.put("email", user.getEmail());
                userMap.put("role", user.getRole());
                map.put("user", userMap);
            }
            records.add(map);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", result.getTotal());
        return Result.success(data);
    }

    @PutMapping("/cs-applications/{id}/approve")
    public Result<Void> approveCsApplication(@PathVariable Long id, @RequestParam String status) {
        CsApplications csApp = csApplicationsMapper.selectById(id);
        if (csApp != null) {
            csApp.setApprovalStatus(status);
            csApplicationsMapper.updateById(csApp);

            // 如果通过，修改用户角色为客服
            if ("approved".equals(status)) {
                Users user = usersMapper.selectById(csApp.getUserId());
                if (user != null) {
                    user.setRole("cs");
                    usersMapper.updateById(user);
                }
            }
        }
        return Result.success();
    }

    // 获取所有注册申请（商家和客服统一列表）
    @GetMapping("/register-applications")
    public Result<Map<String, Object>> getAllRegisterApplications(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String keyword
    ) {
        List<Map<String, Object>> allRecords = new ArrayList<>();

        // 获取商家申请
        QueryWrapper<Merchants> merchantWrapper = new QueryWrapper<>();
        if (status != null && !status.isEmpty()) {
            merchantWrapper.eq("approval_status", status);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            merchantWrapper.and(w -> w.like("shop_name", keyword.trim())
                    .or().like("address", keyword.trim()));
        }
        merchantWrapper.orderByDesc("created_at");
        List<Merchants> merchants = merchantsMapper.selectList(merchantWrapper);

        for (Merchants m : merchants) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", m.getId());
            map.put("type", "merchant");
            map.put("approvalStatus", m.getApprovalStatus());
            map.put("createdAt", m.getCreatedAt());
            Users user = usersMapper.selectById(m.getUserId());
            if (user != null) {
                map.put("userId", user.getId());
                map.put("username", user.getUsername());
                map.put("phone", user.getPhone());
                map.put("email", user.getEmail());
            }
            map.put("shopName", m.getShopName());
            map.put("shopLogo", m.getShopLogo());
            map.put("description", m.getDescription());
            map.put("address", m.getAddress());
            map.put("licenseImage", m.getLicenseImage());
            map.put("contactName", m.getContactName());
            allRecords.add(map);
        }

        // 获取客服申请
        QueryWrapper<CsApplications> csWrapper = new QueryWrapper<>();
        if (status != null && !status.isEmpty()) {
            csWrapper.eq("approval_status", status);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            csWrapper.and(w -> w.like("real_name", keyword.trim())
                    .or().like("id_card", keyword.trim()));
        }
        csWrapper.orderByDesc("created_at");
        List<CsApplications> csApps = csApplicationsMapper.selectList(csWrapper);

        for (CsApplications cs : csApps) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", cs.getId());
            map.put("type", "cs");
            map.put("approvalStatus", cs.getApprovalStatus());
            map.put("createdAt", cs.getCreatedAt());
            Users user = usersMapper.selectById(cs.getUserId());
            if (user != null) {
                map.put("userId", user.getId());
                map.put("username", user.getUsername());
                map.put("phone", user.getPhone());
                map.put("email", user.getEmail());
            }
            map.put("realName", cs.getRealName());
            map.put("idCard", cs.getIdCard());
            map.put("experience", cs.getExperience());
            map.put("photo", cs.getPhoto());
            allRecords.add(map);
        }

        // 按角色过滤
        if (role != null && !role.isEmpty()) {
            allRecords.removeIf(r -> !r.get("type").equals(role));
        }

        // 按时间倒序排序
        allRecords.sort((a, b) -> {
            Object aTime = a.get("createdAt");
            Object bTime = b.get("createdAt");
            if (aTime == null) return 1;
            if (bTime == null) return -1;
            return ((LocalDateTime) bTime).compareTo((LocalDateTime) aTime);
        });

        // 分页
        int start = (page - 1) * pageSize;
        int end = Math.min(start + pageSize, allRecords.size());
        List<Map<String, Object>> pageRecords = start < allRecords.size() ? allRecords.subList(start, end) : new ArrayList<>();

        Map<String, Object> data = new HashMap<>();
        data.put("records", pageRecords);
        data.put("total", allRecords.size());
        return Result.success(data);
    }

    // 审核注册申请（商家或客服）
    @PutMapping("/register-applications/{type}/{id}/approve")
    public Result<Void> approveRegisterApplication(
            @PathVariable String type,
            @PathVariable Long id,
            @RequestParam String status,
            @RequestParam(required = false) String remark,
            Authentication auth,
            HttpServletRequest request) {
        // 获取管理员信息
        String adminName = auth != null ? auth.getName() : "system";
        String adminRole = "admin";
        Long adminId = null;
        if (auth != null) {
            QueryWrapper<Users> wrapper = new QueryWrapper<>();
            wrapper.eq("username", adminName);
            Users admin = usersMapper.selectOne(wrapper);
            if (admin != null) adminId = admin.getId();
        }
        String ip = getClientIp(request);

        if ("merchant".equals(type)) {
            Merchants merchant = merchantsMapper.selectById(id);
            if (merchant != null) {
                merchant.setApprovalStatus(status);
                merchantsMapper.updateById(merchant);
                // 如果通过，启用用户账号；如果拒绝，禁用用户账号
                Users user = usersMapper.selectById(merchant.getUserId());
                if (user != null) {
                    if ("approved".equals(status)) {
                        user.setStatus(1);
                    } else if ("rejected".equals(status)) {
                        user.setStatus(0);
                    }
                    usersMapper.updateById(user);
                }
                // 记录操作日志
                logService.logMerchantApproval(adminId, adminName, merchant.getShopName(), "approved".equals(status), remark);
            }
        } else if ("cs".equals(type)) {
            CsApplications csApp = csApplicationsMapper.selectById(id);
            if (csApp != null) {
                csApp.setApprovalStatus(status);
                csApplicationsMapper.updateById(csApp);
                // 如果通过，修改用户角色为客服
                Users user = usersMapper.selectById(csApp.getUserId());
                if (user != null) {
                    if ("approved".equals(status)) {
                        user.setRole("cs");
                    } else if ("rejected".equals(status)) {
                        user.setStatus(0); // 拒绝申请，禁用账号
                    }
                    usersMapper.updateById(user);
                }
                // 记录操作日志
                logService.logCsApproval(adminId, adminName, csApp.getRealName(), "approved".equals(status), remark);
                // 消息通知商家（仅当管理员通过时）
                if ("approved".equals(status) && csApp.getMerchantId() != null) {
                    Messages msg = new Messages();
                    msg.setUserId(csApp.getMerchantId());
                    msg.setType("admin_approval");
                    msg.setCategory("cs");
                    msg.setRelatedId(csApp.getId());
                    msg.setIsRead("unread");
                    msg.setTitle("客服申请已通过");
                    msg.setContent("管理员已通过您店铺的客服（" + csApp.getRealName() + "）入驻申请，请登录商家端进行最终审核。");
                    messagesMapper.insert(msg);
                }
            }
        }
        return Result.success();
    }

    // 删除注册申请（仅限已拒绝状态）
    @DeleteMapping("/register-applications/{type}/{id}")
    public Result<Void> deleteRegisterApplication(
            @PathVariable String type,
            @PathVariable Long id) {
        try {
            if ("merchant".equals(type)) {
                // 检查是否为拒绝状态
                Merchants merchant = merchantsMapper.selectById(id);
                if (merchant == null) {
                    return Result.error("申请不存在");
                }
                if (!"rejected".equals(merchant.getApprovalStatus())) {
                    return Result.error("只能删除已拒绝的申请");
                }
                Long userId = merchant.getUserId();
                // 删除商家申请记录
                merchantsMapper.deleteById(id);
                // 删除关联用户账号
                if (userId != null) {
                    usersMapper.deleteById(userId);
                }
            } else if ("cs".equals(type)) {
                // 检查是否为拒绝状态
                CsApplications csApp = csApplicationsMapper.selectById(id);
                if (csApp == null) {
                    return Result.error("申请不存在");
                }
                if (!"rejected".equals(csApp.getApprovalStatus())) {
                    return Result.error("只能删除已拒绝的申请");
                }
                Long userId = csApp.getUserId();
                // 删除客服申请记录
                csApplicationsMapper.deleteById(id);
                // 删除关联用户账号
                if (userId != null) {
                    usersMapper.deleteById(userId);
                }
            }
            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("删除失败: " + e.getMessage());
        }
    }

    // 客服管理 - 只显示审核通过的客服（双重审核：管理员+商家都通过）
    @GetMapping("/customer-services")
    public Result<Map<String, Object>> customerServices(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword
    ) {
        // 先找出双重审核都通过的客服用户ID
        QueryWrapper<CsApplications> csAppWrapper = new QueryWrapper<>();
        csAppWrapper.eq("approval_status", "approved").eq("merchant_approved", "approved");
        List<CsApplications> approvedCsApps = csApplicationsMapper.selectList(csAppWrapper);
        List<Long> approvedCsUserIds = approvedCsApps.stream().map(CsApplications::getUserId).collect(Collectors.toList());

        if (approvedCsUserIds.isEmpty()) {
            Map<String, Object> data = new HashMap<>();
            data.put("records", new ArrayList<>());
            data.put("total", 0L);
            return Result.success(data);
        }

        QueryWrapper<Users> wrapper = new QueryWrapper<>();
        wrapper.eq("role", "cs");
        wrapper.in("id", approvedCsUserIds);
        if (status != null && !status.isEmpty() && !"all".equals(status)) {
            wrapper.eq("status", Integer.parseInt(status));
        }
        wrapper.orderByDesc("created_at");

        Page<Users> result = usersMapper.selectPage(new Page<>(page, pageSize), wrapper);

        List<Map<String, Object>> records = new ArrayList<>();
        for (Users user : result.getRecords()) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", user.getId());
            map.put("username", user.getUsername());
            map.put("phone", user.getPhone());
            map.put("email", user.getEmail());
            map.put("status", user.getStatus());
            map.put("createdAt", user.getCreatedAt());

            // 获取客服申请信息
            QueryWrapper<CsApplications> csWrapper = new QueryWrapper<>();
            csWrapper.eq("user_id", user.getId());
            CsApplications csApp = csApplicationsMapper.selectOne(csWrapper);
            if (csApp != null) {
                map.put("realName", csApp.getRealName());
                map.put("experience", csApp.getExperience());
                // 获取服务商家
                if (csApp.getMerchantId() != null) {
                    Merchants merchant = merchantsMapper.selectById(csApp.getMerchantId());
                    if (merchant != null) {
                        map.put("merchantName", merchant.getShopName());
                    }
                }
            }
            records.add(map);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", result.getTotal());
        return Result.success(data);
    }

    // 客服状态管理（启用/禁用）
    @PutMapping("/customer-services/{id}/status")
    public Result<Void> updateCustomerServiceStatus(@PathVariable Long id, @RequestParam Integer status,
            Authentication auth, HttpServletRequest request) {
        String adminName = auth != null ? auth.getName() : "system";
        String ip = getClientIp(request);

        Users user = usersMapper.selectById(id);
        if (user != null) {
            user.setStatus(status);
            usersMapper.updateById(user);
            // 记录操作日志
            logService.logCsStatusChange(null, adminName, user.getUsername(), status == 1);
        }
        return Result.success();
    }

    // 商品管理
    @GetMapping("/products")
    public Result<Map<String, Object>> products(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Long merchantId,
            @RequestParam(required = false) String merchantName,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId
    ) {
        // 从 product_skus 维度查询，每个 SKU 作为一条记录
        QueryWrapper<ProductSkus> wrapper = new QueryWrapper<>();
        if (merchantId != null) {
            wrapper.eq("merchant_id", merchantId);
        }
        // 按商家名称筛选
        if (merchantName != null && !merchantName.trim().isEmpty()) {
            QueryWrapper<Merchants> merchantWrapper = new QueryWrapper<>();
            merchantWrapper.like("shop_name", merchantName.trim());
            List<Merchants> merchants = merchantsMapper.selectList(merchantWrapper);
            if (!merchants.isEmpty()) {
                List<Long> merchantIds = merchants.stream().map(Merchants::getId).collect(java.util.stream.Collectors.toList());
                wrapper.in("merchant_id", merchantIds);
            }
        }
        // 按分类筛选（需要关联 products 表）
        if (categoryId != null) {
            // 先找出该分类下的所有商品ID
            QueryWrapper<Products> productWrapper = new QueryWrapper<>();
            productWrapper.eq("category_id", categoryId);
            List<Products> categoryProducts = productsMapper.selectList(productWrapper);
            if (!categoryProducts.isEmpty()) {
                List<Long> productIds = categoryProducts.stream().map(Products::getId).collect(java.util.stream.Collectors.toList());
                wrapper.in("product_id", productIds);
            } else {
                // 该分类下没有商品，直接返回空
                wrapper.eq("id", -1L);
            }
        }
        // on_sale 状态筛选
        if (status != null && !status.isEmpty()) {
            wrapper.eq("on_sale", "on_sale".equals(status));
        }
        // 按商品名称或规格关键字搜索
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w.like("name", keyword.trim())
                    .or().like("spec", keyword.trim())
                    .or().like("manufacturer", keyword.trim()));
        }
        wrapper.orderByDesc("created_at");

        Page<ProductSkus> result = productSkusMapper.selectPage(new Page<>(page, pageSize), wrapper);

        List<Map<String, Object>> records = new ArrayList<>();
        for (ProductSkus sku : result.getRecords()) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", sku.getId()); // SKU ID
            map.put("productId", sku.getProductId()); // 所属商品ID
            map.put("name", sku.getName());
            map.put("spec", sku.getSpec());
            map.put("specUnit", sku.getSpecUnit());
            map.put("manufacturer", sku.getManufacturer());
            map.put("originalPrice", sku.getOriginalPrice());
            map.put("currentPrice", sku.getCurrentPrice());
            map.put("stock", sku.getStock()); // 实时库存
            map.put("onSale", sku.getOnSale());
            map.put("batchNumber", sku.getBatchNumber());
            map.put("productionDate", sku.getProductionDate());
            map.put("expiryDate", sku.getExpiryDate());
            map.put("createdAt", sku.getCreatedAt());

            // 获取商品主表信息
            Products product = productsMapper.selectById(sku.getProductId());
            if (product != null) {
                map.put("name", product.getName()); // 使用商品主表的名称
                map.put("description", product.getDescription());
                map.put("categoryId", product.getCategoryId());
                map.put("merchantId", product.getMerchantId());
                map.put("status", product.getStatus());
                // 分类名称
                if (product.getCategoryId() != null) {
                    ProductCategories category = categoryMapper.selectById(product.getCategoryId());
                    if (category != null) {
                        map.put("categoryName", category.getName());
                    }
                }
            }

            // 商家名称
            if (sku.getMerchantId() != null) {
                Merchants merchant = merchantsMapper.selectById(sku.getMerchantId());
                if (merchant != null) {
                    map.put("merchantName", merchant.getShopName());
                }
            }

            // 获取第一张图片
            Products p = productsMapper.selectById(sku.getProductId());
            String firstImage = ImageJsonUtil.getFirstImageUrl(p != null ? p.getImages() : null);
            if (firstImage != null) {
                map.put("image", firstImage);
            }

            records.add(map);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", result.getTotal());
        return Result.success(data);
    }

    // 商品详情（SKU维度）
    @GetMapping("/products/{id}")
    public Result<Map<String, Object>> getProduct(@PathVariable Long id) {
        // id 可能是 SKU ID 也可能是商品 ID，优先当 SKU ID 查询
        ProductSkus sku = productSkusMapper.selectById(id);
        Products product = null;
        if (sku != null) {
            product = productsMapper.selectById(sku.getProductId());
        } else {
            // 当商品ID查
            product = productsMapper.selectById(id);
        }
        if (product == null) {
            return Result.error("商品不存在");
        }

        Map<String, Object> map = new HashMap<>();
        map.put("productId", product.getId());
        map.put("name", product.getName());
        map.put("description", product.getDescription());
        map.put("status", product.getStatus());
        map.put("categoryId", product.getCategoryId());
        map.put("merchantId", product.getMerchantId());

        // 获取商家名称
        if (product.getMerchantId() != null) {
            Merchants merchant = merchantsMapper.selectById(product.getMerchantId());
            if (merchant != null) {
                map.put("merchantName", merchant.getShopName());
            }
        }
        // 分类名称
        if (product.getCategoryId() != null) {
            ProductCategories category = categoryMapper.selectById(product.getCategoryId());
            if (category != null) {
                map.put("categoryName", category.getName());
            }
        }

        // 获取该商品下所有 SKU
        QueryWrapper<ProductSkus> skuWrapper = new QueryWrapper<>();
        skuWrapper.eq("product_id", product.getId()).orderByAsc("created_at");
        List<ProductSkus> skuList = productSkusMapper.selectList(skuWrapper);
        List<Map<String, Object>> skuRecords = new ArrayList<>();
        int totalStock = 0;
        for (ProductSkus s : skuList) {
            Map<String, Object> skuMap = new HashMap<>();
            skuMap.put("id", s.getId());
            skuMap.put("spec", s.getSpec());
            skuMap.put("specUnit", s.getSpecUnit());
            skuMap.put("manufacturer", s.getManufacturer());
            skuMap.put("originalPrice", s.getOriginalPrice());
            skuMap.put("currentPrice", s.getCurrentPrice());
            skuMap.put("stock", s.getStock());
            skuMap.put("onSale", s.getOnSale());
            skuMap.put("batchNumber", s.getBatchNumber());
            skuMap.put("productionDate", s.getProductionDate());
            skuMap.put("expiryDate", s.getExpiryDate());
            skuMap.put("createdAt", s.getCreatedAt());
            if (s.getStock() != null) totalStock += s.getStock();
            skuRecords.add(skuMap);
        }
        map.put("skus", skuRecords);
        map.put("stock", totalStock); // 实时库存 = 所有 SKU 库存之和

        // 添加第一个 SKU 的生产日期和过期日期到顶层
        if (!skuList.isEmpty()) {
            ProductSkus firstSku = skuList.get(0);
            map.put("productionDate", firstSku.getProductionDate());
            map.put("expiryDate", firstSku.getExpiryDate());
            map.put("manufacturer", firstSku.getManufacturer());
            map.put("specUnit", firstSku.getSpecUnit());
        }

        // 获取所有图片
        List<String> imageUrls = ImageJsonUtil.getImageUrls(product.getImages());
        map.put("images", imageUrls);
        map.put("image", imageUrls.isEmpty() ? null : imageUrls.get(0));

        return Result.success(map);
    }

    @DeleteMapping("/products/{id}")
    public Result<Void> deleteProduct(@PathVariable Long id) {
        productsMapper.deleteById(id);
        return Result.success();
    }

    // 删除用户
    @DeleteMapping("/users/{id}")
    public Result<Void> deleteUser(@PathVariable Long id) {
        usersMapper.deleteById(id);
        return Result.success();
    }

    // 删除订单
    @DeleteMapping("/orders/{id}")
    public Result<Void> deleteOrder(@PathVariable Long id) {
        // 先删除订单明细
        orderItemsMapper.delete(new QueryWrapper<OrderItems>().eq("order_id", id));
        // 再删除订单
        ordersMapper.deleteById(id);
        return Result.success();
    }

    // 订单管理
    @GetMapping("/orders")
    public Result<Map<String, Object>> orders(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword
    ) {
        QueryWrapper<Orders> wrapper = new QueryWrapper<>();
        if (status != null && !status.isEmpty()) {
            wrapper.eq("status", status);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w.like("order_no", keyword.trim())
                    .or().eq("user_id", Long.parseLong(keyword.trim().replaceAll("[^0-9]", ""))));
        }
        wrapper.orderByDesc("created_at");

        Page<Orders> result = ordersMapper.selectPage(new Page<>(page, pageSize), wrapper);

        List<Map<String, Object>> records = new ArrayList<>();
        for (Orders order : result.getRecords()) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", order.getId());
            map.put("orderNo", order.getOrderNo());
            map.put("userId", order.getUserId());
            map.put("totalAmount", order.getTotalAmount());
            map.put("status", order.getStatus());
            map.put("shippingAddress", order.getShippingAddress());
            map.put("contactPhone", order.getContactPhone());
            map.put("shippingNo", order.getShippingNo());
            map.put("expressCompany", order.getExpressCompany());
            map.put("createdAt", order.getCreatedAt());

            // 获取用户名
            if (order.getUserId() != null) {
                Users user = usersMapper.selectById(order.getUserId());
                if (user != null) {
                    map.put("userName", user.getUsername());
                }
            }
            records.add(map);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", result.getTotal());
        return Result.success(data);
    }

    // 订单详情
    @GetMapping("/orders/{id}")
    public Result<Map<String, Object>> getOrderDetail(@PathVariable Long id) {
        Orders order = ordersMapper.selectById(id);
        if (order == null) {
            return Result.error("订单不存在");
        }

        Map<String, Object> map = new HashMap<>();
        map.put("id", order.getId());
        map.put("orderNo", order.getOrderNo());
        map.put("userId", order.getUserId());
        map.put("totalAmount", order.getTotalAmount());
        map.put("status", order.getStatus());
        map.put("shippingAddress", order.getShippingAddress());
        map.put("contactPhone", order.getContactPhone());
        map.put("shippingNo", order.getShippingNo());
        map.put("expressCompany", order.getExpressCompany());
        map.put("createdAt", order.getCreatedAt());

        // 获取用户名
        if (order.getUserId() != null) {
            Users user = usersMapper.selectById(order.getUserId());
            if (user != null) {
                map.put("userName", user.getUsername());
            }
        }

        // 获取订单明细
        List<OrderItems> items = orderItemsMapper.selectList(
                new QueryWrapper<OrderItems>().eq("order_id", id)
        );
        List<Map<String, Object>> itemList = new ArrayList<>();
        for (OrderItems item : items) {
            Map<String, Object> itemMap = new HashMap<>();
            itemMap.put("id", item.getId());
            itemMap.put("productName", item.getProductName());
            itemMap.put("quantity", item.getQuantity());
            itemMap.put("price", item.getPrice());
            itemList.add(itemMap);
        }
        map.put("items", itemList);

        // 构建时间线
        List<Map<String, Object>> timeline = new ArrayList<>();
        timeline.add(createTimelineEvent("已下单", order.getCreatedAt()));

        if ("paid".equals(order.getStatus()) || "shipped".equals(order.getStatus()) ||
            "completed".equals(order.getStatus())) {
            timeline.add(createTimelineEvent("已支付", order.getCreatedAt()));
        }
        if ("shipped".equals(order.getStatus()) || "completed".equals(order.getStatus())) {
            timeline.add(createTimelineEvent("已发货", order.getUpdatedAt()));
        }
        if ("completed".equals(order.getStatus())) {
            timeline.add(createTimelineEvent("已完成", order.getUpdatedAt()));
        }
        if ("cancelled".equals(order.getStatus())) {
            timeline.add(createTimelineEvent("已取消", order.getUpdatedAt()));
        }
        map.put("timeline", timeline);

        return Result.success(map);
    }

    private Map<String, Object> createTimelineEvent(String status, LocalDateTime time) {
        Map<String, Object> event = new HashMap<>();
        event.put("status", status);
        event.put("time", time != null ? time.toString() : "");
        return event;
    }

    // 统计
    @GetMapping("/statistics")
    public Result<Map<String, Object>> statistics() {
        Map<String, Object> stats = new HashMap<>();

        // 今日订单数
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        long todayOrders = ordersMapper.selectCount(
                new QueryWrapper<Orders>().ge("created_at", startOfDay)
        );
        stats.put("todayOrders", todayOrders);

        // 总用户数
        long totalUsers = usersMapper.selectCount(
                new QueryWrapper<Users>().eq("role", "customer")
        );
        stats.put("totalUsers", totalUsers);

        // 总商家数
        long totalMerchants = merchantsMapper.selectCount(
                new QueryWrapper<Merchants>().eq("approval_status", "approved")
        );
        stats.put("totalMerchants", totalMerchants);

        // 总商品数
        long totalProducts = productsMapper.selectCount(
                new QueryWrapper<Products>().eq("status", "on_sale")
        );
        stats.put("totalProducts", totalProducts);

        return Result.success(stats);
    }

    // 分类管理
    @GetMapping("/categories")
    public Result<List<ProductCategories>> categories() {
        List<ProductCategories> list = categoryMapper.selectList(
                new QueryWrapper<ProductCategories>().orderByAsc("sort_order")
        );
        return Result.success(list);
    }

    @PostMapping("/categories")
    public Result<Void> addCategory(@RequestBody ProductCategories category) {
        categoryMapper.insert(category);
        return Result.success();
    }

    @PutMapping("/categories/{id}")
    public Result<Void> updateCategory(@PathVariable Long id, @RequestBody ProductCategories category) {
        category.setId(id);
        categoryMapper.updateById(category);
        return Result.success();
    }

    @DeleteMapping("/categories/{id}")
    public Result<Void> deleteCategory(@PathVariable Long id) {
        categoryMapper.deleteById(id);
        return Result.success();
    }

    // 公告管理
    @GetMapping("/announcements")
    public Result<List<Announcements>> announcements() {
        List<Announcements> list = announcementsMapper.selectList(
                new QueryWrapper<Announcements>().orderByDesc("publish_time")
        );
        // 调试输出
        for (Announcements a : list) {
            System.out.println("=== DEBUG GET: Fetched announcement id=" + a.getId() +
                ", title=" + a.getTitle() +
                "\");");
        }
        return Result.success(list);
    }

    @PostMapping("/announcements")
    public Result<String> addAnnouncement(@RequestBody Announcements announcement,
            Authentication auth, HttpServletRequest request) {
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update(
            "INSERT INTO announcements (title, content, publish_time) VALUES (?, ?, ?)",
            announcement.getTitle(),
            announcement.getContent(),
            now
        );

        Long newId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        announcement.setId(newId);

        // 面向全体用户发送消息通知
        List<Users> allCustomers = usersMapper.selectList(new QueryWrapper<Users>().eq("role", "customer"));
        for (Users u : allCustomers) {
            Messages msg = new Messages();
            msg.setUserId(u.getId());
            msg.setType("announcement");
            msg.setCategory("announcement");
            msg.setTitle(announcement.getTitle());
            msg.setContent(announcement.getContent());
            msg.setRelatedId(announcement.getId());
            msg.setIsRead("unread");
            messagesMapper.insert(msg);
        }
        List<Merchants> allMerchants = merchantsMapper.selectList(null);
        for (Merchants m : allMerchants) {
            Messages msg = new Messages();
            msg.setUserId(m.getUserId());
            msg.setType("announcement");
            msg.setCategory("announcement");
            msg.setTitle(announcement.getTitle());
            msg.setContent(announcement.getContent());
            msg.setRelatedId(announcement.getId());
            msg.setIsRead("unread");
            messagesMapper.insert(msg);
        }
        List<Users> csUsers = usersMapper.selectList(new QueryWrapper<Users>().eq("role", "cs"));
        for (Users u : csUsers) {
            Messages msg = new Messages();
            msg.setUserId(u.getId());
            msg.setType("announcement");
            msg.setCategory("announcement");
            msg.setTitle(announcement.getTitle());
            msg.setContent(announcement.getContent());
            msg.setRelatedId(announcement.getId());
            msg.setIsRead("unread");
            messagesMapper.insert(msg);
        }

        String adminName = auth != null ? auth.getName() : "system";
        logService.logAnnouncementOperation(null, adminName, "admin", "新增",
                announcement.getTitle(), "发布公告，发送给全体用户");

        return Result.success("公告发布成功");
    }

    @PutMapping("/announcements/{id}")
    public Result<Void> updateAnnouncement(@PathVariable Long id, @RequestBody Announcements announcement,
            Authentication auth, HttpServletRequest request) {
        String adminName = auth != null ? auth.getName() : "system";
        String ip = getClientIp(request);

        announcement.setId(id);
        announcementsMapper.updateById(announcement);

        // 记录操作日志
        logService.logAnnouncementOperation(null, adminName, "admin", "更新",
                announcement.getTitle(), "修改公告内容");

        return Result.success();
    }

    @DeleteMapping("/announcements/{id}")
    public Result<Void> deleteAnnouncement(@PathVariable Long id,
            Authentication auth, HttpServletRequest request) {
        String adminName = auth != null ? auth.getName() : "system";
        String ip = getClientIp(request);

        // 获取公告标题用于日志
        Announcements announcement = announcementsMapper.selectById(id);
        String title = announcement != null ? announcement.getTitle() : "未知公告";

        announcementsMapper.deleteById(id);

        // 记录操作日志
        logService.logAnnouncementOperation(null, adminName, "admin", "删除",
                title, "删除公告");

        return Result.success();
    }

    // 仪表盘统计数据
    @GetMapping("/dashboard/stats")
    public Result<Map<String, Object>> dashboardStats(
            @RequestParam(required = false) Integer days,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        Map<String, Object> data = new HashMap<>();
        Map<String, Object> stats = new HashMap<>();

        // 计算实际查询的天数
        int queryDays = 30;
        if (days != null && days > 0) {
            queryDays = days;
        }
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(queryDays - 1);

        // 如果传入了自定义日期范围，优先使用
        LocalDate queryStart = start;
        LocalDate queryEnd = today;
        if (startDate != null && !startDate.isEmpty()) {
            queryStart = LocalDate.parse(startDate);
        }
        if (endDate != null && !endDate.isEmpty()) {
            queryEnd = LocalDate.parse(endDate);
        }

        // 今日订单数
        Long todayOrders = ordersMapper.selectCount(
            new QueryWrapper<Orders>().ge("created_at", today.atStartOfDay())
        );
        stats.put("todayOrders", todayOrders);

        // 昨日订单数用于计算趋势
        Long yesterdayOrders = ordersMapper.selectCount(
            new QueryWrapper<Orders>()
                .ge("created_at", today.minusDays(1).atStartOfDay())
                .lt("created_at", today.atStartOfDay())
        );
        double orderTrend = yesterdayOrders > 0 ?
            ((double)(todayOrders - yesterdayOrders) / yesterdayOrders) * 100 : 0;
        stats.put("orderTrend", Math.round(orderTrend * 10) / 10.0);

        // 今日销售额
        List<Orders> todayOrderList = ordersMapper.selectList(
            new QueryWrapper<Orders>().ge("created_at", today.atStartOfDay())
        );
        double todaySales = todayOrderList.stream()
            .mapToDouble(o -> o.getTotalAmount() != null ? o.getTotalAmount().doubleValue() : 0)
            .sum();
        stats.put("todaySales", Math.round(todaySales * 100) / 100.0);

        // 昨日销售额用于计算趋势
        List<Orders> yesterdayOrderList = ordersMapper.selectList(
            new QueryWrapper<Orders>()
                .ge("created_at", today.minusDays(1).atStartOfDay())
                .lt("created_at", today.atStartOfDay())
        );
        double yesterdaySales = yesterdayOrderList.stream()
            .mapToDouble(o -> o.getTotalAmount() != null ? o.getTotalAmount().doubleValue() : 0)
            .sum();
        double salesTrend = yesterdaySales > 0 ?
            ((todaySales - yesterdaySales) / yesterdaySales) * 100 : 0;
        stats.put("salesTrend", Math.round(salesTrend * 10) / 10.0);

        // 新增用户数（今天）
        Long newUsers = usersMapper.selectCount(
            new QueryWrapper<Users>()
                .eq("role", "customer")
                .ge("created_at", today.atStartOfDay())
        );
        stats.put("newUsers", newUsers);

        // 顾客总数
        Long totalCustomers = usersMapper.selectCount(
            new QueryWrapper<Users>().eq("role", "customer")
        );
        stats.put("totalCustomers", totalCustomers);

        // 店铺总数
        Long totalMerchants = merchantsMapper.selectCount(null);
        stats.put("totalMerchants", totalMerchants);

        // 客服总数
        Long totalCs = usersMapper.selectCount(
            new QueryWrapper<Users>().eq("role", "cs")
        );
        stats.put("totalCs", totalCs);

        // 昨日新增用户
        Long yesterdayUsers = usersMapper.selectCount(
            new QueryWrapper<Users>()
                .eq("role", "customer")
                .ge("created_at", today.minusDays(1).atStartOfDay())
                .lt("created_at", today.atStartOfDay())
        );
        double userTrend = yesterdayUsers > 0 ?
            ((double)(newUsers - yesterdayUsers) / yesterdayUsers) * 100 : 0;
        stats.put("userTrend", Math.round(userTrend * 10) / 10.0);

        // 临期商品数（7天内过期）
        LocalDateTime sevenDaysLater = today.plusDays(7).atStartOfDay();
        Long expiringProducts = productsMapper.selectCount(
            new QueryWrapper<Products>()
                .isNotNull("expiry_date")
                .le("expiry_date", sevenDaysLater)
                .eq("status", "active")
        );
        stats.put("expiringProducts", expiringProducts);

        // 待审核商品
        Long pendingProducts = productsMapper.selectCount(
            new QueryWrapper<Products>().eq("status", "pending")
        );
        stats.put("pendingProducts", pendingProducts);

        // 待处理退款
        Long pendingReturns = orderReturnsMapper.selectCount(
            new QueryWrapper<OrderReturns>().eq("status", "pending")
        );
        stats.put("pendingReturns", pendingReturns);

        // 待审核商家
        Long pendingMerchants = merchantsMapper.selectCount(
            new QueryWrapper<Merchants>().eq("approval_status", "pending")
        );
        stats.put("pendingMerchants", pendingMerchants);

        // 待处理工单（不再需要管理员审核客服）
        stats.put("pendingWorkOrders", 0L);

        data.put("stats", stats);

        // ========== 图表数据 ==========

        // 1. 销售趋势
        List<Map<String, Object>> salesTrendData = new ArrayList<>();
        for (LocalDate date = queryStart; !date.isAfter(queryEnd); date = date.plusDays(1)) {
            LocalDateTime startOfDay = date.atStartOfDay();
            LocalDateTime endOfDay = date.atTime(23, 59, 59);

            List<Orders> dayOrders = ordersMapper.selectList(
                new QueryWrapper<Orders>()
                    .ge("created_at", startOfDay)
                    .le("created_at", endOfDay)
            );
            double daySales = dayOrders.stream()
                .mapToDouble(o -> o.getTotalAmount() != null ? o.getTotalAmount().doubleValue() : 0)
                .sum();

            Map<String, Object> point = new HashMap<>();
            point.put("date", date.toString().substring(5)); // MM-DD格式
            point.put("value", Math.round(daySales * 100) / 100.0);
            salesTrendData.add(point);
        }
        data.put("salesTrendData", salesTrendData);

        // 2. 订单量趋势
        List<Map<String, Object>> orderTrendData = new ArrayList<>();
        for (LocalDate date = queryStart; !date.isAfter(queryEnd); date = date.plusDays(1)) {
            LocalDateTime startOfDay = date.atStartOfDay();
            LocalDateTime endOfDay = date.atTime(23, 59, 59);

            Long dayOrders = ordersMapper.selectCount(
                new QueryWrapper<Orders>()
                    .ge("created_at", startOfDay)
                    .le("created_at", endOfDay)
            );

            Map<String, Object> point = new HashMap<>();
            point.put("date", date.toString().substring(5));
            point.put("value", dayOrders);
            orderTrendData.add(point);
        }
        data.put("orderTrendData", orderTrendData);

        // 3. 商品分类销售占比
        // 商品分类销售占比（基于实际订单销售数据）
        List<Map<String, Object>> categoryData = new ArrayList<>();
        List<ProductCategories> categories = categoryMapper.selectList(null);

        // 统计每个分类的销售总额
        for (ProductCategories category : categories) {
            // 获取该分类下的所有商品ID
            List<Products> categoryProducts = productsMapper.selectList(
                new QueryWrapper<Products>().eq("category_id", category.getId())
            );
            List<Long> productIds = categoryProducts.stream().map(Products::getId).collect(java.util.stream.Collectors.toList());

            if (!productIds.isEmpty()) {
                // 查询这些商品的订单销售总额
                double totalSales = 0;
                for (Long productId : productIds) {
                    // 查询该商品的所有订单项
                    List<OrderItems> orderItems = orderItemsMapper.selectList(
                        new QueryWrapper<OrderItems>().eq("product_id", productId)
                    );
                    for (OrderItems item : orderItems) {
                        if (item.getPrice() != null && item.getQuantity() != null) {
                            totalSales += item.getPrice().doubleValue() * item.getQuantity();
                        }
                    }
                }

                if (totalSales > 0) {
                    Map<String, Object> cat = new HashMap<>();
                    cat.put("name", category.getName());
                    cat.put("value", Math.round(totalSales * 100) / 100.0);
                    categoryData.add(cat);
                }
            }
        }

        // 如果没有销售数据，添加默认数据
        if (categoryData.isEmpty()) {
            categoryData.add(Map.of("name", "乳品饮品", "value", 0));
            categoryData.add(Map.of("name", "饼干糕点", "value", 0));
            categoryData.add(Map.of("name", "方便速食", "value", 0));
            categoryData.add(Map.of("name", "休闲零食", "value", 0));
            categoryData.add(Map.of("name", "其他", "value", 0));
        }
        data.put("categoryData", categoryData);

        // 4. 近6个月销售额对比
        List<Map<String, Object>> monthlySalesData = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            LocalDate monthDate = today.minusMonths(i);
            int year = monthDate.getYear();
            int month = monthDate.getMonthValue();

            LocalDateTime startOfMonth = LocalDate.of(year, month, 1).atStartOfDay();
            int lastDay = LocalDate.of(year, month, 1).lengthOfMonth();
            LocalDateTime endOfMonth = LocalDate.of(year, month, lastDay).atTime(23, 59, 59);

            List<Orders> monthOrders = ordersMapper.selectList(
                new QueryWrapper<Orders>()
                    .ge("created_at", startOfMonth)
                    .le("created_at", endOfMonth)
            );
            double monthSales = monthOrders.stream()
                .mapToDouble(o -> o.getTotalAmount() != null ? o.getTotalAmount().doubleValue() : 0)
                .sum();

            Map<String, Object> point = new HashMap<>();
            point.put("month", month + "月");
            point.put("value", Math.round(monthSales * 100) / 100.0);
            monthlySalesData.add(point);
        }
        data.put("monthlySalesData", monthlySalesData);

        // 临期商品列表
        List<Products> expiringItems = productsMapper.selectList(
            new QueryWrapper<Products>()
                .isNotNull("expiry_date")
                .le("expiry_date", sevenDaysLater)
                .eq("status", "active")
                .last("LIMIT 10")
        );
        List<Map<String, Object>> expiringList = new ArrayList<>();
        for (Products p : expiringItems) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", p.getId());
            item.put("name", p.getName());
            item.put("stock", p.getStock() + "件");
            long daysLeft = java.time.temporal.ChronoUnit.DAYS.between(today, p.getExpiryDate());
            item.put("daysLeft", daysLeft > 0 ? daysLeft : 0);
            expiringList.add(item);
        }
        data.put("expiringItems", expiringList);

        return Result.success(data);
    }

    // 测试用：生成随机商品
    @PostMapping("/generate-products")
    public Result<Void> generateRandomProducts(@RequestParam String username, @RequestParam(defaultValue = "30") int count) {
        // 根据用户名查找用户
        QueryWrapper<Users> userWrapper = new QueryWrapper<>();
        userWrapper.eq("username", username);
        Users user = usersMapper.selectOne(userWrapper);
        if (user == null) {
            return Result.error("用户不存在");
        }

        // 查找商家
        QueryWrapper<Merchants> merchantWrapper = new QueryWrapper<>();
        merchantWrapper.eq("user_id", user.getId());
        Merchants merchant = merchantsMapper.selectOne(merchantWrapper);
        if (merchant == null) {
            return Result.error("该用户不是商家");
        }

        // 随机食品名称
        String[] foodNames = {
            "奥利奥饼干", "卫龙辣条", "康师傅方便面", "可口可乐", "百事可乐",
            "德芙巧克力", "士力架", "好丽友派", "达利园蛋黄派", "奥利奥威化",
            "薯片", "虾条", "爆米花", "果冻", "软糖",
            "硬糖", "巧克力棒", "饼干", "曲奇", "蛋卷",
            "海苔", "肉干", "鱼豆腐", "豆干", "鸡爪",
            "鸭脖", "牛肉干", "猪肉脯", "话梅", "果干",
            "坚果", "腰果", "杏仁", "核桃", "花生",
            "瓜子", "薯条", "鸡块", "汉堡", "披萨"
        };

        // 随机分类
        Long[] categoryIds = {1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L};

        for (int i = 0; i < count; i++) {
            Products product = new Products();
            product.setName(foodNames[i % foodNames.length] + " " + (i + 1));
            product.setDescription("优质" + foodNames[i % foodNames.length] + "，临期特惠，欢迎选购！");
            product.setOriginalPrice(java.math.BigDecimal.valueOf(10 + Math.random() * 90).setScale(2, java.math.RoundingMode.HALF_UP));
            product.setCurrentPrice(java.math.BigDecimal.valueOf(3 + Math.random() * 20).setScale(2, java.math.RoundingMode.HALF_UP));
            product.setStock((int) (50 + Math.random() * 450));
            product.setCategoryId(categoryIds[(int) (Math.random() * categoryIds.length)]);
            product.setMerchantId(merchant.getId());
            product.setStatus("on_sale");
            
            // 随机过期日期（1-30天内）
            int daysUntilExpire = (int) (Math.random() * 30) + 1;
            product.setExpiryDate(LocalDate.now().plusDays(daysUntilExpire));

            productsMapper.insert(product);
        }

        return Result.success();
    }
}
