# 登录注册美化 · zb-auth-skins

给 Halo 的 **登录 / 注册 / 退出 / 找回密码 / 两步验证** 页面一键换装的插件：内置 6 套套装（藏白同款 + 5 套大厂风），支持深度 DIY、复制改造、导入导出，应用一次就生效。

> 一句话：**只换皮肤，不动登录逻辑。** 表单、CSRF、验证码、两步验证、第三方登录全部保持 Halo 原生实现，插件只在响应里追加样式与少量装饰块。

仓库：[2RCN/halo-plugin-auth-skins](https://github.com/2RCN/halo-plugin-auth-skins) · 问题反馈：[Issues](https://github.com/2RCN/halo-plugin-auth-skins/issues) · 作者：[藏白](https://zangbai.com)

---

## 为什么这么设计

Halo 2.20 起，认证页由服务端渲染（`/login`、`/signup`、`/password-reset/**`、`/challenges/two-factor/**`），表单提交、跳转、错误提示都耦合在这套模板和脚本里。**整页重写**看着自由，但任何一个字段名、隐藏域或错误分支漏掉，用户就登不进来。

本插件的做法是：

1. 实现扩展点 `run.halo.app.security.AfterSecurityWebFilter`（@since 2.18），在 Security 过滤器链末尾拿到已经渲染好的 HTML；
2. 缓冲响应 → 注入 `<style>`、`data-*` 标记、少量装饰 DOM（品牌区 / 标题 / 页脚）；
3. 任何异常都 `onErrorResume` 回退成原生页面。

因此：**皮肤写崩了，最差也是回到原生登录页，不会登录失败。**

## 功能

| 能力 | 说明 |
| --- | --- |
| 一键换装 | 控制台画廊点「应用」即生效，不需要改主题、不需要重启 |
| 6 套内置套装 | 藏白同款 / 极简白·Apple / 云雾白·Google / 夜航黑·GitHub / 纸页白·Notion / 暗紫光·Linear |
| DIY 微调 | 主色、强调色、背景（纯色 / 渐变 / 图片 + 遮罩）、圆角、内容宽度、间距密度、标题字号、字体（含自定义字体栈与 Web 字体地址）、文案、明暗模式、语言切换 / 返回网站 / 第三方登录 / 注册引导 的显隐、**任意 `--at-*` 变量覆盖**、自定义 CSS |
| 默认收口 | 语言切换与「返回网站」默认不显示，需要时再打开 |
| 套装管理 | 内置套装只读 → 「复制」生成可编辑副本 → 改 token / 文案 / CSS |
| 导入导出 | 导出成一份 JSON 分享给别人，或粘贴 JSON 导入 |
| 生效页面可选 | 登录、注册、退出、找回密码、两步验证分别开关 |
| 实时预览 | 画廊里每张卡片是一个 iframe，用的是后端渲染的真实套装 CSS |
| 兼容暗色 | 套装可带 `darkTokens`；没有的走通用暗色兜底 |

## 内置套装

![六套内置套装](docs/preview-grid.png)

| id | 名称 | 布局 | 风格 |
| --- | --- | --- | --- |
| `zangbai` | 藏白同款 | zangbai | 纯白纸面 + 1px 细虚线框 + 小号灰字标签 + 黑底白字按钮，页脚一枚绿色状态点（照 zangbai.com 的调子做的） |
| `apple` | 极简白 · Apple | apple | 没有卡片，超大黑色标题压在留白里，浅灰底、12px 圆角输入框，只有一点 Apple 蓝 |
| `google` | 云雾白 · Google | google | Material 3：28px 大圆角白卡 + 1px 描边，Google 蓝胶囊按钮，常规字重标题 |
| `github` | 夜航黑 · GitHub | github | `#0d1117` 深底 + 细描边卡片 + 实心绿按钮 + 蓝色链接，工程感 |
| `notion` | 纸页白 · Notion | notion | 白纸、无卡片、细线分区，字重压得很重，黑色小圆角按钮 |
| `linear` | 暗紫光 · Linear | linear | 近黑底 + 紫色光晕、半透明磨砂卡片、冷白细线与渐变紫按钮 |

六套都是**纯 CSS**，没有外链图片，装好即用；`data-at-scheme` 由套装自己声明（`github` / `linear` 固定深色）。

真机实拍（Halo 2.28.1，1440×900，逐套调用接口切换后匿名访问 `/login`）：

| 藏白同款 | 极简白 · Apple |
| --- | --- |
| ![藏白同款](docs/live-login-zangbai.png) | ![Apple](docs/live-login-apple.png) |

| 云雾白 · Google | 夜航黑 · GitHub |
| --- | --- |
| ![Google](docs/live-login-google.png) | ![GitHub](docs/live-login-github.png) |

| 纸页白 · Notion | 暗紫光 · Linear |
| --- | --- |
| ![Notion](docs/live-login-notion.png) | ![Linear](docs/live-login-linear.png) |

注册页（藏白同款）与手机端（暗紫光 · Linear，390×780）：

| 注册页 | 手机 |
| --- | --- |
| ![注册页](docs/live-signup-zangbai.png) | ![手机](docs/live-mobile-linear.png) |

## DIY：从「改一点」到「全放开」

设置里的「DIY 微调」是叠在所选套装之上的一层，不需要新建套装即可改：

| 层级 | 能改什么 |
| --- | --- |
| 配色 | 主色（同时改按钮底色、链接、焦点描边）、强调色，另可单独指定**卡片底色 / 输入框底色 / 边框与分割线颜色 / 按钮文字色** |
| 背景 | 纯色 / 渐变，或**从附件库选图片** + 0–100 的遮罩强度 |
| 形状 | 圆角（0–40px，同时改输入框与卡片） |
| 版式 | 内容宽度（18–40em）、间距密度（紧凑 / 宽松）、标题字号（小 / 中 / 大 / 特大） |
| 字体 | 系统无衬线 / 衬线 / 等宽 / 圆润 / 自定义字体栈，另可填 Web 字体 CSS 地址 |
| 文案与素材 | 品牌名、**Logo（从附件库选图）**、标题、副标题、页脚 |
| 明暗 | 跟随套装 / 始终浅色 / 始终深色 / 跟随系统 |
| 元素显隐 | 语言切换、返回网站、第三方登录、注册引导 |
| 兜底 | **高级变量覆盖**（一行一个 `--at-*:值`）+ **自定义 CSS** |

最后两项是真正的开放口：`--at-*` 变量覆盖了套装和上面所有表单项，自定义 CSS 再往上盖一层，排列顺序是 `base.css → 套装 css → 套装 token → 暗色 token → DIY → 变量覆盖 → 自定义 CSS`，越靠后越优先。

下图是同一套「藏白同款」只改 DIY 的效果（宽度 30em、宽松密度、特大衬线标题、玫红主色与按钮、改了文案与页脚）：

![DIY 效果](docs/diy-example.png)

1.4.0 补的四项配色与附件库选图，在控制台里长这样（左：DIY 表单；右：同一套「藏白同款」只改 DIY 后的登录页）：

![DIY 表单](docs/live-1.4-diy-form.png)

![DIY 后的登录页](docs/live-1.4-diy-login.png)

侧栏入口与设置深链（点画廊里的「插件设置」直达「基础设置」）：

![侧栏与设置页](docs/live-1.4-console.png)

## 安装

```bash
# 1. 构建（需要 JDK 21、Node 20+、pnpm 9+）
./gradlew build

# 2. 产物
ls build/libs/zb-auth-skins-1.4.0.jar
```

把 jar 上传到 Halo 后台「插件 → 安装」，启用后左侧菜单「外观 → 登录注册美化」。

Docker 部署也可以直接丢进插件目录：

```bash
docker cp build/libs/zb-auth-skins-1.3.0.jar halo:/root/.halo2/plugins/
# 重启容器，或在后台「插件 → 重新加载」
```

## 使用

1. 打开「外观 → 登录注册美化」，画廊里是全部套装，卡片中的 iframe 就是真实渲染效果；
2. 点「应用」→ 立刻生效，去 `/login` 刷新即可看到；
3. 想改：点「复制」得到一份自定义副本 → 点「编辑」改 `tokens`（配色/圆角/间距）、`content`（文案）、`css`（追加样式）；
4. 想分享：点「导出」拿到 JSON，别人在「导入套装」里粘贴即可；
5. 只想要轻量微调：进「插件设置 → DIY 微调」，打开「启用 DIY 微调」，改主色 / 背景 / 文案，不必新建套装。

## 构建与开发

```bash
export JAVA_HOME=/path/to/jdk-21

./gradlew compileJava      # 只编后端
./gradlew test             # 单元测试（注入器、CSS 渲染、套装解析、路径映射）
./gradlew build            # 后端 + 前端 + 打包 jar
./gradlew exportPreviews   # 把内置套装渲染成静态 HTML 到 build/preview，浏览器直接看效果
./gradlew haloServer       # 用 devtools 起一个本地 Halo 调试
```

前端在 `ui/`，是一个独立的 pnpm 工程，产出 **IIFE 格式的 console bundle**（`ui/build/dist` → `build/resources/main/console`），所以 Halo 2.20 到最新 2.x 都能加载：

```bash
cd ui
pnpm install
pnpm build     # 产物在 ui/build/dist
```

## 目录结构

```
src/main/java/run/halo/authskins/
├── AuthSkinsPlugin.java          # 插件生命周期：注册/注销 AuthSkin scheme
├── skin/
│   ├── AuthSkin.java             # 扩展模型 @GVK authskins.halo.run/v1alpha1
│   ├── BundledSkins.java         # 读取 classpath:skins/*.json
│   ├── SkinRepository.java       # 内置优先、自定义兜底、copyOf
│   ├── SkinService.java          # 画廊/应用/复制/导入/导出/更新/删除
│   ├── CssRenderer.java          # base.css → 套装 css → token → DIY → 自定义 CSS
│   └── SkinDefinition.java
├── settings/
│   ├── AuthSkinsSettings.java    # 宽松解析设置表单
│   └── SettingsStore.java        # ConfigMap zb-auth-skins-config 读写（带乐观锁重试）
├── web/
│   ├── AuthPageWebFilter.java    # AfterSecurityWebFilter，装饰 GET 响应
│   ├── AuthHtmlInjector.java     # 纯函数注入（可单测）
│   ├── PreviewRenderer.java      # 用模拟 DOM 渲染预览
│   └── SkinEndpoint.java         # /apis/authskins.halo.run/v1alpha1/**
└── util/SafeValues.java          # 颜色/渐变/URL/字体/CSS 校验

src/main/resources/
├── plugin.yaml                   # name: zb-auth-skins, requires >=2.20.0
├── extensions/settings.yaml      # 三组设置表单：basic / diy / advanced
├── extensions/role-template.yaml # 权限 plugin:zb-auth-skins:manage
└── skins/                        # 6 套套装（json 描述 + css 实现）与 base.css

ui/src/
├── index.ts                      # definePlugin：菜单 + 路由 /auth-skins
├── api.ts                        # 控制台 API 封装
└── views/SkinsView.vue           # 套装画廊、预览、应用/复制/编辑/导入/导出
```

## REST API

前缀：`/apis/authskins.halo.run/v1alpha1`，写操作需要 `plugin:zb-auth-skins:manage` 权限（依赖 Halo 的「管理插件」角色）。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/skins` | 画廊数据：套装列表 + 当前套装 + 开关状态 |
| POST | `/skins/{name}/activate` | 应用套装 |
| POST | `/skins/{name}/duplicate?displayName=` | 复制成可编辑副本 |
| POST | `/skins` | 导入套装（请求体为套装 JSON） |
| PUT | `/skins/{name}` | 更新自定义套装（`{ "spec": {...} }`） |
| DELETE | `/skins/{name}` | 删除自定义套装（内置套装拒绝删除） |
| GET | `/skins/{name}/export` | 导出套装 JSON |
| GET | `/preview/{name}?diy=true\|false` | 预览页（`text/html`，控制台 iframe 用） |

套装 JSON 的字段、token 全表与示例见 **[docs/skin-spec.md](docs/skin-spec.md)**。

## 兼容性

- Halo **>= 2.20.0**（编译基线 `run.halo.tools.platform:plugin:2.25.0`）
- 对 2.20.0 做了**静态兼容核对**：用到的核心 API（`AfterSecurityWebFilter`、`ListOptions`、`ReactiveExtensionClient.listAll(Class, ListOptions, Sort)`/`fetch`/`create`/`update`/`delete`、`SchemeManager.register|unregister`、`Scheme.buildFromType`、`@GVK`、`BasePlugin`、`PluginContext`）都在 2.20.0 的 `api-2.20.0.jar` 中存在且签名一致；控制台侧 2.20 也仍然导出 `HaloConsoleShared.definePlugin`，legacy `console/` 形态可加载。
- **仍未在 2.20 真机跑通**：本机只有 JDK 21，而 Halo 2.20.0 自身在 JDK 21 下渲染 `/login` 会死循环（空插件、全新工作目录里 `/login` 返回 712 KB、`login-form` 重复 12260 次），属于 Halo 2.20 与 JDK 21 的兼容问题，与本插件无关。上架前建议作者用 JDK 17 起一个 2.20 实例复核一遍；若复核不通过，把 `plugin.yaml` 的 `requires` 提到实际验证过的最低版本即可。
- Java 21（编译与运行）
- Halo 未设置 CSP，因此内联 `<style>` 可正常生效
- 不依赖任何主题；主题若自己实现了登录页模板（同名模板覆盖），本插件不会介入
- 1.3.0 在 Halo **2.28.1** 上跑通了完整链路：插件启用 → `/login` 与 `/signup` 注入 → 接口逐套切换 6 套套装 → 页面样式随之变化、语言切换与返回网站均不再出现（见上方实拍图）

## 与「登录工坊」的区别

| | 登录注册美化（本插件） | 登录工坊 |
| --- | --- | --- |
| 做法 | 装饰原生页面（注入 CSS/装饰 DOM） | 接管渲染、自绘页面 |
| 登录逻辑 | 完全复用 Halo | 需要自行实现/适配 |
| 最低版本 | 2.20 | 2.28 |
| 风险面 | 皮肤崩了 → 回退原生页 | 渲染逻辑出错 → 可能登不进来 |
| 自由度 | 受原生 DOM 结构约束 | 可任意布局 |

两者不是替代关系：想要「完全不同的一页」用登录工坊；想要「安全地换外观、随时回退」用本插件。

## 标识说明

| 项 | 值 |
| --- | --- |
| 插件 ID（`metadata.name`） | `zb-auth-skins` |
| 显示名 | 登录注册美化 |
| 作者 / 网站 | 藏白 / https://zangbai.com |
| 设置表单 | `zb-auth-skins-settings` |
| 配置存储 | ConfigMap `zb-auth-skins-config` |
| 权限模板 | `role-template-zb-auth-skins-manage`（UI 权限 `plugin:zb-auth-skins:manage`） |
| API 组 | `authskins.halo.run/v1alpha1`（稳定不变，套装数据不会因改 ID 失效） |

1.1.0 起插件 ID 由 `auth-skins` 改为 `zb-auth-skins`。Halo 把插件 ID 当唯一主键，所以升级时应**先卸载旧插件再安装新 jar**，不要指望「覆盖安装」。旧插件里自己复制/导入过的套装存在旧的 ConfigMap（`auth-skins-config`）与旧的自定义 `AuthSkin` 里，需要的话可先导出套装 JSON，装好新版后再导入一次。

## 常见问题

**启用时报 `No qualifying bean of type 'com.fasterxml.jackson.databind.ObjectMapper'`**

1.0.0 的 `SettingsStore` 注入了 `ObjectMapper`，但 Halo 的插件上下文并不发布这个 bean，导致插件启动失败。1.0.1 起插件自己持有 Jackson 实例（`util/Json`），不再依赖任何 Halo 内部 bean；`PluginContextWiringTest` 用一个只注册 `ReactiveExtensionClient` / `SchemeManager` / `PluginContext` 的 Spring 上下文专门守住这条底线。

升级方式：先卸载旧插件，再上传 1.4.0 的 `zb-auth-skins-1.4.0.jar` 安装启用。

**升级到 1.3.0 后，之前自己复制/导入的套装还在吗**

在。自定义套装是 `AuthSkin` 资源，与内置套装互不影响；只有「当前套装」若原来指向已删除的内置 id，会自动回退到藏白同款。

**插件已启用、没有报错，但登录页一点变化都没有**

1.1.0 有三条缺陷，都会让插件「装了等于没装」，1.1.1 已修复：

- 内置套装在插件 jar 里找不到。`BundledSkins` 用默认的 `PathMatchingResourcePatternResolver()` 扫 `classpath*:skins/*.json`，它取的是线程上下文类加载器；Halo 在 Netty 请求线程上渲染页面，那个类加载器是主程序而不是插件，于是扫出 0 套套装，插件退化成一套空皮肤（日志里是 `Loaded 0 bundled auth skins`）。现在显式传入 `BundledSkins.class.getClassLoader()`。
- 注入代码没被执行。Thymeleaf 渲染登录页时走的是 `writeAndFlushWith`（分块 flush），而装饰器只重写了 `writeWith`，`ServerHttpResponseDecorator` 的默认 `writeAndFlushWith` 会直接转发给底层响应，注入被完全跳过。现在两个方法都覆盖，并加了 `SkinResponseDecoratorTest` 把两条写入路径都钉住。
- 控制台点「应用」报 500。所有 REST 端点都在报 `Name for argument of type [java.lang.String] not specified ... Ensure that the compiler uses the '-parameters' flag`。插件编译时没有保留参数名，而 Spring 6.1 之后 `@PathVariable` / `@RequestParam` 是按类文件里的参数名解析的。现在 `build.gradle` 里加了 `options.compilerArgs << "-parameters"`。

想自查是否生效：浏览器打开 `/login`，查看页面源码，出现 `<style id="auth-skins-style">` 或 `<body ... data-auth-skins="1">` 就说明生效了。

**插件详情里「权限模板」显示「无」**

角色模板是在插件**成功启动**后由 Halo 同步成 Role 的。启动失败（如上面那条 `ObjectMapper` 报错）时自然没有角色模板，表现为「无」，控制台里的管理菜单也会因缺少权限而进不去。插件能正常启动后刷新页面即可看到 `role-template-zb-auth-skins-manage`。

## 更新记录

**1.4.2**

- 补回 `repo` / `issues`：`https://github.com/2RCN/halo-plugin-auth-skins` 与其 Issues 地址，插件详情页的「源码仓库 / 问题反馈」变成可点链接（1.4.1 里为避免空串坏链，这两个键是删掉的）。
- 仓库地址与 README、`plugin.yaml`、`docs/market-checklist.md` 三处对齐；除此之外无代码改动。
- 真机复验（Halo 2.28.1）：卸载 1.4.1 → 安装 1.4.2 → 启用 → `/login` 正常注入，`spec.repo` 在插件对象上可见。

**1.4.1（应用市场上架前的规范整改）**

按 [halo-dev/dev-skills](https://github.com/halo-dev/dev-skills) 的 Halo 插件开发规范与官方《插件发布验收清单》《应用市场审核指南》自查后修正：

- **清单**：删掉 `spec.enabled: true`（这是安装后的运行时状态，源清单不应声明，否则重装/升级时会与数据库里的值打架）；删掉 `repo: ""` / `issues: ""` 两个空串（会在详情页渲染成打不开的「空链接」，没有仓库就不写这两个键）；license 链接统一到 `https://opensource.org/license/mit`。
- **权限最小化**：角色模板拆成两条——`role-template-zb-auth-skins-view`（只读：看套装、看预览）与 `role-template-zb-auth-skins-manage`（启用/复制/导入/删除/改 CSS），后者 `dependencies` 依赖前者与核心的 `role-template-manage-plugins`（已核对 2.20/2.28 核心都存在该模板）。
- **控制台页面支持深色模式**：控制台页面的配色从写死的 slate 色板改为页面级 CSS 变量（`--as-*`），并跟随 `[data-theme=dark]`（老版本用 `.dark`）与 `prefers-color-scheme` 切换；暗色下卡片、边框、提示条、按钮、危险操作都重新取值，不再出现「后台是深色、插件页是白板」。
- 真机复验（Halo 2.28.1）：1.4.1 安装 → 启用 → 启动成功（`STARTED`）→ 侧栏入口、画廊、`/login` 注入、两条角色模板注册均正常；33 个单测全绿。

**1.4.0**

修复控制台实测反馈的四个问题，并把 DIY 真正接到看得见的地方：

- **「启用 DIY 微调」点了没反应**：以前主色只写到 `--color-primary` / `--at-accent`，而各套装的按钮底色取的是 `--at-button-bg`，所以改主色肉眼无变化。现在主色同时落到按钮底色，强调色同时落到链接与焦点描边；另新增「卡片底色 / 输入框底色 / 边框与分割线颜色 / 按钮文字色」四个取色器，藏白同款里原先写死的 `#9b9b9b`、`#ececec`、`#6f6f6f` 也改成走变量，DIY 才能真正盖住它们。开关的说明也写清楚了：只开开关不改外观，填了哪项才生效哪项。
- **填了 Logo 地址没反应**：藏白同款的 CSS 里有一条早期留下的 `body.at-page .at-brand-logo{display:none}`，现在删掉并给了尺寸与圆角；同时 Logo 改为走 `SafeValues.url` 校验（接受 `/upload/...` 这类站内相对路径与 http(s)），`BundledSkinsTest.neverHidesBrandLogo` 防止再被藏回去。
- **Logo / 背景图改为从附件库选**：`logoUrl` 与新增的 `backgroundImage` 都换成 `$formkit: attachment`（`accepts: image/*`，预览 4rem / 6rem），直接点「+」从附件库挑图，不用再手抄地址。
- **侧栏入口不再挤在「菜单」下面**：给菜单项补了图标（`IconAuthSkin`）并把 priority 提到 1，在「外观」组里与「主题」「菜单」同级、排在最前。Halo 控制台的侧栏分组是固定的五个（仪表盘 / 内容 / 外观 / 系统 / 工具），插件无法自建分组，所以不会另开一级目录。
- **「插件设置」没跳到基础设置**：原按钮链接写的是 `/console/plugins/auth-skins`（旧插件 id，且落在「详情」）。Halo 控制台的插件设置用 `?tab=<分组>` 切标签，现在改为 `/console/plugins/zb-auth-skins?tab=basic`，点开直接到「基础设置」。
- 画廊页新增提示条：DIY 开启时会显示「DIY 微调已开启：当前套装上叠加了插件设置里填过的配色与排版」，后端 `GalleryState` 增加 `diyEnabled` 字段。
- 真机复验（Halo 2.28.1，端口 8090）：逐项用控制台保存一次再看 `/login`，确认按钮变玫红、卡片底色变 `#fafafa`、边框变 `#dddddd`、标题文案改动即时生效、附件路径的 Logo 正常显示；33 个单测全绿。

**1.3.0**

- 套装重做：删除原有 10 套，内置改为 **藏白同款 + 5 套流行大厂风**（Apple / Google / GitHub / Notion / Linear），全部纯 CSS、无外链资源；
- 按 zangbai.com 的风格做了 `zangbai`：纯白底、1px 细虚线框、小号灰字标签、黑底白字主按钮、胶囊形第三方登录、页脚绿色状态点；
- **语言切换与「返回网站」默认移除**：不再依赖 DIY 开关，样式层直接隐藏；想恢复可在设置里打开「显示语言切换 / 显示「返回网站」」；
- 品牌区不再回退 Halo 自带 logo：套装没配 `logoUrl` 时只显示字标，避免出现「Halo 图标 + 站点名」；
- DIY 开放度提高：新增**内容宽度（em）**、**间距密度（紧凑 / 宽松）**、**标题字号（小 / 中 / 大 / 特大）**、**任意 `--at-*` 变量覆盖**（一行一个），保留主色 / 强调色 / 背景 / 圆角 / 字体 / 文案 / 明暗模式 / 自定义 CSS；
- 修复**登录页标题不渲染**：注入样式里 base.css 的注释含有 `<h1 class="form-title">`，被注入器误当成页面原生标题，导致只加了类、没有插入标题块。现在标题查找只在 `<body>` 内进行，且样式最后再注入（`AuthHtmlInjectorTest.ignoresMarkupInsideStylesheet` 钉住）；
- 修复注册/找回密码页原生标题与第一个字段贴太近（补 `h1.form-title` 下间距），表单最后一个 `.form-item` 不再多余留白；
- `DEFAULT_SKIN` 与回退套装改为 `zangbai`：老用户若还选着已删除的套装 id，会自动落到藏白同款；
- 插件元数据：`homepage` 填写 https://zangbai.com，作者藏白；版本 1.3.0；30 个单测全绿。

**1.2.0**

- 新增 4 套「大气」套装：苍穹（深空光束）、墨山（宣纸泼墨）、鎏金（黑金细线）、赤霞（黄昏山脊），插件设置里的「当前套装」同步可选；
- 修复 `/signup`、找回密码等页面出现**两个标题**的问题：这些页面本身带有 `<h1 class="form-title">注册</h1>`，现在改为给原生标题加上 `at-title` 类沿用套装样式，不再额外插入标题，页面文案也随之正确（注册页显示「注册」而不是「欢迎回来」）；
- 补 `AuthHtmlInjectorTest.reusesNativeTitle`，把这条行为钉住。

**1.1.1**

- 修复「插件启用但登录页无变化」的三条缺陷（类加载器、`writeAndFlushWith`、`-parameters`），详见上面的常见问题。

## 已知限制

- 只覆盖 Halo 原生认证页；主题自绘的登录页不受影响；
- 卡片预览用模拟 DOM 渲染（`PreviewRenderer`），不是真实登录会话，所以看不到错误提示等运行时状态；
- 不改变表单字段和认证流程（这是设计取舍，不是缺陷）；
- 内置套装只读，改内置套装需要先「复制」。

## 数据与卸载

- 数据只有两类：`AuthSkin` 自定义模型对象（复制/导入出来的套装）与配置 ConfigMap `zb-auth-skins-config`（基础设置 + DIY + 高级）；都保存在 Halo 自己的数据库里。
- **停用**：`stop()` 只反注册 `AuthSkin` scheme，不动数据；重新启用后套装和配置都在。
- **卸载**：Halo 会移除插件自身的资源与 `AuthSkin` 模型对象；`zb-auth-skins-config` 属于插件配置，随插件一并清理。因此卸载前请先在画廊「导出」需要保留的套装（导出的 JSON 可以再导入到别的站点）。
- 不采集任何用户数据、不发外部请求：套装 CSS 全部内置，只有你自己在设置里填了「字体 URL / 背景图 / Logo」才会去加载对应地址。

## License

MIT
