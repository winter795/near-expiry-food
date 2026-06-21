package com.food.expiring.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.food.expiring.dto.ProductRequest;
import com.food.expiring.dto.ProductVO;
import com.food.expiring.dto.ProductWithSkusVO;
import com.food.expiring.dto.Result;
import com.food.expiring.entity.Merchants;
import com.food.expiring.entity.ProductCategories;
import com.food.expiring.entity.ProductSkus;
import com.food.expiring.entity.Products;
import com.food.expiring.mapper.MerchantsMapper;
import com.food.expiring.mapper.ProductCategoriesMapper;
import com.food.expiring.mapper.ProductSkusMapper;
import com.food.expiring.mapper.ProductsMapper;
import com.food.expiring.service.PricingService;
import com.food.expiring.util.ImageJsonUtil;
import com.food.expiring.service.RiskControlService;
import com.food.expiring.service.SkuService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductsMapper productsMapper;
    private final ProductCategoriesMapper productCategoriesMapper;
    private final MerchantsMapper merchantsMapper;
    private final PricingService pricingService;
    private final RiskControlService riskControlService;
    private final SkuService skuService;
    private final ProductSkusMapper productSkusMapper;

    public ProductController(ProductsMapper productsMapper,
                            ProductCategoriesMapper productCategoriesMapper, MerchantsMapper merchantsMapper,
                            PricingService pricingService, RiskControlService riskControlService,
                            SkuService skuService, ProductSkusMapper productSkusMapper) {
        this.productsMapper = productsMapper;
        this.productCategoriesMapper = productCategoriesMapper;
        this.merchantsMapper = merchantsMapper;
        this.pricingService = pricingService;
        this.riskControlService = riskControlService;
        this.skuService = skuService;
        this.productSkusMapper = productSkusMapper;
    }

    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long merchantId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String expiryFilter,
            @RequestParam(required = false) String priceRange
    ) {
        QueryWrapper<Products> wrapper = new QueryWrapper<>();

        // 顾客端只显示审核通过且在售的商品
        wrapper.eq("status", "on_sale");

        if (categoryId != null) {
            wrapper.eq("category_id", categoryId);
        }
        if (merchantId != null) {
            wrapper.eq("merchant_id", merchantId);
        }
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like("name", keyword);
        }

        // 排序方式
        if ("expiry".equals(sortBy)) {
            wrapper.orderByAsc("expiry_date");
        } else if ("price".equals(sortBy)) {
            wrapper.orderByAsc("current_price");
        } else {
            wrapper.orderByDesc("id");
        }

        Page<Products> pageParam = new Page<>(page, pageSize);
        Page<Products> result = productsMapper.selectPage(pageParam, wrapper);

        // 如果有保质期或价格筛选条件，需要对有SKU的商品做额外过滤
        List<Products> allRecords = new ArrayList<>();
        if ((expiryFilter != null && !expiryFilter.isEmpty()) || (priceRange != null && !priceRange.isEmpty())) {
            // 先查出所有匹配的商品（不用分页，用于过滤SKU商品）
            QueryWrapper<Products> allWrapper = new QueryWrapper<>();
            allWrapper.eq("status", "on_sale");
            if (categoryId != null) allWrapper.eq("category_id", categoryId);
            if (merchantId != null) allWrapper.eq("merchant_id", merchantId);
            if (keyword != null && !keyword.isEmpty()) allWrapper.like("name", keyword);
            List<Products> allProducts = productsMapper.selectList(allWrapper);

            // 分离有SKU和无SKU的商品
            List<Products> normalProducts = new ArrayList<>();
            List<Products> skuProducts = new ArrayList<>();
            for (Products p : allProducts) {
                if (Boolean.TRUE.equals(p.getHasSkus())) {
                    skuProducts.add(p);
                } else {
                    normalProducts.add(p);
                }
            }

            // 过滤无SKU商品
            List<Products> filteredNormal = filterNormalProducts(normalProducts, expiryFilter, priceRange);

            // 过滤有SKU商品（按SKU的到期日和价格）
            List<Products> filteredSkuProducts = filterSkuProducts(skuProducts, expiryFilter, priceRange);

            // 合并
            allRecords.addAll(filteredNormal);
            allRecords.addAll(filteredSkuProducts);

            // 排序
            sortProducts(allRecords, sortBy);

            // 分页
            int total = allRecords.size();
            int start = (int) ((page - 1) * pageSize);
            int end = Math.min(start + pageSize, total);
            List<Products> pageRecords = start < total ? allRecords.subList(start, end) : new ArrayList<>();

            result = new Page<>(page, pageSize, total);
            result.setRecords(pageRecords);
        }

        List<ProductVO> voList = new ArrayList<>();
        for (Products product : result.getRecords()) {
            ProductVO vo = convertToVO(product);
            voList.add(vo);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", voList);
        data.put("total", result.getTotal());
        data.put("pages", result.getPages());
        data.put("current", result.getCurrent());

        return Result.success(data);
    }

    @GetMapping("/{id}")
    public Result<?> getById(@PathVariable Long id) {
        Products product = productsMapper.selectById(id);
        if (product == null) {
            return Result.error("商品不存在");
        }

        // 判断是否启用SKU模式
        if (Boolean.TRUE.equals(product.getHasSkus())) {
            // 返回带SKU信息的详情
            ProductWithSkusVO vo = convertToProductWithSkusVO(product);
            return Result.success(vo);
        } else {
            ProductVO vo = convertToVO(product);
            return Result.success(vo);
        }
    }

    @PostMapping
    public Result<Void> add(@RequestBody ProductRequest request, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();

        // 获取商家的ID（从merchants表）
        Merchants merchant = merchantsMapper.selectOne(
            new QueryWrapper<Merchants>().eq("user_id", userId).last("LIMIT 1")
        );
        if (merchant == null) {
            return Result.error("商家信息不存在");
        }

        Products product = new Products();
        product.setMerchantId(merchant.getId());
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setOriginalPrice(request.getOriginalPrice());
        product.setCurrentPrice(request.getCurrentPrice());
        product.setStock(request.getStock());
        product.setManufactureDate(request.getManufactureDate());
        product.setExpiryDate(request.getExpiryDate());
        product.setRemainingDays(request.getRemainingDays());
        product.setCategoryId(request.getCategoryId());
        product.setStatus("on_sale");
        
        productsMapper.insert(product);

        return Result.success();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody ProductRequest request) {
        Products product = productsMapper.selectById(id);
        if (product == null) {
            return Result.error("商品不存在");
        }

        // 只更新传入的字段
        if (request.getName() != null) {
            product.setName(request.getName());
        }
        if (request.getDescription() != null) {
            product.setDescription(request.getDescription());
        }
        if (request.getOriginalPrice() != null) {
            product.setOriginalPrice(request.getOriginalPrice());
        }
        if (request.getCurrentPrice() != null) {
            product.setCurrentPrice(request.getCurrentPrice());
        }
        if (request.getStock() != null) {
            product.setStock(request.getStock());
        }
        if (request.getManufactureDate() != null) {
            product.setManufactureDate(request.getManufactureDate());
        }
        if (request.getExpiryDate() != null) {
            product.setExpiryDate(request.getExpiryDate());
        }
        if (request.getCategoryId() != null) {
            product.setCategoryId(request.getCategoryId());
        }
        if (request.getStatus() != null) {
            product.setStatus(request.getStatus());
        }
        if (request.getRemainingDays() != null) {
            product.setRemainingDays(request.getRemainingDays());
        }

        productsMapper.updateById(product);

        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        productsMapper.deleteById(id);
        return Result.success();
    }

    // 上传商品图片
    @PostMapping("/{id}/images")
    public Result<List<String>> uploadImages(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        Products product = productsMapper.selectById(id);
        if (product == null) return Result.error("商品不存在");
        if (file.isEmpty()) return Result.error("文件为空");
        try {
            String ext = file.getOriginalFilename().substring(file.getOriginalFilename().lastIndexOf("."));
            String filename = UUID.randomUUID().toString() + ext;
            String dir = System.getProperty("user.dir") + "/uploads";
            new File(dir).mkdirs();
            file.transferTo(new File(dir, filename));
            String imageUrl = "/uploads/" + filename;
            product.setImages(ImageJsonUtil.addImage(product.getImages(), imageUrl));
            productsMapper.updateById(product);
            return Result.success(ImageJsonUtil.getImageUrls(product.getImages()));
        } catch (Exception e) {
            return Result.error("上传失败: " + e.getMessage());
        }
    }

    // 直接保存图片URL
    @PostMapping("/{id}/image-url")
    public Result<List<String>> saveImageUrl(@PathVariable Long id, @RequestBody Map<String, String> request) {
        Products product = productsMapper.selectById(id);
        if (product == null) return Result.error("商品不存在");
        String imageUrl = request.get("imageUrl");
        if (imageUrl == null || imageUrl.isEmpty()) return Result.error("图片URL不能为空");
        if (ImageJsonUtil.hasImage(product.getImages(), imageUrl))
            return Result.success(ImageJsonUtil.getImageUrls(product.getImages()));
        product.setImages(ImageJsonUtil.addImage(product.getImages(), imageUrl));
        productsMapper.updateById(product);
        return Result.success(ImageJsonUtil.getImageUrls(product.getImages()));
    }

    // 删除商品图片
    @DeleteMapping("/{id}/images")
    public Result<List<String>> deleteImage(@PathVariable Long id, @RequestParam("imageUrl") String imageUrl) {
        Products product = productsMapper.selectById(id);
        if (product == null) return Result.error("商品不存在");
        product.setImages(ImageJsonUtil.removeImage(product.getImages(), imageUrl));
        productsMapper.updateById(product);
        return Result.success(ImageJsonUtil.getImageUrls(product.getImages()));
    }

    // 获取商品图片列表
    @GetMapping("/{id}/images")
    public Result<List<String>> getImages(@PathVariable Long id) {
        Products product = productsMapper.selectById(id);
        return product != null ? Result.success(ImageJsonUtil.getImageUrls(product.getImages())) : Result.error("商品不存在");
    }

    @DeleteMapping("/all")
    public Result<Void> deleteAll() {
        productsMapper.delete(null);
        return Result.success();
    }

    private ProductVO convertToVO(Products product) {
        ProductVO vo = new ProductVO();
        vo.setId(product.getId());
        vo.setMerchantId(product.getMerchantId());
        vo.setCategoryId(product.getCategoryId());
        vo.setName(product.getName());
        vo.setDescription(product.getDescription());

        // 如果商品有SKU，使用SKU中的最低价；否则使用商品本身的价格
        BigDecimal displayPrice = product.getCurrentPrice();
        Integer displayStock = product.getStock();
        if (Boolean.TRUE.equals(product.getHasSkus())) {
            BigDecimal minPrice = null;
            int totalStock = 0;
            List<ProductSkus> skus = skuService.getOnSaleSkusByProductId(product.getId());
            for (ProductSkus sku : skus) {
                if (sku.getOnSale() != null && sku.getOnSale()) {
                    if (minPrice == null || sku.getCurrentPrice().compareTo(minPrice) < 0) {
                        minPrice = sku.getCurrentPrice();
                    }
                    totalStock += sku.getStock() != null ? sku.getStock() : 0;
                }
            }
            if (minPrice != null) {
                displayPrice = minPrice;
                displayStock = totalStock;
            }
        }
        vo.setOriginalPrice(product.getOriginalPrice());
        vo.setCurrentPrice(displayPrice);
        vo.setStock(displayStock);
        vo.setManufactureDate(product.getManufactureDate());
        vo.setExpiryDate(product.getExpiryDate());
        vo.setStatus(product.getStatus());
        vo.setUpdatedAt(product.getUpdatedAt());

        // 获取商品图片
        List<Map<String, Object>> images = ImageJsonUtil.parseImages(product.getImages());
        vo.setImages(images);

        // 获取分类名称
        if (product.getCategoryId() != null) {
            ProductCategories category = productCategoriesMapper.selectById(product.getCategoryId());
            if (category != null) {
                vo.setCategoryName(category.getName());
            }
        }

        // 获取商家名称
        if (product.getMerchantId() != null) {
            Merchants merchant = merchantsMapper.selectById(product.getMerchantId());
            if (merchant != null) {
                vo.setShopName(merchant.getShopName());
            }
        }

        // 计算剩余天数和效期分级
        LocalDate expiryDateForTier = product.getExpiryDate();
        if (Boolean.TRUE.equals(product.getHasSkus())) {
            // 有SKU的商品，使用SKU中最短的到期日期
            List<ProductSkus> skus = skuService.getOnSaleSkusByProductId(product.getId());
            if (skus != null && !skus.isEmpty()) {
                LocalDate minExpiry = skus.stream()
                    .filter(s -> s.getExpiryDate() != null)
                    .map(ProductSkus::getExpiryDate)
                    .min(LocalDate::compareTo)
                    .orElse(null);
                if (minExpiry != null) {
                    expiryDateForTier = minExpiry;
                }
            }
        }

        if (expiryDateForTier != null) {
            long daysLeft = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), expiryDateForTier);
            vo.setDaysLeft(daysLeft);
            vo.setExpiredDays((int) daysLeft);
            vo.setExpiryTier(pricingService.determineExpiryTier(daysLeft));

            // 设置剩余可发货天数 = 剩余天数 - 3天配送时间
            if (daysLeft > 0) {
                int shipDays = (int) daysLeft - 3;
                vo.setRemainingShipDays(shipDays > 0 ? shipDays : 0);
                // 商品级别剩余天数 = 实际可销售天数（剩余天数 - 3天配送时间）
                vo.setRemainingDays(Math.max(0, (int) daysLeft - 3));
            } else {
                vo.setRemainingShipDays(0);
                vo.setRemainingDays(0);
            }
        } else {
            // 无过期日期时使用商家设置的值
            vo.setRemainingDays(product.getRemainingDays());
        }

        // 新增：总保质期和建议价
        vo.setShelfLife(product.getShelfLife());
        vo.setSuggestedPrice(product.getSuggestedPrice());

        // 计算按保质期的价格比例
        if (product.getShelfLife() != null && product.getShelfLife() > 0) {
            BigDecimal ratio = pricingService.calculatePriceRatio(product);
            vo.setPriceByShelfLife(ratio.multiply(new BigDecimal("10")).setScale(1, java.math.RoundingMode.HALF_UP));
        }

        // 计算折扣率
        if (product.getOriginalPrice() != null && product.getCurrentPrice() != null
                && product.getOriginalPrice().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal discountRate = product.getCurrentPrice()
                    .divide(product.getOriginalPrice(), 2, java.math.RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("10"));
            vo.setDiscountRate(discountRate);
        }

        return vo;
    }

    private ProductWithSkusVO convertToProductWithSkusVO(Products product) {
        ProductWithSkusVO vo = new ProductWithSkusVO();
        vo.setId(product.getId());
        vo.setName(product.getName());
        vo.setDescription(product.getDescription());
        vo.setMerchantId(product.getMerchantId());

        // 获取商家名称
        if (product.getMerchantId() != null) {
            Merchants merchant = merchantsMapper.selectById(product.getMerchantId());
            if (merchant != null) {
                vo.setShopName(merchant.getShopName());
            }
        }

        // 获取商品图片
        List<Map<String, Object>> images = ImageJsonUtil.parseImages(product.getImages());
        vo.setImages(images);

        // 获取该商品的所有SKU
        List<ProductSkus> skus = skuService.getOnSaleSkusByProductId(product.getId());

        // 聚合规格和厂家选项
        java.util.Set<String> specSet = new java.util.HashSet<>();
        java.util.Set<String> manufacturerSet = new java.util.HashSet<>();
        java.util.Map<String, java.util.Map<String, ProductWithSkusVO.SkuDetail>> skuMatrix = new java.util.HashMap<>();
        BigDecimal minPrice = null;
        int totalStock = 0;
        Integer minRemainingDays = null; // 记录所有SKU中最短的剩余天数

        for (ProductSkus sku : skus) {
            specSet.add(sku.getSpec());
            manufacturerSet.add(sku.getManufacturer());

            ProductWithSkusVO.SkuDetail detail = new ProductWithSkusVO.SkuDetail();
            detail.setSkuId(sku.getId());
            detail.setPrice(sku.getCurrentPrice());
            detail.setStock(sku.getStock());
            detail.setOnSale(sku.getOnSale());
            detail.setSpecUnit(sku.getSpecUnit());
            detail.setManufacturer(sku.getManufacturer());
            detail.setFactoryManufacturer(sku.getFactoryManufacturer());
            detail.setProductionDate(sku.getProductionDate());

            // 设置过期日期和剩余天数（实际可销售日期 = 过期日期 - 当前日期 - 3天配送时间）
            detail.setExpiryDate(sku.getExpiryDate());
            if (sku.getExpiryDate() != null) {
                long days = java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.now(), sku.getExpiryDate());
                long sellableDays = Math.max(0, days - 3); // 减去3天配送时间
                detail.setRemainingDays((int) sellableDays);
                // 更新最短剩余天数
                if (minRemainingDays == null || sellableDays < minRemainingDays) {
                    minRemainingDays = (int) sellableDays;
                }
            }

            skuMatrix.computeIfAbsent(sku.getSpec(), k -> new java.util.HashMap<>())
                    .put(sku.getManufacturer(), detail);

            if (minPrice == null || sku.getCurrentPrice().compareTo(minPrice) < 0) {
                minPrice = sku.getCurrentPrice();
            }
            if (sku.getOnSale() != null && sku.getOnSale()) {
                totalStock += sku.getStock() != null ? sku.getStock() : 0;
            }
        }

        vo.setSpecOptions(new java.util.ArrayList<>(specSet));
        vo.setManufacturerOptions(new java.util.ArrayList<>(manufacturerSet));
        vo.setSkuMatrix(skuMatrix);
        vo.setCurrentPrice(minPrice);
        vo.setOriginalPrice(product.getOriginalPrice());
        vo.setTotalStock(totalStock);
        // 设置商品级别的剩余天数（所有SKU中最短的）
        vo.setRemainingDays(minRemainingDays);

        return vo;
    }

    /**
     * 过滤普通商品（无SKU）
     */
    private List<Products> filterNormalProducts(List<Products> products, String expiryFilter, String priceRange) {
        LocalDate now = LocalDate.now();
        java.util.List<Products> result = new java.util.ArrayList<>();
        for (Products p : products) {
            boolean expiryMatch = matchesExpiryFilter(p.getExpiryDate(), expiryFilter, now);
            boolean priceMatch = matchesPriceRangeFilter(p.getCurrentPrice(), priceRange);
            if (expiryMatch && priceMatch) {
                result.add(p);
            }
        }
        return result;
    }

    /**
     * 过滤有SKU的商品（从SKU表获取真实到期日和价格）
     */
    private List<Products> filterSkuProducts(List<Products> products, String expiryFilter, String priceRange) {
        LocalDate now = LocalDate.now();
        java.util.List<Products> result = new java.util.ArrayList<>();
        for (Products p : products) {
            List<ProductSkus> skus = skuService.getOnSaleSkusByProductId(p.getId());
            if (skus == null || skus.isEmpty()) continue;
            // 取所有SKU中的最小到期日和最低价
            java.util.Optional<LocalDate> minExpiry = skus.stream()
                .filter(s -> s.getExpiryDate() != null)
                .map(ProductSkus::getExpiryDate)
                .min(java.time.LocalDate::compareTo);
            java.util.Optional<java.math.BigDecimal> minPrice = skus.stream()
                .filter(s -> s.getCurrentPrice() != null)
                .map(ProductSkus::getCurrentPrice)
                .min(java.math.BigDecimal::compareTo);
            boolean expiryMatch = minExpiry.isPresent() && matchesExpiryFilter(minExpiry.get(), expiryFilter, now);
            boolean priceMatch = minPrice.isPresent() && matchesPriceRangeFilter(minPrice.get(), priceRange);
            if (expiryMatch && priceMatch) {
                result.add(p);
            }
        }
        return result;
    }

    private boolean matchesExpiryFilter(LocalDate expiryDate, String filter, LocalDate now) {
        if (filter == null || filter.isEmpty()) return true;
        if (expiryDate == null) return false;
        if ("urgent".equals(filter)) {
            return !expiryDate.isBefore(now) && !expiryDate.isAfter(now.plusDays(7));
        } else if ("1month".equals(filter)) {
            return expiryDate.isAfter(now.plusDays(7)) && !expiryDate.isAfter(now.plusDays(30));
        } else if ("1-3months".equals(filter)) {
            return expiryDate.isAfter(now.plusDays(30)) && !expiryDate.isAfter(now.plusDays(90));
        } else if ("expiring".equals(filter)) {
            return !expiryDate.isAfter(now.plusDays(30)) && !expiryDate.isBefore(now);
        }
        return true;
    }

    private boolean matchesPriceRangeFilter(java.math.BigDecimal price, String range) {
        if (range == null || range.isEmpty()) return true;
        if (price == null) return false;
        if ("low".equals(range)) {
            return price.compareTo(new java.math.BigDecimal("20")) < 0;
        } else if ("mid".equals(range)) {
            return price.compareTo(new java.math.BigDecimal("20")) >= 0 && price.compareTo(new java.math.BigDecimal("50")) < 0;
        } else if ("high".equals(range)) {
            return price.compareTo(new java.math.BigDecimal("50")) >= 0;
        }
        return true;
    }

    private void sortProducts(List<Products> products, String sortBy) {
        if ("expiry".equals(sortBy)) {
            products.sort((a, b) -> {
                LocalDate da = getMinExpiryForProduct(a);
                LocalDate db = getMinExpiryForProduct(b);
                if (da == null && db == null) return 0;
                if (da == null) return 1;
                if (db == null) return -1;
                return da.compareTo(db);
            });
        } else if ("price".equals(sortBy)) {
            products.sort((a, b) -> {
                java.math.BigDecimal pa = getMinPriceForProduct(a);
                java.math.BigDecimal pb = getMinPriceForProduct(b);
                if (pa == null && pb == null) return 0;
                if (pa == null) return 1;
                if (pb == null) return -1;
                return pa.compareTo(pb);
            });
        } else {
            products.sort((a, b) -> {
                if (a.getUpdatedAt() == null && b.getUpdatedAt() == null) return 0;
                if (a.getUpdatedAt() == null) return 1;
                if (b.getUpdatedAt() == null) return -1;
                return b.getUpdatedAt().compareTo(a.getUpdatedAt());
            });
        }
    }

    private LocalDate getMinExpiryForProduct(Products p) {
        if (!Boolean.TRUE.equals(p.getHasSkus())) {
            return p.getExpiryDate();
        }
        List<ProductSkus> skus = skuService.getOnSaleSkusByProductId(p.getId());
        if (skus == null || skus.isEmpty()) return null;
        return skus.stream().filter(s -> s.getExpiryDate() != null)
            .map(ProductSkus::getExpiryDate)
            .min(java.time.LocalDate::compareTo).orElse(null);
    }

    private java.math.BigDecimal getMinPriceForProduct(Products p) {
        if (!Boolean.TRUE.equals(p.getHasSkus())) {
            return p.getCurrentPrice();
        }
        List<ProductSkus> skus = skuService.getOnSaleSkusByProductId(p.getId());
        if (skus == null || skus.isEmpty()) return null;
        return skus.stream().filter(s -> s.getCurrentPrice() != null)
            .map(ProductSkus::getCurrentPrice)
            .min(java.math.BigDecimal::compareTo).orElse(null);
    }
}
