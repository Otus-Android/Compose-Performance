plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    signingConfigs {
        create("release") {
            storeFile =
                file("./keystore")
            storePassword = "qwerty123456"
            keyAlias = "key"
            keyPassword = "qwerty123456"
        }
    }
    namespace = "ru.otus.compose.perf"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "ru.otus.compose.perf"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isProfileable = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

composeCompiler {
    // Strong skipping is enabled by default since Kotlin 2.0.20
//    stabilityConfigurationFile = project.rootDir.resolve("stability_config.conf")
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.animation.graphics)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.kotlinx.collections.immutable)

    // Navigation and UI
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.constraintlayout.compose)

    // Retrofit and networking
    implementation(libs.squareup.retrofit2)
    implementation(libs.jakewharton.coroutines.adapter)
    implementation(libs.squareup.logging.interceptor)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)

    // Dagger Hilt
    ksp(libs.hilt.compiler)
    // Hilt bundles an older kotlin-metadata-jvm that cannot read Kotlin 2.5 metadata
    ksp(libs.kotlin.metadata.jvm)
    implementation(libs.hilt.android)

    // Hilt Jetpack components
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    // Serialization
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit.kotlinx.serialization.converter)

    // Paging
    implementation(libs.androidx.paging.runtime.ktx)
    implementation(libs.androidx.paging.compose)

    // Image loading
    implementation(libs.bumptech.glide)
    ksp(libs.glide.compiler)
    implementation(libs.accompanist.glide)
    implementation(libs.accompanist.glide.legacy)
    implementation(libs.coil.compose)
    implementation(libs.accompanist.coil)
    implementation(libs.androidx.tracing.ktx)

    implementation(libs.kotlinx.datetime)

    // Swipe to refresh
    implementation(libs.accompanist.swiperefresh)

    implementation(libs.androidx.compose.runtime.tracing)

    baselineProfile(project(":measure"))

    testImplementation(libs.junit)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)

    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}