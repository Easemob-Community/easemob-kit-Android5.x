package com.easemob.demo

import android.content.Context
import android.content.SharedPreferences

/**
 * Demo 登录态与个人资料本地存储（基于 SharedPreferences）。
 * 支持「保持登录状态」持久化与冷启动自动恢复登录。
 */
object DemoSessionStore {

    private const val PREFS_NAME = "emkit_demo_session"
    private const val KEY_REMEMBER_ME = "remember_me"
    private const val KEY_USERNAME = "username"
    private const val KEY_SESSION_TOKEN = "session_token"
    private const val KEY_NICKNAME = "nickname"
    private const val KEY_AVATAR_URL = "avatar_url"
    private const val KEY_SIGNATURE = "signature"

    private lateinit var prefs: SharedPreferences

    // 进程内活跃会话（即使未勾选保持登录，本次运行期间也可用）
    @Volatile
    var activeUsername: String = ""
        private set

    @Volatile
    var activeSessionToken: String = ""
        private set

    @Volatile
    var activeNickname: String = ""
        private set

    @Volatile
    var activeAvatarUrl: String = ""
        private set

    @Volatile
    var activeSignature: String = ""
        private set

    // 登录接口刚返回的一次性环信 Token 缓存（供紧随其后的 EmKitSdk.login 使用）
    @Volatile
    private var pendingEasemobToken: Pair<String, String>? = null

    /** 在 Application.onCreate 中初始化 */
    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_REMEMBER_ME, false)) {
            activeUsername = prefs.getString(KEY_USERNAME, "").orEmpty()
            activeSessionToken = prefs.getString(KEY_SESSION_TOKEN, "").orEmpty()
            activeNickname = prefs.getString(KEY_NICKNAME, "").orEmpty()
            activeAvatarUrl = prefs.getString(KEY_AVATAR_URL, "").orEmpty()
            activeSignature = prefs.getString(KEY_SIGNATURE, "").orEmpty()
        }
    }

    /** 是否配置了冷启动自动恢复登录 */
    fun shouldAutoLogin(): Boolean {
        if (!::prefs.isInitialized) return false
        return prefs.getBoolean(KEY_REMEMBER_ME, false) &&
            activeUsername.isNotBlank() &&
            activeSessionToken.isNotBlank()
    }

    /** 获取上次保存的用户名（用于登录页预填） */
    fun lastUsername(): String {
        if (!::prefs.isInitialized) return ""
        return prefs.getString(KEY_USERNAME, "").orEmpty()
    }

    /** 保存登录会话；若 rememberMe 为 true 则同步写入 SharedPreferences */
    fun saveLogin(result: DemoLoginResult, rememberMe: Boolean) {
        activeUsername = result.easemobUserId
        activeSessionToken = result.sessionToken
        activeNickname = result.nickname
        activeAvatarUrl = result.avatarUrl
        activeSignature = result.signature
        pendingEasemobToken = result.easemobUserId to result.token

        if (::prefs.isInitialized) {
            val editor = prefs.edit().putBoolean(KEY_REMEMBER_ME, rememberMe)
            if (rememberMe) {
                editor
                    .putString(KEY_USERNAME, result.easemobUserId)
                    .putString(KEY_SESSION_TOKEN, result.sessionToken)
                    .putString(KEY_NICKNAME, result.nickname)
                    .putString(KEY_AVATAR_URL, result.avatarUrl)
                    .putString(KEY_SIGNATURE, result.signature)
            } else {
                editor
                    .putString(KEY_USERNAME, result.easemobUserId)
                    .remove(KEY_SESSION_TOKEN)
                    .remove(KEY_NICKNAME)
                    .remove(KEY_AVATAR_URL)
                    .remove(KEY_SIGNATURE)
            }
            editor.apply()
        }
    }

    /** 更新内存与本地缓存的个人资料 */
    fun updateProfile(profile: DemoUserProfile) {
        activeNickname = profile.nickname
        activeAvatarUrl = profile.avatarUrl
        activeSignature = profile.signature
        if (::prefs.isInitialized && prefs.getBoolean(KEY_REMEMBER_ME, false)) {
            prefs.edit()
                .putString(KEY_NICKNAME, profile.nickname)
                .putString(KEY_AVATAR_URL, profile.avatarUrl)
                .putString(KEY_SIGNATURE, profile.signature)
                .apply()
        }
    }

    /** 消费一次登录刚换取的环信 Token（若用户匹配） */
    fun consumePendingEasemobToken(userId: String): String? {
        val pair = pendingEasemobToken
        if (pair != null && pair.first == userId) {
            pendingEasemobToken = null
            return pair.second
        }
        return null
    }

    /** 退出登录时清理会话凭证（保留上次用户名方便下次登录） */
    fun clearSession() {
        activeSessionToken = ""
        activeNickname = ""
        activeAvatarUrl = ""
        activeSignature = ""
        pendingEasemobToken = null
        if (::prefs.isInitialized) {
            prefs.edit()
                .putBoolean(KEY_REMEMBER_ME, false)
                .remove(KEY_SESSION_TOKEN)
                .remove(KEY_NICKNAME)
                .remove(KEY_AVATAR_URL)
                .remove(KEY_SIGNATURE)
                .apply()
        }
    }
}
