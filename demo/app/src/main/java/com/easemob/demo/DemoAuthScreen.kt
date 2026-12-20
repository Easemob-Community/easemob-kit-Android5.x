package com.easemob.demo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.User
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import io.github.easemobcommunity.emkit.ui.compose.EmKitColors
import kotlinx.coroutines.launch

/**
 * 标准登录/注册页（与 Flutter / RN / 鸿蒙多端视觉高度对齐）：
 * - 顶部居中翡翠绿圆角品牌 Logo「环」+ 居中主副标题；
 * - 居中纯白圆角表单卡片（内置「登录 | 注册」分段切换、用户名、密码显隐切换、保持登录状态、翡翠绿登录按钮）；
 * - 注册模式支持确认密码、选填昵称与「注册并登录」一键闭环；
 * - 底部居中展示当前环信 AppKey 标识。
 */
@Composable
fun DemoAuthScreen(
    onAuthenticated: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 协程作用域，用于执行异步登录/注册请求
    val scope = rememberCoroutineScope()
    // 当前模式：false 为登录，true 为注册
    var isRegisterMode by remember { mutableStateOf(false) }

    // 表单输入状态（默认填充上次登录用户名或 Android 测试账号）
    var username by remember { mutableStateOf(DemoSessionStore.lastUsername().ifBlank { "emkit_android_a" }) }
    // 密码输入状态
    var password by remember { mutableStateOf("") }
    // 注册模式确认密码状态
    var confirmPassword by remember { mutableStateOf("") }
    // 注册模式选填昵称状态
    var nickname by remember { mutableStateOf("") }
    // 是否持久化保持登录状态
    var rememberMe by remember { mutableStateOf(true) }

    // 密码明文/密文切换开关
    var passwordVisible by remember { mutableStateOf(false) }
    // 确认密码明文/密文切换开关
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    // 提交请求中加载状态
    var loading by remember { mutableStateOf(false) }
    // 表单校验或接口错误提示文案
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // 统一输入框配色方案（聚焦翡翠绿边框 + 浅灰绿未聚焦边框）
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmKitColors.Brand,
        unfocusedBorderColor = EmKitColors.Line,
        focusedLabelColor = EmKitColors.Brand,
        cursorColor = EmKitColors.Brand,
        focusedContainerColor = EmKitColors.Surface,
        unfocusedContainerColor = EmKitColors.Surface
    )

    // 执行登录或「注册并登录」一键闭环
    fun submit() {
        val u = username.trim().lowercase()
        val p = password
        // 基础非空校验
        if (u.isEmpty() || p.isEmpty()) {
            errorMsg = "请输入用户名和密码"
            return
        }
        // 注册模式追加密码长度与二次确认校验
        if (isRegisterMode) {
            if (p.length < 6) {
                errorMsg = "密码长度至少 6 位"
                return
            }
            if (p != confirmPassword) {
                errorMsg = "两次输入的密码不一致"
                return
            }
        }
        loading = true
        errorMsg = null
        scope.launch {
            runCatching {
                // 注册模式先调用 AppServer 注册接口
                if (isRegisterMode) {
                    DemoApiClient.register(u, p)
                }
                // 登录 AppServer 并保存会话凭证
                val loginRes = DemoApiClient.login(u, p)
                DemoSessionStore.saveLogin(loginRes, rememberMe = rememberMe)

                // 注册模式若填写了昵称，立即同步至 server-demo
                var finalNick = loginRes.nickname
                val trimmedNick = nickname.trim()
                if (isRegisterMode && trimmedNick.isNotEmpty()) {
                    val updated = DemoApiClient.updateMe(loginRes.sessionToken, trimmedNick, null)
                    DemoSessionStore.updateProfile(updated)
                    finalNick = updated.nickname
                }

                // 登录环信 5.x SDK 并同步当前用户资料至 UIKit 数据层
                EmKitSdk.login(loginRes.easemobUserId)
                DataLayer.upsertUsers(
                    listOf(
                        User(
                            userId = loginRes.easemobUserId,
                            nickname = finalNick,
                            avatarUrl = loginRes.avatarUrl.ifBlank { null }
                        )
                    )
                )
            }.onSuccess {
                loading = false
                onAuthenticated()
            }.onFailure { err ->
                loading = false
                errorMsg = (if (isRegisterMode) "注册失败：" else "登录失败：") + (err.message ?: "请检查网络或服务状态")
            }
        }
    }

    // 整体浅灰绿背景 + 居中对齐滚动容器（适配软键盘避让与不同屏幕高度）
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EmKitColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // 顶部适度留白
            Spacer(modifier = Modifier.height(16.dp))

            // 居中翡翠绿圆角品牌 Logo「环」
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(EmKitColors.Brand),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "环",
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 居中主标题
            Text(
                text = "环信 IM",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = EmKitColors.Ink,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            // 居中副标题
            Text(
                text = "UIKit 5.x · Android 示例应用",
                fontSize = 13.sp,
                color = EmKitColors.Muted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(26.dp))

            // 居中纯白圆角表单卡片（限制最大宽度以兼顾平板/大屏）
            Surface(
                color = EmKitColors.Surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(0.5.dp, EmKitColors.Line),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 卡片内置「登录 | 注册」胶囊分段切换条
                    Surface(
                        color = EmKitColors.BrandSoft,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.5.dp, EmKitColors.Line),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp)
                        ) {
                            SegmentTabButton(
                                title = "登录",
                                selected = !isRegisterMode,
                                onClick = {
                                    isRegisterMode = false
                                    errorMsg = null
                                },
                                modifier = Modifier.weight(1f)
                            )
                            SegmentTabButton(
                                title = "注册",
                                selected = isRegisterMode,
                                onClick = {
                                    isRegisterMode = true
                                    errorMsg = null
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 用户名输入框
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("用户名") },
                        placeholder = { Text("小写字母、数字、_ - .") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 密码输入框（带显隐文字切换）
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("密码") },
                        placeholder = { Text(if (isRegisterMode) "至少 6 位密码" else "请输入密码") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            TextButton(onClick = { passwordVisible = !passwordVisible }) {
                                Text(
                                    text = if (passwordVisible) "隐藏" else "显示",
                                    color = EmKitColors.Brand,
                                    fontSize = 12.sp
                                )
                            }
                        },
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isRegisterMode) {
                        // 注册模式：确认密码输入框（带显隐切换）
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text("确认密码") },
                            placeholder = { Text("请再次输入密码") },
                            singleLine = true,
                            visualTransformation = if (confirmPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingIcon = {
                                TextButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                                    Text(
                                        text = if (confirmPasswordVisible) "隐藏" else "显示",
                                        color = EmKitColors.Brand,
                                        fontSize = 12.sp
                                    )
                                }
                            },
                            colors = fieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 注册模式：选填昵称输入框
                        OutlinedTextField(
                            value = nickname,
                            onValueChange = { nickname = it },
                            label = { Text("昵称（选填）") },
                            placeholder = { Text("默认使用用户名") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // 保持登录状态勾选栏
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { rememberMe = !rememberMe },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = rememberMe,
                            onCheckedChange = { rememberMe = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = EmKitColors.Brand,
                                uncheckedColor = EmKitColors.Muted
                            )
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "保持登录状态",
                            fontSize = 14.sp,
                            color = EmKitColors.Ink
                        )
                    }

                    // 表单校验或接口错误提示条
                    if (errorMsg != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(EmKitColors.Badge.copy(alpha = 0.10f))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = errorMsg!!,
                                color = EmKitColors.Badge,
                                fontSize = 13.sp
                            )
                        }
                    }

                    // 翡翠绿主提交按钮
                    Button(
                        onClick = { submit() },
                        enabled = !loading && username.isNotBlank() && password.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmKitColors.Brand,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (loading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = if (isRegisterMode) "注册并登录" else "登录",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 底部居中展示当前接入的环信 AppKey
            Text(
                text = "AppKey: ${EasemobConfig.APP_KEY}",
                fontSize = 12.sp,
                color = EmKitColors.Muted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

/** 分段切换单项按钮 */
@Composable
private fun SegmentTabButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) EmKitColors.Surface else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) EmKitColors.Brand else EmKitColors.Muted
        )
    }
}
