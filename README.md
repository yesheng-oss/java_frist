# 企业级电商后端系统

这是一个面向商品管理、订单处理、会员体系和营销活动的电商后端系统，提供后台管理、前台商城、搜索服务和订单能力，适合本地开发、接口演示和项目展示。

项目整体采用 Java 后端分层架构，围绕商品、订单、库存、用户、优惠和促销场景进行组织，并提供完整的接口文档、数据库持久化能力和消息驱动的业务处理流程。

## 项目特性

- 商品、品牌、分类、SKU、库存等核心电商能力
- 会员、收货地址、购物车、优惠券、订单等前台业务能力
- 后台管理接口，支持商品、订单、营销内容和权限管理
- 订单延迟关闭、库存锁定与释放、异步消息处理
- 促销活动与限时活动能力，支持活动商品展示与业务扩展
- API 文档开箱即用，方便本地调试和演示

## 技术栈

| 模块 | 技术 |
| --- | --- |
| 后端框架 | Spring Boot |
| 安全认证 | Spring Security + JWT |
| 持久层 | MyBatis |
| 数据库 | MySQL |
| 缓存 | Redis |
| 消息队列 | RabbitMQ |
| 搜索 | Elasticsearch |
| 文档 | SpringDoc / Swagger |
| 构建工具 | Maven |

## 模块说明

- `mall-admin`：后台管理服务
- `mall-portal`：前台商城服务
- `mall-search`：搜索服务
- `mall-common`：公共模块
- `mall-security`：安全模块
- `mall-mbg`：MyBatis Generator 生成代码模块

## 运行环境

- JDK 17
- Maven
- MySQL 8+
- Redis
- RabbitMQ
- Elasticsearch

## 本地启动

### 1. 克隆项目

```bash
git clone <your-repository-url>
cd mall
```

### 2. 准备基础依赖

请先确保本机或开发环境中已经启动：

- MySQL
- Redis
- RabbitMQ
- Elasticsearch

根据本地环境修改各模块中的配置文件，例如：

- `application.yml`
- `application-dev.yml`
- `application-prod.yml`

### 3. 编译项目

```bash
mvn clean install
```

### 4. 启动服务

可按需分别启动：

- 后台服务：`mall-admin`
- 前台服务：`mall-portal`
- 搜索服务：`mall-search`

例如启动前台服务：

```bash
mvn -pl mall-portal spring-boot:run
```

## 接口文档

服务启动后可通过浏览器访问 Swagger 文档页面，具体地址以对应模块配置为准。

常见本地访问方式：

- 前台接口文档：`http://127.0.0.1:8000/swagger-ui.html`
- 后台接口文档：按实际启动端口访问

## 业务能力概览

### 商品中心

- 商品管理
- 品牌管理
- 商品分类管理
- SKU 与库存管理

### 订单中心

- 订单创建
- 订单支付回调
- 订单超时关闭
- 库存锁定与释放

### 用户中心

- 用户注册与登录
- 收货地址管理
- 购物车管理
- 优惠券管理

### 营销中心

- 首页推荐内容
- 优惠券活动
- 限时活动与促销商品

## 项目说明

- 本项目适合用于本地开发、接口演示和作品展示
- 代码按模块组织，便于扩展商品、营销和订单场景
- 如需部署到服务器，可结合容器化和环境配置进一步完善
