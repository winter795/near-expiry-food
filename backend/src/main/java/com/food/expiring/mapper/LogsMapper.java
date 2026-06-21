package com.food.expiring.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.food.expiring.entity.LogEntry;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LogsMapper extends BaseMapper<LogEntry> {
}
