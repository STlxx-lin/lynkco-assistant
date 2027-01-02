# 更新日志 (Changelog)

本项目遵循语义化版本号；每次修改 `lynkco-app/app/build.gradle.kts` 中的 `versionName` 并推送至 `main` 时，GitHub Actions 会自动提取本文件中对应版本的详细中文说明并发布到 GitHub Releases。

## [1.3.12] - 2027-01-02

### 🐛 缺陷修复
- **混动车型纯电续航不显示**：此前只解析 `basic.distanceToEmpty` 与 `fuelLevel`，未读取 `electricVehicleStatus`。现按官方模型解析纯电续航 `distanceToEmptyOnBatteryOnly`（备用 `bigdataVehicleStatus.distanceToEmptyOnBatteryOnly`，有效区间 0~999km）、动力电池电量（优先 `chargeLevel`，退回 `stateOfCharge` / `meterDisplaySoc`，有效区间 0~100%）、综合续航 `basic.combinedDistanceToEmpty` 与平均电耗 `averPowerConsumption`。
- **引擎状态显示反了**：此前误将 `1` 映射为运行中、`0` 映射为已熄火。按官方 `VehicleLockControlFragment` 口径修正为 `0`（及 `engine_running`）显示「运行中」、`1`（及 `engine_stopped` / `engine_off`）显示「已熄火」。
- **车内温度显示 -40℃**：`-40.0` 为车端休眠/传感器未上报时的默认哨兵值，非真实温度。现对 `≤ -39℃` 或 `> 80℃` 及占位符统一显示 `—`，正常温度去除多余小数零后显示。
- **车辆定位偏移数百米**：接口在 `position.marsCoordinates=false` 时返回 WGS-84 原始 GPS 坐标，直接上图会被国内地图再次按 GCJ-02 解释。现按官方口径处理（`>1000` 按毫角秒除以 `3600000` 还原；`marsCoordinates=true` 原样使用；`false` 转 GCJ-02；境外不偏移），过滤 `(0,0)`/无效坐标，并在 `posCanBeTrusted=false` 时提示位置可信度较低。

### 🎨 车辆页展示
- **按动力类型区分卡片**：混动车型并排展示纯电续航与综合/燃油续航，下方展示动力电池电量条、燃油液位条、平均电耗与平均油耗；纯电车型展示纯电续航、动力电池电量与平均电耗；燃油车型保持原有剩余续航、平均油耗与燃油液位不变。
- **地图跳转防二次偏移**：已纠偏坐标依次尝试高德 URI（`dev=0` 声明已是国测局坐标）、百度 URI（`coord_type=gcj02` 由百度自行转 BD-09），最后回退系统 `geo:`；定位坐标精度提升至小数点后 5 位。
- **接口容错**：`favorite-vehicles` 补传 `engineType` 辅助判定动力类型（缺失时按电驱遥测与油量兜底），新增 `-` / `null` 占位值清洗与数值范围校验。

### 🧪 测试
- 新增 `VehicleEnergyTest`、`VehicleLocationTest` 并扩充 `UiFormattingTest`，共 41 项单元测试全部通过，`lintDebug` 通过。

## [1.3.11] - 2026-12-28

### 🎨 界面与排版
- **建立排版 token 体系**：新增 `GalleryType`（语义化字号阶梯，每个 token 自带 fontSize + lineHeight + letterSpacing + fontWeight，数值类内置 `tnum` 等宽数字）、`GallerySpacing`（4 栅格间距阶梯）、`GalleryCardPadding` / `GallerySectionGap`；`MaterialTheme.typography` 全部改为映射到这些 token。
- **消除临时字号覆盖**：移除全站 26 处 `.copy(fontSize = …)`，字号由 19 种收敛为 12 种；修复资产四宫格、车辆遥测、平均油耗等大数字沿用 24sp 行高造成的行高挤压（改为 23/28）。
- **卡片与列表内边距统一**：18 / 22.dp 统一为 `GalleryCardPadding`，非 4 栅格间距（3 / 5 / 7 / 9 / 13 / 15 / 26 / 44）归一到阶梯。
- **文本不再被硬裁**：车架号、采集时间、任务副标题、券名、资产标签、设置项取值由单行改为可换行两行；资产四宫格与车辆大字指标新增 `AutoSizeText` 自适应缩放（下限 16sp）；Toast 由 2 行放宽到 3 行。
- **触控与安全区**：签到日历单元格最小高度 48dp；顶栏 / 底部 dock / 分段控件由固定高度改为最小高度（系统大字号下不再裁字）；看板 Toast 偏移由 dock 高度推导，移除写死的 92dp。
- **响应式适配**：水平内边距按屏宽分级（compact 20 / medium 24 / expanded 32），正文最大宽度 640dp 并居中，平板与横屏不再把单行拉满整屏；极验弹窗由固定 480dp 改为可用高度的 80%；底部弹窗内容区可滚动并限制最大宽度。
- **登录页页脚布局修正**：移除滚动容器内无效的 `Spacer(weight)`，页脚改为流式布局。

### 🔧 工程改进
- 新增 `ui/components/AutoSizeText.kt`（零依赖，按可用宽度逐级缩小字号）。
- 图标尺寸收敛为 16 / 18 / 20 / 24 四档。

### 🐛 缺陷修复
- **顶栏刷新不再误签到**：顶栏「刷新数据」改调纯数据刷新 `refreshDashboardData()`，仅重新拉取看板数据；启动与登录后的自动签到保持原逻辑。
- **漏签判定统一**：月度签到日历与近 7 日签到条共用 `isMissedDate` 判定，仅在当前月最早已签到日期之后标记漏签，不再把首次签到前的空白日期标红。
- **跨零点与旋转保留状态**：新增 `rememberToday()` 在午夜后自动刷新日期；设置页全部草稿改为 `rememberSaveable`，旋转/进程重建后不丢失，也不再被后台 `session` 更新重置覆盖。
- **设置页状态提示去重**：设置页消费并清除全局 `statusBanner`，移除与本地 Toast 重复的提示，返回工作台不再弹出旧消息。
- **更新下载生命周期**：关闭更新弹窗会取消进行中的下载；应用启动时调用 `ApkInstaller.cleanupUpdateCache` 清理遗留更新包。
- **极验 WebView 销毁**：弹窗关闭时停止加载、移除 JS 桥并 `destroy()`，避免 WebView / JS 桥泄漏。
- **长任务防阻塞与防重**：JSON 会话文件改到 IO 线程读取；短信倒计时新任务取消旧协程；后台立即签到改用唯一 Work 任务（`ExistingWorkPolicy.KEEP`）防重复排队。
- **修复底部导航栏撑满整屏**：`DashboardBottomDock` 页签子项移除 `fillMaxSize()`，改为 `heightIn(min = GalleryMinTouchTarget)` 并让药丸 Row 垂直居中；修复 1.3.11 将固定高度改为最小高度后内容区被压缩为空白、导航药丸被拉成长条的问题。

### ✨ 新增功能
- **外观模式与深色主题**：设置新增「外观模式」子页（跟随系统 / 浅色 / 深色），偏好持久化到加密会话；`GalleryPalette` + `LocalGalleryPalette` 提供完整浅色/深色 token，`GalleryColors` 改为主题化取值，系统栏与夜间窗口背景同步适配。
- **车辆页信息补全**：展示车身颜色、引擎状态、车内温度、未读/提醒/告警数量、最近刷新时间与 `skuImg` 车辆图片（`NetworkImage` 复用 OkHttp 位图缓存）；GPS 定位支持「打开地图」。
- **本机测试通知**：设置 → 结果推送新增「发送测试通知」，检查通知权限并验证本机通知通道。
- **云端运行外链**：云端运行回执保存 `htmlUrl`，云端自动签到页可一键在 GitHub 查看最近一次运行。

### ♿ 界面体验与无障碍
- **下拉刷新 + 独立刷新状态**：顶栏刷新与下拉刷新统一走纯数据刷新 `isRefreshing`，不再触发签到或闪出全屏加载；初始加载仍使用 `isLoading`。
- **错误重试与空态操作**：`GalleryInlineAlert` 支持「重试」操作（看板刷新、检查更新）；今日无数据空态新增「立即刷新」。
- **可访问性**：底部导航/分段控件使用 `selectable(role = Role.Tab)` 与 `selectableGroup`，开关使用 `toggleable`，日历漏签格、任务操作、定时入口等补充 Role/语义与 48dp 触控区；新增共享 `GalleryVisibilityToggle` 替换 3 处显隐切换；紧凑按钮/图标按钮触控区统一到 48dp。

### ⚡ 结构与性能
- **拆分更新状态**：`UpdateUiState` 独立 `StateFlow`，下载进度（≤100ms 采样）只驱动更新弹窗/关于页，不再触发 Dashboard/Login 整屏重组；`resetToLogin` 不再手工搬运更新字段。
- **稳定性标注**：`MainUiState` / `UpdateUiState` 及核心数据模型加 `@Immutable`。
- **组件复用与清理**：抽取 `NetworkImage`、`GalleryVisibilityToggle`；删除无调用者的 `updateAutoSignSettings` / `saveGitHubConfig` / `GitHubConfigDraft`。

### 🔧 文档与 CI
- README 对齐今日刷新、车辆字段与设置草稿行为；CI Release 流程增加 `lintDebug`，并强制要求签名密钥（缺失时失败，不再用 debug 签名发布正式包）；清理会被打进 APK 的 `assets/github_template/__pycache__` 并在 preBuild 自动清理。

---

## [1.3.10] - 2026-12-18

### ✨ 新增功能
- **登录页新增「导入 JSON」模式**：支持直接粘贴或通过文件选择器读取 App / Python 导出的 Session JSON（`.lynkco_session.json`、青龙账号 JSON 等），兼容 `snake_case` / `camelCase` 字段及 JSON 数组首项；导入后自动校验并刷新 UAA 会话、保存到本地 Keystore 加密存储并同步个人、签到与车况数据。
- **UAA 会话失效统一处理**：新增 `UaaSessionExpiredException`，对 HTTP 401 及 `user-login-invalid-expired`、`user-refresh-invalid-expired`、`user-login-invalid`、`user-crowded-out`、`user-not-login`、`invalid_token` 等业务码自动清除本地失效凭据并退回登录页；后台 `AutoSignWorker` 检测到失效同样清除凭据并发送通知，回到前台时自动同步登录状态。

### 🐛 问题修复
- **区分登录态失效与临时网络/业务异常**：`ensureValidUaaSession` 自动刷新失败后先判断是否为登录态失效，仅在确实失效时触发重新登录，其余校验失败保留原始错误信息，避免误清凭据。

---

## [1.3.9] - 2026-12-15

### 🐛 问题修复
- **修复「权益」页能量体数据与官方 App 不一致**：官方「能量体」与「成长值」共用 `all/count.growth` 字段，客户端此前误将 `/app/energy/myEnergy.incomePoint` 当作能量体展示（该接口实际返回 Co 积分累计获得值）。权益指标统一为官方口径：Co 积分、能量体、勋章、卡券；底部改为展示累计 Co 积分与最近过期 Co 积分，并修正「最近过期能量」文案错误。
- **同步修正 Python 脚本、GitHub Actions 云端脚本与采集 CSV**：`lynkco_ql.py` 与内置 `runner.py` 通知报告中的能量体改取 `growth`；`lynkco_collect.py` 将错误列名 `energy_income` 更正为 `point_income`（累计 Co 积分），旧 CSV 表头自动迁移；同步更新接口文档中的字段语义说明。

---

## [1.3.8] - 2026-12-15

### ✨ 品牌与界面更新
- **软件名称统一更新为「领克签到助手」**：同步更新 Android 桌面启动器名称（`strings.xml`）、登录页标题、主页默认名称、设置页「关于」卡片与关于子页标题、GitHub Releases 自动发布标题及项目文档（包名 `com.lynkco.assistant` 与签名保持不变，支持直接覆盖升级）。

---

## [1.3.7] - 2026-12-15

### ✨ 新增功能
- **自动化发布详细更新日志**：发布流水线支持优先提取 `CHANGELOG.md` 中对应版本的详细中文说明；若未手动编写条目，则自动汇总区间提交标题与提交正文、按功能/修复/优化分类，并生成变更模块与代码行数概览。
- **App 更新弹窗日志排版优化**：优化应用内更新弹窗（`AppUpdateSheet`）的更新日志阅读体验，自动去除冗余 Markdown 符号与底部校验代码块、扩大可滚动高度，清晰展示每条中文更新说明。

### 🔧 工程改进
- 新增可本地复用的发布说明生成脚本 `.github/scripts/generate_release_notes.py`，并与 `.github/workflows/release-apk.yml` 集成。
- 补全 `v1.3.1` 至 `v1.3.6` 历史 GitHub Releases 的详细中文更新说明。

---

## [1.3.6] - 2026-12-15

### ✨ 新增功能
- **自动发表评论全面可配置**：在「设置 → 定时策略」新增「自动发表评论」总开关（默认关闭，按需开启）与「自定义评论文案（多行随机抽取）」输入框；「设置 → 云端自动签到」顶部状态栏同步显示当前自动评论开关状态。
- **本机与云端联动**：开启后，本机后台定时任务与 GitHub Actions 云端主定时任务均会使用自定义文案池（或内置文案池）随机选文发表评论。

### 🐛 问题修复
- **修复首页「自动发表评论」发评后不显示「已完成」**：因领克官方任务表中的「评论加精」仅在被加精后才返回 `taskStatus=1`，客户端改为在发评成功后本地持久化记录当日日期，当天立即显示「已完成」，且未开启自动评论时不阻塞顶部「今日代办」待完成计数。
- **防止云端早晚重复刷评**：云端工作流新增 `# COMMENT_CONFIG_START ... # COMMENT_CONFIG_END` 动态渲染块与 `COMMENT_ONLY_PRIMARY` 保护，默认仅在主定时时段发表一次评论，补漏时段自动跳过；同时修复 `workflow_dispatch` 布尔开关取消勾选失效的问题。

---

## [1.3.5] - 2026-12-15

### ✨ 新增功能
- **随机文章自动发表评论（三端同步）**：Android 客户端、GitHub Actions 云端运行器（`runner.py`）与 Python CLI（`lynkco_collect.py`）统一升级为拉取 20 条探索列表、过滤非文章动态后随机选择一篇文章发表评论。
- **评论弹窗新增多条自然文案与「换一句」**：默认从内置车主文案池随机带入一条文案，支持一键「换一句」切换，发布结果清晰展示所选文章标题与 ID。

### 🐛 问题修复
- **过滤探索流无 `id` 社区动态**：实测 `/app/explore/home-page/v3/list` 混杂 `id: null`（`origin: 2`）的社区动态，三端统一剔除无效动态并支持第 1 页无有效文章时自动回退第 2 页，避免随机选中动态导致发评/分享失败。

---

## [1.3.4] - 2026-12-15

### ✨ 新增功能
- **应用内更新默认启用国内多节点加速**：内置实测可用的国内加速节点池（`edgeone.gh-proxy.org`、`cdn.gh-proxy.org`、`hk.gh-proxy.org`、`gh-proxy.com`、`ghfast.top`）并自动故障切换，所有节点不可用时自动回退 GitHub 直连。
- **命中节点透明展示**：检查更新结果提示实际命中的加速节点域名；「设置 → 关于」展示当前更新通道状态，仍保留可选自定义加速前缀配置。

### 🔒 安全与可靠性
- **防代理劫持三重校验**：检查更新强制校验返回合法 Release JSON（拦截异常节点返回 HTTP 200 HTML 页）；下载安装包实时校验非 `text/html`、ZIP/APK 魔数头（`PK\x03\x04`）与完整 SHA-256 哈希，任一校验不通过自动删除临时文件并切换下一节点。

---

## [1.3.3] - 2026-12-15

### ✨ 新增功能
- **设置页新增独立「关于」分区**：在设置首页直接展示应用品牌标识、应用名、当前版本号与 Build 号，并放置一键「检查更新 / 更新 vX.Y.Z」快捷按钮。
- **完善「关于」详情子页**：集中展示当前版本号、应用包名、开源仓库地址、上次检查时间、手动检查更新、一键下载安装、浏览器打开 Releases 与启动自动检查开关。

---

## [1.3.2] - 2026-12-15

### ✨ 新增功能
- **原生应用内自动更新**：新增 `AppUpdateClient`、`ApkInstaller` 与 `AppUpdateSheet`，支持启动每 6 小时静默检测 GitHub 最新正式 Release、流式进度条下载、取消下载与复用已校验缓存包。
- **SHA-256 完整性校验与无缝覆盖安装**：配置 `FileProvider` 与 `REQUEST_INSTALL_PACKAGES` 权限，下载完成后强制比对 Release 哈希，自动引导并承接「允许安装未知应用」权限（授权返回后自动继续拉起系统安装器）。

---

## [1.3.1] - 2026-12-15

### ✨ 优化与新增
- **云端默认定时错开高峰时段**：将默认 GitHub Actions 调度时间由 `08:15 / 20:15` 调整为 **`09:17`（UTC `01:17`）+ `21:23`（UTC `13:23`）**，避开 UTC `00:xx / 12:xx` 全球高峰及整 5 分钟拥堵刻度；App「定时策略」新增高峰时段实时提醒。
- **配置版本号变更自动打包发布流水线**：新增 `.github/workflows/release-apk.yml`，推送提升后的 `versionName` 至 `main` 后自动执行全部单测、使用仓库一致签名密钥编译 Release APK、生成 `SHA256SUMS.txt` 并创建 Tag 与 GitHub Release。

---

## [1.3.0] - 2026-12-15

### ✨ 首个公开开源版本
- **原生 Android 客户端 (`com.lynkco.assistant`)**：Jetpack Compose + Material 3 极简工业风界面，涵盖极验 v4 登录、每日原生安全签到（`KeyVault SIGN_IN` + `40002` 轮转重试）、月度补签日历、日常任务自动化、免费券一键拉取与 GRIC TSP v2.1 实时车况看板。
- **GitHub 云端无人值守自动签到模板**：支持手机端纯 JVM `crypto_box_seal` 加密同步 `LYNKCO_SESSION` 与 8 种推送渠道、自动续期回写 Secret 与失效 Issue 告警自愈。
- **Python 采集 CLI 与完整网关协议文档**：提供 `lynkco_collect.py` 等 4 个脚本及完整 `API_DOCUMENTATION.md`。
