package io.github.easemobcommunity.emkit.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageType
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
 * 环信 UIKit 默认 Material3 配色方案（宿主可通过外部 MaterialTheme 覆盖）。
 */
private val EmKitLightColors = lightColorScheme(
    primary = EmKitColors.Brand,
    onPrimary = Color.White,
    primaryContainer = EmKitColors.BrandAccentSoft,
    onPrimaryContainer = EmKitColors.Ink,
    secondary = EmKitColors.Muted,
    onSecondary = Color.White,
    secondaryContainer = EmKitColors.BrandSoft,
    onSecondaryContainer = EmKitColors.Ink,
    surface = EmKitColors.Surface,
    onSurface = EmKitColors.Ink,
    background = EmKitColors.Background,
    onBackground = EmKitColors.Ink,
    surfaceVariant = EmKitColors.BrandSoft,
    onSurfaceVariant = EmKitColors.Muted,
    outline = EmKitColors.Line,
    outlineVariant = EmKitColors.Line,
    error = EmKitColors.Badge,
    onError = Color.White
)

/** 头像稳定哈希配色表 */
private val AvatarPalette = listOf(
    EmKitColors.Brand,
    EmKitColors.Indigo,
    EmKitColors.Amber,
    EmKitColors.Rose,
    EmKitColors.Teal,
    EmKitColors.Olive
)

/** 根据名称或 ID 计算稳定的彩色头像底色 */
fun stableAvatarColor(seed: String): Color {
    if (seed.isEmpty()) return EmKitColors.Brand
    return AvatarPalette[abs(seed.hashCode()) % AvatarPalette.size]
}

/** 环信 UIKit 主题容器 */
@Composable
fun EmKitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EmKitLightColors,
        content = content
    )
}

/**
 * 通用圆角彩色首字母头像组件（对齐设计稿圆角矩形彩色头像风格）。
 */
@Composable
fun EmAvatar(
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = (size.value * 0.27f).dp,
    containerColor: Color = stableAvatarColor(label),
    contentColor: Color = Color.White
) {
    val initial = label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            color = contentColor,
            fontSize = (size.value * 0.42f).sp,
            fontWeight = FontWeight.SemiBold
        )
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
