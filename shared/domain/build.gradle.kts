plugins {
    id("localwallet.feature")
    id("localwallet.integration.testing")
    id("localwallet.room")
}

android {
    namespace = "com.localwallet.domain"
}

dependencies {
    implementation(projects.shared.base)
    implementation(projects.shared.data.core)

    implementation(libs.androidx.work)
    implementation(libs.datastore)
    implementation(libs.bundles.opencsv)

    testImplementation(projects.shared.data.modelTesting)
    testImplementation(projects.shared.data.coreTesting)

    androidTestImplementation(libs.bundles.integration.testing)
    androidTestImplementation(libs.mockk.android)
}