// Plugins are declared once here and applied per module. Versions live in
// gradle/libs.versions.toml (see docs/DECISIONS.md D-5).
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
}
