package com.food.expiring.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.food.expiring.dto.SkuRequest;
import com.food.expiring.entity.ProductSkus;
import com.food.expiring.entity.Products;
import com.food.expiring.entity.ProductCategories;
import com.food.expiring.mapper.ProductSkusMapper;
import com.food.expiring.mapper.ProductsMapper;
import com.food.expiring.mapper.ProductCategoriesMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SKU管理服务
 * 处理SKU的创建、更新、库存管理等
 */
@Service
public class SkuService {

    private final ProductSkusMapper skuMapper;
    private final ProductsMapper productsMapper;
    private final ProductCategoriesMapper productCategoriesMapper;

    public SkuService(ProductSkusMapper skuMapper, ProductsMapper productsMapper,
                      ProductCategoriesMapper productCategoriesMapper) {
        this.skuMapper = skuMapper;
        this.productsMapper = productsMapper;
        this.productCategoriesMapper = productCategoriesMapper;
    }

    /**
     * 创建或获取SKU
     * 如果相同productId+spec+manufacturer+batchNumber的SKU已存在，则累加库存
     */
    @Transactional
    public ProductSkus createOrGetSku(Long merchantId, SkuRequest request) {
        // 每次入库都创建新的SKU记录
        ProductSkus sku = new ProductSkus();
        sku.setProductId(request.getProductId());
        sku.setMerchantId(merchantId);
        sku.setName(request.getName());
        sku.setSpec(request.getSpec());
        sku.setSpecUnit(request.getSpecUnit());
        sku.setManufacturer(request.getManufacturer());
        sku.setFactoryManufacturer(request.getFactoryManufacturer());
        sku.setBatchNumber(request.getBatchNumber());
        sku.setProductionDate(request.getProductionDate());
        sku.setExpiryDate(request.getExpiryDate());
        sku.setOriginalPrice(request.getOriginalPrice() != null ? request.getOriginalPrice() : BigDecimal.ZERO);
        sku.setCurrentPrice(request.getCurrentPrice() != null ? request.getCurrentPrice() : BigDecimal.ZERO);
        sku.setStock(request.getStock() != null ? request.getStock() : 0);
        sku.setOnSale(true);
        sku.setCreatedAt(LocalDateTime.now());
        sku.setUpdatedAt(LocalDateTime.now());

        skuMapper.insert(sku);

        // 更新产品的has_skus标志和预定义选项
        updateProductSkuOptions(request.getProductId(), request.getSpec(), request.getManufacturer());

        return sku;
    }

    /**
     * 根据商品ID获取所有SKU
     */
    public List<ProductSkus> getSkusByProductId(Long productId) {
        QueryWrapper<ProductSkus> wrapper = new QueryWrapper<>();
        wrapper.eq("product_id", productId);
        return skuMapper.selectList(wrapper);
    }

    /**
     * 根据商品ID获取所有上架的SKU
     */
    public List<ProductSkus> getOnSaleSkusByProductId(Long productId) {
        QueryWrapper<ProductSkus> wrapper = new QueryWrapper<>();
        wrapper.eq("product_id", productId).eq("on_sale", true);
        return skuMapper.selectList(wrapper);
    }

    /**
     * 更新SKU
     */
    public void updateSku(Long skuId, SkuRequest request) {
        ProductSkus sku = skuMapper.selectById(skuId);
        if (sku == null) {
            return;
        }

        // 如果传入productId且与当前不同，执行SKU迁移
        if (request.getProductId() != null && !request.getProductId().equals(sku.getProductId())) {
            Long oldProductId = sku.getProductId();
            Long newProductId = request.getProductId();

            // 更新SKU的productId
            sku.setProductId(newProductId);

            // 同步更新新商品的hasSkus标志
            Products newProduct = productsMapper.selectById(newProductId);
            if (newProduct != null && !Boolean.TRUE.equals(newProduct.getHasSkus())) {
                newProduct.setHasSkus(true);
                productsMapper.updateById(newProduct);
            }

            // 检查原商品是否还有其他SKU，如果没有，关闭hasSkus标志
            QueryWrapper<ProductSkus> checkWrapper = new QueryWrapper<>();
            checkWrapper.eq("product_id", oldProductId);
            checkWrapper.ne("id", skuId);
            long remainingSkus = skuMapper.selectCount(checkWrapper);
            if (remainingSkus == 0) {
                Products oldProduct = productsMapper.selectById(oldProductId);
                if (oldProduct != null) {
                    oldProduct.setHasSkus(false);
                    productsMapper.updateById(oldProduct);
                }
            }
        }

        if (request.getName() != null) {
            sku.setName(request.getName());
        }
        if (request.getSpec() != null) {
            sku.setSpec(request.getSpec());
        }
        if (request.getSpecUnit() != null) {
            sku.setSpecUnit(request.getSpecUnit());
        }
        if (request.getManufacturer() != null) {
            sku.setManufacturer(request.getManufacturer());
        }
        if (request.getFactoryManufacturer() != null) {
            sku.setFactoryManufacturer(request.getFactoryManufacturer());
        }
        if (request.getOriginalPrice() != null) {
            sku.setOriginalPrice(request.getOriginalPrice());
        }
        if (request.getCurrentPrice() != null) {
            sku.setCurrentPrice(request.getCurrentPrice());
        }
        if (request.getStock() != null) {
            sku.setStock(request.getStock());
        }
        if (request.getProductionDate() != null) {
            sku.setProductionDate(request.getProductionDate());
        }
        if (request.getExpiryDate() != null) {
            sku.setExpiryDate(request.getExpiryDate());
        }
        if (request.getOnSale() != null) {
            sku.setOnSale(request.getOnSale());

            // 同步更新products.status
            Products product = productsMapper.selectById(sku.getProductId());
            if (product != null) {
                if (request.getOnSale()) {
                    // 如果当前SKU上架，商品也设置为上架
                    product.setStatus("on_sale");
                    productsMapper.updateById(product);
                } else {
                    // 如果当前SKU下架，检查是否还有其他上架的SKU
                    QueryWrapper<ProductSkus> wrapper = new QueryWrapper<>();
                    wrapper.eq("product_id", sku.getProductId());
                    wrapper.eq("on_sale", true);
                    wrapper.ne("id", skuId); // 排除当前SKU
                    long otherOnSaleCount = skuMapper.selectCount(wrapper);

                    if (otherOnSaleCount == 0) {
                        // 没有其他上架的SKU，商品也要下架
                        product.setStatus("off_sale");
                        productsMapper.updateById(product);
                    }
                }
            }
        }
        sku.setUpdatedAt(LocalDateTime.now());

        skuMapper.updateById(sku);
    }

    /**
     * 删除SKU及其关联的商品
     */
    @Transactional
    public void deleteSku(Long skuId) {
        // 先获取SKU信息，以便找到关联的商品ID
        ProductSkus sku = skuMapper.selectById(skuId);
        if (sku != null) {
            Long productId = sku.getProductId();
            // 删除SKU
            skuMapper.deleteById(skuId);
            // 只有当该商品没有其他SKU时，才删除商品
            if (productId != null) {
                Long remainingSkus = skuMapper.selectCount(
                    new QueryWrapper<ProductSkus>().eq("product_id", productId)
                );
                if (remainingSkus == 0) {
                    productsMapper.deleteById(productId);
                }
            }
        }
    }

    /**
     * SKU入库（增加库存）
     */
    @Transactional
    public void stockIn(Long skuId, Integer quantity) {
        ProductSkus sku = skuMapper.selectById(skuId);
        if (sku != null) {
            sku.setStock(sku.getStock() + quantity);
            sku.setUpdatedAt(LocalDateTime.now());
            skuMapper.updateById(sku);
        }
    }

    /**
     * SKU出库（扣减库存）
     */
    @Transactional
    public boolean stockOut(Long skuId, Integer quantity) {
        ProductSkus sku = skuMapper.selectById(skuId);
        if (sku == null) {
            return false;
        }
        if (sku.getStock() < quantity) {
            return false; // 库存不足
        }
        sku.setStock(sku.getStock() - quantity);
        sku.setUpdatedAt(LocalDateTime.now());
        skuMapper.updateById(sku);
        return true;
    }

    /**
     * 归还库存（取消订单时）
     */
    @Transactional
    public void restoreStock(Long skuId, Integer quantity) {
        if (skuId == null) return;
        ProductSkus sku = skuMapper.selectById(skuId);
        if (sku != null) {
            sku.setStock(sku.getStock() + quantity);
            sku.setUpdatedAt(LocalDateTime.now());
            skuMapper.updateById(sku);
        }
    }

    /**
     * 批量扣减库存（下单时）
     */
    @Transactional
    public boolean deductStockBatch(List<Long> skuIds, List<Integer> quantities) {
        for (int i = 0; i < skuIds.size(); i++) {
            boolean success = stockOut(skuIds.get(i), quantities.get(i));
            if (!success) {
                // 库存不足，回滚已扣减的
                for (int j = 0; j < i; j++) {
                    restoreStock(skuIds.get(j), quantities.get(j));
                }
                return false;
            }
        }
        return true;
    }

    /**
     * 根据SKU ID获取SKU信息
     */
    public ProductSkus getSkuById(Long skuId) {
        return skuMapper.selectById(skuId);
    }

    /**
     * 更新产品的SKU选项（spec和manufacturer选项）
     */
    private void updateProductSkuOptions(Long productId, String spec, String manufacturer) {
        Products product = productsMapper.selectById(productId);
        if (product == null) return;

        // 更新has_skus标志
        if (product.getHasSkus() == null || !product.getHasSkus()) {
            product.setHasSkus(true);
            productsMapper.updateById(product);
        }
    }

    /**
     * 根据productId获取所有不同的规格选项
     */
    public List<String> getSpecOptionsByProductId(Long productId) {
        QueryWrapper<ProductSkus> wrapper = new QueryWrapper<>();
        wrapper.eq("product_id", productId).select("spec").groupBy("spec");
        List<ProductSkus> skus = skuMapper.selectList(wrapper);
        return skus.stream().map(ProductSkus::getSpec).toList();
    }

    /**
     * 根据productId获取所有不同的厂家选项
     */
    public List<String> getManufacturerOptionsByProductId(Long productId) {
        QueryWrapper<ProductSkus> wrapper = new QueryWrapper<>();
        wrapper.eq("product_id", productId).select("manufacturer").groupBy("manufacturer");
        List<ProductSkus> skus = skuMapper.selectList(wrapper);
        return skus.stream().map(ProductSkus::getManufacturer).toList();
    }

    /**
     * 获取商品的总库存（汇总所有SKU的库存）
     */
    public Integer getTotalStockByProductId(Long productId) {
        List<ProductSkus> skus = getSkusByProductId(productId);
        return skus.stream().mapToInt(sku -> sku.getStock() != null ? sku.getStock() : 0).sum();
    }

    /**
     * 获取商品的主要批次号（取第一个SKU的批次号）
     */
    public String getBatchNumberByProductId(Long productId) {
        List<ProductSkus> skus = getSkusByProductId(productId);
        if (skus == null || skus.isEmpty()) {
            return null;
        }
        return skus.get(0).getBatchNumber();
    }

    /**
     * 获取商家所有SKU（带商品信息）
     * @param merchantId 商家ID
     * @param keyword 搜索关键词（商品名称或SKU编码）
     * @param categoryId 商品分类ID（可选）
     */
    public List<Map<String, Object>> getAllSkusWithProductInfo(Long merchantId, String keyword, Long categoryId) {
        QueryWrapper<ProductSkus> wrapper = new QueryWrapper<>();
        wrapper.eq("merchant_id", merchantId);

        // 如果有关键词搜索，先获取匹配的商品ID列表
        final List<Long> matchedProductIds;
        if (keyword != null && !keyword.isEmpty()) {
            QueryWrapper<Products> productWrapper = new QueryWrapper<>();
            productWrapper.like("name", keyword).select("id");
            matchedProductIds = productsMapper.selectList(productWrapper)
                    .stream().map(Products::getId).toList();
        } else {
            matchedProductIds = null;
        }

        // 如果有分类筛选，先获取该分类下的商品ID列表
        final List<Long> categorizedProductIds;
        if (categoryId != null) {
            QueryWrapper<Products> categoryWrapper = new QueryWrapper<>();
            categoryWrapper.eq("category_id", categoryId).select("id");
            categorizedProductIds = productsMapper.selectList(categoryWrapper)
                    .stream().map(Products::getId).toList();
        } else {
            categorizedProductIds = null;
        }

        // 按商品名称或SKU编码搜索
        if (keyword != null && !keyword.isEmpty()) {
            if (matchedProductIds != null && !matchedProductIds.isEmpty()) {
                wrapper.and(w -> w.like("spec", keyword)
                        .or().like("manufacturer", keyword)
                        .or().like("batch_number", keyword)
                        .or()
                        .in("product_id", matchedProductIds));
            } else {
                wrapper.and(w -> w.like("spec", keyword)
                        .or().like("manufacturer", keyword)
                        .or().like("batch_number", keyword));
            }
        }

        // 按分类筛选
        if (categoryId != null) {
            if (categorizedProductIds != null && !categorizedProductIds.isEmpty()) {
                wrapper.in("product_id", categorizedProductIds);
            } else {
                // 分类存在但没有商品，返回空列表
                return new java.util.ArrayList<>();
            }
        }

        wrapper.orderByDesc("updated_at");

        // 查询SKU列表
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        List<ProductSkus> skus = skuMapper.selectList(wrapper);

        for (ProductSkus sku : skus) {
            Map<String, Object> item = new java.util.HashMap<>();
            item.put("id", sku.getId());
            item.put("skuId", sku.getId());  // 添加skuId字段（前端期望的字段名）
            item.put("spec", sku.getSpec());
            item.put("specUnit", sku.getSpecUnit());
            item.put("manufacturer", sku.getManufacturer());
            item.put("factoryManufacturer", sku.getFactoryManufacturer());
            item.put("batchNumber", sku.getBatchNumber());
            item.put("manufactureDate", sku.getProductionDate());
            item.put("expiryDate", sku.getExpiryDate());
            item.put("originalPrice", sku.getOriginalPrice());
            item.put("currentPrice", sku.getCurrentPrice());
            item.put("stock", sku.getStock());
            item.put("onSale", sku.getOnSale());
            item.put("productId", sku.getProductId());
            item.put("hasSkus", true);  // 标记为SKU商品
            item.put("name", sku.getName());  // SKU自己的商品名称
            item.put("createdAt", sku.getCreatedAt());
            item.put("updatedAt", sku.getUpdatedAt());

            // 获取商品信息（包含分类）
            Products product = productsMapper.selectById(sku.getProductId());
            if (product != null) {
                item.put("productName", product.getName());
                item.put("name", product.getName());  // 商品名称（编辑时用）
                item.put("description", product.getDescription());  // 商品描述
                item.put("productStock", product.getStock());
                item.put("categoryId", product.getCategoryId());
                item.put("status", product.getStatus());  // 商品状态
                item.put("originalPrice", product.getOriginalPrice());  // 商品原价
                item.put("shelfLife", product.getShelfLife());  // 保质期
                // SKU的剩余天数：从SKU的过期日期计算，而非用商品的剩余天数
                if (sku.getExpiryDate() != null) {
                    long skuRemainingDays = java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.now(), sku.getExpiryDate());
                    item.put("remainingDays", skuRemainingDays);
                } else {
                    item.put("remainingDays", product.getRemainingDays());
                }
                item.put("remainingShipDays", product.getRemainingShipDays());  // 剩余可发货天数
                item.put("useSuggestedPrice", product.getUseSuggestedPrice());
                // 获取分类名称
                if (product.getCategoryId() != null) {
                    ProductCategories category = productCategoriesMapper.selectById(product.getCategoryId());
                    if (category != null) {
                        item.put("categoryName", category.getName());
                    }
                }
            }

            result.add(item);
        }
        return result;
    }
}
