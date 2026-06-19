-- 设置字符集
SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

-- 创建数据库
CREATE DATABASE IF NOT EXISTS account_system CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE account_system;

-- 用户表
CREATE TABLE IF NOT EXISTS users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(255) NOT NULL COMMENT '密码',
    nickname VARCHAR(50) COMMENT '昵称',
    email VARCHAR(100) COMMENT '邮箱',
    phone VARCHAR(20) COMMENT '手机号',
    avatar VARCHAR(255) COMMENT '头像',
    role INT DEFAULT 0 COMMENT '角色: 0-普通用户, 1-管理员',
    status INT DEFAULT 1 COMMENT '状态: 0-禁用, 1-启用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 账户分类表
CREATE TABLE IF NOT EXISTS account_categories (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    name VARCHAR(50) NOT NULL COMMENT '分类名称',
    icon VARCHAR(50) COMMENT '图标',
    color VARCHAR(20) COMMENT '颜色',
    description VARCHAR(200) COMMENT '描述',
    sort_order INT DEFAULT 0 COMMENT '排序',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 账户表
CREATE TABLE IF NOT EXISTS accounts (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    category_id BIGINT COMMENT '分类ID',
    name VARCHAR(100) NOT NULL COMMENT '账户名称',
    currency VARCHAR(10) DEFAULT 'CNY' COMMENT '币种',
    balance DECIMAL(18,2) DEFAULT 0 COMMENT '余额',
    description VARCHAR(200) COMMENT '描述',
    status INT DEFAULT 1 COMMENT '状态: 0-禁用, 1-启用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (category_id) REFERENCES account_categories(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 交易记录表
CREATE TABLE IF NOT EXISTS transactions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    account_id BIGINT NOT NULL COMMENT '账户ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    type INT NOT NULL COMMENT '类型: 1-收入, 2-支出',
    amount DECIMAL(18,2) NOT NULL COMMENT '金额',
    amount_usd DECIMAL(18,2) COMMENT '美元金额',
    exchange_rate DECIMAL(18,6) COMMENT '汇率',
    currency VARCHAR(10) DEFAULT 'CNY' COMMENT '币种',
    description VARCHAR(200) COMMENT '描述',
    category VARCHAR(50) COMMENT '交易分类',
    transaction_date DATE NOT NULL COMMENT '交易日期',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (account_id) REFERENCES accounts(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 月度预算表
CREATE TABLE IF NOT EXISTS budgets (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    category VARCHAR(50) NOT NULL COMMENT '交易分类',
    budget_limit DECIMAL(18,2) NOT NULL COMMENT '预算上限(美元)',
    budget_year INT NOT NULL COMMENT '预算年份',
    budget_month INT NOT NULL COMMENT '预算月份',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE KEY uk_user_category_month (user_id, category, budget_year, budget_month)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 创建索引
CREATE INDEX idx_accounts_user ON accounts(user_id);
CREATE INDEX idx_accounts_category ON accounts(category_id);
CREATE INDEX idx_transactions_account ON transactions(account_id);
CREATE INDEX idx_transactions_user ON transactions(user_id);
CREATE INDEX idx_transactions_date ON transactions(transaction_date);
CREATE INDEX idx_transactions_type ON transactions(type);
CREATE INDEX idx_budgets_user ON budgets(user_id);
CREATE INDEX idx_budgets_category ON budgets(category);
CREATE INDEX idx_budgets_year_month ON budgets(budget_year, budget_month);

-- 插入管理员用户 (密码: 123456，BCrypt加密)
INSERT INTO users (username, password, nickname, email, role, status) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6XN4K', '系统管理员', 'admin@example.com', 1, 1);

-- 插入测试用户
INSERT INTO users (username, password, nickname, email, role, status) VALUES
('user1', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6XN4K', '张三', 'zhangsan@example.com', 0, 1),
('user2', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6XN4K', '李四', 'lisi@example.com', 0, 1);

-- 为admin用户创建默认账户分类
INSERT INTO account_categories (user_id, name, icon, color, description, sort_order) VALUES
(1, '现金账户', 'Wallet', '#409EFF', '现金类账户', 1),
(1, '银行账户', 'CreditCard', '#67C23A', '银行储蓄卡、信用卡等', 2),
(1, '投资账户', 'TrendCharts', '#E6A23C', '股票、基金等投资账户', 3),
(1, '电子钱包', 'Cellphone', '#F56C6C', '支付宝、微信等电子账户', 4);

-- 为admin用户创建示例账户
INSERT INTO accounts (user_id, category_id, name, currency, balance, description, status) VALUES
(1, 1, '日常现金', 'CNY', 5000.00, '日常现金支出', 1),
(1, 2, '工商银行储蓄卡', 'CNY', 50000.00, '工资卡', 1),
(1, 2, '招商银行信用卡', 'CNY', -2000.00, '信用卡', 1),
(1, 3, '股票账户', 'CNY', 100000.00, '证券投资', 1),
(1, 4, '支付宝', 'CNY', 3500.00, '支付宝余额', 1),
(1, 4, '微信钱包', 'CNY', 1200.00, '微信零钱', 1);

-- 为admin用户创建示例交易记录
INSERT INTO transactions (account_id, user_id, type, amount, amount_usd, exchange_rate, currency, description, category, transaction_date) VALUES
-- 收入记录
(2, 1, 1, 15000.00, 2083.33, 7.20, 'CNY', '1月工资', '工资收入', '2026-01-05'),
(2, 1, 1, 5000.00, 694.44, 7.20, 'CNY', '年终奖金', '奖金收入', '2026-01-15'),
(4, 1, 1, 2000.00, 277.78, 7.20, 'CNY', '股票分红', '投资收益', '2026-01-20'),
(5, 1, 1, 500.00, 69.44, 7.20, 'CNY', '余额宝收益', '理财收益', '2026-01-25'),
(2, 1, 1, 15000.00, 2083.33, 7.20, 'CNY', '2月工资', '工资收入', '2026-02-05'),

-- 支出记录
(1, 1, 2, 200.00, NULL, NULL, 'CNY', '午餐', '餐饮', '2026-01-06'),
(1, 1, 2, 150.00, NULL, NULL, 'CNY', '晚餐聚会', '餐饮', '2026-01-08'),
(5, 1, 2, 1500.00, NULL, NULL, 'CNY', '网购衣服', '购物', '2026-01-10'),
(3, 1, 2, 800.00, NULL, NULL, 'CNY', '信用卡还款消费', '还款', '2026-01-12'),
(6, 1, 2, 300.00, NULL, NULL, 'CNY', '话费充值', '通讯', '2026-01-15'),
(2, 1, 2, 3000.00, NULL, NULL, 'CNY', '房租', '住房', '2026-01-01'),
(2, 1, 2, 500.00, NULL, NULL, 'CNY', '水电费', '住房', '2026-01-05'),
(1, 1, 2, 100.00, NULL, NULL, 'CNY', '地铁充值', '交通', '2026-01-18'),
(5, 1, 2, 200.00, NULL, NULL, 'CNY', '电影票', '娱乐', '2026-01-20'),
(2, 1, 2, 3000.00, NULL, NULL, 'CNY', '2月房租', '住房', '2026-02-01');

-- 为user1创建分类和账户
INSERT INTO account_categories (user_id, name, icon, color, description, sort_order) VALUES
(2, '银行卡', 'CreditCard', '#409EFF', '银行账户', 1),
(2, '电子钱包', 'Cellphone', '#67C23A', '电子支付', 2);

INSERT INTO accounts (user_id, category_id, name, currency, balance, description, status) VALUES
(2, 5, '建设银行', 'CNY', 20000.00, '工资卡', 1),
(2, 6, '支付宝', 'CNY', 1500.00, '日常消费', 1);
