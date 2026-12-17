# 入墨开发交接

## 2026-12-17 · 0.4.13 已推送线上

- 「打开 flomo」从标题栏移至 × 正上方，优先使用系统中已安装的 flomo 图标。三种入口展开时均在原位显示 ×，收起后恢复原外观。设置页保留 ×，隐藏 flomo。
- 两个窗口共用位置锚点，不重叠，不接管输入焦点。按钮只在用户点击时打开应用，不发送数据。未修改发送、权限和更新源。
- [PR #7](https://github.com/P-t99/rumo/pull/7) 的应用源码 `2a169deb28741d381caf66bcb3d2a3a41a74898f` 通过 [Android CI](https://github.com/P-t99/rumo/actions/runs/49948538893)。14 个套件共 109 项测试，无失败、错误或跳过。Lint 无错误，有 20 个警告和 1 条提示。
- `Rumo-Flomo-0.4.13-test.apk`，versionCode 17，2,287,607 字节。SHA-256 `fbce1ffe9da088b80a427df4b39f0f67216575215db197a8a2248b41c7affc4f`。原分发证书 v2/v3 验签通过，非签名内容与 CI 包一致。
- 同一签名包已推送下载页及默认更新源。发布验证与回退位置见 [0.4.13 发布记录](PUBLISH_0.4.13.md)。待小米实机复测上下按钮的触感、应用切换及原有输入法闪动。见 [手机验证](../TESTING.md)。

## 2026-12-16 · 0.4.12 测试版

- 当时的需求已简化为仅在原有「随手记」标题栏增加「打开 flomo」。不加入拍摄、录像、附件或外部存储服务。
- 点击先保存草稿，再用系统启动入口打开 `com.flomo.app`，成功发起后收起面板。找不到应用或系统明确拒绝时提示并保留编辑器。没有向 flomo 传递笔记内容。原「存入 flomo」继续负责发送。
- [PR #6](https://github.com/P-t99/rumo/pull/6) 的应用源码 `884666f60c68e7a489e71454dfad5964b7ddc34e` 通过 [Android CI](https://github.com/P-t99/rumo/actions/runs/49804103378)。14 个套件共 108 项测试，无失败、错误或跳过。Lint 无错误，有 20 个警告和 1 条提示。
- `Rumo-Flomo-0.4.12-test.apk`，versionCode 16，2,283,511 字节。SHA-256 `82bc8c6b71a4aa2a2051147bb6f4eed927bfe33a62f7c452b17d9ece9808be49`。原分发证书 v2/v3 验签通过，非签名内容与 CI 包一致。
- 本次仅提供测试安装包，默认下载页与更新源仍是 0.4.11。小米实机的跨应用启动和原有输入法闪动均待实测。见 [手机验证](../TESTING.md)。

## 0.4.11 线上版记录

更新于 2026-11-02（北京时间）。当时线上版与源码均为 **0.4.11 / versionCode 15**。用户明确要求直接推送线上，已将默认下载页和更新源切换为此版本；小米实机闪动效果仍待反馈。

### 用户反馈与当时结论

- 用户明确不需要横条；希望恢复旧版紧贴屏幕边缘的竖条。已移除横条选项，保留弧形悬浮条、贴边竖条、悬浮球三种。
- 用户确认收起时仍闪动：× 和底部“收起”均会；打开入墨前原页面有键盘、无键盘都出现。上一版自动测试没有验证出 HyperOS 实机修复，不得宣称问题已解决。
- 0.4.11 继续调整共用窗口拆除时序：SystemHost 用普通 removeView 替代 removeViewImmediate；FxWindowContainer.releaseContent 在实际窗口摘除之前保留输入框，避免先销毁 IME served view。关闭时仍取消旧键盘请求、卸除监听；外部触摸、返回键及正文缩放继续保留。这是待实机确认的修复候选。
- 贴边竖条恢复旧版 6 × 48 dp 圆角细条，左右紧贴边缘，保留透明触摸区域和原位 ×。绘制使用宿主最新坐标，避免窗口帧坐标滞后导致左右侧画错。已保存 HORIZONTAL 自动解析为 VERTICAL，透明度及其他数据保留。

### 已交付与验证

- 仓库 https://github.com/P-t99/rumo ，本次 PR #4；成功验证源码 `5f6ce6792d99353c1692ca3a09c2e0c51575a9be`。
- 线上 APK https://rumo.hirkond.online/releases/Rumo-Flomo-0.4.11.apk ，2,283,511 字节；与此前测试 APK 字节一致，未重做构建。
- APK SHA-256 `11675c4a840c69b74b29a30528ba86e559723badc17e23be6909fab5b282eec9`。
- 原证书 SHA-256 `227c6a824e56195d9cd797d623d9f57c5c23ef49a1aacf10a7a3af5ae3f9573c`；本地签名，私钥未进入 VPS 或仓库。同签名覆盖安装保留数据。
- [CI 41385462569](https://github.com/P-t99/rumo/actions/runs/41385462569) 成功：14 套件、106 测试、0 失败 / 错误 / 跳过，Lint 0 错误、20 警告、1 提示。应用内容与成功 CI APK 逐项一致；服务器独立验证 v2/v3、原证书、包名、版本及 APK 公开 GET 的大小 / SHA / MIME / HTTP 200。
- 测试证据见 [PUBLISH_0.4.11_TEST.md](PUBLISH_0.4.11_TEST.md)，本次线上推送见 [PUBLISH_0.4.11.md](PUBLISH_0.4.11.md)。默认 `/latest.json` 已为 code 15 / 0.4.11，App 内可直接检查、下载更新；公开页面与 JSON 响应验证为 HTTP 200，字节匹配。

### 手机反馈

等待小米 17 Pro Max / HyperOS 3.03 的 0.4.11 实机复测：桌面无键盘及微信已有键盘两种场景，分别使用底部收起和 ×；检查闪动、键盘残留及外部继续输入。若仍闪，不要再次把单元测试通过当作实机修复，应进一步获取录屏或非内容型窗口 / IME 时序日志。用户已要求直接线上推送，本版已推送，不要重复等待发布；继续收集实机反馈即可，无需无故重做构建。

### 发布与恢复位置

- 默认页 https://rumo.hirkond.online/ ，默认更新源 https://rumo.hirkond.online/latest.json ，服务器静态目录 `/var/www/site-rumo`。
- 本次推送前的 0.4.10 页面与接口备份 `/opt/rumo/backups/20261102-0.4.11/`；需要回退时恢复这两份文件，保留版本化 APK，避免打断下载。恢复接口不会降级手机已安装版本。
- `/opt/rumo/repo` 是旧工作区，保留不覆盖，权威源码以 GitHub 为准。SDK `/opt/android-sdk`，Gradle `/opt/rumo/gradle-8.13`。
- VPS Root 输出每路最多 4,000 字符、文件每页 8,000 字符；日志留文件，后台状态优先。勿传 APK、归档或长 base64 进上下文；fs-import 的 file 可用本地绝对路径；多行用 run-script 的 interpreter / content。不要改动网关服务。
