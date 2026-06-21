package com.food.expiring.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ProductRequest {
    private String name;
    private String description;
    private BigDecimal originalPrice;
    private BigDecimal currentPrice;
    private Integer stock;
    private LocalDate manufactureDate;
    private LocalDate expiryDate;
    private Integer remainingDays;
    private Long categoryId;
    private String status;

    // 新增字段：临期食品平台功能
    private Integer shelfLife;
    private String batchNumber;
    private Boolean useSuggestedPrice;
    private Integer remainingShipDays;
    private String sku;

    // 用于商品管理模块直接选择已有库存商品
    private Long productId;

    // 用于指定更新哪个SKU（隔离不同规格）
    private Long skuId;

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
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    // 新增字段的 getter 和 setter
    public Integer getShelfLife() { return shelfLife; }
    public void setShelfLife(Integer shelfLife) { this.shelfLife = shelfLife; }
    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }
    public Boolean getUseSuggestedPrice() { return useSuggestedPrice; }
    public void setUseSuggestedPrice(Boolean useSuggestedPrice) { this.useSuggestedPrice = useSuggestedPrice; }
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public Integer getRemainingShipDays() { return remainingShipDays; }
    public void setRemainingShipDays(Integer remainingShipDays) { this.remainingShipDays = remainingShipDays; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public Long getSkuId() { return skuId; }
    public void setSkuId(Long skuId) { this.skuId = skuId; }
}
