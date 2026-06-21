package com.food.expiring.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("lthhb_chat_sessions")
public class ChatSessions {
    @TableId(type = IdType.AUTO)
    private Long id;                    // 主键ID
    private Long userId;                // 用户ID
    private Long merchantId;            // 商家ID
    private Long csId;                  // 客服ID
    private String status;              // 状态
    private Integer customerUnreadCount; // 客户未读数
    private Integer csUnreadCount;      // 客服未读数
    private LocalDateTime lastReadAt;   // 最后阅读时间
    private String initiatorRole;       // 发起人角色
    private Long initiatorId;           // 发起人ID
    private LocalDateTime createdAt;    // 创建时间
    private LocalDateTime updatedAt;    // 更新时间

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getMerchantId() { return merchantId; }
    public void setMerchantId(Long merchantId) { this.merchantId = merchantId; }
    public Long getCsId() { return csId; }
    public void setCsId(Long csId) { this.csId = csId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getCustomerUnreadCount() { return customerUnreadCount; }
    public void setCustomerUnreadCount(Integer customerUnreadCount) { this.customerUnreadCount = customerUnreadCount; }
    public Integer getCsUnreadCount() { return csUnreadCount; }
    public void setCsUnreadCount(Integer csUnreadCount) { this.csUnreadCount = csUnreadCount; }
    public LocalDateTime getLastReadAt() { return lastReadAt; }
    public void setLastReadAt(LocalDateTime lastReadAt) { this.lastReadAt = lastReadAt; }
    public String getInitiatorRole() { return initiatorRole; }
    public void setInitiatorRole(String initiatorRole) { this.initiatorRole = initiatorRole; }
    public Long getInitiatorId() { return initiatorId; }
    public void setInitiatorId(Long initiatorId) { this.initiatorId = initiatorId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
