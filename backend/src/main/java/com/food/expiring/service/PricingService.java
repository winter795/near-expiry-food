package com.food.expiring.service;

import com.food.expiring.entity.Products;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * 效期定价服务
 * 根据商品剩余保质期计算建议售价
 */
@Service
public class PricingService {

    // 价格下限：最低不低于原价的30%
    private static final BigDecimal MIN_PRICE_RATE = new BigDecimal("0.3");
    // 利润提升系数：整体提升50%
    private static final BigDecimal PROFIT_BOOST = new BigDecimal("1.5");

    /**
     * 计算建议价
     * 公式：建议价 = 原价 × (剩余天数 / 总保质期) × 1.1
     * 最低不低于原价 × 30%
     */
    public BigDecimal calculateSuggestedPrice(Products product) {
        if (product.getOriginalPrice() == null || product.getShelfLife() == null || product.getShelfLife() <= 0) {
            return product.getOriginalPrice();
        }

        long remainingDays = calculateRemainingDays(product.getExpiryDate());
        if (remainingDays <= 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal ratio = BigDecimal.valueOf(remainingDays)
                .divide(BigDecimal.valueOf(product.getShelfLife()), 4, RoundingMode.HALF_UP);

        // 计算最低价（原价 × 30%）
        BigDecimal minPrice = product.getOriginalPrice().multiply(MIN_PRICE_RATE);

        // 计算建议价：基础价 × 1.1 提升系数
        BigDecimal calculatedPrice = product.getOriginalPrice().multiply(ratio).multiply(PROFIT_BOOST);

        return calculatedPrice.max(minPrice).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 计算带倍数的建议价
     * 公式：建议价 = 原价 × (剩余天数 / 总保质期) × 倍数
     */
    public BigDecimal calculateSuggestedPriceWithMultiplier(Products product, BigDecimal multiplier) {
        BigDecimal basePrice = calculateSuggestedPrice(product);
        if (multiplier == null || multiplier.compareTo(BigDecimal.ONE) <= 0) {
            return basePrice;
        }
        return basePrice.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 计算剩余天数
     */
    public long calculateRemainingDays(LocalDate expiryDate) {
        if (expiryDate == null) {
            return 0;
        }
        return ChronoUnit.DAYS.between(LocalDate.now(), expiryDate);
    }

    /**
     * 确定保质期分级
     * urgent: ≤7天
     * 1month: 8-30天
     * 1-3months: 31-90天
     * long: >90天
     */
    public String determineExpiryTier(long remainingDays) {
        if (remainingDays <= 7) {
            return "urgent";
        } else if (remainingDays <= 30) {
            return "1month";
        } else if (remainingDays <= 90) {
            return "1-3months";
        } else {
            return "long";
        }
    }

    /**
     * 获取保质期分级的中文标签
     */
    public String getExpiryTierLabel(long remainingDays) {
        if (remainingDays <= 7) {
            return "即将过期";
        } else if (remainingDays <= 30) {
            return "1个月内";
        } else if (remainingDays <= 90) {
            return "1-3个月";
        } else {
            return "充足";
        }
    }

    /**
     * 计算价格占原价的百分比
     */
    public BigDecimal calculatePriceRatio(Products product) {
        if (product.getShelfLife() == null || product.getShelfLife() <= 0) {
            return BigDecimal.ONE;
        }
        long remainingDays = calculateRemainingDays(product.getExpiryDate());
        if (remainingDays <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(remainingDays)
                .divide(BigDecimal.valueOf(product.getShelfLife()), 4, RoundingMode.HALF_UP);
    }
}