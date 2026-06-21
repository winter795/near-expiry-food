package com.food.expiring.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.food.expiring.dto.LoginRequest;
import com.food.expiring.dto.RegisterRequest;
import com.food.expiring.dto.Result;
import com.food.expiring.entity.CsApplications;
import com.food.expiring.entity.Merchants;
import com.food.expiring.entity.Messages;
import com.food.expiring.entity.Users;
import com.food.expiring.mapper.CsApplicationsMapper;
import com.food.expiring.mapper.MerchantsMapper;
import com.food.expiring.mapper.MessagesMapper;
import com.food.expiring.mapper.UsersMapper;
import com.food.expiring.service.LogService;
import com.food.expiring.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsersMapper usersMapper;
    private final MerchantsMapper merchantsMapper;
    private final CsApplicationsMapper csApplicationsMapper;
    private final MessagesMapper messagesMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final LogService logService;

    @Autowired
    public AuthController(UsersMapper usersMapper, MerchantsMapper merchantsMapper,
                        CsApplicationsMapper csApplicationsMapper, MessagesMapper messagesMapper,
                        PasswordEncoder passwordEncoder, JwtUtils jwtUtils, LogService logService) {
        this.usersMapper = usersMapper;
        this.merchantsMapper = merchantsMapper;
        this.csApplicationsMapper = csApplicationsMapper;
        this.messagesMapper = messagesMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
        this.logService = logService;
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        Users user = null;

        // 顾客登录使用手机号，商家和客服使用用户名
        if ("customer".equals(request.getRole())) {
            user = usersMapper.selectOne(
                    new QueryWrapper<Users>()
                            .eq("phone", request.getPhone())
            );
        } else {
            user = usersMapper.selectOne(
                    new QueryWrapper<Users>()
                            .eq("username", request.getUsername())
            );
        }

        if (user == null) {
            return Result.error(401, "账号或密码错误");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            // 记录登录失败
            String loginId = "customer".equals(request.getRole()) ? request.getPhone() : request.getUsername();
            logService.logOperation(null, loginId, request.getRole() != null ? request.getRole() : "unknown",
                    LogService.MODULE_LOGIN, "登录失败", loginId, "密码错误");
            return Result.error(401, "账号或密码错误");
        }

        if (user.getStatus() == 0) {
            String reason = user.getDisableReason();
            // 记录登录被拒
            logService.logOperation(user.getId(), user.getUsername(), user.getRole(),
                    LogService.MODULE_LOGIN, "登录被拒", user.getUsername(), "账号已被禁用");
            if (reason != null && !reason.isEmpty()) {
                return Result.error(403, "账号已被禁用，原因：" + reason);
            }
            return Result.error(403, "账号已被禁用");
        }

        // 验证角色
        if (request.getRole() != null && !request.getRole().equals(user.getRole())) {
            return Result.error(401, "角色不匹配");
        }

        // 商家需要审核通过才能登录
        if ("merchant".equals(user.getRole())) {
            Merchants merchant = merchantsMapper.selectOne(
                    new QueryWrapper<Merchants>().eq("user_id", user.getId()).last("LIMIT 1")
            );
            // 如果没有商家记录或审核状态不是approved，则禁止登录
            if (merchant == null || !"approved".equals(merchant.getApprovalStatus())) {
                logService.logOperation(user.getId(), user.getUsername(), user.getRole(),
                        LogService.MODULE_LOGIN, "登录被拒", user.getUsername(), "商家待审核");
                return Result.error(403, "商家账号待审核或已拒绝，请等待管理员审核通过后登录");
            }
        }

        // 客服需要商家审核通过才能登录
        if ("cs".equals(user.getRole())) {
            CsApplications csApp = csApplicationsMapper.selectOne(
                    new QueryWrapper<CsApplications>().eq("user_id", user.getId()).last("LIMIT 1")
            );
            if (csApp == null) {
                return Result.error(403, "客服账号信息不存在");
            }
            // 商家审核未通过
            if (!"approved".equals(csApp.getMerchantApproved())) {
                return Result.error(403, "客服账号待商家审核或已拒绝，请等待商家审核通过后登录");
            }
        }

        // 记录登录成功
        logService.logLogin(user.getId(), user.getUsername(), user.getRole());

        String token = jwtUtils.generateToken(user.getId(), user.getUsername(), user.getRole());

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("userId", user.getId());
        data.put("username", user.getUsername());
        data.put("nickname", user.getNickname());
        data.put("role", user.getRole());
        data.put("avatar", user.getAvatar());
        data.put("balance", user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO);

        return Result.success(data);
    }

    @PostMapping("/register")
    public Result<Void> register(@RequestBody RegisterRequest request) {
        // 检查用户名是否已存在
        Users existUser = usersMapper.selectOne(
                new QueryWrapper<Users>()
                        .eq("username", request.getUsername())
        );

        if (existUser != null) {
            return Result.error("用户名已存在");
        }

        Users user = new Users();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setRole(request.getRole() != null ? request.getRole() : "customer");
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());

        usersMapper.insert(user);

        return Result.success();
    }

    @PostMapping("/logout")
    public Result<Void> logout(org.springframework.security.core.Authentication auth, HttpServletRequest request) {
        if (auth != null) {
            String username = auth.getName();
            String role = auth.getAuthorities() != null && auth.getAuthorities().iterator().hasNext()
                    ? auth.getAuthorities().iterator().next().getAuthority() : "unknown";
            // 查找用户ID
            QueryWrapper<Users> wrapper = new QueryWrapper<>();
            wrapper.eq("username", username);
            Users user = usersMapper.selectOne(wrapper);
            Long userId = user != null ? user.getId() : null;
            logService.logLogout(userId, username, role);
        }
        return Result.success();
    }

    // 商家/客服注册申请
    @PostMapping("/register-apply")
    public Result<Void> registerApply(@RequestBody Map<String, Object> params) {
        try {
        String role = (String) params.get("role");
        String username = (String) params.get("username");
        String password = (String) params.get("password");
        String phone = (String) params.get("phone");
        String email = (String) params.get("email");

        // 客服自动生成用户名（如果没提供）
        if ("cs".equals(role)) {
            if (username == null || username.trim().isEmpty()) {
                username = "cs_" + System.currentTimeMillis();
            } else {
                // 检查用户名是否已存在
                Users existUser = usersMapper.selectOne(
                        new QueryWrapper<Users>().eq("username", username)
                );
                if (existUser != null) {
                    return Result.error("用户名已存在");
                }
            }
        } else if ("merchant".equals(role)) {
            // 商家必须提供用户名
            if (username == null || username.trim().isEmpty()) {
                return Result.error("请输入账号");
            }
            // 检查用户名是否已存在
            Users existUser = usersMapper.selectOne(
                    new QueryWrapper<Users>().eq("username", username)
            );
            if (existUser != null) {
                return Result.error("账号已存在");
            }
        }

        // 创建用户
        Users user = new Users();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setPhone(phone);
        user.setEmail(email);
        user.setRole(role);
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        usersMapper.insert(user);

        // 如果是商家，创建商家记录
        if ("merchant".equals(role)) {
            Merchants merchant = new Merchants();
            merchant.setUserId(user.getId());
            merchant.setShopName((String) params.get("shopName"));
            merchant.setDescription((String) params.get("description"));
            merchant.setAddress((String) params.get("address"));
            merchant.setPhone(phone);
            merchant.setEmail(email);
            merchant.setBusinessHours((String) params.get("businessHours"));
            merchant.setApprovalStatus("pending");
            merchant.setStatus("active");
            merchant.setLicenseImage((String) params.get("licenseImage"));
            merchant.setContactName((String) params.get("contactName"));
            merchant.setCreatedAt(LocalDateTime.now());
            merchantsMapper.insert(merchant);
        }
        // 如果是客服，创建客服申请记录
        if ("cs".equals(role)) {
            CsApplications csApp = new CsApplications();
            csApp.setUserId(user.getId());
            csApp.setMerchantId(params.get("merchantId") != null ? ((Number) params.get("merchantId")).longValue() : null);
            csApp.setRealName((String) params.get("realName"));
            csApp.setIdCard((String) params.get("idCard"));
            csApp.setPhone(phone);
            csApp.setEmail(email);
            csApp.setExperience((String) params.get("experience"));
            csApp.setPhoto((String) params.get("photo"));
            csApp.setApprovalStatus("approved");  // 不再需要管理员审核
            csApp.setMerchantApproved("pending");
            csApp.setCreatedAt(LocalDateTime.now());
            csApp.setUpdatedAt(LocalDateTime.now());
            csApplicationsMapper.insert(csApp);

            // 如果选择了服务商家，通知该商家
            if (params.get("merchantId") != null) {
                Long merchantId = ((Number) params.get("merchantId")).longValue();
                Merchants merchant = merchantsMapper.selectById(merchantId);
                if (merchant != null) {
                    Messages message = new Messages();
                    message.setUserId(merchant.getUserId());
                    message.setType("cs_application");
                    message.setCategory("cs");
                    message.setTitle("新的客服入驻申请");
                    message.setContent("有新的客服 " + csApp.getRealName() + " 申请加入您的店铺，请前往员工管理页面审核。");
                    message.setRelatedId(csApp.getId());
                    message.setIsRead("unread");
                    messagesMapper.insert(message);
                }
            }
        }

        return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("注册失败: " + e.getMessage());
        }
    }
}
