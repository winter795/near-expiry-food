package com.food.expiring.service;

import com.food.expiring.entity.ProductSkus;
import com.food.expiring.entity.Products;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * 风控服务
 * 商品上架验证、自动下架检查、风险警告
 */
@Service
public class RiskControlService {

    // 绝对红线：保质期≥30天的商品，剩余天数<10天禁止上架
    private static final int MIN_REMAINING_DAYS_FOR_LONG_SHELF_LIFE = 10;
    // 保质期阈值：>=30天被认为是长保质期商品
    private static final int SHELF_LIFE_THRESHOLD_FOR_WARNING = 30;
    // 自动下架阈值：剩余≤7天自动下架
    private static final int AUTO_TAKE_OFF_SALE_THRESHOLD = 7;

    /**
     * 验证商品是否可以上架
     * 返回错误列表，空列表表示验证通过
     */
    public List<String> validateForPublishing(Products product) {
        return validateForPublishing(product, true);
    }

    /**
     * 验证商品是否可以上架
     * @param product 商品
     * @param checkStock 是否检查库存
     * @return 错误列表，空列表表示验证通过
     */
    public List<String> validateForPublishing(Products product, boolean checkStock) {
        List<String> errors = new ArrayList<>();

        // 用能解析到的日期计算剩余天数
        long remainingDays = calculateRemainingDaysFromProduct(product);

        // 检查保质期红线
        if (product.getShelfLife() != null && product.getShelfLife() >= SHELF_LIFE_THRESHOLD_FOR_WARNING) {
            if (remainingDays < MIN_REMAINING_DAYS_FOR_LONG_SHELF_LIFE && remainingDays > 0) {
                errors.add(String.format(
                    "【绝对红线】商品保质期%d天，剩余天数%d天不足上架要求（需剩余≥%d天）",
                    product.getShelfLife(), remainingDays, MIN_REMAINING_DAYS_FOR_LONG_SHELF_LIFE
                ));
            } else if (remainingDays <= 0) {
                errors.add("【已过期】商品已过期，无法上架");
            }
        }

        // 检查库存（库存是商品上架的唯一真实来源）- 不再检查，因为已经在validateStockForListing中检查过
        // 这里保留checkStock参数只是为了兼容，但实际上库存检查已在上架前单独调用

        return errors;
    }

    /**
     * 验证商品是否可以上架（支持SKU库存检查）
     * @param product 商品
     * @param checkStock 是否检查库存
     * @param skuService SKU服务（用于获取SKU库存）
     * @return 错误列表，空列表表示验证通过
     */
    public List<String> validateForPublishing(Products product, boolean checkStock, SkuService skuService) {
        List<String> errors = new ArrayList<>();

        // 用能解析到的日期计算剩余天数（支持从SKU获取过期日期）
        long remainingDays = calculateRemainingDaysFromProduct(product, skuService);

        // 检查保质期红线
        if (product.getShelfLife() != null && product.getShelfLife() >= SHELF_LIFE_THRESHOLD_FOR_WARNING) {
            if (remainingDays < MIN_REMAINING_DAYS_FOR_LONG_SHELF_LIFE && remainingDays > 0) {
                errors.add(String.format(
                    "【绝对红线】商品保质期%d天，剩余天数%d天不足上架要求（需剩余≥%d天）",
                    product.getShelfLife(), remainingDays, MIN_REMAINING_DAYS_FOR_LONG_SHELF_LIFE
                ));
            } else if (remainingDays <= 0) {
                errors.add("【已过期】商品已过期，无法上架");
            }
        }

        // 检查库存（库存是商品上架的唯一真实来源）
        if (checkStock) {
            Integer stock;
            if (Boolean.TRUE.equals(product.getHasSkus()) && skuService != null) {
                stock = skuService.getTotalStockByProductId(product.getId());
            } else {
                stock = product.getStock();
            }
            if (stock == null || stock < 1) {
                errors.add("【库存不足】请先在库存管理中入库，当前库存为0");
            }
        }

        return errors;
    }

    /**
     * 验证商品是否可以上架（仅检查库存）
     * 用于商品管理模块的上架操作
     */
    public List<String> validateStockForListing(Products product) {
        List<String> errors = new ArrayList<>();
        if (product.getStock() == null || product.getStock() < 1) {
            errors.add("【库存不足】请先在库存管理中入库，当前库存为0");
        }
        return errors;
    }

    /**
     * 验证商品是否可以上架（仅检查库存，支持SKU）
     * 用于商品管理模块的上架操作
     * 如果商品有SKU，则检查SKU的汇总库存
     */
    public List<String> validateStockForListing(Products product, SkuService skuService) {
        List<String> errors = new ArrayList<>();
        Integer stock;

        if (Boolean.TRUE.equals(product.getHasSkus()) && skuService != null) {
            // 有SKU的商品，检查SKU汇总库存
            stock = skuService.getTotalStockByProductId(product.getId());
        } else {
            // 无SKU的商品，检查products表库存
            stock = product.getStock();
        }

        if (stock == null || stock < 1) {
            errors.add("【库存不足】请先在库存管理中入库，当前库存为0");
        }
        return errors;
    }

    /**
     * 检查商品是否应该自动下架（基于效期）
     */
    public boolean shouldAutoTakeOffSaleByExpiry(Products product) {
        if (product.getExpiryDate() == null) {
            return false;
        }
        long remainingDays = calculateRemainingDays(product.getExpiryDate());
        return remainingDays <= AUTO_TAKE_OFF_SALE_THRESHOLD && remainingDays > 0;
    }

    /**
     * 检查商品是否应该自动下架（基于库存）
     * 当库存为0时应该下架
     */
    public boolean shouldAutoTakeOffSaleByStock(Products product) {
        return product.getStock() == null || product.getStock() <= 0;
    }

    /**
     * 检查商品是否临近过期（用于警告提示）
     */
    public boolean isNearExpiry(Products product) {
        if (product.getExpiryDate() == null) {
            return false;
        }
        long remainingDays = calculateRemainingDays(product.getExpiryDate());
        return remainingDays <= 7 && remainingDays > 0;
    }

    /**
     * 获取风险警告信息
     */
    public String getRiskWarningMessage(Products product) {
        if (product.getExpiryDate() == null) {
            return null;
        }

        long remainingDays = calculateRemainingDays(product.getExpiryDate());

        if (remainingDays <= 0) {
            return "【已过期】商品已过期，请立即下架处理";
        }

        if (remainingDays <= AUTO_TAKE_OFF_SALE_THRESHOLD) {
            return String.format("【紧急下架】剩余%d天，系统将在%d天内自动下架",
                remainingDays, AUTO_TAKE_OFF_SALE_THRESHOLD);
        }

        if (remainingDays <= 7) {
            return String.format("【即将过期】剩余%d天，建议尽快处理", remainingDays);
        }

        if (product.getShelfLife() != null && product.getShelfLife() >= SHELF_LIFE_THRESHOLD_FOR_WARNING) {
            if (remainingDays < MIN_REMAINING_DAYS_FOR_LONG_SHELF_LIFE) {
                return String.format("【绝对红线】剩余%d天不足上架要求（需≥%d天）",
                    remainingDays, MIN_REMAINING_DAYS_FOR_LONG_SHELF_LIFE);
            }
        }

        return null;
    }

    /**
     * 计算剩余天数
     */
    public long calculateRemainingDays(LocalDate expiryDate) {
        if (expiryDate != null) {
            return ChronoUnit.DAYS.between(LocalDate.now(), expiryDate);
        }
        return 0;
    }

    public long calculateRemainingDaysFromProduct(Products product) {
        if (product.getExpiryDate() != null) {
            return ChronoUnit.DAYS.between(LocalDate.now(), product.getExpiryDate());
        }
        return 0;
    }

    /**
     * 从商品对象计算剩余天数（支持SKU，从SKU获取过期日期）
     */
    public long calculateRemainingDaysFromProduct(Products product, SkuService skuService) {
        // 如果商品有SKU，从SKU获取过期日期
        if (Boolean.TRUE.equals(product.getHasSkus()) && skuService != null) {
            List<ProductSkus> skus = skuService.getSkusByProductId(product.getId());
            if (skus != null && !skus.isEmpty()) {
                ProductSkus firstSku = skus.get(0);
                if (firstSku.getExpiryDate() != null) {
                    return ChronoUnit.DAYS.between(LocalDate.now(), firstSku.getExpiryDate());
                }
            }
        }
        // 否则使用products表的过期日期
        return calculateRemainingDaysFromProduct(product);
    }

}