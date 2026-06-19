# 多账户收支管理系统

一个功能完善的多账户收支管理系统，支持多账户管理、收支记录、统计分析、汇率转换等功能。

## 技术栈

### 前端
- **Vue 3** + **Vite** - 现代化的前端框架和构建工具
- **Element Plus** - Vue 3 UI组件库
- **Pinia** - Vue状态管理
- **ECharts** - 图表可视化库
- **Axios** - HTTP客户端

### 后端
- **Spring Boot 3** + **JDK 21** - Java后端框架
- **MyBatis Plus** - ORM框架
- **Spring Security** + **JWT** - 安全认证
- **MySQL 8.0** - 数据库

### 部署
- **Docker** + **Docker Compose** - 容器化部署
- **Nginx** - 前端静态资源服务和反向代理

## 功能特性

- 🔐 **用户认证** - 注册、登录、JWT令牌认证
- 📁 **账户分类** - 自定义账户分类管理
- 💳 **多账户管理** - 支持多币种账户
- 💰 **收支记录** - 记录收入和支出
- 💱 **汇率转换** - 实时汇率，收入自动转换为美元
- 📊 **统计分析** - 多维度统计图表
- 👤 **个人中心** - 资料编辑和密码修改
- 🏥 **健康检查** - 生产级部署，服务按依赖顺序启动

## 快速开始

### 前置要求

- Docker 20.10+
- Docker Compose 2.0+

### 一键部署

```bash
# 进入项目根目录

# 启动所有服务
docker compose up -d

# 查看日志
docker compose logs -f
```

### 访问地址

| 服务 | 地址 |
|------|------|
| 前端 | http://localhost:3000 |
| 后端API | http://localhost:8000 |
| MySQL | localhost:3306 |

### 测试账号

| 用户名 | 密码 | 角色 |
|--------|------|------|
| admin | 123456 | 管理员 |
| user1 | 123456 | 普通用户 |
| user2 | 123456 | 普通用户 |

## 项目结构

```
账户系统1153/
├── docker-compose.yml      # Docker编排配置
├── init.sql               # 数据库初始化脚本
├── README.md              # 项目说明文档
├── backend/               # 后端Spring Boot项目
│   ├── Dockerfile
│   ├── pom.xml
│   ├── settings.xml
│   └── src/
│       └── main/
│           ├── java/com/accountsystem/
│           │   ├── AccountSystemApplication.java
│           │   ├── common/          # 通用类
│           │   ├── config/          # 配置类
│           │   ├── controller/      # 控制器
│           │   ├── dto/             # 数据传输对象
│           │   ├── entity/          # 实体类
│           │   ├── exception/       # 异常处理
│           │   ├── mapper/          # MyBatis映射器
│           │   ├── security/        # 安全认证
│           │   └── service/         # 服务层
│           └── resources/
│               └── application.yml
└── frontend/              # 前端Vue项目
    ├── Dockerfile
    ├── nginx.conf
    ├── package.json
    ├── vite.config.js
    └── src/
        ├── api/               # API接口
        ├── layouts/           # 布局组件
        ├── router/            # 路由配置
        ├── stores/            # Pinia状态管理
        ├── styles/            # 全局样式
        ├── utils/             # 工具函数
        └── views/             # 页面组件
```

## API接口

### 认证接口
- `POST /api/auth/login` - 用户登录
- `POST /api/auth/register` - 用户注册
- `GET /api/auth/info` - 获取用户信息
- `PUT /api/auth/profile` - 更新用户资料
- `PUT /api/auth/password` - 修改密码

### 账户分类接口
- `GET /api/categories` - 获取分类列表
- `POST /api/categories` - 创建分类
- `PUT /api/categories/:id` - 更新分类
- `DELETE /api/categories/:id` - 删除分类

### 账户接口
- `GET /api/accounts` - 获取账户列表
- `POST /api/accounts` - 创建账户
- `PUT /api/accounts/:id` - 更新账户
- `DELETE /api/accounts/:id` - 删除账户

### 交易接口
- `GET /api/transactions` - 获取交易列表
- `POST /api/transactions` - 创建交易
- `PUT /api/transactions/:id` - 更新交易
- `DELETE /api/transactions/:id` - 删除交易

### 统计接口
- `GET /api/statistics/overview` - 获取概览统计
- `GET /api/statistics/by-category` - 按分类统计
- `GET /api/statistics/monthly` - 月度统计
- `GET /api/statistics/by-date-range` - 日期范围统计

### 汇率接口
- `GET /api/exchange/rate` - 获取汇率
- `GET /api/exchange/convert` - 货币转换

## 开发指南

### 本地开发

```bash
# 后端开发
cd backend
./mvnw spring-boot:run

# 前端开发
cd frontend
npm install
npm run dev
```

### 环境变量

后端环境变量配置在 `docker-compose.yml` 中：

| 变量 | 说明 | 默认值 |
|------|------|--------|
| DB_HOST | 数据库主机 | db |
| DB_PORT | 数据库端口 | 3306 |
| DB_NAME | 数据库名 | account_system |
| DB_USERNAME | 数据库用户 | root |
| DB_PASSWORD | 数据库密码 | root |
| JWT_SECRET | JWT密钥 | account-system-secret-key-... |
| JWT_EXPIRATION | JWT过期时间(ms) | 86400000 |

## 常见问题

### 数据库连接失败
确保MySQL容器已启动并健康：
```bash
docker compose ps
docker compose logs db
```

### 前端显示空白
检查后端服务是否正常：
```bash
curl http://localhost:8000/api/auth/login
```

### 重置数据
```bash
docker compose down -v
docker compose up -d
```

## 许可证

MIT License
