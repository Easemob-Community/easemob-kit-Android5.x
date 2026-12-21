package com.easemob.demo

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** 后端登录响应模型 */
data class DemoLoginResult(
    val username: String,
    val easemobUserId: String,
    val nickname: String,
    val avatarUrl: String,
    val signature: String,
    val token: String,
    val sessionToken: String
)

/** 后端公开用户资料模型 */
data class DemoUserProfile(
    val userId: String,
    val username: String,
    val nickname: String,
    val avatarUrl: String,
    val signature: String
)

/**
 * Demo 业务层 HTTP 客户端：统一对接本地 server-demo（http://10.0.2.2:3000）。
 * 遵循分层边界：UIKit 不感知 AppServer，所有业务接口均在 Demo 层完成。
 */
object DemoApiClient {

    /** 注册新账号（POST /api/register） */
    suspend fun register(username: String, password: String) = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("username", username)
            put("password", password)
        }
        requestJson("POST", "/api/register", body = body)
        Unit
    }

    /** 账号密码登录（POST /api/login），返回环信 Token、会话 Token 与用户资料 */
    suspend fun login(username: String, password: String): DemoLoginResult = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("username", username)
            put("password", password)
        }
        val json = requestJson("POST", "/api/login", body = body)
        DemoLoginResult(
            username = json.optString("username", username),
            easemobUserId = json.optString("easemobUserId", username),
            nickname = json.optString("nickname", username),
            avatarUrl = json.optString("avatarUrl", ""),
            signature = json.optString("signature", ""),
            token = json.getString("token"),
            sessionToken = json.getString("sessionToken")
        )
    }

    /** 使用 sessionToken 续签环信登录 Token（POST /api/easemob/token） */
    suspend fun refreshEasemobToken(sessionToken: String): String = withContext(Dispatchers.IO) {
        val json = requestJson("POST", "/api/easemob/token", sessionToken = sessionToken, body = JSONObject())
        json.getString("token")
    }

    /** 获取当前登录用户个人资料（GET /api/me） */
    suspend fun getMe(sessionToken: String): DemoUserProfile = withContext(Dispatchers.IO) {
        val json = requestJson("GET", "/api/me", sessionToken = sessionToken)
        parseUserProfile(json)
    }

    /** 更新当前登录用户昵称与个人签名（PATCH /api/me） */
    suspend fun updateMe(
        sessionToken: String,
        nickname: String?,
        signature: String?
    ): DemoUserProfile = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            if (nickname != null) put("nickname", nickname)
            if (signature != null) put("signature", signature)
        }
        val json = requestJson("PATCH", "/api/me", sessionToken = sessionToken, body = body)
        parseUserProfile(json)
    }

    /** 真模糊搜索已注册用户（GET /api/users/search?q=...） */
    suspend fun searchUsers(sessionToken: String, query: String): List<DemoUserProfile> =
        withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val json = requestJson("GET", "/api/users/search?q=$encoded", sessionToken = sessionToken)
            val arr = json.optJSONArray("users") ?: return@withContext emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    add(parseUserProfile(arr.getJSONObject(i)))
                }
            }
        }

    /** 提交消息举报到业务服务端（POST /api/messages/report） */
    suspend fun reportMessage(
        sessionToken: String,
        messageId: String,
        tag: String,
        reason: String = "",
        conversationId: String = "",
        conversationType: String = "single"
    ): String = withContext(Dispatchers.IO) {
        // 组装与 server-demo /api/messages/report 校验规则一致的 JSON 请求体
        val body = JSONObject().apply {
            put("messageId", messageId)
            put("conversationId", conversationId)
            put("conversationType", conversationType)
            put("tag", tag)
            put("reason", reason)
        }
        // 携带 Bearer sessionToken 发起 POST 请求并返回服务端生成的 reportId
        val json = requestJson(
            method = "POST",
            path = "/api/messages/report",
            sessionToken = sessionToken,
            body = body
        )
        json.optString("reportId", "")
    }

    private fun parseUserProfile(json: JSONObject): DemoUserProfile {
        val uid = json.optString("easemobUserId", json.optString("userId", json.optString("username", "")))
        return DemoUserProfile(
            userId = uid,
            username = json.optString("username", uid),
            nickname = json.optString("nickname", uid).ifBlank { uid },
            avatarUrl = json.optString("avatarUrl", ""),
            signature = json.optString("signature", "")
        )
    }

    /** 统一发起 HTTP JSON 请求，非 2xx 时解析后端 error 字段抛出可读异常 */
    private fun requestJson(
        method: String,
        path: String,
        sessionToken: String? = null,
        body: JSONObject? = null
    ): JSONObject {
        val url = URL("${EasemobConfig.SERVER_BASE}$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
            if (!sessionToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $sessionToken")
            }
            if (body != null) {
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                doOutput = true
            }
        }
        return try {
            if (body != null) {
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val errMsg = runCatching { JSONObject(text).optString("error") }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: "HTTP $code"
                throw IOException(errMsg)
            }
            if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }
}
