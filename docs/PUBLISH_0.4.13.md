# 0.4.13 发布记录

2026-12-17（北京时间），将已签名的 0.4.13 测试包原样发布至入墨默认更新源。使用原分发证书，无需卸载。0.4.12 测试版用户也可直接升级。

- 包名 `com.hirden.flomofloat`，versionCode 17，最低 Android 8.0。
- [源码](https://github.com/P-t99/rumo/commit/2a169deb28741d381caf66bcb3d2a3a41a74898f) 与 [CI](https://github.com/P-t99/rumo/actions/runs/49948538893)。109 项测试通过，Lint 0 错误。非签名文件逐项与 CI 构建核对通过。
- [下载页](https://rumo.hirkond.online/) 和 [默认更新源](https://rumo.hirkond.online/latest.json) 公网读取均为 HTTP 200，与发布文件逐字节一致。
- [Rumo-Flomo-0.4.13.apk](https://rumo.hirkond.online/releases/Rumo-Flomo-0.4.13.apk) 经更新源给出的 URL 下载，HTTP 200，类型 `application/vnd.android.package-archive`，2,287,607 字节。
- APK SHA-256 `fbce1ffe9da088b80a427df4b39f0f67216575215db197a8a2248b41c7affc4f`。
- 服务器 apksigner 验证 v2/v3 签名通过，证书 SHA-256 `227c6a824e56195d9cd797d623d9f57c5c23ef49a1aacf10a7a3af5ae3f9573c`。aapt 核对包名及版本通过。
- 小米手机从悬浮窗启动 flomo 及输入法实际表现待实测。

## 回退

如需要撤回更新，将 `/opt/rumo/backups/20261217-0.4.13/` 内的 0.4.11 版 index.html、latest.json 分别复制到 `/var/www/site-rumo/` 内临时文件并设为 0644，原子替换页面和更新源，随后复核公网响应。保留版本化 APK 供下载中的客户端继续使用。回退更新源不会降级已安装的版本。
