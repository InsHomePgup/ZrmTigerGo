# ZrmTigerGo 技术栈说明

本文梳理 `ZrmTigerGo` 当前实际使用的技术栈、依赖版本、原生层组件、构建体系与工程结构，供日常开发与排查问题参考。

---

## 一、项目定位与整体架构

`ZrmTigerGo` 是基于 [Trime（同文输入法）](https://github.com/osfans/trime) 深度精简与定制的 Android Rime 输入法，内置 [MyRimeConfig](https://github.com/InsHomePgup/MyRimeConfig)（自然码双拼 + 虎码方案 + MyRime 极简纯色主题），并使用 App 私有目录 + SAF 存储方案（免外部存储权限）。

整体采用经典的 **三层混合架构**：

```mermaid
flowchart TD
    subgraph AppLayer["Android 应用与 IME 层（Kotlin）"]
        UI["设置与向导 UI（ViewBinding / Splitties DSL / SettingsCardKit）"]
        IME["TrimeInputMethodService / 键盘渲染 / 候选条 / 剪贴板"]
        Daemon["RimeDaemon（Coroutines / Channel / Flow / Kodein-DI）"]
        Data["Room DB / AppPrefs / SnakeYAML / RimeDataProvider"]
    end

    subgraph Bridge["JNI 桥接层"]
        JNI["librime_jni.so"]
    end

    subgraph NativeLayer["原生引擎与数据层（C++ / Lua / YAML）"]
        Rime["librime 核心引擎"]
        Plugins["librime-lua / librime-octagram / librime-predict"]
        OpenCC["OpenCC 繁简转换"]
        Deps["Boost / glog / yaml-cpp / LevelDB + Snappy / marisa-trie"]
        Config["MyRimeConfig + rime-prelude（YAML / Lua / 词库）"]
    end

    UI --> Daemon
    IME --> Daemon
    UI --> Data
    IME --> Data
    Daemon --> JNI
    JNI --> Rime
    Rime --> Plugins
    Rime --> OpenCC
    Rime --> Deps
    Rime --> Config
```

---

## 二、基础平台与语言版本

| 维度 | 技术 / 版本 | 备注 |
| --- | --- | --- |
| 应用层语言 | Kotlin `2.2.21` | JVM Target `11` |
| 构建 JDK | Temurin JDK `17` | CI 与本地隔离环境一致 |
| Android SDK | `minSdk 21` / `compileSdk 35` / `targetSdk 35` | `buildToolsVersion 35.0.0` |
| 原生层语言与工具链 | C++ / JNI，NDK `28.0.13004108`，CMake `3.31.6` | `CMakeLists.txt` 最低要求 `3.18.0` |
| 目标 ABI | 发布默认 `arm64-v8a` | 支持 `armeabi-v7a`、`arm64-v8a`、`x86`、`x86_64` |
| 输入方案脚本 | Lua | 通过 `librime-lua` 在引擎内执行 |

---

## 三、Android 应用层技术栈

### 1. UI 架构
- **纯原生 Android View + ViewBinding**：未引入 Jetpack Compose，也已移除旧的 `androidx.preference`。
- **Splitties Views DSL**（`3.0.0`）：用于以 Kotlin DSL 构建输入法视图、方案列表、测试输入面板等界面（`splitties-views-dsl`、`constraintlayout`、`coordinatorlayout`、`recyclerview`）。
- **自研卡片式组件库 `SettingsCardKit`**：基于 AppCompat 原生控件与 `GradientDrawable` / `RippleDrawable` 封装的纯色圆角卡片、分段控制器、滑块与开关行，用于 `HomeFragment`。

### 2. 导航与常用 UI 组件

| 组件 | 版本 | 用途 |
| --- | --- | --- |
| AndroidX Navigation | `2.9.6` | 配合 Kotlin Serialization 的类型安全路由 `NavigationRoute` |
| AndroidX AppCompat | `1.7.1` | DayNight 主题、对话框、Per-App Language 兼容 |
| AndroidX Activity KTX | `1.10.1` | `enableEdgeToEdge()`、Activity Result API |
| AndroidX Core KTX | `1.16.0` | WindowInsets、兼容性工具、Kotlin 扩展 |
| ConstraintLayout | `2.2.1` | 约束布局（如向导页、列表项） |
| RecyclerView | `1.4.0` | 方案列表、剪贴板、日志、菜单网格 |
| ViewPager2 | `1.1.0` | 首次启动 2 步向导页 |
| Google Flexbox | `3.0.0` | 候选词流式布局 |
| BRVAH4 | `4.3.2` | `BaseRecyclerViewAdapterHelper4` 列表适配器 |
| 矢量图标 | 原生 `VectorDrawable` | 自研 `KeyboardIcons` 统一圆角线性图标集（SF / Lucide 风格），已移除 Android-Iconics |
| AndroidX Autofill | `1.3.0` | 内嵌自动填充建议（Android 11+） |

### 3. 外观（深浅色）与多语言
- **深浅色模式**：使用 `Theme.AppCompat.DayNight.NoActionBar` + `res/values/colors.xml`、`res/values-night/colors.xml` 定义纯色令牌（浅色 `#F2F2F7 / #FFFFFF`，深色 `#000000 / #1C1C1E`，系统蓝 `#007AFF / #0A84FF`）。通过 `AppAppearanceHelper` 与 `ColorManager` 联动，实现「跟随系统 / 浅色 / 深色」三段切换同步作用于 App 设置页与 `MyRime` 键盘配色。
- **多语言**：仅保留 **简体中文（默认）** 与 **English**：
  - `res/values/strings.xml`：简体中文（默认回退语言）
  - `res/values-en/strings.xml`：English
  - `res/xml/locales_config.xml` + `android:localeConfig`：Android 13+ 系统级应用语言配置
  - Android 13+ 通过 `LocaleManager`、低版本通过 `AppCompatDelegate.setApplicationLocales` 切换语言，首次启动默认设为简体中文（`zh-CN`）。

### 4. 异步并发与依赖注入
- **Kotlin Coroutines**（`1.10.2`）：`RimeDaemon` 统一管理 Rime 会话生命周期，`Channel` 保证 Rime 任务顺序执行，`Flow` 向 UI 与 IME 广播 `RimeMessage`。
- **Kodein-DI**（`7.30.0`）：通过 `InputDependencyManager` 组织输入法服务与各键盘窗口的依赖注入。

### 5. 数据存储、序列化与文件访问
- **Room**（`2.7.2`）+ **Paging**（`3.3.6`）：剪贴板历史与收藏（常用语）本地数据库与分页加载（使用 KSP 生成代码，导出 Schema 至 `app/schemas`）。
- **SharedPreferences**：通过 `AppPrefs` 与自定义 `PreferenceDelegate` / `PreferenceDelegateOwner` 实现类型安全偏好项与变更监听。
- **SnakeYAML**（`2.6`）：解析 Rime 主题（`myrime.trime.yaml`）与 YAML 配置。
- **Kotlinx Serialization JSON**（`1.9.0`）+ **Kotlin Parcelize**：导航路由与数据序列化。
- **存储与权限**：数据保存在 App 私有目录，通过系统 **SAF**（`CreateDocument` / `OpenDocument`）进行个人词库与日志导出导入，并提供 `RimeDataProvider`（`DocumentsProvider`）与 `FileProvider`，无需外部存储权限。

### 6. 编译期代码生成与日志
- **`:codegen` 模块（自研 KSP 处理器）**：基于 KSP `2.3.2` + KotlinPoet `2.2.0`，通过 `GenKeyMapping` 在编译期生成按键映射代码。
- **Timber**（`5.0.1`）：统一日志接口，配合 `LogActivity` 提供实时日志与崩溃日志查看/导出。

---

## 四、原生输入法引擎层（C++ / JNI / Git Submodules）

通过 `app/src/main/jni/CMakeLists.txt` 静态链接并编译为单一动态库 **`librime_jni.so`**（本地增量调试时可复用预编译库放入 `app/prebuilt/arm64-v8a/` 跳过 CMake/NDK 编译）：

| 类别 | 组件 / 子模块 | 说明 |
| --- | --- | --- |
| 核心引擎 | `librime` | Rime 输入法核心库 |
| JNI 桥接 | `librime_jni` | Kotlin 与 `librime` C API 之间的胶水层 |
| Rime 插件 | `librime-lua`（含 `librime-lua-deps`） | Lua 脚本扩展支持 |
| Rime 插件 | `librime-octagram` | 语法模型插件 |
| Rime 插件 | `librime-predict` | 预测联想插件 |
| 繁简转换 | `OpenCC` | 开放中文转换库及词典数据 |
| C++ 底层依赖 | `Boost` | 正则、文件系统等基础库 |
| C++ 底层依赖 | `glog` | 日志库 |
| C++ 底层依赖 | `yaml-cpp` | YAML 解析 |
| C++ 底层依赖 | `LevelDB` + `Snappy` | 用户词典存储与压缩 |
| C++ 底层依赖 | `marisa-trie` | 高效词典 Trie 索引 |
| 词库与配置 | `app/data/rime/myrime`（`MyRimeConfig`） | 个人自然码双拼 + 虎码方案与 `myrime.trime.yaml` 主题 |
| 词库与配置 | `app/data/rime/prelude`（`rime-prelude`） | 符号、按键绑定、标点等基础配置 |

---

## 五、构建系统、代码规范与 CI/CD

### 1. 构建体系
- **Gradle `9.5.1`**（`gradle-9.5.1-all.zip`）+ **Android Gradle Plugin `8.13.1`**
- **Version Catalog**：`gradle/libs.versions.toml` 集中管理依赖与插件版本
- **Composite Build（`build-logic`）**：自定义 Gradle 约定插件：
  - `AndroidAppConventionPlugin`：统一应用基础构建配置
  - `NativeBaseConventionPlugin` / `NativeAppConventionPlugin`：NDK/CMake 配置；检测到 `app/prebuilt/` 时自动跳过 C++/NDK 重编
  - `NativeCacheHashPlugin`：计算原生依赖哈希，供 CI 复用 JNI 缓存
  - `DataChecksumsPlugin`：生成资源校验和，用于运行时判断资产更新
  - `OpenCCDataPlugin`：处理并打包 OpenCC 词典数据

### 2. 代码规范与测试
- **Kotlin 格式检查**：Spotless `8.1.0` + ktlint `1.7.1`（`build.gradle.kts`）
- **C++ 格式规范**：`.clang-format`
- **单元测试**：JUnit `4.13.2` + Kotest `6.0.7`（运行在 JUnit Platform）

### 3. CI/CD 与发版流程
- **GitHub Actions**（`.github/workflows/`）：
  - `commit-ci.yml` / `pull-request-ci.yml`：常规提交与 PR 检查构建
  - `nightly-ci.yml`：每日构建
  - `release-ci.yml`：推送 `v*.*.*` tag 或手动触发，运行在 `ubuntu-24.04`，仅编译 `arm64-v8a`，支持 JNI 缓存复用、CI 预编译 Rime 词库（`script/prebuild-rime-data.sh`，避免首次安装长时间部署）、自动签名与发布 GitHub Release
- **版本与更新日志**：`release-it`（`.release-it.json`）+ `git-cliff`（`cliff.toml`）

---

## 六、工程模块与核心包结构

```text
ZrmTigerGo/
├── build-logic/            # 自定义 Gradle 约定插件（Composite Build）
├── codegen/                # KSP 编译期代码生成模块（GenKeyMapping）
├── script/                 # 预编译 Rime 数据等辅助脚本
├── docs/                   # 项目文档（含本地隔离模拟器指南、技术栈说明等）
└── app/
    ├── data/rime/          # Git Submodules：myrime（MyRimeConfig）与 prelude
    └── src/main/
        ├── assets/shared/  # 软链至 myrime/prelude 的共享 Rime 资源与 opencc
        ├── jni/            # C++ 原生引擎、librime 插件、OpenCC 与 CMakeLists.txt
        ├── res/            # 浅/深色令牌、默认中文 strings.xml 与 values-en/strings.xml
        └── java/com/osfans/trime/
            ├── core/       # RimeApi / JNI 封装与数据模型
            ├── daemon/     # RimeDaemon 生命周期与会话管理
            ├── data/       # AppPrefs、Room 数据库、Theme/ColorManager、UserDictManager
            ├── ime/        # 输入法服务、键盘布局、候选条、剪贴板、快捷菜单、DI
            ├── provider/   # RimeDataProvider（DocumentsProvider）
            ├── receiver/   # 部署/同步广播接收器（RimeIntentReceiver）
            ├── ui/         # HomeFragment、SettingsCardKit、SetupActivity、LogActivity 等
            └── util/       # 工具类与 YAML 解析封装
```
