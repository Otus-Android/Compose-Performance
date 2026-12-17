import com.android.build.api.dsl.ManagedVirtualDevice

plugins {
    alias(libs.plugins.androidTest)
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    namespace = "ru.otus.compose.perf.measure"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    defaultConfig {
        minSdk = 27
        targetSdk = libs.versions.targetSdk.get().toInt()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        testInstrumentationRunnerArguments["androidx.benchmark.suppressErrors"] = "EMULATOR"
    }

    targetProjectPath = ":app"

    testOptions.managedDevices.allDevices {
        create<ManagedVirtualDevice>("pixel6Api33") {
            device = "Pixel 6"
            apiLevel = 33
            systemImageSource = "aosp"
        }
    }
}

// Checks whether adb sees at least one online device or emulator.
// providers.exec makes the result a configuration cache input, so the check reruns on every build.
val hasConnectedDevice: Boolean = providers.exec {
    commandLine(androidComponents.sdkComponents.adb.get().asFile.absolutePath, "devices")
    isIgnoreExitValue = true
}.standardOutput.asText.get()
    .lines()
    .drop(1) // "List of devices attached"
    .any { it.trim().split(Regex("\\s+")).getOrNull(1) == "device" } // skips offline/unauthorized

// This is the configuration block for the Baseline Profile plugin.
// Generators run on a connected device if there is one,
// otherwise Gradle creates and starts the pixel6Api33 managed device.
baselineProfile {
    if (hasConnectedDevice) {
        useConnectedDevices = true
    } else {
        managedDevices += "pixel6Api33"
        useConnectedDevices = false
    }
}

dependencies {
    implementation(libs.androidx.junit)
    implementation(libs.androidx.espresso.core)
    implementation(libs.uiautomator)
    implementation(libs.benchmark.macro.junit4)

    implementation(libs.androidx.tracing.perfetto)
    implementation(libs.androidx.tracing.perfetto.binary)

}
