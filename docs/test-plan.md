# 耶瞳哲域 测试计划（收敛阶段）

- **版本**：v1.0
- **阶段**：收敛阶段（测试驱动修复 → 全员共识）
- **测试负责人**：@测试
- **基线文档**：`docs/prd.md`、`docs/requirements.md`、`docs/api-spec.md`、`docs/architecture.md`、`docs/design-system.md`
- **目标**：完成 REQ-001~REQ-050 的联调验证；覆盖正常 92 + 异常 66 = **158** 用例

---

## 1. 测试策略

- **风险优先级**：P0（鉴权、对话、SEO、核心内容）> P1（体验与边界）> P2（展示细节）
- **测试金字塔落地**：
  - 接口契约/集成：后端 16 接口逐项校验（method/path/权限/字段/错误码）
  - 浏览器 E2E：公开页、SSO 跳转、议题→对话入口、响应式断点
  - 构建产物验证：sitemap/robots + 预渲染 HTML SEO 标签静态检查
- **数据策略**：仅使用公开 API/系统现有测试数据；不直改生产库
- **收敛规则**：失败即形成 `@[责任方] 🔧 修复请求`，最多 3 轮，无法闭环按 §七标注“已知限制/技术债务”

---

## 2. 环境与工具

- **后端**：`cd backend && mvn spring-boot:run`（8080）
- **前端 dev**：`cd frontend && VITE_API_DOMAIN=http://localhost:8080 npm run dev`（5173）
- **前端 preview**：`cd frontend && npm run preview -- --port 4173`（构建产物验证）
- **浏览器自动化**：Playwright MCP（导航、点击、快照、控制台、截图）
- **接口自动化**：Python `urllib` 批量校验脚本（临时执行）

---

## 3. 用例编号规则与覆盖目标

- 编号：`TC-模块-类型-序号`
  - 类型：`N` 正常 / `E` 异常
- 示例：`TC-SEO-N-001`
- 覆盖目标：
  1. REQ 覆盖率 100%
  2. 总用例数 ≥ 158（正常 92 / 异常 66）
  3. 关键路径含 SSO 与受保护接口链路

---

## 4. 覆盖矩阵（158）

| 模块 | REQ-ID | 正常 | 异常 | 合计 |
|---|---|---:|---:|---:|
| 公开页与 SEO | REQ-001~004 | 12 | 6 | 18 |
| 哲学家库 | REQ-005~008 | 16 | 8 | 24 |
| 议题广场 | REQ-009~011 | 14 | 8 | 22 |
| SSO 权限 | REQ-012~015、REQ-043~044、REQ-048 | 10 | 10 | 20 |
| 对话核心 | REQ-016~028、REQ-045~046 | 18 | 16 | 34 |
| 会话管理 | REQ-029~034 | 14 | 10 | 24 |
| 字段/配置/安全/兼容 | REQ-035~042、REQ-047、REQ-049~050 | 8 | 8 | 16 |
| **总计** | REQ-001~050 | **92** | **66** | **158** |

---

## 5. 详细用例清单（按模块）

> 说明：以下为“可执行用例簇”，其中 `~` 表示参数化批量用例（例如 12 位哲学家 / 24 议题逐条校验）。

### 5.1 公开页与 SEO（18）

| 用例ID | REQ | 前置 | 核心步骤 | 预期 | 登录态 |
|---|---|---|---|---|---|
| TC-SEO-N-001 | REQ-001 | 服务启动 | 访问 `/` | 首页可访问，Hero/哲学家/议题/CTA渲染 | 否 |
| TC-SEO-N-002~004 | REQ-002 | 服务启动 | 访问 `/philosophers` `/topics` `/schools` | title/description/og/canonical 存在 | 否 |
| TC-SEO-N-005~006 | REQ-004 | 服务启动 | 访问哲学家详情/议题详情 | 页面存在 Person/Article JSON-LD | 否 |
| TC-SEO-N-007 | REQ-003 | preview 构建产物 | 检查 `sitemap.xml` | 含首页+哲学家详情+议题详情+流派详情 URL | 否 |
| TC-SEO-N-008 | REQ-003 | preview 构建产物 | 检查 `robots.txt` | 禁止 `/chat/` `/me` `/api/` | 否 |
| TC-SEO-N-009~012 | REQ-002 | preview 构建产物 | 抽检公开 HTML 头信息 | title/description 唯一且不回退默认值 | 否 |
| TC-SEO-E-001 | REQ-003 | dev 模式 | 请求 `sitemap.xml` | dev 模式可允许回退，报告说明以 preview 为准 | 否 |
| TC-SEO-E-002~003 | REQ-002/004 | preview 构建产物 | 静态扫描 detail HTML | canonical/JSON-LD 不得缺失 | 否 |
| TC-SEO-E-004 | REQ-002 | 构建产物 | 统计 title 重复 | 不应出现大量默认 title | 否 |
| TC-SEO-E-005 | REQ-002 | 构建产物 | 统计 description 重复 | 不应出现大量默认 description | 否 |
| TC-SEO-E-006 | REQ-015 | 游客 | 访问 `/chat/:id` | 不暴露会话内容，触发登录链路 | 是（游客） |

### 5.2 哲学家库（24）

| 用例ID | REQ | 前置 | 核心步骤 | 预期 | 登录态 |
|---|---|---|---|---|---|
| TC-PHI-N-001 | REQ-005 | API 可用 | GET `/philosophers?pageSize=50` | total=12，list=12 | 否 |
| TC-PHI-N-002~013 | REQ-005/008/035 | API 可用 | 逐条 GET `/philosophers/{slug}` | 12/12 可访问，字段完整 | 否 |
| TC-PHI-N-014~016 | REQ-007 | API 可用 | keyword 中文/英文搜索 | 命中正确哲学家 | 否 |
| TC-PHI-N-017~018 | REQ-007 | API 可用 | school/region/sort 组合筛选 | 返回结果与筛选一致 | 否 |
| TC-PHI-N-019~020 | REQ-006 | 页面可用 | 列表页卡片展示字段 | 头像/姓名/流派/简介/标签显示 | 否 |
| TC-PHI-E-001 | REQ-008 | API 可用 | 不存在 slug | `code=40401` | 否 |
| TC-PHI-E-002 | REQ-008 | API 可用 | 校验 bio 长度 | bio 满足 PRD 最低字数 | 否 |
| TC-PHI-E-003~004 | REQ-008 | API 可用 | 校验 quotes/recommendedTopics 数量 | quotes≥3、recommendedTopics 3~5 | 否 |
| TC-PHI-E-005~008 | REQ-047 | 页面可用 | 空态/加载异常兜底 | 有空状态与引导文案 | 否 |

### 5.3 议题广场（22）

| 用例ID | REQ | 前置 | 核心步骤 | 预期 | 登录态 |
|---|---|---|---|---|---|
| TC-TOPIC-N-001 | REQ-009 | API 可用 | GET `/topics?pageSize=50` | total=24，list=24 | 否 |
| TC-TOPIC-N-002~025 | REQ-009/011/036 | API 可用 | 逐条 GET `/topics/{slug}` | 正文≥600、推荐哲学家=3、字段完整 | 否 |
| TC-TOPIC-N-026~028 | REQ-010 | API 可用 | keyword/schoolSlug/page 分页筛选 | 搜索筛选分页正确 | 否 |
| TC-TOPIC-N-029~030 | REQ-011 | 页面可用 | 议题详情渲染与 CTA 区 | 3 位推荐哲学家与 CTA 可见 | 否 |
| TC-TOPIC-E-001 | REQ-011 | API 可用 | 不存在 slug | `code=40401` | 否 |
| TC-TOPIC-E-002~004 | REQ-047 | 页面可用 | 无结果/空列表场景 | 展示空状态文案 | 否 |
| TC-TOPIC-E-005~008 | REQ-004 | 页面可用 | JSON-LD/SEO 字段异常兜底 | 不崩溃并保留基本 SEO | 否 |

### 5.4 SSO 权限（20）

| 用例ID | REQ | 前置 | 核心步骤 | 预期 | 登录态 |
|---|---|---|---|---|---|
| TC-AUTH-N-001 | REQ-012 | 游客 | 访问 `/chat/1` | 跳 SSO，携带 clientId=659812 + redirectUrl | 游客 |
| TC-AUTH-N-002 | REQ-012/017 | 游客 | 议题详情点击“登录后讨论” | 跳 SSO，redirectUrl 为当前议题页 | 游客 |
| TC-AUTH-N-003~004 | REQ-015 | 无 token | 调用 `/sessions` `/chat/stream` | 返回 20001，不创建会话 | 游客 |
| TC-AUTH-N-005 | REQ-014 | 伪造 token | 调用受保护接口 | 返回 20001 | 游客 |
| TC-AUTH-N-006 | REQ-014 | 伪造 token | 浏览器进入 `/me` | 拦截 20001 后清 token 并跳 SSO | 游客 |
| TC-AUTH-N-007~010 | REQ-013 | 回跳场景 | URL 含 `authorization` | 保存 token + 清理 URL query | 游客→登录 |
| TC-AUTH-E-001~006 | REQ-014/044 | 异常码模拟 | 20000~20005 | 清 token + 重登（受限验证） | 登录 |
| TC-AUTH-E-007 | REQ-013 | 回跳异常 | URL token 未清理 | 记为安全缺陷 | 游客→登录 |
| TC-AUTH-E-008~010 | REQ-048 | 安全检查 | token 不进入业务 URL | token 仅 header/本地存储 | 登录 |

### 5.5 对话核心（34）

| 用例ID | REQ | 前置 | 核心步骤 | 预期 | 登录态 |
|---|---|---|---|---|---|
| TC-CHAT-N-001~003 | REQ-016/017/018 | 登录 token | 创建会话（哲学家/议题） | welcomeMessage + suggestions 返回 | 是 |
| TC-CHAT-N-004~006 | REQ-019 | 登录 token | 空输入/超长/换行规则 | 校验正确 | 是 |
| TC-CHAT-N-007~010 | REQ-021 | 登录 token | `/chat/stream` 正常流 | 6 事件顺序正确 | 是 |
| TC-CHAT-N-011~012 | REQ-024 | 登录 token | suggestions 点击发送 | 自动发送并禁用并发 | 是 |
| TC-CHAT-N-013~014 | REQ-026/027 | 登录 token | stop/regenerate | interrupted/superseded 正确 | 是 |
| TC-CHAT-N-015~018 | REQ-020/025 | 登录 token | quota + 最近5轮 + 摘要 | 计数与上下文策略正确 | 是 |
| TC-CHAT-E-001~004 | REQ-045/046 | 登录 token | 网络中断/模型失败/超时 | failed/interrupted 占位正确 | 是 |
| TC-CHAT-E-005~006 | REQ-022 | 登录 token | 越界词兜底 | 不出现“作为AI” | 是 |
| TC-CHAT-E-007~010 | REQ-020 | 登录 token | 达上限/跨日重置 | 达限拦截、次日恢复 | 是 |
| TC-CHAT-E-011~016 | REQ-021/023/028 | 登录 token | SSE 边界与异常链路 | done 必达、引用策略正确 | 是 |

### 5.6 会话管理（24）

| 用例ID | REQ | 前置 | 核心步骤 | 预期 | 登录态 |
|---|---|---|---|---|---|
| TC-SESSION-N-001~004 | REQ-029/030 | 登录 token | 列表/详情/继续会话 | 置顶优先+更新时间倒序 | 是 |
| TC-SESSION-N-005~008 | REQ-031/032 | 登录 token | 重命名/置顶 | 1~40 字校验，状态持久化 | 是 |
| TC-SESSION-N-009~010 | REQ-033 | 登录 token | 删除会话 | 软删除并默认隐藏 | 是 |
| TC-SESSION-N-011~014 | REQ-034 | 登录 token | 标题/消息搜索 | 命中与空态正确 | 是 |
| TC-SESSION-E-001~004 | REQ-031/033 | 登录 token | 空标题/超长/取消删除 | 拒绝保存/不删除 | 是 |
| TC-SESSION-E-005~006 | REQ-030 | 登录 token | 非本人会话访问 | 40301 | 是 |
| TC-SESSION-E-007~010 | REQ-013/014 | 无 token | 受保护接口请求 | 20001 + 重登链路 | 游客 |

### 5.7 字段/配置/安全/兼容（16）

| 用例ID | REQ | 前置 | 核心步骤 | 预期 | 登录态 |
|---|---|---|---|---|---|
| TC-CONF-N-001~003 | REQ-040 | API 可用 | GET `/config/frontend` | 限值/文案/枚举完整且类型正确 | 否 |
| TC-CONF-N-004~005 | REQ-039 | API 可用 | `/schools` & `/schools/{slug}` | 列表结构 `{list}`，详情含 era/region | 否 |
| TC-CONF-N-006 | REQ-049 | 浏览器 | 360/1024/1280 断点 | 无横向滚动、核心入口可用 | 否 |
| TC-CONF-N-007~008 | REQ-049 | 样式可读 | 检查 `prefers-reduced-motion` | 降级规则存在 | 否 |
| TC-CONF-E-001~002 | REQ-040 | 代码审查 | 前端/后端抽查反硬编码 | 业务参数应来自 config/sys_config | 否 |
| TC-CONF-E-003~004 | REQ-048 | 安全检查 | token 泄露路径检查 | URL 不应长期携带 token | 否 |
| TC-CONF-E-005~008 | REQ-050 | 回归阶段 | 汇总通过率与缺陷 | 不满足签署条件则 ❌ | 否 |

---

## 6. 退出/签署标准

仅当以下全部满足，@测试 才签署 ✅：

1. P0 用例 100% 通过；P1 ≥95%
2. REQ-001~050 覆盖率 100%
3. 核心 E2E（含 SSO 未登录→跳转→回跳→受保护接口）跑通
4. PRD 异常场景 E001~E024 覆盖完成
5. 当前轮次无未关闭 P0/P1 缺陷

否则输出 ❌ 并附 `@[责任方] 🔧 修复请求`。
