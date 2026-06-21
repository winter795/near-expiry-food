package com.food.expiring.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.food.expiring.entity.ChatMessages;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ChatMessagesMapper extends BaseMapper<ChatMessages> {
}
