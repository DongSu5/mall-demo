# 多商家电商平台（mall）

前后端分离的多商家电商练手项目。一个 Vue 单页应用按路由划分为 **买家商城 `/shop`**、**商家后台 `/merchant`**、**平台管理后台 `/admin`** 三个区域，后端为 Spring Boot 单体应用。

完整业务链路：

> 浏览 / 搜索商品 → 加入购物车（按店铺分组）→ 结算下单（按商家拆单）→ 模拟支付 → 商家发货 → 买家确认收货 → 订单完成

另外还有：买家申请开店 → 平台审核 → 账号自动升级为商家 → 商家上架商品 / 处理订单。

## 技术栈

| 层 | 技术 |
|---|---|
| 前端 | Vue 3 + Vite 6 + TypeScript + Element Plus + Pinia + Vue Router + Axios |
| 后端 | Java 21 + Spring Boot 3.3 + Spring Security + JWT（jjwt）+ MyBatis-Plus 3.5 |
| 数据库 | MySQL 8 |
| 接口文档 | springdoc-openapi（Swagger UI） |

## 功能清单

### 买家

- 注册 / 登录（BCrypt 密码加密、JWT 登录态）
- 商品列表、关键词搜索、分类筛选、价格区间筛选、最新 / 销量 / 价格排序、分页
- 商品详情、SKU 规格选择、库存展示
- 购物车：按店铺分组、勾选、改数量、删除、失效商品提示；导航栏实时显示购物车商品总件数
- 结算下单：收货信息表单校验、按商家拆单（一次结算生成多笔订单）
- 模拟支付：可主动模拟成功 / 失败，失败不影响订单状态
- 订单列表（按状态筛选）、订单详情（状态时间线）、取消订单（回滚库存）、确认收货
- 申请开店、查看审核进度

### 商家

- 经营概览：商品数、在售数、待发货、已完成、最近订单
- 店铺资料维护
- 商品管理：新建 / 编辑 / 删除、上下架、SKU 价格与库存
- 订单管理：仅能查看和处理自己店铺的订单、发货

### 平台管理员

- 平台概览：用户 / 店铺 / 商品 / 订单总数，待审核商家与最新订单
- 商家入驻审核：通过（自动升级用户角色）/ 驳回（填写原因，商家可重新提交）
- 分类管理：两级分类树、启用 / 停用、增删改
- 用户管理：按用户名 / 角色筛选、启用 / 禁用
- 商品管理：全平台商品查询、强制下架
- 订单总览：按状态筛选、查看明细与时间线

## 目录结构

```
.
├── backend/                 # Spring Boot 后端
│   └── src/main/java/com/mall
│       ├── controller/      # 买家 / 商家 / 管理端接口
│       ├── service/         # 业务逻辑（拆单、状态机、权限归属校验）
│       ├── mapper/          # MyBatis-Plus Mapper（含商品搜索 SQL）
│       ├── security/        # JWT 过滤器、登录用户上下文
│       └── common/          # 统一响应、分页、异常
├── frontend/                # Vue 3 前端
│   └── src
│       ├── views/shop       # 买家商城
│       ├── views/merchant   # 商家后台
│       ├── views/admin      # 平台后台
│       ├── api/             # Axios 接口封装
│       └── stores/          # Pinia（登录态）
├── docs/database/schema.sql # 建库建表与演示数据
├── scripts/api-smoke.mjs    # 端到端 API 冒烟测试
└── README.md
```

## 快速开始

### 0. 环境要求

- JDK 21、Maven 3.9+
- Node.js 18+
- MySQL 8（默认端口 3306）

### 1. 初始化数据库

```bash
mysql -u root -p < docs/database/schema.sql
```

脚本会创建数据库 `mall`、业务账号 `mall_user`（密码 `mall_pass_2024`）以及全部表结构，无需手动建表。

后端连接信息可在 `backend/src/main/resources/application.yml` 中修改。数据库账号默认 `mall_user` / `mall_pass_2024`，可通过环境变量 `DB_USERNAME` / `DB_PASSWORD` 覆盖（生产环境建议用环境变量注入，不要把真实密码提交进代码）：

```bash
export DB_USERNAME=mall_user
export DB_PASSWORD=你的真实密码
mvn spring-boot:run
```

> 注意：`docs/database/schema.sql` 初始化脚本会以 `mall_pass_2024` 创建 MySQL 用户 `mall_user`。若你改了 `DB_PASSWORD`，需要同步修改 schema.sql 里的用户密码（或改完后执行 `ALTER USER`），两者保持一致才能连上数据库。

### 2. 启动后端

```bash
cd backend
mvn spring-boot:run
```

- 服务地址：<http://localhost:8080>
- Swagger UI：<http://localhost:8080/swagger-ui.html>
- 首次启动会自动写入演示账号、店铺与商品（已存在则跳过）

运行后端测试：

```bash
mvn test
```

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

访问 <http://localhost:5173>。Vite 已将 `/api` 与 `/uploads` 代理到后端 8080。

构建与类型检查：

```bash
npm run build
npm run type-check
```

### 4. 冒烟测试（可选）

后端启动后，在项目根目录执行：

```bash
node scripts/api-smoke.mjs
```

脚本会自动注册新买家与商家、申请开店、管理员审核、验证旧 token 角色即时生效，然后走完一次完整交易链路。

## 默认账号

| 角色 | 账号 | 密码 | 说明 |
|---|---|---|---|
| 平台管理员 | `admin` | `admin123` | 平台管理后台 |
| 商家 | `merchant1` | `merchant123` | 优选数码旗舰店 |
| 商家 | `merchant2` | `merchant123` | 潮流服饰馆 |
| 买家 | `buyer1` | `buyer123` | 可直接体验下单流程 |

也可以在注册页新建账号，然后用买家账号在「我要开店」提交申请，再用管理员账号审核。

## 设计要点

- **按商家拆单**：结算时按 `store_id` 分组，每个商家生成一笔独立订单，各自发货。
- **库存一致性**：下单使用 `stock = stock - ? AND stock >= ?` 原子扣减；取消订单回滚库存。
- **订单状态机**：`待支付 → 待发货 → 待收货 → 已完成`，取消仅允许从待支付发起，非法流转统一抛业务异常。
- **越权防护**：商家接口由 Service 层强制校验商品 / 订单是否属于当前店铺；平台接口要求 ADMIN 角色。
- **角色即时生效**：JWT 过滤器每次从数据库读取当前用户角色与状态，商家审核通过或被禁用后无需重新登录。
- **统一响应**：`{ code, message, data }`；分页 `{ records, total, current, size }`；全局异常处理与 401/403 JSON 响应。
- **逻辑删除**：MyBatis-Plus `@TableLogic`，删除商品 / 分类不影响历史订单快照。

## 演示图片来源

演示商品图片来自 [Pexels](https://www.pexels.com)，遵循 [Pexels License](https://www.pexels.com/license/)：可免费用于商业或非商业项目，无需署名，但不得转售未修改的副本，也不得暗示摄影师或 Pexels 为本项目背书。图片已下载到 `frontend/public/images/products/`，仅用于学习演示。

| 商品 | 摄影师 / 上传者 | 来源 |
|---|---|---|
| 无线蓝牙耳机 | Adrian Regeci | <https://www.pexels.com/photo/30608591/> |
| 便携充电宝 20000mAh | RORRY_Official | <https://www.pexels.com/photo/minimalist-portable-power-banks-on-wooden-shelf-38649063/> |
| 智能运动手表 | Anastasiya Badun | <https://www.pexels.com/photo/18078988/> |
| 纯棉圆领 T 恤 | Mr. Mockup | <https://www.pexels.com/photo/a-blank-white-shirt-12025472/> |
| 帆布双肩包 | Matheus Bertelli | <https://www.pexels.com/photo/18999340/> |
| 不锈钢保温杯 500ml | Pexels 图库 | <https://www.pexels.com/photo/34140882/> |

## 说明与边界

- 支付为**模拟支付**，不接入真实第三方，仅记录支付流水并推进订单状态。
- 演示商品使用项目内静态图片（`/images/products/*.jpg`）。数据库 `product.main_image` 只保存图片 URL 路径，不保存图片二进制；商家新建商品可填写图片 URL；无图时前端显示首字母渐变占位。
- 搜索使用 MySQL 组合查询，未引入 Elasticsearch / Redis，适合练手与二次扩展。
