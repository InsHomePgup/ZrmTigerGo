<!--
SPDX-FileCopyrightText: 2015 - 2024 Rime community

SPDX-License-Identifier: GPL-3.0-or-later
-->

# ZrmTigerGo

**仅供个人使用**的 Trime（同文输入法）定制版，fork 自 [osfans/trime]，内嵌了我自己的 Rime 配置仓库
[InsHomePgup/MyRimeConfig] 作为默认方案数据。装完 APK 即可直接使用，不需要再手动导入配置。

[osfans/trime]: https://github.com/osfans/trime
[InsHomePgup/MyRimeConfig]: https://github.com/InsHomePgup/MyRimeConfig

## 这是什么

这个仓库唯一的目的，是把我自己的 Rime 配置（[MyRimeConfig][InsHomePgup/MyRimeConfig]）打包进
Trime 的 Android APK，做成一个"装完即用"的输入法安装包，让手机上的输入体验和 macOS / Windows /
iOS 上保持一致，不用再手动同步词库、方案、Lua 脚本。

**不是**面向公众发布的通用输入法应用，没有为其他人的使用场景做适配，只根据我自己的需要维护。

## 内置输入方案

默认启用（见 `MyRimeConfig` 的 `default.yaml` 中 `schema_list`）：

| 方案 | 说明 |
|------|------|
| 虎码单字 (`tiger`) | 虎码形码，纯单字模式，候选旁显示拆分提示；按 `` ` `` 可切换自然码双拼反查（词组逐字显示虎码编码）；支持无前缀直接打英文 |
| 自然码双拼 (`double_pinyin`) | 自然码双拼方案，词库基于 [雾凇拼音](https://github.com/iDvel/rime-ice)，带 emoji 候选 |

仓库里还带了其他几个方案（`rime_ice`、`PY_c`、`radical_pinyin`、`stroke`、`easy_english`、
`core2022`、`melt_eng`），默认没有启用；如果需要，可以在 App 内「方案」设置里手动勾选启用。

方案本身的详细说明见 [MyRimeConfig 的 README][InsHomePgup/MyRimeConfig]。

## 下载安装

Release 页面提供已签名的正式版 APK：

👉 [Releases](https://github.com/InsHomePgup/ZrmTigerGo/releases)

只提供 `arm64-v8a` 一个 APK，适用于近几年的安卓手机（很老的 32 位手机不支持）。电脑上的
Android 模拟器请用 Android 11 及以上的镜像，它们自带 ARM 转译，可以直接装这个 APK。

`applicationId` 已改为 `com.osfans.trime.myconfig`，签名也和官方 Trime（`com.osfans.trime`）
不同，所以可以和官方版同时安装。

## 使用方法

### 首次设置

打开「ZrmTigerGo」，完成两步设置向导即可使用（**无需任何文件存储权限**）：

1. **启用输入法**：跳到系统设置后，打开「ZrmTigerGo」的开关
2. **选择输入法**：在弹出的列表里选「ZrmTigerGo」作为当前输入法

数据存放在 App 私有目录中（无需手动申请外部存储权限，也不会与官方 Trime 的 `/sdcard/rime` 冲突）。
回到 App 主界面，顶部状态卡显示「ZrmTigerGo 已就绪」即可打字；如需备份或迁移词库，
可通过「个人词库备份」使用系统文件选择器导出/导入 `.txt` 文件。

### 打字

- 默认方案是**虎码单字**，另一个内置方案是**自然码双拼**
- **切换方案**：长按键盘底排空格左边的「中文/西文」键，弹出方案选单后选择
- **中英文切换**：单击同一个「中文/西文」键
- 虎码里按 `` ` ``（长按 `z` 键）进入自然码双拼反查，用拼音查虎码编码
- 拆分提示、emoji 候选等开关也在方案选单里

### App 里的设置

应用已全面重构为极简**单页卡片式设置界面**（浅/深纯色 + 系统蓝强调色，与 `MyRime` 键盘风格统一）：

| 分组 | 内容 |
|---|---|
| 顶部状态卡 | 输入法启用/切换状态引导、「测试输入」与「重新部署」快捷按钮 |
| 输入与方案 | 启用/管理方案（虎码、双拼等）、中英切换提示、系统自动填充建议 |
| 外观与手感 | 外观模式（跟随系统 / 浅色 / 深色，同步作用于 App 与键盘）、键盘高度滑块、按键振动与时长、按键音效与音量 |
| 剪贴板与常用语 | 监听剪贴板、工具栏粘贴建议、粘贴后返回键盘、历史保留条数 |
| 数据与排错 | 个人词库导出/导入备份与用户数据同步（SAF 免权限）、实时日志 |

### 遇到问题

**打字直接上屏英文、没有候选**：

1. 在 App 首页点击「重新部署」，看提示是「部署完成」还是「部署失败」
2. 单击「中文/西文」键，确认当前不是西文模式
3. 切到自然码双拼试试，判断是所有方案都不行，还是只有某个方案不行

**要查看详细日志**：App 首页 →「数据与排错」→「查看实时日志」。先点一次「重新部署」，再看日志里
带 `E` 或 `rime` 字样的行。

**装新版本后配置没有更新**：内置的方案和词库在装新版本时会自动同步，在 App 首页点一次「重新部署」
即可生效。

## 和官方 Trime 的区别

- `app/data/rime/myrime` 用 git submodule 指向 [MyRimeConfig][InsHomePgup/MyRimeConfig]，替换了
  官方默认的 `prelude`/`luna-pinyin`/`stroke`/`essay` 四个方案仓库
- `app/src/main/assets/shared/` 下的符号链接改为指向 `myrime/rime/`（由 `script/link-custom-data.sh`
  生成）
- `myrime/rime/opencc/` 里的 OpenCC 词典（虎码拆分 `hu_cf`、`emoji` 等）由构建任务
  `installOpenCCData` 和官方 OpenCC 数据一起拷进 `assets/shared/opencc`
  （见 `build-logic/convention/src/main/kotlin/OpenCCDataPlugin.kt`）。这个目录**不能**用符号链接，
  否则构建时官方数据会写进 submodule
- `applicationId` 改为 `com.osfans.trime.myconfig`，App 名称改为「ZrmTigerGo」，用于和官方版共存
- 锁定默认主题为 `MyRime`（`myrime.trime.yaml`），从 [MyRimeConfig][InsHomePgup/MyRimeConfig] 统一生成，
  保持与 iOS 元书相同的布局与纯色深浅配色，并默认开启边缘按键区域扩展和单行逗号长按弹窗；
  已移除 `trime.yaml`、`tongwenfeng.trime.yaml`、`ios.trime.yaml` 及主题/配色切换 UI，仅保留跟随系统/浅色/深色设置
- 数据目录改为 App 私有目录（`shared/` 与 `user/`），移除全部外部存储权限；个人词库通过系统文件选择器导出/导入备份
- 全面重构设置界面为单页极简卡片式 UI，并移除未使用模块（液体键盘、分词窗口、悬浮候选窗、自定义音效、后台定时同步、物理键盘 Hook、TTS/语音、旧 PreferenceScreen 设置页等）
- CI 工作流全部只跑 ubuntu；`Release` 支持在推送 `v*.*.*` tag（如 `release-it` 发版）时自动构建并发布 APK，
  也保留手动触发
  （`permissions: contents: write` 让 fork 上默认的 `GITHUB_TOKEN` 有权限推 tag、建 Release）
- 版本号用自己的编号（`v1.0.0`、`v1.0.1`…），不跟随上游的 `v3.3.x`。tag 名会通过
  `git describe` 成为 App 里显示的版本号
- 其余代码、构建方式、Trime 本身的功能均未改动，完整开发文档见官方仓库 [osfans/trime]

## 更新配置后如何出新 APK

1. 照常修改 [MyRimeConfig][InsHomePgup/MyRimeConfig] 并 push（那边不需要为安卓做任何改动）
2. 在本仓库执行：`git submodule update --init --remote app/data/rime/myrime`
3. 如果这次改动在 MyRimeConfig 的 `rime/` **顶层**新增了文件/目录，重新跑一次
   `script/link-custom-data.sh` 补建符号链接（已有文件内容的更新、子目录如 `lua/`、`opencc/`
   里的新增文件都不需要这步）。`opencc` 与 `build` 目录会被跳过（`opencc` 由构建任务单独合并拷贝）
4. `git add app/data/rime/myrime && git commit -m "chore: update myrime"`。
   如果 MyRimeConfig 改了词库，先跑 `script/prebuild-rime-data.sh` 重新预编译（产物不提交，
   本地打包和 CI 都会用到最新的）
5. 发版本：在仓库根目录运行全局安装的 [release-it](https://github.com/release-it/release-it)（配置在 `.release-it.json`）：
   ```
   release-it            # 交互式确认版本号
   release-it --ci       # 直接按提交类型自动定版本
   release-it --dry-run  # 只看会发什么版本、生成什么更新日志，不做任何改动
   ```
   它会按 Conventional Commits 决定版本号（有 `feat` 升次版本号，如 1.0.3 → 1.1.0；
   只有 `fix` 等升修订号），把这次的改动写进 `CHANGELOG.md`，提交 `chore: 发布 vX.Y.Z`，
   打 tag 并推送（`v*.*.*` tag 推送后会自动触发 [Actions → Release](https://github.com/InsHomePgup/ZrmTigerGo/actions/workflows/release-ci.yml)
   构建并发布 APK）。只认 `v1.*` 的 tag，上游的 `v3.3.x` 不参与计算。要求在 `main` 上、工作区干净
6. 打包，二选一：
   - **本地**（约半分钟，需要 `key/` 和 `keystore.properties`）：`BUILD_ABI=arm64-v8a ./gradlew assembleRelease`，
     APK 在 `app/build/outputs/apk/release/`
   - **GitHub**：推送 `vX.Y.Z` tag 后会自动触发；也可到 [Actions → Release](https://github.com/InsHomePgup/ZrmTigerGo/actions/workflows/release-ci.yml)
     点 **Run workflow**，分支选 `main`，版本号填 release-it 刚发的那个（如 `v1.2.0`）。tag 已经存在，
     工作流会直接构建它并创建 Release，约 15–20 分钟后 APK 出现在
     [Releases](https://github.com/InsHomePgup/ZrmTigerGo/releases) 页面

本仓库自己的更新日志是 `CHANGELOG.md`（从 v1.1.0 开始）；上游 osfans/trime 原来的更新日志移到了
`docs/CHANGELOG-upstream.md`。

所有工作流都只在 ubuntu 上跑，push 分支不会自动构建；只有推送 `v*.*.*` tag 时会自动触发正式版 Release 构建。
想在发正式版之前先试一下，可以在 [Actions → Commit](https://github.com/InsHomePgup/ZrmTigerGo/actions/workflows/commit-ci.yml) 页面点
**Run workflow** 构建 debug 版，跑完后在该次运行页面底部的 Artifacts 下载 `trime-ubuntu-24.04`（包名带 `.debug`，可以和
正式版同时安装）。

## 没有安卓手机怎么测试

- **方案逻辑**（Lua、反查、词库）是 librime 跑的，桌面和安卓是同一套，可以先在小狼毫/鼠须管上验证
- **安卓上的效果**：把 Release 里的 APK 发给有安卓手机的人安装；或者在电脑上用
  Android Studio 自带的模拟器（Android 11+ 镜像）安装，把 APK 拖进模拟器窗口即可。
  Windows + WSL2 隔离区本地构建与模拟器调试说明见 [docs/local-emulator-sandbox.md](docs/local-emulator-sandbox.md)

## 上游项目

Trime 本体的介绍、开发环境搭建、贡献指南等请参考官方仓库文档：
[简体中文](README_sc.md) | [繁體中文](README_tc.md) | [官方仓库 osfans/trime](https://github.com/osfans/trime)
