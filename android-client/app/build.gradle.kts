import java.util.Properties
import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
}

val localConfig = Properties().apply {
    rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
}

fun configValue(name: String, fallback: String = ""): String =
    providers.gradleProperty(name).orNull ?: localConfig.getProperty(name, fallback)

fun javaString(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\""

val releaseConfigCheck = tasks.register("validateReleaseConfig") {
    val url = configValue("API_BASE_URL")
    val clientId = configValue("GOOGLE_WEB_CLIENT_ID")
    inputs.property("apiBaseUrl", url)
    inputs.property("googleClientId", clientId)
    doLast {
        val parsed = runCatching { URI(url) }.getOrNull()
        require(parsed != null && parsed.scheme == "https" && !parsed.host.isNullOrBlank() &&
            parsed.userInfo == null && parsed.query == null && parsed.fragment == null &&
            parsed.host.lowercase() !in setOf("localhost", "127.0.0.1", "::1", "[::1]")) {
            "Release requires a valid HTTPS API_BASE_URL"
        }
        require(clientId.endsWith(".apps.googleusercontent.com") && clientId.length > ".apps.googleusercontent.com".length &&
            clientId.none { it.isWhitespace() }) { "Release requires GOOGLE_WEB_CLIENT_ID" }
    }
}

tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(releaseConfigCheck) }

android {
    namespace = "com.example.game2048"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.game2048"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", javaString(configValue("GOOGLE_WEB_CLIENT_ID")))
        buildConfigField("String", "API_BASE_URL", javaString(configValue("API_BASE_URL", "http://127.0.0.1:8080/")))

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.google.identity)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(project(":game-core"))
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation("androidx.compose.animation:animation-core")
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

