package com.food.expiring.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.food.expiring.dto.Result;
import com.food.expiring.entity.UserAddresses;
import com.food.expiring.mapper.UserAddressesMapper;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/addresses")
public class AddressController {

    private final UserAddressesMapper addressMapper;

    public AddressController(UserAddressesMapper addressMapper) {
        this.addressMapper = addressMapper;
    }

    @GetMapping
    public Result<List<UserAddresses>> list(Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        List<UserAddresses> addresses = addressMapper.selectList(
                new QueryWrapper<UserAddresses>().eq("user_id", userId).orderByDesc("is_default")
        );
        return Result.success(addresses);
    }

    // 获取默认地址
    @GetMapping("/default")
    public Result<UserAddresses> getDefault(Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        // 先查询默认地址
        UserAddresses defaultAddress = addressMapper.selectOne(
                new QueryWrapper<UserAddresses>()
                        .eq("user_id", userId)
                        .eq("is_default", 1)
        );

        // 如果没有默认地址，查询第一个地址
        if (defaultAddress == null) {
            List<UserAddresses> addresses = addressMapper.selectList(
                    new QueryWrapper<UserAddresses>().eq("user_id", userId).orderByDesc("created_at").last("LIMIT 1")
            );
            if (!addresses.isEmpty()) {
                defaultAddress = addresses.get(0);
            }
        }

        // 不再构建完整地址字符串，让前端自行拼接显示
        // 原来的逻辑会把完整地址覆盖到 address 字段，导致前端拼接时重复

        return Result.success(defaultAddress);
    }

    @PostMapping
    public Result<Void> add(@RequestBody Map<String, Object> params, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        // 转换前端字段名到数据库字段名
        UserAddresses address = new UserAddresses();
        address.setUserId(userId);
        address.setReceiverName((String) params.get("receiverName"));
        address.setPhone((String) params.get("phone"));
        address.setProvince((String) params.get("province"));
        address.setCity((String) params.get("city"));
        address.setDistrict((String) params.get("district"));
        address.setAddress((String) params.get("address"));

        // 处理 isDefault (前端是 boolean，后端是 Integer)
        Object isDefaultObj = params.get("isDefault");
        if (isDefaultObj != null) {
            if (isDefaultObj instanceof Boolean) {
                address.setIsDefault(((Boolean) isDefaultObj) ? 1 : 0);
            } else if (isDefaultObj instanceof Number) {
                address.setIsDefault(((Number) isDefaultObj).intValue());
            }
        }

        // 如果设为默认地址，先取消其他默认
        if (address.getIsDefault() != null && address.getIsDefault() == 1) {
            addressMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<UserAddresses>()
                    .eq("user_id", userId).set("is_default", 0));
        }
        addressMapper.insert(address);
        return Result.success();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody UserAddresses address, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        UserAddresses existing = addressMapper.selectById(id);
        if (existing == null || !existing.getUserId().equals(userId)) {
            return Result.error("地址不存在");
        }

        // 如果设为默认地址，先取消其他默认
        if (address.getIsDefault() != null && address.getIsDefault() == 1) {
            addressMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<UserAddresses>()
                    .eq("user_id", userId).set("is_default", 0));
        }

        address.setId(id);
        address.setUserId(userId);
        addressMapper.updateById(address);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        UserAddresses existing = addressMapper.selectById(id);
        if (existing == null || !existing.getUserId().equals(userId)) {
            return Result.error("地址不存在");
        }

        addressMapper.deleteById(id);
        return Result.success();
    }

    @PutMapping("/{id}/default")
    public Result<Void> setDefault(@PathVariable Long id, Authentication auth) {
        if (auth == null || auth.getPrincipal() == null) {
            return Result.error("用户未登录");
        }
        Long userId = (Long) auth.getPrincipal();

        // 取消其他默认
        addressMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<UserAddresses>()
                .eq("user_id", userId).set("is_default", 0));
        // 设置当前为默认
        addressMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<UserAddresses>()
                .eq("id", id).eq("user_id", userId).set("is_default", 1));

        return Result.success();
    }
}
