import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

// tdlib-android (JitPack) тянет kotlin-stdlib 2.2.x, несовместимый по метаданным
// с компилятором Kotlin 2.0.21; сам AAR содержит только Java-код, поэтому фиксируем stdlib.
configurations.all {
    resolutionStrategy {
        force("org.jetbrains.kotlin:kotlin-stdlib:${libs.versions.kotlin.get()}")
        force("org.jetbrains.kotlin:kotlin-stdlib-jdk7:${libs.versions.kotlin.get()}")
        force("org.jetbrains.kotlin:kotlin-stdlib-jdk8:${libs.versions.kotlin.get()}")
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
    jvm("desktop")

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(project(":shared"))
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.materialIconsExtended)
                implementation(compose.ui)
                implementation(libs.qrose) // QR-код для передачи прокси
            }
        }
        val androidMain by getting {
            dependencies {
                implementation(libs.androidx.activity.compose)
                implementation(libs.androidx.core.ktx)
                implementation(libs.kotlinx.coroutines.android)
                // TDLib для Android: org.drinkless.tdlib (Client + TdApi) + libtdjni.so для всех ABI
                implementation("com.github.capullo-tech:lib-tdlib-android:${libs.versions.tdlibAndroid.get()}")
            }
        }
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.kotlinx.coroutines.swing)
                // TDLib для desktop: TDLight с готовыми нативными библиотеками (Windows DLL).
                // Версии tdlight-java и tdlight-natives независимы (см. tdlight-java-bom).
                implementation("it.tdlight:tdlight-java:${libs.versions.tdlight.get()}")
                implementation("it.tdlight:tdlight-natives:4.0.594:windows_amd64")
            }
        }
        val desktopTest by getting {
            dependencies {
                implementation(libs.kotlin.test)
            }
        }
    }
}

android {
    namespace = "com.tgproxyfinder.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.tgproxyfinder.app"
        minSdk = 26
        targetSdk = 34
        // номер автобилда ГГММДДЧЧ: монотонный и влезает в Int
        versionCode = (rootProject.extra["buildStamp"] as String).toInt()
        versionName = "${rootProject.extra["appVersion"]}.${rootProject.extra["buildStamp"]}"
    }

    // Подпись release-сборки: параметры в корневом keystore.properties (локальный файл,
    // не для репозитория; keystore в keystore/tgproxyfinder-release.jks).
    val keystoreProps = Properties().apply {
        val f = rootProject.file("keystore.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    signingConfigs {
        create("release") {
            if (keystoreProps.isNotEmpty()) {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

compose.desktop {
    application {
        mainClass = "com.tgproxyfinder.app.MainKt"

        buildTypes.release.proguard {
            // нативные обёртки TDLight нельзя минифицировать
            isEnabled = false
        }

        nativeDistributions {
            // Установщики .msi/.exe: WiX Toolset скачивается сборкой автоматически
            // (в CI — точно); портативная сборка (createReleaseDistributable) WiX не требует.
            targetFormats(TargetFormat.Exe, TargetFormat.Msi)
            packageName = "TgProxyFinder"
            // MSI допускает поля версии только до 65535 — автобилд-штамп (ГГММДДЧЧ)
            // не влезает, поэтому для установщиков используется чистая appVersion
            packageVersion = rootProject.extra["appVersion"] as String
            // LGHT0311: MSI-база jpackage жёстко в code page 1252 — кириллица здесь
            // падает на этапе light.exe (код 311). Русское описание живёт в самом
            // приложении и README, в метаданных установщика — только ASCII.
            description = "Telegram proxy finder and checker"
            vendor = "TgProxyFinder"
            windows {
                menu = true
                shortcut = true
                dirChooser = true
                upgradeUuid = "8f2d2b1e-6b1a-4c0f-9d3a-2f9f6a5b7d01"
                iconFile = file("icons/TgProxyFinder.ico")
            }
        }
    }
}
