# 领克助手 (LynkCo Assistant)

<p align="center">
  <strong>领克车主全栈自动化套件：原生 Android 客户端 · GitHub Actions 云端无人值守 · Python 车况采集 CLI · UAA / GRIC 完整协议文档</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-Jetpack%20Compose%20%2B%20M3-3DDC84?logo=android&logoColor=white" alt="Android Jetpack Compose" />
  <img src="https://img.shields.io/badge/Kotlin-2.x%20%7C%20API%2026%2B-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Python-3.10%2B-3776AB?logo=python&logoColor=white" alt="Python 3.10+" />
  <img src="https://img.shields.io/badge/GitHub%20Actions-Cloud%20Auto%20Check--in-2088FF?logo=githubactions&logoColor=white" alt="GitHub Actions" />
  <img src="https://img.shields.io/badge/Release-v1.3.6-orange" alt="Release v1.3.6" />
  <img src="https://img.shields.io/badge/Tests-Python%20%2B%2026%20JUnit%20Pass-brightgreen" alt="Tests Passing" />
  <img src="https://img.shields.io/badge/License-MIT-green" alt="MIT License" />
</p>

---

## 目录

- [1. 项目简介](#1-项目简介)
- [2. 系统架构](#2-系统架构)
- [3. 三端核心能力对比矩阵](#3-三端核心能力对比矩阵)
- [4. 项目已有内容全览](#4-项目已有内容全览)
  - [4.1 原生 Android 客户端 (`lynkco-app` v1.3.6)](#41-原生-android-客户端-lynkco-app-v136)
  - [4.2 GitHub Actions 云端无人值守模板 (`github_template`)](#42-github-actions-云端无人值守模板-github_template)
  - [4.3 Python 命令行工具集（4 个脚本）](#43-python-命令行工具集4-个脚本)
  - [4.4 全量协议与逆向文档 (`API_DOCUMENTATION.md`)](#44-全量协议与逆向文档-api_documentationmd)
- [5. 重点打磨与已完善内容清单](#5-重点打磨与已完善内容清单)
- [6. 仓库目录结构与核心代码地图](#6-仓库目录结构与核心代码地图)
- [7. 快速开始](#7-快速开始)
  - [7.1 使用 Android 客户端（推荐）](#71-使用-android-客户端推荐)
  - [7.2 手动部署 GitHub Actions 云端模板](#72-手动部署-github-actions-云端模板)
  - [7.3 使用 Python 命令行采集与自动化工具](#73-使用-python-命令行采集与自动化工具)
- [8. 离线测试与算法验证](#8-离线测试与算法验证)
- [9. 安全与隐私设计](#9-安全与隐私设计)
- [10. 常见排错速查](#10-常见排错速查)
- [11. 免责声明与开源许可](#11-免责声明与开源许可)

---

## 1. 项目简介

**领克助手 (`LynkCo Assistant`)** 是一套面向量产领克车主的非官方开源全栈工具集。项目完整打通并验证了领克官方 App (`com.lynkco.customer` v4.3.x) 背后的两套核心网关体系：

1. **UAA 个人 / 积分 / 签到 / 任务 / 社区 / 领券中心网关**
   - 完整支持 **H5 渠道签名**（AliCloud API Gateway `HmacSHA256`，`X-Ca-Key=204644386`）与 **原生 Android 渠道签名**（`X-Ca-Key=203760416` + `SWGeelyCode` + `Content-MD5`）。
   - 完整实现安全签到所需的 **KeyVault 动态防重放场景签名 (`X-Signature`)** 及动态密钥 `40002` 轮转自动重试机制。
2. **GRIC 车联网 TSP v2.1 网关**
   - 完整实现 **GRIC v2.1 `HMAC-SHA256`** 21 白名单请求头签名、**`AES-128-CBC` VIN 车架号加密 (`X-VEHICLE-IDENTIFIER`)**、多车型 `tspHost` 动态路由以及通过 UAA OAuth2 `accessCode` 自动换取/续期 **RS256 JWT**。

基于上述底层协议，项目同时提供 **4 大完整组件**：

- **原生 Android 客户端 (`lynkco-app` · v1.3.6)**：基于 Jetpack Compose + Material 3（Apple Pure-White Gallery 极简视觉体系）打造，开箱即用，集成极验 v4 登录、每日安全签到、月度补签日历、日常任务自动化（分享、可配置开关与自定义多行文案的随机选文评论、领地伙伴打卡）、领券中心免费券一键拉取、GRIC 实时车况看板、WorkManager 本地定时、**应用内默认国内多节点加速自动检查并下载最新 Release APK（APK 头 + SHA-256 双校验覆盖升级）**、以及**零电脑一键部署和加密同步 GitHub Actions 云端签到**。
- **GitHub Actions 云端无人值守模板 (`github_template`)**：支持早晚双定时幂等执行签到/分享/打卡/免费领券、自动续期回写 `LYNKCO_SESSION` 保活、8 种第三方渠道消息推送、GitHub Job Summary 富文本报告及登录态失效 Issue 自动告警与自愈关闭。
- **Python 命令行工具集 (`lynkco_collect.py` / `lynkco_login.py` / `lynkco_sign.py` / `har_extract.py`)**：支持 UAA + GRIC 全量采集（JSON + Excel 友好 CSV 指标日志）、定时循环采集、无线 ADB 会话同步与单项任务脚本触发。
- **完整接口与协议参考手册 ([API_DOCUMENTATION.md](./API_DOCUMENTATION.md))**：720+ 行系统化文档，涵盖双网关签名规范、登录与风控链路、全部已验证接口、APK 反编译/抓包扩展接口全量索引及 11 类排错指南。

---

## 2. 系统架构

```mermaid
flowchart LR
    subgraph Clients["客户端与执行端"]
        APP["Android 客户端 (v1.3.6)<br/>lynkco-app · Compose + M3 + WorkManager"]
        GHA["GitHub Actions 云端模板<br/>runner.py + daily_checkin.yml"]
        CLI["Python 命令行套件<br/>lynkco_collect / login / sign / har_extract"]
    end

    subgraph CloudSync["端到端云同步与通知"]
        REPO["个人私有运行仓库<br/>一键部署模板 & 动态改写 Cron"]
        SECRETS["GitHub Actions Secrets<br/>纯 JVM Libsodium SealedBox 加密"]
        PUSH["8 渠道消息推送 + Issue 告警<br/>PushPlus / Server酱 / 企微 / 飞书<br/>钉钉 / ntfy / Telegram / Bark"]
    end

    subgraph Gateways["领克 / 吉利云端网关"]
        UAA_H5["UAA H5 网关 (204644386)<br/>登录 / 极验 / 资产 / 任务 / 领券"]
        UAA_NATIVE["UAA 原生网关 (203760416) + KeyVault<br/>动态密钥 / 安全签到 / 补签"]
        GRIC["GRIC TSP v2.1 网关<br/>车辆列表 / 实时车况 / 能力集 / 车联消息"]
    end

    APP -- "1. 一键部署脚本与定时策略" --> REPO
    APP -- "2. SealedBox 加密写入 Session/推送" --> SECRETS
    SECRETS -- "3. 运行时解密 & 续期后 PyNaCl 回写" --> GHA
    REPO --> GHA
    GHA -- "4. Job Summary / 8 渠道推送 / 失效 Issue" --> PUSH
    APP -- "5. 每 30 分钟轮询云端回执弹本机通知" --> GHA

    APP --> UAA_H5 & UAA_NATIVE & GRIC
    GHA --> UAA_H5 & UAA_NATIVE
    CLI --> UAA_H5 & UAA_NATIVE & GRIC
```

---

## 3. 三端核心能力对比矩阵

| 功能模块 | Android 客户端 (`lynkco-app`) | GitHub Actions 云端模板 | Python CLI (`lynkco_collect.py` 等) |
| --- | :---: | :---: | :---: |
| 手机号短信验证码 / 账号密码登录（内置极验 v4） | ✅（三模式含手动导入） | 使用加密同步 Session | ✅（交互式 + `lynkco_login.py`） |
| 无线 ADB 会话同步 / HAR 抓包 Token 提取 | 导出兼容 Session JSON | — | ✅（`--adb-sync` / `har_extract.py`） |
| UAA Token 自动续期 & OAuth2 换取 GRIC JWT | ✅（全自动刷新） | ✅（续期后自动回写 Secret） | ✅（全自动刷新） |
| 每日原生安全签到（`KeyVault SIGN_IN` + `40002` 重试） | ✅（支持启动/刷新自动签到） | ✅（早晚幂等执行） | ✅（`--do-sign` / `lynkco_sign.py`） |
| 月度签到日历 & 消耗补签卡一键补签 | ✅（可视化月历补签） | — | ✅（`lynkco_sign.py`） |
| 自动完成「分享热爱」任务闭环 | ✅（一键触发） | ✅（幂等检测 + 自动执行） | ✅（`--do-share`） |
| 探索文章自动发表评论 | ✅（支持自定义文案/文章 ID） | — | ✅（`--do-comment`） |
| 「领地伙伴」自动筛选可用门店 & 到店扫码打卡 | ✅（支持风控极验二验弹窗） | ✅（无头遇风控自动温和跳过） | ✅（`--do-partner-clockin`） |
| 领券中心全量扫描 & 免费优惠券一键拉取 | ✅（永久跳过 Co 积分券） | ✅（永久跳过 Co 积分券） | ✅（`--list-coupons` / `--pull-coupons`） |
| GRIC 实时车况（油量/续航/里程/胎压/门锁/定位/告警） | ✅（多车实时看板） | — | ✅（JSON 快照 + CSV 指标追加） |
| 定时自动执行 | ✅（WorkManager 每日定时） | ✅（云端双定时 + 随机防风控延迟） | ✅（`--loop --interval`） |
| 手机端可视化配置云端定时、部署与加密同步 | ✅（6 大设置子页） | 被客户端部署与管理 | — |
| 多渠道结果推送（8 渠道）& 登录失效告警 | ✅（本机通知 + 云端 30min 轮询） | ✅（8 渠道 + GitHub Issue 自愈） | — |

---

## 4. 项目已有内容全览

### 4.1 原生 Android 客户端 (`lynkco-app` v1.3.6)

独立 Android 工程（包名 `com.lynkco.assistant`，支持 Android 8.0+ / `minSdk 26`，`compileSdk 37`，Kotlin + Jetpack Compose + Material 3 + WorkManager + OkHttp + BouncyCastle）：

#### 1. 界面设计体系 (`ui/theme/GalleryTheme.kt` · `ui/components/GalleryComponents.kt`)
- 采用 **Apple Pure-White Gallery** 极简工业风视觉语言：纯白画布 (`#FFFFFF`)、四阶中性表面 (`#F5F5F7` / `#EAEAEF`)、高对比墨黑文字 (`#111113`) 与全局领克橙强调色 (`#E8521A`)。
- 内置克制减速动效曲线 `RamsEasing = cubic-bezier(0.22, 1, 0.36, 1)`、全局数据等宽数字排版 (`tnum`) 与 Edge-to-Edge 沉浸式状态栏/导航栏适配。
- 封装统一自定义组件库：`GallerySurface`、`GalleryButton`（多变体）、`GalleryIconButton`、`GalleryTextField`、`GallerySwitch`、`GalleryPill`、`GalleryHairline`、`GallerySectionHeader`、`GalleryInlineAlert`、`GalleryBottomSheet`、`GalleryToastHost`、`UserAvatar`。

#### 2. 登录与极验风控 (`ui/LoginScreen.kt` · `ui/GeetestWebViewDialog.kt`)
- 支持 **3 种登录模式**自由切换：
  1. **短信验证码登录（推荐）**：触发内置极验 v4 滑块 → 二次校验并发送短信 → 60 秒倒计时 → 完成登录并自动绑定设备记录。
  2. **账号密码登录**：内置领克 `AesCrypto` 密码加密；若新设备触发 `untrusted.device` 设备风控，自动提示并引导转入短信验证码登录绑定。
  3. **手动导入 Token**：支持直接粘贴已有 `uaa_token` 与 `uaa_refresh_token` 快速接入会话。
- **极验 Geetest v4 原生 WebView**：直接加载服务端下发的 `captcha4.geely.com` 原始验证页并注入 `JSInterface.gt4Notify`，统一服务于「发送短信」「密码登录」「领地伙伴打卡二次风控验证」三种场景。

#### 3. 主看板四大页签 (`ui/DashboardScreen.kt` · `ui/MainViewModel.kt`)
- **今日 (`TODAY`)**：
  - 打开或下拉刷新自动同步最新数据并检查执行每日安全签到；展示连续签到天数、补签卡余量与本周滚动签到条 (`WeekRollingStrip`)。
  - 集成日常任务一键自动化区域：展示能量体/积分任务进度，内置 **自动分享热爱**、**自动发表评论**（底部弹窗支持自定义评论文案与目标文章 ID）、**自动打卡领地伙伴**（底部弹窗支持自定义门店 `hbId` 与评价内容，触发风控自动拉起极验滑块重试）。
- **车况 (`VEHICLE`)**：
  - 多车画廊展示 (`VehicleGalleryUnit`)：车牌、昵称、车型、车系、颜色、VIN、T-Box ID / ICCID。
  - 核心车况大字指标 (`TelemetryBigMetric`)：剩余油量百分比、预估续航里程 (km)、总里程 (km)、平均油耗、12V 蓄电池电压 (V)、车内温度、引擎状态。
  - 安全与胎压监控：四轮胎压读数 (`TpmsItem`)、全车门锁闭合状态、驻车制动状态、GPS 经纬度定位、车联未读消息数（告警 / 提醒 / 总计）。
- **权益 (`ASSETS`)**：
  - 个人会员与资产总览：Co 积分余额、成长值、会员等级、勋章数、当前可用能量体、累计获得能量体及即将过期能量体与到期日期。
  - **月度签到日历 (`MonthCalendarSection`)**：按月高亮展示已签 / 漏签日期，点击漏签日期可直接消耗补签卡执行一键补签。
  - **领券中心 (`CouponCenterSection`)**：一键扫描全部在架优惠券，清晰区分「免费可领 / 已领取 / 需 Co 积分兑换」，点击 **一键拉取免费券** 自动领取全部符合条件的免费券并输出明细统计（扫描数 / 可领数 / 成功数 / 跳过积分券数）。
- **记录 (`RECORDS`)**：
  - 展示本机定时签到与 GitHub 云端自动签到渠道的当前运行状态。
  - 按时间倒序记录每一次签到、补签、任务执行、云端部署、加密同步、远程触发与云端回执日志（含接口路径、成功状态与完整消息）。

#### 4. 设置六大子页 (`ui/SettingsScreen.kt`)
采用目录总览 + 独立子页导航架构，所有可编辑子页具备草稿状态管理与退出保护：
1. **云端自动签到 (`CLOUD`)**：填写 GitHub 仓库（自动规范化 `owner/repo` / HTTPS URL）与 PAT，提供清晰的 3 步闭环操作：
   - **第 1 步**：一键部署内置云端模板（`runner.py`、`requirements.txt`、`README.md` 及根据当前定时策略动态生成的 `.github/workflows/daily_checkin.yml`）到仓库（空仓库免电脑直接初始化，已有仓库自动更新）。
   - **第 2 步**：一键将 `LYNKCO_SESSION`、`GH_PAT` 与推送渠道配置经 Libsodium SealedBox 本地加密后推送至 GitHub Actions Secrets。
   - **第 3 步**：一键远程触发 `workflow_dispatch` 立即测试，并可点击 **查结果并弹通知** 拉取最新云端运行结论。
   - 附加选项：开启「登录后自动同步到 GitHub」、开启「后台每 30 分钟轮询云端结果弹本机通知」、支持自定义 `GitHub API Base URL` 与工作流文件名。
2. **定时策略 (`TIMER`)**：统一管理 **本机 WorkManager 每日定时签到**（开关 + 时:分）与 **GitHub Actions 云端早晚双定时**（主执行时间 + 补漏执行开关与时间，保存后可直接重新部署更新云端 Cron）。
3. **结果推送 (`PUSH`)**：可视化选择并配置 **8 种推送渠道**（不启用 / PushPlus / Server酱 / 企业微信 / 飞书 / 钉钉 / ntfy / Telegram Bot / Bark），同步时自动映射到对应 GitHub Actions Secrets。
4. **账号与车辆 (`ACCOUNT`)**：展示登录账号信息、会员属性与已绑定车辆列表详情。
5. **会话凭据 (`CREDENTIALS`)**：支持脱敏掩码/明文切换查看 `uaa_token`、`uaa_refresh_token`、`uaa_device_id`、`account_id`、`gric_access_token`、`gric_refresh_token`、`gric_device_id`、`gric_user_id` 及各自过期时间，逐项一键复制。
6. **导出与维护 (`EXPORT`)**：一键复制标准 `.lynkco_session.json`（与 Python 采集脚本 100% 互通）、复制运行状态摘要、触发一次本机后台 Worker 立即测试、以及安全登出（清除本地认证凭据）。
7. **关于与更新 (`ABOUT`)**：在设置首页直接展示「关于」卡片（品牌标识、当前版本号/Build 号、直达检查/更新按钮）并可进入详情子页；默认内置国内多节点加速池（`edgeone / cdn / hk.gh-proxy.org`、`gh-proxy.com`、`ghfast.top` + GitHub 直连兜底），启动每 6 小时自动检测最新 Release，支持手动检查、进度条流式下载、APK 魔数与 SHA-256 双重完整性校验、FileProvider 一键拉起覆盖安装，并支持自定义优先加速前缀。

#### 5. 后台任务与系统通知 (`worker/` · `util/Notifier.kt` · `data/SessionStore.kt`)
- **`AutoSignWorker`**：基于 `WorkManager` 的 24 小时周期联网后台签到任务，按设定时间计算精准首次延迟；成功/失败/登录失效均通过高优先级通知渠道 (`lynkco_auto_sign_v2`) 推送系统通知，网络波动自动 `Result.retry()`。
- **`GitHubRunMonitorWorker`**：每 30 分钟联网轮询 GitHub Actions 最新工作流运行状态；检测到新的已完成 `runId` 后自动记录到本机日志并弹出成功/异常系统通知，避免重复打扰。
- **`SessionStore`**：采用 Android Keystore (`AES/GCM/NoPadding`) 对本地会话、PAT、推送配置与执行日志进行强加密持久化。

---

### 4.2 GitHub Actions 云端无人值守模板 (`github_template`)

位于 [`lynkco-app/app/src/main/assets/github_template/`](./lynkco-app/app/src/main/assets/github_template/)，既内置于 Android 客户端实现一键部署，也可直接复制到个人私有仓库独立使用：

- **工作流编排 ([daily_checkin.yml](./lynkco-app/app/src/main/assets/github_template/daily_checkin.yml))**：
  - **早晚双定时错峰调度**：默认北京时间 `09:17` 主执行（`17 1 * * *`，UTC `01:17`）+ `21:23` 幂等补漏（`23 13 * * *`，UTC `13:23`），避开 GitHub Actions UTC 00/12 点高峰及整 5 分钟刻度，并预留 `# SCHEDULE_START` / `# SCHEDULE_END` 锚点供手机 App 动态改写 Cron。
  - **防风控随机延迟**：定时触发时自动附加 `0–180s` 随机抖动 (`MAX_JITTER_SECONDS`)，手动触发默认勾选跳过延迟以便即时验证。
  - **并发互斥与手动开关**：配置 `concurrency` 锁防止并发竞争；`workflow_dispatch` 支持独立开关 `enable_sign`、`enable_share`、`enable_comment`、`enable_coupons`、`enable_partner_clockin`、`skip_jitter`。
- **云端执行器 ([runner.py](./lynkco-app/app/src/main/assets/github_template/runner.py))**：
  1. **自动续期与 Secret 回写保活**：运行前自动探测 UAA Token 有效性，过期时调用 `/auth/login/refresh` 刷新，并通过 `GH_PAT` + `PyNaCl SealedBox` 自动将最新 `LYNKCO_SESSION` 加密回写至仓库 Secret，实现长期无人值守。
  2. **五项核心任务全幂等执行**：
     - 每日安全签到（原生 `203760416` + `KeyVault SIGN_IN`，遇 `40002` 自动刷新密钥重试）
     - 分享热爱任务（幂等查状态 + 随机有效文章选取 + `getShareCode` → `reporting?type=99` → `ShareCount` → `shareReporting`）
     - 随机文章自动评论（可在 App「定时策略」自由开关与配置多行随机文案池，云端默认仅在主定时执行一次防止早晚重复刷评，拉取探索文章列表过滤无 `id` 动态后随机选文发评）
     - 领地伙伴打卡（幂等查状态 + 自动筛选可用门店；无头环境遇极验风控 `need.validate.check` 自动温和跳过不报错）
     - 领券中心免费券一键拉取（全分类扫描在架券，永久拦截并跳过 Co 积分兑换券，自动跳过门槛不符券）
  3. **多渠道通知与失效告警自愈**：
     - 每次运行写入结构化 Markdown 到 GitHub Actions `GITHUB_STEP_SUMMARY`。
     - 原生支持 **8 种推送渠道**（`PUSHPLUS_TOKEN`、`SERVERCHAN_SENDKEY`、`WECOM_WEBHOOK`、`FEISHU_WEBHOOK`、`DINGTALK_WEBHOOK`、`NTFY_URL`/`NTFY_TOKEN`、`TG_BOT_TOKEN`/`TG_CHAT_ID`、`BARK_URL`）。
     - 当登录态彻底失效无法刷新时，自动在仓库创建（或追加评论）标题为 `[领克自动签到] 登录态已失效，请在手机 App 重新同步` 的告警 Issue；当手机端重新同步且下次运行恢复正常时，自动关闭该告警 Issue。

---

### 4.3 Python 命令行工具集（4 个脚本）

| 脚本文件 | 行数 | 定位与核心能力 |
| --- | :---: | --- |
| [`lynkco_collect.py`](./lynkco_collect.py) | 1,774 | **全功能采集与自动化主 CLI**：覆盖 UAA + GRIC 双网关签名、无线 ADB 会话同步、交互登录、Token 自动刷新与 OAuth2 换票、每日安全签到、任务查询与自动分享/评论/领地伙伴打卡、领券中心扫描与免费券拉取、实时车况与能力集采集、定时循环采集（输出 `collected_data/lynkco_latest.json`、`history/collect_*.json` 及 Excel 友好 UTF-8 BOM `lynkco_metrics.csv`）与 `--selftest` 离线自检。 |
| [`lynkco_login.py`](./lynkco_login.py) | 373 | **独立 UAA 登录工具**：支持图形验证码获取、短信验证码发送 (`--send-sms`)、短信登录 (`--sms`)、密码登录 (`--pwd`)、Token 有效性校验 (`--check`) 及极验 `challenge` 获取说明 (`--explain`)。 |
| [`lynkco_sign.py`](./lynkco_sign.py) | 414 | **轻量级社区签到 CLI**：还原自 APK H5 bundle 与原生签名，支持单次查状态 (`--status`)、执行签到、补签、签名调试输出 (`--debug`) 与离线算法自检 (`--selftest`)。 |
| [`har_extract.py`](./har_extract.py) | 168 | **HAR 抓包凭据提取脚本**：解析 mitmproxy 导出的 HAR 文件，自动剔除 Aliyun SLS 日志 token (`LOG STS.*`)，提取并解码真实三段式 JWT，支持 `--show` 打印载荷与 `--save` 写入 `.lynkco_token`。 |

<details>
<summary>展开查看 <code>lynkco_collect.py</code> 全部 22 个命令行参数速查表</summary>

| 参数 | 说明 |
| --- | --- |
| `--session <path>` | 会话持久化文件路径（默认 `.lynkco_session.json`） |
| `--out-dir <dir>` | 采集结果输出目录（默认 `collected_data/`） |
| `--adb-sync` | 从已 root 且处于登录状态的设备同步 UAA / GRIC 在线会话 |
| `--adb-target <host:port>` | 指定 ADB 设备序列号或无线调试地址（如 `192.168.1.100:5555`） |
| `--token <bearer...>` | 手动导入 UAA bearer token |
| `--refresh-token <bearer...>` | 手动导入 UAA refreshToken（支持自动续期） |
| `--login <mobile>` | 通过手机号 + Geetest v4 参数进行交互式登录 |
| `--do-sign` | 若今日未签到则顺带执行一次原生安全签到 |
| `--list-tasks` | 查询并打印账号能量体与积分任务清单及完成状态 |
| `--do-share` | 执行文章分享 + 被浏览上报完整闭环（完成「分享热爱」） |
| `--do-comment "<text>"` | 对指定或从探索文章列表随机选择的文章发表一条评论（传 `auto` 随机选文案） |
| `--target-id <articleId>` | 指定 `--do-share` / `--do-comment` 使用的文章 ID（留空则从文章列表随机选择） |
| `--do-partner-clockin` | 自动筛选可用领地伙伴门店并提交一次扫码打卡评价 |
| `--partner-id <hbId>` | 指定领地伙伴门店 `hbId`（留空则自动筛选） |
| `--list-coupons` | 扫描并打印领券中心全部在架优惠券及免费可领状态 |
| `--pull-coupons` | 一键扫描并自动领取全部符合条件的免费优惠券（跳过积分券） |
| `--include-capabilities` | 在车辆采集中附带 `/vehicle/capability/available` 全量能力集 |
| `--loop` | 开启定时循环采集模式 |
| `--interval <sec>` | 循环采集间隔秒数（默认 `300`） |
| `--json` | 仅向标准输出打印原始 JSON（适合管道与第三方系统集成） |
| `--debug` | 打印每个 HTTP 请求的状态码与网关业务码 |
| `--selftest` | 离线自检全部签名、加密与业务逻辑（不发起网络请求） |

</details>

---

### 4.4 全量协议与逆向文档 ([API_DOCUMENTATION.md](./API_DOCUMENTATION.md))

完整记录了项目逆向分析与实机联调沉淀的 9 大章节技术规范：

| 章节 | 内容概览 |
| --- | --- |
| **1. 架构总览** | UAA H5、UAA 原生 + KeyVault、GRIC TSP v2.1 三大网关域名、凭据生命周期与业务成功码判定差异 |
| **2. 网关签名与加密算法** | AliCloud H5/原生双渠道待签串规范、KeyVault `X-Signature` 动态防重放公式、GRIC v2.1 21 头白名单与 AES-128-CBC VIN 加密及合成校验向量 |
| **3. 登录与会话生命周期** | 极验 v4 配置与二次校验、密码 `AesCrypto`、短信登录、设备绑定、UAA 刷新、OAuth2 `accessCode` 换取/刷新 GRIC JWT 与登出接口 |
| **4. 个人与资产接口** | 用户资料、车主标识、会员等级/成长值、Co 积分、能量体与过期提醒 |
| **5. 签到、任务、社区与领券** | 安全签到/补签、能量与积分任务中心、分享热爱 4 步闭环、探索文章与评论、领地伙伴打卡、领券中心全量拉取与过滤规则 |
| **6. 车辆与实时车况 (GRIC)** | 绑定车辆列表、T-Box 通信模组详情、实时 Telemetry 车况、能力集、未读消息统计与分页列表、心跳与 OTA 查询 |
| **7. 扩展接口全量索引** | 抓包及 APK 反编译提取的未启用接口索引（远控、数字钥匙 DKBS、智能助理、社区商城、充电补能等），供后续拓展 |
| **8–9. 脚本指南、客户端架构与排错** | `lynkco_collect.py` 实战命令、`lynkco-app` 模块索引与 11 项高频故障排错对照表 |

---

## 5. 重点打磨与已完善内容清单

从早期脚本原型迭代至 **v1.3.6** 公开发行版，项目已重点攻克并完善了以下关键工程细节：

1. **双渠道 AliCloud 网关签名与 OkHttp `Content-Type` 精确匹配修复**
   - 完整分离 H5 Key (`204644386`) 与原生 Key (`203760416` + `SWGeelyCode` + `Content-MD5` + RFC 1123 `Date`)，解决风控接口返回 `HTTP 403 Unauthorized Consumer` 问题。
   - 修复 OkHttp `String.toRequestBody()` 默认自动追加 `; charset=utf-8` 导致网关验签失败 (`HTTP 403 Invalid Signature`) 的隐蔽陷阱，统一使用精确字节流与排序 Query 编码。
2. **KeyVault 动态防重放签名与 `40002` 密钥轮转自愈**
   - 还原 `libkeyvault.so` `SIGN_IN` 场景签名算法（`SHA-256` 绑定 `ts|nonce|sceneParams|SIGN_IN|secret`），并在 Android 端、Python 采集端与 GitHub Actions 云端三端统一实现遇 `code == "40002"` 自动刷新 `/app/signature/secret` 并重试一次，同时保留旧版签到接口降级兜底。
3. **纯 JVM Libsodium `crypto_box_seal` 零 Native 依赖实现 (`GitHubSealedBox.kt`)**
   - 基于 BouncyCastle 纯 JVM 完整实现 `X25519 + Blake2b + XSalsa20-Poly1305` 匿名封装盒加密，通过真实 `PyNaCl` 跨语言密文互解密单测与 Poly1305 篡改拦截单测，使 Android 客户端无需打包任何 C/JNI `.so` 即可直接对接 GitHub Actions Secrets 公钥加密 API。
4. **手机端零电脑一键部署与云端 Cron 定时热更新 (`GitHubSecretsClient.kt`)**
   - 支持直接向空仓库一键推送全套云端模板文件；在 App 中修改云端主执行/补漏时间后，自动处理北京时间到 UTC 的跨日换算（`beijingTimeToUtcCron`）并通过 `# SCHEDULE_START ... # SCHEDULE_END` 区块安全更新工作流 YAML。
5. **领券中心 `POST {}` 协议修正与双重安全护栏**
   - 修正领券中心分类/列表/详情/领取接口均须使用 `POST` 空 JSON 体 `{}`；在 Android 与云端脚本中强制建立双重护栏——永久跳过 `couponGetType == 2` 或 `integralNumber > 0` 的 Co 积分付费券，且自动识别并温和跳过车型/能量体等级门槛不符的展示券，不中断其余免费券领取。
6. **极验 Geetest v4 真环境对接与多场景复用 (`GeetestWebViewDialog.kt`)**
   - 直接加载 `captcha4.geely.com` 官方资源页而非伪造本地 HTML，彻底消除极验设备环境风控“操作异常”；同一极验弹窗统一复用于短信验证、密码登录与领地伙伴打卡二次校验。
7. **8 渠道推送矩阵 + 本机云端结果轮询联动**
   - 云端与 App 设置页全面支持 PushPlus、Server酱、企业微信、飞书、钉钉、ntfy（含自定义 Token）、Telegram Bot 与 Bark 共 8 种推送渠道；同时新增 `GitHubRunMonitorWorker` 每 30 分钟后台轮询云端最新执行结果并弹出本机系统通知，即便不配置第三方推送也能实时获知执行状态。
8. **Apple Pure-White Gallery 极简界面重构**
   - 完成 Android 端从功能原型到纯白画廊工业风的完整视觉与交互升级：清晰划分「今日 / 车况 / 权益 / 记录」四大主页签与 6 大设置子页，统一表单草稿隔离、错误提示、Toast 反馈与等宽数字显示。
9. **全链路脱敏与跨端离线单元测试闭环**
   - 对全部代码、文档、内置模板与 Release APK 完成全量敏感数据审计与脱敏，零个人 VIN、账号 ID、Token 或本机路径残留；Python 3 套离线自检与 Android 26 项 JUnit 单元测试全部采用合成加密向量并通过验证。

---

## 6. 仓库目录结构与核心代码地图

```text
lynkco-assistant/
├── .github/workflows/release-apk.yml          # 版本号变更自动测试、构建 APK 并发布 GitHub Release
├── README.md                                  # 项目全景说明与快速开始指南
├── API_DOCUMENTATION.md                       # 领克 UAA / GRIC 网关签名与全量接口文档
├── LICENSE                                    # MIT 开源许可证
├── requirements.txt                           # Python CLI 依赖清单 (cryptography, requests)
├── lynkco_collect.py                          # 全功能 UAA + GRIC 采集与自动化 CLI (1,774 行)
├── lynkco_login.py                            # 独立 UAA 登录与验证码工具 (373 行)
├── lynkco_sign.py                             # 轻量级社区签到 / 补签 CLI (414 行)
├── har_extract.py                             # 从 mitmproxy HAR 提取 JWT 工具 (168 行)
└── lynkco-app/                                # 原生 Android 客户端工程 (com.lynkco.assistant v1.3.6)
    ├── build.gradle.kts / settings.gradle.kts / gradle.properties
    ├── gradlew / gradlew.bat / gradle/wrapper/
    └── app/
        ├── build.gradle.kts                   # Gradle 配置 (minSdk 26, targetSdk 34, compileSdk 37)
        └── src/
            ├── main/
            │   ├── AndroidManifest.xml        # INTERNET + POST_NOTIFICATIONS，禁用明文流量与云备份
            │   ├── assets/github_template/    # 内置 GitHub Actions 云端模板（一键部署源）
            │   │   ├── daily_checkin.yml      #   早晚双定时 + 手动开关 Workflow
            │   │   ├── runner.py              #   云端幂等执行 / 自动续期回写 / 8 渠道推送 / Issue 告警
            │   │   ├── requirements.txt       #   PyNaCl 依赖
            │   │   └── README.md              #   模板独立使用说明
            │   └── java/com/lynkco/assistant/
            │       ├── LynkCoApp.kt           #   Application 初始化（通知渠道与定时 Worker 调度）
            │       ├── MainActivity.kt        #   Edge-to-Edge 入口、通知权限引导与路由编排
            │       ├── crypto/
            │       │   ├── LynkCoCrypto.kt    #   UAA H5/原生、KeyVault、AesCrypto、GRIC v2.1、VIN AES
            │       │   └── GitHubSealedBox.kt #   纯 JVM Libsodium crypto_box_seal 实现
            │       ├── data/
            │       │   ├── Models.kt          #   会话/车况/权益/领券/推送渠道/任务数据模型
            │       │   └── SessionStore.kt    #   Android Keystore AES-GCM 加密持久化
            │       ├── network/
            │       │   ├── LynkCoApiClient.kt #   UAA & GRIC 全业务 API 客户端 (1,513 行)
            │       │   ├── GitHubSecretsClient.kt # GitHub Secrets/Contents/Actions API & Cron 渲染
            │       │   └── AppUpdateClient.kt #   GitHub Releases 最新包检测、进度下载与 SHA-256 校验
            │       ├── ui/
            │       │   ├── MainViewModel.kt   #   单向状态流与全场景业务编排
            │       │   ├── LoginScreen.kt     #   短信 / 密码 / Token 导入三模式登录页
            │       │   ├── GeetestWebViewDialog.kt # 极验 Geetest v4 原生 WebView 对话框
            │       │   ├── AppUpdateSheet.kt  #   应用内自动更新进度与安装弹窗
            │       │   ├── DashboardScreen.kt #   今日 / 车况 / 权益 / 记录四大主页签 (2,029 行)
            │       │   ├── SettingsScreen.kt  #   云端 / 定时 / 推送 / 账号 / 凭据 / 导出 / 关于七大子页
            │       │   ├── components/GalleryComponents.kt # 统一 Gallery UI 组件库
            │       │   └── theme/GalleryTheme.kt           # Apple Pure-White Gallery 主题与动效
            │       ├── worker/
            │       │   ├── AutoSignWorker.kt           # 本机 WorkManager 每日定时自动签到
            │       │   └── GitHubRunMonitorWorker.kt   # 每 30 分钟轮询云端结果弹本机通知
            │       └── util/
            │           ├── Notifier.kt        #   系统高优先级通知封装
            │           └── ApkInstaller.kt    #   FileProvider 覆盖安装与未知来源权限引导
            └── test/java/com/lynkco/assistant/
                ├── LynkCoCryptoTest.kt        # 10 项加密/签名/会话导出/有效文章列表过滤单元测试
                ├── GitHubSealedBoxTest.kt     # 9 项 PyNaCl 互通/防篡改/推送映射/Cron 与评论配置渲染单元测试
                └── AppUpdateClientTest.kt     # 7 项版本比对/Release 解析/国内加速池/APK 头与 SHA-256 单元测试
```

---

## 7. 快速开始

### 7.1 使用 Android 客户端（推荐）

#### 1. 安装 APK 或从源码构建
- **直接安装**：前往本仓库 [Releases](../../releases) 页面下载 `lynkco-assistant-v1.3.6-release.apk`（附 `SHA256SUMS.txt` 校验文件），安装到 Android 8.0+ 设备即可使用；后续新版本可在 App 内默认走国内加速节点自动检测并覆盖升级。
- **自动发版流水线**：每次在 [build.gradle.kts](./lynkco-app/app/build.gradle.kts) 中提升 `versionName`（及 `versionCode`）并推送至 `main` 后，[.github/workflows/release-apk.yml](./.github/workflows/release-apk.yml) 会自动检测新版本号、运行全部单测与离线自检、编译签名 APK、生成 `SHA256SUMS.txt` 并创建对应 Tag 与 GitHub Release。
- **源码自行编译**（需 JDK 17 与 Android SDK）：

```bash
cd lynkco-app
# 新建 local.properties 并指定本机 Android SDK 路径，例如：
# sdk.dir=/path/to/Android/sdk
./gradlew assembleRelease
# 编译产物路径：lynkco-app/app/build/outputs/apk/release/
```

#### 2. 登录领克账号
打开 **领克助手**，选择 **短信验证码登录**（推荐）、**账号密码登录** 或 **手动导入 Token** 完成登录；登录后将自动同步个人积分、能量体、任务、月度签到状态与实时车况。

#### 3. 3 步开启 GitHub 云端每天自动签到（免手机后台保活）
1. 在 GitHub 新建一个**私有仓库**（例如 `my-lynkco-checkin`，专门用于云端运行与保存你的加密 Secrets）。
2. 在 GitHub 生成一个仅授权该仓库的 **Fine-grained PAT**（`Settings → Developer settings → Personal access tokens → Fine-grained tokens`），勾选以下 4 项 `Read and write` 权限：
   - `Secrets`、`Actions`、`Contents`、`Workflows`
   - *(部署完成后，日常运行仅需 `Secrets` + `Actions`；若改用 Classic PAT，仅需勾选 `repo` 与 `workflow`)*
3. 在手机 **领克助手 → 设置 → 云端自动签到** 中填入仓库名 (`owner/repo`) 与 PAT：
   - 点击 **第 1 步「部署自动签到脚本」**：自动将脚本与工作流推送到你的私有仓库；
   - 按需在 **定时策略** 和 **结果推送** 子页设置早晚时间与通知渠道；
   - 点击 **第 2 步「同步登录信息到 GitHub」**：本地 SealedBox 加密写入 GitHub Actions Secrets；
   - 点击 **第 3 步「立即云端测试」**，等待约 30 秒点击 **「查结果并弹通知」** 验证通过即可长期自动运行。

---

### 7.2 手动部署 GitHub Actions 云端模板

若不通过手机 App 一键部署，也可直接将 [`lynkco-app/app/src/main/assets/github_template/`](./lynkco-app/app/src/main/assets/github_template/) 中的文件复制到个人私有仓库（注意将 `daily_checkin.yml` 置于 `.github/workflows/daily_checkin.yml`），完整说明见 [模板 README](./lynkco-app/app/src/main/assets/github_template/README.md)。

#### 全部 Secrets 速查表

| Secret 名称 | 必需 | 说明 |
| --- | :---: | --- |
| `LYNKCO_SESSION` | ✅ | 领克登录会话 JSON（推荐由 Android 客户端加密同步或从本地 `.lynkco_session.json` 导出） |
| `GH_PAT` | 推荐 | 用于续期 Token 后自动加密回写最新 `LYNKCO_SESSION` 到 Secret 实现长期保活 |
| `PUSHPLUS_TOKEN` | 可选 | PushPlus 微信推送 Token |
| `SERVERCHAN_SENDKEY` | 可选 | Server酱 Turbo SendKey |
| `WECOM_WEBHOOK` | 可选 | 企业微信群机器人 Webhook URL |
| `FEISHU_WEBHOOK` | 可选 | 飞书自定义机器人 Webhook URL |
| `DINGTALK_WEBHOOK` | 可选 | 钉钉自定义机器人 Webhook URL |
| `NTFY_URL` / `NTFY_TOKEN` | 可选 | ntfy 跨平台推送主题地址（如 `https://ntfy.sh/随机主题名`），公共主题 Token 可留空 |
| `TG_BOT_TOKEN` / `TG_CHAT_ID` | 可选 | Telegram Bot Token 与目标 Chat ID |
| `BARK_URL` | 可选 | Bark iOS 推送地址（如 `https://api.day.app/你的Key`） |

---

### 7.3 使用 Python 命令行采集与自动化工具

需要 Python 3.10+：

```bash
pip install -r requirements.txt
```

常用运行命令示例：

```bash
# 1. 离线算法自检（不发送网络请求）
python lynkco_collect.py --selftest

# 2. 导入已有 Token 或从无线 ADB 已 root 设备同步会话（自动写入 .lynkco_session.json）
python lynkco_collect.py --token "bearer..." --refresh-token "bearer..."
python lynkco_collect.py --adb-sync --adb-target 192.168.1.100:5555 --include-capabilities

# 3. 采集一次个人资产、签到状态与实时车况（写入 collected_data/lynkco_latest.json 与 lynkco_metrics.csv）
python lynkco_collect.py

# 4. 执行每日安全签到 / 日常任务 / 领券中心免费券一键拉取
python lynkco_collect.py --do-sign
python lynkco_collect.py --list-tasks
python lynkco_collect.py --do-share
python lynkco_collect.py --do-comment "领克设计质感在线，日常出行好伙伴！"
python lynkco_collect.py --do-partner-clockin
python lynkco_collect.py --list-coupons
python lynkco_collect.py --pull-coupons

# 5. 定时循环采集车况指标（每 5 分钟写入历史快照并追加 CSV 行）
python lynkco_collect.py --loop --interval 300
```

---

## 8. 离线测试与算法验证

项目在 Python 与 Android 两端均内置完整离线测试套件，无需登录真实账号即可验证全套加密与协议逻辑：

```bash
# 1. Python 主采集器离线自检（AES VIN + GRIC v2.1 + UAA H5/原生 + SIGN_IN + 任务/领券逻辑）
python lynkco_collect.py --selftest

# 2. GitHub Actions 云端脚本离线自检（原生签名 + KeyVault + 免费/积分券拦截 + PyNaCl SealedBox）
python lynkco-app/app/src/main/assets/github_template/runner.py --selftest

# 3. 轻量签到脚本签名自检
python lynkco_sign.py --selftest

# 4. Android 客户端 26 项 JUnit 单元测试
cd lynkco-app
./gradlew testDebugUnitTest
```

Android 单元测试覆盖清单（共 26 项）：
- **`LynkCoCryptoTest`（10 项）**：AES-128-CBC VIN 加密、GRIC v2.1 POST 签名、GRIC GET Query 规范化、UAA H5 Query 排序与占位空行、登录密码 `AesCrypto` 小写十六进制输出、原生 UAA (`203760416`) GET/POST (`Content-MD5`) 签名、`KeyVault SIGN_IN` 动态场景签名、Python 兼容 Session JSON 导出格式、探索文章列表过滤（剔除无 `id` 社区动态）与自定义多行评论文案池解析。
- **`GitHubSealedBoxTest`（9 项）**：真实 `PyNaCl` 跨语言密文解密、UTF-8 JSON 往返加解密与开销校验、Poly1305 密文篡改拒绝、仓库 URL 规范化、8 渠道推送 Secrets 映射、北京时间转 UTC 跨日 Cron 换算、Workflow YAML `# SCHEDULE_START ... # SCHEDULE_END` 与 `# COMMENT_CONFIG_START ... # COMMENT_CONFIG_END` 块渲染、以及默认云端定时错峰（避开 UTC 00/12 点高峰与整 5 分钟刻度）校验。
- **`AppUpdateClientTest`（7 项）**：语义化版本与预发布号比对、GitHub Release JSON 解析与 Release APK 优选、草稿/无 APK 过滤、`SHA256SUMS.txt` 与 Release 正文哈希提取、默认国内多节点加速池优先级/去重与直连回退、APK ZIP 魔数防劫持校验、文件名安全清洗与真实文件 SHA-256 计算。

---

## 9. 安全与隐私设计

1. **零个人凭据残留**：仓库源码、文档、内置模板与 Release APK 均已完成脱敏审计，不包含任何真实手机号、VIN 车架号、账号 ID、在线 Token 或本机路径。
2. **设备本地强加密**：Android 端使用 Android Keystore (`AES-256-GCM`) 加密全部凭据与配置，`AndroidManifest.xml` 显式声明 `allowBackup="false"` 与 `usesCleartextTraffic="false"`。
3. **云端端到端加密**：手机端通过纯 JVM Libsodium `crypto_box_seal` 使用目标仓库公钥本地加密后再上传至 GitHub Actions Secrets，明文凭据永不写入 Git 历史。
4. **防误提交保护**：根目录 `.gitignore` 已默认屏蔽 `.lynkco_session.json`、`.lynkco_token`、`collected_data/`、`*.har`、`*.apk`、`lynkco-app/local.properties` 等本地运行与构建产物。

---

## 10. 常见排错速查

| 常见现象 | 原因说明 | 处理方式 |
| --- | --- | --- |
| `code: "user-crowded-out"` / `"user-login-invalid-expired"` | 同一账号在官方领克 App 或其他设备重新登录，旧端会话被服务端顶掉 | 在领克助手重新登录，并点击「同步登录信息到 GitHub」更新云端 Secret |
| `code: "untrusted.device"` | 密码登录在新生成 `deviceId` 上触发设备风控 | 按界面提示改用短信验证码登录一次完成设备绑定 |
| `code: "40002"`（安全签到时） | `SIGN_IN` 动态密钥已轮转 | 客户端与脚本已内置自动重新拉取 `/app/signature/secret` 并重试机制 |
| `code: "need.validate.check"`（领地伙伴打卡） | 门店打卡触发极验风控滑块 | Android 端会自动弹出极验滑块二验；GitHub Actions 无头环境会自动温和跳过 |
| 领券返回 `"抱歉，您不符合领取条件呢~"` | 优惠券带有特定车型、能量体等级或新老车主门槛 | 客户端与脚本会自动归类跳过，不影响其余免费券继续领取 |

更多协议级错误码与抓包排错细节，请查阅 [API_DOCUMENTATION.md §9.2](./API_DOCUMENTATION.md#92-常见错误与排错对照表)。

---

## 11. 免责声明与开源许可

- 本项目为非官方开源工具，与领克汽车（Lynk & Co）及吉利控股集团无任何官方关联。
- 所有代码、脚本与接口文档仅供**个人车主学习研究、个人车况记录与日常自动化便利**使用，请遵守目标平台服务条款并合理控制调用频率，严禁用于商业用途、恶意刷接口或违反法律法规的场景。
- 使用本项目产生的一切后果由使用者自行承担。
- 本项目采用 **[MIT License](./LICENSE)** 开源许可协议。
