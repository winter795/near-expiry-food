# 临食购 (Linshigou) — 临期食品销售平台

Spring Boot 3 + Vue 3 + 微信小程序构建的临期食品在线销售平台，支持多规格多批次库存管理、基于过期日期的自动定价、实时在线客服咨询。

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端 | Spring Boot 3.2, MyBatis-Plus 3.5.5, JWT, WebSocket (STOMP) |
| 前端 (PC 管理端) | Vue 3, Vue Router 4, Pinia, Element Plus, Vite 5, ECharts |
| 前端 (顾客端) | 微信原生小程序, Vant Weapp |
| 数据库 | MySQL 8.0 |
| 构建工具 | Maven (后端), Vite (前端) |

## 功能

- **购物管理** — 临期食品浏览搜索、购物车、余额支付下单
- **订单管理** — 发货、确认收货、退货审核全流程
- **临期食品管理** — 多规格入库出库、上下架、基于过期日期的自动折扣定价
- **咨询管理** — 顾客-客服 WebSocket 实时聊天，支持文字/图片/食品卡片消息
- **用户管理** — 商家入驻审核、店铺信息管理、客服管理、个人信息维护
- **系统管理** — 公告/轮播图管理、数据统计、系统日志
- **4 角色权限** — 顾客 (小程序) / 商家 / 客服 / 管理员 (PC 端)

## 快速开始

### 1. 数据库

安装 MySQL 8.0，创建数据库并导入数据：

```sql
CREATE DATABASE fooddatabase CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

后端首次启动时，`DatabaseInitializer` 会自动创建所有数据表。

> 或者从现有数据库导出：`mysqldump -u root -p fooddatabase > fooddatabase.sql`

### 2. 后端

```bash
cd backend
mvn spring-boot:run
```

后端运行在 `http://localhost:8080`，API 文档见详细设计说明书。

### 3. PC 管理端前端

```bash
cd frontend
npm install
npm run dev
```

访问 `http://localhost:3002` 登录。

### 4. 微信小程序端

1. 安装并打开**微信开发者工具**
2. 导入 `miniprogram` 目录，填写 AppID
3. 如需修改 API 地址，编辑 `miniprogram/config.js`

### 5. 登录账号

| 角色 | 用户名 | 密码 |
|------|--------|------|
| 管理员 | admin | admin123 |
| 商家 | 自行注册 | 管理员审核后启用 |
| 客服 | 自行注册 | 商家审核后启用 |
| 顾客 | 小程序注册 | 自动开通 |

## 项目结构

```
near-expiry food/
├── backend/
│   └── src/main/java/com/food/expiring/
│       ├── config/          # Spring Security, JWT, WebSocket 配置
│       ├── controller/      # RESTful API 控制器
│       ├── dto/             # 数据传输对象
│       ├── entity/          # MyBatis-Plus 实体类
│       ├── mapper/          # MyBatis Mapper 接口
│       ├── schedule/        # 定时任务 (定价更新)
│       └── service/         # 业务逻辑层
├── frontend/
│   └── src/
│       ├── router/          # Vue Router 路由配置
│       ├── stores/          # Pinia 状态管理
│       ├── utils/           # Axios 请求封装
│       └── views/           # 页面组件
│           ├── admin/       # 管理员端
│           ├── merchant/    # 商家端
│           └── cs/          # 客服端
└── miniprogram/
    └── pages/               # 微信小程序页面
        ├── index/           # 首页
        ├── detail/          # 食品详情
        ├── cart/            # 购物车
        ├── orders/          # 订单
        ├── customer_chat/   # 客服聊天
        └── mine/            # 个人中心
```

## 配置说明

后端配置文件 `application.yml` 包含敏感信息，请勿提交到公开仓库：

| 配置项 | 说明 |
|--------|------|
| `spring.datasource.password` | MySQL 密码 |
| `jwt.secret` | JWT 签名密钥 |
| `jwt.expiration` | Token 有效期 |


