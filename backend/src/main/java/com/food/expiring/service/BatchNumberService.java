package com.food.expiring.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.food.expiring.entity.ProductSkus;
import com.food.expiring.mapper.ProductSkusMapper;
import com.food.expiring.mapper.ProductsMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 批次号服务
 * 自动生成和管理商品批次号
 * 格式：{产品名简称}-{YYMMDD}-{3位流水号}
 * 例如：DMQQ-240410-001
 */
@Service
public class BatchNumberService {

    private final ProductSkusMapper productSkusMapper;
    private final ProductsMapper productsMapper;

    public BatchNumberService(ProductSkusMapper productSkusMapper, ProductsMapper productsMapper) {
        this.productSkusMapper = productSkusMapper;
        this.productsMapper = productsMapper;
    }

    /**
     * 生成批次号
     * 格式：{产品名简称}-{YYMMDD}-{3位流水号}
     *
     * @param productName 产品名称
     * @param spec 规格
     * @param manufacturer 厂家
     * @param manufactureDate 生产日期
     * @param merchantId 商家ID
     * @return 生成的批次号
     */
    public String generateBatchNumber(String productName, String spec, String manufacturer,
                                       LocalDate manufactureDate, Long merchantId) {
        // 1. 生成产品简称前缀（取产品名前3个字符或规格+厂家缩写）
        String prefix = buildPrefix(productName, spec, manufacturer);

        // 2. 格式化生产日期为 YYMMDD
        String dateStr = manufactureDate.format(DateTimeFormatter.ofPattern("yyMMdd"));

        // 3. 查询同一前缀在同一生产日期下已存在的批次数量
        int existingCount = countExistingBatches(prefix, manufactureDate, merchantId);

        // 4. 流水号 = 数量 + 1，补齐3位
        int sequenceNumber = existingCount + 1;
        String sequenceStr = String.format("%03d", sequenceNumber);

        // 5. 拼接生成最终批次号
        return prefix + "-" + dateStr + "-" + sequenceStr;
    }

    /**
     * 根据产品信息生成前缀
     */
    private String buildPrefix(String productName, String spec, String manufacturer) {
        StringBuilder sb = new StringBuilder();
        // 取产品名前几个字符的拼音首字母或直接取前几个字符
        if (productName != null && !productName.isEmpty()) {
            String cleanName = productName.replaceAll("[^a-zA-Z0-9\\u4e00-\\u9fa5]", "");
            if (cleanName.length() >= 3) {
                sb.append(cleanName.substring(0, 3).toUpperCase());
            } else {
                sb.append(cleanName.toUpperCase());
            }
        }
        // 添加规格中的数字（如果有）
        if (spec != null && !spec.isEmpty()) {
            String specNumbers = spec.replaceAll("[^0-9]", "");
            if (specNumbers.length() > 0) {
                sb.append(specNumbers);
            }
        }
        // 如果前缀太短，用商家ID补足
        if (sb.length() < 3) {
            sb.append("BAT");
        }
        return sb.toString();
    }

    /**
     * 查询同一前缀在同一生产日期下已存在的批次数量
     */
    private int countExistingBatches(String prefix, LocalDate manufactureDate, Long merchantId) {
        QueryWrapper<ProductSkus> wrapper = new QueryWrapper<>();
        wrapper.eq("merchant_id", merchantId);
        wrapper.like("batch_number", prefix + "-%");
        wrapper.eq("production_date", manufactureDate);
        wrapper.isNotNull("batch_number");
        wrapper.ne("batch_number", "");

        return productSkusMapper.selectCount(wrapper).intValue();
    }

    /**
     * 验证批次号是否唯一
     */
    public boolean isBatchNumberUnique(String batchNumber, Long merchantId) {
        QueryWrapper<ProductSkus> wrapper = new QueryWrapper<>();
        wrapper.eq("batch_number", batchNumber);
        wrapper.eq("merchant_id", merchantId);
        Long count = productSkusMapper.selectCount(wrapper);
        return count == 0;
    }
}