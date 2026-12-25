plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.repforge.core.sound"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }
    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api(project(":core:model"))
    implementation(project(":core:brand"))
    implementation(project(":core:designsystem"))
    implementation(libs.androidx.core.ktx)

    testImplementation(libs.junit)
}
