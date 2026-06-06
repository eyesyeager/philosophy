# 耶瞳哲域 - AI 哲学家对话平台

与苏格拉底、康德、尼采等 12 位哲学家跨时空对话，围绕 24 个哲学议题进行可追问、可复盘的流式思辨。

## 技术栈
- **前端**：Vue3 + TypeScript + Pinia + Vite + vite-ssg（公开页预渲染，`/chat/*` CSR + noindex）
- **后端**：Java 17 + Spring Boot 3 单体服务 + JPA；eyesUser SSO（eyesAuth-starter 1.1.0）
- **数据库**：MySQL 8.0；**缓存**：Redis 8.6.3；**AI**：混元 OpenAI 兼容接口；**存储**：腾讯云 COS

## 目录
```
philosophy/
├── backend/    Spring Boot 3 单体（含 ConfigService/健康检查/全局异常/SSO 接入骨架）
├── frontend/   Vite + Vue3 + TS（含 request 拦截器/useSSE/路由/stores 骨架）
├── docs/       prd.md / requirements.md / architecture.md / api-spec.md
└── .env.example
```

## 关键文档
| 文档 | 用途 |
|---|---|
| `docs/prd.md` / `docs/requirements.md` | 产品需求与功能清单（50 条 REQ-ID、12 哲学家、24 议题、验收标准） |
| `docs/architecture.md` | 技术架构、建表 DDL、关键决策、Redis/SSE/Prompt/SEO 方案 |
| `docs/api-spec.md` | **前后端唯一接口契约基线 v1.0**（含 SSE 协议、TS 类型、错误码） |
| `docs/design-system.md` | 设计系统：Design Token、组件规范、对话气泡与流式动效 |
| `docs/test-plan.md` / `docs/test-report.md` | 测试计划与执行报告（158 用例、2 轮回归闭环） |
| `docs/signoff.md` | **全员共识签署表**（6 位专家 ✅ 交付凭证） |

## 交付状态（V1.0 · 2026-06-02）
- ✅ 数据库已建 15 表（含 sys_config）+ 30 项配置 + 12 哲学家 + 24 议题种子（Flyway `V1~V3`）。
- ✅ 后端 16 接口实现并对齐契约；前端全部页面 + SSG 预渲染（36/36 详情页 SEO 注入）。
- ✅ 2 轮测试驱动修复闭环，5 个缺陷全部关闭，无遗留 P0/P1。
- ⚠️ 真实 eyesUser token 深链路（SSE 实测/每日限额/含软删会话）建议预发 UAT 专项验收，详见 `docs/signoff.md` 已知限制。

## 快速启动

### 1. 配置环境变量
```bash
cp .env.example .env   # 填入 运维信息.md 中的真实密钥
```

### 2. 后端
```bash
cd backend
# 方式一：环境变量注入（推荐）
export $(grep -v '^#' ../.env | xargs)
mvn spring-boot:run
# 或：cp src/main/resources/application-example.yml src/main/resources/application.yml 后手动填值
```
> 启动后验证：`curl http://localhost:8080/api/v1/health` → `{"code":200,"data":{"status":"UP",...}}`
> 数据库迁移：`philosophy` 库表结构与种子数据由 Flyway `backend/src/main/resources/db/migration/V1~V3` 管理并已落库（15 表 + 30 配置 + 12 哲学家 + 24 议题）。

### 3. 前端
```bash
cd frontend
cp .env.example .env    # 设置 VITE_API_DOMAIN
npm install
npm run dev             # http://localhost:5173
# 生产构建（预渲染公开页）：npm run build
# 生成 SEO 资产：VITE_API_DOMAIN=... SITE_URL=... npm run gen:seo
```

## 反硬编码约定
- 业务可变参数全部入 `sys_config` 表，经 `ConfigService`（后端）/ `configStore`（前端）读取。
- 仅 DB/Redis/eyesUser/COS/端口等基础设施参数进 `application.yml`。

## 鉴权
- eyesUser SSO，`clientId=659812`（前端）、`appId=philosophy`（后端，auth-type=1 单 token 续期）。
- 前端 token 走 Header `authorization`，禁止入业务 URL；回跳后立即 `replaceState` 清理。
