# 环信 UIKit 5.x for Android 自定义与扩展指南

本文档面向需要深度定制视觉样式、交互菜单、局部 UI、业务流程或开发独立插件的 Android 开发者。所有示例代码均基于 `io.github.easemobcommunity:emkit:0.3.3` 真实公开 API 编写。

---

## 自定义能力速查表

### 五档 UI 定制（由浅到深）

| 档位 | 定制范围 | 核心 API / 方式 | 典型场景 |
| --- | --- | --- | --- |
| **第 1 档** | 主题与色板 Token | `EmKitColors` / 外部 `MaterialTheme` | 替换品牌主色（默认翡翠绿 `#0E8A78`）、背景与文字色 |
| **第 2 档** | 内置交互配置与入口 | `KitConfig` / `EmKitHomeScreen(profileTabContent)` | 注入业务「我的」Tab、集中配置 Provider 与插件 |
| **第 3 档** | 菜单与动作列表定制 | `EmKit.customizeActions(listId) { defaults -> ... }` | 增删、排序、改文案或隐藏加号面板 / 长按菜单项 |
| **第 4 档** | 自定义动作呈现器 | `EmKit.resolveActions(listId, defaults)` + 宿主自绘容器 | 将内置动作列表交由宿主弹窗/气泡菜单/底部面板渲染 |
| **第 5 档** | 局部插槽与整页替换 | `EmKit.registerSlot` / `EmKit.registerMessageRenderer` / 独立页面组合 | 在聊天顶部加横幅、气泡下方加状态栏、替换整类消息气泡或整个页面 |

### 四档行为与数据介入（由浅到深）

| 档位 | 介入方式 | 核心 API | 典型场景 |
| --- | --- | --- | --- |
| **第 1 档** | 仅观察结果 | `EmKit.on(op) { input, output -> ... }` | 埋点统计、建群/发消息后同步通知业务模块 |
| **第 2 档** | 洋葱式拦截 | `EmKit.intercept(op) { input, next -> ... }` | 参数校验、敏感词拦截、前置弹窗确认、改写返回结果 |
| **第 3 档** | 完全替换实现 | `EmKit.override(op) { input, ctx -> ... }` | 用业务 AppServer 接口替代环信默认实现（如真模糊搜索） |
| **第 4 档** | 意图改绑与流程编排 | `EmKit.intents.bind` / `EmKit.flows.*` / `EmKitPlugin` | 替换页面跳转路由、在多步流程中插入自定义步骤、封装独立插件 |

---

## 第 1–2 档：主题 Token 与内置交互配置

### 1.1 主题色板 Token（`EmKitColors`）

`emkit` 默认采用翡翠绿视觉体系，所有设计 Token 集中定义在 `io.github.easemobcommunity.emkit.ui.compose.EmKitColors`：

| Token | 默认色值 | 用途说明 |
| --- | --- | --- |
| `EmKitColors.Brand` | `#0E8A78` | 翡翠绿主品牌色（己方气泡、选中 Tab、索引栏高亮、主按钮） |
| `EmKitColors.BrandSoft` | `#EDF3F1` | 翡翠绿柔底（置顶会话底色、选中胶囊背景） |
| `EmKitColors.BrandAccentSoft` | `#D9ECE8` | 翡翠绿浅强调底（`primaryContainer`） |
| `EmKitColors.Background` | `#F2F5F4` | 浅灰绿页面背景 |
| `EmKitColors.Surface` | `#FFFFFF` | 纯白卡片、顶栏与底栏表面 |
| `EmKitColors.Ink` | `#16201E` | 深绿黑主正文 |
| `EmKitColors.Muted` | `#7E8C88` | 辅助灰次级文字 |
| `EmKitColors.Line` | `#E4E9E7` | 分割线与卡片描边 |
| `EmKitColors.Badge` | `#E5484D` | 未读红点与危险操作警示色 |
| `EmKitColors.Amber` / `Indigo` / `Rose` / `Teal` / `Olive` | 辅助功能色 | 彩色首字母头像与入口图标底色 |

`EmKitTheme` 基于 Material 3 `lightColorScheme` 构建，并通过 `LocalEmKitTheme` 向下传递 `EmKitThemeTokens`；宿主可传入自定义 `EmKitThemeTokens` 一键覆写品牌主色与气泡圆角：

```kotlin
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.easemobcommunity.emkit.ui.compose.EmKitHomeScreen
import io.github.easemobcommunity.emkit.ui.compose.EmKitTheme
import io.github.easemobcommunity.emkit.ui.compose.EmKitThemeTokens

// 第 1 档：覆写品牌主色为深海蓝 #2563EB，气泡圆角 14dp
val brandTokens = EmKitThemeTokens(
    brand = Color(0xFF2563EB),
    brandSoft = Color(0xFFEFF6FF),
    brandAccentSoft = Color(0xFFDBEAFE),
    bubbleCornerRadius = 14.dp
)

EmKitTheme(tokens = brandTokens) {
    EmKitHomeScreen()
}
```

**默认翡翠绿 vs 品牌深海蓝主题覆写效果对比：**

| 默认主题（翡翠绿 `#0E8A78`） | 品牌覆写主题（深海蓝 `#2563EB` + 14dp 圆角） |
| :---: | :---: |
| <img src="images/06_chat.png" width="260" /> | <img src="images/custom/custom_01_theme_brand.png" width="260" /> |

### 1.2 集中配置与「我的」Tab 注入

所有全局配置均在 `EmKitSdk.setup(emClient, KitConfig(...))` 一次性注入，不散落在静态全局变量中：

```kotlin
EmKitSdk.setup(
    emClient = EMClient.getInstance(),
    cfg = KitConfig(
        tokenProvider = { userId -> MyApiClient.fetchEasemobToken(userId) },
        userProvider = { userIds -> MyApiClient.fetchUsers(userIds) },
        plugins = listOf(MyAmapLocationPlugin(apiKey = "YOUR_AMAP_KEY")),
        extras = mapOf("env" to "prod")
    )
)
```

在页面挂载处通过 `EmKitHomeScreen(profileTabContent = { ... })` 替换底部「我的」Tab 内容；也可按需单独嵌入 `ConversationListScreen`、`ChatScreen`、`ContactListScreen`、`GroupListScreen`，完全交由宿主路由控制。

---

## 第 3–4 档：菜单动作定制与自定义呈现器

### 3.1 统一动作模型（`EmAction`）

六端所有菜单项均采用统一的 `EmAction` 结构：

```kotlin
data class EmAction(
    val id: String,
    val label: String,
    val icon: String? = null,
    val style: EmActionStyle = EmActionStyle.DEFAULT,          // DEFAULT / DESTRUCTIVE / PRIMARY / DISABLED
    val subtitle: String? = null,
    val badge: String? = null,
    val placement: EmActionPlacement = EmActionPlacement.MENU, // MENU / LEADING_SWIPE / TRAILING_SWIPE / HEADER
    val visible: Boolean = true,
    val perform: () -> Unit = {}
)
```

### 3.2 定制内置动作列表（`EmKit.customizeActions`）

支持的内置菜单列表 ID 定义在 `io.github.easemobcommunity.emkit.catalog.ActionListIds`：

- `ActionListIds.COMPOSER_PLUS`：聊天页底部加号 4×2 扩展面板
- `ActionListIds.MESSAGE_LONG_PRESS`：消息长按操作菜单
- `ActionListIds.CONVERSATION_LONG_PRESS`：会话列表长按菜单
- `ActionListIds.CONVERSATION_SWIPE`：会话列表侧滑动作
- `ActionListIds.CHAT_HEADER_ACTIONS`：聊天页标题栏操作
- `ActionListIds.USER_PROFILE_ACTIONS`：用户资料页条目
- `ActionListIds.GROUP_DETAIL_ACTIONS`：群详情页条目
- `ActionListIds.GROUP_MEMBER_ACTIONS`：群成员操作菜单

**示例：在加号面板中隐藏占位项，并追加自定义「发红包」入口**

```kotlin
import io.github.easemobcommunity.emkit.catalog.ActionListIds
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeedbackPayload
import io.github.easemobcommunity.emkit.core.EmAction
import io.github.easemobcommunity.emkit.core.EmActionStyle
import io.github.easemobcommunity.emkit.core.EmKit

// 在 EmKitSdk.setup(...) 之后注册（宿主配置优先级最高）
EmKit.customizeActions(ActionListIds.COMPOSER_PLUS) { defaults ->
    val filtered = defaults.filterNot {
        it.id == ComposerPlusActions.CALL_AUDIO || it.id == ComposerPlusActions.CALL_VIDEO
    }
    filtered + listOf(
        EmAction(
            id = "host.redPacket",
            label = "红包",
            icon = "red_packet",
            style = EmActionStyle.PRIMARY,
            perform = {
                EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("info", "打开业务红包页"))
            }
        ),
        EmAction(
            id = "host.orderCard",
            label = "订单卡片",
            style = EmActionStyle.DEFAULT,
            perform = {
                EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("info", "选择订单发送"))
            }
        )
    )
}
```

**默认加号面板 vs 定制加号面板效果对比：**

| 默认加号面板 | 隐藏音视频 + 追加自定义业务按钮 |
| :---: | :---: |
| <img src="images/08_chat_plus.png" width="260" /> | <img src="images/custom/custom_02_plus_actions.png" width="260" /> |

### 3.3 自定义动作呈现器（`EmKit.resolveActions`）

当你希望完全接管菜单的视觉呈现（例如改用自研圆角底部面板或悬浮气泡菜单），但仍复用 UIKit 与各插件合并后的动作列表与业务逻辑时，可调用 `EmKit.resolveActions(listId, defaults)` 获取最终可见动作列表，在宿主自绘容器中渲染并在点击时调用 `action.perform()`：

```kotlin
@Composable
fun HostBottomActionSheet(
    listId: String,
    defaultActions: List<EmAction>,
    onDismiss: () -> Unit
) {
    // 自动合并所有插件与宿主 customizeActions，并过滤 visible == false 的条目
    val finalActions = remember(listId, defaultActions) {
        EmKit.resolveActions(listId, defaultActions)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        finalActions.forEach { action ->
            ListItem(
                headlineContent = {
                    Text(
                        text = action.label,
                        color = if (action.style == EmActionStyle.DESTRUCTIVE) {
                            EmKitColors.Badge
                        } else {
                            EmKitColors.Ink
                        }
                    )
                },
                supportingContent = action.subtitle?.let { { Text(it) } },
                modifier = Modifier.clickable(enabled = action.style != EmActionStyle.DISABLED) {
                    onDismiss()
                    action.perform()
                }
            )
        }
    }
}
```

---

## 第 5 档：`@Composable` 局部插槽与整页替换

### 5.1 预留渲染插槽清单（`SlotIds`）

通过 `EmKit.registerSlot(slotId) { payload -> ... }` 可在内置页面的关键位置注入任意 `@Composable` 内容：

| 插槽常量（`SlotIds`） | 传入参数 `payload` 类型 | 渲染位置 |
| --- | --- | --- |
| `SlotIds.CHAT_BANNER` | `String`（`conversationId`） | 聊天页顶部标题栏下方（适合展示安全提示、客服公告、订单卡片） |
| `SlotIds.COMPOSER_TOP` | `String`（`conversationId`） | 底部输入栏上方（适合展示快捷回复条、引用预览） |
| `SlotIds.COMPOSER_BOTTOM` | `String`（`conversationId`） | 底部输入栏下方 |
| `SlotIds.MESSAGE_BUBBLE_TOP` | `Message` | 单条消息气泡上方 |
| `SlotIds.MESSAGE_BUBBLE_BOTTOM` | `Message` | 单条消息气泡下方（适合展示翻译译文、表情回应栏） |
| `SlotIds.MESSAGE_STATUS` | `Message` | 消息发送状态区域 |
| `SlotIds.CONVERSATION_ITEM_TRAILING` | `Conversation` | 会话列表项右侧尾部区域（适合展示业务标签或 VIP 徽标） |

**示例 1：在聊天页顶部注入纯 Compose 安全提示横幅**

```kotlin
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.SlotIds
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.ui.compose.EmKitColors

EmKit.registerSlot(SlotIds.CHAT_BANNER) { payload ->
    val conversationId = payload as? String ?: return@registerSlot
    Text(
        text = "安全提示：请勿在聊天（$conversationId）中轻信陌生人转账要求",
        color = EmKitColors.Amber,
        fontSize = 12.sp,
        modifier = Modifier
            .fillMaxWidth()
            .background(EmKitColors.BrandSoft)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}
```

**示例 2：View 体系项目通过 `AndroidView` 向插槽传入传统 XML / View**

```kotlin
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.SlotIds
import io.github.easemobcommunity.emkit.core.EmKit

EmKit.registerSlot(SlotIds.MESSAGE_BUBBLE_BOTTOM) { payload ->
    val msg = payload as? Message ?: return@registerSlot
    val tag = msg.ext["bizTag"] ?: return@registerSlot
    AndroidView(
        factory = { ctx ->
            TextView(ctx).apply {
                textSize = 11f
                setPadding(8, 4, 8, 4)
            }
        },
        update = { tv -> tv.text = "业务标签：$tag" },
        modifier = Modifier.fillMaxWidth()
    )
}
```

**默认聊天页 vs 注入顶部业务横幅与气泡底部业务标签插槽效果对比：**

| 默认聊天页 | 注入 `CHAT_BANNER` + `MESSAGE_BUBBLE_BOTTOM` 插槽 |
| :---: | :---: |
| <img src="images/06_chat.png" width="260" /> | <img src="images/custom/custom_03_slots.png" width="260" /> |

### 5.2 整页替换

- **Compose 路由替换**：直接使用独立的 `ConversationListScreen` / `ChatScreen` / `ContactListScreen` / `GroupListScreen`，在点击回调（如 `onConversationClick`、`onInfoClick`、`onAvatarClick`）中跳转到宿主自己的页面。
- **流程步骤页替换**：在 `KitActivity.stepFragments[stepId] = MyCustomStepFragment::class.java` 中注册继承自 `BaseStepFragment` 的自定义步骤页（详见下文「流程步骤编排」）。

---

## 消息管道中间件与全局消息渲染器实战

`emkit` 提供全局消息收发中间件（`addBeforeSendMiddleware` / `addAfterReceiveMiddleware`）与全局消息渲染器注册（`registerMessageRenderer`）：

- `addBeforeSendMiddleware`：发送前拦截，返回修改后的 `Message` 继续发送，返回 `null` 则取消发送。
- `addAfterReceiveMiddleware`：接收后拦截，返回修改后的 `Message` 写入数据层，返回 `null` 则静默过滤。
- `registerMessageRenderer(messageType)`：按 `MessageTypeIds`（如 `LOCATION`、`TEXT`、`IMAGE`、`USER_CARD` 等）全局注册一次，收发双方向统一生效。

### 端到端完整案例：位置消息静态地图卡片（收发双方向渲染）

以下示例完整展示如何在 `Application.onCreate()` 中：
1. 发送前与接收后自动为位置消息补充静态地图缩略图 URL（`ext["thumbnailUrl"]`）；
2. 通过 `EmKit.registerMessageRenderer(MessageTypeIds.LOCATION)` 全局替换为带地址标题与静态地图预览的卡片气泡（带 `LruCache` 内存缓存防列表滚动重复请求）；
3. 覆盖 `Ops.locationView` 处理用户点击地图卡片后的跳转或反馈。

```kotlin
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeedbackPayload
import io.github.easemobcommunity.emkit.catalog.Location
import io.github.easemobcommunity.emkit.catalog.LocationViewInput
import io.github.easemobcommunity.emkit.catalog.MessageType
import io.github.easemobcommunity.emkit.catalog.MessageTypeIds
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.core.EmKit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

// 1. 静态地图缩略图 URL 构造器（可替换为高德/腾讯静态图 API）
private fun buildStaticMapUrl(loc: Location): String {
    val encodedName = URLEncoder.encode(loc.name ?: "位置", "UTF-8")
    return "https://your-server.example.com/api/static-map?lat=${loc.latitude}&lng=${loc.longitude}&name=$encodedName"
}

// 2. 在 EmKitSdk.setup(...) 之后注册收发中间件 + 全局位置渲染器 + 点击查看动作
fun installLocationMapCardExtension() {
    // 发送前自动注入 ext["thumbnailUrl"]
    EmKit.addBeforeSendMiddleware { message ->
        if (message.type != MessageType.LOCATION || message.location == null) {
            return@addBeforeSendMiddleware message
        }
        val loc = message.location!!
        if (!message.ext["thumbnailUrl"].isNullOrBlank()) {
            return@addBeforeSendMiddleware message
        }
        message.copy(ext = message.ext + ("thumbnailUrl" to buildStaticMapUrl(loc)))
    }

    // 接收后若对端未携带缩略图，自动补全 ext["thumbnailUrl"]
    EmKit.addAfterReceiveMiddleware { message ->
        if (message.type != MessageType.LOCATION || message.location == null) {
            return@addAfterReceiveMiddleware message
        }
        val loc = message.location!!
        if (!message.ext["thumbnailUrl"].isNullOrBlank()) {
            return@addAfterReceiveMiddleware message
        }
        message.copy(ext = message.ext + ("thumbnailUrl" to buildStaticMapUrl(loc)))
    }

    // 全局注册位置消息渲染器（发送方与接收方气泡自动复用同一套卡片 UI）
    EmKit.registerMessageRenderer(MessageTypeIds.LOCATION) { message ->
        val loc = message.location ?: return@registerMessageRenderer
        val thumbUrl = message.ext["thumbnailUrl"]?.takeIf { it.isNotBlank() }
            ?: buildStaticMapUrl(loc)
        LocationStaticMapCard(
            title = loc.name ?: "位置",
            address = loc.address ?: String.format(Locale.US, "%.4f, %.4f", loc.latitude, loc.longitude),
            thumbnailUrl = thumbUrl
        )
    }

    // 覆盖点击位置卡片的行为（默认内置插件触发 feature.custom，这里替换为宿主导航或提示）
    EmKit.override(Ops.locationView) { input: LocationViewInput, _ ->
        val loc = input.location
        val summary = "${loc.name ?: "位置"} · ${loc.address.orEmpty()}"
        EmKit.emitEvent(EventNames.FEEDBACK, FeedbackPayload("info", summary))
    }
}

// 3. 内存缓存 + Compose 位置静态地图卡片
private val MapBitmapCache = LruCache<String, Bitmap>(24)

@Composable
private fun LocationStaticMapCard(
    title: String,
    address: String,
    thumbnailUrl: String
) {
    var mapBitmap by remember(thumbnailUrl) { mutableStateOf(MapBitmapCache.get(thumbnailUrl)) }

    LaunchedEffect(thumbnailUrl) {
        if (mapBitmap != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(thumbnailUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6_000
                    readTimeout = 6_000
                    instanceFollowRedirects = true
                }
                conn.inputStream.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
        if (loaded != null) {
            MapBitmapCache.put(thumbnailUrl, loaded)
            mapBitmap = loaded
        }
    }

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.8.dp, Color(0xFFE4E9E7)),
        modifier = Modifier.width(230.dp)
    ) {
        Column {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF16201E),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = address,
                    fontSize = 11.5.sp,
                    color = Color(0xFF7E8C88),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(Color(0xFFEDF3F1)),
                contentAlignment = Alignment.Center
            ) {
                if (mapBitmap != null) {
                    Image(
                        bitmap = mapBitmap!!.asImageBitmap(),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = "地图预览加载中",
                        fontSize = 11.5.sp,
                        color = Color(0xFF7E8C88)
                    )
                }
            }
        }
    }
}
```

**默认聊天页 vs 全局自定义位置静态地图卡片（收发双方向渲染）效果对比：**

| 默认聊天页 | 消息管道 + 全局位置静态地图卡片渲染器 |
| :---: | :---: |
| <img src="images/06_chat.png" width="260" /> | <img src="images/custom/custom_04_custom_renderer.png" width="260" /> |

---

## Op 介入、路由改绑、流程编排与数据层写入

### 1. Op 四档介入（`on` / `intercept` / `override`）

所有一期数据与交互操作常量均在 `io.github.easemobcommunity.emkit.catalog.Ops` 中定义（如 `Ops.authLogin`、`Ops.messageSend`、`Ops.contactSearchUser`、`Ops.groupCreate`、`Ops.locationPick` 等）。

```kotlin
import io.github.easemobcommunity.emkit.catalog.ContactSearchUserInput
import io.github.easemobcommunity.emkit.catalog.ContactSearchUserOutput
import io.github.easemobcommunity.emkit.catalog.GroupCreateInput
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.User
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer

// 观察（on）：建群成功后上报业务埋点
EmKit.on(Ops.groupCreate) { input, output ->
    Analytics.track("group_created", mapOf("groupId" to output.group.groupId, "name" to input.name))
}

// 洋葱式拦截（intercept）：建群前强制统一群名称前后去空格，并校验长度
EmKit.intercept(Ops.groupCreate) { input: GroupCreateInput, next ->
    val trimmed = input.name.trim()
    require(trimmed.length >= 2) { "群名称至少需要 2 个字符" }
    val output = next(input.copy(name = trimmed))
    // 建群完成后可同步业务服务端
    MyApiClient.syncGroupCreated(output.group.groupId, trimmed)
    output
}

// 完全替换（override）：对接业务 AppServer 实现真模糊搜索用户，并回写 DataLayer
EmKit.override(Ops.contactSearchUser) { input: ContactSearchUserInput, _ ->
    val keyword = input.keyword.trim()
    if (keyword.isEmpty()) {
        ContactSearchUserOutput(items = emptyList())
    } else {
        val users = MyApiClient.searchUsers(keyword).map {
            User(userId = it.id, nickname = it.nickname, avatarUrl = it.avatarUrl)
        }
        // 回写内存数据层，后续所有页面自动展示昵称与头像
        DataLayer.upsertUsers(users)
        ContactSearchUserOutput(items = users)
    }
}
```

### 2. 路由改绑（`EmKit.intents.bind`）

页面交互只发出命名意图（定义在 `io.github.easemobcommunity.emkit.catalog.Intents`），宿主可改绑任意意图交给自己的路由系统处理：

```kotlin
import android.content.Intent
import io.github.easemobcommunity.emkit.catalog.Intents
import io.github.easemobcommunity.emkit.core.EmKit

EmKit.intents.bind(Intents.groupMemberTap) { payload, context ->
    // 跳转到宿主自研的用户主页，携带当前页面 Context
    val intent = Intent(context, HostUserDetailActivity::class.java).apply {
        putExtra("userId", payload.userId)
        putExtra("groupId", payload.groupId)
    }
    context.startActivity(intent)
}
```

### 3. 流程步骤编排（`insertBefore` / `insertAfter` / `replace` / `remove`）与步骤结果回传

多步骤流程由 `EmFlow` 维护有序步骤列表（支持 `UiStep` 界面步骤与 `ActionStep` 异步业务步骤）：

```kotlin
import io.github.easemobcommunity.emkit.core.ActionStep
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.core.UiStep
import io.github.easemobcommunity.emkit.ui.BaseStepFragment
import io.github.easemobcommunity.emkit.ui.KitActivity

// 1. 注册自定义步骤页（继承 BaseStepFragment，完成时调用 submitOk()，返回自动映射为 PageResult.Back）
class RiskCheckStepFragment : BaseStepFragment() {
    override val stepId: String = "host.riskCheck"

    @androidx.compose.runtime.Composable
    override fun StepContent() {
        val targetUserId = flowSession?.data?.userId.orEmpty()
        // 宿主 UI 确认通过后调用 submitOk() 进入下一步
        HostRiskConfirmScreen(
            userId = targetUserId,
            onConfirm = { submitOk() }
        )
    }
}

KitActivity.stepFragments["host.riskCheck"] = RiskCheckStepFragment::class.java

// 2. 编辑 contactAdd 流程步骤（支持 insertBefore / insertAfter / replace / remove）
EmKit.flows.contactAdd.apply {
    insertBefore("send", UiStep("host.riskCheck"))
    insertAfter("send", ActionStep("host.auditLog") { session ->
        MyApiClient.logFriendRequestSent(
            targetUserId = session.data.userId,
            requestId = session.data.requestId
        )
    })
}
```

若宿主需要以非 `BaseStepFragment` 的独立页面（如自定义 Activity）承接某项选人/选位置操作并返回结果，可在 `EmKit.override(op)` 中使用 `suspendCancellableCoroutine` 封装标准 Android Activity Result 回调，正常完成时 `resume(output)`，取消时抛出取消异常即可与 `EmKit.run` 无缝衔接。

### 4. 主动写入内存数据层（`DataLayer.upsertUsers`）

当业务层从自有接口获取到用户昵称或头像（例如登录成功拉取个人资料、打开业务名片页等），可随时调用 `DataLayer.upsertUsers` 幂等写入：

```kotlin
import io.github.easemobcommunity.emkit.catalog.User
import io.github.easemobcommunity.emkit.sdk.DataLayer

DataLayer.upsertUsers(
    listOf(
        User(userId = "alice", nickname = "林知夏", avatarUrl = "https://cdn.example.com/alice.png"),
        User(userId = "bob", nickname = "陈远舟", avatarUrl = null)
    )
)
```

`DataLayer.upsertUsers` 写入用户缓存的同时会自动同步刷新已加载联系人列表中的对应资料，驱动会话列表、聊天页与通讯录拼音分组实时重绘。

---

## 插件开发与冲突治理

### 1. 插件接口（`EmKitPlugin`）

新能力（第三方地图、表情回应、翻译、音视频通话等）推荐封装为独立 `EmKitPlugin`，通过 `KitConfig.plugins` 显式注入：

- **加载顺序**：内置插件（`BuiltinPlugins.all()`）→ 宿主插件（按 `KitConfig.plugins` 列表顺序）→ 宿主后续直接调用的 `EmKit.override` / `intercept` / `customizeActions`（优先级最高）。
- **内置插件 ID（`BuiltinPluginIds`）**：
  - 一期：`LOCATION`（`builtin.location`）、`CARD`（`builtin.card`）、`FILE`（`builtin.file`）、`MEDIA`（`builtin.media`）、`VOICE`（`builtin.voice`）及通用插件 `builtin.common`。
  - 二期：`QUOTE`（`builtin.quote`）、`EDIT`（`builtin.edit`）、`PIN`（`builtin.pin`）、`FORWARD`（`builtin.forward`）、`REPORT`（`builtin.report`）。
- **官方独立外部插件 AAR**：
  - `io.github.easemobcommunity:emkit-reaction`（`ReactionPlugin`，`id = "plugin.reaction"`）：快捷表情栏、气泡下方回应胶囊与回应成员详情弹窗；
  - `io.github.easemobcommunity:emkit-thread`（`ThreadPlugin`，`id = "plugin.thread"`）：群消息话题入口条、群详情「群话题」入口、`ThreadListScreen` 与 `ThreadChatScreen`；
  - `io.github.easemobcommunity:emkit-translate`（`TranslatePlugin`，`id = "plugin.translate"`）：支持 `translateProvider` 自定义接管与气泡下方译文卡片。
- **多插件插槽叠加**：`SlotIds` 已支持多插件按注册顺序叠加渲染（例如 `ReactionPlugin`、`ThreadPlugin` 与 `TranslatePlugin` 同时向 `SlotIds.MESSAGE_BUBBLE_BOTTOM` 注册互不覆盖）；声明 `replaces` 时会自动清理被替换插件的旧插槽与消息菜单定制器。

### 2. 示例：编写高德地图插件替换内置位置插件

```kotlin
import androidx.compose.material3.Text
import io.github.easemobcommunity.emkit.catalog.BuiltinPluginIds
import io.github.easemobcommunity.emkit.catalog.Location
import io.github.easemobcommunity.emkit.catalog.LocationPickOutput
import io.github.easemobcommunity.emkit.catalog.LocationViewInput
import io.github.easemobcommunity.emkit.catalog.MessageTypeIds
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.core.EmKitPlugin
import io.github.easemobcommunity.emkit.core.EmPluginApi

class AmapLocationPlugin(
    private val apiKey: String
) : EmKitPlugin {
    override val id: String = "plugin.amap"
    override val version: String = "1.0.0"

    // 显式声明替换内置位置插件
    override val replaces: List<String> = listOf(BuiltinPluginIds.LOCATION)

    override fun install(api: EmPluginApi) {
        // 替换位置选择 Op
        api.overrideOp(Ops.locationPick) { _: Unit, _ ->
            val picked = AmapPickerBridge.pickLocation(apiKey)
            LocationPickOutput(
                location = Location(
                    latitude = picked.lat,
                    longitude = picked.lng,
                    name = picked.poiName,
                    address = picked.address
                )
            )
        }

        // 替换位置查看 Op
        api.overrideOp(Ops.locationView) { input: LocationViewInput, _ ->
            AmapViewerBridge.openMap(input.location)
        }

        // 注册高德静态地图卡片渲染器
        api.registerMessageRenderer(MessageTypeIds.LOCATION) { message ->
            val loc = message.location ?: return@registerMessageRenderer
            Text("${loc.name ?: "位置"} (${loc.latitude}, ${loc.longitude})")
        }
    }

    override fun onLogin(userId: String) {
        // 可在此初始化用户维度定位缓存
    }

    override fun onLogout() {
        // 登出时清理插件内部缓存
    }
}
```

注入方式：

```kotlin
EmKitSdk.setup(
    emClient = EMClient.getInstance(),
    cfg = KitConfig(
        tokenProvider = { userId -> MyApiClient.fetchEasemobToken(userId) },
        plugins = listOf(AmapLocationPlugin(apiKey = "YOUR_AMAP_KEY"))
    )
)
```

### 3. 依赖校验与冲突治理规则

`EmKit.installPlugins` 在 `setup` 阶段立即执行严格校验（早失败，不留到运行时崩溃）：

1. **依赖缺失报错**：若插件声明了 `requires = listOf("plugin.base")`，但列表中未安装该插件，立即抛出 `EmPluginDependencyException`。
2. **替换内置插件合法**：宿主插件覆盖内置插件注册的 Op 或消息渲染器属于正常替换，不会触发冲突（仍建议在 `replaces` 中显式声明以便团队维护）。
3. **第三方插件冲突直接报错**：若两个非内置插件（如 `plugin.amap` 与 `plugin.tencentMap`）注册或覆盖了同一个 `Op` 或 `MessageRenderer`，且后加载的插件未在 `replaces` 中明确声明替换前者，`setup` 阶段直接抛出 `EmPluginConflictException`，明确指出冲突资源名与双方插件 ID，避免静默覆盖。
