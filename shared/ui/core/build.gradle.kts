plugins {
    id("localwallet.feature")
}

android {
    namespace = "com.localwallet.ui"
}

dependencies {
    implementation(projects.shared.base)
    implementation(projects.shared.domain)
}