package io.github.easemobcommunity.emkit.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.Message
import io.github.easemobcommunity.emkit.catalog.MessageType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 环信 UIKit 默认配色方案（宿主可通过外部 MaterialTheme 覆盖）。
 */
private val EmKitLightColors = lightColorScheme(
    primary = Color(0xFF0066FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6F0FF),
    onPrimaryContainer = Color(0xFF002B66),
    secondary = Color(0xFF475569),
    surface = Color(0xFFFFFFFF),
    background = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFFF1F5F9),
    error = Color(0xFFDC2626)
)

/** 环信 UIKit 主题容器 */
@Composable
fun EmKitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EmKitLightColors,
        content = content
    )
}

/** 通用圆形首字母头像组件 */
@Composable
fun EmAvatar(
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    val initial = label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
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

/** 将秒级时间戳格式化为简短时间文本（HH:mm） */
fun formatEpochSeconds(epochSec: Int): String {
    if (epochSec <= 0) return ""
    val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    return fmt.format(Date(epochSec.toLong() * 1000L))
}

/** 将消息转换为会话列表单行摘要文案 */
fun Message.toPreviewSummary(): String = when (type) {
    MessageType.TEXT -> text.orEmpty()
    MessageType.IMAGE -> "[图片]"
    MessageType.VOICE -> "[语音 ${(attachment?.durationMs ?: 0) / 1000}s]"
    MessageType.VIDEO -> "[视频]"
    MessageType.FILE -> "[文件] ${attachment?.fileName.orEmpty()}"
    MessageType.LOCATION -> "[位置] ${location?.name ?: location?.address.orEmpty()}"
    MessageType.USER_CARD -> "[名片] ${card?.nickname ?: card?.userId.orEmpty()}"
}
