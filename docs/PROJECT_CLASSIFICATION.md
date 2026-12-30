# 项目文件分类清单 (LynkCo Assistant)

> 整理日期：2026-12-28 · 依据：工作区实扫 + `git ls-files` + `.gitignore`
> 本次整理只做**移动归类 + 路径引用同步更新**，未删除任何文件，未改动 `.lynkco_session.json` 与 `collected_data/`。

## 整理后的目录结构

```text
lynkco-assistant/
├── README.md                        # 仓库首页总览（GitHub 要求位于根目录）
├── LICENSE                          # MIT 许可证
├── .gitignore                       # 忽略敏感数据 / 大二进制 / artifacts / 构建缓存
├── .lynkco_session.json             # （本机，忽略）个人登录会话，敏感，保留在根目录供脚本默认读取
├── collected_data/                  # （本机，忽略）采集输出，敏感，保留在根目录供脚本默认写入
│
├── docs/                            # A5 文档体系
│   ├── API_DOCUMENTATION.md         # UAA / GRIC 协议与全量接口
│   ├── CHANGELOG.md                 # 语义化版本更新日志
│   ├── NPATCH_GUIDE.md              # NPatch 重打包与凭证模块指南
│   ├── PYTHON_GUIDE.md              # Python 套件手册
│   ├── QINGLONG_GUIDE.md            # 青龙面板部署指南
│   └── PROJECT_CLASSIFICATION.md    # 本文件
│
├── scripts/                         # A3 Python 自动化脚本
│   ├── lynkco_collect.py            # 全功能 UAA + GRIC 采集与自动化主 CLI
│   ├── lynkco_ql.py                 # 青龙面板多账号脚本（单文件零强制依赖）
│   ├── lynkco_login.py              # 登录 / 续期 / 导出青龙变量
│   ├── lynkco_sign.py               # 签到 / 日历 / 补签 CLI
│   ├── har_extract.py               # HAR 抓包提取会话
│   └── requirements.txt             # 可选加速依赖（cryptography、requests）
│
├── .github/                         # A6 CI/CD（保持不动）
│   ├── workflows/release-apk.yml
│   ├── workflows/release-module-apk.yml
│   ├── scripts/generate_release_notes.py
│   └── scripts/generate_module_release_notes.py
│
├── lynkco-app/                      # A1 Android 客户端 v1.3.10（Gradle 工程，保持不动）
├── lynkco-npatch-module/            # A4 NPatch 凭证提取模块 v1.2.0（Gradle 工程，保持不动）
│
└── artifacts/                       # （忽略）本机逆向与分析材料，不进入 Git
    ├── out/                         # B2 逆向工作区（out/work、npatch-build、libs、frida-gadget 等，约 23 GB）
    ├── samples/                     # B1 原始样本：APK、IDA .i64、工作区快照 zip、诊断包
    ├── release/                     # C 历史发布 APK（v1.1.0 ~ v1.3.8 共 15 个 + SHA256SUMS.txt）
    └── local/                       # D 辅助与残留：github-actions-runner、null、PowerShell 7.6.7、
                                      #   .agent-teams、.video_agent、__pycache__、reorg_patch.py
```

## 分类总览

| 分类码 | 大类 | 位置 | 规模 | Git 状态 | 敏感 |
| :---: | --- | --- | ---: | --- | :---: |
| **A** | 核心源码与交付物 | `lynkco-app/`、`lynkco-npatch-module/`、`scripts/`、`docs/`、`.github/`、`README.md`、`LICENSE` | 88 个跟踪文件 | 已跟踪 | 否 |
| **B** | 逆向对象与实验工作区 | `artifacts/samples/`、`artifacts/out/` | ≈ 24.6 GB | 已忽略 | 否 |
| **C** | 运行数据与发布产物 | `.lynkco_session.json`、`collected_data/`、`artifacts/release/` | 234 MB + 217 KB | 已忽略 | **部分敏感** |
| **D** | 构建缓存、辅助与环境残留 | 各工程 `build/`、`.gradle/`、`__pycache__/`、`artifacts/local/` | 数十～数百 MB | 已忽略 | 否 |
| **E** | 待提交变更（v1.2.0 凭证写入） | `lynkco-npatch-module/` 内 10 改 + 1 新增 | +577 行 | 工作区 | 否 |

---

## A. 核心源码与交付物

### A1. Android 客户端 · `lynkco-app/`（v1.3.10，44 文件）

包名 `com.lynkco.assistant`，Kotlin 2.x + Jetpack Compose + Material 3，minSdk 26 / targetSdk 34 / compileSdk 37。

| 子类 | 文件 |
| --- | --- |
| 构建工程 | `build.gradle.kts`、`settings.gradle.kts`、`gradle.properties`、`gradlew`、`gradlew.bat`、`gradle/wrapper/*`、`app/build.gradle.kts`、`app/proguard-rules.pro` |
| 入口 | `app/src/main/AndroidManifest.xml`、`LynkCoApp.kt`、`MainActivity.kt` |
| 加密/会话 | `crypto/LynkCoCrypto.kt`、`crypto/GitHubSealedBox.kt`、`data/Models.kt`、`data/SessionStore.kt` |
| 网络层 | `network/LynkCoApiClient.kt`、`network/GitHubSecretsClient.kt`、`network/AppUpdateClient.kt` |
| 界面层 | `ui/MainViewModel.kt`、`ui/LoginScreen.kt`、`ui/DashboardScreen.kt`、`ui/SettingsScreen.kt`、`ui/GeetestWebViewDialog.kt`、`ui/AppUpdateSheet.kt`、`ui/components/GalleryComponents.kt`、`ui/theme/GalleryTheme.kt` |
| 后台与工具 | `worker/AutoSignWorker.kt`、`worker/GitHubRunMonitorWorker.kt`、`util/Notifier.kt`、`util/ApkInstaller.kt` |
| 资源 | `res/drawable/ic_launcher_*.xml`、`res/mipmap-anydpi-v26/ic_launcher.xml`、`res/values/*.xml`、`res/xml/file_paths.xml` |
| 内置云端模板 | `assets/github_template/`（`daily_checkin.yml`、`runner.py`、`requirements.txt`、`README.md`） |
| 单元测试 | `app/src/test/.../LynkCoCryptoTest.kt`、`GitHubSealedBoxTest.kt`、`AppUpdateClientTest.kt`（27 项） |

### A2. GitHub Actions 云端模板 · `lynkco-app/app/src/main/assets/github_template/`（4 文件）

`daily_checkin.yml`（早晚双定时 + 手动触发）、`runner.py`（云端执行器）、`requirements.txt`（PyNaCl）、`README.md`。

### A3. Python 自动化脚本 · `scripts/`（5 脚本 + 依赖）

| 文件 | 定位 |
| --- | --- |
| `lynkco_collect.py` | 全功能 UAA + GRIC 采集与自动化主 CLI |
| `lynkco_ql.py` | 青龙面板多账号脚本（单文件零强制依赖） |
| `lynkco_login.py` | UAA 登录 / 续期 / 青龙变量导出 |
| `lynkco_sign.py` | 轻量签到 / 日历 / 补签 CLI |
| `har_extract.py` | HAR 抓包提取 UAA + GRIC 会话 |
| `requirements.txt` | 可选加速依赖（cryptography、requests） |

> 脚本内默认的 `.lynkco_session.json`、`.lynkco_token`、`.lynkco_ql_state.json`、`collected_data/` 仍解析到仓库根目录；在青龙面板（`/ql/data/scripts/`）等独立环境运行时仍按脚本所在目录解析，行为不变。文档中命令示例均默认在仓库根目录执行（如 `python scripts/lynkco_collect.py --daily`）。

### A4. NPatch 凭证提取模块 · `lynkco-npatch-module/`（v1.2.0，26 跟踪文件 + 1 待跟踪）

包名 `com.lynkco.npatch.cred`，旧版 Xposed 模块 + 独立界面 + Frida 守卫。

| 子类 | 文件 |
| --- | --- |
| 文档 | `README.md`、`CHANGELOG.md` |
| 构建工程 | `build.gradle.kts`、`settings.gradle.kts`、`gradle.properties`、`gradlew`、`gradlew.bat`、`gradle/wrapper/*`、`app/build.gradle.kts`、`app/libs/xposed-api-stub.jar` |
| 模块主体 | `LynkcoCredModule.java`、`CredentialProvider.java`、`CredStore.java` |
| 界面 | `MainActivity.java`、`CaptureActivity.java`、新增未跟踪 `InjectActivity.java` |
| 资产 | `assets/xposed_init`、`assets/frida/kiwi_guard.js`、`assets/frida/libgadget.so` |
| 清单/资源 | `AndroidManifest.xml`、`res/drawable/ic_module.xml`、`res/values/styles.xml` |
| 编译桩 | `tools/xposed-stub/src/` 下 4 个 Xposed API 桩 Java 文件 |

### A5. 文档体系 · `docs/`（6 文件）

`README.md`（保持根目录）为项目总览；其余文档统一收纳至 `docs/`：

| 文件 | 内容 |
| --- | --- |
| `docs/API_DOCUMENTATION.md` | UAA H5/原生 + KeyVault + GRIC TSP v2.1 签名与全量接口 |
| `docs/QINGLONG_GUIDE.md` | 青龙面板多账号部署与环境变量 |
| `docs/PYTHON_GUIDE.md` | Python 套件参数与 `.lynkco_session.json` 规范 |
| `docs/NPATCH_GUIDE.md` | NPatch 重打包、Kiwi 守卫、构建/安装/排障/回滚 |
| `docs/CHANGELOG.md` | 语义化版本更新日志（v1.3.x） |
| `docs/PROJECT_CLASSIFICATION.md` | 本分类清单 |

### A6. CI/CD · `.github/`（4 文件）

`workflows/release-apk.yml`、`workflows/release-module-apk.yml`、`scripts/generate_release_notes.py`、`scripts/generate_module_release_notes.py`。

---

## B. 逆向对象与实验工作区 · `artifacts/`

### B1. 原始样本 · `artifacts/samples/`

| 文件 | 体积 | 说明 |
| --- | ---: | --- |
| `lynkco-64-v4.3.3.apk` | 391 MB | 官方领克 App 4.3.3（Kiwi VM 加固） |
| `lynkco-64-v4.3.3.apk.i64` | 572 MB | 对应 IDA Pro 数据库 |
| `lynkco.zip` | 645 MB | 2026-12-13 的整个工作区打包快照 |
| `npatch-diagnostics-com.lynkco.customer-20261216-010755.zip` | 2.5 KB | NPatch 诊断采集包 |

### B2. 逆向工作区 · `artifacts/out/`（约 23 GB，17 706 文件）

| 路径 | 体积 | 内容分类 |
| --- | ---: | --- |
| `artifacts/out/npatch-build/` | 14 GB | NPatch 重打包主工作区：多轮 `patched-433*`、`appdump*`、`libnpatch`、`extracted`、`NPatch-v1.1.0-876-patched.apk`、重打包官方 App 产物、过程截图（103 项） |
| `artifacts/out/work/` | 8.6 GB | 逆向分析脚本与抓包产物：`an*.py`、`brute_secret.py`、`chain.py`、`captured_traffic.jsonl`、`candidates.json`、WeeX JS chunk、Manifest、logcat 等（205 项） |
| `artifacts/out/tools/` | 451 MB | 工具链：Magisk、Shamiko、frida、jadx |
| `artifacts/out/frida-gadget/` | 31 MB | Frida Gadget 17.9.1 arm64、`probe.js` / `probe.py`、探针输出、截图 |
| `artifacts/out/weexlib/` | 21 MB | `libweexcore.so` / `libweexjss.so` / `libjsc.so` |
| `artifacts/out/ui_shots/` | 17 MB | 模块 UI 迭代截图（82 张） |
| `artifacts/out/libs/` | 11 MB | 抽出的原生库（`libkeyvault.so`、`libKwProtectSDK.so`、`libEncryptorP.so` 等 15 项） |
| `artifacts/out/libs2/` | 5.5 MB | 另一批原生库（6 个 `.so`） |
| `artifacts/out/npatch-src/` | 4.6 MB | NPatch 核心/管理器源码副本 |
| `artifacts/out/mgwork/` | 4.3 MB | Magisk 相关模组资产 |
| `artifacts/out/npatch-diag/` | 326 KB | NPatch 诊断报告与转储 |
| `artifacts/out/dex/` | 0 | 运行期 dex dump 目录（当前为空） |
| `artifacts/out/` 根散落文件 | — | 签名绕过草稿（`bypass_sig_v1.1.0.cpp`、`SigBypass_v1.1.0.java`、`diag_v110.kt`、`gen_verify.py`、`apply1.sh`、`zygisk_*.sh`、`emulator.log` 等） |

---

## C. 运行数据与发布产物

| 路径 | 体积 | 敏感 | 说明 |
| --- | ---: | :---: | --- |
| `.lynkco_session.json` | 4 KB | **是** | 个人 UAA/GRIC 会话凭据（token、deviceId 等），已在 `.gitignore` |
| `collected_data/` | 217 KB | **是** | 采集数据：`lynkco_latest.json`、`lynkco_metrics.csv`、`history/` 历史快照 |
| `artifacts/release/` | 234 MB | 否 | 历史发布 APK 15 个（v1.1.0 ～ v1.3.8）+ `SHA256SUMS.txt` |

---

## D. 构建缓存、辅助与环境残留

| 路径 | 分类 | 说明 |
| --- | --- | --- |
| `lynkco-app/build/`、`.gradle/`、`.kotlin/`、`app/build/`（含 `app-debug.apk`） | 构建缓存 | 本地 Gradle/Android 构建产物 |
| `lynkco-npatch-module/build/`、`.gradle/`、`app/build/`（含 `app-debug.apk`） | 构建缓存 | 模块本地构建产物 |
| `artifacts/local/github-actions-runner/` | 辅助检出 | 本地 `runner.py` + README 模板副本 |
| `artifacts/local/null/`、`artifacts/local/PowerShell 7.6.7/` | 环境残留 | 仅含 `skylot/jadx` 缓存目录空壳 |
| `artifacts/local/.agent-teams/`、`artifacts/local/.video_agent/`、`artifacts/local/__pycache__/` | 残留/缓存 | 协作归档、插件残留、Python 缓存 |
| `artifacts/local/reorg_patch.py` | 整理脚本 | 本次路径更新规则留档，便于反向回滚 |
| `**/__pycache__/`（含 `.github/scripts`、`github_template`） | Python 缓存 | 已忽略，可随时清理 |

---

## E. 待提交变更（工作区 v1.2.0 · 凭证写入 / 免登录注入）

| 状态 | 文件 |
| --- | --- |
| M | `docs/NPATCH_GUIDE.md`、`README.md`（含 v1.2.0 文档更新） |
| M | `lynkco-npatch-module/CHANGELOG.md`、`lynkco-npatch-module/README.md` |
| M | `lynkco-npatch-module/app/build.gradle.kts`（versionCode 3 / versionName 1.2.0） |
| M | `lynkco-npatch-module/app/src/main/AndroidManifest.xml` |
| M | `CredStore.java`、`CredentialProvider.java`、`LynkcoCredModule.java`、`MainActivity.java` |
| ?? | `lynkco-npatch-module/app/src/main/java/com/lynkco/npatch/cred/InjectActivity.java`（新增） |

---

## 迁移映射（旧路径 → 新路径）

| 旧路径 | 新路径 |
| --- | --- |
| `API_DOCUMENTATION.md`、`CHANGELOG.md`、`NPATCH_GUIDE.md`、`PYTHON_GUIDE.md`、`QINGLONG_GUIDE.md`、`PROJECT_CLASSIFICATION.md` | `docs/` 下同名文件 |
| `lynkco_collect.py`、`lynkco_ql.py`、`lynkco_login.py`、`lynkco_sign.py`、`har_extract.py`、`requirements.txt` | `scripts/` 下同名文件 |
| `out/` | `artifacts/out/` |
| `release/` | `artifacts/release/` |
| `lynkco-64-v4.3.3.apk`、`.i64`、`lynkco.zip`、`npatch-diagnostics-*.zip` | `artifacts/samples/` |
| `github-actions-runner/`、`null/`、`PowerShell 7.6.7/`、`.agent-teams/`、`.video_agent/`、`__pycache__/` | `artifacts/local/` |
| `.lynkco_session.json`、`collected_data/` | **保持根目录不变**（脚本默认路径） |

同步更新的引用：`README.md`、`docs/*.md` 互链与命令、`lynkco-npatch-module/README.md`、`.github/workflows/release-apk.yml`、`.github/scripts/generate_release_notes.py`、`.github/scripts/generate_module_release_notes.py`、5 个 Python 脚本的默认会话/输出基目录，以及 `.gitignore`（新增 `artifacts/`）。

## 回滚说明

- 本次整理**未删除任何文件**，所有移动均可按上表反向执行（`docs/`、`scripts/` 文件用 `git mv` 已记录重命名，可用 `git status` 查看）。
- 全部文本替换规则保存在 `artifacts/local/reorg_patch.py`，按规则反向替换即可恢复旧路径引用。
- 敏感文件 `.lynkco_session.json`、`collected_data/` 始终未移动、未修改。

## 验证结果

- 5 个 Python 脚本 `--selftest` 全部通过（`lynkco_ql` / `lynkco_collect` / `lynkco_sign` / `lynkco_login` / `har_extract`）。
- 文档内相对链接、CI 引用路径已按新布局校验。
