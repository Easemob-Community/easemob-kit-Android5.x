package com.easemob.demo

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyphenate.chat.EMClient
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeatureCustomPayload
import io.github.easemobcommunity.emkit.catalog.FeatureUnavailablePayload
import io.github.easemobcommunity.emkit.catalog.FeedbackPayload
import io.github.easemobcommunity.emkit.catalog.User
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import io.github.easemobcommunity.emkit.ui.compose.EmKitColors
import io.github.easemobcommunity.emkit.ui.compose.EmKitHomeScreen
import io.github.easemobcommunity.emkit.ui.compose.EmKitTheme

/**
 * Demo 主 Activity。
 * 职责：
 * 1. 冷启动检查「保持登录状态」并自动恢复登录；
 * 2. 未登录时展示标准登录/注册页（DemoAuthScreen）；
 * 3. 登录成功后呈现环信 UIKit 5.x 三 Tab 主页（EmKitHomeScreen），并注入「我的」Tab（DemoProfileScreen）。
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            EmKitTheme {
                DemoAppRoot()
            }
        }
    }
}

@Composable
private fun DemoAppRoot() {
    val context = LocalContext.current
    val autoLoginNeeded = remember { DemoSessionStore.shouldAutoLogin() }
    var restoring by remember { mutableStateOf(autoLoginNeeded && !EMClient.getInstance().isLoggedIn) }
    var loggedIn by remember { mutableStateOf(EMClient.getInstance().isLoggedIn && DemoSessionStore.activeSessionToken.isNotBlank()) }

    // 冷启动自动恢复登录
    LaunchedEffect(Unit) {
        if (autoLoginNeeded && !loggedIn) {
            val userId = DemoSessionStore.activeUsername
            val sessionToken = DemoSessionStore.activeSessionToken
            runCatching {
                if (!EMClient.getInstance().isLoggedIn) {
                    EmKitSdk.login(userId)
                }
                val profile = DemoApiClient.getMe(sessionToken)
                DemoSessionStore.updateProfile(profile)
                DataLayer.upsertUsers(
                    listOf(
                        User(
                            userId = profile.userId,
                            nickname = profile.nickname,
                            avatarUrl = profile.avatarUrl.ifBlank { null }
                        )
                    )
                )
            }.onSuccess {
                restoring = false
                loggedIn = true
            }.onFailure {
                // 自动恢复失败（如 sessionToken 过期），回到登录页让用户重新登录
                DemoSessionStore.clearSession()
                restoring = false
                loggedIn = false
            }
        }
    }

    // 宿主统一处理 UIKit 抛出的反馈与功能占位事件（UIKit 自身不弹 Toast）
    DisposableEffect(Unit) {
        val cancelUnavailable = EmKit.onEvent(EventNames.FEATURE_UNAVAILABLE) { payload ->
            val feature = (payload as? FeatureUnavailablePayload)?.feature ?: ""
            Toast.makeText(context, "下期见 ($feature)", Toast.LENGTH_SHORT).show()
        }
        val cancelCustom = EmKit.onEvent(EventNames.FEATURE_CUSTOM) { payload ->
            val actionId = (payload as? FeatureCustomPayload)?.actionId ?: ""
            Toast.makeText(context, "扩展能力占位：$actionId", Toast.LENGTH_SHORT).show()
        }
        val cancelFeedback = EmKit.onEvent(EventNames.FEEDBACK) { payload ->
            val key = (payload as? FeedbackPayload)?.messageKey ?: ""
            val msg = if (key == "copied") "已复制" else key
            if (msg.isNotBlank()) {
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
        onDispose {
            cancelUnavailable()
            cancelCustom()
            cancelFeedback()
        }
    }

    when {
        restoring -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(EmKitColors.Background),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = EmKitColors.Brand)
                Spacer(modifier = Modifier.height(12.dp))
                Text("正在恢复登录状态...", color = EmKitColors.Muted, fontSize = 14.sp)
            }
        }
        loggedIn -> {
            EmKitHomeScreen(
                modifier = Modifier.fillMaxSize(),
                profileTabContent = {
                    DemoProfileScreen(
                        onLoggedOut = { loggedIn = false }
                    )
                }
            )
        }
        else -> {
            DemoAuthScreen(
                onAuthenticated = { loggedIn = true },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
