# 领克助手 (LynkCo Assistant)

<p align="center">
  <strong>领克车主全栈自动化套件：原生 Android 客户端 · GitHub Actions 云端自动签到 · Python 车况采集 CLI · 完整协议文档</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-Jetpack%20Compose%20%2B%20M3-3DDC84?logo=android&logoColor=white" alt="Android Jetpack Compose" />
  <img src="https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Python-3.10%2B-3776AB?logo=python&logoColor=white" alt="Python 3.10+" />
  <img src="https://img.shields.io/badge/GitHub%20Actions-Cloud%20Auto%20Check--in-2088FF?logo=githubactions&logoColor=white" alt="GitHub Actions" />
  <img src="https://img.shields.io/badge/Release-v1.3.0-orange" alt="Release v1.3.0" />
  <img src="https://img.shields.io/badge/License-MIT-green" alt="MIT License" />
</p>

---

## 项目简介

**领克助手 (`LynkCo Assistant`)** 是一套面向领克车主的开源工具集，完整打通了领克官方 App 的 **UAA 个人/积分/签到/社区/领券网关**（含 H5 渠道与原生 `KeyVault` 动态防重放签名）以及 **GRIC 车联网 TSP v2.1 网关**（`HMAC-SHA256` + `AES-128-CBC` VIN 加密），提供从手机 App、云端无人值守托管到桌面命令行的一体化方案：

- **原生 Android 客户端 (`lynkco-app`)**：基于 Jetpack Compose + Material 3 构建，支持极验 v4 登录、每日安全签到与月度补签、日常任务自动化、领券中心免费券一键拉取、GRIC 实时车况查看、本机 WorkManager 定时签到，以及**手机端一键部署与加密同步 GitHub Actions 云端自动签到**。
- **GitHub Actions 云端自动签到模板 (`github_template`)**：每天早晚双定时幂等执行签到、分享热爱、领地伙伴打卡与免费领券；自动续期并回写最新 Session 到 GitHub Secret；内置 **8 种推送渠道** 与登录态失效 Issue 自动告警/自愈关闭。
- **Python 命令行采集与自动化工具 (`lynkco_collect.py` 等)**：支持 UAA + GRIC 双网关全量采集（JSON + Excel 友好 CSV 指标日志）、定时循环采集、无线 ADB 会话同步与单项任务脚本触发。
- **完整接口与签名协议文档 ([API_DOCUMENTATION.md](./API_DOCUMENTATION.md))**：详尽记录双网关签名算法、校验向量、接口字段、Android 实现架构与常见排错指南。

---

## 系统架构

```mermaid
flowchart LR
    subgraph Clients["客户端与运行端"]
        APP["Android 客户端<br/>lynkco-app (Compose + M3)"]
        GHA["GitHub Actions 云端模板<br/>runner.py + daily_checkin.yml"]
        CLI["Python 命令行工具<br/>lynkco_collect.py"]
    end

    subgraph Sync["安全云同步"]
        SECRETS["GitHub Actions Secrets<br/>Libsodium SealedBox 加密"]
        PUSH["8 渠道结果推送<br/>PushPlus / Server酱 / 企微 / 飞书<br/>钉钉 / ntfy / Telegram / Bark"]
    end

    subgraph Gateways["领克 / 吉利云端网关"]
        UAA_H5["UAA H5 网关<br/>AliCloud HMAC-SHA256"]
        UAA_NATIVE["UAA 原生网关 + KeyVault<br/>动态场景防重放 X-Signature"]
        GRIC["GRIC TSP v2.1 网关<br/>HMAC-SHA256 + AES-128-CBC VIN"]
    end

    APP -- "一键部署脚本 & 加密推送 Session" --> SECRETS
    SECRETS -- "运行时解密 & 续期回写" --> GHA
    GHA -- "执行摘要 / 失效告警" --> PUSH
    APP -- "轮询运行结果弹本机通知" --> GHA

    APP --> UAA_H5 & UAA_NATIVE & GRIC
    GHA --> UAA_H5 & UAA_NATIVE
    CLI --> UAA_H5 & UAA_NATIVE & GRIC
```

---

## 核心功能矩阵

| 功能模块 | Android 客户端 (`lynkco-app`) | GitHub Actions 云端模板 | Python CLI (`lynkco_collect.py`) |
| --- | :---: | :---: | :---: |
| 手机号短信 / 密码登录（内置极验 Geetest v4） | ✅ | 使用同步 Session | ✅ |
| UAA Token 自动续期 & OAuth2 换取 GRIC JWT | ✅ | ✅（自动回写 Secret） | ✅ |
| 每日原生安全签到（`KeyVault SIGN_IN` + `40002` 重试） | ✅ | ✅ | ✅ |
| 月度签到日历查看 & 消耗补签卡一键补签 | ✅ | — | ✅（`lynkco_sign.py`） |
| 自动完成「分享热爱」任务闭环 | ✅ | ✅ | ✅ |
| 探索文章自动发表评论 | ✅ | — | ✅ |
| 「领地伙伴」门店自动筛选 & 扫码打卡 | ✅（支持风控极验二验） | ✅（遇风控自动温和跳过） | ✅ |
| 领券中心扫描 & 免费券一键拉取（自动跳过 Co 积分券） | ✅ | ✅ | ✅ |
| GRIC 实时车况（油量/电量/里程/续航/胎压/门锁/定位） | ✅ | — | ✅（JSON + CSV） |
| 本机定时自动签到（WorkManager） | ✅ | — | ✅（`--loop`） |
| 云端早晚双定时无人值守 + 8 渠道消息推送 | ✅（手机端可视化配置） | ✅ | — |
| Token 失效告警与自愈（自动创建 / 关闭 GitHub Issue） | ✅（本机通知提醒） | ✅ | — |

---

## 仓库目录结构

```text
lynkco-assistant/
├── README.md                                  # 项目总览与快速开始指南
├── API_DOCUMENTATION.md                       # 领克 UAA / GRIC 网关签名与全量接口文档
├── LICENSE                                    # MIT 开源许可证
├── requirements.txt                           # Python 脚本依赖清单
├── lynkco_collect.py                          # 全功能 UAA + GRIC 自动化采集与任务 CLI
├── lynkco_login.py                            # 独立 UAA 登录与验证码工具
├── lynkco_sign.py                             # 轻量级社区签到 / 补签 CLI
├── har_extract.py                             # 从抓包 HAR 提取 JWT Token 辅助脚本
└── lynkco-app/                                # 原生 Android 客户端工程 (com.lynkco.assistant)
    ├── build.gradle.kts
    ├── settings.gradle.kts
    ├── gradlew / gradlew.bat
    └── app/src/
        ├── main/
        │   ├── assets/github_template/        # 内置 GitHub Actions 云端自动签到完整模板
        │   │   ├── daily_checkin.yml          #   早晚双定时 + 手动触发 Workflow
        │   │   ├── runner.py                  #   云端幂等执行、续期回写、8 渠道推送与 Issue 告警
        │   │   ├── requirements.txt
        │   │   └── README.md
        │   └── java/com/lynkco/assistant/
        │       ├── crypto/                    #   UAA/GRIC/KeyVault 签名 & 纯 JVM Libsodium SealedBox
        │       ├── data/                      #   数据模型 & Android Keystore AES-GCM 加密会话存储
        │       ├── network/                   #   领克双网关 API 客户端 & GitHub Secrets/Actions API
        │       ├── ui/                        #   Compose 登录 / 极验 WebView / 主看板 / 六大设置子页
        │       ├── worker/                    #   WorkManager 本机签到 & GitHub Actions 状态轮询
        │       └── util/                      #   系统通知封装
        └── test/java/com/lynkco/assistant/    # 离线加密、签名与 SealedBox 单元测试
```

---

## 快速开始

### 方式一：使用 Android 客户端 (`领克助手 v1.3.0`)

#### 1. 安装 APK

- **直接下载**：前往本仓库右侧 [Releases](../../releases) 页面下载最新编译好的 `lynkco-assistant-v1.3.0-release.apk`（附带 `SHA256SUMS.txt` 校验文件），安装到 Android 8.0+ (API 26+) 设备。
- **自行从源码编译**（需 JDK 17 与 Android SDK）：

```bash
cd lynkco-app
# 创建 local.properties 指定本机 Android SDK 路径，例如：
# sdk.dir=/path/to/Android/sdk
./gradlew assembleRelease
# 生成产物位于：lynkco-app/app/build/outputs/apk/release/
```

#### 2. 登录领克账号

打开 **领克助手**，支持以下任意方式登录：
1. **短信验证码登录（推荐）**：输入手机号 → 完成内置极验 v4 滑块 → 输入短信验证码登录。
2. **账号密码登录**：新设备如触发风控将自动引导转入短信验证码登录绑定。
3. **手动导入 Token**：直接粘贴 `uaa_token` / `uaa_refresh_token` 复用已有会话。

> 所有凭据均通过 **Android Keystore (`AES/GCM/NoPadding`)** 加密存储于设备本地，绝不明文落盘。

#### 3. 三步开启 GitHub 云端每天自动签到（免保持手机后台常驻）

1. 在 GitHub 新建一个**私有仓库**（例如 `my-lynkco-checkin`，专门用于运行你自己的云端任务与存放加密 Secrets）。
2. 在 GitHub 生成一个仅授权该仓库的 **Fine-grained PAT**（`Settings → Developer settings → Personal access tokens → Fine-grained tokens`），勾选以下 4 项 `Read and write` 权限：
   - `Secrets`、`Actions`、`Contents`、`Workflows`
3. 在手机 **领克助手 → 设置 → 云端自动签到** 中填入仓库名 (`owner/repo`) 与 PAT：
   - 点击 **「部署自动签到脚本」**：自动将内置 `runner.py` 与 `.github/workflows/daily_checkin.yml` 推送到你的私有仓库；
   - 按需在 **设置 → 定时策略 / 结果推送** 配置早晚执行时间与通知渠道；
   - 点击 **「同步登录信息到 GitHub」**：手机端通过 Libsodium `crypto_box_seal` 本地加密后写入 GitHub Actions Secrets；
   - 点击 **「立即云端测试」**，验证成功即可实现 7×24 小时云端无人值守自动签到与自动保活。

---

### 方式二：手动配置 GitHub Actions 云端模板

如果你希望在电脑上手动初始化云端运行仓库，可直接复制 [`lynkco-app/app/src/main/assets/github_template/`](./lynkco-app/app/src/main/assets/github_template/) 中的文件到你的私有仓库（将 `daily_checkin.yml` 放到 `.github/workflows/daily_checkin.yml`），详细说明见 [模板 README](./lynkco-app/app/src/main/assets/github_template/README.md)。

支持的可选推送渠道 Secrets（在仓库 `Settings → Secrets and variables → Actions` 按需配置，或在 Android 客户端中一键同步）：

| 推送渠道 | Secret 名称 | 说明 |
| --- | --- | --- |
| **PushPlus (微信)** | `PUSHPLUS_TOKEN` | PushPlus Token |
| **Server酱 (微信)** | `SERVERCHAN_SENDKEY` | Server酱 Turbo SendKey |
| **企业微信机器人** | `WECOM_WEBHOOK` | 群机器人 Webhook URL |
| **飞书机器人** | `FEISHU_WEBHOOK` | 自定义机器人 Webhook URL |
| **钉钉机器人** | `DINGTALK_WEBHOOK` | 自定义机器人 Webhook URL |
| **ntfy (跨平台)** | `NTFY_URL` / `NTFY_TOKEN` | 主题地址（如 `https://ntfy.sh/随机主题名`），公共主题 Token 可留空 |
| **Telegram Bot** | `TG_BOT_TOKEN` / `TG_CHAT_ID` | Bot Token 与目标 Chat ID |
| **Bark (iOS)** | `BARK_URL` | Bark 推送地址（如 `https://api.day.app/你的Key`） |

---

### 方式三：使用 Python 命令行采集与自动化脚本

#### 1. 安装依赖

需要 Python 3.10+：

```bash
pip install -r requirements.txt
```

#### 2. 常用命令

```bash
# 1. 离线自检所有签名与加密算法（不发起网络请求）
python lynkco_collect.py --selftest

# 2. 交互式登录或导入 Token（自动保存至本地 .lynkco_session.json）
python lynkco_collect.py --token "bearer..." --refresh-token "bearer..."
# 或从已 root 且开启无线 ADB 的手机同步会话：
python lynkco_collect.py --adb-sync --adb-target 192.168.1.100:5555 --include-capabilities

# 3. 采集一次个人积分、能量体、任务状态与实时车况（输出 JSON + CSV）
python lynkco_collect.py

# 4. 执行每日安全签到 / 任务 / 领券中心免费券拉取
python lynkco_collect.py --do-sign
python lynkco_collect.py --list-tasks
python lynkco_collect.py --do-share
python lynkco_collect.py --do-comment "领克设计质感在线，日常出行好伙伴！"
python lynkco_collect.py --do-partner-clockin
python lynkco_collect.py --list-coupons
python lynkco_collect.py --pull-coupons

# 5. 定时循环采集车况（每 5 分钟写入历史快照并追加 CSV 指标）
python lynkco_collect.py --loop --interval 300
```

更多命令行参数、输出 JSON/CSV 结构与完整网关协议细节，请参阅 **[API_DOCUMENTATION.md](./API_DOCUMENTATION.md)**。

---

## 开发与离线测试

本项目在 Python 与 Android (JVM) 两端均提供完整的离线加密/签名校验单测，无需真实账号即可验证算法一致性：

```bash
# 1. Python 采集器算法自检
python lynkco_collect.py --selftest

# 2. GitHub Actions 云端脚本算法与券过滤自检
python lynkco-app/app/src/main/assets/github_template/runner.py --selftest

# 3. Android 客户端单元测试（UAA/GRIC/KeyVault 签名 + SealedBox 跨语言加密校验）
cd lynkco-app
./gradlew testDebugUnitTest
```

---

## 安全与隐私说明

1. **零硬编码个人凭据**：本仓库不包含任何个人账号、手机号、VIN 车架号、Token 或个人会话文件；所有单元测试均使用脱敏后的合成向量。
2. **本地加密存储**：Android 端使用 Android Keystore (`AES-256-GCM`) 加密本地会话与 PAT，禁用系统云备份（`allowBackup="false"`）并强制 HTTPS（`usesCleartextTraffic="false"`）。
3. **云端端到端加密**：手机端向 GitHub 同步 `LYNKCO_SESSION` 与推送配置时，使用纯 JVM 实现的 Libsodium `crypto_box_seal`（X25519 + Blake2b + XSalsa20-Poly1305）以仓库公钥加密后提交至 GitHub Actions Secrets，明文凭据绝不进入 Git 提交历史。
4. **切勿提交敏感文件**：本地运行生成的 `.lynkco_session.json` 与 `collected_data/` 已加入 `.gitignore`，请勿手动取消忽略或上传至公开仓库。

---

## 免责声明

- 本项目为非官方开源工具，与领克汽车（Lynk & Co）及吉利控股集团无任何官方关联。
- 所有代码与接口文档仅供**个人车主学习研究、个人车况记录与日常自动化便利**使用，请严格遵守目标平台服务条款，合理控制请求频率，严禁用于任何商业用途、恶意刷接口或违反法律法规的场景。
- 使用本项目产生的一切风险由使用者自行承担。

## 开源许可

本项目采用 [MIT License](./LICENSE) 开源许可协议。
