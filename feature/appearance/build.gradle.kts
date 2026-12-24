plugins {
    id("localwallet.feature")
}

android {
    namespace = "com.localwallet.appearance"
}

dependencies {
    implementation(projects.shared.base)
    implementation(projects.shared.data.core)
    implementation(projects.shared.domain)
    implementation(projects.shared.ui.core)
    implementation(projects.shared.ui.navigation)
    implementation(projects.temp.oldDesign)

    implementation(libs.datastore)

    testImplementation(projects.shared.ui.testing)
}
