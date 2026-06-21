package com.food.expiring.schedule;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.food.expiring.entity.Products;
import com.food.expiring.mapper.ProductsMapper;
import com.food.expiring.service.PricingService;
import com.food.expiring.service.RiskControlService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 效期定价定时任务
 * 每日自动更新商品价格和效期分级
 */
@Component
public class PricingScheduledTask {

    private final ProductsMapper productsMapper;
    private final PricingService pricingService;
    private final RiskControlService riskControlService;

    public PricingScheduledTask(ProductsMapper productsMapper,
                                PricingService pricingService,
                                RiskControlService riskControlService) {
        this.productsMapper = productsMapper;
        this.pricingService = pricingService;
        this.riskControlService = riskControlService;
    }

    /**
     * 每日凌晨2点执行
     * 1. 更新 expiry_tier 分级
     * 2. 对剩余≤7天或库存为0的商品自动下架
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void dailyPriceUpdate() {
        QueryWrapper<Products> wrapper = new QueryWrapper<>();
        wrapper.eq("status", "on_sale");
        List<Products> products = productsMapper.selectList(wrapper);

        for (Products product : products) {
            try {
                long remainingDays = pricingService.calculateRemainingDays(product.getExpiryDate());
                String newExpiryTier = pricingService.determineExpiryTier(remainingDays);

                boolean needsUpdate = false;

                // 自动下架（剩余≤7天效期 或 库存为0）
                if (riskControlService.shouldAutoTakeOffSaleByExpiry(product)) {
                    product.setStatus("off_sale");
                    needsUpdate = true;
                    System.out.println(String.format("商品ID=%d 自动下架：剩余%d天", product.getId(), remainingDays));
                } else if (riskControlService.shouldAutoTakeOffSaleByStock(product)) {
                    product.setStatus("off_sale");
                    needsUpdate = true;
                    System.out.println(String.format("商品ID=%d 自动下架：库存为0", product.getId()));
                }

                // 更新分级（如果改变）
                if (newExpiryTier != null && !newExpiryTier.equals(product.getExpiryTier())) {
                    product.setExpiryTier(newExpiryTier);
                    needsUpdate = true;
                }

                if (needsUpdate) {
                    productsMapper.updateById(product);
                }
            } catch (Exception e) {
                System.err.println("处理商品 " + product.getId() + " 时出错: " + e.getMessage());
            }
        }

        System.out.println("效期定价定时任务执行完成，共处理 " + products.size() + " 个商品");
    }
}