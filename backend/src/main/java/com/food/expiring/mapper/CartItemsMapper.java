package com.food.expiring.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.food.expiring.entity.CartItems;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CartItemsMapper extends BaseMapper<CartItems> {
}
