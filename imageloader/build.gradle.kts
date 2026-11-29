plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.jack.imageloader"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
        consumerProguardFiles("consumer-rules.pro")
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
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = false
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    api(libs.androidx.annotation)

    // 现代主流默认图片加载引擎：Coil 3 (Kotlin-first & Coroutines 原生)
    implementation(libs.coil)
    implementation(libs.coil.network.okhttp)

    // 备选兼容图片加载引擎：Glide 5 (可通过 ImageLoaderUtils.setProvider 按需切换)
    implementation(libs.glide)

    testImplementation(libs.junit)
}
