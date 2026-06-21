package com.food.expiring.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.food.expiring.dto.Result;
import com.food.expiring.entity.Banners;
import com.food.expiring.mapper.BannersMapper;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/banners")
public class BannerController {

    private final BannersMapper bannersMapper;

    public BannerController(BannersMapper bannersMapper) {
        this.bannersMapper = bannersMapper;
    }

    // 上传轮播图图片
    @PostMapping("/upload")
    public Result<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.error("文件为空");
        }

        try {
            // 生成唯一文件名
            String originalFilename = file.getOriginalFilename();
            String extension = ".jpg";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            String newFilename = UUID.randomUUID().toString() + extension;

            // 保存到静态资源目录
            String uploadDir = System.getProperty("user.dir") + "/uploads";
            File dir = new File(uploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            File destFile = new File(uploadDir, newFilename);
            file.transferTo(destFile);

            String imageUrl = "/uploads/" + newFilename;
            return Result.success(Map.of("url", imageUrl));
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("文件上传失败: " + e.getMessage());
        }
    }

    // 获取轮播图列表（顾客端 - 只返回激活的）
    @GetMapping
    public Result<List<Banners>> getActiveBanners() {
        QueryWrapper<Banners> wrapper = new QueryWrapper<>();
        wrapper.eq("status", "active");
        wrapper.orderByAsc("sort_order");
        List<Banners> banners = bannersMapper.selectList(wrapper);
        return Result.success(banners);
    }

    // 获取所有轮播图（管理端）
    @GetMapping("/admin")
    public Result<Page<Banners>> getAllBanners(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        try {
            QueryWrapper<Banners> wrapper = new QueryWrapper<>();
            wrapper.orderByDesc("sort_order");
            Page<Banners> result = bannersMapper.selectPage(new Page<>(page, pageSize), wrapper);
            return Result.success(result);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("获取轮播图列表失败: " + e.getMessage());
        }
    }

    // 添加轮播图
    @PostMapping
    public Result<Void> addBanner(@RequestBody Banners banner) {
        System.out.println("=== BannerController.addBanner called ===");
        try {
            System.out.println("imageUrl: " + (banner.getImageUrl() != null ? banner.getImageUrl() : "null"));
            System.out.println("linkUrl: " + (banner.getLinkUrl() != null ? banner.getLinkUrl() : "null"));
            System.out.println("sortOrder: " + banner.getSortOrder());
            System.out.println("status: " + banner.getStatus());

            if (banner.getSortOrder() == null) {
                banner.setSortOrder(0);
            }
            if (banner.getStatus() == null || banner.getStatus().isEmpty()) {
                banner.setStatus("active");
            }
            bannersMapper.insert(banner);
            System.out.println("Banner inserted successfully, id: " + banner.getId());
            return Result.success();
        } catch (Exception e) {
            System.out.println("ERROR in addBanner: " + e.getMessage());
            e.printStackTrace();
            return Result.error("添加失败: " + e.getMessage());
        }
    }

    // 更新轮播图
    @PutMapping("/{id}")
    public Result<Void> updateBanner(@PathVariable Long id, @RequestBody Banners banner) {
        Banners existing = bannersMapper.selectById(id);
        if (existing == null) {
            return Result.error("轮播图不存在");
        }
        banner.setId(id);
        bannersMapper.updateById(banner);
        return Result.success();
    }

    // 删除轮播图
    @DeleteMapping("/{id}")
    public Result<Void> deleteBanner(@PathVariable Long id) {
        bannersMapper.deleteById(id);
        return Result.success();
    }

    // 批量更新排序
    @PutMapping("/sort")
    public Result<Void> updateSortOrder(@RequestBody List<Banners> banners) {
        for (Banners banner : banners) {
            bannersMapper.updateById(banner);
        }
        return Result.success();
    }
}
