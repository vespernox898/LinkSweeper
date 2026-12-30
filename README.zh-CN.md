<p align="center"><img src="docs/images/logo.svg" width="112" alt="链接清道夫"></p>

<h1 align="center">链接清道夫</h1>

<p align="center"><a href="README.md">English</a> | 简体中文 | <a href="README.zh-Hant.md">繁體中文</a> | <a href="README.es.md">Español</a> | <a href="README.hi.md">हिन्दी</a> | <a href="README.ar.md">العربية</a> | <a href="README.ru.md">Русский</a> | <a href="README.ja.md">日本語</a> | <a href="README.vi.md">Tiếng Việt</a> | <a href="README.ko.md">한국어</a> | <a href="README.fa.md">فارسی</a> | <a href="README.my.md">မြန်မာ</a> | <a href="README.ku.md">Kurdî (Kurmancî)</a> | <a href="README.ug.md">ئۇيغۇرچە</a> | <a href="README.bo.md">བོད་ཡིག</a></p>

<p align="center">
  <a href="#使用条件"><img src="docs/images/badge-android.svg" alt="安卓 12 及以上"></a>
  <a href="LICENSE"><img src="docs/images/badge-license.svg" alt="许可证：GPL-3.0"></a>
  <a href="#支持的系统"><img src="docs/images/badge-status.svg" alt="状态：测试版"></a>
  <a href="#隐私"><img src="docs/images/badge-tracking.svg" alt="广告和统计：无"></a>
  <img src="docs/images/badge-languages.svg" alt="语言：7 种">
</p>

<p align="center">
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/v/release/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&include_prereleases&label=version&color=2b7a3d" alt="最新版本"></a>
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/downloads/vespernox898/LinkSweeper/total?style=flat&labelColor=3a3f47&color=1f66c1" alt="下载量"></a>
  <a href="https://github.com/vespernox898/LinkSweeper"><img src="https://img.shields.io/github/stars/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&color=b45309" alt="星标"></a>
</p>

**链接清道夫在复制链接时检查其中的追踪参数，点一下即可换成清理后的链接。** 免费开源，在手机上完成处理。

许多 App 会在分享链接中加入编号，平台可以据此判断链接由谁分享、由谁打开。复制这类链接时，链接清道夫会在屏幕顶部显示一张卡片，列出找到的参数和可能的用途，由你决定是否替换。

```
清理前  https://www.youtube.com/watch?v=aaaaaaaaaaa&si=example&utm_source=example&feature=shared
清理后  https://www.youtube.com/watch?v=aaaaaaaaaaa
```

<p>
  <img src="docs/images/popup.png" width="30%" alt="复制链接后出现的卡片">
  <img src="docs/images/stats.png" width="30%" alt="按日期、类别和平台统计">
  <img src="docs/images/styles.png" width="30%" alt="可以选择的样式">
</p>

<img src="docs/images/glass-follow.gif" width="75%" alt="在液态玻璃底栏上拖动水滴">

**0.2.0 新功能：** 把干净链接变成二维码，别人扫一下就能打开。入口在卡片和历史记录里，二维码在手机上生成，可以保存或分享。

<img src="docs/images/qr.png" width="75%" alt="把干净链接变成二维码">

## 主要特点

- **复制时自动检查。** 许多清理工具要从分享菜单进入，或者把链接粘贴进去、清理后再复制出来。使用链接清道夫时，照常复制即可，卡片会自己出现。
- **平时不打扰。** 没有链接，或者链接里没有追踪参数，就不会弹出卡片。只有网址看起来有危险，或者遇到无法处理的口令时，才会另外提醒。
- **先说明，再替换。** 每个参数都写明可能的用途，例如分享者编号、设备信息、广告点击编号。只有你点了按钮，剪贴板才会改变。也可以指定一些平台自动清理，并能当场还原。
- **整段分享文案也能处理。** 抖音、小红书的链接夹在文字中间，或者省略了 `https://`，同样可以识别，还可以保留前后的文字。
- **内容不离开手机。** 复制的文字不会上传，没有广告、账号和统计代码。打开本地模式后，所有联网功能都会关闭。

32 个平台有专用规则，包括抖音、快手、B 站、小红书、微博、知乎、淘宝、京东、YouTube、X 等。另有 150 多个网站由 [ClearURLs](https://github.com/ClearURLs/Rules) 规则覆盖，见[完整列表](docs/PLATFORMS.md)。

**做不到的事：** 任何规则都不能保证找出所有追踪参数，少数链接去掉参数后可能无法打开，详见[局限](#局限)。

**安装前请了解：** 安卓不允许普通 App 在后台读取剪贴板，因此链接清道夫需要配合 [Shizuku](https://shizuku.rikka.app/) 使用。Shizuku 免费，不需要 root；没有 root 的手机，每次重启后通常需要重新启动 Shizuku。已经 root 的手机可以改用 root，不装 Shizuku。

## 其他功能

- 短链接只在你点按按钮后查询一次。
- 识别二维码，把干净链接变成二维码，提示仿冒网站和 IP 记录链接，均在手机上完成。
- 可以编写自己的规则并分享给他人，也可以逐条查看后导入他人的规则。
- 在快速设置里点一下，即可取回最近清理过的链接。
- 十套外观，从液态玻璃到用绳子挂在摄像头孔下面的清道夫，也可以导入[自己画的角色](docs/characters.md)（说明为英文）。
- 支持英语、简体中文、繁体中文、日语、韩语、西班牙语和俄语。日语、韩语、西班牙语和俄语为机器翻译，尚未经母语者审校，欢迎指正。

## 功能详解

以上是简要介绍。完整内容见 [链接清道夫功能介绍与设计说明](docs/FEATURES.zh-CN.md)，也可以直接打开某一部分：

| 部分 | 内容 |
| --- | --- |
| [弹窗](docs/FEATURES.zh-CN.md#弹窗) | 显示什么、出现在哪里、什么时候不出现 |
| [支持的平台](docs/FEATURES.zh-CN.md#支持的平台) | 32 个平台有专用规则，另有 150 多个网站，可以查看每条规则去掉的参数 |
| [短链接](docs/FEATURES.zh-CN.md#短链接) | 为什么需要联网一次，平台会看到什么 |
| [有风险的链接](docs/FEATURES.zh-CN.md#有风险的链接) | 仿冒网站、IP 记录链接和伪装的网址 |
| [二维码](docs/FEATURES.zh-CN.md#二维码) | 从相机或图片识别，打开前先检查；干净链接也能变成二维码 |
| [剪贴板清理](docs/FEATURES.zh-CN.md#剪贴板清理) | 一段时间后清空剪贴板 |
| [拆词选取](docs/FEATURES.zh-CN.md#拆词选取) | 从长文中挑出需要的词 |
| [统计和清理记录](docs/FEATURES.zh-CN.md#统计和清理记录) | 走势图、可搜索的记录、平台排行和可以分享的图片 |
| [备份与恢复](docs/FEATURES.zh-CN.md#备份与恢复) | 设置和规则存成一个可以直接阅读的文件 |
| [本地模式](docs/FEATURES.zh-CN.md#本地模式) | 完全不联网 |
| [规则](docs/FEATURES.zh-CN.md#规则) | 规则来源、SHA-256、每次变化、自定义规则和他人的规则 |
| [十套外观](docs/FEATURES.zh-CN.md#十套外观) | 从液态玻璃到挂在绳子上的清道夫 |
| [后台运行检查](docs/FEATURES.zh-CN.md#后台运行检查) | 监听为什么会停，如何处理 |
| [工作原理](docs/FEATURES.zh-CN.md#工作原理) | 哪些程序在运行，各有什么权限 |

## 支持的系统

| 系统 | 状态 | 下载 |
| --- | --- | --- |
| 安卓 12 及以上 | 支持（测试版） | 在 [Releases](https://github.com/vespernox898/LinkSweeper/releases) 下载 APK |
| LineageOS（基于安卓 12 及以上） | 支持（测试版） | 同一个 APK |
| Windows | 计划中，暂不支持 | 暂无 |
| iPhone 和 iPad | 计划中，暂不支持 | 暂无 |
| 华为鸿蒙 | 计划中，暂不支持 | 暂无 |

不同品牌的安卓系统有差异，部分功能的表现可能不同。遇到问题，请提 issue。

## 使用条件

- 安卓 12 或以上。
- [Shizuku](https://shizuku.rikka.app/) 或兼容的服务，已经 root 的手机也可以用 root 代替。安卓不允许普通 App 在后台读取剪贴板，因此需要一个以 shell 身份运行的小型监听程序。
- 用户同意。首次打开时会询问，可以拒绝，也可以之后撤回，此时监听程序不会运行。
- 「显示在其他应用上层」权限，用来显示弹窗。

## 隐私

复制的文字只在手机上检查，不会上传。App 只会连接：

| 什么时候 | 连接哪里 |
| --- | --- |
| 你点了「检查新版本」 | `api.github.com` |
| 你点了「立即更新」，或到了你设定的更新时间 | 更新中心里列出的规则源 |
| 你点了短链接上的「联网展开一次」 | 那条短链接，以及它跳转经过的网页 |
| 你点了许愿列表里的「加载排行」 | `api.github.com` |
| 你点了平台列表里的「加载图标」，或规则更新时（可以关闭） | `icons.duckduckgo.com`，少数平台为其官网。每次按整份公开列表获取，与复制的链接无关，也不会查询自定义规则和他人分享规则中的网站 |

用 VirusTotal、谷歌或卡巴斯基检查链接时，会先提醒，再打开浏览器。App 本身不会向这些服务发送任何内容。

打开本地模式后，App 不会进行任何连接。App 只在手机上保存清理后的链接、去掉的参数名，以及按日期和平台统计的数量。清理记录可以关闭，两者都可以清空。监听程序只传递可能含有链接的文字，并跳过被 App 标记为敏感的内容。

## 局限

- 风险提示仅依据网址本身得出，没有提示不代表链接安全。
- 每次复制后，安卓可能会提示内容已粘贴到「Shell」。这是链接清道夫的监听程序在检查链接，它以 shell 身份运行。可以在系统的隐私控制项里关闭这类通知，但会对所有 App 生效。
- 部分口令不含链接，App 会提示并保持原文不变。
- 部分参数是打开网页所必需的，会予以保留，并在弹窗中注明。
- 网站更改链接格式后，规则可能需要一段时间才能更新。

## 安装和核对

请仅从本仓库安装。由于源代码公开，任何人都可以制作修改版本。可以使用 `apksigner verify --print-certs` 核对签名，正版证书的 SHA-256 是：

```
f061a8320dbebfbdb7d85bb310b8006aee6ec3f76ffbf768ff0621298bf6ff1e
```

发现安全漏洞，请用 Security 页面里的「Report a vulnerability」报告，不要公开发 issue。

## 关于这个项目

链接清道夫是利用业余时间开发的个人项目，起因很简单：分享链接时，不想顺带把自己的信息也分享出去。

软件免费、开源、没有广告，所有功能对所有人开放。以后如果开放打赏，打赏者会得到一个解锁码，用来解锁几款纪念图标，功能没有区别。

如果它对你有帮助，欢迎点一个 Star、提交规则、反馈问题，或者推荐给朋友。提交规则和代码的方法见 [CONTRIBUTING.md](CONTRIBUTING.md)（英文）。issue 公开可见，请不要粘贴仍带有追踪参数的原链接。

## 其他

规则来源、编译方法见[英文版](README.md)。更新内容见 [CHANGELOG.md](CHANGELOG.md)（英文）。

本软件按现状提供，不附带任何保证，详见 [DISCLAIMER.md](DISCLAIMER.md)。许可证为 GPL-3.0-only，见 [LICENSE](LICENSE) 和 [THIRD_PARTY.md](THIRD_PARTY.md)。
