package com.food.expiring.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.food.expiring.entity.ChatSessions;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ChatSessionsMapper extends BaseMapper<ChatSessions> {
}
