package io.github.easemobcommunity.emkit

import android.app.Application
import android.util.Log
import com.hyphenate.chat.EMClient
import com.hyphenate.chat.EMOptions
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Custom Application class for androidTest.
 *
 * The Hyphenate SDK requires EMClient.init() to be called with an Application context
 * before any SDK APIs are used. Init from Application.onCreate() so the native layer
 * initializes before any test code runs.
 *
 * Note: inside `EMOptions().apply { setAppKey(appKey) }` the unqualified `appKey`
 * resolves to EMOptions' own `appkey` property (empty), not to the companion field —
 * that silently passed an empty appKey and login failed with error 110. Keep the
 * explicit `val key = appKey` below.
 */
class TestApplication : Application() {

    companion object {
        private const val TAG = "TestApplication"
        const val SERVER_BASE = "http://10.0.2.2:3917"
        const val BOT_BASE = "http://10.0.2.2:3918"
        private const val DEVICE_USER = "emkit_android_a"
        private const val PASS = "emkit-e2e-pass"

        /** AppKey fetched during Application.onCreate() – shared with tests. */
        @Volatile
        var appKey: String = ""

        /** True once EMClient.init() has been successfully called. */
        @Volatile
        var sdkInitialized: Boolean = false
    }

    override fun onCreate() {
        super.onCreate()

        // The network call must run on a background thread (NetworkOnMainThreadException
        // would fire on API >= 11 if attempted on the main thread). We start a thread,
        // then block the main thread briefly via CountDownLatch — safe in test context
        // because there is no user-visible UI and ANR detection is not active.
        val latch = CountDownLatch(1)
        Thread {
            try {
                val loginResp = httpPost(
                    "$SERVER_BASE/api/login",
                    """{"username":"$DEVICE_USER","password":"$PASS"}"""
                )
                val json = JSONObject(loginResp)
                appKey = json.getString("appKey")
                Log.d(TAG, "appKey from server: $appKey")
            } catch (e: Exception) {
                Log.w(TAG, "Could not fetch appKey from server: ${e.message}; using default")
            } finally {
                latch.countDown()
            }
        }.also { it.name = "EmKit-AppKeyFetch" }.start()

        // Wait at most 12 s; if the server isn't up yet we fall back to the default key.
        latch.await(12, TimeUnit.SECONDS)

        // Initialize the SDK with applicationContext. This MUST happen in
        // Application.onCreate() so that the native EMAChatConfig is properly initialized
        // before any test code calls loginWithToken.
        try {
            val key = appKey
            val options = EMOptions()
            options.setAppKey(key)
            // Default: messages listeners only get received messages; own sent messages
            // come back through the send callback with the server id.
            options.setIncludeSendMessageInMessageListener(false)
            EMClient.getInstance().init(this, options)
            Log.d(TAG, "SDK initialized; appKey=$key")
            sdkInitialized = true
        } catch (e: Exception) {
            Log.e(TAG, "SDK init failed: ${e.message}")
        }
    }

    // --- minimal HTTP helper (duplicated here to keep TestApplication self-contained) ---

    private fun httpPost(url: String, body: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true
        conn.connectTimeout = 8_000
        conn.readTimeout = 8_000
        conn.outputStream.use { it.write(body.toByteArray()) }
        return try {
            conn.inputStream.bufferedReader().readText()
        } catch (e: Exception) {
            conn.errorStream?.bufferedReader()?.readText() ?: ""
        } finally {
            conn.disconnect()
        }
    }
}
