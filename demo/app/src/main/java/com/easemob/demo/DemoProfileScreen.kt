package com.easemob.demo

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.User
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import io.github.easemobcommunity.emkit.ui.compose.EmAvatar
import io.github.easemobcommunity.emkit.ui.compose.EmKitColors
import kotlinx.coroutines.launch

/**
 * 「我的」Tab 页面：
 * 展示头像、昵称、环信 ID、个人签名，支持编辑昵称与签名（对接 GET/PATCH /api/me）
 * 以及带二次确认弹窗的退出登录。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DemoProfileScreen(
    onLoggedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userId = EmKitSdk.currentUserId().ifBlank { DemoSessionStore.activeUsername }

    var nickname by remember { mutableStateOf(DemoSessionStore.activeNickname.ifBlank { userId }) }
    var avatarUrl by remember { mutableStateOf(DemoSessionStore.activeAvatarUrl) }
    var signature by remember { mutableStateOf(DemoSessionStore.activeSignature) }

    var showEditDialog by remember { mutableStateOf(false) }
    var editNickname by remember { mutableStateOf(nickname) }
    var editSignature by remember { mutableStateOf(signature) }
    var saving by remember { mutableStateOf(false) }

    var showLogoutConfirm by remember { mutableStateOf(false) }

    // 首次进入拉取服务端最新个人资料（GET /api/me）
    LaunchedEffect(userId) {
        val token = DemoSessionStore.activeSessionToken
        if (token.isNotBlank()) {
            runCatching { DemoApiClient.getMe(token) }
                .onSuccess { profile ->
                    nickname = profile.nickname
                    avatarUrl = profile.avatarUrl
                    signature = profile.signature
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
                }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EmKitColors.Background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "我的",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmKitColors.Ink
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = EmKitColors.Surface)
                )
                HorizontalDivider(thickness = 0.5.dp, color = EmKitColors.Line)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 个人资料纯白卡片
            Surface(
                color = EmKitColors.Surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.5.dp, EmKitColors.Line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EmAvatar(
                        label = nickname.ifBlank { userId },
                        size = 64.dp,
                        avatarUrl = avatarUrl.ifBlank { null }
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = nickname.ifBlank { userId },
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmKitColors.Ink
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "环信 ID: $userId",
                            fontSize = 13.sp,
                            color = EmKitColors.Muted
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = signature.ifBlank { "这个人很懒，什么都没写" },
                            fontSize = 13.sp,
                            color = if (signature.isBlank()) EmKitColors.Muted else EmKitColors.Ink
                        )
                    }
                }
            }

            // 编辑资料按钮
            Button(
                onClick = {
                    editNickname = nickname
                    editSignature = signature
                    showEditDialog = true
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmKitColors.Brand,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text("编辑昵称与个人签名", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }

            // 退出登录按钮（带二次确认）
            OutlinedButton(
                onClick = { showLogoutConfirm = true },
                border = BorderStroke(1.dp, EmKitColors.Badge.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text("退出登录", color = EmKitColors.Badge, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
    }

    // 编辑昵称与个人签名弹窗（PATCH /api/me）
    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { if (!saving) showEditDialog = false },
            containerColor = EmKitColors.Surface,
            title = { Text("编辑个人资料", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editNickname,
                        onValueChange = { editNickname = it },
                        label = { Text("昵称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editSignature,
                        onValueChange = { editSignature = it },
                        label = { Text("个人签名") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        val token = DemoSessionStore.activeSessionToken
                        if (token.isBlank()) {
                            Toast.makeText(context, "会话已失效，请重新登录", Toast.LENGTH_SHORT).show()
                            return@TextButton
                        }
                        saving = true
                        scope.launch {
                            runCatching {
                                DemoApiClient.updateMe(
                                    sessionToken = token,
                                    nickname = editNickname.trim(),
                                    signature = editSignature.trim()
                                )
                            }.onSuccess { updated ->
                                saving = false
                                showEditDialog = false
                                nickname = updated.nickname
                                avatarUrl = updated.avatarUrl
                                signature = updated.signature
                                DemoSessionStore.updateProfile(updated)
                                DataLayer.upsertUsers(
                                    listOf(
                                        User(
                                            userId = updated.userId,
                                            nickname = updated.nickname,
                                            avatarUrl = updated.avatarUrl.ifBlank { null }
                                        )
                                    )
                                )
                                Toast.makeText(context, "资料已更新", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                saving = false
                                Toast.makeText(context, "更新失败：${err.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Text(if (saving) "保存中..." else "保存", color = EmKitColors.Brand, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = { showEditDialog = false }) {
                    Text("取消", color = EmKitColors.Muted)
                }
            }
        )
    }

    // 退出登录二次确认弹窗
    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            containerColor = EmKitColors.Surface,
            title = { Text("退出登录", color = EmKitColors.Ink, fontWeight = FontWeight.SemiBold) },
            text = { Text("确定要退出当前账号「$userId」吗？", color = EmKitColors.Muted) },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutConfirm = false
                    scope.launch {
                        runCatching { EmKitSdk.logout() }
                        DemoSessionStore.clearSession()
                        onLoggedOut()
                    }
                }) {
                    Text("退出登录", color = EmKitColors.Badge, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text("取消", color = EmKitColors.Muted)
                }
            }
        )
    }
}
