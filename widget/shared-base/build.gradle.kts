plugins {
    id("localwallet.widget")
}

android {
    namespace = "com.localwallet.widget"
}

dependencies {
    implementation(projects.shared.base)
    implementation(projects.shared.domain)
    implementation(projects.shared.ui.core)
}
