package com.food.expiring.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.food.expiring.dto.Result;
import com.food.expiring.entity.ProductCategories;
import com.food.expiring.mapper.ProductCategoriesMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")

public class CategoryController {

    private final ProductCategoriesMapper categoryMapper;
    private final JdbcTemplate jdbcTemplate;

    public CategoryController(ProductCategoriesMapper categoryMapper, JdbcTemplate jdbcTemplate) {
        this.categoryMapper = categoryMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping
    public Result<List<ProductCategories>> list() {
        List<ProductCategories> categories = categoryMapper.selectList(
                new QueryWrapper<ProductCategories>().orderByAsc("sort_order")
        );
        return Result.success(categories);
    }

    @GetMapping("/tree")
    public Result<List<ProductCategories>> tree() {
        List<ProductCategories> all = categoryMapper.selectList(
                new QueryWrapper<ProductCategories>().orderByAsc("sort_order")
        );
        return Result.success(all);
    }

    @PostMapping
    public Result<Void> add(@RequestBody ProductCategories category) {
        categoryMapper.insert(category);
        return Result.success();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody ProductCategories category) {
        category.setId(id);
        categoryMapper.updateById(category);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        long count = categoryMapper.selectCount(
                new QueryWrapper<ProductCategories>().eq("parent_id", id)
        );
        if (count > 0) {
            return Result.error("请先删除子分类");
        }
        categoryMapper.deleteById(id);
        return Result.success();
    }

    @PostMapping("/init-defaults")
    public Result<Void> initDefaultCategories() {
        jdbcTemplate.execute("DELETE FROM product_categories");

        String[] defaultCategories = {
            "休闲零食",
            "饼干糕点",
            "饮料冲调",
            "方便速食",
            "酒水",
            "粮油调味",
            "常温乳品",
            "糖果巧克力",
            "冲调谷物",
            "宠物食品"
        };
        for (int i = 0; i < defaultCategories.length; i++) {
            jdbcTemplate.update(
                "INSERT INTO product_categories (name, parent_id, sort_order) VALUES (?, 0, ?)",
                defaultCategories[i], i + 1
            );
        }
        return Result.success();
    }
}
