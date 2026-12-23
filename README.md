# 虎扑净化 · HupuClean

一个针对 **虎扑（`com.hupu.games`）** 的 Xposed 广告屏蔽模块，Kotlin 编写，适配
**libxposed API 102**（LSPosed 2.0 / Vector 2.2 及以上），自带 **MiuiX / Material 3 Expressive** 双风格 UI 一键切换。

| 项目 | 值 |
| --- | --- |
| 模块包名 | `com.hupu.clean` |
| 作用域 | `com.hupu.games`（静态作用域，用户不可改） |
| Xposed API | `minApiVersion=102` / `targetApiVersion=102` |
| 运行环境 | Android 8.0+（minSdk 26） |
| 体积 | R8 全量压缩 + 资源压缩，流水线强制校验 **≤ 200 KB** |
| 依赖 | 仅 `io.github.libxposed:api:102.0.0`（`compileOnly`，不打包） |

## 一、在线编译（不需要本地环境）

工程里已经带好 `.github/workflows/build.yml`，云端流水线会自动装 JDK 17 + Android SDK 35 + Gradle 8.9 并出包。

1. 在 GitHub 新建一个仓库，把 `HupuClean/` 里的内容推上去（默认分支 `main`）。
2. 打开仓库 **Actions → build-apk → Run workflow**（打 `v*` 标签推送也会自动触发）。
3. 约 2 分钟后，在运行详情页下载 **Artifacts → HupuClean-apk**，里面就是签名好的 `app-release.apk`。

流水线里做的三件额外的事：自动生成 debug 签名密钥、把 APK 体积打印到构建摘要、体积超 200 KB 直接报错。

## 二、安装与启用

1. 安装 APK。
2. 在 **LSPosed / Vector** 的模块列表里勾选「虎扑净化」，作用域已由 `scope.list` 固定为虎扑，直接启用。
3. 强制停止虎扑后重新打开。

模块设置页里改任何开关，**建议重启虎扑**后再观察效果（规则在虎扑进程启动时装载）。

## 三、五条拦截防线

| 开关 | 机制 | 说明 |
| --- | --- | --- |
| 开屏广告跳过 | hook `Activity.onResume`，在根视图里广度优先搜索「跳过 / 3s 跳过 / 关闭广告」文案与 `contentDescription`，找到最近的可用点击祖先并点击 | 无需知道虎扑的类名，靠语义识别，跨版本较稳 |
| 广告视图隐藏 | hook `ViewGroup.addView`，命中广告类名（`com.bytedance.sdk.openadsdk` 等 SDK 包名、`AdView/AdItem/AdsLoader` 命名、`splashAd/nativeExpress/feedAd` 等关键字）或广告资源 id 名（`ad_container`、`splash_ad`…）时折叠该视图 | 类名与 id 判断结果都带缓存，热路径开销很低 |
| 广告 SDK 展示拦截 | 对白名单 SDK 类的 **void** `show* / render* / bind* / display*` 方法直接拦截，不执行原逻辑 | 广告能加载但不渲染 |
| 广告 SDK 加载拦截 | 同上，拦 `init* / load* / fetch* / preload*` | 更彻底，但可能让对方「等广告回来」的逻辑等到超时，默认关闭 |
| 弹窗 / 插屏拦截 | hook `Dialog.show`、`PopupWindow.showAtLocation/showAsDropDown`，弹窗视图树命中广告特征时自动 `dismiss()` | 只在真的命中广告特征时才关 |
| 「广告」角标隐藏 | hook `TextView.setText`，文案为「广告 / 推广 / 赞助内容」时，从角标往上爬到列表项并把整行折叠 | 主要用来清信息流里的原生广告位 |
| 详细日志 | 命中记录写进框架日志（tag `HupuClean`） | 排查「为什么没生效」的第一步 |

规则基于**真实虎扑 APK**（84844 类 + 29472 条资源名）提取验证，见第六节：

- 虎扑自家广告框架 `com.hupu.adver_*`（creative/base/feed/drama/boot/banner/popup/dialog 等，约 3500 类）与自家广告联盟 `com.noah.adn`（慧川）——包名前缀直接命中；
- 第三方 SDK 实际只存在**穿山甲**（9 个入口类）与**优量汇**（7 个入口类），方法拦截按这 16 个真实存在的类装配；快手/百度/TopOn/Mintegral/Sigmob 在虎扑里不存在，已从规则表裁掉；
- 资源名规则对照真实 `resources.arsc` 校准：`ad` 片段 695 条无一误伤，但移除了会误伤正常 UI 的 `banner` / `splash` 独立片段与 `admanager` / `adlayout` 关键字（会命中 `PreloadManager` / `downloadlayout`）。

所有 hook 都使用 `ExceptionMode.PROTECTIVE`：hooker 抛错时框架自动回退到原逻辑，不会让虎扑崩溃。

## 四、双风格 UI

API 102 要求模块**不再**注入自身应用进程，所以模块界面由自己读写 `SharedPreferences`，
被注入的虎扑进程通过 `XposedInterface.getRemotePreferences("hupu_clean")` 读取同一份配置（`Config.kt`）。

风格切换是**换设计令牌**而不是换库：`ui/Theme.kt` 里定义了两套 `Tokens`，`ui/Ui.kt` 用纯 framework 视图绘制全部控件。

| | MiuiX | MD3 Expressive |
| --- | --- | --- |
| 底色 / 卡片 | `#F2F3F5` / 纯白、无描边 | `#F6F1FA` / `#FFFBFE`、1px 描边 |
| 主色 | 小米蓝 `#3482FF` | primary `#6750A4` + `#EADDFF` 容器 |
| 圆角 | 卡片 20dp | 卡片 28dp（大圆角） |
| 字号 / 控件 | 25sp 标题、常规控件尺寸 | 28sp 标题、开关放大 1.1× |
| 分段控件 | 灰轨 + 白色滑块 + 蓝色文字 | 紫容器 + 紫色实心滑块 + 白字 |

> 之所以不直接用 `miuix` / `material3-expressive` 官方库：两个库加起来是 MB 级别，与 200 KB 体积上限直接冲突；手绘令牌方案是唯一能同时满足「两种风格」和「≤200 KB」的做法。

## 五、已知限制（请先看这里）

1. **规则已按真实 APK 校准，但仍是黑盒识别**。类名/包名/资源名/文案四层都来自真机数据，虎扑换版本后可能出现新的广告位，此时打开「详细日志」能看到命中情况。
2. 如果资源名被资源混淆（AndResGuard 之类）处理过，资源 id 那条判断会失效，此时主要靠 SDK 包名 + 文案识别仍然生效。
3. 「模块激活状态」在模块自己的界面里**无法自检**（API 102 的既定行为），请以 LSPosed / Vector 里显示的状态为准。
4. `targetSdk` 取 34 是刻意选择：避免 Android 15+ 强制边到边布局影响模块设置页的排版，对 Xposed 行为无影响。

## 六、规则提取与校准记录

仓库里带了提取工具 `tools/extract_ad_rules.py`，本次已对虎扑 APK 跑过一遍（结果在 `tools/hupu-out/`）：

```bash
python tools/extract_ad_rules.py 虎扑.apk -o rules
```

它会做三件事：
1. 扫描 `classes*.dex` 的类型描述符，用与 `Patterns.kt` **完全一致**的判定逻辑筛出疑似广告类（已自测：`Adapter` / `LoadingView` / `ShadowLayout` 不会误判，`SplashAdWrapper` / `AdBannerView` 会命中）；
2. 解析 `resources.arsc` 的字符串池（UTF-8 与 UTF-16 两种编码都支持），列出广告位资源名；
3. 报告当前规则表里哪些 SDK 类真的存在于这个 APK（哪些命中、哪些可以删），并检查「广告」「跳过」等关键文案是否存在。

虎扑版本更新后可以重跑一遍，把新的广告类名补进 `Patterns.kt`。

## 七、目录结构

```
HupuClean/
├─ .github/workflows/build.yml        云端编译流水线
├─ app/
│  ├─ build.gradle.kts                R8 + 资源压缩 + 体积约束
│  ├─ proguard-rules.pro              入口类保名、体积优化
│  └─ src/main/
│     ├─ AndroidManifest.xml
│     ├─ kotlin/com/hupu/clean/
│     │  ├─ HupuModule.kt             模块入口（java_init.list 指向它）
│     │  ├─ AdBlocker.kt              五条拦截防线
│     │  ├─ Patterns.kt               广告特征库
│     │  ├─ Config.kt                 配置读写
│     │  ├─ Logger.kt                 框架日志
│     │  ├─ MainActivity.kt           设置页
│     │  └─ ui/{Theme,Ui}.kt          双风格设计令牌与手绘控件
│     ├─ res/                         矢量图标（无位图，省体积）
│     └─ resources/META-INF/xposed/   module.prop · java_init.list · scope.list
└─ tools/extract_ad_rules.py         从虎扑 APK 提取精确广告规则
```

## 八、本地构建（可选）

需要 JDK 17 + Android SDK 35。用 Android Studio 打开项目即可（首次会自动补 Gradle wrapper）；
命令行则在项目根执行 `gradle assembleRelease`，产物在 `app/build/outputs/apk/release/`。
