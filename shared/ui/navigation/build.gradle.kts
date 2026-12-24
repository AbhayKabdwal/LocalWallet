plugins {
    id("localwallet.feature")
}

android {
    namespace = "com.localwallet.navigation"
}

dependencies {
    implementation(projects.shared.base)
    implementation(projects.shared.domain)
    implementation(projects.shared.ui.core)
}
