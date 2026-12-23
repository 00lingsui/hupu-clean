plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.hupu.clean"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.hupu.clean"
        minSdk = 26
        targetSdk = 34
        versionCode = 6
        versionName = "1.2.1"
        resourceConfigurations += listOf("zh")
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // LSPosed/Vector 不校验签名来源，debug key 签名即可正常加载
            signingConfig = signingConfigs.getByName("debug")
        }
        getByName("debug") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    sourceSets["main"].java.srcDirs("src/main/java", "src/main/kotlin")
    sourceSets["main"].resources.srcDirs("src/main/resources")

    buildFeatures {
        buildConfig = false
        resValues = false
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }

    packaging {
        resources.excludes += setOf(
            "META-INF/*.version",
            "META-INF/com/android/build/gradle/**",
            "META-INF/version-control-info.textproto",
            "kotlin-tooling-metadata.json",
            "kotlin/**",
            "DebugProbesKt.bin",
            "*.kotlin_module"
        )
    }
}

dependencies {
    // Xposed API 102（LSPosed 2.0 / Vector 2.2）。
    // compileOnly：不打包进 APK，运行时由框架注入实现。
    compileOnly("io.github.libxposed:api:102.0.0")
    // 纯注解依赖，同样不打包
    compileOnly("androidx.annotation:annotation:1.9.1")
}
