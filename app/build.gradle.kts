plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// ---------------------------------------------------------------------------
// Signing
// Public releases should be signed with YOUR keystore, supplied in CI as
// GitHub Secrets (see .github/workflows/android-release.yml and README).
// When no keystore is supplied we fall back to the debug key so that test
// APKs produced by CI are still installable. Never ship that fallback to
// end users as a "production" identity — the signature would change later.
// ---------------------------------------------------------------------------
val ciKeystorePath = System.getenv("MYMARK_KEYSTORE_FILE")
    ?: (project.findProperty("mymark.keystore.file") as String?)
val ciKeystorePassword = System.getenv("MYMARK_KEYSTORE_PASSWORD")
    ?: (project.findProperty("mymark.keystore.password") as String?)
val ciKeyAlias = System.getenv("MYMARK_KEY_ALIAS")
    ?: (project.findProperty("mymark.key.alias") as String?)
val ciKeyPassword = System.getenv("MYMARK_KEY_PASSWORD")
    ?: (project.findProperty("mymark.key.password") as String?)
val hasCiKeystore = !ciKeystorePath.isNullOrBlank() && file(ciKeystorePath).exists()

android {
    namespace = "com.mymark.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mymark.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 10
        versionName = "1.6.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        if (hasCiKeystore) {
            create("ciRelease") {
                storeFile = file(ciKeystorePath!!)
                storePassword = ciKeystorePassword
                keyAlias = ciKeyAlias
                keyPassword = ciKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (hasCiKeystore) {
                signingConfigs.getByName("ciRelease")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        compose = true
        buildConfig = true // BuildConfig.VERSION_NAME drives the in-app updater
    }

    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.androidx.exifinterface)
    implementation(libs.coil.compose)
    // Real liquid glass (backdrop capture + blur + lens refraction) for the bar
    implementation(libs.kyant.backdrop)

    testImplementation(libs.junit)
}
