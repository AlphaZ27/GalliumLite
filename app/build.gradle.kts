plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example.galliumlite"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.example.galliumlite"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
//    room {
//        schemaDirectory("$projectDir/schemas")
//        generateKotlin = true
//    }
}

dependencies {

    // Room (database)
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion") // For Coroutines support
    ksp("androidx.room:room-compiler:$roomVersion")

    // Document file
    implementation("androidx.documentfile:documentfile:1.1.0")

    // EPUB Parsing
    implementation(libs.epublib.core) {
        exclude(group = "org.slf4j")
        exclude(group = "xmlpull")
    }
    implementation(libs.slf4j.android)

    // PDF Viewer
    implementation("com.github.barteksc:android-pdf-viewer:2.8.2")


    // Jetpack Compose (UI)
    implementation("androidx.compose.ui:ui:1.6.0")
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    // Serialization (optional but recommended for JSON fields like 'locator')
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.0")

    // javax Inject
    implementation("javax.inject:javax.inject:1")

    // WorkManager
    implementation(libs.androidx.work.runtime.ktx)

    // Coil for image loading and Material Icons for icons
    implementation(libs.coil.compose)
    implementation(libs.androidx.material.icons.extended)

    // Datastore for Saving Preferences
    implementation(libs.androidx.datastore.preferences)


    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}