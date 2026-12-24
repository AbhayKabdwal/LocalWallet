plugins {
    id("localwallet.feature")
}

android {
    namespace = "com.localwallet.settings"
}

dependencies {
    implementation(projects.feature.autoBackup)
    implementation(projects.shared.base)
    implementation(projects.shared.data.core)
    implementation(projects.shared.domain)
    implementation(projects.shared.ui.core)
    implementation(projects.shared.ui.navigation)
    implementation(projects.temp.legacyCode)
    implementation(projects.temp.oldDesign)
    implementation(projects.widget.balance)

    testImplementation(projects.shared.ui.testing)
}
