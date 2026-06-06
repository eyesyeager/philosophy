# 耶瞳哲域 Design System

**版本**：v1.0  
**负责人**：@UI 设计师  
**创建日期**：2026-06-02  
**适用范围**：Vue3 + TypeScript + TailwindCSS 3.4.17 前端骨架、公开 SEO 页面、对话页、会话管理。  
**关联需求**：REQ-001、REQ-006~011、REQ-018~028、REQ-029~034、REQ-047、REQ-049。  
**Token 落盘**：`frontend/src/styles/tokens.css`、`frontend/tailwind.config.js`。

---

## 0. 设计结论

### 0.1 选定风格

**极简 × 现代（iOS HIG 启发）× 人文沉静**。

- **结构语言**：Swiss Modernism 2.0 的清晰网格 + Bento Grid 的模块化卡片。
- **情绪语言**：E-Ink / Paper 的阅读沉静感 + Academic/Archival 的人文学术气质。
- **层级语言**：克制 Glassmorphism / Dimensional Layering，只用于导航、抽屉、浮层与对话输入栏；正文卡片优先使用纸面背景、细描边和轻投影。
- **动效语言**：iOS 感的轻量 spring / ease-out；高频操作隐形，低频状态切换柔和。

### 0.2 Skill 选型依据

| Skill | 采用内容 | 收敛结果 |
|---|---|---|
| `ui-ux-pro-max` | Minimalism & Swiss Style、Bento Grids、E-Ink/Paper、Academic/Research 字体建议、Accessible & Ethical、Micro-interactions | 保留 12 栏/8pt/留白/AA 对比/44px 触控；拒绝 AI Native 默认紫色、霓虹渐变、复杂 3D。 |
| `frontend-design` | refined minimalism、每个视觉选择有意图、避免 AI slop | 单一金色强调、暖纸色背景、克制毛玻璃，不使用大面积紫蓝渐变和无意义装饰。 |
| `ui-animation` | 动画决策框架、组件动画模式、review-format | CSS transitions 优先；主曲线 `cubic-bezier(0.22,1,0.36,1)`；按钮 `scale(.97)`；抽屉 240ms move；Toast 220ms；悬停仅 fine pointer。 |

> 注：设计风格以 Boss 决策的色板为基线，所有 Token 已收敛为语义变量，前端严禁硬编码颜色、圆角、阴影和时长。

---

## 1. Design Token

### 1.1 CSS 变量规范

真实实现见：`frontend/src/styles/tokens.css`。颜色采用 **HSL 拆分变量**，Tailwind 通过 `hsl(var(--token) / <alpha-value>)` 消费，便于透明度和 Dark Mode。

```css
@layer base {
  :root {
    --color-brand: 248 21% 13%;       /* #1C1B29 墨黑 */
    --color-brand-muted: 259 22% 32%; /* #4A4063 紫灰 */
    --color-accent: 40 47% 60%;       /* #C9A86A 哲思金 */
    --color-bg-base: 45 24% 96%;      /* #F7F6F2 */
    --color-bg-elevated: 0 0% 100%;   /* #FFFFFF */
    --color-bg-subtle: 45 18% 92%;    /* #EFEDE7 */
    --color-text-primary: 248 21% 13%;
    --color-text-secondary: 250 7% 44%;
    --color-border: 42 18% 84%;
  }

  .dark {
    --color-bg-base: 250 20% 8%;
    --color-bg-elevated: 250 18% 15%;
    --color-bg-subtle: 252 20% 12%;
    --color-text-primary: 45 24% 96%;
    --color-text-secondary: 260 16% 82%;
    --color-border: 252 18% 31%;
  }
}
```

### 1.2 颜色 Token

| 语义 | Light | Dark | 用途 |
|---|---:|---:|---|
| `brand.DEFAULT` | `#1C1B29` | `#F7F6F2` | 主按钮、主文字、核心品牌锚点 |
| `brand.muted` | `#4A4063` | `#B8ADC9` | 次级品牌、链接、过滤激活态 |
| `accent.DEFAULT` | `#C9A86A` | `#D7BC7C` | 哲思金，CTA 强调、重点引用线、选中点 |
| `background.base` | `#F7F6F2` | `#111018` | 页面底色 |
| `background.subtle` | `#EFEDE7` | `#1A1824` | 分区、筛选栏、气泡辅助底 |
| `background.elevated` | `#FFFFFF` | `#211F2D` | 卡片、浮层、输入栏 |
| `text.primary` | `#1C1B29` | `#F7F6F2` | 主正文、标题 |
| `text.secondary` | `#6B6878` | `#D0CAD8` | 副标题、摘要 |
| `text.tertiary` | `#928E9B` | `#9C96A8` | 占位、辅助说明 |
| `success` | `#3A8D6B` | 同色提亮 | 成功、completed |
| `error` | `#C0492C` | 同色提亮 | failed、错误 |
| `warning` | `#D89B2A` | 同色提亮 | interrupted、额度警告 |
| `info` | `#4A6FA5` | 同色提亮 | streaming、提示 |

**比例**：中性色/纸色 88–92%，紫灰 5–8%，哲思金 ≤ 4%。哲思金只用于“邀请思考”的关键路径，不做大面积背景。

### 1.3 Typography

| Token | 值 | 用途 |
|---|---|---|
| `font-display` | `PingFang SC, Noto Sans SC, Hiragino Sans GB, Microsoft YaHei, system-ui` | 标题、导航、按钮 |
| `font-body` | 同上 | 正文、表单、列表 |
| `font-quote` | `Songti SC, Noto Serif SC, STSong, serif` | 语录、长文引文、哲学家格言 |
| `text-display` | `40px / 1.12 / 600 / -0.03em` | 首页主标题桌面 |
| `text-title-1` | `32px / 1.18 / 600 / -0.02em` | 页面标题 |
| `text-title-2` | `24px / 1.28 / 600 / -0.015em` | 区块标题 |
| `text-subtitle` | `20px / 1.35 / 500` | 副标题、卡片标题 |
| `text-body` | `16px / 1.7 / 400` | 正文，移动端不得低于 16px |
| `text-callout` | `15px / 1.55 / 500` | 标签、会话摘要 |
| `text-footnote` | `13px / 1.45 / 400` | 元信息、错误提示 |
| `text-caption` | `12px / 1.35 / 500` | 计数、状态徽标 |

**阅读约束**：长文容器最大 720px；正文行长 60–75 字符；议题详情正文段落间距 18–22px。

### 1.4 间距 / 圆角 / 阴影 / z-index

| 类别 | Token | 值 |
|---|---|---|
| 间距 | `space-1/2/3/4/6/8/12/16` | `4/8/12/16/24/32/48/64px` |
| 圆角 | `radius-sm/md/lg/xl/2xl/full` | `8/12/16/22/28/999px` |
| 阴影 | `shadow-sm` | `0 1px 2px hsl(248 21% 13% / .06)` |
| 阴影 | `shadow-card` | `0 10px 28px hsl(248 21% 13% / .08)` |
| 阴影 | `shadow-float` | `0 18px 48px hsl(248 21% 13% / .14)` |
| 玻璃 | `glass` | `bg-elevated/78 + backdrop-blur-18 + border` |
| 层级 | `z-header/z-sticky/z-overlay/z-drawer/z-modal/z-toast` | `30/40/50/60/70/80` |

**圆角体系**：按钮/输入 12px；卡片 22px；大面板 28px；头像/小标签可 full。禁止所有组件无脑胶囊化。

### 1.5 动效 Token

| Token | 值 | 用途 |
|---|---|---|
| `duration-instant` | `120ms` | 按压、状态微反馈 |
| `duration-fast` | `180ms` | hover、tooltip、chip |
| `duration-normal` | `240ms` | 下拉、抽屉、卡片入场 |
| `duration-slow` | `320ms` | 模态、页面局部转场 |
| `duration-page` | `400ms` | 页面切换 |
| `ease-enter` | `cubic-bezier(0.22,1,0.36,1)` | 入场/淡入/通用减速 |
| `ease-move` | `cubic-bezier(0.25,1,0.5,1)` | 滑动、抽屉、位移 |
| `ease-exit` | `cubic-bezier(0.4,0,1,1)` | 退场，短而快 |
| `ease-ios` | `cubic-bezier(0.32,0.72,0,1)` | Bottom Sheet / iOS 风滑动 |

---

## 2. Tailwind 映射

真实实现见：`frontend/tailwind.config.js`。

```js
colors: {
  background: {
    base: 'hsl(var(--color-bg-base) / <alpha-value>)',
    subtle: 'hsl(var(--color-bg-subtle) / <alpha-value>)',
    elevated: 'hsl(var(--color-bg-elevated) / <alpha-value>)',
  },
  text: {
    primary: 'hsl(var(--color-text-primary) / <alpha-value>)',
    secondary: 'hsl(var(--color-text-secondary) / <alpha-value>)',
    tertiary: 'hsl(var(--color-text-tertiary) / <alpha-value>)',
    inverse: 'hsl(var(--color-text-inverse) / <alpha-value>)',
  },
  brand: {
    DEFAULT: 'hsl(var(--color-brand) / <alpha-value>)',
    muted: 'hsl(var(--color-brand-muted) / <alpha-value>)',
    gold: 'hsl(var(--color-accent) / <alpha-value>)',
  },
  success: 'hsl(var(--color-success) / <alpha-value>)',
  warning: 'hsl(var(--color-warning) / <alpha-value>)',
  error: 'hsl(var(--color-error) / <alpha-value>)',
  info: 'hsl(var(--color-info) / <alpha-value>)',
}
```

推荐前端使用方式：

- `bg-background-base text-text-primary`
- `bg-background-elevated border border-border rounded-card shadow-card`
- `bg-brand text-text-inverse hover:bg-brand-hover`
- `text-brand-gold border-accent/40`
- `animate-stream-caret animate-thinking-dot animate-shimmer animate-card-in`

---

## 3. 组件规范

### 3.1 按钮

| 类型 | 视觉 | 状态 |
|---|---|---|
| Primary | 墨黑/暗色反转背景，白字，12px 圆角，最小 44px 高 | hover 轻微提亮；active `scale(.97)`；disabled 降透明度并禁 pointer |
| Secondary | 透明或 `brand-muted/8`，1px `border`，紫灰文字 | hover `bg-fill-subtle`；active 不位移 |
| Text/Ghost | 无底，文字 `brand-muted` 或 `text-secondary` | hover 只变背景或透明度 |
| Danger | `error` 文字/边框，极少使用实心红 | 删除二次确认才使用实心 danger |

尺寸：`sm 36px`、`md 44px`（默认）、`lg 52px`。移动端主 CTA 可全宽。

```css
.button {
  transition: transform var(--duration-instant) var(--ease-enter),
              background-color var(--duration-fast) ease,
              border-color var(--duration-fast) ease,
              color var(--duration-fast) ease;
}
.button:active { transform: scale(.97); }
```

### 3.2 输入框

- 高度 44px；多行输入最小 48px、最大 160px。
- 背景 `bg-background-elevated/88`，边框 `border`；聚焦改为 `border-brand-muted` + `ring-2 ring-brand-muted/14`。
- 对话输入栏固定底部/桌面底部，使用玻璃层：`glass-panel`，注意安全区 `env(safe-area-inset-bottom)`。
- 错误提示在字段下方 6px，`text-footnote text-error`；不只靠颜色，配合文字。

### 3.3 卡片：哲学家卡 / 议题卡

**通用卡片**：`surface-card`（白纸面、22px、细描边、轻投影）。

- 哲学家卡：头像/立绘在上或左，姓名 + 英文名 + 流派标签 + 一句话简介 + 3 个 thought tag。桌面 3–4 列，移动单列。
- 议题卡：问题标题优先，intro 两行截断，流派标签与推荐哲学家头像组在底部。
- hover：仅 fine pointer 启用；`translateY(-2px)` + `shadow-card` → `shadow-float`，时长 220ms；不得 scale 放大导致网格抖动。

### 3.4 标签 / 标签云

- 默认：`bg-fill-subtle text-text-secondary border border-border rounded-full px-3 py-1 text-caption`。
- 激活筛选：`bg-brand-muted text-text-inverse border-brand-muted`。
- 哲思金标签仅用于推荐/精选，不用于普通流派。
- 标签云最多两行，溢出显示“更多”。

### 3.5 头像 / 哲学家肖像

- 头像尺寸：列表 56×56；会话 40×40；详情 240–320 宽立绘。
- 头像容器使用暖纸底 + 1px 描边；加载失败显示姓名首字，不用 emoji。
- 对话页哲学家头像需随消息左侧对齐，连续 assistant 消息可只首条显示头像。

### 3.6 对话气泡

| 角色 | 位置 | 视觉 |
|---|---|---|
| 用户 | 右侧，最大宽度 72%（移动 86%） | `bg-brand text-text-inverse`，圆角 `18px 18px 6px 18px` |
| 哲学家 | 左侧，头像 + 气泡，最大宽度 76%（移动 88%） | `bg-background-elevated border border-border`，圆角 `18px 18px 18px 6px` |
| 系统/状态 | 中央或消息下方 | `text-footnote text-text-tertiary`，小图标用 SVG，不用 emoji |

**文本**：气泡内正文 `16px/1.72`，引用书名用 `font-quote` 或 `font-medium`，长引用加左侧 2px 金色线。

### 3.7 追问气泡

- 出现时机：assistant completed 后 2–3 条。
- 外观：`rounded-full border border-accent/34 bg-accent/8 text-brand-muted`，高度 ≥36px。
- hover：边框加深、背景 `accent/13`、`translateY(-1px)`；active `scale(.98)`；生成中 disabled 降透明度。
- 点击后由前端填入并发送；UI 不负责业务逻辑。

### 3.8 消息状态视觉

| status | 视觉表达 | 动作入口 |
|---|---|---|
| `streaming` | assistant 气泡底部“正在思考” + 流式光标；气泡边框 `info/28` | 显示“停止”按钮 |
| `completed` | 正常气泡；追问气泡出现 | 可对最后 assistant 显示“重新回答” |
| `failed` | 错误占位卡，淡红边框和错误文案 | “重试”按钮（secondary/danger text） |
| `interrupted` | 保留 partial 内容，底部 warning 状态条“回答已中断” | “重新回答” |
| `superseded` | 旧回答透明度 56%，左侧细虚线，角标“已被新回答替代” | 不再允许重答 |

### 3.9 空状态

- 单色线性 SVG（48–64px），不使用 emoji。
- 标题 `text-subtitle font-semibold`；说明 `text-body text-secondary`；CTA 用 secondary，避免喧宾夺主。
- 会话空状态文案：“还没有一段被保存的思考。” CTA：“去选择一位哲学家”。

### 3.10 加载 / 骨架屏

- 哲学家卡/议题卡骨架：纸色底 + `animate-shimmer`，保留图片/标题/标签占位，避免内容跳动。
- SSE 首字慢：不报错，显示“哲学家正在思考…” + 三点轻脉冲；首字后转为流式光标。
- Spinner 只用于按钮内小范围，不用于整页主加载。

### 3.11 Toast

- 位置：桌面右上 24px；移动顶部居中 16px，避开安全区。
- 视觉：`glass-panel` + 左侧 3px 语义色线。
- 动效：`translateY(6px)+opacity`，220ms enter，160ms exit；同方向进出。

### 3.12 抽屉 / 侧边栏

- 桌面会话管理为左侧栏 320px；≥1200 固定展示。
- 平板可折叠侧栏；移动为 Bottom Sheet / Drawer，顶部 grabber 36×5。
- 背景遮罩 `bg-brand/28`，面板 `bg-background-elevated/92 backdrop-blur-18`。
- 拖拽场景要求 1:1 跟手；CSS 只给静态与过渡 Token，复杂手势由 @前端 实现。

### 3.13 导航栏

- 公开页顶部浮动导航：最大宽 1180px，`top: 16px`，`glass-panel`，圆角 999px 或 22px（移动用 18px）。
- 移动端导航折叠为右侧菜单按钮；触控目标 44px。
- 当前页面用细金色点/底线，不使用大面积高亮块。

---

## 4. 哲学家立绘统一画风规范

### 4.1 画风

- **定位**：克制写实 × 文人肖像 × 柔和纸面质感；非二次元、非 3D 玩具、非赛博风。
- **构图**：半身或胸像，人物居中偏上，头肩完整；面部清晰，视线自然；背景留白 18–24%。
- **光影**：左上柔光，低对比阴影；保留面部结构但不过度戏剧化。
- **底色**：暖纸色 `#F7F6F2` 或淡紫灰雾面渐层；每位哲学家可有极淡时代/地域纹理，但不得抢主体。
- **线条/细节**：服饰时代特征准确但简化；避免夸张符号、武器化道具、宗教神化光环。

### 4.2 输出规格

| 用途 | 尺寸 | 比例 | 格式 | 命名 |
|---|---:|---:|---|---|
| 详情主立绘 | `1024×1280` | 4:5 | WebP/PNG | `philosophers/{slug}/portrait-main-v1.webp` |
| 卡片头像 | `512×512` | 1:1 | WebP | `philosophers/{slug}/avatar-v1.webp` |
| OG 图 | `1200×630` | 1.91:1 | WebP/JPG | `philosophers/{slug}/og-v1.webp` |
| 占位图 | `512×512` | 1:1 | SVG/WebP | `philosophers/_placeholder/avatar-paper-v1.svg` |

**COS 约定**：`https://<cos-domain>/philosophy/philosophers/{slug}/{asset-name}`。`avatar_alt` 格式：“{中文名}肖像，{流派/时代}哲学家”。

---

## 5. 核心动效标注

### 5.1 动画类名与 Keyframes

| 类名 | 用途 | 属性 | 时长/曲线 |
|---|---|---|---|
| `animate-stream-caret` | 流式光标 | opacity | `1s steps(2,end) infinite` |
| `animate-thinking-dot` | 思考三点 | opacity/translateY | `1.2s ease-in-out infinite` |
| `animate-shimmer` | 骨架屏 | background-position | `1.6s linear infinite` |
| `animate-card-in` | 卡片入场 | opacity/translateY | `240ms ease-enter` |
| `animate-page-in` | 页面局部入场 | opacity/translateY | `320ms ease-enter` |
| `animate-toast-in` | Toast 入场 | opacity/translateY | `220ms ease-enter` |

### 5.2 流式光标打字动画

```css
.streaming-caret::after {
  content: '';
  display: inline-block;
  width: 2px;
  height: 1em;
  margin-left: 2px;
  border-radius: 999px;
  background: hsl(var(--color-accent));
  animation: stream-caret 1s steps(2, end) infinite;
  vertical-align: -0.12em;
}
@keyframes stream-caret { 0%, 45% { opacity: 1; } 46%, 100% { opacity: 0; } }
```

规则：只有最后一条 `streaming` assistant 消息显示光标；用户键盘输入本身不加动画；`prefers-reduced-motion` 下光标保持静态细线或隐藏。

### 5.3 页面切换

- 公开页之间：`opacity 0→1 + translateY(8px→0)`，320ms `ease-enter`。
- 从哲学家/议题详情进入对话：保留顶部上下文卡，聊天区域 `page-in`；不做 3D 翻转。
- 移动抽屉：`translateY(100%)→0`，240ms `ease-ios`；退出 180ms `ease-exit`。

### 5.4 卡片 hover 微动效

```css
@media (hover: hover) and (pointer: fine) {
  .surface-card-interactive {
    transition: transform var(--duration-normal) var(--ease-enter),
                box-shadow var(--duration-normal) var(--ease-enter),
                border-color var(--duration-fast) ease;
  }
  .surface-card-interactive:hover {
    transform: translate3d(0, -2px, 0);
    box-shadow: var(--shadow-float);
    border-color: hsl(var(--color-accent) / .34);
  }
}
```

### 5.5 动画审查（ui-animation review-format）

| 反模式 | 本项目做法 | 原因 |
|---|---|---|
| `transition: all` | 明确 transition `transform/opacity/color/border/shadow` | 避免布局属性误动画 |
| `ease-in` 入场 | `ease-enter` / `ease-move` | 入场即时响应，丝滑减速 |
| `scale(0)` 弹层 | `scale(.95)+opacity` | 真实空间连续性 |
| 悬停影响触摸 | hover 包裹 fine pointer media | 移动端无误触发 |
| 快速状态用 keyframes | 状态切换用 transition，循环加载才用 keyframes | 保证可中断 |
| 永久 `will-change` | 不在 Token 中默认设置 | 避免内存与合成层开销 |

---

## 6. 响应式断点

| 档位 | 范围 | 布局 |
|---|---|---|
| Mobile | `≤768px`，最小 360px | 单列；页面边距 16px；顶部导航收敛；对话输入固定底部；会话侧栏为抽屉。 |
| Tablet | `769–1199px` | 两列/主从结构；列表 2 列；详情页立绘与信息左右排列；会话侧栏可折叠。 |
| Desktop | `≥1200px` | 12 栏；容器最大 1180px；哲学家列表 3–4 列；对话页固定侧栏 + 主聊天区。 |

全局要求：375/768/1024/1440 四档不得横向滚动；固定元素必须预留安全区；阅读正文 max-width 720px。

---

## 7. 五个核心页面布局

### 7.1 首页

```text
Desktop ≥1200
┌──────────────────────────────────────────────┐
│            floating glass nav                 │
├──────────────────────────────────────────────┤
│ Hero: 标题 / 副标题 / CTA       哲学肖像拼贴     │
│       “与思想史中的灵魂对话”                    │
├──────────────────────────────────────────────┤
│ 推荐哲学家 Bento：大卡 2 + 小卡 4                │
├──────────────────────────────────────────────┤
│ 热门议题：问题卡 3×2                            │
├──────────────────────────────────────────────┤
│ 登录 CTA / SEO 文案 / Footer                    │
└──────────────────────────────────────────────┘
```

移动：Hero 单列，CTA 全宽；推荐哲学家横向轻滚动或单列卡；热门议题单列。

### 7.2 哲学家列表

```text
┌─ 标题：选择一位对话者 ───────────────────────┐
│ 搜索框 + 流派/时代/地区 filter chips + sort   │
├──────────────────────────────────────────────┤
│ [哲学家卡] [哲学家卡] [哲学家卡]               │
│ [哲学家卡] [哲学家卡] [哲学家卡]               │
└──────────────────────────────────────────────┘
```

移动筛选使用横向 chip；复杂筛选收进底部抽屉；无结果展示空状态。

### 7.3 哲学家详情

```text
┌──────────────── hero/detail ────────────────┐
│  立绘  │ 姓名 / 英文名 / 流派 / 年代           │
│       │ 一句话简介 / CTA “开始对话”            │
├───────┴──────────────────────────────────────┤
│ 语录卡（font-quote + 金色细线）                │
│ 简介 / 代表著作 / 思想标签                    │
│ 推荐议题 3–5                                  │
└──────────────────────────────────────────────┘
```

移动：立绘置顶，CTA sticky bottom（游客显示“登录后对话”）。

### 7.4 议题详情

```text
┌──────────────── article ────────────────────┐
│ 面包屑 / 流派标签                             │
│ 标题：自由意志是否存在？                       │
│ intro / SEO keywords                          │
├──────────────────────────────────────────────┤
│ 正文 max 720px：问题引入→脉络→三视角→案例      │
├──────────────────────────────────────────────┤
│ 推荐哲学家 3 张选择卡                          │
│ CTA：选择一位哲学家继续讨论                    │
└──────────────────────────────────────────────┘
```

桌面右侧可放文章目录/推荐哲学家 sticky；移动目录折叠。

### 7.5 对话页

```text
Desktop ≥1200
┌────────────── session sidebar 320 ─────────┬──────── chat main ────────┐
│ 搜索会话 / 新对话                           │ Header: 哲学家 + 议题 + quota │
│ 置顶会话                                    ├───────────────────────────┤
│ 历史会话列表                                │ 消息流：左 assistant / 右 user │
│                                            │ 追问气泡 2–3                 │
│                                            │ glass input bar + stop/send  │
└────────────────────────────────────────────┴───────────────────────────┘
```

移动：Header 固定顶部；会话列表为抽屉；消息气泡最大宽 88%；输入栏 sticky bottom，适配安全区。

---

## 8. 给前端的落地约束

1. 在入口 CSS 已通过 `tailwind.css` 引入 `tokens.css`；组件只使用 Tailwind Token 类或 CSS 变量。
2. 禁止业务组件硬编码十六进制色值、阴影、圆角、动画时长。
3. 对话状态 class 建议：`message-streaming`、`message-failed`、`message-interrupted`、`message-superseded`、`streaming-caret`。
4. 关键动画 class：`animate-stream-caret`、`animate-thinking-dot`、`animate-shimmer`、`animate-card-in`、`animate-page-in`、`animate-toast-in`。
5. `prefers-reduced-motion` 已在 Token CSS 中全局降级；复杂 JS 手势也必须同步读取该偏好。
6. Dark Mode 支持 `.dark` 与 `[data-theme="dark"]`；不要简单反色。

---

## 9. 自查清单

- [x] 满足 Boss 基调：极简 × 现代 × iOS HIG 启发 × 人文沉静。
- [x] 无大面积紫蓝渐变、霓虹 glow、3D 装饰球、emoji 图标。
- [x] Design Token 语义化，CSS 变量 + Tailwind 映射均已落盘。
- [x] Light/Dark 双模式同步设计。
- [x] 关键触控目标 ≥44px，移动最小 360px。
- [x] 动画仅 transform/opacity/color/border/shadow，避免 layout 属性。
- [x] 流式光标、追问 hover、消息状态、页面/卡片/Toast 动效已标注。
- [x] 哲学家立绘规范含构图、光影、底色、尺寸、COS 命名。

---

## 10. 协作通知

@前端 📢 设计变更通知
- **变更内容**：发布 `docs/design-system.md` v1.0，并落地 Tailwind 与 CSS Token。
- **影响范围**：所有前端页面与公共组件，尤其按钮、卡片、气泡、抽屉、Toast、骨架屏。
- **需要动作**：使用 `frontend/src/styles/tokens.css` 与 `frontend/tailwind.config.js` 中的 Token；实现业务组件时不要硬编码颜色/圆角/动画时长。

@产品经理 ✅ 已完成
- **修改内容**：按 PRD/Requirements 固化首页、哲学家列表/详情、议题详情、对话页设计规范与状态视觉。
- **影响范围**：REQ-001、REQ-006~011、REQ-018~028、REQ-029~034、REQ-047、REQ-049。
- **需要验证**：请确认“人文沉静”调性、哲学家立绘规范与对话状态文案是否符合产品预期。
