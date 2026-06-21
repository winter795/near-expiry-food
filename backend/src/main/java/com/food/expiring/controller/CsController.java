package com.food.expiring.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.food.expiring.util.ImageJsonUtil;
import com.food.expiring.entity.ProductSkus;
import com.food.expiring.entity.Products;
import com.food.expiring.entity.Users;
import com.food.expiring.mapper.ProductsMapper;
import com.food.expiring.mapper.ProductSkusMapper;
import com.food.expiring.mapper.UsersMapper;
import com.food.expiring.dto.Result;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/cs")
public class CsController {

    private final ProductsMapper productsMapper;
    private final ProductSkusMapper productSkusMapper;
    private final UsersMapper usersMapper;

    public CsController(ProductsMapper productsMapper,
                        ProductSkusMapper productSkusMapper, UsersMapper usersMapper) {
        this.productsMapper = productsMapper;
        this.productSkusMapper = productSkusMapper;
        this.usersMapper = usersMapper;
    }

    // 获取客服关联商家的商品列表
    @GetMapping("/products")
    public Result<Map<String, Object>> getProducts(
            Authentication auth,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String status
    ) {
        Long userId = (Long) auth.getPrincipal();

        // 获取客服用户信息
        Users csUser = usersMapper.selectById(userId);
        if (csUser == null || csUser.getMerchantId() == null) {
            return Result.error("客服未关联商家");
        }

        Long merchantId = csUser.getMerchantId();

        QueryWrapper<Products> wrapper = new QueryWrapper<>();
        wrapper.eq("merchant_id", merchantId);

        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like("name", keyword);
        }
        if (categoryId != null) {
            wrapper.eq("category_id", categoryId);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq("status", status);
        }

        wrapper.orderByDesc("updated_at");

        Page<Products> pageParam = new Page<>(page, pageSize);
        Page<Products> result = productsMapper.selectPage(pageParam, wrapper);

        List<Map<String, Object>> records = result.getRecords().stream().map(product -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", product.getId());
            map.put("name", product.getName());
            map.put("description", product.getDescription());
            map.put("originalPrice", product.getOriginalPrice());
            map.put("currentPrice", product.getCurrentPrice());
            map.put("status", product.getStatus());
            map.put("stock", product.getStock());
            map.put("categoryId", product.getCategoryId());
                        map.put("hasSkus", product.getHasSkus());
            map.put("expiryDate", product.getExpiryDate());
            map.put("updatedAt", product.getUpdatedAt());

            // 获取商品图片
            List<Map<String, Object>> images = ImageJsonUtil.parseImages(product.getImages());
            map.put("images", images);

            return map;
        }).collect(Collectors.toList());

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", result.getTotal());
        data.put("page", result.getCurrent());
        data.put("pageSize", result.getSize());

        return Result.success(data);
    }

    // 获取商品详情
    @GetMapping("/products/{id}")
    public Result<Map<String, Object>> getProductDetail(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();

        // 获取客服用户信息
        Users csUser = usersMapper.selectById(userId);
        if (csUser == null || csUser.getMerchantId() == null) {
            return Result.error("客服未关联商家");
        }

        Products product = productsMapper.selectById(id);
        if (product == null || !product.getMerchantId().equals(csUser.getMerchantId())) {
            return Result.error("商品不存在");
        }

        Map<String, Object> map = new HashMap<>();
        map.put("id", product.getId());
        map.put("name", product.getName());
        map.put("description", product.getDescription());
        map.put("originalPrice", product.getOriginalPrice());
        map.put("currentPrice", product.getCurrentPrice());
        map.put("status", product.getStatus());
        map.put("stock", product.getStock());
        map.put("categoryId", product.getCategoryId());
                map.put("hasSkus", product.getHasSkus());
        map.put("expiryDate", product.getExpiryDate());
        map.put("updatedAt", product.getUpdatedAt());

        // 获取商品图片
        List<Map<String, Object>> images = ImageJsonUtil.parseImages(product.getImages());
        map.put("images", images);

        // 获取商品SKU列表
        QueryWrapper<ProductSkus> skuWrapper = new QueryWrapper<>();
        skuWrapper.eq("product_id", product.getId());
        List<ProductSkus> skus = productSkusMapper.selectList(skuWrapper);
        map.put("skus", skus);

        return Result.success(map);
    }
}
