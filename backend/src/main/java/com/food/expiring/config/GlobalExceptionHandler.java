package com.food.expiring.config;

import com.food.expiring.dto.Result;
import com.food.expiring.entity.LogEntry;
import com.food.expiring.mapper.LogsMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @Autowired
    private LogsMapper logsMapper;

    // 通用异常处理
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e, HttpServletRequest request) {
        logError(e, request, "SYSTEM_ERROR", "ERROR");
        e.printStackTrace();
        String detailedMessage = e.getClass().getSimpleName() + ": " + e.getMessage();
        return Result.error("系统错误: " + detailedMessage);
    }

    // 空指针异常
    @ExceptionHandler(NullPointerException.class)
    public Result<Void> handleNullPointerException(NullPointerException e, HttpServletRequest request) {
        logError(e, request, "NULL_POINTER", "ERROR");
        return Result.error("数据异常，请稍后重试");
    }

    // 非法参数异常
    @ExceptionHandler(IllegalArgumentException.class)
    public Result<Void> handleIllegalArgumentException(IllegalArgumentException e, HttpServletRequest request) {
        logError(e, request, "INVALID_ARGUMENT", "WARN");
        return Result.error("参数错误: " + e.getMessage());
    }

    // 方法参数类型不匹配（如路径变量类型错误）
    @ExceptionHandler(org.springframework.beans.TypeMismatchException.class)
    public Result<Void> handleTypeMismatchException(org.springframework.beans.TypeMismatchException e, HttpServletRequest request) {
        logError(e, request, "TYPE_MISMATCH", "WARN");
        String requiredType = e.getRequiredType() != null ? e.getRequiredType().getSimpleName() : "未知";
        Object providedValue = e.getValue();
        String valueStr = providedValue != null ? providedValue.toString() : "空";
        return Result.error("请求参数类型错误：需要 " + requiredType + " 类型，但提供了 '" + valueStr + "'");
    }

    // 权限不足
    @ExceptionHandler(AccessDeniedException.class)
    public Result<Void> handleAccessDeniedException(AccessDeniedException e, HttpServletRequest request) {
        logError(e, request, "ACCESS_DENIED", "WARN");
        return Result.error(403, "权限不足");
    }

    // 404 Not Found
    @ExceptionHandler(NoHandlerFoundException.class)
    public Result<Void> handleNoHandlerFoundException(NoHandlerFoundException e, HttpServletRequest request) {
        logError(e, request, "NOT_FOUND", "WARN");
        return Result.error(404, "接口不存在");
    }

    // 业务异常
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException e, HttpServletRequest request) {
        logError(e, request, "BUSINESS_ERROR", "WARN");
        return Result.error(e.getMessage());
    }

    // 静态资源或路径找不到异常（Spring框架内部错误，不记录日志）
    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    public Result<Void> handleNoResourceFoundException(org.springframework.web.servlet.resource.NoResourceFoundException e, HttpServletRequest request) {
        // 这类错误通常是客户端请求了一个不存在的API或静态资源，不记录日志
        return Result.error(404, "接口不存在");
    }

    // 记录错误日志
    private void logError(Exception e, HttpServletRequest request, String errorType, String level) {
        try {
            LogEntry log = new LogEntry();
            log.setLogType("backend_error");
            log.setLevel(level);
            log.setModule(getModuleFromPath(request.getRequestURI()));
            log.setAction(errorType);
            log.setContent(buildErrorContent(e, request));

            // 尝试获取当前登录用户信息
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                Object principal = auth.getPrincipal();
                if (principal instanceof Long) {
                    log.setUserId((Long) principal);
                } else if (principal instanceof Integer) {
                    log.setUserId(((Integer) principal).longValue());
                } else if (principal != null) {
                    try {
                        log.setUserId(Long.parseLong(principal.toString()));
                    } catch (NumberFormatException ignored) {}
                }
                log.setUsername(auth.getName());
                // 获取角色
                if (auth.getAuthorities() != null && !auth.getAuthorities().isEmpty()) {
                    String role = auth.getAuthorities().iterator().next().getAuthority();
                    log.setRole(role.replace("ROLE_", ""));
                }
            }

            logsMapper.insert(log);
        } catch (Exception ex) {
            // 记录日志失败不影响主业务
            ex.printStackTrace();
        }
    }

    // 从请求路径提取模块名
    private String getModuleFromPath(String path) {
        if (path == null) return "unknown";
        // /api/merchant/products -> merchant
        // /api/admin/users -> admin
        // /api/products/123 -> products
        String[] parts = path.split("/");
        if (parts.length >= 3) {
            return parts[2];
        }
        return "unknown";
    }

    // 构建错误内容
    private String buildErrorContent(Exception e, HttpServletRequest request) {
        StringBuilder sb = new StringBuilder();
        sb.append("接口: ").append(request.getMethod()).append(" ").append(request.getRequestURI());
        if (request.getQueryString() != null) {
            sb.append("?").append(request.getQueryString());
        }
        sb.append("\n错误: ").append(e.getClass().getSimpleName());
        sb.append("\n消息: ").append(e.getMessage());
        return sb.toString();
    }

    // 业务异常类
    public static class BusinessException extends RuntimeException {
        public BusinessException(String message) {
            super(message);
        }
    }
}
