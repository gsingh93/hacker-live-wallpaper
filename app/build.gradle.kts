plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.gulshansingh.hackerlivewallpaper"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.gulshansingh.hackerlivewallpaper"
        minSdk = 24
        targetSdk = 37
        versionCode = 15
        versionName = "1.8.4"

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
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    constraints {
        // Older Lifecycle lint checks reference APIs removed in AGP 9.
        implementation(libs.lifecycle.runtime.ktx)
    }
    implementation(libs.preference)
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.colorpickerview)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
