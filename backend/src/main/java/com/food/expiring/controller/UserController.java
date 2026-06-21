package com.food.expiring.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.food.expiring.dto.Result;
import com.food.expiring.entity.ChatMessages;
import com.food.expiring.entity.ChatSessions;
import com.food.expiring.entity.CsApplications;
import com.food.expiring.entity.Merchants;
import com.food.expiring.entity.Orders;
import com.food.expiring.entity.OrderReturns;
import com.food.expiring.entity.UserAddresses;
import com.food.expiring.entity.Users;
import com.food.expiring.mapper.ChatMessagesMapper;
import com.food.expiring.mapper.ChatSessionsMapper;
import com.food.expiring.mapper.CsApplicationsMapper;
import com.food.expiring.mapper.MerchantsMapper;
import com.food.expiring.mapper.OrdersMapper;
import com.food.expiring.mapper.OrderReturnsMapper;
import com.food.expiring.mapper.UserAddressesMapper;
import com.food.expiring.mapper.UsersMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UsersMapper usersMapper;
    private final UserAddressesMapper userAddressesMapper;
    private final OrdersMapper ordersMapper;
    private final OrderReturnsMapper orderReturnsMapper;
    private final CsApplicationsMapper csApplicationsMapper;
    private final MerchantsMapper merchantsMapper;
    private final ChatSessionsMapper chatSessionsMapper;
    private final ChatMessagesMapper chatMessagesMapper;
    private final PasswordEncoder passwordEncoder;

    public UserController(UsersMapper usersMapper, UserAddressesMapper userAddressesMapper, OrdersMapper ordersMapper, OrderReturnsMapper orderReturnsMapper, CsApplicationsMapper csApplicationsMapper, MerchantsMapper merchantsMapper, ChatSessionsMapper chatSessionsMapper, ChatMessagesMapper chatMessagesMapper, PasswordEncoder passwordEncoder) {
        this.usersMapper = usersMapper;
        this.userAddressesMapper = userAddressesMapper;
        this.ordersMapper = ordersMapper;
        this.orderReturnsMapper = orderReturnsMapper;
        this.csApplicationsMapper = csApplicationsMapper;
        this.merchantsMapper = merchantsMapper;
        this.chatSessionsMapper = chatSessionsMapper;
        this.chatMessagesMapper = chatMessagesMapper;
        this.passwordEncoder = passwordEncoder;
    }

    // 获取用户信息
    @GetMapping("/info")
    public Result<Map<String, Object>> getUserInfo(Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();
        Users user = usersMapper.selectById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("id", user.getId());
        result.put("username", user.getUsername());
        result.put("nickname", user.getNickname());
        result.put("phone", user.getPhone());
        result.put("email", user.getEmail());
        result.put("avatar", user.getAvatar());
        result.put("balance", user.getBalance());
        result.put("createdAt", user.getCreatedAt());
        result.put("bio", user.getBio());
        result.put("skills", user.getSkills());
        result.put("csNumber", user.getCsNumber());

        // 如果是客服，获取入职日期（审核通过日期）和服务商家信息
        if ("cs".equals(user.getRole())) {
            // 查询该用户的客服申请记录（获取最新的一条）
            QueryWrapper<CsApplications> csWrapper = new QueryWrapper<>();
            csWrapper.eq("user_id", userId);
            csWrapper.orderByDesc("updated_at").last("LIMIT 1");
            CsApplications csApp = csApplicationsMapper.selectOne(csWrapper);
            if (csApp != null) {
                if (csApp.getUpdatedAt() != null) {
                    result.put("hireDate", csApp.getUpdatedAt().toLocalDate().toString());
                }
                // 获取服务商家信息
                if (csApp.getMerchantId() != null) {
                    Merchants merchant = merchantsMapper.selectById(csApp.getMerchantId());
                    if (merchant != null) {
                        result.put("merchantId", merchant.getId());
                        result.put("merchantName", merchant.getShopName());
                        result.put("merchantCategory", "食品类目");
                        result.put("merchantAddress", merchant.getAddress());
                        result.put("merchantContact", merchant.getPhone());
                    }
                }
            }

            // 获取本月服务统计
            LocalDateTime monthStart = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
            QueryWrapper<ChatSessions> sessionWrapper = new QueryWrapper<>();
            sessionWrapper.eq("cs_id", userId);
            sessionWrapper.ge("created_at", monthStart);
            List<ChatSessions> monthSessions = chatSessionsMapper.selectList(sessionWrapper);
            result.put("monthlySessions", monthSessions.size());

            result.put("satisfaction", 100);

            // 计算平均响应时间（本月会话从创建到首次回复的平均秒数）
            long totalResponseTime = 0;
            int sessionsWithResponse = 0;
            for (ChatSessions session : monthSessions) {
                QueryWrapper<ChatMessages> msgWrapper = new QueryWrapper<>();
                msgWrapper.eq("session_id", session.getId());
                msgWrapper.eq("sender_role", "cs");
                msgWrapper.orderByAsc("created_at").last("LIMIT 1");
                ChatMessages firstReply = chatMessagesMapper.selectOne(msgWrapper);
                if (firstReply != null && session.getCreatedAt() != null) {
                    long diffSeconds = java.time.Duration.between(session.getCreatedAt(), firstReply.getCreatedAt()).getSeconds();
                    if (diffSeconds > 0) {
                        totalResponseTime += diffSeconds;
                        sessionsWithResponse++;
                    }
                }
            }
            int avgResponseTime = sessionsWithResponse > 0 ? (int)(totalResponseTime / sessionsWithResponse) : 0;
            result.put("avgResponseTime", avgResponseTime);
        }

        return Result.success(result);
    }

    // 获取用户统计信息
    @GetMapping("/stats")
    public Result<Map<String, Object>> getUserStats(Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        // 统计订单数量 - 只统计已支付的订单（排除待付款）
        QueryWrapper<Orders> orderWrapper = new QueryWrapper<>();
        orderWrapper.eq("user_id", userId)
            .ne("status", "pending_payment");  // 排除待付款的订单
        Long orderCount = ordersMapper.selectCount(orderWrapper);

        // 累计消费金额（已支付的订单：待发货、已发货、待收货、已完成、退款中等）
        QueryWrapper<Orders> spentWrapper = new QueryWrapper<>();
        spentWrapper.eq("user_id", userId)
            .in("status", Arrays.asList("pending_shipment", "shipped", "pending_receipt", "completed", "refunded"));
        List<Orders> paidOrders = ordersMapper.selectList(spentWrapper);

        double totalSpent = 0;
        for (Orders order : paidOrders) {
            if (order.getTotalAmount() != null) {
                totalSpent += order.getTotalAmount().doubleValue();
            }
        }

        // 已退款金额（退款成功的订单）
        // 通过order_returns表查询退款成功的记录
        QueryWrapper<OrderReturns> returnWrapper = new QueryWrapper<>();
        returnWrapper.eq("user_id", userId);
        List<OrderReturns> returns = orderReturnsMapper.selectList(returnWrapper);

        double totalRefunded = 0;
        for (OrderReturns ret : returns) {
            if ("success".equals(ret.getStatus()) || "completed".equals(ret.getStatus())) {
                // 获取对应的订单金额
                Orders order = ordersMapper.selectById(ret.getOrderId());
                if (order != null && order.getTotalAmount() != null) {
                    totalRefunded += order.getTotalAmount().doubleValue();
                }
            }
        }

        Map<String, Object> stats = new HashMap<>();
        stats.put("orderCount", orderCount);
        stats.put("totalSpent", String.format("%.2f", totalSpent));
        stats.put("totalRefunded", String.format("%.2f", totalRefunded));

        return Result.success(stats);
    }

    // 更新用户信息
    @PutMapping("/info")
    public Result<Void> updateUserInfo(@RequestBody Users userParams, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();
        Users user = usersMapper.selectById(userId);
        if (user != null) {
            if (userParams.getUsername() != null) {
                user.setUsername(userParams.getUsername());
            }
            if (userParams.getPhone() != null) {
                user.setPhone(userParams.getPhone());
            }
            if (userParams.getEmail() != null) {
                user.setEmail(userParams.getEmail());
            }
            if (userParams.getAvatar() != null) {
                user.setAvatar(userParams.getAvatar());
            }
            if (userParams.getNickname() != null) {
                user.setNickname(userParams.getNickname());
            }
            if (userParams.getBio() != null) {
                user.setBio(userParams.getBio());
            }
            if (userParams.getSkills() != null) {
                user.setSkills(userParams.getSkills());
            }
            usersMapper.updateById(user);
        }
        return Result.success();
    }

    // 上传头像
    @PostMapping("/avatar")
    public Result<Map<String, String>> uploadAvatar(@RequestParam("file") MultipartFile file, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        if (file.isEmpty()) {
            return Result.error("文件为空");
        }

        try {
            // 限制文件大小 2MB
            if (file.getSize() > 2 * 1024 * 1024) {
                return Result.error("图片大小不能超过2MB");
            }

            // 限制文件类型
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return Result.error("只能上传图片文件");
            }

            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename != null && originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                : ".jpg";

            String newFilename = "avatar-" + UUID.randomUUID().toString() + extension;
            String uploadDir = System.getProperty("user.dir") + "/uploads";
            File dir = new File(uploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            File destFile = new File(uploadDir, newFilename);
            file.transferTo(destFile);

            String imageUrl = "/uploads/" + newFilename;

            // 更新用户头像
            Long userId = (Long) auth.getPrincipal();
            Users user = usersMapper.selectById(userId);
            if (user != null) {
                user.setAvatar(imageUrl);
                usersMapper.updateById(user);
            }

            Map<String, String> result = new HashMap<>();
            result.put("url", imageUrl);
            return Result.success(result);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("上传失败: " + e.getMessage());
        }
    }

    // 获取客服公开资料（顾客端查看）
    @GetMapping("/cs-profile/{csUserId}")
    public Result<Map<String, Object>> getCsProfileInfo(@PathVariable Long csUserId) {
        Users csUser = usersMapper.selectById(csUserId);
        if (csUser == null) {
            return Result.error("客服不存在");
        }
        if (!"cs".equals(csUser.getRole())) {
            return Result.error("该用户不是客服");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("id", csUser.getId());
        result.put("nickname", csUser.getNickname());
        result.put("avatar", csUser.getAvatar());
        result.put("bio", csUser.getBio());
        result.put("skills", csUser.getSkills());
        result.put("csNumber", csUser.getCsNumber());

        // 获取服务商家信息
        QueryWrapper<CsApplications> csWrapper = new QueryWrapper<>();
        csWrapper.eq("user_id", csUserId);
        csWrapper.orderByDesc("updated_at").last("LIMIT 1");
        CsApplications csApp = csApplicationsMapper.selectOne(csWrapper);
        if (csApp != null && csApp.getMerchantId() != null) {
            Merchants merchant = merchantsMapper.selectById(csApp.getMerchantId());
            if (merchant != null) {
                result.put("merchantId", merchant.getId());
                result.put("merchantName", merchant.getShopName());
                result.put("merchantLogo", merchant.getShopLogo());
                result.put("merchantPhone", merchant.getPhone());
            }
        }

        return Result.success(result);
    }

    // 获取用户地址列表
    @GetMapping("/addresses")
    public Result<List<UserAddresses>> getAddresses(Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();
        List<UserAddresses> addresses = userAddressesMapper.selectList(
            new QueryWrapper<UserAddresses>().eq("user_id", userId)
        );
        return Result.success(addresses);
    }

    // 添加地址
    @PostMapping("/addresses")
    public Result<Void> addAddress(@RequestBody UserAddresses address, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        // 验证必填字段
        if (address.getReceiverName() == null || address.getReceiverName().trim().isEmpty()) {
            return Result.error("请输入收货人姓名");
        }
        if (address.getPhone() == null || address.getPhone().trim().isEmpty()) {
            return Result.error("请输入联系电话");
        }
        if (address.getAddress() == null || address.getAddress().trim().isEmpty()) {
            return Result.error("请输入详细地址");
        }

        address.setUserId(userId);

        // 确保isDefault是整数
        if (address.getIsDefault() == null) {
            address.setIsDefault(0);
        }

        // 如果设为默认地址，先取消其他默认地址
        if (address.getIsDefault() == 1) {
            List<UserAddresses> existing = userAddressesMapper.selectList(
                new QueryWrapper<UserAddresses>().eq("user_id", userId)
            );
            for (UserAddresses addr : existing) {
                addr.setIsDefault(0);
                userAddressesMapper.updateById(addr);
            }
        }

        userAddressesMapper.insert(address);
        return Result.success();
    }

    // 更新地址
    @PutMapping("/addresses/{id}")
    public Result<Void> updateAddress(@PathVariable Long id, @RequestBody UserAddresses addressParams, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();
        UserAddresses address = userAddressesMapper.selectById(id);

        if (address != null && address.getUserId().equals(userId)) {
            // 验证必填字段
            if (addressParams.getReceiverName() != null && addressParams.getReceiverName().trim().isEmpty()) {
                return Result.error("收货人姓名不能为空");
            }
            if (addressParams.getPhone() != null && addressParams.getPhone().trim().isEmpty()) {
                return Result.error("联系电话不能为空");
            }
            if (addressParams.getAddress() != null && addressParams.getAddress().trim().isEmpty()) {
                return Result.error("详细地址不能为空");
            }

            // 如果设为默认地址，先取消其他默认地址
            if (addressParams.getIsDefault() != null && addressParams.getIsDefault() == 1) {
                List<UserAddresses> existing = userAddressesMapper.selectList(
                    new QueryWrapper<UserAddresses>().eq("user_id", userId)
                );
                for (UserAddresses addr : existing) {
                    if (!addr.getId().equals(id)) {
                        addr.setIsDefault(0);
                        userAddressesMapper.updateById(addr);
                    }
                }
            }

            if (addressParams.getReceiverName() != null) {
                address.setReceiverName(addressParams.getReceiverName());
            }
            if (addressParams.getPhone() != null) {
                address.setPhone(addressParams.getPhone());
            }
            if (addressParams.getAddress() != null) {
                address.setAddress(addressParams.getAddress());
            }
            if (addressParams.getIsDefault() != null) {
                address.setIsDefault(addressParams.getIsDefault());
            }
            userAddressesMapper.updateById(address);
        }
        return Result.success();
    }

    // 删除地址
    @DeleteMapping("/addresses/{id}")
    public Result<Void> deleteAddress(@PathVariable Long id, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();
        UserAddresses address = userAddressesMapper.selectById(id);

        if (address != null && address.getUserId().equals(userId)) {
            userAddressesMapper.deleteById(id);
        }
        return Result.success();
    }

    // 修改密码
    @PutMapping("/password")
    public Result<Void> changePassword(@RequestBody Map<String, String> params, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();
        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");

        Users user = usersMapper.selectById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }

        // 验证旧密码（支持BCrypt加密和明文两种方式）
        if (user.getPassword().startsWith("$2")) {
            // BCrypt加密的密码
            if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
                return Result.error("原密码错误");
            }
            user.setPassword(passwordEncoder.encode(newPassword));
        } else {
            // 明文密码（旧方式）
            if (!user.getPassword().equals(oldPassword)) {
                return Result.error("原密码错误");
            }
            user.setPassword(passwordEncoder.encode(newPassword));
        }

        usersMapper.updateById(user);
        return Result.success();
    }

    // 修改手机号
    @PutMapping("/phone")
    public Result<Void> changePhone(@RequestBody Map<String, String> params, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();
        String phone = params.get("phone");
        String code = params.get("code");

        // 简单验证：手机号不能为空
        if (phone == null || phone.isEmpty()) {
            return Result.error("手机号不能为空");
        }

        // 验证手机号格式
        if (!phone.matches("^1[3-9]\\d{9}$")) {
            return Result.error("手机号格式不正确");
        }

        // TODO: 实际项目中应该验证短信验证码
        // 这里简化处理：直接修改

        Users user = usersMapper.selectById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }

        user.setPhone(phone);
        usersMapper.updateById(user);
        return Result.success();
    }

    // 充值余额
    @PostMapping("/recharge")
    public Result<Void> recharge(@RequestBody Map<String, Object> params, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();
        Object amountObj = params.get("amount");

        if (amountObj == null) {
            return Result.error("充值金额不能为空");
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(amountObj.toString());
        } catch (NumberFormatException e) {
            return Result.error("充值金额格式不正确");
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return Result.error("充值金额必须大于0");
        }

        Users user = usersMapper.selectById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }

        // 更新余额
        BigDecimal currentBalance = user.getBalance();
        if (currentBalance == null) {
            currentBalance = BigDecimal.ZERO;
        }
        user.setBalance(currentBalance.add(amount));
        usersMapper.updateById(user);

        return Result.success();
    }

    // 获取用户优惠券列表
    @GetMapping("/coupons")
    public Result<List<Object>> getUserCoupons(@RequestParam(required = false) Long userId) {
        // 返回空列表（优惠券功能待实现）
        return Result.success(List.of());
    }
}
