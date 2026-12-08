plugins {
    id("escapy-kmp-library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

kotlin {
    android {
        namespace = "fr.skyle.escapy.data"

        withHostTest {
        }
    }

    sourceSets {
        commonMain.dependencies {
            // Kotlinx
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.core)
            // The scenario.json of an archive, written for people to read and edit
            implementation(libs.kotlinx.serialization.json)

            // Koin
            implementation(libs.koin.core)

            // Firebase: the iOS SDK comes through Swift Package Manager, see iosApp/CLAUDE.md
            implementation(libs.gitlive.firebase.app)
            implementation(libs.gitlive.firebase.auth)
            implementation(libs.gitlive.firebase.firestore)
            implementation(libs.gitlive.firebase.functions)
            implementation(libs.gitlive.firebase.storage)
        }

        androidMain.dependencies {
            // Koin
            implementation(libs.koin.android)

            // RevenueCat, the purchases of the premium: on Android only until the products of the
            // App Store exist (ADR-0007); its Kotlin API is the multiplatform one
            implementation(libs.revenuecat.purchases)
        }

        commonTest.dependencies {
            implementation(libs.test.kotlin)
            implementation(libs.test.kotlinx.coroutines)
        }
    }
}
