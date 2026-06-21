package com.food.expiring.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.food.expiring.entity.Orders;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrdersMapper extends BaseMapper<Orders> {
}
