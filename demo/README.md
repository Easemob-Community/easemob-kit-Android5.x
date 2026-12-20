# android-demo

环信 UIKit（emkit）的 Android 集成示例，全部使用 Kotlin，界面使用 Jetpack Compose。minSdk 21。

## 运行

用 Android Studio 打开本目录，或在命令行执行：

```bash
./gradlew assembleDebug
```

环信 SDK（`io.hyphenate:hyphenate-chat:5.2.1`）从 Maven Central 拉取。

## 配置

AppKey 写在 `app/src/main/java/com/easemob/demo/EasemobConfig.kt` 中，用于初始化 SDK。登录所需的 token 由 server-demo 下发。
