package com.food.expiring.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@TableName("spggb_product_skus")
public class ProductSkus {
    @TableId(type = IdType.AUTO)
    private Long id;                    // 主键ID
    private Long productId;             // 商品ID
    private Long merchantId;            // 商家ID
    private String name;                // 商品名称（冗余存储，避免关联查询）
    private String spec;                // 规格
    private String specUnit;            // 规格单位：袋、盒、瓶、罐、桶、个、提、排、件、套、包、箱
    private String manufacturer;        // 品牌
    private String factoryManufacturer; // 厂家
    private String batchNumber;         // 批次号
    private LocalDate productionDate;   // 生产日期
    private LocalDate expiryDate;       // 保质期至
    private BigDecimal originalPrice;   // 原价
    private BigDecimal currentPrice;    // 现价
    private Integer stock;              // 库存
    private Boolean onSale;             // 是否上架
    private LocalDateTime createdAt;    // 创建时间
    private LocalDateTime updatedAt;    // 更新时间

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public Long getMerchantId() { return merchantId; }
    public void setMerchantId(Long merchantId) { this.merchantId = merchantId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSpec() { return spec; }
    public void setSpec(String spec) { this.spec = spec; }
    public String getSpecUnit() { return specUnit; }
    public void setSpecUnit(String specUnit) { this.specUnit = specUnit; }
    public String getManufacturer() { return manufacturer; }
    public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer; }
    public String getFactoryManufacturer() { return factoryManufacturer; }
    public void setFactoryManufacturer(String factoryManufacturer) { this.factoryManufacturer = factoryManufacturer; }
    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }
    public LocalDate getProductionDate() { return productionDate; }
    public void setProductionDate(LocalDate productionDate) { this.productionDate = productionDate; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
    public BigDecimal getOriginalPrice() { return originalPrice; }
    public void setOriginalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; }
    public BigDecimal getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(BigDecimal currentPrice) { this.currentPrice = currentPrice; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
    public Boolean getOnSale() { return onSale; }
    public void setOnSale(Boolean onSale) { this.onSale = onSale; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
