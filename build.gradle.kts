plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room3) apply false
    alias(libs.plugins.spotless)
}

// VERSION is the single source of the release number; release.yml refuses tags that differ.
val versionName = rootProject.file("VERSION").readText().trim()
val versionParts = versionName.split(".").map(String::toInt)
require(versionParts.size == 3 && versionParts.all { it in 0..99 } && versionParts.any { it > 0 }) {
    "VERSION must be MAJOR.MINOR.PATCH, each part 0-99 and not all zero, got '$versionName'"
}
extra["appVersionName"] = versionName
// Monotonic for every SemVer bump: 1.2.3 -> 10203.
extra["appVersionCode"] = versionParts[0] * 10_000 + versionParts[1] * 100 + versionParts[2]

spotless {
    kotlin {
        target("**/*.kt")
        // Skill folders hold third-party sample code, not ours.
        targetExclude("**/build/**", ".agents/**", ".claude/**")
        ktlint(libs.versions.ktlint.get())
    }
    kotlinGradle {
        target("**/*.gradle.kts")
        // Skill folders hold third-party sample code, not ours.
        targetExclude("**/build/**", ".agents/**", ".claude/**")
        ktlint(libs.versions.ktlint.get())
    }
}
