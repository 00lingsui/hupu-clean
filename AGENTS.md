# AGENTS.md — hupu-clean

- 项目：虎扑（`com.hupu.games`）去广告 Xposed 模块，Kotlin，libxposed API 102，MiuiX / Material 3 Expressive 双风格 UI。
- 硬指标：R8 全量压缩 + 资源压缩后体积必须 ≤ 200 KB（README 载明）。
- 目录：`app/`（模块源码）、`tools/`（构建/校验脚本）、`.github/`（CI）、`README.md`。
- 不提交：`.gradle/`、`.kotlin/`、`build/`、`app/build/`、`local.properties`、`*.apk`。
- 签名：`signing/debug.keystore.b64`（alias `androiddebugkey`，口令 `android`），CI 还原到 `~/.android/debug.keystore` 并校验 SHA-256 `bf901e853551613bff4298efecd9c493ce31a20af2b22227dd7d87868dd0e006`；与历史 APK 同一签名，勿替换（详见 `signing/README.md`）。
- 本地产物：上级目录 `outputs/` 放 APK，仅保留最新 1.2.1；本机 `.toolchain/` 已移除，构建走 `.github/workflows/build.yml`。
- 远端：`github.com/00lingsui/hupu-clean`（public）。
