pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "EasemobDemo"
include(":app")

// 本地组合构建直接集成上级目录的 easemob-uikit-Android5.x 核心与二期外部插件模块
includeBuild("..") {
    dependencySubstitution {
        substitute(module("io.github.easemobcommunity:emkit")).using(project(":emkit"))
        substitute(module("io.github.easemobcommunity:emkit-reaction")).using(project(":emkit-reaction"))
        substitute(module("io.github.easemobcommunity:emkit-thread")).using(project(":emkit-thread"))
        substitute(module("io.github.easemobcommunity:emkit-translate")).using(project(":emkit-translate"))
    }
}
