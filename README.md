# 校园外卖系统

参考「饿了么」业务形态实现的校园外卖平台，覆盖**用户下单、商家接单出餐、平台后台管理**三端闭环，适配校园内食堂 / 周边商户的点餐、配送场景。

## 功能概览

### 用户端（frontend/user）
- 注册登录、收货地址（宿舍楼 / 教学楼）管理
- 首页商家列表：分类筛选、距离与销量排序、关键词搜索
- 商家店铺页：菜品分类、购物车、起送价与配送费校验
- 下单结算：备注、优惠券、在线支付（模拟）
- 订单中心：状态跟踪（待接单 → 制作中 → 配送中 → 已完成）、评价、再来一单

### 商家端（frontend/merchant）
- 店铺信息维护：营业时间、公告、营业状态（打烊 / 接单）
- 菜品管理：分类、上下架、库存、规格与价格
- 订单处理：接单 / 拒单、出餐、呼叫配送
- 经营数据：营业额、订单量、热销菜品统计

### 管理端（frontend/manage）
- 用户、商家、骑手的账号与权限管理
- 商家入驻审核、资质审查、违规下架
- 全平台订单监控、投诉与退款处理
- 平台配置：配送费规则、优惠券活动、系统公告

### 后端服务（backend）
- 统一 RESTful API，JWT 鉴权 + 角色权限（user / merchant / admin / rider）
- 店铺、菜品、购物车、订单、支付、评价、地址等核心领域模块
- 订单状态机、库存扣减、超时未支付自动取消
- 统一响应格式、参数校验、全局异常处理与日志

## 技术栈

| 层级 | 选型 |
| --- | --- |
| 后端 | Node.js + Express（或 NestJS）+ MySQL + Redis |
| ORM | Sequelize / Prisma（按 `backend` 实际选型填写） |
| 前端 | Vue 3 + Vite + Vue Router + Pinia |
| UI | Vant（移动端） / Element Plus（管理端） |
| 包管理 | npm（可选 pnpm workspaces 管理多包） |

## 目录结构

```
waimai/
├── backend/            # 后端服务
│   ├── src/
│   │   ├── modules/    # 业务模块（user / shop / dish / order / pay ...）
│   │   ├── config/     # 配置（数据库、JWT、上传等）
│   │   ├── middlewares/# 鉴权、日志、异常处理
│   │   └── routes/     # 路由聚合
│   ├── .env.example
│   └── package.json
├── frontend/
│   ├── user/           # 用户端（H5 / 移动端）
│   ├── merchant/       # 商家端（PC Web）
│   └── manage/         # 平台管理端（PC Web）
├── docs/               # 需求、接口、数据库设计文档
└── .gitignore
```

## 快速开始

### 环境要求
- Node.js >= 18（建议 20 LTS）
- MySQL >= 8.0、Redis >= 6（可选）

### 后端

```bash
cd backend
npm install
cp .env.example .env   # 修改数据库、Redis、JWT 密钥等配置
npm run dev            # 开发模式启动
```

### 前端（以用户端为例，其余两端同理）

```bash
cd frontend/user
npm install
cp .env.example .env   # 配置后端接口地址 VITE_API_BASE_URL
npm run dev
```

启动后访问终端输出的本地地址；三个前端可同时启动，注意在各自 `.env` 中配置不同端口。

## 开发约定

- **分支**：`main` 保持稳定可运行；`develop` 为集成分支；功能分支使用 `feat/xxx`、`fix/xxx`、`docs/xxx`。
- **提交信息**：`<type>: <描述>`，如 `feat: 新增购物车结算接口`、`fix: 修复订单状态回退`。
- **环境变量**：只提交 `.env.example`，真实 `.env` 已被 `.gitignore` 忽略，禁止提交密钥与数据库口令。
- **接口文档**：后端接口变更后同步更新 `docs/` 下的文档。

## 文档

- `docs/`：需求说明、数据库 ER 设计、接口文档、部署说明（随项目推进补充）。
