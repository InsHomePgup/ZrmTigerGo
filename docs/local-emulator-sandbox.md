# 本地隔离区模拟器调试指南（Windows + WSL2）

本文记录在 Windows 宿主机上通过完全隔离的目录 **`C:\AndroidSandbox`** 安装便携版 Android Studio、SDK、Android 14 模拟器，并在 WSL2 中复用预编译 JNI 快速构建与调试 `ZrmTigerGo` 的完整流程。

> **设计目标**：所有工具、缓存、AVD 镜像均集中在 `C:\AndroidSandbox` 单一目录内，不写入 `Program Files`、`AppData`、`~/.android`、`~/.gradle`，也不占用 WSL2 虚拟磁盘空间。不用时直接删除该目录即可彻底清理。

---

## 一、隔离区目录结构

```text
C:\AndroidSandbox\
├── android-studio\          # 便携版 Android Studio（已改写 bin\idea.properties）
├── studio-data\             # Android Studio 的隔离数据目录
│   ├── config\              #   设置与配置
│   ├── system\              #   索引与缓存
│   ├── plugins\             #   插件
│   └── log\                 #   日志
├── sdk\                     # Windows 侧 Android SDK（供模拟器运行）
│   ├── cmdline-tools\latest\
│   ├── platform-tools\      #   adb.exe
│   ├── emulator\            #   emulator.exe
│   └── system-images\android-34\google_apis\x86_64\  # Android 14（自带 ARM64 转译）
├── avd\                     # 虚拟设备（ZrmTigerGo_Pixel7）
├── android-home\            # ANDROID_USER_HOME（密钥、分析配置等）
├── linux-jdk\               # WSL2 内使用的 Temurin JDK 17
├── linux-sdk\               # WSL2 内使用的 Android SDK 35（platforms;android-35 / build-tools;35.0.0）
├── gradle-home\             # GRADLE_USER_HOME（Gradle 发行版与依赖缓存）
├── zrmtigergo-debug.apk     # 最新构建出的 Debug 安装包
├── launch-studio.bat        # 一键启动隔离版 Android Studio
└── launch-emulator.bat      # 一键启动 ZrmTigerGo_Pixel7 模拟器
```

---

## 二、快速启动

### 启动模拟器
双击 **`C:\AndroidSandbox\launch-emulator.bat`**（内容如下）：

```bat
@echo off
set ANDROID_HOME=C:\AndroidSandbox\sdk
set ANDROID_SDK_ROOT=C:\AndroidSandbox\sdk
set ANDROID_USER_HOME=C:\AndroidSandbox\android-home
set ANDROID_AVD_HOME=C:\AndroidSandbox\avd
start "" "C:\AndroidSandbox\sdk\emulator\emulator.exe" -avd ZrmTigerGo_Pixel7
```

### 启动 Android Studio
双击 **`C:\AndroidSandbox\launch-studio.bat`**。

`C:\AndroidSandbox\android-studio\bin\idea.properties` 末尾已追加以下隔离配置：

```properties
# Isolated sandbox paths
idea.config.path=C:/AndroidSandbox/studio-data/config
idea.system.path=C:/AndroidSandbox/studio-data/system
idea.plugins.path=C:/AndroidSandbox/studio-data/plugins
idea.log.path=C:/AndroidSandbox/studio-data/log
```

---

## 三、本地快速增量构建与安装调试

### 1. 在 WSL2 中构建 Debug APK（跳过 C++/NDK 重编）

本项目 `NativeBaseConventionPlugin` 在检测到 `app/prebuilt/` 存在时，会自动跳过耗时的 CMake/NDK 编译（`librime` / `OpenCC` / `Boost`）。

只需从任意已发布的 `arm64-v8a` APK 中提取 `librime_jni.so` 放到 `app/prebuilt/arm64-v8a/librime_jni.so` 即可：

```bash
# 例：从 GitHub Release 下载 v1.2.1 APK 并提取 lib/arm64-v8a/librime_jni.so
mkdir -p app/prebuilt /tmp/zrm-apk-extract
gh release download v1.2.1 -R InsHomePgup/ZrmTigerGo -D /tmp/zrm-apk-extract --clobber
unzip -q /tmp/zrm-apk-extract/*-arm64-v8a-release.apk "lib/arm64-v8a/*" -d /tmp/zrm-apk-extract
cp -r /tmp/zrm-apk-extract/lib/arm64-v8a app/prebuilt/
rm -rf /tmp/zrm-apk-extract
```

> ⚠️ 注意：提交代码前请确认不要把 `app/prebuilt/` 下的 `.so` 二进制误提交到 Git（如果只需要在改 Kotlin/UI 时本地调试，用完可删除）。

在 WSL2 中执行构建（依赖隔离区的 Linux JDK 17、SDK 35 与 Gradle 缓存）：

```bash
cd /home/user/github/temp-work/ZrmTigerGo
export JAVA_HOME=/mnt/c/AndroidSandbox/linux-jdk
export ANDROID_HOME=/mnt/c/AndroidSandbox/linux-sdk
export ANDROID_SDK_ROOT=/mnt/c/AndroidSandbox/linux-sdk
export ANDROID_USER_HOME=/mnt/c/AndroidSandbox/android-home
export GRADLE_USER_HOME=/mnt/c/AndroidSandbox/gradle-home
export BUILD_ABI=arm64-v8a

./gradlew :app:assembleDebug --no-daemon
cp app/build/outputs/apk/debug/*.apk /mnt/c/AndroidSandbox/zrmtigergo-debug.apk
```

### 2. 安装到 Windows 模拟器并启动

在 Windows PowerShell 中执行（或从 WSL2 调用 `cd /mnt/c/AndroidSandbox && powershell.exe ...`）：

```powershell
$env:ANDROID_HOME = 'C:\AndroidSandbox\sdk'
$env:ANDROID_USER_HOME = 'C:\AndroidSandbox\android-home'
$adb = 'C:\AndroidSandbox\sdk\platform-tools\adb.exe'

& $adb start-server
& $adb devices
& $adb install -r C:\AndroidSandbox\zrmtigergo-debug.apk
& $adb shell am start -n com.osfans.trime.myconfig.debug/com.osfans.trime.ui.main.MainActivity
```

### 3. 查看崩溃与运行日志

```powershell
# 仅看 Java/Kotlin 崩溃堆栈
& $adb logcat -d -s AndroidRuntime:E

# 实时查看应用与 Rime 日志
& $adb logcat -s rime.trime:* AndroidRuntime:E
```

也可以直接把 `C:\AndroidSandbox\zrmtigergo-debug.apk` 拖进模拟器窗口完成安装。

---

## 四、从零重建隔离区（备用）

如果清理后需要重新搭建：

1. **初始化构建必需的轻量 submodule**（无需拉全量 `librime-lua` / `snappy` 等 C++ 依赖）：
   ```bash
   git submodule update --init --depth 1 app/src/main/jni/OpenCC app/src/main/jni/librime app/data/rime/prelude
   ```
   - `OpenCC`：提供 OpenCC 词典数据及版本号
   - `librime`：提供 `BuildConfig.LIBRIME_VERSION` 版本描述
   - `prelude`：补全 `assets/shared/` 下 `symbols.yaml`、`key_bindings.yaml`、`punctuation.yaml` 软链
2. **下载官方工具包**到 `C:\AndroidSandbox\downloads\`：
   - Android Studio 便携版 ZIP（`developer.android.com/studio` → ZIP 版）
   - Android Command-Line Tools（Windows 版与 Linux 版各一份）
   - Temurin JDK 17（Linux x64 tar.gz）
3. **解压并安装 SDK 组件**：
   - Windows 侧安装：`platform-tools`、`emulator`、`system-images;android-34;google_apis;x86_64`
   - Linux 侧安装：`platforms;android-35`、`build-tools;35.0.0`
4. **创建虚拟设备**：
   ```bat
   avdmanager.bat create avd -n ZrmTigerGo_Pixel7 -k "system-images;android-34;google_apis;x86_64" -d pixel_7 -f
   ```
   在 `C:\AndroidSandbox\avd\ZrmTigerGo_Pixel7.avd\config.ini` 中确认：
   ```ini
   hw.keyboard=yes
   hw.ramSize=4096
   hw.gpu.enabled=yes
   hw.gpu.mode=auto
   ```
5. 构建完成后可删除 `C:\AndroidSandbox\downloads\` 释放约 2 GB 临时压缩包空间。

---

## 五、WSL2 + Windows 混合调试踩坑记录

1. **不要在 WSL2 的 `/home/...` 目录下直接调用 Windows `.exe`**
   - `cmd.exe`、`emulator.exe`、`adb.exe` 会提示不支持 UNC 路径（`\\wsl.localhost\...`）或直接挂起。
   - **解决**：调用任何 Windows `.exe` 前先 `cd /mnt/c/AndroidSandbox`。
2. **从 WSL2 向 Windows `.exe` 传递环境变量需要 `WSLENV`**
   - 默认情况下 WSL2 的 `ANDROID_HOME`、`ANDROID_AVD_HOME` 不会传入 Windows 进程。
   - **解决**：配合 `WSLENV=ANDROID_HOME:ANDROID_SDK_ROOT:ANDROID_USER_HOME:ANDROID_AVD_HOME` 传入 `C:\AndroidSandbox\...` 形式的值。
3. **新版 `cmdline-tools` 中 `sdkmanager.bat` 管道传 `y` 会阻塞**
   - `sdkmanager` 已迁移到新的 `android.exe`（Android CLI），不再需要 `--licenses`，管道重定向容易卡住。
   - **解决**：直接使用 `android.exe --no-metrics sdk install "platform-tools" "emulator" "system-images;android-34;google_apis;x86_64"`。
   - `avdmanager.bat` 如需非交互运行，使用 `< NUL` 而不是 `echo no |`。
4. **WSL2 中直接执行 `adb.exe` 启动 daemon 容易因 stdout 管道继承而卡住**
   - **解决**：通过 `powershell.exe -NoProfile -Command "& 'C:\AndroidSandbox\sdk\platform-tools\adb.exe' start-server; ..."` 调用，或在 Windows 终端直接操作。
5. **ARM64 APK 运行要求**
   - `ZrmTigerGo` 仅打包了 `arm64-v8a`，必须使用 **Android 11 (API 30) 及以上** 的 `google_apis` x86_64 镜像（自带 ARM64 转译）；此处选用 Android 14（API 34）。
6. **在 Windows 上验证硬件加速**
   - 执行 `emulator.exe -accel-check`，确认输出 `WHPX(...) is installed and usable.`。
7. **WSL2 9P 挂载性能提示**
   - 隔离区放在 `C:\AndroidSandbox`（NTFS）可确保零占用 WSL `.vhdx` 且清理最彻底，但首次在 WSL2 内解压 SDK / 执行 Gradle 依赖下载会比原生 ext4 慢一些（首次全量构建约 10–16 分钟，后续有缓存会快很多）。

---

## 六、彻底清理硬盘空间

1. 关闭模拟器和 Android Studio 窗口。
2. 如需释放 `adb` 占用，在 PowerShell 执行 `taskkill /F /IM adb.exe`。
3. 直接删除整个隔离目录：
   ```powershell
   Remove-Item -Recurse -Force C:\AndroidSandbox
   ```
4. （可选）清理项目仓库内的构建产物与预编译库：
   ```bash
   cd /home/user/github/temp-work/ZrmTigerGo
   rm -rf app/build app/prebuilt build
   ```

---

## 七、当前进度与下次继续步骤（2026-12-29）

### 已完成
- **代码全面重构与精简**（工作区尚未提交到 Git）：
  - 全新单页卡片式设置 UI（`HomeFragment` + `SettingsCardKit`），浅/深纯色 + 系统蓝强调色。
  - 改为 App 私有目录，免全部外部存储权限；首次向导精简为 2 步（启用 → 选择）。
  - 锁定 `MyRime` 主题（已删 `trime.yaml`、`tongwenfeng.trime.yaml`、`ios.trime.yaml`），外观三段式切换同步作用于 App 与键盘。
  - 彻底移除未用模块（液体键盘、分词窗口、悬浮候选窗、自定义音效、后台定时同步、物理键盘 Hook、TTS/语音、旧 PreferenceScreen 设置页等）。
  - 移除 `aboutlibraries`、`androidx.preference`、`androidx.work`、`xxpermissions` 依赖。
- **隔离环境 `C:\AndroidSandbox` 已搭好**：便携版 Android Studio、Windows SDK/模拟器（Android 14 `google_apis;x86_64`）、AVD `ZrmTigerGo_Pixel7`、Linux JDK 17 + SDK 35 + Gradle 9.5.1 缓存全部就位，临时安装包 `downloads/` 已清理。
- **首次本地构建成功**：`./gradlew :app:assembleDebug` 0 错误通过（复用 `v1.2.1` 提取的 `app/prebuilt/arm64-v8a/librime_jni.so`），成品 APK 已放在 **`C:\AndroidSandbox\zrmtigergo-debug.apk`**（约 40 MB）。
- **模拟器可正常拉起**（WHPX 硬件加速已确认可用）。

### 待办 / 下次直接继续
1. **最省事的 2 步看界面**：
   - 双击 **`C:\AndroidSandbox\launch-emulator.bat`** 启动模拟器并等待桌面出现；
   - 直接把 **`C:\AndroidSandbox\zrmtigergo-debug.apk`** 拖进模拟器窗口安装并打开 **ZrmTigerGo (Debug)**。
2. **重点验收项**：
   - 新 2 步引导页（不再请求存储权限）；
   - 首页 Hero 状态卡（「测试输入」与「重新部署」按钮）；
   - 外观三段式切换（`跟随系统 / 浅色 / 深色`）是否同步切换 App 与键盘；
   - 键盘高度滑块、输入方案管理页、键盘 `•••` 菜单 4 格精简排布、剪贴板/常用语与个人词库 SAF 导出导入。
3. **如遇问题**：在 Windows PowerShell 用本文第三节的 `$adb logcat -d -s AndroidRuntime:E` 抓取崩溃堆栈即可定位。
4. **后续收尾**：验证满意后提交当前重构改动（**注意不要把 `app/prebuilt/` 提交进 Git**），若需正式包可推 tag 走 GitHub Actions `release-ci.yml`。

