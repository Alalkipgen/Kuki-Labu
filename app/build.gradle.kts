import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    // AGP 9 has built-in Kotlin: the kotlin-android plugin must NOT be
    // applied (hard error since AGP 9.0). See CI run 46647865388.
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Release signing comes from keystore.properties (local, gitignored) or
// environment variables (CI). See docs/DECISIONS.md: the keystore
// itself never enters this repo.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) load(FileInputStream(f))
}
fun signingValue(propKey: String, envKey: String): String? =
    keystoreProps.getProperty(propKey) ?: System.getenv(envKey)

android {
    namespace = "com.kukilabu.app"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.kukilabu.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            storeFile = signingValue("storeFile", "KEYSTORE_PATH")?.let { file(it) }
            storePassword = signingValue("storePassword", "KEYSTORE_PASSWORD")
            keyAlias = signingValue("keyAlias", "KEY_ALIAS")
            keyPassword = signingValue("keyPassword", "KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Instrumented tests read two committed inputs as test-APK assets:
    // the exported Room schemas (MigrationTestHelper loads
    // <db-class>/<version>.json) and test-data/golden-search.tsv (the
    // on-device FTS test runs the same golden set as the JVM harness).
    sourceSets {
        getByName("androidTest").assets.srcDirs(
            "$projectDir/schemas",
            rootProject.file("test-data").absolutePath,
        )
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

ksp {
    arg("room.schemaLocation", "${projectDir}/schemas")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform(libs.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.material3)
    implementation(libs.material.icons)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.navigation.compose)
    implementation(libs.haze)
    implementation(libs.haze.blur)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    implementation(libs.sqlite.bundled)
    ksp(libs.room.compiler)

    implementation(libs.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.room.testing)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)
}

// pack-data: validate data/ and pack it into a single asset the app
// imports on first launch. Release builds exclude books whose rights
// are not settled (see docs/DECISIONS.md).
tasks.register<Exec>("packData") {
    group = "build"
    description = "Validate and pack hymn data into app assets."
    // Release builds pass -PreleasePack: the pack then excludes books whose
    // rights are not settled (the release rule in docs/DECISIONS.md). The
    // release workflow sets the property; a plain local release build
    // without it packs everything, so releases are cut by the workflow.
    val releasePack = providers.gradleProperty("releasePack").isPresent
    // Absolute path: Exec runs with the app/ project dir as working dir,
    // but the script lives at the repo root.
    val args = mutableListOf("python3", rootProject.file("tool/pack_data.py").absolutePath)
    if (releasePack) args += "--release"
    commandLine(args)
    inputs.dir(rootProject.layout.projectDirectory.dir("data"))
    inputs.property("releasePack", releasePack)
    outputs.file(layout.projectDirectory.file("src/main/assets/hymns-pack.json"))
}
tasks.named("preBuild").configure { dependsOn("packData") }
