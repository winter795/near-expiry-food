package com.food.expiring.dto;

import java.util.Map;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ProductVO {
    private Long id;
    private Long merchantId;
    private Long categoryId;
    private String name;
    private String description;
    private BigDecimal originalPrice;
    private BigDecimal currentPrice;
    private Integer stock;
    private LocalDate manufactureDate;
    private LocalDate expiryDate;
    private String status;
    private LocalDateTime updatedAt;
    private List<Map<String, Object>> images;
    private String categoryName;
    private Long daysLeft;
    private Integer expiredDays;
    private String merchantName;
    private String shopName;
    private BigDecimal discountRate;  // 折扣率
    private Integer remainingDays;     // 剩余期限（天）

    private Integer shelfLife;
    private BigDecimal suggestedPrice;
    private BigDecimal priceByShelfLife;
    private String expiryTier;
    private Integer remainingShipDays;
    private String sku;

    // Getters and Setters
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
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public List<Map<String, Object>> getImages() { return images; }
    public void setImages(List<Map<String, Object>> images) { this.images = images; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public Long getDaysLeft() { return daysLeft; }
    public void setDaysLeft(Long daysLeft) { this.daysLeft = daysLeft; }
    public Integer getExpiredDays() { return expiredDays; }
    public void setExpiredDays(Integer expiredDays) { this.expiredDays = expiredDays; }
    public String getMerchantName() { return merchantName; }
    public void setMerchantName(String merchantName) { this.merchantName = merchantName; }
    public String getShopName() { return shopName; }
    public void setShopName(String shopName) { this.shopName = shopName; }
    public BigDecimal getDiscountRate() { return discountRate; }
    public void setDiscountRate(BigDecimal discountRate) { this.discountRate = discountRate; }
    public Integer getRemainingDays() { return remainingDays; }
    public void setRemainingDays(Integer remainingDays) { this.remainingDays = remainingDays; }

    // 新增字段的 getter 和 setter
    public Integer getShelfLife() { return shelfLife; }
    public void setShelfLife(Integer shelfLife) { this.shelfLife = shelfLife; }
    public BigDecimal getSuggestedPrice() { return suggestedPrice; }
    public void setSuggestedPrice(BigDecimal suggestedPrice) { this.suggestedPrice = suggestedPrice; }
    public BigDecimal getPriceByShelfLife() { return priceByShelfLife; }
    public void setPriceByShelfLife(BigDecimal priceByShelfLife) { this.priceByShelfLife = priceByShelfLife; }
    public String getExpiryTier() { return expiryTier; }
    public void setExpiryTier(String expiryTier) { this.expiryTier = expiryTier; }
    public Integer getRemainingShipDays() { return remainingShipDays; }
    public void setRemainingShipDays(Integer remainingShipDays) { this.remainingShipDays = remainingShipDays; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
}
