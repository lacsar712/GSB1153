package com.accountsystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.accountsystem.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
