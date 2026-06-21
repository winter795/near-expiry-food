package com.food.expiring.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("spb_products")
public class Products {
    @TableId(type = IdType.AUTO)
    private Long id;                    // 主键ID
    private Long merchantId;            // 商家ID
    private Long categoryId;            // 分类ID
    private String name;                // 商品名称
    private String description;         // 商品描述
    private BigDecimal originalPrice;   // 原价
    private BigDecimal currentPrice;    // 现价
    private Integer stock;              // 库存
    private LocalDate manufactureDate;  // 生产日期
    private LocalDate expiryDate;       // 保质期至
    private Integer remainingDays;      // 剩余天数
    private String status;              // 状态
    private LocalDateTime updatedAt;    // 更新时间
    // 新增字段：临期食品平台功能
    private Integer shelfLife;           // 商品总保质期（天）
    private String batchNumber;         // 生产批次号
    private BigDecimal suggestedPrice;   // 系统建议价
    private Boolean useSuggestedPrice;  // 是否使用系统建议价
    private String expiryTier;          // 保质期分级: urgent/1month/1-3months/long
    private Integer remainingShipDays;  // 剩余可发货天数（留出发货配送时间）
    private String sku;                 // 商品SKU编码
    private String images;              // 产品图片JSON数组 [{"imageUrl":"xxx","sortOrder":1}]
    // SKU功能新增字段
    private Boolean hasSkus;            // 是否有SKU规格模式

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getMerchantId() { return merchantId; }
    public void setMerchantId(Long merchantId) { this.merchantId = merchantId; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getOriginalPrice() { return originalPrice; }
    public void setOriginalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; }
    public BigDecimal getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(BigDecimal currentPrice) { this.currentPrice = currentPrice; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
    public LocalDate getManufactureDate() { return manufactureDate; }
    public void setManufactureDate(LocalDate manufactureDate) { this.manufactureDate = manufactureDate; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
    public Integer getRemainingDays() { return remainingDays; }
    public void setRemainingDays(Integer remainingDays) { this.remainingDays = remainingDays; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    // 新增字段的 getter 和 setter
    public Integer getShelfLife() { return shelfLife; }
    public void setShelfLife(Integer shelfLife) { this.shelfLife = shelfLife; }
    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }
    public BigDecimal getSuggestedPrice() { return suggestedPrice; }
    public void setSuggestedPrice(BigDecimal suggestedPrice) { this.suggestedPrice = suggestedPrice; }
    public Boolean getUseSuggestedPrice() { return useSuggestedPrice; }
    public void setUseSuggestedPrice(Boolean useSuggestedPrice) { this.useSuggestedPrice = useSuggestedPrice; }
    public String getExpiryTier() { return expiryTier; }
    public void setExpiryTier(String expiryTier) { this.expiryTier = expiryTier; }
    public Integer getRemainingShipDays() { return remainingShipDays; }
    public void setRemainingShipDays(Integer remainingShipDays) { this.remainingShipDays = remainingShipDays; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String getImages() { return images; }
    public void setImages(String images) { this.images = images; }
    public Boolean getHasSkus() { return hasSkus; }
    public void setHasSkus(Boolean hasSkus) { this.hasSkus = hasSkus; }
}
