# 把代码放上 GitHub（仓库已经建好了，只剩上传 + 公开两步）

> 现状：`https://github.com/2RCN/halo-plugin-auth-skins` 这个仓库**已经存在**（你之前建过），但它是**空的**、而且是**私有**的。
> 应用市场要求「源码仓库公开可访问」，所以要做两件事：**① 改成公开 ② 把代码传上去**。

## ① 改成公开（30 秒）

1. 打开 https://github.com/2RCN/halo-plugin-auth-skins/settings
2. 拉到最底部 **Danger Zone** → 点 **Change visibility** → 选 **Change to public**
3. 按提示输入仓库名 `2RCN/halo-plugin-auth-skins` 确认

## ② 上传代码（推荐：网页拖拽，不用命令行）

1. 先把我给你的 `halo-plugin-auth-skins-1.4.2-source.zip` 下载并**解压**，会得到一个 `halo-plugin-auth-skins` 文件夹
2. 打开 https://github.com/2RCN/halo-plugin-auth-skins
3. 点页面上的 **Add file ▾ → Upload files**（空仓库页面上还有一个 **uploading an existing file** 链接，点它一样）
4. 打开解压出来的 `halo-plugin-auth-skins` 文件夹，**全选里面的内容**（`src`、`ui`、`docs`、`gradle`、`build.gradle` 等，不要拖最外层的文件夹本身也行，拖文件夹也可以，网页会保留目录结构）→ 拖进浏览器上传区
5. 页面下方 Commit changes 里随便写一句，比如 `feat: 登录注册美化 1.4.2`，点 **Commit changes**

上传成功的判断：仓库首页能看到 `README.md` 渲染出来的标题「登录注册美化 · zb-auth-skins」，文件列表里有 `src`、`ui`、`docs`、`gradle`、`build.gradle`。

## ③（可选）用命令行，如果你本机装了 Git

```bash
cd 解压后的/halo-plugin-auth-skins
git init -b main
git add -A
git commit -m "feat: 登录注册美化 1.4.2"
git remote add origin https://github.com/2RCN/halo-plugin-auth-skins.git
git push -u origin main
```

第一次 push 会要求登录：密码处填 **Personal Access Token**（GitHub → Settings → Developer settings → Personal access tokens → Fine-grained tokens，勾上这个仓库的 Contents: Read and write），不是账号密码。

## 上传完的自查

```bash
curl -s -o /dev/null -w "%{http_code}\n" https://github.com/2RCN/halo-plugin-auth-skins
curl -s -o /dev/null -w "%{http_code}\n" https://github.com/2RCN/halo-plugin-auth-skins/issues
```

两个都返回 `200`，插件详情页的「源码仓库 / 问题反馈」才算可用，这时候再提交应用市场。

## 市场提交用的产物

- 插件包：`build/libs/zb-auth-skins-1.4.2.jar`
- 源码 tag（可选，命令行方式才有）：`git tag v1.4.2 && git push origin v1.4.2`
