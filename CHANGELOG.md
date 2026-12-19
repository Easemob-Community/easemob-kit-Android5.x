# 变更日志（CHANGELOG）

本文件记录环信 UIKit 5.x Android 端（`io.github.easemobcommunity:emkit`）的版本迭代历史，遵循语义化版本（SemVer）规范。

## [0.1.0] - 2026-12-20

- **修改人**：Android 端主程
- **修改版本**：`0.1.0`（一期正式版）
- **修改内容**：
  1. **对齐最新 Catalog 规范**：同步父仓库定稿 `spec/generated/kotlin/Catalog.kt`，精简 `Entities.kt` 消除实体类重复定义，统一秒级时间戳转换。
  2. **核心引擎与插件体系**：
     - 升级 `EmKit` 单例，新增全局事件总线（`op.started` / `op.finished` / `feature.unavailable` / `feature.custom` / `feedback` / `connection.changed` / `auth.tokenWillExpire` / `auth.tokenExpired`）、消息收发中间件管道（`beforeSend` / `afterReceive`）、动作列表定制（`customizeActions` / `resolveActions`）、全局消息渲染器与 Compose 插槽注册；
     - 实现显式插件机制（`EmKitPlugin` / `EmPluginApi`），严格校验加载顺序（内置插件 → 宿主插件 → 宿主配置）、依赖声明与所有权冲突检测；
     - 实现一期内置插件：`builtin.location`、`builtin.card`、`builtin.file`、`builtin.media`、`builtin.voice`、`builtin.common`。
  3. **完整一期数据层与 SDK 5.2.1 集成**：
     - 扩展 `DataLayer` 内存数据层，覆盖会话、7 种一期消息类型、联系人、好友申请、群组、群成员与用户资料缓存；
     - 在 `EmKitSdk` 注册全量 32 个一期数据 Op（认证、会话管理、7 种消息收发/重发/历史/撤回/删除/已读回执/下载附件、联系人与好友申请、群组全生命周期管理），并挂载连接、消息、会话、联系人与群变更监听；
     - 在 `AndroidManifest.xml` 中补齐 `ACCESS_NETWORK_STATE` 权限以兼容环信 5.2.1 群组网络检查。
  4. **Jetpack Compose 核心界面与 View 桥接**：
     - 实现 `ConversationListScreen`、`ChatScreen`（含每行 4 个 / 每页 2 行的 `ComposerPlusGrid` 加号分页网格与后续期占位入口）、`ContactListScreen`、`ContactRequestListScreen`、`UserProfileScreen`、`GroupListScreen`、`GroupDetailScreen`、`GroupMemberListScreen` 与一站式 `EmKitHomeScreen`；
     - 提供 `EmKitViewBridge` 及 `EmConversationListFragment` / `EmChatFragment` / `EmContactListFragment` / `EmGroupListFragment` 供 View 体系项目接入。
  5. **测试与产物验证**：
     - 新增 `Phase1UnitTest`，JVM 单元测试全量通过；
     - 扩展 `EmKitE2eTest`（E01–E13），在真实 Android 模拟器（`emulator-5556`）通过环信 5.2.1 SDK 全量真实测试；
     - 验证 `./gradlew :emkit:assembleRelease` 成功生成 `emkit-release.aar`。
