package com.example.springaidemo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.springaidemo.entity.ChatMessage;

/** 消息表的数据访问接口，继承 BaseMapper*/
public interface MessageMapper extends BaseMapper<ChatMessage> {
}
