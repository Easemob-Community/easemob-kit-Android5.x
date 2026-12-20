package com.easemob.demo

/**
 * Demo 应用配置。
 * AppKey 为客户端公开标识，可安全配置在客户端；Client Secret 仅保存在 server-demo 的 .env 中。
 */
object EasemobConfig {
    /** 环信应用 AppKey */
    const val APP_KEY = "easemob-demo#support-ngi"

    /** 本地 AppServer 地址（Android 模拟器通过 10.0.2.2 访问宿主机 localhost:3000） */
    const val SERVER_BASE = "http://10.0.2.2:3000"

    /** 默认测试登录密码 */
    const val DEFAULT_PASSWORD = "emkit-e2e-pass"
}
