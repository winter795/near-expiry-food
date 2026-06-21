package com.food.expiring.controller;

import com.food.expiring.dto.Result;
import com.food.expiring.dto.SkuRequest;
import com.food.expiring.entity.Merchants;
import com.food.expiring.entity.ProductSkus;
import com.food.expiring.mapper.MerchantsMapper;
import com.food.expiring.service.SkuService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/merchant/skus")
public class SkuController {

    private final SkuService skuService;
    private final MerchantsMapper merchantsMapper;

    public SkuController(SkuService skuService, MerchantsMapper merchantsMapper) {
        this.skuService = skuService;
        this.merchantsMapper = merchantsMapper;
    }

    /**
     * 获取商家所有SKU（带商品信息，用于商品管理页面）
     */
    @GetMapping
    public Result<List<Map<String, Object>>> getAllSkus(Authentication auth,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
            new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Merchants>()
                .eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }

        List<Map<String, Object>> skus = skuService.getAllSkusWithProductInfo(merchant.getId(), keyword, categoryId);
        return Result.success(skus);
    }

    /**
     * 创建SKU
     */
    @PostMapping
    public Result<Map<String, Object>> createSku(@RequestBody SkuRequest request, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        // 获取商家ID
        Merchants merchant = merchantsMapper.selectOne(
            new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Merchants>()
                .eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }

        ProductSkus sku = skuService.createOrGetSku(merchant.getId(), request);

        Map<String, Object> result = new HashMap<>();
        result.put("id", sku.getId());
        result.put("spec", sku.getSpec());
        result.put("manufacturer", sku.getManufacturer());
        result.put("stock", sku.getStock());
        result.put("currentPrice", sku.getCurrentPrice());

        return Result.success(result);
    }

    /**
     * 获取商品的所有SKU
     */
    @GetMapping("/product/{productId}")
    public Result<List<ProductSkus>> getSkusByProductId(@PathVariable Long productId) {
        List<ProductSkus> skus = skuService.getSkusByProductId(productId);
        return Result.success(skus);
    }

    /**
     * 更新SKU（价格/库存/上下架）
     */
    @PutMapping("/{id}")
    public Result<Void> updateSku(@PathVariable Long id, @RequestBody SkuRequest request) {
        skuService.updateSku(id, request);
        return Result.success();
    }

    /**
     * 删除SKU
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteSku(@PathVariable Long id) {
        skuService.deleteSku(id);
        return Result.success();
    }

    /**
     * SKU入库（增加库存）
     */
    @PostMapping("/{id}/stock/in")
    public Result<Void> stockIn(@PathVariable Long id, @RequestBody SkuRequest request) {
        if (request.getQuantity() == null || request.getQuantity() <= 0) {
            return Result.error("请输入有效的入库数量");
        }
        skuService.stockIn(id, request.getQuantity());
        return Result.success();
    }

    /**
     * SKU出库（扣减库存）
     */
    @PostMapping("/{id}/stock/out")
    public Result<Void> stockOut(@PathVariable Long id, @RequestBody SkuRequest request) {
        if (request.getQuantity() == null || request.getQuantity() <= 0) {
            return Result.error("请输入有效的出库数量");
        }
        boolean success = skuService.stockOut(id, request.getQuantity());
        if (!success) {
            return Result.error("库存不足");
        }
        return Result.success();
    }
}
