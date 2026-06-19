package com.accountsystem.config;

import com.accountsystem.entity.User;
import com.accountsystem.mapper.UserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {
    
    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);
    
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    
    public DataInitializer(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }
    
    @Override
    public void run(String... args) {
        logger.info("开始检查并初始化用户密码...");
        
        // 确保admin用户密码正确
        User admin = userMapper.selectOne(
            new LambdaQueryWrapper<User>().eq(User::getUsername, "admin")
        );
        
        if (admin != null) {
            // 检查密码是否匹配
            if (!passwordEncoder.matches("123456", admin.getPassword())) {
                logger.info("修复admin用户密码...");
                admin.setPassword(passwordEncoder.encode("123456"));
                userMapper.updateById(admin);
                logger.info("admin用户密码已修复");
            } else {
                logger.info("admin用户密码正确");
            }
        }
        
        // 同样处理其他测试用户
        User user1 = userMapper.selectOne(
            new LambdaQueryWrapper<User>().eq(User::getUsername, "user1")
        );
        if (user1 != null && !passwordEncoder.matches("123456", user1.getPassword())) {
            user1.setPassword(passwordEncoder.encode("123456"));
            userMapper.updateById(user1);
            logger.info("user1用户密码已修复");
        }
        
        User user2 = userMapper.selectOne(
            new LambdaQueryWrapper<User>().eq(User::getUsername, "user2")
        );
        if (user2 != null && !passwordEncoder.matches("123456", user2.getPassword())) {
            user2.setPassword(passwordEncoder.encode("123456"));
            userMapper.updateById(user2);
            logger.info("user2用户密码已修复");
        }
        
        logger.info("用户密码初始化完成");
    }
}
