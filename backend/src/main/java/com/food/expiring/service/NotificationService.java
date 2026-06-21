package com.food.expiring.service;

import com.food.expiring.entity.Messages;
import com.food.expiring.mapper.MessagesMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 统一消息通知服务
 * 封装消息创建+数据库持久化+WebSocket推送
 */
@Service
public class NotificationService {

    private final MessagesMapper messagesMapper;
    private final WebSocketService webSocketService;

    public NotificationService(MessagesMapper messagesMapper, WebSocketService webSocketService) {
        this.messagesMapper = messagesMapper;
        this.webSocketService = webSocketService;
    }

    /** 发送订单类通知（取消/发货/确认/支付等） */
    public void notifyOrder(Long userId, String title, String content, Long relatedId) {
        Messages msg = buildMessage(userId, "order", "order", title, content, relatedId);
        messagesMapper.insert(msg);
        webSocketService.sendOrderNotification(userId, title, content, relatedId);
    }

    /** 发送退款/售后类通知 */
    public void notifyRefund(Long userId, String title, String content, Long relatedId) {
        Messages msg = buildMessage(userId, "refund", "refund", title, content, relatedId);
        messagesMapper.insert(msg);
        webSocketService.sendRefundNotification(userId, title, content, relatedId);
    }

    /** 发送系统/公告类通知 */
    public void notifySystem(Long userId, String title, String content, Long relatedId) {
        Messages msg = buildMessage(userId, "system", "announcement", title, content, relatedId);
        messagesMapper.insert(msg);
        webSocketService.sendNotification(userId, title, content, "system", relatedId);
    }

    /** 发送客服聊天通知 */
    public void notifyChat(Long userId, String title, String content, Long relatedId) {
        Messages msg = buildMessage(userId, "chat", "cs", title, content, relatedId);
        messagesMapper.insert(msg);
        webSocketService.sendMessageNotification(userId, null, null, content);
    }

    private Messages buildMessage(Long userId, String type, String category,
                                   String title, String content, Long relatedId) {
        Messages msg = new Messages();
        msg.setUserId(userId);
        msg.setType(type);
        msg.setCategory(category);
        msg.setTitle(title);
        msg.setContent(content);
        msg.setRelatedId(relatedId);
        msg.setIsRead("unread");
        return msg;
    }
}
