plugins {
    id("localwallet.feature")
}

android {
    namespace = "com.localwallet.data.model.testing"
}

dependencies {
    implementation(projects.shared.data.model)

    implementation(libs.bundles.testing)
}