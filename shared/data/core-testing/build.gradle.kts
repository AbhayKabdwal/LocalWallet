plugins {
    id("localwallet.feature")
    id("localwallet.room")
}

android {
    namespace = "com.localwallet.data.testing"
}

dependencies {
    implementation(projects.shared.data.core)
}
