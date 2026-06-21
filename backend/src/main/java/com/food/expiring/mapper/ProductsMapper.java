package com.food.expiring.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.food.expiring.entity.Products;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ProductsMapper extends BaseMapper<Products> {
}
