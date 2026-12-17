plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.vikram.expressiveisland"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.vikram.expressiveisland"
        minSdk = 29
        targetSdk = 36
        versionCode = 10
        versionName = "0.1.8"
        buildConfigField("String", "BUILD_RUN_NUMBER", "\"${System.getenv("GITHUB_RUN_NUMBER") ?: "local"}\"")
        buildConfigField("String", "BUILD_RUN_ID", "\"${System.getenv("GITHUB_RUN_ID") ?: ""}\"")
        buildConfigField("String", "BUILD_COMMIT", "\"${System.getenv("GITHUB_SHA") ?: ""}\"")
        buildConfigField("String", "BUILD_BRANCH", "\"${System.getenv("GITHUB_REF_NAME") ?: "local"}\"")
    }

    val releaseStoreFile = providers.gradleProperty("releaseStoreFile").orNull
        ?: System.getenv("EXPRESSIVE_RELEASE_STORE_FILE")
    val releaseStorePassword = providers.gradleProperty("releaseStorePassword").orNull
        ?: System.getenv("EXPRESSIVE_RELEASE_STORE_PASSWORD")
    val releaseKeyAlias = providers.gradleProperty("releaseKeyAlias").orNull
        ?: System.getenv("EXPRESSIVE_RELEASE_KEY_ALIAS")
    val releaseKeyPassword = providers.gradleProperty("releaseKeyPassword").orNull
        ?: System.getenv("EXPRESSIVE_RELEASE_KEY_PASSWORD")

    val debugStoreFile = System.getenv("EXPRESSIVE_DEBUG_STORE_FILE")
    val debugStorePassword = System.getenv("EXPRESSIVE_DEBUG_STORE_PASSWORD")
    val debugKeyAlias = System.getenv("EXPRESSIVE_DEBUG_KEY_ALIAS")
    val debugKeyPassword = System.getenv("EXPRESSIVE_DEBUG_KEY_PASSWORD")

    if (releaseStoreFile != null && releaseStorePassword != null &&
        releaseKeyAlias != null && releaseKeyPassword != null
    ) {
        signingConfigs {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    // CI can sign development APKs with a dedicated debug keystore from GitHub Secrets.
    // Local debug builds keep Android's default debug signing when these values are absent.
    if (debugStoreFile != null && debugStorePassword != null &&
        debugKeyAlias != null && debugKeyPassword != null
    ) {
        signingConfigs.getByName("debug").apply {
            storeFile = file(debugStoreFile)
            storePassword = debugStorePassword
            keyAlias = debugKeyAlias
            keyPassword = debugKeyPassword
        }
    }

    buildTypes {
        debug {
            // Keep development and production installs side-by-side without sharing app data.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }

        release {
            // Keep release builds optimized without embedding signing credentials in source.
            isMinifyEnabled = true
            isShrinkResources = true
            if (releaseStoreFile != null && releaseStorePassword != null &&
                releaseKeyAlias != null && releaseKeyPassword != null
            ) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    // AGP's ProduceStateDoesNotAssignValue detector currently reports false positives for
    // valid produceState blocks where the assignment is nested in withContext/when branches.
    // All current occurrences assign value; suppress only this detector rather than changing
    // working Compose state logic just to satisfy the lint heuristic.
    lint {
        disable += "ProduceStateDoesNotAssignValue"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.savedstate)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.lottie.compose)
    implementation("sh.calvin.reorderable:reorderable:3.1.0")

    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    implementation(libs.hiddenapibypass)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
