# 变更日志（CHANGELOG）

本文件记录环信 UIKit 5.x Android Demo（`android-demo`）的版本迭代历史。

## [0.2.5] - 2026-12-20

- **修改人**：dujiepeng
- **修改时间**：2026-12-20
- **修改版本**：`0.2.5`
- **修改内容**：
  1. **开启环信 5.2.1 联系人与群组自动数据同步（`DemoApplication.kt`）**：
     - 初始化 `EMOptions` 时显式配置 `setDataSyncType(EnumSet.of(CONVERSATIONS, CONTACTS, JOINED_GROUPS))`，确保新设备首次登录或清空本地缓存后自动从服务端同步全量好友与已加入群组。
  2. **升级 UIKit 依赖与版本号（`app/build.gradle.kts`）**：
     - 升级 `io.github.easemobcommunity:emkit` 依赖至 `0.2.5`，同步迭代 `versionCode = 7`、`versionName = "0.2.5"`，接入通讯录同步完成自动刷新与环信服务端好友昵称/头像批量拉取能力。

## [0.2.4] - 2026-12-20

- **修改人**：dujiepeng
- **修改时间**：2026-12-20
- **修改版本**：`0.2.4`
- **修改内容**：
  1. **重构登录/注册页与多端对齐（`DemoAuthScreen.kt`）**：
     - 升级为居中翡翠绿圆角品牌 Logo「环」+ 居中主副标题 + 居中纯白圆角表单卡片（内置「登录 | 注册」分段切换、用户名密码、保持登录状态、翡翠绿登录按钮）+ 底部居中 `AppKey` 展示，与 Flutter/RN/鸿蒙端视觉高度对齐。
  2. **升级 UIKit 依赖与版本号（`app/build.gradle.kts`）**：
     - 升级 `io.github.easemobcommunity:emkit` 依赖至 `0.2.4`，同步迭代 `versionCode = 6`、`versionName = "0.2.4"`，接入通讯录中文拼音 A–Z / `#` 分组排序与右侧滑动字母索引栏、居中字母提示气泡以及底部导航栏标准对话气泡/双人图标。

## [0.2.3] - 2026-12-20

- **修改人**：dujiepeng
- **修改时间**：2026-12-20
- **修改版本**：`0.2.3`
- **修改内容**：
  1. 升级 `io.github.easemobcommunity:emkit` 依赖至 `0.2.3`，同步迭代 `versionCode = 5`、`versionName = "0.2.3"`，接入输入栏 24dp 统一图标与多行底对齐、文件卡片收发方文案区分以及全附件上传/下载双实时进度展示。

## [0.2.2] - 2026-12-20

- **修改人**：dujiepeng
- **修改时间**：2026-12-20
- **修改版本**：`0.2.2`
- **修改内容**：
  1. **位置地图卡片扩展点示范（`DemoApplication.kt`）**：
     - 注册位置消息 `beforeSend` / `afterReceive` 中间件，自动写入或兜底补齐 `http://10.0.2.2:3000/api/mock-map?lat=...&lng=...&name=...` 至 `ext["thumbnailUrl"]`；
     - 注册 `MessageTypeIds.LOCATION` 全局自定义消息渲染器（`DemoLocationMapCard`），收发双向统一呈现微信风纯白圆角位置地图卡片并异步缓存加载地图 PNG，同时覆盖 `Ops.locationView` 展示位置坐标反馈。
  2. **升级 UIKit 依赖与版本号**：升级 `io.github.easemobcommunity:emkit` 至 `0.2.2`，同步迭代 `versionCode = 4`、`versionName = "0.2.2"`。

## [0.2.1] - 2026-12-20

- **修改人**：dujiepeng
- **修改时间**：2026-12-20
- **修改版本**：`0.2.1`
- **修改内容**：
  1. 升级 `io.github.easemobcommunity:emkit` 依赖至 `0.2.1`，同步迭代 `versionCode = 3`、`versionName = "0.2.1"`。
  2. 在真实 Android 模拟器（`emulator-5556` + 本地 `server-demo`）上完成全量真实交互与 7 类消息（文本、图片 `image.jpg`、语音 `voice.mp3`、视频 `video.mp4`、文件 `README.md`、位置、名片）真实上传发送验证并全部通过。

## [0.2.0] - 2026-12-20

- **修改人**：dujiepeng
- **修改时间**：2026-12-20
- **修改版本**：`0.2.0`
- **修改内容**：
  1. **升级依赖至 `emkit:0.2.0`**：全面对齐父仓库设计稿翡翠绿视觉规范与三 Tab 主框架。
  2. **标准登录/注册页（`DemoAuthScreen.kt`，对齐设计稿 `01` & `01b`）**：
     - 实现翡翠绿品牌标「环」、左对齐标题、「登录 | 注册」分段切换、用户名与密码（带显隐切换）；
     - 新增「保持登录状态」持久化（`DemoSessionStore`，基于 `SharedPreferences`），支持冷启动自动恢复登录；
     - 注册模式补齐确认密码、选填昵称与「注册并登录」一键闭环，对接 `server-demo`（`http://10.0.2.2:3000`）。
  3. **新增「我的」个人资料页（`DemoProfileScreen.kt`）**：
     - 注入 `EmKitHomeScreen` 第三 Tab，展示头像、昵称、环信 ID 与个人签名；
     - 支持在线编辑昵称与个人签名（对接 `GET/PATCH /api/me`）以及带二次确认弹窗的退出登录。
  4. **接入真模糊搜索加好友**：在 `DemoApplication` 覆盖 `Ops.contactSearchUser`，对接 `server-demo` `GET /api/users/search`；在 `AndroidManifest.xml` 为 `MainActivity` 启用 `adjustResize` 软键盘避让。

## [0.1.0] - 2026-12-20

- **修改人**：Android 端主程
- **修改版本**：`0.1.0`（一期集成版）
- **修改内容**：
  1. 在 `settings.gradle.kts` 中通过 `includeBuild("../easemob-uikit-Android5.x")` 本地组合构建集成 `io.github.easemobcommunity:emkit:0.1.0`。
  2. 更新 `DemoApplication`，由宿主直接初始化环信 5.2.1 SDK 后调用 `EmKitSdk.setup`，通过 `tokenProvider` 对接本地 `server-demo`（`http://10.0.2.2:3000/api/login`）。
  3. 更新 `MainActivity`，实现登录页与登录后的 `EmKitHomeScreen` 完整呈现，并在宿主层监听 `feature.unavailable`（提示“下期见”）、`feature.custom` 与 `feedback` 事件。
  4. 在 `AndroidManifest.xml` 开启 `usesCleartextTraffic="true"` 以支持模拟器访问本地 `server-demo`，并通过 `./gradlew assembleDebug` 验证编译打包成功。
