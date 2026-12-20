# 环信 UIKit 5.x for Android（`emkit`）

面向 Android 开发者的环信 IM UI 组件库，基于 **Kotlin** 与 **Jetpack Compose** 从头自研，封装 **环信 Android SDK 5.x（`io.hyphenate:hyphenate-chat`）**，同时提供 **Fragment / `ComposeView` 桥接**以无缝兼容传统 View 体系项目。

- **当前版本**：`0.3.0`（二期正式版，语义化版本管理）
- **Maven 坐标**：
  - 核心库：`io.github.easemobcommunity:emkit:0.3.0`
  - 表情回应插件：`io.github.easemobcommunity:emkit-reaction:0.3.0`
  - 群话题插件：`io.github.easemobcommunity:emkit-thread:0.3.0`
  - 消息翻译插件：`io.github.easemobcommunity:emkit-translate:0.3.0`
- **最低系统支持**：`minSdk = 21`（Android 5.0+），`compileSdk = 35`，JVM Target `17`
- **视觉体系**：翡翠绿 `#0E8A78` 品牌色板、圆角彩色首字母头像、微信风富媒体气泡与通讯录中文拼音 A–Z 侧滑索引

---

## 目录

- [分层边界与设计原则](#分层边界与设计原则)
- [一期能力清单](#一期能力清单)
- [界面样式实拍展示](#界面样式实拍展示)
- [环境与依赖要求](#环境与依赖要求)
- [安装与集成方式](#安装与集成方式)
- [5 分钟快速上手](#5-分钟快速上手)
- [运行本仓库 Demo 与配套 AppServer](#运行本仓库-demo-与配套-appserver)
- [导航与页面嵌入说明](#导航与页面嵌入说明)
- [事件监听与宿主反馈](#事件监听与宿主反馈)
- [常见问题排障](#常见问题排障)
- [文档导航](#文档导航)

---

## 分层边界与设计原则

`emkit` 严格遵循单向依赖与职责分离原则：

```text
环信 Android SDK 5.x (io.hyphenate:hyphenate-chat)
        ↓
  环信 UIKit (io.github.easemobcommunity:emkit)
        ↓
  宿主 App / Demo（对接业务 AppServer）
```

- **UIKit 只和环信 SDK 打交道**：所有 SDK 调用以及会话、消息、联系人、好友申请、群组、群成员、用户资料和附件上传进度均由内存数据层 `DataLayer`（`StateFlow`）统一维护；UIKit 不发起任何业务 AppServer 请求。
- **业务与鉴权回调由宿主提供**：宿主通过 `KitConfig.tokenProvider` 提供登录与续期 Token，通过 `KitConfig.userProvider` 按需批量补充昵称与头像。
- **初始化由宿主完成**：AppKey、私有化地址、推送、数据同步策略（`setDataSyncType`）等 SDK 参数全部由宿主传给 `EMClient.getInstance().init(...)`，UIKit 通过 `EmKitSdk.setup(emClient, config)` 接入已初始化的客户端。
- **所有 SDK 操作均可拦截与替换**：每个业务操作均为强类型命名操作（`Op<I, O>`），宿主可通过 `on`、`intercept`、`override` 随时介入，例如将用户搜索（`Ops.contactSearchUser`）替换为业务服务端真模糊搜索。
- **反馈交给宿主**：UIKit 不直接弹出 `Toast`，而是通过全局事件总线发出 `feature.unavailable`、`feature.custom`、`feedback`、`op.started`、`op.finished` 等事件交由宿主统一呈现。

---

## 一期能力清单

| 模块 | 已交付能力 |
| --- | --- |
| **三 Tab 主框架** | `EmKitHomeScreen` 内置「消息」「通讯录」「我的」三 Tab，实时聚合消息总未读数与好友申请红点，支持宿主通过 `profileTabContent` 注入业务「我的」页面 |
| **会话列表** | 置顶浅绿底 `#EDF3F1`、未读红点角标（`99+`）、免打扰标识、本地搜索、`+` 快捷菜单（发起群聊/添加好友）、长按菜单（置顶/免打扰/清空/删除含二次确认） |
| **单聊与群聊** | 居中时间分组条（当天 / 昨天 / 星期X / M月d日）、`imePadding` 键盘避让、长按消息菜单（复制/撤回/删除及后续期占位入口）、4×2 分页加号面板 |
| **7 类常用消息** | 文字、图片（纯净圆角 + 本地采样防 OOM）、语音（弹性宽度 + 三道声波律动动画 + `MediaPlayer` 播放）、视频（封面缩略图 + `M:SS` 时长 + 下载/播放三态 + 内置 `FileProvider` 安全播放）、文件（按扩展名着色徽标 + 收发双态文案）、位置（内置示例坐标 + 支持自定义静态地图卡片）、名片（好友/缓存用户/手输选择弹窗） |
| **微信风富媒体双进度** | 发送方全附件（图片/视频/文件/语音）实时 `0..100%` 上传进度（由 `DataLayer.uploadProgressFlow` 驱动）；接收方视频/文件/语音点击按需下载并展示环形/线性实时下载进度 |
| **通讯录与好友申请** | 中文拼音 A–Z / `#` 自动分组排序（API 29+ ICU 拼音 + 低版本 GB2312 / 高频姓氏回退）、右侧竖排滑动字母索引栏与居中大号字母气泡、好友申请列表（附言展示与同意/拒绝）、添加好友页（支持覆盖为业务真模糊搜索） |
| **群组管理** | 群列表、多选好友建群、群详情、群成员列表、修改群资料、邀请/移除成员、设置管理员、转让群主、退群与解散群（危险操作均配二次确认） |
| **二期内置插件（默认加载）** | 引用回复（`builtin.quote`）、己方文本编辑（`builtin.edit`）、会话消息置顶与列表页（`builtin.pin`）、单条/逐条/合并转发与多选工具栏及聊天记录详情页（`builtin.forward`）、消息举报（`builtin.report`） |
| **二期独立外部插件 AAR** | `:emkit-reaction`（表情回应胶囊与成员详情）、`:emkit-thread`（群话题入口条、列表页与话题聊天页）、`:emkit-translate`（消息翻译卡片与自定义 `translateProvider`） |
| **后续期入口预留** | 音视频通话、语音转文字、快捷回复等入口继续保留，未接入时点击发出 `EventNames.FEATURE_UNAVAILABLE` 事件由宿主提示 |

---

## 界面样式实拍展示

以下截图均来自基于 `emkit 0.2.5` 与环信 Android SDK `5.2.1` 运行的真实客户端界面：

| 登录与注册（宿主接入示例） | 添加好友（真模糊搜索与附言） | 通讯录（拼音 A–Z 侧滑索引） |
| :---: | :---: | :---: |
| <img src="./docs/images/01_login.png" width="220" alt="登录与注册" /> | <img src="./docs/images/02_add_contact.png" width="220" alt="添加好友" /> | <img src="./docs/images/03_contacts.png" width="220" alt="通讯录" /> |
| 宿主业务登录页接入 `EmKitSdk.login`，支持记住登录态自动恢复 | 覆盖 `Ops.contactSearchUser` 实现真模糊搜索并发送验证附言 | 中文姓名自动按拼音 A–Z / `#` 分组，右侧支持滑动索引与居中气泡 |

| 我的群聊 | 会话列表 | 聊天会话（单聊 / 群聊） |
| :---: | :---: | :---: |
| <img src="./docs/images/04_groups.png" width="220" alt="我的群聊" /> | <img src="./docs/images/05_conversations.png" width="220" alt="会话列表" /> | <img src="./docs/images/06_chat.png" width="220" alt="聊天会话" /> |
| 展示已加入群组，支持一键发起新群聊与进入群聊 | 置顶浅绿底、未读红点角标、顶部搜索与 `+` 快捷菜单 | 居中时间分组条、翡翠绿/纯白气泡、语音/表情/加号输入栏 |

| 群详情与成员管理 | 加号 4×2 扩展面板 | 富媒体消息与地图卡片 |
| :---: | :---: | :---: |
| <img src="./docs/images/07_group_detail.png" width="220" alt="群详情" /> | <img src="./docs/images/08_chat_plus.png" width="220" alt="加号扩展面板" /> | <img src="./docs/images/09_rich_messages.png" width="220" alt="富媒体消息" /> |
| 群信息编辑、成员管理、转让/退群/解散（含二次确认） | 4×2 纯白圆角图标网格，覆盖一期附件能力与后续期占位入口 | 图片、语音声波、视频三态、文件卡片、位置地图卡片与名片 |

| [二期] 高阶消息综合态 | [二期] 多选与批量转发 | [二期] 合并转发详情页 |
| :---: | :---: | :---: |
| <img src="./docs/images/10_phase2_chat.png" width="220" alt="二期高阶消息综合态" /> | <img src="./docs/images/11_phase2_multiselect.png" width="220" alt="二期多选模式" /> | <img src="./docs/images/12_phase2_combine_detail.png" width="220" alt="二期合并转发详情页" /> |
| 置顶横幅、引用回复、已编辑标注、表情回应胶囊、译文卡片与合并转发卡片 | 左侧复选框勾选态与底部逐条转发 / 合并转发 / 批量删除工具栏 | `CombineDetailScreen` 完整展示合并转发聊天记录子消息 |

---

## 环境与依赖要求

### 构建环境

| 项目 | 推荐 / 要求版本 |
| --- | --- |
| Android Gradle Plugin（AGP） | `8.7.3` |
| Gradle | `8.10.2` |
| Kotlin & Compose Compiler Plugin | `2.0.21` |
| JDK | `17` |
| `compileSdk` / `minSdk` | `35` / `21` |

### AAR 所需全部传递依赖（务必逐条引入）

> [!IMPORTANT]
> `emkit` 仅以 **本地工程（Composite Build）** 或 **独立 AAR** 形式分发，不发布至 Maven Central / JitPack。由于独立 AAR **不携带传递依赖**，采用 AAR 方式集成时，宿主模块的 `build.gradle.kts` **必须**完整声明以下全部依赖：

```kotlin
dependencies {
    // 1. 环信 Android SDK 5.x（由宿主直接从 Maven Central 引入）
    implementation("io.hyphenate:hyphenate-chat:5.2.1")

    // 2. AndroidX Core & AppCompat
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")

    // 3. Lifecycle / ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-savedstate:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")

    // 4. Activity / Fragment
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.fragment:fragment-ktx:1.8.5")

    // 5. Jetpack Compose（使用 BOM 统一版本）
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.runtime:runtime")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // 6. Kotlin Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
```

### 清单权限与 FileProvider 说明

`emkit` 的 `AndroidManifest.xml` 已自动合并以下声明，宿主无需重复添加：

- `android.permission.INTERNET`、`android.permission.ACCESS_NETWORK_STATE`
- 容器页 `io.github.easemobcommunity.emkit.ui.KitActivity`（`launchMode="standard"`）
- 内置 `androidx.core.content.FileProvider`（`authorities="${applicationId}.emkit.fileprovider"`），用于安全拉起系统播放器/文档应用查看已下载的视频与文件附件。

---

## 安装与集成方式

`emkit` 不发布到 Maven Central 或 JitPack，支持以下三种集成方式：

### 方式一：本地 Composite Build（推荐，适合源码联调）

将本仓库克隆到宿主项目同级目录后，在宿主项目根目录的 `settings.gradle.kts` 中加入：

```kotlin
includeBuild("../easemob-uikit-Android5.x") {
    dependencySubstitution {
        substitute(module("io.github.easemobcommunity:emkit")).using(project(":emkit"))
        substitute(module("io.github.easemobcommunity:emkit-reaction")).using(project(":emkit-reaction"))
        substitute(module("io.github.easemobcommunity:emkit-thread")).using(project(":emkit-thread"))
        substitute(module("io.github.easemobcommunity:emkit-translate")).using(project(":emkit-translate"))
    }
}
```

然后在宿主的 `app/build.gradle.kts` 中按需引入核心库与插件依赖（Composite Build 会自动解析传递依赖）：

```kotlin
dependencies {
    implementation("io.hyphenate:hyphenate-chat:5.2.1")
    implementation("io.github.easemobcommunity:emkit:0.3.0")
    // 按需引入独立二期外部插件
    implementation("io.github.easemobcommunity:emkit-reaction:0.3.0")
    implementation("io.github.easemobcommunity:emkit-thread:0.3.0")
    implementation("io.github.easemobcommunity:emkit-translate:0.3.0")
}
```

### 方式二：GitHub Release AAR 集成

1. 前往本仓库 GitHub Releases 页面，下载对应版本（如 Tag `0.2.5`）附带的 `emkit-release.aar`（或在本仓库执行 `./gradlew :emkit:assembleRelease` 本地产出 `emkit/build/outputs/aar/emkit-release.aar`）。
2. 将 `emkit-release.aar` 放入宿主项目的 `app/libs/` 目录。
3. 在 `app/build.gradle.kts` 中引入该 AAR，并**逐条添加上方「AAR 所需全部传递依赖」中的所有库**：

```kotlin
dependencies {
    implementation(files("libs/emkit-release.aar"))

    // 必须补齐环信 SDK 与 AndroidX / Compose / Coroutines 传递依赖（见上一节完整清单）
    implementation("io.hyphenate:hyphenate-chat:5.2.1")
    // ... 其余依赖见「环境与依赖要求」
}
```

### 方式三：本地源码打包 AAR

```bash
cd easemob-uikit-Android5.x
./gradlew :emkit:assembleRelease
# 产物位于 emkit/build/outputs/aar/emkit-release.aar
```

---

## 5 分钟快速上手

### 第 1 步：在 `Application` 中初始化环信 SDK 并接入 `EmKitSdk`

> [!IMPORTANT]
> 环信 Android SDK 5.2.1 在新设备首次登录或清空本地数据库后，**必须显式调用 `setDataSyncType`** 开启会话、联系人与已加入群组同步，否则登录后本地好友列表为空。

```kotlin
package com.example.myapp

import android.app.Application
import com.hyphenate.chat.EMClient
import com.hyphenate.chat.EMOptions
import io.github.easemobcommunity.emkit.catalog.User
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import io.github.easemobcommunity.emkit.sdk.KitConfig
import java.util.EnumSet

class MyApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // 1. 初始化环信 Android SDK 5.x（全部 SDK 参数由宿主直接配置）
        val options = EMOptions().apply {
            setAppKey("your-org#your-app")
            setIncludeSendMessageInMessageListener(false)
            // 关键：显式开启会话、联系人、群组数据自动同步
            setDataSyncType(
                EnumSet.of(
                    EMOptions.EMDataSyncType.CONVERSATIONS,
                    EMOptions.EMDataSyncType.CONTACTS,
                    EMOptions.EMDataSyncType.JOINED_GROUPS
                )
            )
        }
        EMClient.getInstance().init(this, options)

        // 2. 接入环信 UIKit 5.x，集中注入 tokenProvider 与可选 userProvider
        EmKitSdk.setup(
            emClient = EMClient.getInstance(),
            cfg = KitConfig(
                tokenProvider = { userId ->
                    // 向你的业务 AppServer 请求该 userId 对应的环信 Token
                    MyApiClient.fetchEasemobToken(userId)
                },
                userProvider = { userIds ->
                    // 可选：向业务服务端批量拉取用户昵称与头像
                    MyApiClient.fetchUserProfiles(userIds).map { profile ->
                        User(
                            userId = profile.id,
                            nickname = profile.nickname,
                            avatarUrl = profile.avatarUrl
                        )
                    }
                }
            )
        )
    }
}
```

### 第 2 步：登录并在 Compose 中挂载主页

```kotlin
package com.example.myapp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeatureUnavailablePayload
import io.github.easemobcommunity.emkit.catalog.FeedbackPayload
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import io.github.easemobcommunity.emkit.ui.compose.EmKitHomeScreen
import io.github.easemobcommunity.emkit.ui.compose.EmKitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            var loggedIn by remember { mutableStateOf(false) }

            // 1. 触发登录（内部通过 tokenProvider 获取 Token 并自动处理续期与数据同步）
            LaunchedEffect(Unit) {
                runCatching { EmKitSdk.login("alice") }
                    .onSuccess { loggedIn = true }
            }

            // 2. 监听 UIKit 抛出的宿主反馈事件
            DisposableEffect(Unit) {
                val cancelUnavailable = EmKit.onEvent(EventNames.FEATURE_UNAVAILABLE) { payload ->
                    val feature = (payload as? FeatureUnavailablePayload)?.feature.orEmpty()
                    Toast.makeText(context, "功能暂未开放（$feature）", Toast.LENGTH_SHORT).show()
                }
                val cancelFeedback = EmKit.onEvent(EventNames.FEEDBACK) { payload ->
                    val key = (payload as? FeedbackPayload)?.messageKey.orEmpty()
                    val text = if (key == "copied") "已复制" else key
                    if (text.isNotBlank()) Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
                }
                onDispose {
                    cancelUnavailable()
                    cancelFeedback()
                }
            }

            // 3. 挂载开箱即用的三 Tab 主页
            EmKitTheme {
                if (loggedIn) {
                    EmKitHomeScreen(
                        modifier = Modifier.fillMaxSize(),
                        profileTabContent = {
                            // 注入宿主自定义的「我的」Tab（如个人资料编辑、退出登录等）
                            MyProfileScreen(onLogout = { loggedIn = false })
                        }
                    )
                }
            }
        }
    }
}
```

### 第 3 步（可选）：传统 View / Fragment 体系桥接接入

若宿主项目尚未全量迁移到 Compose，可直接使用 `io.github.easemobcommunity.emkit.ui.bridge` 提供的 `EmKitViewBridge` 或预置 Fragment：

```kotlin
import android.os.Bundle
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import io.github.easemobcommunity.emkit.catalog.ConversationType
import io.github.easemobcommunity.emkit.ui.bridge.EmChatFragment
import io.github.easemobcommunity.emkit.ui.bridge.EmConversationListFragment
import io.github.easemobcommunity.emkit.ui.bridge.EmKitViewBridge

class LegacyHostActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 方式 A：直接通过 EmKitViewBridge 创建一站式主页 ComposeView
        val homeView = EmKitViewBridge.createHomeView(this)
        setContentView(homeView)

        // 方式 B：在 FragmentContainerView 中按需嵌入单个页面 Fragment
        // val convFragment = EmConversationListFragment().apply {
        //     onConversationClick = { conv ->
        //         val chatFragment = EmChatFragment.newInstance(
        //             conversationId = conv.conversationId,
        //             conversationType = conv.type,
        //             title = conv.name
        //         )
        //         supportFragmentManager.beginTransaction()
        //             .replace(R.id.fragment_container, chatFragment)
        //             .addToBackStack("chat")
        //             .commit()
        //     }
        // }
        // supportFragmentManager.beginTransaction()
        //     .replace(R.id.fragment_container, convFragment)
        //     .commit()
    }
}
```

`EmKitViewBridge` 同时提供：
- `EmKitViewBridge.createHomeView(context)`
- `EmKitViewBridge.createConversationListView(context, onConversationClick, onCreateGroupClick)`
- `EmKitViewBridge.createChatView(context, conversationId, conversationType, title, onBack, onInfoClick)`
- 预置 Fragment：`EmConversationListFragment`、`EmChatFragment`、`EmContactListFragment`、`EmGroupListFragment`

---

## 运行本仓库 Demo 与配套 AppServer

本仓库的 [`demo/`](./demo) 目录内置了完整的 Android 集成示例工程（基于 Kotlin + Jetpack Compose），通过 `demo/settings.gradle.kts` 中的 `includeBuild("..")` 直接以 Composite Build 方式依赖本仓库的 `:emkit` 模块，且与根目录 `settings.gradle.kts`（仅构建 `:emkit`）隔离，不影响 `:emkit:assembleRelease` AAR 打包。

### 1. 启动配套 AppServer（`server-demo`）

Demo 的账号注册、密码登录、环信 IM Token 签发/续签、业务用户模糊搜索以及声网 RTC Token 签发均由配套服务端仓库 **[Easemob-Community/server-demo](https://github.com/Easemob-Community/server-demo)** 提供（Node.js + TypeScript + Express + SQLite，环信 Client Secret 仅保存在服务端）。

本地 3 步启动方式：

```bash
# 第 1 步：克隆仓库并准备环境变量（填入自己的环信 AppKey / Client ID / Client Secret 等）
git clone https://github.com/Easemob-Community/server-demo.git
cd server-demo
cp .env.example .env

# 第 2 步：安装依赖
npm install

# 第 3 步：启动开发服务（默认监听 http://localhost:3000）
npm run dev
```

### 2. 配置模拟器 / 真机网络与端口转发

- **Android 模拟器（默认开箱可用）**：`demo/app/src/main/java/com/easemob/demo/EasemobConfig.kt` 默认配置 `SERVER_BASE = "http://10.0.2.2:3000"`，模拟器可直接通过 `10.0.2.2` 访问宿主机 `localhost:3000`。
- **真机调试或使用 `localhost:3000`**：通过 ADB 反向端口转发将设备 `3000` 端口映射至宿主机：

```bash
adb reverse tcp:3000 tcp:3000
```

若使用 `adb reverse`，可将 `EasemobConfig.SERVER_BASE` 改为 `http://127.0.0.1:3000`；如需连接局域网机器，改为对应内网 IP（如 `http://192.168.x.x:3000`）即可。

### 3. 编译并运行 Demo

可使用 Android Studio 直接打开 `easemob-uikit-Android5.x/demo` 目录运行，或在命令行执行：

```bash
cd easemob-uikit-Android5.x/demo

# 编译 Debug APK（产物位于 demo/app/build/outputs/apk/debug/app-debug.apk）
./gradlew assembleDebug

# 直接安装到已连接的模拟器或真机
./gradlew installDebug
```

---

## 导航与页面嵌入说明

`emkit` 在 Android 端采用「**独立页面组件 + 流程容器 Activity**」双形态适配：

1. **Compose 页面直接嵌入**：
   - 使用 `EmKitHomeScreen` 一站式挂载时，内部通过 `BackHandler` 管理消息、聊天、好友申请、添加好友、新建群聊、群列表、用户详情、群详情、群成员页面栈，系统返回键自动逐级回退。
   - 也可单独组合 `ConversationListScreen`、`ChatScreen`、`ContactListScreen`、`GroupListScreen` 等独立页面，完全由宿主的 Navigation Compose 接管跳转。
2. **多步骤流程容器 `KitActivity` + `BaseStepFragment` 返回栈**：
   - 跨步骤流程由 `KitActivity`（`launchMode="standard"`）承载，内部按 Fragment 返回栈推入 `BaseStepFragment` 子类。
   - 每个步骤 Fragment 仅通过 `arguments` 持有 `sessionId`，业务数据实时读写 `EmKit.getSession(sessionId)`，屏幕旋转重建时无缝恢复；若进程被杀导致会话丢失，`KitActivity` 自动安全 `finish()` 返回宿主页面，不会崩溃或白屏。
   - 系统返回键与手势返回统一在 `BaseStepFragment.onViewCreated` 处拦截并转为 `PageResult.Back`，单一入口避免多套检测冲突。
3. **主题继承**：
   - `KitActivity` 在清单中默认使用 `@style/Theme.AppCompat.Light.NoActionBar`，宿主可在自身 `AndroidManifest.xml` 中通过 `tools:replace="android:theme"` 覆写为宿主主题；Compose 页面层则可通过外部 `MaterialTheme` 或 `EmKitColors` 定制色彩体系。

---

## 事件监听与宿主反馈

通过 `EmKit.onEvent(eventName) { payload -> ... }` 订阅全局事件（返回取消订阅函数，**登出时不会被 UIKit 自动清空**，生命周期由宿主自行管理）：

| 事件常量（`EventNames`） | Payload 类型 | 触发时机与宿主推荐处理 |
| --- | --- | --- |
| `EventNames.FEATURE_UNAVAILABLE` | `FeatureUnavailablePayload(feature)` | 点击后续期预留入口（如翻译、表情回应、多选转发、音视频通话等），宿主提示「功能暂未开放 / 下期见」 |
| `EventNames.FEATURE_CUSTOM` | `FeatureCustomPayload(actionId)` | 触发需要宿主或插件接入的占位能力（如默认 `location.view`） |
| `EventNames.FEEDBACK` | `FeedbackPayload(type, messageKey)` | 轻量用户反馈（如消息复制成功 `messageKey == "copied"`），由宿主弹 Toast / Snackbar |
| `EventNames.OP_STARTED` / `OP_FINISHED` | `OpStartedPayload` / `OpFinishedPayload(op, errorCode)` | 任意 `Op` 开始与结束（可用于全局埋点、加载态或错误日志采集） |
| `EventNames.CONNECTION_CHANGED` | `ConnectionChangedPayload(state)` | SDK 连接状态变更（也可通过 `EmKitSdk.onConnectionChanged` 订阅） |
| `EventNames.AUTH_TOKEN_WILL_EXPIRE` / `AUTH_TOKEN_EXPIRED` | `Unit` | Token 即将过期或已过期通知（`EmKitSdk` 同时会自动调用 `tokenProvider` 尝试续期） |

### 订阅流程生命周期事件（`flow.*`）

```kotlin
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.FlowEvent

EmKit.onFlowEvent { event ->
    when (event) {
        is FlowEvent.Completed -> { /* 流程正常完成：event.flowName, event.sessionId */ }
        is FlowEvent.Cancelled -> { /* 用户在首步返回取消流程 */ }
        is FlowEvent.Failed -> { /* 流程异常中断：event.error */ }
    }
}
```

### 附件上传与下载进度观察

- **上传进度**：发送图片、视频、文件、语音消息时，`EmKitSdk` 会将 `EMCallBack.onProgress` 实时写入 `DataLayer.uploadProgressFlow: StateFlow<Map<String, Int>>`（键为消息 `localId` / `messageId`，值 `0..100`），成功或失败后自动清理，内置气泡已自动绑定展示。
- **下载进度**：宿主或在自定义气泡中主动下载附件时，可直接调用：

```kotlin
val localPath = EmKitSdk.downloadAttachment(messageId = msg.messageId) { progress ->
    // 0..100 实时下载进度
}
```

下载完成后 `EmKitSdk` 会自动将最新 `localPath` 幂等回写 `DataLayer`，驱动界面刷新。

---

## 常见问题排障

### 1. 新设备首次登录或清缓存后，通讯录显示为空？

请检查初始化 `EMOptions` 时是否显式配置了 `setDataSyncType`：

```kotlin
options.setDataSyncType(
    EnumSet.of(
        EMOptions.EMDataSyncType.CONVERSATIONS,
        EMOptions.EMDataSyncType.CONTACTS,
        EMOptions.EMDataSyncType.JOINED_GROUPS
    )
)
```

环信 5.2.1 SDK 默认不会在新设备全量同步联系人，配置该选项后，SDK 在同步完成时会触发 `onDataSyncFinish(CONTACTS)`，`EmKitSdk` 监听到该回调后会自动拉取好友列表并分批同步服务端用户属性（昵称与头像），按中文拼音 A–Z 刷新通讯录。

### 2. AAR 集成编译报 `NoClassDefFoundError` 或找不到 Compose / Material3 类？

独立 AAR 不包含传递依赖，请核对宿主 `app/build.gradle.kts` 是否已完整添加 [AAR 所需全部传递依赖](#aar-所需全部传递依赖务必逐条引入) 中的全部条目，且已在 `android { buildFeatures { compose = true } }` 中开启 Compose 并应用 `org.jetbrains.kotlin.plugin.compose` 插件。

### 3. 点击群组相关功能或发送消息提示网络异常？

确认 App 已具备 `INTERNET` 与 `ACCESS_NETWORK_STATE` 权限（`emkit` 清单已声明，会自动合并），且测试环境 AppKey 与 REST/SDK 服务地址匹配。

### 4. 如何切换登录账号？

直接调用 `EmKitSdk.logout()` 再调用 `EmKitSdk.login(newUserId)`，或直接调用 `EmKitSdk.login(newUserId)`；`EmKitSdk` 会在切换用户时自动清空上一用户的 `DataLayer` 内存数据并通知所有已安装插件执行 `onLogout()` / `onLogin(userId)`。

---

## 文档导航

- **[自定义与扩展开发指南](./docs/customization.md)**：五档 UI 定制（主题、动作列表、`@Composable` 插槽与 View 嵌入）、消息管道中间件与全局位置地图卡片实战、Op 四档介入、路由与流程编排、插件开发与冲突治理。
- **[变更日志（CHANGELOG）](./CHANGELOG.md)**：各版本迭代记录与破坏性变更说明。
