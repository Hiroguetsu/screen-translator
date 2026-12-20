import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.compose.compiler)
}

// 릴리스 서명 값은 깃에 넣지 않는 local.properties 에 둔다. gradle.properties / -P / ORG_GRADLE_PROJECT_ 환경변수도 받는다.
val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun signingProperty(key: String): String? =
    localProperties.getProperty(key)?.takeIf { it.isNotBlank() } ?: providers.gradleProperty(key).orNull

android {
    namespace = "com.galaxy.airviewdictionary"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.galaxy.airviewdictionary"
        minSdk = 26
        targetSdk = 36
        versionCode = 20815
        versionName = "2.8.15"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    bundle {
        abi { enableSplit = true } // ABI별로 APK를 나누기
        language { enableSplit = true } // 언어별로 APK를 나누기
        density { enableSplit = true } // 해상도별로 APK를 나누기
    }
    // 키스토어 값이 없으면(공개 미러 클론 등) 서명 없이 디버그 빌드만 되게 하고, 릴리스 빌드는 멈춘다.
    val releaseStoreFile = signingProperty("KEYSTORE_FILE")
    val releaseKeyAlias = signingProperty("KEY_ALIAS")
    val releaseKeyPassword = signingProperty("KEY_PASSWORD")
    if (releaseStoreFile != null && releaseKeyAlias != null && releaseKeyPassword != null) {
        signingConfigs.create("release") {
            keyAlias = releaseKeyAlias
            keyPassword = releaseKeyPassword
            storeFile = rootProject.file(releaseStoreFile)
            storePassword = releaseKeyPassword
        }
    } else if (gradle.startParameter.taskNames.any { it.contains("Release") }) {
        throw GradleException("릴리스 서명 값 없음: local.properties 에 KEYSTORE_FILE / KEY_ALIAS / KEY_PASSWORD 를 넣을 것")
    }
    buildTypes {
        debug {
            manifestPlaceholders["ADMOB_APP_ID"] = "ca-app-pub-xxxxxxxxxxxxxxxx~xxxxxxxxxx"
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        release {
            manifestPlaceholders["ADMOB_APP_ID"] = "ca-app-pub-xxxxxxxxxxxxxxxx~xxxxxxxxxx"
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName("release")
        }
    }
    sourceSets.getByName("debug").assets.directories.add("../paddle_models/src/main/assets")
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        buildConfig = true
        compose = true
        viewBinding = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.admob)
    implementation(libs.app.review)
//    implementation(libs.app.update)

    // Architecture Components
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.service)

    // Jetpack Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.constraintlayout.compose)
    implementation(libs.androidx.dynamicanimation)
    implementation(libs.compose.foundation)

    implementation(libs.androidx.annotation)

    // datastore
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.datastore.core)
    implementation(libs.androidx.datastore.preferences)

    // Hilt
    implementation(libs.dagger.hilt.android)
    ksp(libs.dagger.hilt.android.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.androidx.work.runtime)

    // theme
    implementation(libs.material)
    // icons
    implementation(libs.material.icons.extended)

    // PP-OCRv5 추론
    implementation(libs.onnxruntime.android)
    implementation(libs.play.asset.delivery)

    // OCR: GMS
    implementation(libs.google.gms.mlkit.text.recognition)
    implementation(libs.google.gms.mlkit.text.recognition.chinese)
    implementation(libs.google.gms.mlkit.text.recognition.devanagari)
    implementation(libs.google.gms.mlkit.text.recognition.japanese)
    implementation(libs.google.gms.mlkit.text.recognition.korean)
    implementation(libs.google.mlkit.language.id)

    implementation(libs.deepl.api)

    // firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.appcheck)
    implementation(libs.firebase.appcheck.playintegrity)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.config)

    implementation(libs.gson)
    implementation(libs.squareup.retrofit2.retrofit)
    implementation(libs.squareup.retrofit2.converter.gson)
    implementation(libs.squareup.okhttp)
    implementation(libs.reorderable)

    implementation(libs.timber)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.monitor)
}
