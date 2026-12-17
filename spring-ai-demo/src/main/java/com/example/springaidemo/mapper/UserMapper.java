package com.example.springaidemo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.springaidemo.entity.User;

/**
 * 用户表数据访问接口。
 * 只按用户名查一条，用 MyBatis-Plus 的 LambdaQueryWrapper 避免手写 SQL。
 */
public interface UserMapper extends BaseMapper<User> {
}
