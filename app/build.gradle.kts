import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.sentinel"
    compileSdk = 35

    val localProperties = Properties().apply {
        rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
    }
    fun signingValue(propertyName: String, environmentName: String): String? =
        System.getenv(environmentName)?.takeIf { it.isNotBlank() }
            ?: localProperties.getProperty(propertyName)?.takeIf { it.isNotBlank() }
            ?: (project.findProperty(propertyName) as? String)?.takeIf { it.isNotBlank() }

    val apiBaseUrl = (project.findProperty("sentinelApiBaseUrl") as? String)
        ?.takeIf { it.isNotBlank() }
        ?.let { if (it.endsWith("/")) it else "$it/" }
        ?: "https://api.sentinel.invalid/"
    val releaseKeystorePath = signingValue("sentinelKeystoreFile", "SENTINEL_KEYSTORE_FILE")
    val releaseKeystorePassword = signingValue("sentinelKeystorePassword", "SENTINEL_KEYSTORE_PASSWORD")
    val releaseKeyAlias = signingValue("sentinelKeyAlias", "SENTINEL_KEY_ALIAS")
    val releaseKeyPassword = signingValue("sentinelKeyPassword", "SENTINEL_KEY_PASSWORD")
    val releaseSigningValues = listOf(
        releaseKeystorePath,
        releaseKeystorePassword,
        releaseKeyAlias,
        releaseKeyPassword,
    )
    val hasReleaseSigning = releaseSigningValues.all { !it.isNullOrBlank() }
    if (!hasReleaseSigning && releaseSigningValues.any { !it.isNullOrBlank() }) {
        error(
            "Release signing is incomplete. Set all of: " +
                "sentinelKeystoreFile, sentinelKeystorePassword, sentinelKeyAlias, " +
                "sentinelKeyPassword in local.properties, -P flags, or " +
                "SENTINEL_KEYSTORE_FILE, SENTINEL_KEYSTORE_PASSWORD, " +
                "SENTINEL_KEY_ALIAS, SENTINEL_KEY_PASSWORD environment variables."
        )
    }

    signingConfigs {
        create("release") {
            if (hasReleaseSigning) {
                storeFile = rootProject.file(releaseKeystorePath!!)
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    defaultConfig {
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        applicationId = "com.sentinel"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0-phase1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/DEPENDENCIES"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.retrofit.core)
    implementation(libs.retrofit.kotlinx.serialization.converter)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging.interceptor)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.androidx.datastore.preferences)

    implementation(libs.coil.compose)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}
