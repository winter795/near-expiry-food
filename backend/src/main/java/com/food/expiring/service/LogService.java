package com.food.expiring.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.food.expiring.entity.LogEntry;
import com.food.expiring.mapper.LogsMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class LogService {

    @Autowired
    private LogsMapper logsMapper;

    // ==================== 日志类型常量 ====================
    // 模块类型
    public static final String MODULE_LOGIN = "login";           // 登录登出
    public static final String MODULE_USER = "user";             // 用户管理
    public static final String MODULE_MERCHANT = "merchant";     // 商家管理
    public static final String MODULE_CUSTOMER_SERVICE = "cs";  // 客服管理
    public static final String MODULE_PRODUCT = "product";       // 商品管理
    public static final String MODULE_ORDER = "order";          // 订单管理
    public static final String MODULE_ANNOUNCEMENT = "announcement"; // 公告管理
    public static final String MODULE_PERMISSION = "permission"; // 权限管理

    // 操作类型
    public static final String ACTION_LOGIN = "登录系统";
    public static final String ACTION_LOGOUT = "退出系统";
    public static final String ACTION_VIEW = "查看";
    public static final String ACTION_CREATE = "新增";
    public static final String ACTION_UPDATE = "编辑";
    public static final String ACTION_DELETE = "删除";
    public static final String ACTION_APPROVE = "审核通过";
    public static final String ACTION_REJECT = "审核拒绝";
    public static final String ACTION_ENABLE = "启用";
    public static final String ACTION_DISABLE = "禁用";
    public static final String ACTION_ASSIGN = "分配";
    public static final String ACTION_REMOVE = "移除";

    // 级别
    public static final String LEVEL_INFO = "INFO";
    public static final String LEVEL_WARN = "WARN";
    public static final String LEVEL_ERROR = "ERROR";

    // ==================== 通用日志记录方法 ====================

    /**
     * 记录用户操作日志（最通用的方法）
     */
    public void logOperation(Long userId, String username, String role, String module,
                             String action, String target, String detail) {
        LogEntry log = new LogEntry();
        log.setUserId(userId);
        log.setUsername(username);
        log.setRole(role);
        log.setModule(module);
        log.setAction(action);
        log.setContent(buildContent(action, target, detail));
        log.setLevel(LEVEL_INFO);
        log.setLogType("user_behavior");
        logsMapper.insert(log);
    }

    /**
     * 记录登录日志
     */
    public void logLogin(Long userId, String username, String role) {
        logOperation(userId, username, role, MODULE_LOGIN, ACTION_LOGIN,
                username, "用户登录系统");
    }

    /**
     * 记录登出日志
     */
    public void logLogout(Long userId, String username, String role) {
        logOperation(userId, username, role, MODULE_LOGIN, ACTION_LOGOUT,
                username, "用户退出系统");
    }

    /**
     * 记录商家入驻审核
     */
    public void logMerchantApproval(Long adminId, String adminName, String merchantName,
                                   boolean approved, String reason) {
        String action = approved ? ACTION_APPROVE : ACTION_REJECT;
        String detail = approved ? "审核通过商家入驻申请" : "审核拒绝商家入驻申请，原因：" + (reason != null ? reason : "未填写");
        logOperation(adminId, adminName, "admin", MODULE_MERCHANT, action,
                merchantName, detail);
    }

    /**
     * 记录客服注册审核
     */
    public void logCsApproval(Long adminId, String adminName, String csName,
                              boolean approved, String reason) {
        String action = approved ? ACTION_APPROVE : ACTION_REJECT;
        String detail = approved ? "审核通过客服注册申请" : "审核拒绝客服注册申请，原因：" + (reason != null ? reason : "未填写");
        logOperation(adminId, adminName, "admin", MODULE_CUSTOMER_SERVICE, action,
                csName, detail);
    }

    /**
     * 记录商品操作
     */
    public void logProductOperation(Long userId, String username, String role,
                                    String action, String productName, String detail) {
        logOperation(userId, username, role, MODULE_PRODUCT, action,
                productName, detail);
    }

    /**
     * 记录订单操作
     */
    public void logOrderOperation(Long userId, String username, String role,
                                   String action, String orderId, String detail) {
        logOperation(userId, username, role, MODULE_ORDER, action,
                "订单#" + orderId, detail);
    }

    /**
     * 记录公告操作
     */
    public void logAnnouncementOperation(Long userId, String username, String role,
                                         String action, String title, String detail) {
        logOperation(userId, username, role, MODULE_ANNOUNCEMENT, action,
                title, detail);
    }

    /**
     * 记录用户管理操作
     */
    public void logUserOperation(Long adminId, String adminName, String action,
                                  String targetUsername, String detail) {
        logOperation(adminId, adminName, "admin", MODULE_USER, action,
                targetUsername, detail);
    }

    /**
     * 记录权限变更
     */
    public void logPermissionChange(Long adminId, String adminName, String action,
                                     String targetName, String permission) {
        logOperation(adminId, adminName, "admin", MODULE_PERMISSION, action,
                targetName, "权限变更：" + permission);
    }

    /**
     * 记录商家启用/禁用
     */
    public void logMerchantStatusChange(Long adminId, String adminName, String merchantName,
                                        boolean enabled) {
        String action = enabled ? ACTION_ENABLE : ACTION_DISABLE;
        String detail = enabled ? "启用商家账号" : "禁用商家账号";
        logOperation(adminId, adminName, "admin", MODULE_MERCHANT, action,
                merchantName, detail);
    }

    /**
     * 记录客服启用/禁用
     */
    public void logCsStatusChange(Long adminId, String adminName, String csName,
                                   boolean enabled) {
        String action = enabled ? ACTION_ENABLE : ACTION_DISABLE;
        String detail = enabled ? "启用客服账号" : "禁用客服账号";
        logOperation(adminId, adminName, "admin", MODULE_CUSTOMER_SERVICE, action,
                csName, detail);
    }

    // ==================== 构建日志内容 ====================
    private String buildContent(String action, String target, String detail) {
        StringBuilder sb = new StringBuilder();
        sb.append(action);
        if (target != null && !target.isEmpty()) {
            sb.append(" [").append(target).append("]");
        }
        if (detail != null && !detail.isEmpty()) {
            sb.append(" - ").append(detail);
        }
        return sb.toString();
    }

    // ==================== 查询方法 ====================

    /**
     * 获取管理员日志列表（支持多种筛选条件）
     */
    public Map<String, Object> getAdminLogs(Integer page, Integer pageSize,
                                              String module, String action, Long userId,
                                              String keyword, String startTime, String endTime) {
        QueryWrapper<LogEntry> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("id");

        // 模块筛选
        if (StringUtils.hasText(module)) {
            wrapper.eq("module", module);
        }
        // 操作类型筛选
        if (StringUtils.hasText(action)) {
            wrapper.like("action", action);
        }
        // 用户ID筛选
        if (userId != null) {
            wrapper.eq("user_id", userId);
        }
        // 关键词搜索
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like("content", keyword)
                    .or().like("username", keyword)
                    .or().like("action", keyword));
        }
        // 时间范围
        if (StringUtils.hasText(startTime)) {
            wrapper.ge("created_at", startTime);
        }
        if (StringUtils.hasText(endTime)) {
            wrapper.le("created_at", endTime + " 23:59:59");
        }

        Page<LogEntry> logPage = new Page<>(page, pageSize);
        Page<LogEntry> result = logsMapper.selectPage(logPage, wrapper);

        Map<String, Object> data = new HashMap<>();
        data.put("records", result.getRecords());
        data.put("total", result.getTotal());
        data.put("page", result.getCurrent());
        data.put("pageSize", result.getSize());

        return data;
    }

    /**
     * 获取商家日志列表（支持多种筛选条件）
     */
    public Map<String, Object> getMerchantLogs(Long merchantUserId, Integer page, Integer pageSize,
                                              String module, String action,
                                              String keyword, String startTime, String endTime) {
        QueryWrapper<LogEntry> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("id");

        // 商家用户ID筛选
        if (merchantUserId != null) {
            wrapper.eq("user_id", merchantUserId);
        }
        // 模块筛选
        if (StringUtils.hasText(module)) {
            wrapper.eq("module", module);
        }
        // 操作类型筛选
        if (StringUtils.hasText(action)) {
            wrapper.like("action", action);
        }
        // 关键词搜索
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like("content", keyword)
                    .or().like("username", keyword)
                    .or().like("action", keyword));
        }
        // 时间范围
        if (StringUtils.hasText(startTime)) {
            wrapper.ge("created_at", startTime);
        }
        if (StringUtils.hasText(endTime)) {
            wrapper.le("created_at", endTime + " 23:59:59");
        }

        Page<LogEntry> logPage = new Page<>(page, pageSize);
        Page<LogEntry> result = logsMapper.selectPage(logPage, wrapper);

        Map<String, Object> data = new HashMap<>();
        data.put("records", result.getRecords());
        data.put("total", result.getTotal());
        data.put("page", result.getCurrent());
        data.put("pageSize", result.getSize());

        return data;
    }

    /**
     * 获取日志统计
     */
    public Map<String, Object> getLogStats(String startTime, String endTime) {
        Map<String, Object> stats = new HashMap<>();

        // 今日操作数
        QueryWrapper<LogEntry> todayWrapper = new QueryWrapper<>();
        todayWrapper.apply("DATE(created_at) = CURDATE()");
        stats.put("todayCount", logsMapper.selectCount(todayWrapper));

        // 本周操作数
        QueryWrapper<LogEntry> weekWrapper = new QueryWrapper<>();
        weekWrapper.apply("YEARWEEK(created_at, 1) = YEARWEEK(CURDATE(), 1)");
        stats.put("weekCount", logsMapper.selectCount(weekWrapper));

        // 本月操作数
        QueryWrapper<LogEntry> monthWrapper = new QueryWrapper<>();
        monthWrapper.apply("DATE_FORMAT(created_at, '%Y-%m') = DATE_FORMAT(CURDATE(), '%Y-%m')");
        stats.put("monthCount", logsMapper.selectCount(monthWrapper));

        // 总操作数
        stats.put("totalCount", logsMapper.selectCount(null));

        return stats;
    }

    /**
     * 获取最近的操作日志（用于仪表盘显示）
     */
    public Map<String, Object> getRecentLogs(Integer limit) {
        QueryWrapper<LogEntry> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("id");
        wrapper.last("LIMIT " + limit);

        Map<String, Object> data = new HashMap<>();
        data.put("records", logsMapper.selectList(wrapper));
        return data;
    }
}
