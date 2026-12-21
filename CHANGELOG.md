# 变更日志（CHANGELOG）

本文件记录环信 UIKit 5.x Android 端（`io.github.easemobcommunity:emkit`）的版本迭代历史，遵循语义化版本（SemVer）规范。

## [0.3.3] - 2026-12-21

- **修改人**：dujiepeng
- **修改时间**：2026-12-21
- **修改版本**：`0.3.3`（真实头像与昵称实时渲染、可覆写主题 Token 及定制化文档实拍配图）
- **修改内容**：
  1. **通用头像组件支持真实图片异步加载与内存缓存（`EmKitTheme.kt`）**：
     - 为 `EmAvatar` 增加可选参数 `avatarUrl: String? = null`，内置轻量异步加载（标准 `URL`/`HttpURLConnection` + `BitmapFactory` 降采样 + `Dispatchers.IO` 协程 + `LruCache` 内存缓存，不引入第三方重依赖），有图时圆角裁剪展示真实头像，为空或加载失败时优雅回退至彩色首字占位；
     - 新增 `EmKitThemeTokens` 与 `LocalEmKitTheme`，升级 `EmKitTheme(tokens = ...)` 支持第 1 档主题 Token 覆写（品牌主色、气泡圆角等）。
  2. **全链路补齐头像与昵称实时渲染及缺失资料自动拉取（`EmKitSdk.kt`、`ChatScreen.kt`、`ConversationListScreen.kt`、`ContactScreens.kt`、`GroupScreens.kt`、`Phase2Screens.kt`、`EmKitHomeScreen.kt`、`Phase2BuiltinPlugins.kt`、`ThreadScreens.kt`）**：
     - 增强 `EmKitSdk.fetchUsers`：优先调用宿主 `userProvider`，未提供或未命中时自动回退环信 SDK `userInfoManager().fetchUserInfoByUserId` 分批拉取并幂等写回 `DataLayer`；
     - `ChatScreen` 己方与对方气泡 `EmAvatar` 均传入 `users[msg.from]?.avatarUrl`，标题栏/发送者名称/置顶横幅优先展示 `users[uid]?.nickname`，进入聊天页及消息列表变化时自动批量补齐缺失资料并实时响应 `users` StateFlow 更新；
     - `ConversationListScreen`、`ContactListScreen`、`AddContactScreen`、`ContactRequestListScreen`、`UserProfileScreen`、`GroupScreens`、`Phase2Screens` 与 `DemoProfileScreen` 同步传入 `avatarUrl` 与实时 `nickname`。
  3. **补充 4 张模拟器实拍定制化对比图并更新 `docs/customization.md`**：
     - 在 `emulator-5556` 通过 `emkit` 公开定制 API 采集 4 张实拍截图至 `docs/images/custom/`（`custom_01_theme_brand.png`、`custom_02_plus_actions.png`、`custom_03_slots.png`、`custom_04_custom_renderer.png`），并在 `docs/customization.md` 对应章节插入并排对比表格。

## [0.3.2] - 2026-12-21

- **修改人**：dujiepeng
- **修改时间**：2026-12-21
- **修改版本**：`0.3.2`（消息举报分层边界调整）
- **修改内容**：
  1. **Kit 层移除 SDK 残留反射举报逻辑（`EmKitSdk.kt`）**：
     - 环信 5.x 客户端 SDK 已明确不再支持消息举报（Android 底层 `EMAChatManager` 为未清理残留），彻底移除 `Ops.messageReport` 中反射调用 `asyncReportMessage` 的实现；
     - `Ops.messageReport` 默认实现改为仅派发清晰的 `EventNames.FEEDBACK` 提示事件，明确引导宿主通过 `EmKit.override(Ops.messageReport)` 对接自身业务 AppServer。
  2. **Demo 层接管消息举报对接 `server-demo`（`DemoApiClient.kt`、`DemoApplication.kt`）**：
     - 在 `DemoApiClient` 新增 `reportMessage(...)`，携带 `Bearer <sessionToken>` 真实调用 `POST /api/messages/report` 持久化举报记录；
     - 在 `DemoApplication` 中通过 `EmKit.override(Ops.messageReport)` 接管举报操作，自动从 `DataLayer` 补全会话 ID 与会话类型并提交至 `server-demo`，完成后派发标准反馈事件。

## [0.3.1] - 2026-12-20

- **修改人**：dujiepeng
- **修改时间**：2026-12-20
- **修改版本**：`0.3.1`（二期真机/模拟器真实联网 E2E 验收修复）
- **修改内容**：
  1. **修复多选模式下点击消息气泡无法触发勾选/取消勾选的交互问题（`ChatScreen.kt`）**：
     - 原先多选模式仅在外层 `Row` 挂载 `Modifier.clickable`，但消息气泡与自定义消息渲染器（如 `COMBINE` 合并转发卡片、文本/图片/语音气泡等）内部自身持有 `clickable` / `combinedClickable`，导致用户点击消息内容区域时点击事件被子组件消费、无法直接切换勾选状态（只能点击左侧复选框）；
     - 现改为多选模式下在 `MessageRow` 容器上方叠加 `matchParentSize()` 透明点击拦截层，点击任意类型消息气泡或插槽区域均可直接切换勾选状态，并防止误触发气泡内部跳转或播放行为。
  2. **完成二期 8 项能力真实联网全量 E2E 验收**：
     - 在 `emulator-5556` 对接本地 `server-demo` 与真实环信 5.2.1 服务端逐项实测通过：引用回复（`builtin.quote`）、消息编辑（`builtin.edit`）、消息置顶闭环（`builtin.pin`）、多选与合并转发及真实下载解析（`builtin.forward`）、消息举报（`builtin.report`）、表情回应闭环（`:emkit-reaction`）、消息翻译与收起闭环（`:emkit-translate`）以及群话题入口与列表拉取（`:emkit-thread`）。

## [0.3.0] - 2026-12-20

- **修改人**：dujiepeng
- **修改时间**：2026-12-20
- **修改版本**：`0.3.0`（二期全量交付）
- **修改内容**：
  1. **核心扩展点与 SDK 5.2.1 二期全量适配（`EmKit.kt`、`EmPlugin.kt`、`DataLayer.kt`、`EmKitSdk.kt`）**：
     - 同步最新 `Catalog.kt`（`v0.2.0` 契约），升级 `SlotIds` 支持多插件叠加渲染（`EmKit.RenderSlot` / `getSlots`）不互相覆盖，声明 `replaces` 时自动清理被替换插件旧插槽与菜单定制器；
     - 扩展 `EmPluginApi` 增加 `registerSlot`、`customizeMessageActions`、`registerPage`、`addBeforeSendMiddleware`、`addAfterReceiveMiddleware` 与 `onEvent`；
     - 扩展 `DataLayer` 支持 `COMBINE` 合并转发消息体（摘要 `[聊天记录]`）、`ext["msgQuote"]` 纯 Kotlin JSON 编解码、编辑态（`isEdited`/`editedAt`）、置顶消息表、表情回应汇总表、群话题表、译文缓存以及引用/多选/编辑/滚动定位交互状态；
     - 在 `EmKitSdk` 注册全部二期默认 Op：`message.edit`、`message.pin` / `unpin` / `loadPinned`、`message.forward` / `forwardCombine` / `downloadCombine`、`message.report`（兼容 5.2.1 无公开 `asyncReportMessage` 的优雅降级与宿主 `override`）、`message.reactionAdd` / `reactionRemove` / `reactionList` / `reactionDetail`、`message.translate`、`thread.create` / `loadList` / `fetchDetail` / `updateName` / `leave` / `destroy`，并挂载 `onMessageContentChanged`、`onMessagePinChanged`、`onReactionChanged` 与 `EMChatThreadChangeListener` 实时回调监听。
  2. **5 个二期内置插件与配套页面（`Phase2BuiltinPlugins.kt`、`Phase2Screens.kt`、`ChatScreen.kt`、`EmKitHomeScreen.kt`）**：
     - `builtin.quote`：输入框引用预览条、`beforeSend` 写 `ext["msgQuote"]`、气泡顶引用块点击回跳并高亮原消息；
     - `builtin.edit`：己方文本编辑弹窗调用 `Ops.messageEdit`、气泡下方「已编辑」标注；
     - `builtin.pin`：长按置顶/取消置顶、聊天页顶部置顶横幅与 `PinnedMessagesScreen` 列表页；
     - `builtin.forward`：单条转发、多选复选框与底部工具栏（逐条转发/合并转发/批量删除）、`COMBINE` 合并转发卡片渲染器、`CombineDetailScreen` 与 `ForwardTargetScreen`；
     - `builtin.report`：`ReportMessageScreen` 分类举报页与 `Ops.messageReport`。
  3. **3 个独立外部插件 AAR 子模块（`settings.gradle.kts`）**：
     - `:emkit-reaction`（`plugin.reaction`）：快捷表情栏、气泡下方回应胶囊（计数/己方高亮/单击切换/长按查看成员详情）；
     - `:emkit-thread`（`plugin.thread`）：群消息话题入口条、群详情「群话题」入口、`ThreadListScreen` 与 `ThreadChatScreen`；
     - `:emkit-translate`（`plugin.translate`）：支持 `translateProvider` 自定义接管（默认走环信 SDK，未开通时优雅提示）与气泡下方译文卡片（含收起按钮）。
  4. **Demo 完整接入与验证（`demo/`）**：
     - 在 `demo/settings.gradle.kts` 与 `demo/app/build.gradle.kts` 引入三个独立插件模块，在 `DemoApplication.kt` 中通过 `KitConfig.plugins` 显式注入 `ReactionPlugin`、`ThreadPlugin` 与 `TranslatePlugin`（优先环信 SDK，未开通时回退示例译文）；
     - 补齐 `:emkit`（`Phase2UnitTest`）及三个插件模块的 JVM 单元测试，根目录 `./gradlew test` 与 `demo/` 下 `./gradlew assembleDebug` 全部通过。

## [0.2.5] - 2026-12-20

- **修改人**：dujiepeng
- **修改时间**：2026-12-20
- **修改版本**：`0.2.5`
- **修改内容**：
  1. **修复通讯录服务端同步监听与批量拉取好友用户属性（`EmKitSdk.kt`）**：
     - 在 `EMConnectionListener.onDataSyncFinish` 中补充监听 `EMOptions.EMDataSyncType.CONTACTS` 同步完成事件，当环信 5.2.1 SDK 完成联系人自动同步后自动触发 `Ops.contactLoadList`，解决新设备首次登录或清空本地缓存后通讯录显示为空的问题；
     - 在 `Ops.contactLoadList` 中拿到好友 `userIds` 后，按 100 条分批调用 `emClient.userInfoManager().fetchUserInfoByUserId` 批量拉取环信服务端用户属性（`nickname`、`avatarUrl`），按「好友备注优先、无备注取服务端昵称」合并并回写 `DataLayer.upsertUsers`，使通讯录自动展示真实中文昵称并按中文拼音 A–Z 正确分组。
  2. **数据层用户资料更新同步刷新联系人列表（`DataLayer.kt`）**：
     - 增强 `DataLayer.upsertUsers`，写入用户缓存的同时同步刷新 `_contacts` 中对应 `userId` 的昵称与头像，确保异步拉取或宿主补充资料后通讯录 UI 实时重绘与重排。
  3. **补全自包含中文开发者文档（`README.md`、`docs/customization.md`、`docs/images/`）**：
     - 撰写自包含中文 `README.md`，覆盖分层边界、一期能力清单、9 张真机/模拟器界面样式实拍展示、AAR 完整传递依赖清单、Composite Build / AAR 集成方式、5 分钟快速上手（含 `setDataSyncType` 配置、Compose 挂载与 Fragment/`ComposeView` 桥接）、导航与事件监听及常见问题排障；
     - 撰写自包含中文 `docs/customization.md`，覆盖五档 UI 与四档行为自定义速查、翡翠绿主题 Token、菜单动作定制与自定义呈现器、`@Composable` 与 `AndroidView` 局部插槽、位置静态地图卡片收发双方向完整代码案例、Op 介入/意图改绑/流程编排/数据层写入及 `EmKitPlugin` 插件开发与冲突治理。
  4. **内嵌完整 Android 示例工程（`demo/`）并补充运行指南**：
     - 将独立 `android-demo` 工程源码与 Gradle 配置迁移合并至本仓库 `demo/` 目录（排除 `.git`、构建产物与本地配置），`demo/settings.gradle.kts` 通过 `includeBuild("..")` 本地集成 `:emkit`，保持根目录 `settings.gradle.kts` 仅构建 `:emkit` 以确保 AAR 产物彻底隔离；
     - 更新 `.gitignore` 忽略 `demo/.gradle/`、`demo/.kotlin/`、`demo/build/`、`demo/app/build/`、`demo/local.properties`；
     - 在 `README.md` 新增「运行本仓库 Demo 与配套 AppServer」章节，说明 `demo/` 编译运行方式、模拟器 `http://10.0.2.2:3000` / `adb reverse tcp:3000 tcp:3000` 网络配置以及配套服务端仓库 `https://github.com/Easemob-Community/server-demo` 的 3 步本地启动方式。

## [0.2.4] - 2026-12-20

- **修改人**：dujiepeng
- **修改时间**：2026-12-20
- **修改版本**：`0.2.4`
- **修改内容**：
  1. **通讯录中文拼音 A–Z / `#` 分组排序与右侧滑动字母索引栏（`ContactIndexHelper.kt`、`ContactScreens.kt`）**：
     - 新增 `ContactIndexHelper`，支持 API 29+ 系统 ICU `Transliterator("Han-Latin; Latin-ASCII")` 拼音提取与 GB2312 一级汉字区位码/高频姓氏多音字映射表回退，英文归一化为大写 `A`–`Z`，其余归入 `#`，优先使用 `nickname` 无则回退 `userId`；
     - 改造 `ContactListScreen`，保留顶部搜索栏、「新的朋友」与「我的群聊」入口，下方好友列表按浅灰底色大写字母分组头渲染；
     - 列表右侧叠加竖排 `A–Z #` 字母索引栏，通过 `pointerInput` 支持点击与垂直拖拽连续滚动定位 `LazyColumn`，选中字母以翡翠绿 `#0E8A78` 高亮，按住/滑动时屏幕中央弹出半透明圆形大号字母气泡，松手消失。
  2. **对齐底部导航栏图标（`EmKitHomeScreen.kt`）**：
     - 将「消息」Tab 图标由信封图标替换为标准对话气泡图标（选中实心 / 未选中描边），将「通讯录」Tab 图标替换为双人图标（选中实心 / 未选中描边），「我的」Tab 同步支持实心/描边双态，与 Flutter/iOS/鸿蒙端视觉对齐。
  3. **补充 JVM 单元测试（`ContactIndexHelperTest.kt`）**：
     - 覆盖中文姓名、英文大小写、数字/符号 `#`、昵称回退及 A–Z / `#` 分组排序校验。

## [0.2.3] - 2026-12-20

- **修改人**：dujiepeng
- **修改时间**：2026-12-20
- **修改版本**：`0.2.3`
- **修改内容**：
  1. **统一底部输入栏图标尺寸与多行底对齐（`ChatScreen.kt`）**：
     - 将语音/键盘切换按钮升级为 `24.dp` 自定义矢量图标，与表情（`24.dp`）、加号（`24.dp`）视觉尺寸统一，按钮触控容器统一 `36.dp`；
     - 底部输入栏 `Row` 改为 `verticalAlignment = Alignment.Bottom`，多行输入增高至最多 4 行时所有按钮稳稳底对齐。
  2. **文件卡片区分收发方文案（`ChatScreen.kt`）**：
     - 发送方上传中展示「上传中 xx%」+ 线性进度条，发送完成后展示「已上传」，失败展示「上传失败」；
     - 接收方展示「点击下载 / 下载中 xx%（带线性进度条）/ 已下载」。
  3. **全附件消息补齐发送上传实时进度（`DataLayer.kt`、`EmKitSdk.kt`、`ChatScreen.kt`）**：
     - 在 `DataLayer` 新增 `uploadProgressFlow: StateFlow<Map<String, Int>>` 及 `updateUploadProgress` / `clearUploadProgress`；
     - 在 `EmKitSdk` 的 `Ops.messageSend` 与 `Ops.messageResend` 的 `EMCallBack.onProgress` 中实时透传 `0..100` 上传进度，并在 `onSuccess` / `onError` 自动清理；
     - 在 `ImageMessageBubble`、`VideoMessageBubble`、`FileMessageBubble`、`VoiceMessageBubble` 中全面展示实时上传与下载进度，并补充 `DataLayer` 上传进度单元测试。

## [0.2.2] - 2026-12-20

- **修改人**：dujiepeng
- **修改时间**：2026-12-20
- **修改版本**：`0.2.2`
- **修改内容**：
  1. **居中时间分组条（`ChatScreen.kt`、`EmKitTheme.kt`）**：
     - 移除每条消息气泡下方的重复时间戳，改为相邻消息间隔超过 5 分钟（300 秒）或首条消息时渲染一条居中时间分组标签（支持当天 `HH:mm`、昨天 `昨天 HH:mm`、近 7 天 `星期X HH:mm`、更早 `M月d日 HH:mm`）。
  2. **微信风视频三态气泡（`ChatScreen.kt`、`EmKitSdk.kt`、`DataLayer.kt`、`AndroidManifest.xml`）**：
     - 全新圆角视频封面缩略图卡片 + 底部半透明渐变 + 右下角格式化时长 `M:SS`；
     - 发送方或本地已存在视频显示中央白色播放按钮（通过内置 `FileProvider` 安全拉起系统视频播放器）；接收方未下载显示中央下载按钮，点击调用 `EmKitSdk.downloadAttachment(messageId, onProgress)` 实时回调 0..100 进度并展示环形进度条与百分比，下载完成后自动回写 `DataLayer` 切换至播放态。
  3. **微信风纯白圆角文件卡片（`ChatScreen.kt`）**：
     - 左侧展示最多 2 行文件名、格式化文件大小、下载状态及下载中实时线性进度条；右侧展示按扩展名着色的文档徽标（PDF/DOC/XLS/PPT/ZIP/音频/代码等），支持一键下载与系统文档预览。
  4. **纯净圆角图片气泡（`ChatScreen.kt`）**：
     - 移除外层多余绿/白气泡边框与文本后缀，呈现干净圆角图片卡片，支持本地采样与远程缩略图/原图异步内存缓存加载。
  5. **微信风语音条与声波律动动画（`ChatScreen.kt`）**：
     - 宽度随语音秒数弹性伸展 + `Canvas` 绘制三道声波弧线（播放期间 `1→2→3` 逐级律动动画）+ 秒数显示 `3"`；点击自动下载并用 `MediaPlayer` 播放，播完或离开页面自动释放资源并停止动画。
  6. **自定义消息渲染器交互修复与单元测试**：
     - 修复注册全局自定义消息渲染器（如位置地图卡片）后点击未触发 `Ops.locationView` 的问题；补充时间分组与格式化单元测试。

## [0.2.1] - 2026-12-20

- **修改人**：dujiepeng
- **修改时间**：2026-12-20
- **修改版本**：`0.2.1`
- **修改内容**：
  1. **打通聊天页 7 类消息完整附件选择与真实上传发送链路（`ChatScreen.kt`）**：
     - 接入 Android SAF 系统选择器（`ActivityResultContracts.OpenDocument`），支持相册选图、视频选择、文件选择与音频文件选择，自动拷贝至应用缓存目录保留真实文件名并调用 `Ops.messageSend` 上传发送，同时保持宿主/插件覆盖 `mediaPickImage` / `mediaPickVideo` / `filePick` / `voiceRecord` 的优先级兼容；
     - 新增音视频元数据提取（`MediaMetadataRetriever`），自动读取真实音视频时长并为视频生成首帧缩略图；
     - 新增名片选择弹窗（整合好友、已缓存用户、当前对话方及手动输入 userId），修复无好友时发送名片静默失败问题；
     - 增强图片消息气泡本地缩略图采样渲染（`BitmapFactory` 防 OOM）。
  2. **加固视频消息发送与内置名片兜底（`EmKitSdk.kt`、`BuiltinPlugins.kt`）**：
     - `EmKitSdk.buildSdkMessage` 在发送视频消息且未提供有效缩略图时自动抽取首帧本地缩略图，并补充发送成功/失败结构化日志；
     - `BuiltinCardPlugin` 在联系人列表为空时回退至已缓存用户，避免空列表抛异常。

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
