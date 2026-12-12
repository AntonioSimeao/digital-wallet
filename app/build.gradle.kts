plugins {
    alias(libs.plugins.digitalwallet.android.application)
    alias(libs.plugins.digitalwallet.android.compose)
}

android {
    namespace = "com.antoniosimeao.digitalwallet"

    defaultConfig {
        applicationId = "com.antoniosimeao.digitalwallet"
        versionCode = 1
        versionName = "0.1.0"
    }
}

dependencies {
    implementation(libs.androidx.activity.compose)
}
