import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
}

// Генерация BuildInfo с версией и номером автобилда (обновляется при каждой сборке)
val generateBuildInfo by tasks.registering {
    val outputDir = layout.buildDirectory.dir("generated/buildInfo/commonMain/kotlin")
    val appVersion = rootProject.extra["appVersion"] as String
    val buildStamp = rootProject.extra["buildStamp"] as String
    outputs.dir(outputDir)
    outputs.upToDateWhen { false }
    doLast {
        val dir = outputDir.get().asFile.resolve("com/tgproxyfinder/shared")
        dir.mkdirs()
        dir.resolve("BuildInfo.kt").writeText(
            """
            |package com.tgproxyfinder.shared
            |
            |/** Автоматически генерируется при сборке (см. shared/build.gradle.kts). */
            |object BuildInfo {
            |    const val VERSION_NAME: String = "$appVersion"
            |    const val BUILD_NUMBER: String = "$buildStamp"
            |    const val FULL_VERSION: String = "$appVersion.$buildStamp"
            |}
            |
            """.trimMargin(),
        )
    }
}

kotlin {
    androidTarget {
        compilations.all {
            compilerOptions.configure {
                jvmTarget.set(JvmTarget.JVM_17)
            }
        }
    }
    jvm()

    sourceSets {
        val commonMain by getting {
            kotlin.srcDir(layout.buildDirectory.dir("generated/buildInfo/commonMain/kotlin"))
            dependencies {
                api(libs.kotlinx.coroutines.core)
                api(libs.kotlinx.serialization.json)
                api(libs.ktor.client.core)
            }
        }
        val commonTest by getting {
            dependencies {
                implementation(libs.kotlin.test)
            }
        }
        val jvmMain by getting {
            dependencies {
                implementation(libs.ktor.client.cio)
            }
        }
        val androidMain by getting {
            dependencies {
                implementation(libs.ktor.client.okhttp)
            }
        }
    }
}

// компиляция любого таргета (и метаданных) требует сгенерированный BuildInfo
tasks.withType(org.jetbrains.kotlin.gradle.tasks.KotlinCompile::class).configureEach {
    dependsOn(generateBuildInfo)
}
tasks.withType(org.jetbrains.kotlin.gradle.tasks.KotlinCompileCommon::class).configureEach {
    dependsOn(generateBuildInfo)
}

android {
    namespace = "com.tgproxyfinder.shared"
    compileSdk = 36
    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
