// SPDX-License-Identifier: GPL-3.0-only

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
        versionCode = 18
        versionName = "1.9.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        create("beta") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".beta"
            versionNameSuffix = "-beta"
            matchingFallbacks += "debug"
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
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

// Package the repository license and point users to the revision used for this build.
abstract class LicenseAssets : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val license: RegularFileProperty

    @get:Input abstract val revision: Property<String>
    @get:OutputDirectory abstract val output: DirectoryProperty

    @TaskAction
    fun generate() {
        val dir = output.dir("licenses").get().asFile
        dir.mkdirs()
        license.get().asFile.copyTo(dir.resolve("GPL-3.0.txt"), overwrite = true)
        val projectUrl = "https://github.com/gsingh93/hacker-live-wallpaper"
        val suffix = revision.get().let { if (it.isEmpty()) "" else "/tree/$it" }
        dir.resolve("source.txt").writeText(projectUrl + suffix)
    }
}

val licenseAssets = tasks.register<LicenseAssets>("generateLicenseAssets") {
    license.set(rootProject.layout.projectDirectory.file("LICENSE"))
    output.set(layout.buildDirectory.dir("generated/licenseAssets"))
    revision.convention("")
    if (rootProject.file(".git").exists()) {
        val git = providers.exec {
            workingDir(rootProject.projectDir)
            commandLine("git", "rev-parse", "--verify", "HEAD")
            isIgnoreExitValue = true
        }
        revision.set(git.standardOutput.asText.map { it.trim() })
    }
}

androidComponents.onVariants { variant ->
    variant.sources.assets?.addGeneratedSourceDirectory(licenseAssets, LicenseAssets::output)
}

// A new dependency needs a license review before it appears in the notices.
tasks.register("verifyReleaseNotices") {
    group = "verification"
    val notices = file("src/main/assets/licenses/libraries.txt")
    val modules = configurations.getByName("releaseRuntimeClasspath")
        .incoming.artifacts.resolvedArtifacts.map { artifacts ->
            artifacts.map { it.id.componentIdentifier.displayName }.toSortedSet()
        }
    inputs.file(notices)
    inputs.property("modules", modules)
    doLast {
        val listed = notices.readLines().filter { it.count { ch -> ch == ':' } == 2 }.toSet()
        val actual = modules.get()
        check(listed == actual) {
            "Review licenses in ${notices.name}. Missing ${actual - listed}. Obsolete ${listed - actual}."
        }
    }
}
