pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://mvn.mchv.eu/repository/mchv") // TDLight (TDLib для desktop)
        maven("https://jitpack.io")                  // tdlib-android (TDLib для Android)
    }
}

rootProject.name = "TgProxyFinder"
include(":shared")
include(":composeApp")
