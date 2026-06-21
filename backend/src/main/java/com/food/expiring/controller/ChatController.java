package com.food.expiring.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.food.expiring.dto.Result;
import com.food.expiring.entity.ChatMessages;
import com.food.expiring.entity.ChatSessions;
import com.food.expiring.entity.Merchants;
import com.food.expiring.entity.Orders;
import com.food.expiring.entity.Users;
import com.food.expiring.mapper.ChatMessagesMapper;
import com.food.expiring.mapper.ChatSessionsMapper;
import com.food.expiring.mapper.MerchantsMapper;
import com.food.expiring.mapper.OrdersMapper;
import com.food.expiring.mapper.UsersMapper;
import com.food.expiring.service.WebSocketService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatSessionsMapper chatSessionsMapper;
    private final ChatMessagesMapper chatMessagesMapper;
    private final UsersMapper usersMapper;
    private final OrdersMapper ordersMapper;
    private final MerchantsMapper merchantsMapper;
    private final WebSocketService webSocketService;

    public ChatController(ChatSessionsMapper chatSessionsMapper,
                         ChatMessagesMapper chatMessagesMapper,
                         UsersMapper usersMapper,
                         OrdersMapper ordersMapper,
                         MerchantsMapper merchantsMapper,
                         WebSocketService webSocketService) {
        this.chatSessionsMapper = chatSessionsMapper;
        this.chatMessagesMapper = chatMessagesMapper;
        this.usersMapper = usersMapper;
        this.ordersMapper = ordersMapper;
        this.merchantsMapper = merchantsMapper;
        this.webSocketService = webSocketService;
    }

    // 获取或创建会话
    @PostMapping("/session")
    public Result<Map<String, Object>> getOrCreateSession(@RequestBody Map<String, Object> body, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        Long merchantId = body.get("merchantId") != null ? Long.valueOf(body.get("merchantId").toString()) : null;

        // 如果有merchantId，检查该商家是否有客服
        if (merchantId != null) {
            // 查询该商家的客服（用户role=cs且merchantId=merchantId）
            QueryWrapper<Users> csWrapper = new QueryWrapper<>();
            csWrapper.eq("role", "cs");
            csWrapper.eq("merchant_id", merchantId);
            csWrapper.eq("status", 1);
            csWrapper.last("LIMIT 1");
            Users csUser = usersMapper.selectOne(csWrapper);

            // 如果没有找到在线客服，返回错误
            if (csUser == null) {
                Map<String, Object> errorData = new HashMap<>();
                errorData.put("noCs", true);
                errorData.put("message", "当前商家还没有客服，请稍后再试");
                return Result.success(errorData);
            }

            // 找到客服，检查是否已有该商家对应的会话
            QueryWrapper<ChatSessions> sessionWrapper = new QueryWrapper<>();
            sessionWrapper.eq("user_id", userId);
            sessionWrapper.eq("merchant_id", merchantId);
            ChatSessions session = chatSessionsMapper.selectOne(sessionWrapper);

            if (session == null) {
                session = new ChatSessions();
                session.setUserId(userId);
                session.setMerchantId(merchantId);
                session.setCsId(csUser.getId());
                session.setStatus("active");
                session.setCustomerUnreadCount(0);
                session.setCsUnreadCount(0);
                session.setCreatedAt(LocalDateTime.now());
                session.setUpdatedAt(LocalDateTime.now());
                chatSessionsMapper.insert(session);
            }

            Map<String, Object> data = new HashMap<>();
            data.put("sessionId", session.getId());
            data.put("customerUnreadCount", session.getCustomerUnreadCount() != null ? session.getCustomerUnreadCount() : 0);
            data.put("csUnreadCount", session.getCsUnreadCount() != null ? session.getCsUnreadCount() : 0);
            data.put("csId", csUser.getId());
            data.put("csAvatar", csUser.getAvatar() != null ? csUser.getAvatar() : "");
            data.put("csNickname", csUser.getNickname() != null ? csUser.getNickname() : "客服");
            // 添加客服对应的商家名称
            if (csUser.getMerchantId() != null) {
                Merchants csMerchant = merchantsMapper.selectById(csUser.getMerchantId());
                if (csMerchant != null) {
                    data.put("csMerchantName", csMerchant.getShopName());
                }
            }

            return Result.success(data);
        }

        // 没有merchantId时的原有逻辑（全局客服）
        QueryWrapper<ChatSessions> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.isNull("merchant_id");
        ChatSessions session = chatSessionsMapper.selectOne(wrapper);

        if (session == null) {
            session = new ChatSessions();
            session.setUserId(userId);
            session.setStatus("active");
            session.setCustomerUnreadCount(0);
            session.setCsUnreadCount(0);
            session.setCreatedAt(LocalDateTime.now());
            session.setUpdatedAt(LocalDateTime.now());
            chatSessionsMapper.insert(session);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("sessionId", session.getId());
        data.put("customerUnreadCount", session.getCustomerUnreadCount() != null ? session.getCustomerUnreadCount() : 0);
        data.put("csUnreadCount", session.getCsUnreadCount() != null ? session.getCsUnreadCount() : 0);

        // 获取当前会话关联的客服信息
        Long csId = session.getCsId();
        if (csId != null) {
            Users csUser = usersMapper.selectById(csId);
            if (csUser != null) {
                data.put("csId", csUser.getId());
                data.put("csAvatar", csUser.getAvatar() != null ? csUser.getAvatar() : "");
                data.put("csNickname", csUser.getNickname() != null ? csUser.getNickname() : "客服");
            }
        } else {
            // 如果没有分配客服，查询第一个在线的客服作为默认客服
            QueryWrapper<Users> csWrapper = new QueryWrapper<>();
            csWrapper.eq("role", "cs");
            csWrapper.eq("status", 1);
            csWrapper.last("LIMIT 1");
            Users defaultCs = usersMapper.selectOne(csWrapper);
            if (defaultCs != null) {
                data.put("csId", defaultCs.getId());
                data.put("csAvatar", defaultCs.getAvatar() != null ? defaultCs.getAvatar() : "");
                data.put("csNickname", defaultCs.getNickname() != null ? defaultCs.getNickname() : "临食购小助手");
            } else {
                // 如果没有在线客服，返回错误
                data.put("noCs", true);
                data.put("message", "当前没有客服在线，请稍后再试");
                data.put("csAvatar", "");
                data.put("csNickname", "临食购小助手");
            }
        }

        return Result.success(data);
    }

    // 获取当前用户的未读消息数量
    @GetMapping("/unread-count")
    public Result<Map<String, Object>> getUnreadCount(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        String role = auth.getAuthorities().toString();

        QueryWrapper<ChatSessions> wrapper = new QueryWrapper<>();

        // 如果是商家，查询商家发起的会话（initiator_role = 'merchant' 且 initiator_id = userId）
        // 或者查询 user_id = userId 的会话（兼容旧数据）
        if (role.contains("merchant")) {
            wrapper.and(w -> w.eq("initiator_role", "merchant").eq("initiator_id", userId));
            wrapper.or(w -> w.eq("user_id", userId));
        } else if (role.contains("customer")) {
            wrapper.eq("user_id", userId);
        } else {
            // 客服
            wrapper.eq("user_id", userId);
        }

        ChatSessions session = chatSessionsMapper.selectOne(wrapper);

        Map<String, Object> data = new HashMap<>();
        if (session != null) {
            if (role.contains("customer")) {
                data.put("unreadCount", session.getCustomerUnreadCount() != null ? session.getCustomerUnreadCount() : 0);
            } else {
                data.put("unreadCount", session.getCsUnreadCount() != null ? session.getCsUnreadCount() : 0);
            }
        } else {
            data.put("unreadCount", 0);
        }
        return Result.success(data);
    }

    // 获取客服统计数据
    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats(Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();
        String role = auth.getAuthorities().toString();
        boolean isCs = role.contains("cs");

        // 构建基础过滤条件：如果当前用户是客服，只统计属于自己的会话
        com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ChatSessions> baseWrapper = new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
        if (isCs) {
            baseWrapper.eq("cs_id", userId);
        }

        // 统计总会话数
        Long totalSessions = chatSessionsMapper.selectCount(baseWrapper.clone());

        // 统计今日会话数
        LocalDateTime today = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        QueryWrapper<ChatSessions> todayWrapper = baseWrapper.clone();
        todayWrapper.ge("created_at", today);
        Long todaySessions = chatSessionsMapper.selectCount(todayWrapper);

        // 统计待处理会话数（csUnreadCount > 0）
        QueryWrapper<ChatSessions> pendingWrapper = baseWrapper.clone();
        pendingWrapper.eq("status", "active");
        pendingWrapper.apply("cs_unread_count > 0");
        Long pendingSessions = chatSessionsMapper.selectCount(pendingWrapper);

        Map<String, Object> data = new HashMap<>();
        data.put("todaySessions", todaySessions);
        data.put("totalSessions", totalSessions);
        data.put("pendingSessions", pendingSessions);
        data.put("avgResponseTime", "30s");

        // 近7日会话趋势数据
        List<String> trendDates = new ArrayList<>();
        List<Integer> trendData = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd");
        for (int i = 6; i >= 0; i--) {
            LocalDateTime date = LocalDateTime.now().minusDays(i).withHour(0).withMinute(0).withSecond(0).withNano(0);
            trendDates.add(date.format(formatter));

            QueryWrapper<ChatSessions> dayWrapper = baseWrapper.clone();
            dayWrapper.ge("created_at", date);
            dayWrapper.lt("created_at", date.plusDays(1));
            Long count = chatSessionsMapper.selectCount(dayWrapper);
            trendData.add(count.intValue());
        }
        data.put("trendDates", trendDates);
        data.put("trendData", trendData);

        // 近期待处理会话（取待回复和进行中的会话，按更新时间倒序）
        QueryWrapper<ChatSessions> recentWrapper = baseWrapper.clone();
        List<String> statusList = new ArrayList<>();
        statusList.add("waiting");
        statusList.add("active");
        recentWrapper.in("status", statusList);
        recentWrapper.or(wrapper -> wrapper.eq("status", "active").apply("cs_unread_count > 0"));
        recentWrapper.orderByDesc("updated_at");
        recentWrapper.last("LIMIT 5");
        List<ChatSessions> recentSessionsList = chatSessionsMapper.selectList(recentWrapper);

        List<Map<String, Object>> recentSessions = new ArrayList<>();
        for (ChatSessions session : recentSessionsList) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", session.getId());
            map.put("status", session.getStatus());
            map.put("csUnreadCount", session.getCsUnreadCount() != null ? session.getCsUnreadCount() : 0);
            map.put("updatedAt", session.getUpdatedAt());

            // 获取顾客信息
            if (session.getUserId() != null) {
                Users customer = usersMapper.selectById(session.getUserId());
                if (customer != null) {
                    map.put("customerName", customer.getNickname() != null ? customer.getNickname() : customer.getUsername());
                }
            }

            // 获取最后一条消息
            QueryWrapper<ChatMessages> msgWrapper = new QueryWrapper<>();
            msgWrapper.eq("session_id", session.getId());
            msgWrapper.orderByDesc("created_at");
            msgWrapper.last("LIMIT 1");
            List<ChatMessages> lastMsgs = chatMessagesMapper.selectList(msgWrapper);
            if (!lastMsgs.isEmpty()) {
                map.put("lastMessage", lastMsgs.get(0).getContent());
            }

            // 计算等待时长
            if (session.getUpdatedAt() != null) {
                long seconds = java.time.Duration.between(session.getUpdatedAt(), LocalDateTime.now()).getSeconds();
                if (seconds < 60) {
                    map.put("waitTime", seconds + "秒");
                } else if (seconds < 3600) {
                    map.put("waitTime", (seconds / 60) + "分钟");
                } else {
                    map.put("waitTime", (seconds / 3600) + "小时");
                }
            } else {
                map.put("waitTime", "—");
            }
            recentSessions.add(map);
        }
        data.put("recentSessions", recentSessions);

        return Result.success(data);
    }

    // 标记消息为已读
    @PostMapping("/mark-read")
    public Result<Void> markAsRead(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        String role = auth.getAuthorities().toString();

        QueryWrapper<ChatSessions> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        ChatSessions session = chatSessionsMapper.selectOne(wrapper);

        if (session != null) {
            if (role.contains("customer")) {
                session.setCustomerUnreadCount(0);
            } else {
                session.setCsUnreadCount(0);
            }
            session.setLastReadAt(LocalDateTime.now());
            chatSessionsMapper.updateById(session);
        }
        return Result.success();
    }

    // 标记指定会话为已读（客服用）
    @PostMapping("/mark-read/{sessionId}")
    public Result<Void> markSessionAsRead(@PathVariable Long sessionId, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        String role = auth.getAuthorities().toString();

        ChatSessions session = chatSessionsMapper.selectById(sessionId);
        if (session == null) {
            return Result.error("会话不存在");
        }

        // 安全检查：客服只能标记自己负责的会话
        if (role.contains("cs") && !session.getCsId().equals(userId)) {
            return Result.error("无权操作该会话");
        }

        if (session != null) {
            session.setCsUnreadCount(0);
            session.setLastReadAt(LocalDateTime.now());
            chatSessionsMapper.updateById(session);
        }
        return Result.success();
    }

    // 获取消息列表（顾客用，根据用户ID获取自己的会话）
    @GetMapping("/messages")
    public Result<List<Map<String, Object>>> getMessages(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();

        QueryWrapper<ChatSessions> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        ChatSessions session = chatSessionsMapper.selectOne(wrapper);

        if (session == null) {
            return Result.success(List.of());
        }

        List<ChatMessages> messages = chatMessagesMapper.selectList(
            new QueryWrapper<ChatMessages>()
                .eq("session_id", session.getId())
                .orderByAsc("created_at")
        );

        // 转换消息，添加发送者头像和昵称
        List<Map<String, Object>> result = messages.stream().map(msg -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", msg.getId());
            map.put("sessionId", msg.getSessionId());
            map.put("senderId", msg.getSenderId());
            map.put("senderRole", msg.getSenderRole());
            map.put("content", msg.getContent());
            map.put("messageType", msg.getMessageType());
            map.put("imageUrl", msg.getImageUrl());
            map.put("productId", msg.getProductId());
            map.put("productName", msg.getProductName());
            map.put("productPrice", msg.getProductPrice());
            map.put("productImage", msg.getProductImage());
            map.put("createdAt", msg.getCreatedAt());

            // 根据发送者角色获取头像和昵称
            if (msg.getSenderId() != null && msg.getSenderRole() != null) {
                if ("cs".equals(msg.getSenderRole())) {
                    Users csUser = usersMapper.selectById(msg.getSenderId());
                    if (csUser != null) {
                        map.put("senderAvatar", csUser.getAvatar());
                        map.put("senderNickname", csUser.getNickname() != null ? csUser.getNickname() : "客服");
                    }
                } else if ("customer".equals(msg.getSenderRole())) {
                    Users customerUser = usersMapper.selectById(msg.getSenderId());
                    if (customerUser != null) {
                        map.put("senderAvatar", customerUser.getAvatar());
                        map.put("senderNickname", customerUser.getNickname() != null ? customerUser.getNickname() : customerUser.getUsername());
                    }
                } else if ("merchant".equals(msg.getSenderRole())) {
                    Users merchantUser = usersMapper.selectById(msg.getSenderId());
                    if (merchantUser != null) {
                        map.put("senderAvatar", merchantUser.getAvatar());
                        map.put("senderNickname", merchantUser.getUsername());
                    } else {
                        QueryWrapper<Merchants> mWrapper = new QueryWrapper<>();
                        mWrapper.eq("user_id", msg.getSenderId());
                        Merchants merchant = merchantsMapper.selectOne(mWrapper);
                        if (merchant != null) {
                            map.put("senderAvatar", merchant.getShopLogo());
                            map.put("senderNickname", merchant.getShopName());
                        }
                    }
                }
            }

            return map;
        }).toList();

        return Result.success(result);
    }

    // 根据会话ID获取消息列表（客服用）
    @GetMapping("/messages/{sessionId}")
    public Result<List<Map<String, Object>>> getMessagesBySessionId(@PathVariable Long sessionId, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        String role = auth.getAuthorities().toString();

        // 验证会话是否属于当前用户（顾客或客服）
        ChatSessions session = chatSessionsMapper.selectById(sessionId);
        if (session == null) {
            return Result.error("会话不存在");
        }

        boolean isCs = role.contains("cs");
        boolean isCustomer = role.contains("customer");

        // 客服只能查看自己csId对应的会话
        if (isCs && !session.getCsId().equals(userId)) {
            return Result.error("无权查看该会话");
        }
        // 顾客只能查看自己userId对应的会话
        if (isCustomer && !session.getUserId().equals(userId)) {
            return Result.error("无权查看该会话");
        }

        List<ChatMessages> messages = chatMessagesMapper.selectList(
            new QueryWrapper<ChatMessages>()
                .eq("session_id", sessionId)
                .orderByAsc("created_at")
        );

        // 转换消息，添加发送者头像和昵称
        List<Map<String, Object>> result = messages.stream().map(msg -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", msg.getId());
            map.put("sessionId", msg.getSessionId());
            map.put("senderId", msg.getSenderId());
            map.put("senderRole", msg.getSenderRole());
            map.put("content", msg.getContent());
            map.put("messageType", msg.getMessageType());
            map.put("imageUrl", msg.getImageUrl());
            map.put("productId", msg.getProductId());
            map.put("productName", msg.getProductName());
            map.put("productPrice", msg.getProductPrice());
            map.put("productImage", msg.getProductImage());
            map.put("createdAt", msg.getCreatedAt());

            // 根据发送者角色获取头像和昵称
            if (msg.getSenderId() != null && msg.getSenderRole() != null) {
                if ("cs".equals(msg.getSenderRole())) {
                    Users csUser = usersMapper.selectById(msg.getSenderId());
                    if (csUser != null) {
                        map.put("senderAvatar", csUser.getAvatar());
                        map.put("senderNickname", csUser.getNickname() != null ? csUser.getNickname() : "客服");
                    }
                } else if ("customer".equals(msg.getSenderRole())) {
                    Users customerUser = usersMapper.selectById(msg.getSenderId());
                    if (customerUser != null) {
                        map.put("senderAvatar", customerUser.getAvatar());
                        map.put("senderNickname", customerUser.getNickname() != null ? customerUser.getNickname() : customerUser.getUsername());
                    }
                } else if ("merchant".equals(msg.getSenderRole())) {
                    // 商家用户
                    Users merchantUser = usersMapper.selectById(msg.getSenderId());
                    if (merchantUser != null) {
                        map.put("senderAvatar", merchantUser.getAvatar());
                        map.put("senderNickname", merchantUser.getUsername());
                    } else {
                        // 尝试通过merchants表获取
                        QueryWrapper<Merchants> mWrapper = new QueryWrapper<>();
                        mWrapper.eq("user_id", msg.getSenderId());
                        Merchants merchant = merchantsMapper.selectOne(mWrapper);
                        if (merchant != null) {
                            map.put("senderAvatar", merchant.getShopLogo());
                            map.put("senderNickname", merchant.getShopName());
                        }
                    }
                }
            }

            return map;
        }).toList();

        return Result.success(result);
    }

    // 发送消息
    @PostMapping("/send")
    public Result<Map<String, Object>> sendMessage(@RequestBody Map<String, Object> params, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        String role = auth.getAuthorities().toString();

        // 调试日志
        System.out.println("=== sendMessage called ===");
        System.out.println("userId: " + userId + ", role: " + role);

        // 安全获取字符串参数，处理各种类型
        Object contentObj = params.get("content");
        String content = contentObj != null ? contentObj.toString() : null;

        Object sessionIdObj = params.get("sessionId");
        String sessionIdStr = sessionIdObj != null ? sessionIdObj.toString() : null;
        System.out.println("sessionIdStr: " + sessionIdStr);

        Object messageTypeObj = params.get("messageType");
        String messageType = messageTypeObj != null ? messageTypeObj.toString() : "text";

        Object imageUrlObj = params.get("imageUrl");
        String imageUrl = imageUrlObj != null ? imageUrlObj.toString() : null;

        // 客服发送给顾客时，接收方的userId
        Object targetUserIdObj = params.get("targetUserId");
        Long targetUserId = targetUserIdObj != null ? Long.parseLong(targetUserIdObj.toString()) : null;
        System.out.println("targetUserId: " + targetUserId);

        ChatSessions session;
        Long sessionUserId;

        if (sessionIdStr != null && !sessionIdStr.isEmpty()) {
            // 客服指定会话ID
            session = chatSessionsMapper.selectById(Long.parseLong(sessionIdStr));
            // 如果有会话，从会话中获取顾客的userId
            if (session != null) {
                // 安全检查：客服只能发送消息到自己负责的会话
                if (role.contains("cs") && !session.getCsId().equals(userId)) {
                    return Result.error("无权发送消息到该会话");
                }
                sessionUserId = session.getUserId();
            } else if (targetUserId != null) {
                sessionUserId = targetUserId;
            } else {
                sessionUserId = userId;
            }
        } else if (targetUserId != null) {
            // 客服发送给指定顾客，查询该顾客的会话
            QueryWrapper<ChatSessions> wrapper = new QueryWrapper<>();
            wrapper.eq("user_id", targetUserId);
            session = chatSessionsMapper.selectOne(wrapper);
            sessionUserId = targetUserId;
        } else {
            // 顾客获取自己的会话
            QueryWrapper<ChatSessions> wrapper = new QueryWrapper<>();
            wrapper.eq("user_id", userId);
            session = chatSessionsMapper.selectOne(wrapper);
            sessionUserId = userId;
        }

        // 确定发送者角色
        String senderRole;
        if (role.contains("customer")) {
            senderRole = "customer";
        } else if (role.contains("merchant")) {
            senderRole = "merchant";
        } else {
            senderRole = "cs";
        }

        if (session == null) {
            session = new ChatSessions();
            session.setUserId(sessionUserId);
            session.setStatus("active");
            session.setCustomerUnreadCount(0);
            session.setCsUnreadCount(0);
            session.setInitiatorRole(senderRole);
            session.setInitiatorId(userId);
            session.setCreatedAt(LocalDateTime.now());
            session.setUpdatedAt(LocalDateTime.now());
            chatSessionsMapper.insert(session);
        } else {
            // 如果会话已结束，顾客或商家发送消息时重新激活会话
            if ("ended".equals(session.getStatus()) && ("customer".equals(senderRole) || "merchant".equals(senderRole))) {
                session.setStatus("active");
            }
            // 更新发起方信息
            session.setInitiatorRole(senderRole);
            session.setInitiatorId(userId);
            session.setUpdatedAt(LocalDateTime.now());
            chatSessionsMapper.updateById(session);
        }

        ChatMessages message = new ChatMessages();
        message.setSessionId(session.getId());
        message.setSenderId(userId);
        message.setSenderRole(senderRole);
        message.setContent(content);
        message.setMessageType(messageType);
        if (imageUrl != null && !imageUrl.isEmpty()) {
            message.setImageUrl(imageUrl);
        }
        // 商品咨询卡片信息
        Object productIdObj = params.get("productId");
        if (productIdObj != null) {
            message.setProductId(Long.parseLong(productIdObj.toString()));
        }
        Object productNameObj = params.get("productName");
        if (productNameObj != null) {
            message.setProductName(productNameObj.toString());
        }
        Object productPriceObj = params.get("productPrice");
        if (productPriceObj != null) {
            message.setProductPrice(productPriceObj.toString());
        }
        Object productImageObj = params.get("productImage");
        if (productImageObj != null) {
            message.setProductImage(productImageObj.toString());
        }
        message.setCreatedAt(LocalDateTime.now());
        chatMessagesMapper.insert(message);

        // 更新未读计数（发给接收方）
        // 不管顾客还是商家发送，都增加 cs_unread_count（因为都是客服待处理的任务）
        session.setCsUnreadCount((session.getCsUnreadCount() != null ? session.getCsUnreadCount() : 0) + 1);
        session.setUpdatedAt(LocalDateTime.now());
        chatSessionsMapper.updateById(session);

        // 发送 WebSocket 实时推送
        if ("customer".equals(senderRole)) {
            // 顾客发送消息，推送给客服
            webSocketService.sendMessageNotification(
                session.getUserId(), // 这里实际是顾客ID，需要推送给客服
                userId,
                "顾客",
                content
            );
        } else {
            // 客服或商家发送消息，推送给顾客
            if (session.getUserId() != null) {
                webSocketService.sendMessageNotification(
                    session.getUserId(),
                    userId,
                    "客服",
                    content
                );
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("messageId", message.getId());
        data.put("sessionId", session.getId());
        return Result.success(data);
    }

    // 获取所有会话列表（客服用）或当前用户的会话（顾客用）
    @GetMapping("/sessions")
    public Result<List<Map<String, Object>>> getAllSessions(
            Authentication auth,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String keyword) {

        Long userId = (Long) auth.getPrincipal();
        String role = auth.getAuthorities().toString();
        boolean isCustomer = role.contains("customer");
        boolean isCs = role.contains("cs");

        QueryWrapper<ChatSessions> queryWrapper = new QueryWrapper<>();

        // 调试日志
        System.out.println("=== getAllSessions called ===");
        System.out.println("userId: " + userId + ", role: " + role + ", isCustomer: " + isCustomer + ", isCs: " + isCs);

        // 如果是顾客，只返回自己的会话
        if (isCustomer) {
            queryWrapper.eq("user_id", userId);
        } else if (isCs) {
            // 如果是客服，只返回分配给自己的会话（通过csId匹配）
            queryWrapper.eq("cs_id", userId);
        }

        // 按status过滤：pending表示待处理会话（客服有未读消息）
        if ("pending".equals(status)) {
            // 待处理会话：状态为active且客服有未读消息
            queryWrapper.eq("status", "active");
            queryWrapper.apply("cs_unread_count > 0");
        } else if ("active".equals(status)) {
            queryWrapper.eq("status", "active");
        } else if (status != null && !status.isEmpty()) {
            queryWrapper.eq("status", status);
        }

        // 支持按类型过滤：customer=顾客会话，merchant=商家会话
        // 注意：商家会话可能是 merchant_id 不为空，或者 user_id 指向 role=merchant 的用户

        queryWrapper.orderByDesc("updated_at");

        List<ChatSessions> sessions = chatSessionsMapper.selectList(queryWrapper);

        // 根据 type 参数过滤结果（在内存中过滤，因为需要查询用户角色）
        final String filterType = type;
        List<Map<String, Object>> result = sessions.stream().map(session -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", session.getId());
            map.put("userId", session.getUserId());
            map.put("merchantId", session.getMerchantId());
            map.put("status", session.getStatus());
            map.put("createdAt", session.getCreatedAt());
            map.put("updatedAt", session.getUpdatedAt());
            map.put("lastMessageTime", session.getUpdatedAt());
            map.put("customerUnreadCount", session.getCustomerUnreadCount() != null ? session.getCustomerUnreadCount() : 0);
            map.put("csUnreadCount", session.getCsUnreadCount() != null ? session.getCsUnreadCount() : 0);
            map.put("initiatorRole", session.getInitiatorRole());
            map.put("initiatorId", session.getInitiatorId());

            // 判断会话类型 - 优先检查merchantId，其次根据用户角色判断
            if (session.getMerchantId() != null) {
                map.put("sessionType", "merchant");
                // 获取商家信息
                Merchants merchant = merchantsMapper.selectById(session.getMerchantId());
                if (merchant != null) {
                    map.put("merchantName", merchant.getShopName());
                    map.put("phone", merchant.getPhone());
                }
                // session.getUserId() 对应的是顾客，获取顾客信息
                if (session.getUserId() != null) {
                    Users customer = usersMapper.selectById(session.getUserId());
                    if (customer != null) {
                        map.put("customerName", customer.getNickname() != null ? customer.getNickname() : customer.getUsername());
                        map.put("customerAvatar", customer.getAvatar() != null ? customer.getAvatar() : "");
                    }
                }
            } else if (session.getUserId() != null) {
                // 根据用户表的role字段判断是顾客还是商家
                Users user = usersMapper.selectById(session.getUserId());
                if (user != null) {
                    String userRole = user.getRole();
                    if ("merchant".equals(userRole)) {
                        map.put("sessionType", "merchant");
                        map.put("merchantName", user.getUsername());
                        map.put("phone", user.getPhone());
                    } else {
                        map.put("sessionType", "customer");
                        map.put("customerName", user.getUsername());
                        map.put("nickname", user.getNickname());
                        map.put("phone", user.getPhone());
                        map.put("customerAvatar", user.getAvatar());
                    }
                }
            }

            // 添加客服信息（如果会话关联了客服）- 独立于上面的用户/商家判断
            Long csId = session.getCsId();
            if (csId != null) {
                Users csUser = usersMapper.selectById(csId);
                if (csUser != null) {
                    map.put("csId", csUser.getId());
                    map.put("csNickname", csUser.getNickname() != null ? csUser.getNickname() : "客服");
                    map.put("csAvatar", csUser.getAvatar() != null ? csUser.getAvatar() : "");
                    // 添加客服对应的商家名称
                    if (csUser.getMerchantId() != null) {
                        Merchants csMerchant = merchantsMapper.selectById(csUser.getMerchantId());
                        if (csMerchant != null) {
                            map.put("csMerchantName", csMerchant.getShopName());
                        }
                    }
                }
            } else {
                // 如果没有分配客服，查询默认客服
                QueryWrapper<Users> csWrapper = new QueryWrapper<>();
                csWrapper.eq("role", "cs");
                csWrapper.eq("status", 1);
                csWrapper.last("LIMIT 1");
                Users defaultCs = usersMapper.selectOne(csWrapper);
                if (defaultCs != null) {
                    map.put("csId", defaultCs.getId());
                    map.put("csNickname", defaultCs.getNickname() != null ? defaultCs.getNickname() : "临食购小助手");
                    map.put("csAvatar", defaultCs.getAvatar() != null ? defaultCs.getAvatar() : "");
                    // 添加客服对应的商家名称
                    if (defaultCs.getMerchantId() != null) {
                        Merchants csMerchant = merchantsMapper.selectById(defaultCs.getMerchantId());
                        if (csMerchant != null) {
                            map.put("csMerchantName", csMerchant.getShopName());
                        }
                    }
                }
            }

            // 获取最后一条消息
            List<ChatMessages> messages = chatMessagesMapper.selectList(
                new QueryWrapper<ChatMessages>()
                    .eq("session_id", session.getId())
                    .orderByDesc("created_at")
                    .last("LIMIT 1")
            );
            if (!messages.isEmpty()) {
                map.put("lastMessage", messages.get(0).getContent());
            }
            return map;
        }).filter(m -> {
            // 根据type过滤结果
            if (filterType == null || filterType.isEmpty()) return true;
            String sessionType = (String) m.get("sessionType");
            if (sessionType == null) return true;
            return sessionType.equals(filterType);
        }).filter(m -> {
            // 根据keyword过滤（搜索用户名、昵称、手机号）
            if (keyword == null || keyword.isEmpty()) return true;
            String customerName = (String) m.get("customerName");
            String nickname = (String) m.get("nickname");
            String merchantName = (String) m.get("merchantName");
            String phone = (String) m.get("phone");
            String orderNo = (String) m.get("orderNo");
            String searchLower = keyword.toLowerCase();
            if (customerName != null && customerName.toLowerCase().contains(searchLower)) return true;
            if (nickname != null && nickname.toLowerCase().contains(searchLower)) return true;
            if (merchantName != null && merchantName.toLowerCase().contains(searchLower)) return true;
            if (phone != null && phone.contains(keyword)) return true;
            if (orderNo != null && orderNo.toLowerCase().contains(searchLower)) return true;
            return false;
        }).toList();

        return Result.success(result);
    }

    // 获取客户详情（客服用）
    @GetMapping("/customer/{userId}")
    public Result<Map<String, Object>> getCustomerDetail(@PathVariable Long userId) {
        Map<String, Object> data = new HashMap<>();

        // 获取用户信息
        Users user = usersMapper.selectById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }

        data.put("userId", user.getId());
        data.put("customerName", user.getUsername());
        data.put("nickname", user.getNickname());
        data.put("phone", user.getPhone());
        data.put("email", user.getEmail());
        data.put("customerAvatar", user.getAvatar());
        data.put("createdAt", user.getCreatedAt());

        // 统计订单信息
        List<Orders> orders = ordersMapper.selectList(
            new QueryWrapper<Orders>().eq("user_id", userId)
        );
        int orderCount = orders.size();
        double totalSpent = orders.stream()
            .filter(o -> o.getTotalAmount() != null)
            .mapToDouble(o -> o.getTotalAmount().doubleValue())
            .sum();

        data.put("orderCount", orderCount);
        data.put("totalSpent", String.format("%.2f", totalSpent));
        data.put("memberLevel", orderCount >= 10 ? "VIP" : "普通会员");

        // 最近订单
        List<Orders> recentOrders = ordersMapper.selectList(
            new QueryWrapper<Orders>()
                .eq("user_id", userId)
                .orderByDesc("created_at")
                .last("LIMIT 5")
        );
        data.put("recentOrders", recentOrders.stream().map(o -> {
            Map<String, Object> orderMap = new HashMap<>();
            orderMap.put("id", o.getId());
            orderMap.put("orderNo", o.getOrderNo());
            orderMap.put("status", o.getStatus());
            orderMap.put("totalAmount", o.getTotalAmount());
            orderMap.put("createdAt", o.getCreatedAt());
            return orderMap;
        }).toList());

        return Result.success(data);
    }

    // 顾客对会话进行评分
    // 结束会话（客服调用）
    @PostMapping("/end/{sessionId}")
    public Result<Void> endSession(@PathVariable Long sessionId, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        String role = auth.getAuthorities().toString();

        ChatSessions session = chatSessionsMapper.selectById(sessionId);
        if (session == null) {
            return Result.error("会话不存在");
        }

        // 安全检查：客服只能结束自己负责的会话
        if (role.contains("cs") && !session.getCsId().equals(userId)) {
            return Result.error("无权操作该会话");
        }

        if (session != null) {
            session.setStatus("ended");
            session.setUpdatedAt(LocalDateTime.now());
            chatSessionsMapper.updateById(session);

            // 通知顾客会话已结束
            if (session.getUserId() != null) {
                webSocketService.sendToUser(session.getUserId(), "session_ended", Map.of(
                    "sessionId", session.getId(),
                    "message", "客服已结束会话"
                ));
            }
        }
        return Result.success();
    }

    // 获取会话状态（顾客查询）
    @GetMapping("/session-status")
    public Result<Map<String, Object>> getSessionStatus(@RequestParam Long sessionId, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        ChatSessions session = chatSessionsMapper.selectById(sessionId);
        if (session == null) {
            return Result.error("会话不存在");
        }

        // 安全检查：确保只有会话参与者才能查看状态
        String role = auth.getAuthorities().toString();
        boolean isCustomer = role.contains("customer");
        boolean isCs = role.contains("cs");

        if (isCustomer && !session.getUserId().equals(userId)) {
            return Result.error("无权查看该会话");
        }
        if (isCs && !session.getCsId().equals(userId)) {
            return Result.error("无权查看该会话");
        }

        Map<String, Object> data = new HashMap<>();
        if (session != null) {
            data.put("status", session.getStatus());
            // 返回客服ID和基本信息
            Long csId = session.getCsId();
            Users csUser = null;
            if (csId != null) {
                csUser = usersMapper.selectById(csId);
            } else {
                // 如果会话没有关联客服，查询默认客服
                QueryWrapper<Users> csWrapper = new QueryWrapper<>();
                csWrapper.eq("role", "cs");
                csWrapper.eq("status", 1);
                csWrapper.last("LIMIT 1");
                csUser = usersMapper.selectOne(csWrapper);
            }
            if (csUser != null) {
                data.put("csId", csUser.getId());
                data.put("csNickname", csUser.getNickname() != null ? csUser.getNickname() : "客服");
                data.put("csAvatar", csUser.getAvatar() != null ? csUser.getAvatar() : "");
                // 添加客服对应的商家名称
                if (csUser.getMerchantId() != null) {
                    Merchants csMerchant = merchantsMapper.selectById(csUser.getMerchantId());
                    if (csMerchant != null) {
                        data.put("csMerchantName", csMerchant.getShopName());
                    }
                }
            }
        }
        return Result.success(data);
    }

    // 获取商家会话列表（客服查看）
    @GetMapping("/merchant-sessions")
    public Result<List<Map<String, Object>>> getMerchantSessions(Authentication auth) {
        QueryWrapper<ChatSessions> queryWrapper = new QueryWrapper<>();
        queryWrapper.isNotNull("merchant_id");
        queryWrapper.orderByDesc("updated_at");

        List<ChatSessions> sessions = chatSessionsMapper.selectList(queryWrapper);

        List<Map<String, Object>> result = new ArrayList<>();
        for (ChatSessions session : sessions) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", session.getId());
            map.put("merchantId", session.getMerchantId());
            map.put("status", session.getStatus());
            map.put("customerUnreadCount", session.getCustomerUnreadCount() != null ? session.getCustomerUnreadCount() : 0);
            map.put("csUnreadCount", session.getCsUnreadCount() != null ? session.getCsUnreadCount() : 0);
            map.put("initiatorRole", session.getInitiatorRole());
            map.put("initiatorId", session.getInitiatorId());
            map.put("createdAt", session.getCreatedAt());
            map.put("updatedAt", session.getUpdatedAt());

            // 获取商家信息
            Merchants merchant = merchantsMapper.selectById(session.getMerchantId());
            if (merchant != null) {
                map.put("merchantName", merchant.getShopName());
            }

            result.add(map);
        }

        return Result.success(result);
    }

    // 获取商家聊天消息
    @GetMapping("/merchant-messages")
    public Result<List<Map<String, Object>>> getMerchantMessages(
            @RequestParam(required = false) Long merchantId,
            @RequestParam(required = false) Long sessionId) {

        QueryWrapper<ChatMessages> queryWrapper = new QueryWrapper<>();

        if (sessionId != null) {
            queryWrapper.eq("session_id", sessionId);
        } else if (merchantId != null) {
            // 查找对应的session
            QueryWrapper<ChatSessions> sessionWrapper = new QueryWrapper<>();
            sessionWrapper.eq("merchant_id", merchantId);
            ChatSessions session = chatSessionsMapper.selectOne(sessionWrapper);
            if (session != null) {
                queryWrapper.eq("session_id", session.getId());
            }
        }

        queryWrapper.orderByAsc("created_at");
        List<ChatMessages> messages = chatMessagesMapper.selectList(queryWrapper);

        List<Map<String, Object>> result = new ArrayList<>();
        for (ChatMessages msg : messages) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", msg.getId());
            map.put("sessionId", msg.getSessionId());
            map.put("senderId", msg.getSenderId());
            map.put("senderRole", msg.getSenderRole());
            map.put("content", msg.getContent());
            map.put("messageType", msg.getMessageType());
            map.put("imageUrl", msg.getImageUrl());
            map.put("createdAt", msg.getCreatedAt());
            result.add(map);
        }

        return Result.success(result);
    }

    // 发送消息给商家
    @PostMapping("/send-to-merchant")
    public Result<Map<String, Object>> sendToMerchant(@RequestBody Map<String, Object> params, Authentication auth) {
        Long merchantId = params.get("merchantId") != null ? Long.parseLong(params.get("merchantId").toString()) : null;
        String content = params.get("content") != null ? params.get("content").toString() : null;
        String imageUrl = params.get("imageUrl") != null ? params.get("imageUrl").toString() : null;

        if (merchantId == null || content == null || content.isEmpty()) {
            return Result.error("参数不完整");
        }

        // 查找或创建会话
        QueryWrapper<ChatSessions> sessionWrapper = new QueryWrapper<>();
        sessionWrapper.eq("merchant_id", merchantId);
        ChatSessions session = chatSessionsMapper.selectOne(sessionWrapper);

        if (session == null) {
            session = new ChatSessions();
            session.setMerchantId(merchantId);
            session.setStatus("active");
            session.setCustomerUnreadCount(0);
            session.setCsUnreadCount(0);
            session.setCreatedAt(LocalDateTime.now());
            session.setUpdatedAt(LocalDateTime.now());
            chatSessionsMapper.insert(session);
        }

        // 创建消息
        ChatMessages message = new ChatMessages();
        message.setSessionId(session.getId());
        message.setSenderId((Long) auth.getPrincipal());
        message.setSenderRole("cs");
        message.setContent(content);
        if (imageUrl != null && !imageUrl.isEmpty()) {
            message.setImageUrl(imageUrl);
        }
        message.setCreatedAt(LocalDateTime.now());
        chatMessagesMapper.insert(message);

        // 更新会话未读数
        session.setCsUnreadCount((session.getCsUnreadCount() != null ? session.getCsUnreadCount() : 0) + 1);
        session.setUpdatedAt(LocalDateTime.now());
        chatSessionsMapper.updateById(session);

        Map<String, Object> data = new HashMap<>();
        data.put("messageId", message.getId());
        data.put("sessionId", session.getId());
        return Result.success(data);
    }
}
