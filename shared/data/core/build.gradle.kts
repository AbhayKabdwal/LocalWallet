plugins {
    id("localwallet.feature")
    id("localwallet.room")
    id("localwallet.integration.testing")
}

android {
    namespace = "com.localwallet.data"
}

dependencies {
    implementation(projects.shared.base)
    api(projects.shared.data.model)

    api(libs.datastore)

    testImplementation(projects.shared.data.modelTesting)
    androidTestImplementation(libs.bundles.integration.testing)
}
