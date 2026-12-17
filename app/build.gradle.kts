plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.gulshansingh.hackerlivewallpaper"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.gulshansingh.hackerlivewallpaper"
        minSdk = 24
        targetSdk = 35
        versionCode = 14
        versionName = "1.8.3"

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
    implementation(libs.preference)
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.colorpickerpreference)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
