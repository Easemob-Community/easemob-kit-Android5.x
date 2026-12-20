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

// 本地组合构建直接集成上级目录的 easemob-uikit-Android5.x（:emkit）
includeBuild("..") {
    dependencySubstitution {
        substitute(module("io.github.easemobcommunity:emkit")).using(project(":emkit"))
    }
}
