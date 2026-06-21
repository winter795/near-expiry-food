package com.food.expiring.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class SkuRequest {
    private Long productId;
    private String name;      // 商品名称
    private String spec;
    private String specUnit;  // 规格单位：袋、盒、瓶、罐、桶、个、提、排、件、套、包、箱
    private String manufacturer;    // 品牌
    private String factoryManufacturer;  // 厂家
    private String batchNumber;       // 批次号
    private LocalDate productionDate;  // 生产日期
    private LocalDate expiryDate;      // 保质期至
    private BigDecimal originalPrice;
    private BigDecimal currentPrice;
    private Integer stock;
    private Boolean onSale;
    private Integer quantity;  // 入库/出库数量

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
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
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
}
