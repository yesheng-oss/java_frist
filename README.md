# mall-flash-promotion

## 项目简介

`mall-flash-promotion` 是一个基于 Spring Boot 的电商商城后端项目，围绕促销与秒杀场景进行了完整实现，包含后台管理、前台商城、商品搜索、订单中心和权限认证等核心模块。

项目主要覆盖以下业务能力：

- 商品管理：支持商品、分类、品牌、库存等基础数据管理
- 商城首页：支持广告位、新品推荐、热门商品、专题内容等展示能力
- 商品搜索：基于 Elasticsearch 实现商品检索、筛选和相关推荐
- 购物车与下单：支持购物车结算、订单创建、优惠券抵扣、积分抵扣等流程
- 秒杀促销：支持秒杀活动、秒杀场次、秒杀商品管理与前台秒杀下单
- 订单处理：支持订单支付、超时取消、状态流转等核心交易流程
- 权限认证：基于 Spring Security 和 JWT 实现后台及前台接口认证授权

项目整体采用分层模块化设计，适合作为电商系统、促销系统、秒杀系统的学习和二次开发基础工程。

## 项目结构

```text
mall-flash-promotion
├── mall-common    -- 公共工具类与通用代码
├── mall-mbg       -- MyBatis Generator 生成代码
├── mall-security  -- Spring Security 公共安全模块
├── mall-admin     -- 后台管理系统接口
├── mall-search    -- 商品搜索服务
├── mall-portal    -- 前台商城系统接口
├── mall-demo      -- 示例与测试代码
└── document       -- 数据库、部署、架构、接口调试等文档
```

## 技术栈

- 后端框架：Spring Boot
- 数据访问：MyBatis
- 数据库：MySQL
- 缓存：Redis
- 消息队列：RabbitMQ
- 搜索引擎：Elasticsearch
- 安全认证：Spring Security、JWT
- 对象存储：OSS、MinIO
- 文档工具：SpringDoc
- 容器部署：Docker、Docker Compose

## 快速上手

### 1. 准备环境

建议提前安装以下基础环境：

- JDK 17
- MySQL 5.7
- Redis 7.0

如果你需要完整体验搜索、消息队列与文件存储相关功能，可以继续准备：

- RabbitMQ 3.10.5
- Elasticsearch 7.17.3
- MongoDB 5.0
- MinIO

### 2. 初始化数据库

执行项目提供的 SQL 脚本，初始化商城基础数据：

```text
document/sql/mall.sql
```

初始化完成后，确认 MySQL 中已经生成商城相关表结构和测试数据。

### 3. 修改配置文件

根据本地环境修改各模块中的配置文件，重点确认以下内容：

- MySQL 连接地址、用户名、密码
- Redis 连接地址和端口
- RabbitMQ 连接配置
- Elasticsearch 连接配置
- JWT 密钥与过期时间
- OSS 或 MinIO 配置

常用配置文件位置：

```text
mall-admin/src/main/resources/application.yml
mall-admin/src/main/resources/application-dev.yml
mall-portal/src/main/resources/application.yml
mall-search/src/main/resources/application.yml
```

### 4. 启动顺序

建议按下面顺序启动依赖和服务：

1. 启动 MySQL
2. 启动 Redis
3. 启动 RabbitMQ
4. 启动 Elasticsearch
5. 启动 `mall-admin`
6. 启动 `mall-portal`
7. 启动 `mall-search`

如果你只是想先跑通后台基础功能，可以最小化启动：

1. MySQL
2. Redis
3. `mall-admin`

### 5. 启动项目模块

项目是 Maven 多模块工程，可以分别运行以下启动类：

```text
mall-admin/src/main/java/com/macro/mall/MallAdminApplication.java
mall-portal/src/main/java/com/macro/mall/portal/MallPortalApplication.java
mall-search/src/main/java/com/macro/mall/search/MallSearchApplication.java
```

在 IDEA 中直接运行对应 `Application` 类即可。

### 6. 接口调试

项目中已经提供 Postman 集合，可直接导入使用：

```text
document/postman/mall-admin.postman_collection.json
document/postman/mall-portal.postman_collection.json
```

导入后可优先验证以下能力是否正常：

- 后台登录
- 商品列表查询
- 首页内容查询
- 商品搜索
- 购物车与订单接口
- 秒杀活动接口

## 运行建议

### 后台管理优先体验

如果你是第一次接触这个项目，建议先从 `mall-admin` 模块开始：

- 依赖最少
- 业务覆盖全面
- 更容易验证数据库、Redis、权限配置是否正确

### 秒杀功能体验说明

如果你要测试秒杀链路，除了启动 `mall-portal` 外，还需要保证：

- Redis 正常运行
- RabbitMQ 正常运行
- 秒杀活动、场次、商品数据已经准备完成

秒杀链路依赖 Redis 缓存库存状态、RabbitMQ 异步下单以及订单超时关闭机制，相关依赖缺失时可能无法完整验证。

### 搜索功能体验说明

如果你要测试搜索模块，需要先：

- 启动 Elasticsearch
- 启动 `mall-search`
- 将商品数据导入搜索索引

否则商品搜索、筛选和推荐能力无法正常使用。

## 补充说明

- `document` 目录中包含数据库脚本、Docker 部署文件、接口调试集合和部分架构资料
- 如果只是用于学习业务代码，优先阅读 `mall-admin`、`mall-portal`、`mall-search` 三个模块
- 如果只是想快速跑通，不建议第一次就同时启用全部中间件和全部模块
