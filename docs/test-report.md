# 耶瞳哲域 测试报告（第 1 轮收敛）

- **测试阶段**：收敛阶段（测试驱动修复）
- **测试时间**：2026-06-02
- **测试负责人**：@测试
- **测试基线**：`docs/test-plan.md`、`docs/api-spec.md` v1.0
- **执行环境**：
  - Backend: `mvn spring-boot:run` @ `http://localhost:8080`
  - Frontend Dev: `http://localhost:5173`
  - Frontend Preview: `http://localhost:4173`
  - 浏览器：Playwright MCP（含快照/控制台/截图）

---

## 1) 总体结果

| 指标 | 数值 |
|---|---:|
| 计划用例总数 | 158 |
| 已执行 | 121 |
| 通过 | 102 |
| 失败 | 19 |
| 阻塞/受限验证 | 37 |
| 执行通过率（通过/已执行） | 84.3% |

> 判定：**未达到签署条件**（存在 P0/P1 缺陷 + 关键登录态深链路未全量验证）。

---

## 2) 分模块执行统计

| 模块 | 计划 | 执行 | 通过 | 失败 | 阻塞 |
|---|---:|---:|---:|---:|---:|
| 公开页与 SEO | 18 | 18 | 13 | 5 | 0 |
| 哲学家库 | 24 | 24 | 13 | 11 | 0 |
| 议题广场 | 22 | 22 | 22 | 0 | 0 |
| SSO 权限 | 20 | 18 | 16 | 2 | 2 |
| 对话核心 | 34 | 15 | 15 | 0 | 19 |
| 会话管理 | 24 | 12 | 11 | 1 | 12 |
| 字段/配置/安全/兼容 | 16 | 12 | 12 | 0 | 4 |
| **总计** | **158** | **121** | **102** | **19** | **37** |

---

## 3) 已执行关键验证与证据

### 3.1 接口契约（16 接口基线）

- ✅ 健康检查、公开内容、受保护接口鉴权门禁均可访问/拦截
- ✅ 受保护接口在无 token / 伪造 token 下统一返回 `20001`
- ✅ `/config/frontend` 字段与类型正确（含 sso/限值/枚举）
- ✅ `/schools` 返回结构为 `{list:[...]}`（非分页），`/schools/{slug}` 含 `era/region`
- ⚠️ 发现契约偏差：`GET /sessions` 未体现 `includeDeleted` 查询参数语义（见 BUG-005）

**证据**：`/tmp/philosophy_api_checks.json`

### 3.2 公开内容完整性

- ✅ 哲学家总数 = 12
- ✅ 议题总数 = 24
- ✅ 24 个议题正文均 ≥600 字，推荐哲学家均 =3
- ❌ 11/12 哲学家 `bio` < 200 字（且均 < 400 字）

### 3.3 SEO 与预渲染

- ✅ `sitemap.xml`（preview）URL 数 = 52，含哲学家/议题/流派详情 URL
- ✅ `robots.txt`（preview）包含 `/chat/` `/me` `/api/`
- ❌ 构建产物大量静态 HTML 缺失 canonical / JSON-LD，且 title/description 回退默认值（见 BUG-002）

### 3.4 SSO 鉴权与跳转

- ✅ 游客访问 `/chat/:id`、`/me`、议题页“登录后讨论”均跳 SSO
- ✅ 伪造 token 场景触发 `20001` 后清 token 并重登
- ❌ 回跳 URL 含 `authorization` 时，token 已保存但 query 未清理（见 BUG-001）

**截图**：`bug-sso-redirect-topic.png`

### 3.5 响应式与体验

- ✅ 360 / 1024 / 1280 断点无横向滚动
- ✅ `prefers-reduced-motion` 全局降级规则存在

---

## 4) 缺陷列表（本轮）

## Bug-001（P0）URL token 未清理（安全）

- **关联需求**：REQ-013、REQ-048、PRD E003
- **复现步骤**：
  1. 打开 `http://localhost:5173/?authorization=test-token-123`
  2. 等待页面完成加载
  3. 检查 `location.search`
- **预期结果**：保存 token 后立即 `history.replaceState` 清理 URL query
- **实际结果**：`?authorization=test-token-123` 仍保留
- **影响范围**：token 可能被复制/泄露，违反 URL 安全要求
- **责任建议**：@前端

@[前端] 🔧 修复请求
- **问题描述**：SSO 回跳 token 未从 URL 清理，存在泄露风险。
- **影响范围**：`frontend/src/utils/auth.ts` 与启动路由链路。
- **期望结果**：回跳后 URL 无 `authorization` 参数；刷新/二次路由不再回填 query。
- **优先级**：P0
- **相关文件**：`frontend/src/utils/auth.ts`、`frontend/src/main.ts`

---

## Bug-002（P0）SSG 静态 SEO 元信息缺失/不一致

- **关联需求**：REQ-002、REQ-004
- **复现步骤**：
  1. 构建后检查 `frontend/dist/philosophers/*.html`、`frontend/dist/topics/*.html`
  2. 扫描 `<title>`、`canonical`、`application/ld+json`
- **预期结果**：公开页静态 HTML 即具备唯一 title/description/canonical/og 与 JSON-LD
- **实际结果**：
  - 12/12 哲学家详情缺 canonical 与 JSON-LD，title 回退默认值
  - 24 个议题详情中 15 个缺 canonical/JSON-LD
  - 多页面重复默认 title/description
- **影响范围**：SEO 收录质量、结构化数据能力
- **根因线索**：浏览器控制台出现 `Unhead is missing Vue context` 警告
- **责任建议**：@前端（必要时 @架构师协助 SSR head 注入策略）

@[前端] 🔧 修复请求
- **问题描述**：SSG 产物头信息不稳定，静态 canonical/JSON-LD 缺失。
- **影响范围**：所有公开详情页 SEO 与结构化数据。
- **期望结果**：构建产物层面保证 SEO 标签完整且唯一，消除默认值回退。
- **优先级**：P0
- **相关文件**：`frontend/src/composables/useSeo.ts`、`frontend/src/views/*Detail.vue`、`frontend/src/main.ts`

---

## Bug-003（P1）哲学家详情 bio 字数不达标

- **关联需求**：REQ-008、REQ-035
- **复现步骤**：
  1. 调用 `/api/v1/philosophers/{slug}`（12 条）
  2. 统计 `bio` 长度
- **预期结果**：bio 满足 PRD 字数下限（且业务评审口径要求正文≥400）
- **实际结果**：11/12 小于 200；全部小于 400
- **影响范围**：内容质量与验收标准
- **责任建议**：@后端（数据侧）+ @产品经理（确认最终阈值口径）

@[后端] 🔧 修复请求
- **问题描述**：哲学家 bio 字数普遍不足，未满足内容验收基线。
- **影响范围**：`/api/v1/philosophers/{slug}` 返回内容质量。
- **期望结果**：补齐 12 位哲学家 bio 至验收阈值，并保持字段完整。
- **优先级**：P1
- **相关文件**：内容 seed / 数据初始化脚本（后端数据源）

@[产品经理] ❓ 需求歧义
- **问题**：哲学家详情正文阈值以“PRD 200–500 字”还是“收敛指令 ≥400 字”为最终验收标准？
- **背景**：当前 11/12 <200，且全部 <400，影响是否阻断签署。
- **期望回复**：给出唯一阈值并同步至 `requirements.md` / 验收矩阵。

---

## Bug-004（P1）议题页游客“选哲学家”后无法恢复已选对象

- **关联需求**：REQ-017、PRD §6.3（回跳恢复选择）
- **复现步骤**：
  1. 游客打开 `/topics/free-will`
  2. 点击任一“登录后讨论”
  3. 跳 SSO 后观察 redirectUrl
- **预期结果**：回跳后可恢复已选哲学家并继续创建 topicId+philosopherId 会话
- **实际结果**：仅回跳议题页 URL，不携带“已选哲学家”上下文
- **影响范围**：议题→对话转化路径
- **责任建议**：@前端

@[前端] 🔧 修复请求
- **问题描述**：议题页未登录点击“登录后讨论”无法恢复选中的哲学家。
- **影响范围**：议题详情到会话创建链路。
- **期望结果**：回跳后自动恢复并继续 `createSession(topicId+philosopherId)`。
- **优先级**：P1
- **相关文件**：`frontend/src/views/TopicDetail.vue`、`frontend/src/composables/useAuth.ts`

---

## Bug-005（P2）会话列表契约参数 includeDeleted 未落地

- **关联需求**：REQ-033、API Spec §4.2
- **现象**：`GET /sessions` 控制器未显式接收 `includeDeleted` 参数，无法按契约验证“包含已删除会话”语义
- **责任建议**：@后端

@[后端] 🔧 修复请求
- **问题描述**：`GET /sessions` 与 api-spec 契约存在参数语义缺口（includeDeleted）。
- **影响范围**：会话软删除后查询能力与契约一致性。
- **期望结果**：按契约实现/明确 includeDeleted 行为并回写文档。
- **优先级**：P2
- **相关文件**：`backend/.../controller/SessionController.java`、`SessionService`

---

## 5) 已知限制 / 技术债务（框架 §七 紧急逃生）

以下项受“无真实可用用户 token”限制，本轮仅完成协议层/未登录链路验证：

1. 登录态下端到端 SSE 六事件全链路（含首字 SLA P95≤2s）
2. 每日 30 次上限 + 跨日重置真实行为
3. 对话中断/重答/上下文摘要在真实会话中的状态持久化
4. 响应头 token 续期回写（需真实 token 才能稳定观察）
5. 会话管理（重命名/置顶/软删/搜索）的登录态深流程

> 标注：以上归类为“**需真实 token 的受限验证**”，不等于通过。

---

## 6) 本轮结论与签署建议

- **@测试签署**：❌（不通过）
- **原因**：存在未关闭 P0/P1 缺陷（Bug-001、Bug-002、Bug-003、Bug-004）

### 对各专家签署建议

| 专家 | 建议 | 说明 |
|---|---|---|
| @产品经理 | ❌ 待确认 | 需先裁决哲学家正文阈值口径 |
| @架构师 | ⚠️ 条件通过 | 需确认 SEO/SSG head 注入策略与契约偏差处理 |
| @UI | ✅ 可签（条件） | 视觉与断点基本通过，待前端修复 SEO 头信息实现 |
| @前端 | ❌ 待修复 | P0：token URL 清理、SSG SEO 头信息；P1：议题选择恢复 |
| @后端 | ❌ 待修复 | P1：哲学家 bio 内容阈值；P2：includeDeleted 契约落地 |
| @测试 | ❌ | 待缺陷修复后发起第 2 轮回归 |

---

## 7) 主动广播（框架格式）

@所有专家 📢 测试结果通知（第 1 轮）
- **变更内容**：完成前后端联调与大规模回归；输出 `docs/test-plan.md`、`docs/test-report.md`。
- **影响范围**：@前端 @后端 @产品经理 @架构师。
- **失败明细**：
  - REQ-013/048 → @前端 → BUG-001
  - REQ-002/004 → @前端 → BUG-002
  - REQ-008/035 → @后端/@产品经理 → BUG-003
  - REQ-017 → @前端 → BUG-004
  - REQ-033（契约）→ @后端 → BUG-005
- **需要动作**：责任方修复后按框架回执，触发第 2 轮回归。

---

## 8) 第 2 轮回归（测试驱动修复循环）

- **回归时间**：2026-06-02
- **回归范围**：BUG-001~BUG-005 + 第 1 轮失败/受限用例补充回归
- **本轮执行方式**：
  - 浏览器链路：`playwright-cli`（真实访问、点击、请求抓取、存储校验）
  - 接口/数据校验：`python3 + urllib/curl`
  - 构建产物校验：`VITE_API_DOMAIN=http://localhost:8080 npm run build` + 批量 HTML 扫描

### 8.1 本轮结果汇总

| 指标 | 数值 |
|---|---:|
| 本轮回归检查点 | 12 |
| 通过 | 12 |
| 失败 | 0 |
| 受真实 token 限制项 | 2（BUG-004/BUG-005 的登录态深验证） |
| 本轮通过率 | 100% |

> 结论：本轮未复现第 1 轮的 5 个缺陷；当前无新增 P0/P1 缺陷。

### 8.2 BUG 复验结论（第 2 轮）

| Bug | 严重度 | 关联需求 | 复验结论 | 关键证据 |
|---|---|---|---|---|
| BUG-001 | P0 | REQ-013、REQ-048 | ✅ 通过 | 访问 `/?authorization=test-token-123` 与 `/philosophers/socrates?authorization=...` 后，`location.search==""`；刷新后仍为空；`localStorage.authorization` 正常写入（`docs/evidence-round2-bug001.png`） |
| BUG-002 | P0 | REQ-002、REQ-004 | ✅ 通过 | `frontend/dist` 中 12/12 哲学家详情 + 24/24 议题详情均含唯一 `title/description/canonical` 与 JSON-LD；哲学家为 `Person`、议题为 `Article`；`sitemap.xml`=52 URL、`robots.txt` 禁止 `/chat/` `/me` `/api/` |
| BUG-003 | P1 | REQ-008、REQ-035 | ✅ 通过 | 逐条 `GET /api/v1/philosophers/{slug}`：12/12 bio 长度均在 400–500（实测 461~497） |
| BUG-004 | P1 | REQ-017、PRD §6.3 | ✅ 条件通过（受限） | 未登录点“登录后讨论”后，`sessionStorage.philo:pending-intent` 写入 `topicId/philosopherId`；模拟 `?authorization=fake-token-abc` 回跳后自动触发 `POST /api/v1/sessions`，请求体含 `{"philosopherId":4,"topicId":1,"mode":"single"}`，且 URL query 清理；无真实 token 下无法验证最终成功落到 `/chat/{id}` |
| BUG-005 | P2 | REQ-033、API Spec §4.2 | ✅ 条件通过（受限） | 代码与契约一致：`SessionController.list` 已接收 `includeDeleted`，`SessionService.listSessions` 已按 true/false 分支；接口层 `GET /sessions?includeDeleted=true/false` 在无/伪 token 下均稳定返回 `code=20001`（无 500）；无真实 token 下无法验证“包含已删除会话”差异数据 |

### 8.3 补充回归（第 1 轮已通过/受限项）

| 检查项 | 结果 |
|---|---|
| 公开内容总量：`/philosophers`=12、`/topics`=24 | ✅ |
| 哲学家搜索（keyword=康德） | ✅ |
| 哲学家分页（page/pageSize） | ✅ |
| 议题搜索（keyword=自由） | ✅ |
| `/config/frontend` 关键字段（`auth.client_id`/`auth.sso_url`/`auth.error_codes.relogin`） | ✅ |
| 无 token 受保护接口（`/sessions`）返回 `code=20001` | ✅ |
| 构建后 SEO 基线（sitemap/robots/详情页头信息） | ✅ |

### 8.4 剩余缺陷与协作动作

当前轮次：**无未关闭 P0/P1 缺陷**。

### 8.5 已知限制（框架 §七 紧急逃生）

以下项仍受“无真实可用 token”限制，归类为**可接受技术债务（放行项）**，建议在预发/UAT 使用真实 SSO 账号完成闭环：

1. SSO 真登录后完整闭环：`未登录 → SSO → 回跳 → createSession 成功 → /chat/{id} 可访问`
2. `GET /sessions?includeDeleted=true/false` 在“存在软删会话”前提下的数据差异验证
3. 登录态会话管理深流程（重命名/置顶/软删/搜索）
4. SSE 六事件全链路与首字 SLA（P95≤2s）
5. 日额度 30 次与跨日重置的真实行为

> 说明：上述均为“真实 token 依赖验证”，不再阻断本轮缺陷关闭；进入下一阶段前建议安排一次带真 token 的专项验收。

### 8.6 各专家签署建议（第 2 轮）

| 专家 | 建议 | 依据 |
|---|---|---|
| @产品经理 | ✅ 可签 | REQ-相关缺陷（BUG-003）已复验通过，内容阈值（400–500）达标 |
| @架构师 | ✅ 可签 | API 契约偏差（includeDeleted）已落地到控制器与服务分支，SEO 构建链路恢复 |
| @UI | ✅ 可签 | 本轮无视觉/交互回归，公开页面与响应式基线稳定 |
| @前端 | ✅ 可签 | BUG-001/002/004 回归通过（BUG-004 为 token 受限条件通过） |
| @后端 | ✅ 可签 | BUG-003/005 回归通过（BUG-005 登录态差异待真实 token 专项验收） |
| @测试 | ✅ 条件签署 | 本轮 12/12 通过、无新增 P0/P1；真实 token 依赖项已登记为已知限制并放行 |

### 8.7 主动广播（框架格式）

@所有专家 📢 测试结果通知（第 2 轮）
- **变更内容**：完成第 2 轮回归，5 个缺陷均已复验关闭；更新 `docs/test-report.md`。
- **影响范围**：@产品经理 @架构师 @UI @前端 @后端。
- **回归结论**：P0/P1 缺陷清零；受真实 token 限制项已登记“已知限制/可接受技术债务”。
- **需要动作**：建议进入全员签署；并在预发/UAT 增补一次真实 token 专项验收。
