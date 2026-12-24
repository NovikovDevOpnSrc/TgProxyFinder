import java.text.SimpleDateFormat
import java.util.Date

// Версия и номер автобилда, единые для всех модулей.
// Номер сборки: ГГММДДЧЧ (монотонный, влезает в Int для versionCode).
val appVersion: String by extra("1.3.1")
val buildStamp: String by extra(SimpleDateFormat("yyMMddHH").format(Date()))

plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.compose.compiler) apply false
}
