plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val releaseKeystorePath = System.getenv("ANDROID_KEYSTORE_PATH")
val releaseStorePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD") ?: ""
val releaseKeyAlias = System.getenv("ANDROID_KEY_ALIAS") ?: ""
val releaseKeyPassword = System.getenv("ANDROID_KEY_PASSWORD") ?: ""
val buildVersionCode = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 5
val buildVersionName = System.getenv("VERSION_NAME") ?: "0.3.1-remaster"
val robolectricDepsDir = System.getenv("NITRO_ROBOLECTRIC_DEPS")?.trim()

android {
    namespace = "dev.nitroos"
    compileSdk = 35

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "dev.nitroos"
        minSdk = 26
        targetSdk = 35
        versionCode = buildVersionCode
        versionName = buildVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (releaseKeystorePath != null) {
                storeFile = file(releaseKeystorePath)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            // Only attach a release signing config when keystore secrets are supplied.
            if (releaseKeystorePath != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    // Separate, honestly-labelled artifacts per platform:
    //  mobile      - phone/tablet app (also carries the TV screen + redirect)
    //  tvlauncher  - TV-only glass launcher (HOME + LEANBACK, no phone/dialer parts)
    //  tvos        - TV-only OS-style shell preview (still an app, not firmware)
    flavorDimensions += "platform"
    productFlavors {
        create("mobile") {
            dimension = "platform"
            buildConfigField("String", "EDITION", "\"mobile\"")
        }
        create("tvlauncher") {
            dimension = "platform"
            buildConfigField("String", "EDITION", "\"tvlauncher\"")
            versionNameSuffix = "-tvlauncher"
        }
        create("tvos") {
            dimension = "platform"
            buildConfigField("String", "EDITION", "\"tvos\"")
            versionNameSuffix = "-tv-os-preview"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { test ->
                // Local/offline runs can point Robolectric at a pre-downloaded
                // android-all-instrumented jar instead of fetching from Maven Central.
                if (!robolectricDepsDir.isNullOrEmpty()) {
                    test.systemProperty("robolectric.offline", "true")
                    test.systemProperty("robolectric.dependency.dir", robolectricDepsDir)
                }
            }
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:core:1.6.1")
}
