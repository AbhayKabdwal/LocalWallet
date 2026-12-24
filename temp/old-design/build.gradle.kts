plugins {
    id("localwallet.feature")
}

android {
    namespace = "com.localwallet.design"
}

dependencies {
    implementation(projects.shared.base)
    implementation(projects.shared.ui.core)

    implementation(projects.shared.domain)
}