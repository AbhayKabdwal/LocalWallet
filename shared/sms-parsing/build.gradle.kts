plugins {
    id("localwallet.feature")
}

android {
    namespace = "com.localwallet.sms"
}

dependencies {
    implementation(projects.shared.base)
    implementation(projects.shared.data.model)
}
