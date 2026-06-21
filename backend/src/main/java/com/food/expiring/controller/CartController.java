package com.food.expiring.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.food.expiring.dto.Result;
import com.food.expiring.entity.CartItems;
import com.food.expiring.entity.Products;
import com.food.expiring.entity.ProductSkus;
import com.food.expiring.mapper.CartItemsMapper;
import com.food.expiring.mapper.ProductsMapper;
import com.food.expiring.util.ImageJsonUtil;
import com.food.expiring.service.SkuService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cart")

public class CartController {

    private final CartItemsMapper cartItemsMapper;
    private final ProductsMapper productsMapper;
    private final SkuService skuService;

    public CartController(CartItemsMapper cartItemsMapper, ProductsMapper productsMapper,
                         SkuService skuService) {
        this.cartItemsMapper = cartItemsMapper;
        this.productsMapper = productsMapper;
        this.skuService = skuService;
    }

    @GetMapping("/count")
    public Result<Map<String, Object>> count(Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        Long count = cartItemsMapper.selectCount(
                new QueryWrapper<CartItems>().eq("user_id", userId)
        );

        Map<String, Object> result = new HashMap<>();
        result.put("count", count);
        return Result.success(result);
    }

    @GetMapping
    public Result<List<Map<String, Object>>> list(Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        List<CartItems> items = cartItemsMapper.selectList(
                new QueryWrapper<CartItems>().eq("user_id", userId)
        );

        List<Map<String, Object>> result = new ArrayList<>();
        for (CartItems item : items) {
            Products product = productsMapper.selectById(item.getProductId());
            if (product != null) {
                Map<String, Object> map = new HashMap<>();
                map.put("id", item.getId());
                map.put("quantity", item.getQuantity());

                // SKU信息
                if (item.getSkuId() != null) {
                    map.put("skuId", item.getSkuId());
                    map.put("spec", item.getSpec());
                    map.put("manufacturer", item.getManufacturer());
                    ProductSkus sku = skuService.getSkuById(item.getSkuId());
                    if (sku != null) {
                        map.put("price", sku.getCurrentPrice());
                        map.put("stock", sku.getStock());
                    }
                }

                // 获取商品图片
                List<Map<String, Object>> images = ImageJsonUtil.parseImages(product.getImages());
                // 将图片放到product对象中
                Map<String, Object> productMap = new HashMap<>();
                productMap.put("id", product.getId());
                productMap.put("name", product.getName());
                productMap.put("price", product.getCurrentPrice());
                productMap.put("stock", product.getStock());
                productMap.put("images", images);
                // 添加image字段供确认订单弹窗使用
                if (!images.isEmpty()) {
                    productMap.put("image", (String) images.get(0).get("imageUrl"));
                }

                map.put("product", productMap);

                result.add(map);
            }
        }

        return Result.success(result);
    }

    @PostMapping
    public Result<Void> add(@RequestParam Long productId,
                           @RequestParam Integer quantity,
                           @RequestParam(required = false) Long skuId,
                           @RequestParam(required = false) String spec,
                           @RequestParam(required = false) String manufacturer,
                           Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        // 检查商品是否存在
        Products product = productsMapper.selectById(productId);
        if (product == null) {
            return Result.error("商品不存在");
        }

        // 检查库存
        if (skuId != null) {
            ProductSkus sku = skuService.getSkuById(skuId);
            if (sku == null) {
                return Result.error("规格不存在");
            }
            if (!Boolean.TRUE.equals(sku.getOnSale())) {
                return Result.error("该规格已下架");
            }
            if (sku.getStock() < quantity) {
                return Result.error("库存不足");
            }
        } else {
            if (product.getStock() < quantity) {
                return Result.error("库存不足");
            }
        }

        // 检查购物车是否已存在（相同商品+相同SKU）
        QueryWrapper<CartItems> wrapper = new QueryWrapper<CartItems>()
            .eq("user_id", userId)
            .eq("product_id", productId);
        if (skuId != null) {
            wrapper.eq("sku_id", skuId);
        } else {
            wrapper.isNull("sku_id");
        }
        CartItems existItem = cartItemsMapper.selectOne(wrapper);

        if (existItem != null) {
            existItem.setQuantity(existItem.getQuantity() + quantity);
            cartItemsMapper.updateById(existItem);
        } else {
            CartItems item = new CartItems();
            item.setUserId(userId);
            item.setProductId(productId);
            item.setQuantity(quantity);
            if (skuId != null) {
                item.setSkuId(skuId);
                item.setSpec(spec);
                item.setManufacturer(manufacturer);
            }
            cartItemsMapper.insert(item);
        }

        return Result.success();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestParam Integer quantity) {
        CartItems item = cartItemsMapper.selectById(id);
        if (item == null) {
            return Result.error("购物车项不存在");
        }

        item.setQuantity(quantity);
        cartItemsMapper.updateById(item);

        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        cartItemsMapper.deleteById(id);
        return Result.success();
    }

    @DeleteMapping
    public Result<Void> clear(Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();
        cartItemsMapper.delete(new QueryWrapper<CartItems>().eq("user_id", userId));
        return Result.success();
    }

    // 测试用：清空指定用户的购物车
    @DeleteMapping("/clear/{userId}")
    public Result<Void> clearByUserId(@PathVariable Long userId) {
        cartItemsMapper.delete(new QueryWrapper<CartItems>().eq("user_id", userId));
        return Result.success();
    }
}
