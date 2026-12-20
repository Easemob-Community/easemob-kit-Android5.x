# 变更日志（CHANGELOG）

本文件记录环信 UIKit 5.x Android 端（`io.github.easemobcommunity:emkit`）的版本迭代历史，遵循语义化版本（SemVer）规范。

## [0.2.0] - 2026-12-20

- **修改人**：dujiepeng
- **修改时间**：2026-12-20
- **修改版本**：`0.2.0`
- **修改内容**：
  1. **设计稿视觉体系全量对齐（`EmKitTheme.kt`）**：
     - 升级 `EmKitColors` 与默认 `MaterialTheme` 色板至翡翠绿 `#0E8A78` 主色、浅灰绿背景 `#F2F5F4`、纯白卡片 `#FFFFFF`、深绿黑正文 `#16201E`、辅助灰 `#7E8C88`、分割线 `#E4E9E7`、未读红 `#E5484D`；
     - 升级 `EmAvatar` 为圆角彩色首字母头像，新增通用 `EmSearchBar` 搜索栏与 `EmUnreadBadge` 未读红点角标组件。
  2. **三 Tab 主框架与系统返回支持（`EmKitHomeScreen.kt`）**：
     - 底部导航重构为「消息」「通讯录」「我的」三 Tab（翡翠绿选中态 + 实时消息总未读数与好友申请红点）；
     - 支持宿主通过 `profileTabContent` 注入业务层「我的」页面，补充 `BackHandler` 处理内置页面栈返回。
  3. **会话列表、通讯录、真搜索加好友与多选建群重构**：
     - `ConversationListScreen` 新增顶部搜索框、`+` 快捷菜单、置顶浅绿底 `#EDF3F1`、未读红点与删除/清空二次确认弹窗；
     - `ContactListScreen` 新增顶部搜索框、「新的朋友」（琥珀图标+红点）与「我的群聊」（翡翠绿图标）纯白卡片入口；
     - 新增 `AddContactScreen`（调用 `Ops.contactSearchUser` 支持宿主注入真模糊搜索 + 附言加好友）与 `CreateGroupScreen`（群名称 + 好友多选勾选列表）；
     - `ContactRequestListScreen` 直接展示完整申请附言与「同意 / 拒绝」按钮；`UserProfileScreen`、`GroupDetailScreen`、`GroupMemberListScreen` 危险操作全部补齐二次确认弹窗。
  4. **聊天页交互与气泡全面升级（`ChatScreen.kt`）**：
     - 补齐 `imePadding()` 与 `navigationBarsPadding()` 键盘避让、新消息自动滚底与点击空白收起键盘/面板；
     - 升级左右圆角彩色头像与己方翡翠绿/对方白底微直角气泡，长按弹出消息操作菜单（复制/撤回/删除/翻译等占位）；
     - 底部输入栏补齐语音切换（「按住说话」）、浅灰绿输入框、快捷表情面板与动态 `+` / 发送按钮，加号面板升级为 4×2 纯白圆角图标卡片分页网格。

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
