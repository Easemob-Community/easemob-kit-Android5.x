package io.github.easemobcommunity.emkit.ui.compose

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * 环信 UIKit 5.x 统一设计色板（严格对齐父仓库 design/uikit-design.html）。
 */
object EmKitColors {
    /** 翡翠绿主品牌色 */
    val Brand = Color(0xFF0E8A78)
    /** 翡翠绿柔底（置顶会话、选中胶囊背景） */
    val BrandSoft = Color(0xFFEDF3F1)
    /** 翡翠绿浅强调底 */
    val BrandAccentSoft = Color(0xFFD9ECE8)
    /** 浅灰绿页面背景 */
    val Background = Color(0xFFF2F5F4)
    /** 纯白卡片与顶/底栏表面 */
    val Surface = Color(0xFFFFFFFF)
    /** 深绿黑主正文 */
    val Ink = Color(0xFF16201E)
    /** 辅助灰次级文字 */
    val Muted = Color(0xFF7E8C88)
    /** 浅灰绿分割线与边框 */
    val Line = Color(0xFFE4E9E7)
    /** 未读红点与危险操作红 */
    val Badge = Color(0xFFE5484D)
    /** 辅助功能色：琥珀黄（新的朋友等图标底色） */
    val Amber = Color(0xFFC97A16)
    /** 辅助功能色：靛蓝 */
    val Indigo = Color(0xFF4A5BB5)
    /** 辅助功能色：玫瑰红 */
    val Rose = Color(0xFFC2486A)
    /** 辅助功能色：青蓝 */
    val Teal = Color(0xFF1A7F9B)
    /** 辅助功能色：橄榄绿 */
    val Olive = Color(0xFF4E8550)
}

/**
 * 环信 UIKit 5.x 可覆写主题 Token（第 1 档主题定制入口）。
 * 宿主可通过 `EmKitTheme(tokens = EmKitThemeTokens(...))` 局部或全局替换品牌主色、背景色与气泡圆角。
 */
data class EmKitThemeTokens(
    /** 主品牌色（己方气泡、选中 Tab、发送按钮、高亮元素） */
    val brand: Color = EmKitColors.Brand,
    /** 品牌柔底色（置顶底色、引用预览条、选中胶囊背景） */
    val brandSoft: Color = EmKitColors.BrandSoft,
    /** 品牌浅强调底色 */
    val brandAccentSoft: Color = EmKitColors.BrandAccentSoft,
    /** 页面背景色 */
    val background: Color = EmKitColors.Background,
    /** 卡片与顶底栏表面色 */
    val surface: Color = EmKitColors.Surface,
    /** 主正文色 */
    val ink: Color = EmKitColors.Ink,
    /** 辅助次级文字色 */
    val muted: Color = EmKitColors.Muted,
    /** 分割线与描边色 */
    val line: Color = EmKitColors.Line,
    /** 未读角标与危险操作红 */
    val badge: Color = EmKitColors.Badge,
    /** 消息气泡主圆角半径（默认 14.dp） */
    val bubbleCornerRadius: Dp = 14.dp
)

/** 当前 Compose 树生效的 UIKit 主题 Token，默认翡翠绿体系 */
val LocalEmKitTheme = compositionLocalOf { EmKitThemeTokens() }

/** 头像稳定哈希配色表 */
private val AvatarPalette = listOf(
    EmKitColors.Brand,
    EmKitColors.Indigo,
    EmKitColors.Amber,
    EmKitColors.Rose,
    EmKitColors.Teal,
    EmKitColors.Olive
)

/** 头像位图内存缓存（最多缓存 64 张头像，避免列表滚动重复网络请求） */
private val AvatarBitmapCache = LruCache<String, Bitmap>(64)

/** 清空头像内存缓存（主要用于单测或切换账号清理） */
internal fun clearAvatarBitmapCache() {
    AvatarBitmapCache.evictAll()
}

/** 根据名称或 ID 计算稳定的彩色头像底色 */
fun stableAvatarColor(seed: String): Color {
    if (seed.isEmpty()) return EmKitColors.Brand
    return AvatarPalette[abs(seed.hashCode()) % AvatarPalette.size]
}

/**
 * 环信 UIKit 主题容器。
 * 默认继承外层 [LocalEmKitTheme]；传入自定义 [tokens] 可在任意子树覆写品牌色与气泡圆角。
 */
@Composable
fun EmKitTheme(
    tokens: EmKitThemeTokens = LocalEmKitTheme.current,
    content: @Composable () -> Unit
) {
    val colorScheme = lightColorScheme(
        primary = tokens.brand,
        onPrimary = Color.White,
        primaryContainer = tokens.brandAccentSoft,
        onPrimaryContainer = tokens.ink,
        secondary = tokens.muted,
        onSecondary = Color.White,
        secondaryContainer = tokens.brandSoft,
        onSecondaryContainer = tokens.ink,
        surface = tokens.surface,
        onSurface = tokens.ink,
        background = tokens.background,
        onBackground = tokens.ink,
        surfaceVariant = tokens.brandSoft,
        onSurfaceVariant = tokens.muted,
        outline = tokens.line,
        outlineVariant = tokens.line,
        error = tokens.badge,
        onError = Color.White
    )
    CompositionLocalProvider(LocalEmKitTheme provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}

/**
 * 从网络 URL 或本地路径安全解码头像位图，自动对超大图片执行 2 的幂降采样以防 OOM。
 */
internal fun decodeAvatarBitmap(urlOrPath: String, maxEdgePx: Int = 256): Bitmap? {
    val trimmed = urlOrPath.trim()
    if (trimmed.isEmpty()) return null
    val bytes: ByteArray = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        val conn = (URL(trimmed).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6_000
            readTimeout = 6_000
            instanceFollowRedirects = true
        }
        try {
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    } else {
        val file = File(trimmed)
        if (!file.exists() || !file.isFile) return null
        file.readBytes()
    }
    if (bytes.isEmpty()) return null

    // 先仅解码尺寸，按需计算采样率
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sampleSize = 1
    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
    while (maxDim > 0 && maxDim / sampleSize > maxEdgePx) {
        sampleSize *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
}

/**
 * 通用圆角头像组件（对齐设计稿圆角矩形风格）：
 * - 当 [avatarUrl] 非空时，内置轻量异步加载（`URL`/`BitmapFactory` + `Dispatchers.IO` + `LruCache` 内存缓存）并圆角裁剪展示真实图片；
 * - 当 [avatarUrl] 为空或加载失败时，优雅回退至稳定的彩色首字占位。
 */
@Composable
fun EmAvatar(
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = (size.value * 0.27f).dp,
    containerColor: Color = stableAvatarColor(label),
    contentColor: Color = Color.White,
    avatarUrl: String? = null
) {
    val initial = label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val normalizedUrl = avatarUrl?.trim()?.takeIf { it.isNotEmpty() }
    var loadedBitmap by remember(normalizedUrl) {
        mutableStateOf(normalizedUrl?.let { AvatarBitmapCache.get(it) })
    }

    // 异步拉取并缓存头像图片，失败时保持 null 回退首字占位
    LaunchedEffect(normalizedUrl) {
        if (normalizedUrl == null) {
            loadedBitmap = null
            return@LaunchedEffect
        }
        val cached = AvatarBitmapCache.get(normalizedUrl)
        if (cached != null) {
            loadedBitmap = cached
            return@LaunchedEffect
        }
        val decoded = withContext(Dispatchers.IO) {
            runCatching { decodeAvatarBitmap(normalizedUrl) }.getOrNull()
        }
        if (decoded != null) {
            AvatarBitmapCache.put(normalizedUrl, decoded)
            loadedBitmap = decoded
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        val bitmap = loadedBitmap
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                color = contentColor,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * 通用浅灰绿圆角搜索栏组件（用于会话列表、通讯录、建群选人等顶部筛选）。
 */
@Composable
fun EmSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(EmKitColors.Background)
            .border(0.5.dp, EmKitColors.Line, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = "搜索",
            tint = EmKitColors.Muted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    color = EmKitColors.Muted,
                    fontSize = 14.sp
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = EmKitColors.Ink,
                    fontSize = 14.sp
                ),
                cursorBrush = SolidColor(EmKitColors.Brand),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "清空",
                tint = EmKitColors.Muted,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onQueryChange("") }
            )
        }
    }
}

/**
 * 通用未读数字红点角标（#E5484D，大于 99 显示 99+）。
 */
@Composable
fun EmUnreadBadge(
    count: Int,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return
    val text = if (count > 99) "99+" else count.toString()
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
            .clip(CircleShape)
            .background(EmKitColors.Badge)
            .padding(horizontal = 5.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 13.sp
        )
    }
}

/** 将秒级时间戳格式化为简短时间文本（HH:mm） */
fun formatEpochSeconds(epochSec: Int): String {
    if (epochSec <= 0) return ""
    val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    return fmt.format(Date(epochSec.toLong() * 1000L))
}

/**
 * 格式化聊天页居中时间分组条：
 * - 当天：`HH:mm`
 * - 昨天：`昨天 HH:mm`
 * - 近 7 天内：`星期X HH:mm`
 * - 更早：`M月d日 HH:mm`
 */
fun formatChatTimeDivider(epochSec: Int, nowMillis: Long = System.currentTimeMillis()): String {
    if (epochSec <= 0) return ""
    val targetMillis = epochSec.toLong() * 1000L
    val targetDate = Date(targetMillis)
    val hm = SimpleDateFormat("HH:mm", Locale.CHINA).format(targetDate)

    // 计算目标日期与当前日期的零点自然日差值
    val nowCal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val targetCal = Calendar.getInstance().apply {
        timeInMillis = targetMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val diffDays = ((nowCal.timeInMillis - targetCal.timeInMillis) / 86_400_000L).toInt()

    return when {
        diffDays == 0 -> hm
        diffDays == 1 -> "昨天 $hm"
        diffDays in 2..6 -> {
            val weekday = when (targetCal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> "星期日"
                Calendar.MONDAY -> "星期一"
                Calendar.TUESDAY -> "星期二"
                Calendar.WEDNESDAY -> "星期三"
                Calendar.THURSDAY -> "星期四"
                Calendar.FRIDAY -> "星期五"
                else -> "星期六"
            }
            "$weekday $hm"
        }
        else -> SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(targetDate)
    }
}

/** 格式化视频时长为 `M:SS`（至少 1 秒） */
fun formatDurationMmSs(durationMs: Int?): String {
    val totalSec = ((durationMs ?: 1000) / 1000).coerceAtLeast(1)
    val minutes = totalSec / 60
    val seconds = totalSec % 60
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

/** 格式化文件字节大小为可读字符串（B / KB / MB / GB） */
fun formatFileSize(sizeBytes: Int?): String {
    val bytes = sizeBytes ?: 0
    if (bytes <= 0) return "0 B"
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        bytes < 1024 * 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        else -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }
}

/** 将消息转换为会话列表单行摘要文案 */
fun Message.toPreviewSummary(): String = when (type) {
    MessageType.TEXT -> text.orEmpty()
    MessageType.IMAGE -> "[图片]"
    MessageType.VOICE -> "[语音 ${((attachment?.durationMs ?: 0) / 1000).coerceAtLeast(1)}s]"
    MessageType.VIDEO -> "[视频]"
    MessageType.FILE -> "[文件] ${attachment?.fileName.orEmpty()}"
    MessageType.LOCATION -> "[位置] ${location?.name ?: location?.address.orEmpty()}"
    MessageType.USER_CARD -> "[名片] ${card?.nickname ?: card?.userId.orEmpty()}"
    MessageType.COMBINE -> "[聊天记录]"
}
