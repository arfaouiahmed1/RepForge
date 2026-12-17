// Logo and brand colours only, so the phone and watch apps share one source without the watch
// pulling in phone Material components.
plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.repforge.core.brand"
    compileSdk = libs.versions.compileSdk.get().toInt()
    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
    }
}
