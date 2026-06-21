package com.food.expiring.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("yhb_users")
public class Users {
    @TableId(type = IdType.AUTO)
    private Long id;                // 主键ID
    private String username;        // 用户名
    private String password;        // 密码
    private String role;            // 角色
    private String phone;           // 手机号
    private String email;           // 邮箱
    private Integer status;         // 状态
    private String disableReason;   // 禁用原因
    private String avatar;          // 头像
    private String nickname;        // 昵称
    @TableField("cs_number")
    private String csNumber;        // 客服编号
    private String bio;             // 个人简介
    private String skills;          // 擅长领域/技能标签，JSON数组格式存储
    private BigDecimal balance;     // 余额
    private Long merchantId;        // 商家ID
    private LocalDateTime createdAt; // 创建时间

    public Long getMerchantId() { return merchantId; }
    public void setMerchantId(Long merchantId) { this.merchantId = merchantId; }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getDisableReason() { return disableReason; }
    public void setDisableReason(String disableReason) { this.disableReason = disableReason; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getCsNumber() { return csNumber; }
    public void setCsNumber(String csNumber) { this.csNumber = csNumber; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getSkills() { return skills; }
    public void setSkills(String skills) { this.skills = skills; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
