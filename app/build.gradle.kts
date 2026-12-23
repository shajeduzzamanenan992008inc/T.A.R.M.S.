plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.secrets)
}

android {
    namespace = "com.tarms.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.tarms.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "DEFAULT_BACKEND_URL", "\"\"")
    }

    val releaseStoreFilePath = (findProperty("TARMS_RELEASE_STORE_FILE") as String?)
        ?: System.getenv("TARMS_RELEASE_STORE_FILE").orEmpty()
    val releaseStorePassword = (findProperty("TARMS_RELEASE_STORE_PASSWORD") as String?)
        ?: System.getenv("TARMS_RELEASE_STORE_PASSWORD").orEmpty()
    val releaseKeyAlias = (findProperty("TARMS_RELEASE_KEY_ALIAS") as String?)
        ?: System.getenv("TARMS_RELEASE_KEY_ALIAS").orEmpty()
    val releaseKeyPassword = (findProperty("TARMS_RELEASE_KEY_PASSWORD") as String?)
        ?: System.getenv("TARMS_RELEASE_KEY_PASSWORD").orEmpty()
    val hasDebugKeystore = file("${rootDir}/debug.keystore").isFile
    val hasReleaseSigning = releaseStoreFilePath.isNotBlank() &&
        file(releaseStoreFilePath).isFile &&
        releaseStorePassword.isNotBlank() &&
        releaseKeyAlias.isNotBlank() &&
        releaseKeyPassword.isNotBlank()

    signingConfigs {
        if (hasDebugKeystore) {
            create("debugConfig") {
                storeFile = file("${rootDir}/debug.keystore")
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFilePath)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            // Optional A/B isolation toggle: -PTARMS_RELEASE_DISABLE_R8=true builds a signed
            // release APK/AAB with R8 and resource shrinking disabled to isolate runtime issues.
            val disableReleaseR8 = (findProperty("TARMS_RELEASE_DISABLE_R8") as String?)?.toBoolean() ?: false
            isMinifyEnabled = !disableReleaseR8
            isShrinkResources = !disableReleaseR8
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            // AGP 9.0.1 requires proguard-android-optimize.txt (proguard-android.txt is removed).
            // Because AGP 9.0.1's bundled R8 cannot parse Kotlin 2.4.21 metadata yet,
            // proguard-rules.pro sets -dontoptimize alongside full keep rules (and res/raw/keep.xml)
            // so release APK/AAB runtime behavior matches debug while staying minified/shrunk.
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
            // Without a project-local debug.keystore, fall back to AGP's default
            // debug signing so CI can build without a committed keystore.
            if (hasDebugKeystore) {
                signingConfig = signingConfigs.getByName("debugConfig")
            }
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

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.maxHeapSize = "1024m"
                it.forkEvery = 4
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

secrets {
    propertiesFileName = ".env"
    defaultPropertiesFileName = ".env.example"
    // Expose only Telegram bot client secrets via BuildConfig; never embed backend or signing secrets in the APK.
    ignoreList.add("sdk.*")
    ignoreList.add("NODE_ENV")
    ignoreList.add("PORT")
    ignoreList.add("HOST")
    ignoreList.add("PUBLIC_BASE_URL")
    ignoreList.add("TRUST_PROXY")
    ignoreList.add("TARMS_.*")
    ignoreList.add("TELEGRAM_BOT_TOKEN")
    ignoreList.add("TELEGRAM_CHAT_ID")
    ignoreList.add("TELEGRAM_ALLOWED_CHAT_IDS")
    ignoreList.add("TELEGRAM_WEBHOOK_SECRET")
    ignoreList.add("TELEGRAM_POLLING_ENABLED")
    ignoreList.add("STUN_URLS")
    ignoreList.add("TURN_.*")
    ignoreList.add("PAIRING_.*")
    ignoreList.add("SESSION_.*")
    ignoreList.add("ACCESS_TOKEN_.*")
    ignoreList.add("RATE_LIMIT_.*")
    ignoreList.add("MAX_BODY_BYTES")
    ignoreList.add("LOW_BATTERY_.*")
    ignoreList.add("OFFLINE_GRACE_.*")
    ignoreList.add("COMMAND_TTL_.*")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.window.size)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.retrofit.core)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)
    implementation(libs.mlkit.language.id)
    implementation(libs.stream.webrtc.android)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.work.testing)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.okhttp.mockwebserver)
}

tasks.register("verifyReleaseSigningConfig") {
    group = "verification"
    description = "Validates whether production release signing credentials are configured without exposing secret values."
    doLast {
        val storePath = (project.findProperty("TARMS_RELEASE_STORE_FILE") as String?)
            ?: System.getenv("TARMS_RELEASE_STORE_FILE").orEmpty()
        val storePwd = (project.findProperty("TARMS_RELEASE_STORE_PASSWORD") as String?)
            ?: System.getenv("TARMS_RELEASE_STORE_PASSWORD").orEmpty()
        val alias = (project.findProperty("TARMS_RELEASE_KEY_ALIAS") as String?)
            ?: System.getenv("TARMS_RELEASE_KEY_ALIAS").orEmpty()
        val keyPwd = (project.findProperty("TARMS_RELEASE_KEY_PASSWORD") as String?)
            ?: System.getenv("TARMS_RELEASE_KEY_PASSWORD").orEmpty()
        val missing = mutableListOf<String>()
        if (storePath.isBlank() || !project.file(storePath).isFile) missing.add("TARMS_RELEASE_STORE_FILE")
        if (storePwd.isBlank()) missing.add("TARMS_RELEASE_STORE_PASSWORD")
        if (alias.isBlank()) missing.add("TARMS_RELEASE_KEY_ALIAS")
        if (keyPwd.isBlank()) missing.add("TARMS_RELEASE_KEY_PASSWORD")
        val requireSigned = (project.findProperty("requireSignedRelease") as String?)?.toBoolean() ?: false
        if (missing.isNotEmpty()) {
            val msg = "RELEASE_SIGNING_STATUS=UNSIGNED (missing: ${missing.joinToString(", ")})"
            if (requireSigned) {
                throw GradleException("$msg. Refusing to treat an unsigned release build as production-signed.")
            } else {
                logger.warn(msg)
            }
        } else {
            logger.lifecycle("RELEASE_SIGNING_STATUS=CONFIGURED (keystore file exists; secret values withheld)")
        }
    }
}

