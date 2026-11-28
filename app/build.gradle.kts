plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// One universal APK (website release, F-Droid) when built with -PuniversalApk=true; otherwise one small APK per CPU type.
val universalApk = providers.gradleProperty("universalApk").orNull == "true"

// Release signing comes from the environment (CI) or from gradle properties (~/.gradle/gradle.properties); never from the repo.
val keystoreFile = System.getenv("KEYSTORE_FILE") ?: providers.gradleProperty("RELEASE_STORE_FILE").orNull
val keystorePassword = System.getenv("KEYSTORE_PASSWORD") ?: providers.gradleProperty("RELEASE_STORE_PASSWORD").orNull
val keyAliasName = System.getenv("KEY_ALIAS") ?: providers.gradleProperty("RELEASE_KEY_ALIAS").orNull
val keyPasswordValue = System.getenv("KEY_PASSWORD") ?: providers.gradleProperty("RELEASE_KEY_PASSWORD").orNull
val canSignRelease = keystoreFile != null && keystorePassword != null && keyAliasName != null && keyPasswordValue != null

android {
    namespace = "app.pteronpdf"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.md_palash.pdfreader"
        minSdk = 21
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        // UI is English only: drop the translated strings that Material/AndroidX bring along.
        resourceConfigurations += listOf("en")
    }

    signingConfigs {
        if (canSignRelease) create("release") {
            storeFile = file(keystoreFile!!)
            storePassword = keystorePassword
            keyAlias = keyAliasName
            keyPassword = keyPasswordValue
        }
    }

    buildTypes {
        release {
            // Unsigned when no keystore is given (F-Droid signs its own builds; local builds just come out unsigned).
            if (canSignRelease) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // Same as release (minified + shrunk) but signed with the debug key, so it installs
        // without a production keystore. Use its size as the real APK size.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            isDebuggable = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        // Skip the null-check calls Kotlin inserts into every function: smaller dex, slightly faster on low-end phones.
        freeCompilerArgs += listOf(
            "-Xno-param-assertions", "-Xno-call-assertions", "-Xno-receiver-assertions",
            // lambdas and string templates become small invokedynamic calls instead of one generated class each: smaller dex, less to load at start
            "-Xlambdas=indy", "-Xsam-conversions=indy", "-Xstring-concat=indy-with-constants",
        )
    }
    buildFeatures { compose = true }

    // One small APK per CPU type instead of one big APK holding all of them. A phone only needs its own,
    // so every device is supported and nobody downloads native code they can't run.
    //   arm64-v8a   = nearly all phones since ~2016      armeabi-v7a = older / low-end 32-bit phones
    //   x86_64, x86 = Chromebooks, emulators, a few tablets
    splits {
        abi {
            isEnable = !universalApk
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
            isUniversalApk = false
        }
    }

    // Don't embed the dependency list (only useful for Play's own tooling).
    dependenciesInfo { includeInApk = false; includeInBundle = false }

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/*.version", "/META-INF/*.kotlin_module", "DebugProbesKt.bin", "kotlin-tooling-metadata.json", "/kotlin/**")
        // Compress native libs inside the APK: the APK file is roughly half the size, and it is also the only
        // mode that is safe on Android 5/6 (those can't run libs straight out of the APK).
        // Trade-off: the phone keeps an extracted copy after install. Set to false to favour on-device space over APK size.
        jniLibs.useLegacyPackaging = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    // Installs the pre-compiled "baseline profile" that Compose ships, so the app starts faster and janks less on first runs (less CPU, less battery).
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Same engine family as PyMuPDF on desktop -> identical rendering,
    // search, annotations and save behaviour. (AGPL — see README.)
    implementation("com.artifex.mupdf:fitz:1.24.10")
}
