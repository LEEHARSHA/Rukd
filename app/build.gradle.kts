import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)

    id("com.google.gms.google-services")
}

val geminiApiKey =
    project.rootProject.file("local.properties")
        .inputStream()
        .use {
            Properties().apply {
                load(it)
            }
        }
        .getProperty("GEMINI_API_KEY") ?: ""

kotlin {
    jvmToolchain(17)

    compilerOptions {
        freeCompilerArgs.add(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api"
        )
    }
}

android {

    namespace = "com.example.lgfitness"

    compileSdk = 35

    defaultConfig {

        applicationId = "com.example.lgfitness"

        minSdk = 26
        targetSdk = 35

        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField(
            "String",
            "GEMINI_API_KEY",
            "\"$geminiApiKey\""
        )
    }

    buildTypes {

        release {

            isMinifyEnabled = false

            proguardFiles(
                getDefaultProguardFile(
                    "proguard-android-optimize.txt"
                ),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {

        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)

    implementation(libs.androidx.lifecycle.runtime.ktx)

    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.androidx.activity.compose)

    implementation(
        platform(libs.androidx.compose.bom)
    )

    implementation(libs.androidx.compose.ui)

    implementation(libs.androidx.compose.ui.graphics)

    implementation(
        libs.androidx.compose.ui.tooling.preview
    )

    implementation(libs.androidx.compose.material3)

    implementation(
        libs.androidx.compose.material.icons.extended
    )

    // Networking
    implementation(libs.retrofit)

    implementation(libs.retrofit.gson)

    implementation(libs.okhttp)

    implementation(libs.okhttp.logging)

    // Firebase
    implementation(
        platform("com.google.firebase:firebase-bom:33.5.1")
    )

    implementation(
        "com.google.firebase:firebase-auth"
    )

    // Google Sign In
    implementation(
        "com.google.android.gms:play-services-auth:21.2.0"
    )

    // Image Loading
    implementation(
        "io.coil-kt:coil-compose:2.7.0"
    )

    // Health Connect
    implementation(libs.androidx.health.connect.client)

    // DataStore
    implementation(libs.androidx.datastore.preferences)

    // Google Generative AI SDK (Gemini 2.0 Flash)
    implementation("com.google.ai.client.generativeai:generativeai:0.9.0")

    testImplementation(libs.junit)

    androidTestImplementation(
        libs.androidx.junit
    )

    androidTestImplementation(
        libs.androidx.espresso.core
    )

    androidTestImplementation(
        platform(libs.androidx.compose.bom)
    )

    androidTestImplementation(
        libs.androidx.compose.ui.test.junit4
    )

    debugImplementation(
        libs.androidx.compose.ui.tooling
    )

    debugImplementation(
        libs.androidx.compose.ui.test.manifest
    )
}
