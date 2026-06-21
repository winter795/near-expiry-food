package com.food.expiring.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.food.expiring.dto.Result;
import com.food.expiring.entity.CsApplications;
import com.food.expiring.entity.Merchants;
import com.food.expiring.mapper.CsApplicationsMapper;
import com.food.expiring.mapper.MerchantsMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 公开商家接口 - 无需认证
 */
@RestController
@RequestMapping("/api/merchants")
public class PublicMerchantController {

    private final MerchantsMapper merchantsMapper;
    private final CsApplicationsMapper csApplicationsMapper;

    public PublicMerchantController(MerchantsMapper merchantsMapper, CsApplicationsMapper csApplicationsMapper) {
        this.merchantsMapper = merchantsMapper;
        this.csApplicationsMapper = csApplicationsMapper;
    }

    // 获取单个商家详情
    @GetMapping("/{id}")
    public Result<Merchants> getMerchantById(@PathVariable Long id) {
        Merchants merchant = merchantsMapper.selectById(id);
        if (merchant == null) {
            return Result.error("商家不存在");
        }
        return Result.success(merchant);
    }

    // 获取已认证商家列表（排除已有绑定客服的商家）
    @GetMapping("/list")
    public Result<List<Merchants>> listApprovedMerchants() {
        // 查询所有已绑定客服的商家（管理员和商家都审批通过的）
        QueryWrapper<CsApplications> csWrapper = new QueryWrapper<>();
        csWrapper.eq("approval_status", "approved");
        csWrapper.eq("merchant_approved", "approved");
        List<CsApplications> boundApplications = csApplicationsMapper.selectList(csWrapper);
        List<Long> boundMerchantIds = boundApplications.stream()
                .map(CsApplications::getMerchantId)
                .filter(id -> id != null)
                .collect(Collectors.toList());

        // 查询商家列表，排除已有绑定客服的商家
        QueryWrapper<Merchants> wrapper = new QueryWrapper<>();
        wrapper.eq("approval_status", "approved");
        wrapper.eq("status", "active");
        if (!boundMerchantIds.isEmpty()) {
            wrapper.notIn("id", boundMerchantIds);
        }
        wrapper.orderByDesc("created_at");
        List<Merchants> merchants = merchantsMapper.selectList(wrapper);
        return Result.success(merchants);
    }
}
