package com.food.expiring.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("sjb_merchants")
public class Merchants {
    @TableId(type = IdType.AUTO)
    private Long id;                    // 主键ID
    private Long userId;                // 用户ID
    private String shopName;            // 店铺名称
    private String shopLogo;            // 店铺Logo
    private String description;         // 店铺描述
    private String address;             // 地址
    private String phone;               // 手机号
    private String email;               // 邮箱
    @TableField("business_hours")
    private String businessHours;       // 营业时间
    private String approvalStatus;      // 审核状态
    private String status;              // 状态
    @TableField("return_name")
    private String returnName;          // 退货联系人
    @TableField("return_phone")
    private String returnPhone;         // 退货联系电话
    @TableField("return_address")
    private String returnAddress;       // 退货地址
    private String licenseImage;        // 营业执照图片
    private String contactName;         // 商家联系人
    private LocalDateTime createdAt;    // 创建时间

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getShopName() { return shopName; }
    public void setShopName(String shopName) { this.shopName = shopName; }
    public String getShopLogo() { return shopLogo; }
    public void setShopLogo(String shopLogo) { this.shopLogo = shopLogo; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(String approvalStatus) { this.approvalStatus = approvalStatus; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getBusinessHours() { return businessHours; }
    public void setBusinessHours(String businessHours) { this.businessHours = businessHours; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getReturnName() { return returnName; }
    public void setReturnName(String returnName) { this.returnName = returnName; }
    public String getReturnPhone() { return returnPhone; }
    public void setReturnPhone(String returnPhone) { this.returnPhone = returnPhone; }
    public String getReturnAddress() { return returnAddress; }
    public void setReturnAddress(String returnAddress) { this.returnAddress = returnAddress; }
    public String getLicenseImage() { return licenseImage; }
    public void setLicenseImage(String licenseImage) { this.licenseImage = licenseImage; }
    public String getContactName() { return contactName; }
    public void setContactName(String contactName) { this.contactName = contactName; }
}
