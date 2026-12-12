plugins {
    `kotlin-dsl`
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
    compileOnly(libs.detekt.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "digitalwallet.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidCompose") {
            id = "digitalwallet.android.compose"
            implementationClass = "AndroidComposeConventionPlugin"
        }
        register("detekt") {
            id = "digitalwallet.detekt"
            implementationClass = "DetektConventionPlugin"
        }
    }
}
