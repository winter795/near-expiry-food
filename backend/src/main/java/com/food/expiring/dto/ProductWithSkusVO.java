package com.food.expiring.dto;


import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class ProductWithSkusVO {
    private Long id;
    private String name;
    private String description;
    private Long merchantId;
    private String shopName;
    private List<String> specOptions;
    private List<String> manufacturerOptions;
    private Map<String, Map<String, SkuDetail>> skuMatrix;
    private BigDecimal currentPrice;
    private BigDecimal originalPrice;
    private Integer totalStock;
    private Integer remainingDays; // 商品级别：所有SKU中最短的剩余天数
    private List<Map<String, Object>> images;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getMerchantId() { return merchantId; }
    public void setMerchantId(Long merchantId) { this.merchantId = merchantId; }
    public String getShopName() { return shopName; }
    public void setShopName(String shopName) { this.shopName = shopName; }
    public List<String> getSpecOptions() { return specOptions; }
    public void setSpecOptions(List<String> specOptions) { this.specOptions = specOptions; }
    public List<String> getManufacturerOptions() { return manufacturerOptions; }
    public void setManufacturerOptions(List<String> manufacturerOptions) { this.manufacturerOptions = manufacturerOptions; }
    public Map<String, Map<String, SkuDetail>> getSkuMatrix() { return skuMatrix; }
    public void setSkuMatrix(Map<String, Map<String, SkuDetail>> skuMatrix) { this.skuMatrix = skuMatrix; }
    public BigDecimal getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(BigDecimal currentPrice) { this.currentPrice = currentPrice; }
    public BigDecimal getOriginalPrice() { return originalPrice; }
    public void setOriginalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; }
    public Integer getTotalStock() { return totalStock; }
    public void setTotalStock(Integer totalStock) { this.totalStock = totalStock; }
    public Integer getRemainingDays() { return remainingDays; }
    public void setRemainingDays(Integer remainingDays) { this.remainingDays = remainingDays; }
    public List<Map<String, Object>> getImages() { return images; }
    public void setImages(List<Map<String, Object>> images) { this.images = images; }

    public static class SkuDetail {
        private Long skuId;
        private BigDecimal price;
        private Integer stock;
        private Boolean onSale;
        private String specUnit;      // 规格单位：袋、盒、瓶、罐、包等
        private String manufacturer;      // 品牌
        private String factoryManufacturer; // 厂家
        private LocalDate productionDate; // 生产日期
        private LocalDate expiryDate; // 过期日期
        private Integer remainingDays; // 剩余天数

        public Long getSkuId() { return skuId; }
        public void setSkuId(Long skuId) { this.skuId = skuId; }
        public BigDecimal getPrice() { return price; }
        public void setPrice(BigDecimal price) { this.price = price; }
        public Integer getStock() { return stock; }
        public void setStock(Integer stock) { this.stock = stock; }
        public Boolean getOnSale() { return onSale; }
        public void setOnSale(Boolean onSale) { this.onSale = onSale; }
        public String getSpecUnit() { return specUnit; }
        public void setSpecUnit(String specUnit) { this.specUnit = specUnit; }
        public LocalDate getProductionDate() { return productionDate; }
        public void setProductionDate(LocalDate productionDate) { this.productionDate = productionDate; }
        public LocalDate getExpiryDate() { return expiryDate; }
        public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
        public Integer getRemainingDays() { return remainingDays; }
        public void setRemainingDays(Integer remainingDays) { this.remainingDays = remainingDays; }
        public String getManufacturer() { return manufacturer; }
        public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer; }
        public String getFactoryManufacturer() { return factoryManufacturer; }
        public void setFactoryManufacturer(String factoryManufacturer) { this.factoryManufacturer = factoryManufacturer; }
    }
}
