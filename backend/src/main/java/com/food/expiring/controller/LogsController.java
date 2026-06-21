package com.food.expiring.controller;

import com.food.expiring.dto.Result;
import com.food.expiring.entity.Merchants;
import com.food.expiring.mapper.MerchantsMapper;
import com.food.expiring.service.LogService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class LogsController {

    @Autowired
    private LogService logService;

    @Autowired
    private MerchantsMapper merchantsMapper;

    // 接收前端日志上报（无需认证，前端自动上报）
    @PostMapping("/logs/report")
    public Result<Void> reportLog(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        try {
            String type = (String) params.get("type");
            String module = (String) params.get("module");
            String action = (String) params.get("action");
            String content = (String) params.get("content");

            Long userId = null;
            String username = null;
            String role = null;


            // 使用通用的 logOperation 方法记录
            logService.logOperation(userId, username, role, module, action, null, content);

            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("记录日志失败");
        }
    }

    // 商家端 - 获取商家操作日志
    @GetMapping("/merchant/logs")
    public Result<Map<String, Object>> getMerchantLogs(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            Authentication auth
    ) {
        Long userId = extractUserId(auth);
        if (userId == null) {
            return Result.error("未登录或登录已过期");
        }

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
                new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }

        Map<String, Object> data = logService.getMerchantLogs(
                merchant.getUserId(), page, pageSize, type, action, keyword, startTime, endTime
        );

        return Result.success(data);
    }

    // 管理端 - 获取所有日志
    @GetMapping("/admin/logs")
    public Result<Map<String, Object>> getAdminLogs(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime
    ) {
        try {
            Map<String, Object> data = logService.getAdminLogs(
                    page, pageSize, module, action, userId, keyword, startTime, endTime
            );
            return Result.success(data);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("获取日志列表失败: " + e.getMessage());
        }
    }

    // 管理端 - 获取日志统计
    @GetMapping("/admin/logs/stats")
    public Result<Map<String, Object>> getLogStats(
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime
    ) {
        try {
            Map<String, Object> stats = logService.getLogStats(startTime, endTime);
            return Result.success(stats);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("获取日志统计失败: " + e.getMessage());
        }
    }

    // 记录业务日志（供其他服务调用）
    @PostMapping("/logs/business")
    public Result<Void> logBusiness(@RequestBody Map<String, Object> params, Authentication auth, HttpServletRequest request) {
        try {
            Long userId = extractUserId(auth);
            String username = auth != null ? (String) auth.getDetails() : null;
            String role = getUserRole(auth);
            String module = (String) params.get("module");
            String action = (String) params.get("action");
            String content = (String) params.get("content");
            String ipAddress = getClientIp(request);

            logService.logOperation(userId, username, role, module, action, null, content);

            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("记录日志失败");
        }
    }

    // 记录安全日志
    @PostMapping("/logs/security")
    public Result<Void> logSecurity(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        try {
            Long userId = params.get("userId") != null ? Long.parseLong(params.get("userId").toString()) : null;
            String username = (String) params.get("username");
            String role = (String) params.get("role");
            String action = (String) params.get("action");
            String content = (String) params.get("content");
            String ipAddress = getClientIp(request);

            logService.logOperation(userId, username, role, LogService.MODULE_PERMISSION, action, null, content);

            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("记录日志失败");
        }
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

    // 获取用户角色
    private String getUserRole(Authentication auth) {
        if (auth == null || auth.getAuthorities() == null) {
            return null;
        }
        return auth.getAuthorities().stream()
                .findFirst()
                .map(a -> a.getAuthority().replace("ROLE_", ""))
                .orElse(null);
    }

    // 获取客户端IP
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 如果是代理，取第一个IP
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
