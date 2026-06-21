package com.food.expiring.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class WebSocketService {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    // 存储在线用户
    private static final Map<Long, String> onlineUsers = new ConcurrentHashMap<>();

    /**
     * 发送消息给指定用户
     */
    public void sendToUser(Long userId, String type, Object data) {
        String destination = "/queue/" + userId;
        messagingTemplate.convertAndSend(destination, Map.of(
                "type", type,
                "data", data,
                "timestamp", System.currentTimeMillis()
        ));
    }

    /**
     * 发送系统通知给指定用户
     */
    public void sendNotification(Long userId, String title, String content, String type, Long relatedId) {
        Map<String, Object> notification = Map.of(
                "type", type,
                "title", title,
                "content", content,
                "relatedId", relatedId,
                "timestamp", System.currentTimeMillis()
        );
        sendToUser(userId, "notification", notification);
    }

    /**
     * 发送新消息提醒
     */
    public void sendMessageNotification(Long userId, Long senderId, String senderName, String content) {
        Map<String, Object> notification = Map.of(
                "type", "chat",
                "senderId", senderId,
                "senderName", senderName,
                "content", content,
                "timestamp", System.currentTimeMillis()
        );
        sendToUser(userId, "notification", notification);
    }

    /**
     * 发送订单相关通知
     */
    public void sendOrderNotification(Long userId, String title, String content, Long orderId) {
        sendNotification(userId, title, content, "order", orderId);
    }

    /**
     * 发送退款相关通知
     */
    public void sendRefundNotification(Long userId, String title, String content, Long refundId) {
        sendNotification(userId, title, content, "refund", refundId);
    }

    /**
     * 广播消息给所有用户
     */
    public void broadcast(String type, Object data) {
        messagingTemplate.convertAndSend("/topic/broadcast", Map.of(
                "type", type,
                "data", data,
                "timestamp", System.currentTimeMillis()
        ));
    }

    /**
     * 发送公告通知给所有用户
     */
    public void sendAnnouncementNotification(String title, String content, Long announcementId) {
        Map<String, Object> notification = Map.of(
                "type", "new_announcement",
                "title", title,
                "content", content,
                "data", Map.of("id", announcementId, "title", title, "content", content),
                "timestamp", System.currentTimeMillis()
        );
        // 发送给所有在线用户
        messagingTemplate.convertAndSend("/topic/broadcast", notification);
    }
}
