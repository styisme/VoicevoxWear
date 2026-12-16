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
        // voicevoxcore-android-0.17.1.aar 放在 app/libs，用 flatDir 引
        flatDir { dirs("app/libs") }
    }
}

rootProject.name = "VoicevoxWear"
include(":app")
include(":uikit")
