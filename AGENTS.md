# AGENTS.md — hupu-clean

- 项目：虎扑（`com.hupu.games`）去广告 Xposed 模块，Kotlin，libxposed API 102，MiuiX / Material 3 Expressive 双风格 UI。
- 硬指标：R8 全量压缩 + 资源压缩后体积必须 ≤ 200 KB（README 载明）。
- 目录：`app/`（模块源码）、`tools/`（构建/校验脚本）、`.github/`（CI）、`README.md`。
- 不提交：`.gradle/`、`.kotlin/`、`build/`、`app/build/`、`local.properties`、`*.apk`。
- 本地产物：上级目录 `outputs/` 放 APK，仅保留最新 1.1.1；本机 `.toolchain/` 已移除。
- 远端：`github.com/00lingsui/hupu-clean`（public）。
