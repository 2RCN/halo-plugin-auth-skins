# 套装（AuthSkin）JSON 规范

一套套装 = **布局 + 设计 token + 文案 + 额外 CSS**。它不包含表单结构，所以永远不会破坏登录逻辑。

## 1. 资源形态

作为 Halo 自定义资源存进集群时：

```yaml
apiVersion: authskins.halo.run/v1alpha1
kind: AuthSkin
metadata:
  name: my-skin              # 小写字母、数字、中划线
  labels:
    authskins.halo.run/custom: "true"   # 自定义套装会被打上这个标签
spec:
  displayName: 我的套装
  description: 一句话说明
  layout: card
  scheme: light
  tokens:
    primary: "#4ccba0"
  content:
    title: 欢迎回来
  css: |
    .halo-logo { display: none }
```

控制台「导出」拿到的就是 `{ apiVersion, kind, metadata, spec }` 这一层；「导入」既接受整份文档，也接受只有 `spec` 的对象。

## 2. spec 字段

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `displayName` | string | 画廊里显示的名字 |
| `description` | string | 一句话描述 |
| `author` | string | 作者署名，可留空 |
| `priority` | int | 排序，越小越靠前（内置套装 0 / 10 / 20 / 30 / 40 / 50） |
| `scheme` | string | 该套装面向的明暗模式：`light` / `dark` / `auto`，输出为 `body[data-at-scheme]`，缺省时按 `layout` 推断 |
| `layout` | string | 布局标识，输出为 `body[data-at-layout="..."]`。内置：`zangbai` `apple` `google` `github` `notion` `linear`，自定义可任意取值，配合自己的 `css` |
| `tokens` | map<string,string> | 设计 token，见第 3 节 |
| `darkTokens` | map<string,string> | 暗色模式下覆盖的 token；留空则用通用暗色兜底 |
| `css` | string | 追加在套装样式之后的 CSS（会被转义 `</style`） |
| `stylesheet` | string | 仅内置套装使用：`skins/xxx.css` 的 classpath 路径 |
| `content` | object | 文案，见第 4 节 |
| `tags` | string[] | 画廊里的标签 |
| `schemaVersion` | string | 文档版本，当前 `"1"` |

## 3. tokens 全表

`tokens` 的 key 有两种写法：

- **Halo 原生变量名**（会写到 `.gateway-wrapper` 上，影响 Halo 自己的控件）：
  `primary` → `--color-primary`、`secondary` → `--color-secondary`、`link` → `--color-link`、
  `text` → `--color-text`、`border` → `--color-border`、`radius` → `--rounded-base`、`radiusLg` → `--rounded-lg`
- **其他任意 key**：转成 `--at-<kebab-case>` 写在 `body.at-page` 上，例如 `cardBg` → `--at-card-bg`。
  也可以直接写 `--my-var`，会原样输出。

插件 `base.css` 认得的变量：

| token | CSS 变量 | 作用 |
| --- | --- | --- |
| `bg` | `--at-bg` | 页面底色 |
| `bgImage` | `--at-bg-image` | 页面背景图/渐变（可多层叠加） |
| `bgOverlay` | `--at-bg-overlay` | 背景遮罩强度 0–1 |
| `surface` | `--at-surface` | 容器底色 |
| `surfaceText` | `--at-surface-text` | 容器文字色 |
| `muted` | `--at-muted` | 次要文字 |
| `accent` | `--at-accent` | 强调色（链接、聚焦） |
| `cardBg` | `--at-card-bg` | 卡片背景 |
| `cardBorder` | `--at-card-border` | 卡片描边 |
| `borderSoft` | `--at-border-soft` | 输入框 / 虚线框 / 胶囊标签这类更轻的描边（1.4.0 起） |
| `cardShadow` | `--at-card-shadow` | 卡片阴影 |
| `cardBlur` | `--at-card-blur` | 卡片毛玻璃模糊半径 |
| `cardRadius` | `--at-card-radius` | 卡片圆角 |
| `cardPadding` | `--at-card-padding` | 卡片内边距 |
| `maxWidth` | `--at-max-width` | 卡片最大宽度 |
| `inputBg` | `--at-input-bg` | 输入框背景 |
| `inputRadius` | `--at-input-radius` | 输入框圆角 |
| `focusRing` | `--at-focus-ring` | 输入框聚焦光晕 |
| `labelColor` | `--at-label-color` | 表单标签色 |
| `headingColor` | `--at-heading-color` | 标题色 |
| `headingSize` | `--at-heading-size` | 标题字号 |
| `headingWeight` | `--at-heading-weight` | 标题字重 |
| `footerColor` | `--at-footer-color` | 页脚文字色 |
| `brandColor` | `--at-brand-color` | 品牌名颜色 |
| `buttonBg` | `--at-button-bg` | 主按钮背景 |
| `buttonText` | `--at-button-text` | 主按钮文字 |
| `buttonShadow` | `--at-button-shadow` | 主按钮阴影 |
| `buttonShadowHover` | `--at-button-shadow-hover` | 主按钮悬停阴影 |
| `pillHover` | `--at-pill-hover` | 底部胶囊链接悬停底色 |
| `panel` | `--at-panel` | 分栏布局左面板背景 |
| `panelImage` | `--at-panel-image` | 分栏布局左面板背景图 |
| `pagePadding` | `--at-page-padding` | 页面内边距 |
| `fontFamily` | `--at-font-family` | 字体栈 |

> 值里出现 `{ } < > ;` 或换行会被剥掉，避免破坏样式表；DIY 表单里的颜色/渐变/URL 还会额外校验格式。

## 4. content 字段

| 字段 | 说明 |
| --- | --- |
| `brandName` | 品牌名；填了就替换顶部 Halo 标志所在的品牌区 |
| `logoUrl` | 品牌 Logo 地址；只填 `brandName` 时默认用 `/images/logo.png` |
| `badge` | 面板上的小徽章文字 |
| `title` | 表单上方主标题 |
| `subtitle` | 表单上方副标题 |
| `panelTitle` | 分栏布局左面板标题 |
| `panelText` | 分栏布局左面板正文 |
| `footer` | 页面底部文案 |

所有文案都会被 HTML 转义，支持纯文本，不支持 HTML。

## 5. CSS 组合顺序

样式表按下面的顺序拼接，**后写的赢**：

```
skins/base.css        # 所有套装共用：把原生 DOM 皮肤化
套装 stylesheet/css   # 布局专属样式
tokens                # 设计变量（含 darkTokens）
DIY 覆盖              # 设置页的微调
自定义 CSS            # diy.customCss，最后追加
```

写自定义样式时，选择器以 `body.at-page` 开头即可，例如：

```css
body.at-page .halo-form-wrapper { gap: 1.4em }
body.at-page[data-at-layout="split"] .at-panel { border-radius: 28px }
```

可用的结构性标记：

| 选择器 | 含义 |
| --- | --- |
| `body.at-page` | 换装页面的根（只在这个页面上生效） |
| `body[data-at-layout="..."]` | 当前布局 |
| `body[data-at-scheme="light\|dark\|auto"]` | 明暗方案 |
| `body.at-hide-language` / `.at-hide-social` / `.at-hide-signup-notice` | DIY 里勾了「隐藏」 |
| `.at-brand` / `.at-brand-logo` / `.at-brand-name` | 注入的品牌区 |
| `.at-head` / `.at-title` / `.at-subtitle` | 注入的标题区 |
| `.at-panel` / `.at-panel-badge` / `.at-panel-title` / `.at-panel-text` | 分栏左面板 |
| `.at-footer` | 注入的页脚 |
| `.gateway-wrapper` / `.halo-form-wrapper` / `.halo-form` | Halo 原生结构（保持不动） |

## 6. 最小示例：一个纯色主题

```json
{
  "spec": {
    "displayName": "海盐蓝",
    "description": "浅蓝底 + 深海蓝按钮",
    "layout": "card",
    "tokens": {
      "primary": "#2563eb",
      "bg": "#eef4ff",
      "bgImage": "radial-gradient(60vw 40vw at 10% 0%, #dbeafe, transparent 60%)",
      "cardBg": "#ffffff",
      "cardRadius": "24px",
      "cardShadow": "0 30px 70px -40px rgba(37,99,235,.55)",
      "buttonBg": "#2563eb",
      "buttonText": "#ffffff",
      "inputRadius": "12px",
      "focusRing": "rgba(37,99,235,.28)"
    },
    "content": {
      "brandName": "海盐小站",
      "title": "欢迎回来",
      "subtitle": "登录后继续阅读",
      "footer": "© 2026 海盐小站"
    },
    "css": "body.at-page .halo-logo{display:none}"
  }
}
```

把这段 JSON 粘进控制台「导入套装」，即可在画廊里看到并一键应用。
