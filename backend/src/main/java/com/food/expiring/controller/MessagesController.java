package com.food.expiring.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.food.expiring.dto.Result;
import com.food.expiring.entity.Messages;
import com.food.expiring.mapper.MessagesMapper;
import com.food.expiring.service.WebSocketService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
public class MessagesController {

    private final MessagesMapper messagesMapper;

    @Autowired
    private WebSocketService webSocketService;

    public MessagesController(MessagesMapper messagesMapper) {
        this.messagesMapper = messagesMapper;
    }

    // 获取当前用户的消息列表
    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String isRead,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String category,
            Authentication auth
    ) {
        Long userId = (Long) auth.getPrincipal();

        QueryWrapper<Messages> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        if (isRead != null && !isRead.isEmpty()) {
            wrapper.eq("is_read", isRead);
        }
        if (type != null && !type.isEmpty()) {
            // 支持多类型查询（用逗号分隔），如 "announcement,order"
            if (type.contains(",")) {
                String[] types = type.split(",");
                wrapper.in("type", Arrays.asList(types));
            } else {
                wrapper.eq("type", type);
            }
        }
        if (category != null && !category.isEmpty()) {
            wrapper.eq("category", category);
        }
        wrapper.orderByDesc("id");

        Page<Messages> messagesPage = messagesMapper.selectPage(
            new Page<>(page, pageSize), wrapper
        );

        Map<String, Object> data = new HashMap<>();
        data.put("records", messagesPage.getRecords());
        data.put("total", messagesPage.getTotal());

        return Result.success(data);
    }

    // 获取各类别未读消息数量
    @GetMapping("/unread-count-by-category")
    public Result<Map<String, Object>> getUnreadCountByCategory(Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        Map<String, Object> data = new HashMap<>();

        // 订单消息未读数 (category = 'order')
        QueryWrapper<Messages> orderWrapper = new QueryWrapper<>();
        orderWrapper.eq("user_id", userId);
        orderWrapper.eq("is_read", "unread");
        orderWrapper.eq("category", "order");
        data.put("order", messagesMapper.selectCount(orderWrapper));

        // 系统消息未读数 (category = 'announcement')
        QueryWrapper<Messages> announcementWrapper = new QueryWrapper<>();
        announcementWrapper.eq("user_id", userId);
        announcementWrapper.eq("is_read", "unread");
        announcementWrapper.eq("category", "announcement");
        data.put("announcement", messagesMapper.selectCount(announcementWrapper));

        // 客服消息未读数 (category = 'cs')
        QueryWrapper<Messages> csWrapper = new QueryWrapper<>();
        csWrapper.eq("user_id", userId);
        csWrapper.eq("is_read", "unread");
        csWrapper.eq("category", "cs");
        data.put("cs", messagesMapper.selectCount(csWrapper));

        // 总未读数
        QueryWrapper<Messages> totalWrapper = new QueryWrapper<>();
        totalWrapper.eq("user_id", userId);
        totalWrapper.eq("is_read", "unread");
        data.put("total", messagesMapper.selectCount(totalWrapper));

        return Result.success(data);
    }

    // 标记指定分类的消息为已读
    @PutMapping("/read-by-category")
    public Result<Void> markCategoryAsRead(@RequestParam String category, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();

        Messages message = new Messages();
        message.setIsRead("read");
        messagesMapper.update(message,
            new QueryWrapper<Messages>()
                .eq("user_id", userId)
                .eq("is_read", "unread")
                .eq("category", category)
        );
        return Result.success();
    }

    // 标记消息为已读
    @PutMapping("/{id}/read")
    public Result<Map<String, Object>> markAsRead(@PathVariable Long id, Authentication auth) {
        Messages message = messagesMapper.selectById(id);
        if (message != null) {
            message.setIsRead("read");
            messagesMapper.updateById(message);
        }

        // 返回更新后的未读数
        Long userId = (Long) auth.getPrincipal();
        Map<String, Object> data = getUnreadCountMap(userId);

        return Result.success(data);
    }

    // 获取未读数Map的辅助方法
    private Map<String, Object> getUnreadCountMap(Long userId) {
        Map<String, Object> data = new HashMap<>();

        QueryWrapper<Messages> orderWrapper = new QueryWrapper<>();
        orderWrapper.eq("user_id", userId);
        orderWrapper.eq("is_read", "unread");
        orderWrapper.eq("category", "order");
        data.put("order", messagesMapper.selectCount(orderWrapper));

        QueryWrapper<Messages> announcementWrapper = new QueryWrapper<>();
        announcementWrapper.eq("user_id", userId);
        announcementWrapper.eq("is_read", "unread");
        announcementWrapper.eq("category", "announcement");
        data.put("announcement", messagesMapper.selectCount(announcementWrapper));

        QueryWrapper<Messages> csWrapper = new QueryWrapper<>();
        csWrapper.eq("user_id", userId);
        csWrapper.eq("is_read", "unread");
        csWrapper.eq("category", "cs");
        data.put("cs", messagesMapper.selectCount(csWrapper));

        QueryWrapper<Messages> totalWrapper = new QueryWrapper<>();
        totalWrapper.eq("user_id", userId);
        totalWrapper.eq("is_read", "unread");
        data.put("total", messagesMapper.selectCount(totalWrapper));

        return data;
    }

    // 标记所有消息为已读
    @PutMapping("/read-all")
    public Result<Map<String, Object>> markAllAsRead(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();

        Messages message = new Messages();
        message.setIsRead("read");
        messagesMapper.update(message,
            new QueryWrapper<Messages>().eq("user_id", userId).eq("is_read", "unread")
        );

        // 返回更新后的未读数
        Map<String, Object> data = getUnreadCountMap(userId);
        return Result.success(data);
    }

    // 发送消息给用户（供商家和客服使用）
    @PostMapping("/send")
    public Result<Void> sendMessage(@RequestBody Map<String, Object> params) {
        Long userId = Long.valueOf(params.get("userId").toString());
        String type = params.get("type").toString();
        String category = params.containsKey("category") ? params.get("category").toString() : null;
        String title = params.get("title").toString();
        String content = params.get("content").toString();
        Long relatedId = params.get("relatedId") != null ?
            Long.valueOf(params.get("relatedId").toString()) : null;

        Messages message = new Messages();
        message.setUserId(userId);
        message.setType(type);
        message.setCategory(category);
        message.setTitle(title);
        message.setContent(content);
        message.setRelatedId(relatedId);
        message.setIsRead("unread");

        messagesMapper.insert(message);

        // 发送 WebSocket 实时通知
        webSocketService.sendNotification(userId, title, content, type, relatedId);

        return Result.success();
    }

    // 清空已读消息
    @DeleteMapping("/read")
    public Result<Void> clearReadMessages(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();

        // 删除该用户已读的消息
        messagesMapper.delete(
            new QueryWrapper<Messages>()
                .eq("user_id", userId)
                .eq("is_read", "read")
        );

        return Result.success();
    }
}
