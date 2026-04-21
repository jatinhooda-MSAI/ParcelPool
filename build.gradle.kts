plugins {
    alias(libs.plugins.android.application)  apply false
    alias(libs.plugins.kotlin.android)       apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp)                  apply false
    alias(libs.plugins.hilt)                 apply false
    // Phase 2 — FCM: uncomment after adding app/google-services.json from Firebase Console
    alias(libs.plugins.google.services)      apply false
}
