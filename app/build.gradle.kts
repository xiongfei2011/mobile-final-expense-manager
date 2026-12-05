plugins {
    alias(libs.plugins.android.application)
    // Reads app/google-services.json (project expense-manager-2b37d).
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.example.expensemanager"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.expensemanager"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        javaCompileOptions {
            annotationProcessorOptions {
                arguments += mapOf("room.schemaLocation" to "$projectDir/schemas")
            }
        }
    }

    sourceSets {
        getByName("androidTest").assets.srcDir("$projectDir/schemas")
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)

    // Room Database
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)

    // ViewModel & LiveData
    implementation(libs.lifecycle.livedata)
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.8.4")

    // Charts on the Report tab
    implementation(libs.mpandroidchart)
    // Reads receipts on the phone itself, no key; the model comes with Google Play services, not in the APK.
    implementation(libs.mlkit.text.recognition)

    // App lock: fingerprint/face/screen lock prompt, and knowing when the whole app goes to the background
    implementation(libs.biometric)
    implementation(libs.lifecycle.process)

    // Sign-in with email and password or a phone number and SMS code. The BoM picks matching versions.
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    // Cloud copy of the data under users/{uid}/..., merged by updatedAt.
    implementation(libs.firebase.firestore)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.room.testing)
    androidTestImplementation(libs.core.testing)
}