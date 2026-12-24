# 上架 Halo 应用市场 · 自查清单

对照 [halo-dev/dev-skills](https://github.com/halo-dev/dev-skills)（`halo-plugin-dev`）的技术约束、官方《插件发布验收清单》与《应用市场审核指南》整理。**结论：1.4.1 具备提交条件，但提交前必须补齐「作者侧待办」里的 2 项；另有 1 项需作者在 JDK 17 下复核。**

## 一、结论速览

| 分类 | 结论 | 说明 |
| --- | --- | --- |
| 清单与元数据 | ✅ 已整改 | 去掉运行时状态 `enabled`、空 `repo`/`issues`；`version`、`logo`、`settingName`、`configMapName`、`license` 齐全 |
| 权限与角色 | ✅ 已整改 | 拆成 view / manage 两条角色模板，最小权限；依赖的核心角色模板已核对存在 |
| 鉴权边界 | ✅ 通过 | 匿名访问插件全部端点均 302 到登录；无匿名可读配置、无越权写入 |
| 登录流程安全 | ✅ 通过 | 只装饰 `GET` 的 5 个认证页响应，不接管认证；异常一律回退 Halo 原生页 |
| 稳定性 | ✅ 通过 | 过滤器路径白名单 + `onErrorResume` 兜底；2.28.1 真机安装→启用→注入全链路通过 |
| 兼容性 | ⚠️ 待复核 | 2.20.0 的 API 已静态核对通过；真机复核受 Halo 2.20.0 在 JDK 21 下的渲染缺陷阻塞（见第四节） |
| 控制台一致性 | ✅ 已整改 | 页面配色改为变量并支持深色模式（`[data-theme=dark]` / `.dark` / `prefers-color-scheme`） |
| 设置项 | ✅ 通过 | 全部走 `settings.yaml` + `$formkit`；Logo/背景图用 `attachment` 从附件库选择 |
| 数据与卸载 | ✅ 通过 | 停用不删数据，卸载清理插件配置；README 已写明导出建议 |
| 文档与支持 | ⚠️ 待推送 | 1.4.2 已填 `repo` / `issues`；仓库尚未创建，推送后链接才有效 |
| 体积与产物 | ✅ 通过 | JAR 346 KB，无测试类、无 `docs/`、无截图等非分发文件 |

## 二、已完成的整改（1.4.1）

1. `plugin.yaml`
   - 删除 `spec.enabled: true`：`enabled` 是安装后的运行时状态，源清单里声明会在升级/重装时与库中值冲突。
   - 删除 `repo: ""` / `issues: ""`：空串会在插件详情渲染成打不开的空链接；没有仓库就不写。
   - `license.url` 统一为 `https://opensource.org/license/mit`。
2. `extensions/role-template.yaml`
   - 新增 `role-template-zb-auth-skins-view`：`authskins` = `get,list`；`skins`/`preview` = `get,list`；UI 权限 `plugin:zb-auth-skins:view`。
   - `role-template-zb-auth-skins-manage` 收窄为 `authskins`、`skins` 的写操作，`dependencies` = `role-template-manage-plugins` + `role-template-zb-auth-skins-view`。
   - 已核对：`role-template-manage-plugins` / `role-template-view-plugins` 在 Halo 核心 `BOOT-INF/classes/extensions/role-template-plugin.yaml` 中存在；2.28.1 真机上 `GET /api/v1alpha1/roles` 能查到本插件两条模板。
3. 控制台画廊页深色模式
   - `.as-page` 上声明 `--as-fg / --as-strong / --as-muted / --as-line / --as-surface / --as-fill / --as-accent / --as-danger* / --as-warn*` 等变量，替换全部写死的 slate 色值。
   - 暗色取值挂在 `[data-theme='dark'] .as-page`、`.dark .as-page` 与 `@media (prefers-color-scheme: dark)`（排除 `[data-theme='light']`），与 Halo 控制台的 `document.documentElement.dataset.theme` 对齐。

## 三、审计证据

**鉴权边界**（2.28.1，未登录会话）

```
302 /api/v1alpha1/configmaps/zb-auth-skins-config
302 /api/v1alpha1/configmaps/system-email-config     # 对照组，同样 302
302 /apis/authskins.halo.run/v1alpha1/skins
302 /apis/authskins.halo.run/v1alpha1/preview/zangbai
302 /apis/authskins.halo.run/v1alpha1/skins/zangbai/activate
```

**过滤器作用面**（`AuthPageWebFilter`）：仅 `GET` + `/login`、`/signup`、`/logout`、`/password-reset*`、`/challenges/*` 进入装饰分支，其余直接 `chain.filter`；`cssRenderer`/`injector` 任一环节异常由 `onErrorResume` 吞掉并回退原生响应。

**生命周期**（`AuthSkinsPlugin`）：`start()` 只 `schemeManager.register(AuthSkin.class)`；`stop()` 只 `unregister(Scheme.buildFromType(AuthSkin.class))`，不删数据。

**自定义 CSS 注入**：`CssRenderer.sanitize()` → `SafeValues.styleSheet()`，URL 与颜色值经 `SafeValues.url()` / 白名单校验，套装 CSS 长度上限 `MAX_CSS_LENGTH`、名称长度上限 `MAX_DISPLAY_NAME_LENGTH`，导入时由服务端生成 `metadata.name`（不接受客户端传入的名字）。

**产物**（`zb-auth-skins-1.4.1.jar`，346 KB）

```
plugin.yaml, logo.png
extensions/{settings.yaml, role-template.yaml}
skins/{base.css, zangbai|apple|google|github|notion|linear.{css,json}}
run/halo/authskins/**（16 个类）
console/{main.js, style.css}        # legacy 形态，兼容 2.20+
META-INF/{MANIFEST.MF, ...}
```

无 `*Test.class`、无 `docs/`、无预览截图；`MANIFEST.MF` 里 `Plugin-Main-Class: run.halo.app.plugin.BasePlugin`、`Implementation-Title: zb-auth-skins`，版本号由 `plugin.yaml` 的 `spec.version: 1.4.1` 提供。

**测试**：`./gradlew build` → 33 个单测、0 失败。

**真机**：Halo 2.28.1，安装 → 启用 → `phase=STARTED` → `/login` 注入 `at-page`/`auth-skins-style` → 控制台画廊（浅色/深色）与套装切换正常。

## 四、需要作者决定或补充

1. **代码仓库与问题反馈地址** —— 1.4.2 已填，等仓库上线
   `plugin.yaml` 写的是 `https://github.com/2RCN/halo-plugin-auth-skins` 与 `.../issues`（对应 1.4.2）。仓库**已存在但为空且为私有**（GitHub API 返回「Git Repository is empty」，匿名访问仓库列表里也看不到它），因此当前访问是 404、市场判「链接不可用」。按仓库里的 `PUSH.md` 两步处理：改成 public + 上传源码，链接即生效。
2. **市场展示素材**
   需要 1 张封面（建议 16:9）与 3–5 张 1440×900 截图：控制台画廊、藏白同款登录页、另外 2–3 套大厂风、设置页 DIY。仓库 `docs/` 里已有 `preview-grid.png`、`live-*.png` 可挑选。
3. **2.20 下限复核（建议）**
   静态核对已通过（`api-2.20.0.jar` 中 `AfterSecurityWebFilter`、`ListOptions`、`listAll(Class, ListOptions, Sort)`、`SchemeManager.unregister(Scheme)`、`Scheme.buildFromType`、`@GVK`、`BasePlugin`、`PluginContext` 均存在且签名一致；2.20 控制台仍导出 `HaloConsoleShared.definePlugin`）。
   但本机只有在 JDK 21，Halo 2.20.0 在 JDK 21 下自身就会把 `/login` 渲染成死循环（全新工作目录、未装任何插件，`/login` 返回 712 KB、`login-form` 重复 12260 次），因此无法在本机完成 2.20 真机验证。建议用 JDK 17 起一个 2.20 实例装一次 1.4.1：注入正常则保持 `requires: ">=2.20.0"`；异常则把 `requires` 提到实际通过的最低版本（如 `>=2.28.0`）。

## 五、复核命令

```bash
# 构建 + 单测
export JAVA_HOME=/path/to/jdk-21
./gradlew build --offline

# 匿名边界（应全部 302 到 /login）
for u in /api/v1alpha1/configmaps/zb-auth-skins-config \
         /apis/authskins.halo.run/v1alpha1/skins \
         /apis/authskins.halo.run/v1alpha1/preview/zangbai; do
  curl -s -o /dev/null -w "%{http_code} $u\n" "http://127.0.0.1:8090$u"
done

# 角色模板是否注册（需登录 Cookie）
curl -s "http://127.0.0.1:8090/api/v1alpha1/roles?size=200" | grep -o "role-template-zb-auth-skins-[a-z]*"
```
