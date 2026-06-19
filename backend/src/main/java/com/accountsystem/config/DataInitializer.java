package com.accountsystem.config;

import com.accountsystem.entity.User;
import com.accountsystem.mapper.UserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {
    
    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);
    
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;
    
    public DataInitializer(UserMapper userMapper, PasswordEncoder passwordEncoder, JdbcTemplate jdbcTemplate) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
    }
    
    @Override
    public void run(String... args) {
        ensureBudgetTable();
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

    private void ensureBudgetTable() {
        try {
            jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS budgets (" +
                "  id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "  user_id BIGINT NOT NULL," +
                "  category_id BIGINT NOT NULL," +
                "  budget_month VARCHAR(7) NOT NULL," +
                "  amount_usd DECIMAL(18,2) NOT NULL," +
                "  created_at DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                "  UNIQUE KEY uk_user_category_month (user_id, category_id, budget_month)," +
                "  KEY idx_budgets_user_month (user_id, budget_month)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci"
            );
            logger.info("budgets表已就绪");
        } catch (Exception e) {
            logger.warn("初始化budgets表失败: {}", e.getMessage());
        }
    }
}
