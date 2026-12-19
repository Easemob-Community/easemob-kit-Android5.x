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
 * before any SDK APIs are used. Calling init() from @BeforeClass (on the instrumentation
 * thread) works for the sdkInited flag but the native EMAChatConfig state is NOT properly
 * set up, causing error 110 on loginWithToken.
 *
 * The fix: init from Application.onCreate() so the native layer initializes with the
 * proper applicationContext on the main thread before any test code runs.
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
            val options = EMOptions().apply {
                setAppKey(appKey)
                // Let our own EMMessageListener see messages the device sends as well.
                setIncludeSendMessageInMessageListener(true)
            }
            EMClient.getInstance().init(this, options)
            Log.d(TAG, "SDK initialized; appKey=$appKey")

            // Workaround: Hyphenate 5.2.1 nativeInit() may load appKey from a stale
            // em_ap_config.json and ignore the in-memory value. Explicitly set the appKey
            // on the native EMAChatConfig object via reflection so nativegetAppKey() returns
            // the correct value and loginWithToken passes the error-110 guard.
            if (appKey.isNotEmpty()) forceSetNativeAppKey(appKey)
            sdkInitialized = true
        } catch (e: Exception) {
            Log.e(TAG, "SDK init failed: ${e.message}")
        }
    }

    /**
     * Reflection workaround: access EMChatConfigPrivate.a (EMAChatConfig) and call setAppKey.
     *
     * EMAChatConfig.setAppKey → nativesetAppKey stores the value directly in native memory,
     * bypassing any stale state left by nativeInit(). Both getChatConfigPrivate().c() (appKey
     * via getAppKey) and getChatConfigPrivate().b() (appId via getAppId) are checked in
     * EMClient.loginWithToken; we only need the appKey path non-empty to pass the guard.
     */
    private fun forceSetNativeAppKey(key: String) {
        try {
            val configPrivate = EMClient.getInstance().chatConfigPrivate
            if (configPrivate == null) {
                Log.e(TAG, "forceSetNativeAppKey: getChatConfigPrivate() returned null")
                return
            }
            val aField = configPrivate.javaClass.getDeclaredField("a")
            aField.isAccessible = true
            val emaConfig = aField.get(configPrivate)
            if (emaConfig == null) {
                Log.e(TAG, "forceSetNativeAppKey: EMAChatConfig field 'a' is null")
                return
            }
            val setAppKeyMethod = emaConfig.javaClass.getMethod("setAppKey", String::class.java)
            setAppKeyMethod.invoke(emaConfig, key)
            val getAppKeyMethod = emaConfig.javaClass.getMethod("getAppKey")
            val after = getAppKeyMethod.invoke(emaConfig) as? String ?: ""
            Log.d(TAG, "forceSetNativeAppKey: appKey after set = '$after'")
            if (after != key) {
                Log.w(TAG, "forceSetNativeAppKey: mismatch! expected '$key' got '$after'")
            }
        } catch (e: Exception) {
            Log.e(TAG, "forceSetNativeAppKey failed: ${e.message}")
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
