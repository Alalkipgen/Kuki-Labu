import java.io.FileInputStream
import java.util.Properties
import javax.inject.Inject
import org.gradle.process.ExecOperations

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

// Test APKs (docs/DECISIONS.md D-50, D-51): -PtestApk=true builds the
// release build type signed with the separate TEST key (environment
// variables TEST_KEYSTORE_PATH, TEST_KEYSTORE_PASSWORD, TEST_KEY_ALIAS,
// TEST_KEY_PASSWORD) instead of the production key, adds "-test[.N]" to
// the version name (N from -PtestBuildNumber) and packs every book of
// the real hymn data, like a debug build. Only .github/workflows/test-apk.yml sets
// it; without it nothing changes and release builds stay settled-only.
val testApk: Boolean = providers.gradleProperty("testApk").orNull.toBoolean()
val testBuildNumber: String? = providers.gradleProperty("testBuildNumber").orNull?.also {
    if (!Regex("""[1-9]\d{0,8}""").matches(it)) throw GradleException("testBuildNumber '$it' is not a positive number")
}

// The app version comes from the release tag: release.yml passes
// -PappVersionName=X.Y.Z (from tag vX.Y.Z) and the code is derived as
// X*10000 + Y*100 + Z, the same shape the in-app updater parses. Local
// builds without the property are 0.0.0 (code 1; debug shows 0.0.0-dev),
// so they can never pass for a published release (see docs/DECISIONS.md).
val appVersionName: String = providers.gradleProperty("appVersionName").orNull ?: "0.0.0"
val appVersionCode: Int = run {
    val m = Regex("""(0|[1-9]\d{0,2})\.(0|[1-9]\d?)\.(0|[1-9]\d?)""").matchEntire(appVersionName)
        ?: throw GradleException("appVersionName '$appVersionName' is not MAJOR.MINOR.PATCH")
    val (major, minor, patch) = m.destructured
    maxOf(1, major.toInt() * 10000 + minor.toInt() * 100 + patch.toInt())
}

// Hymn data root (docs/DATA.md; the same order as tool/data_root.py): the
// directory holding data/ and test-data/golden-search.tsv. KUKI_DATA_ROOT,
// else private-data/ (a clone of the private Kuki-Labu-Data repository),
// else fixtures/ - the synthetic public corpus every pull request uses.
val hymnDataRoot: File = run {
    fun hasData(dir: File) = File(dir, "data/manifest.json").isFile
    val explicit = providers.environmentVariable("KUKI_DATA_ROOT").orNull?.takeIf { it.isNotBlank() }
    val private = rootProject.file("private-data")
    when {
        explicit != null -> File(explicit).absoluteFile.also {
            if (!hasData(it)) throw GradleException("KUKI_DATA_ROOT $it has no data/manifest.json")
        }
        hasData(private) -> private
        else -> rootProject.file("fixtures")
    }
}
val hymnDataIsFixture: Boolean =
    (groovy.json.JsonSlurper().parse(File(hymnDataRoot, "data/manifest.json")) as Map<*, *>)["fixture"] == true
// What leaves CI for phones - a published release or a test APK - carries
// the real hymns, never the synthetic fixture.
if (hymnDataIsFixture && (testApk || providers.gradleProperty("appVersionName").isPresent)) {
    throw GradleException(
        "This build needs the real hymn data: clone Kuki-Labu-Data into private-data/ or set KUKI_DATA_ROOT " +
            "(found only the synthetic fixture at $hymnDataRoot).",
    )
}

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
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            storeFile = signingValue("storeFile", "KEYSTORE_PATH")?.let { file(it) }
            storePassword = signingValue("storePassword", "KEYSTORE_PASSWORD")
            keyAlias = signingValue("keyAlias", "KEY_ALIAS")
            keyPassword = signingValue("keyPassword", "KEY_PASSWORD")
        }
        create("test") {
            storeFile = System.getenv("TEST_KEYSTORE_PATH")?.let { file(it) }
            storePassword = System.getenv("TEST_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("TEST_KEY_ALIAS")
            keyPassword = System.getenv("TEST_KEY_PASSWORD")
        }
    }

    buildTypes {
        // Dev builds carry every book in data/, including unsettled ones, so
        // they get their own application ID: a dev build can never update a
        // production install, or be updated by one (see docs/DECISIONS.md).
        debug {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName(if (testApk) "test" else "release")
            if (testApk) versionNameSuffix = "-test" + testBuildNumber?.let { ".$it" }.orEmpty()
            // Phones only. The bundled SQLite library is about 1.2 MB per ABI,
            // and x86 / x86_64 serve emulators and a few Chromebooks. Debug
            // builds keep every ABI, so the x86_64 emulator tests are
            // unaffected (see docs/DECISIONS.md).
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Instrumented tests read committed inputs as test-APK assets: the
    // exported Room schemas (MigrationTestHelper loads
    // <db-class>/<version>.json), test-data/ and the data root's
    // golden-search.tsv (the on-device FTS test runs the same golden set
    // as the JVM harness, against the same corpus).
    sourceSets {
        getByName("androidTest").assets.srcDirs(
            "$projectDir/schemas",
            rootProject.file("test-data").absolutePath,
            File(hymnDataRoot, "test-data").absolutePath,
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
    implementation(libs.play.services.auth)
    implementation(libs.work.runtime)

    testImplementation(libs.junit)
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.room.testing)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)
}

// Hymn pack: one generated asset per variant (see docs/DECISIONS.md).
// Release variants always pack with --release, which excludes books whose
// rights are not settled; no Gradle property is needed, and a plain local
// release build is settled-only too. Debug variants pack every book for
// development, and so does a test APK (-PtestApk=true, D-51). The pack is
// generated under build/, never into src/.
abstract class PackHymnsTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val dataDir: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val scripts: ConfigurableFileCollection

    @get:Input
    abstract val releaseMode: Property<Boolean>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    /** The old committed pack location; a stale copy there would shadow the generated pack. */
    @get:Internal
    abstract val legacyAsset: RegularFileProperty

    @get:Inject
    abstract val execOps: ExecOperations

    @TaskAction
    fun pack() {
        val legacy = legacyAsset.get().asFile
        if (legacy.exists()) {
            logger.warn("Removing stale ${legacy.path}: the hymn pack is now generated per variant under build/.")
            legacy.delete()
        }
        val outDir = outputDir.get().asFile
        outDir.listFiles()?.forEach { it.deleteRecursively() }
        val script = scripts.files.first { it.name == "pack_data.py" }
        execOps.exec {
            commandLine(
                buildList {
                    add("python3")
                    add(script.absolutePath)
                    add("--data-root")
                    add(dataDir.get().asFile.parentFile.absolutePath)
                    if (releaseMode.get()) add("--release")
                    add("--output")
                    add(File(outDir, "hymns-pack.json").absolutePath)
                    // The launch-time "already imported?" check reads this (see docs/DECISIONS.md).
                    add("--meta")
                    add(File(outDir, "hymns-pack.meta.json").absolutePath)
                },
            )
        }
    }
}

androidComponents {
    onVariants { variant ->
        val name = variant.name.replaceFirstChar { it.uppercase() }
        val packTask = tasks.register<PackHymnsTask>("pack${name}Hymns") {
            group = "build"
            description = "Validate data/ and pack the ${variant.name} hymn pack."
            dataDir.set(File(hymnDataRoot, "data"))
            scripts.from(
                rootProject.file("tool/pack_data.py"),
                rootProject.file("tool/validate_data.py"),
                rootProject.file("tool/data_root.py"),
            )
            releaseMode.set(variant.buildType == "release" && !testApk)
            outputDir.set(layout.buildDirectory.dir("generated/hymnpack/${variant.name}"))
            legacyAsset.set(layout.projectDirectory.file("src/main/assets/hymns-pack.json"))
        }
        variant.sources.assets?.addGeneratedSourceDirectory(packTask, PackHymnsTask::outputDir)
    }
}

// JVM tests (GoldenSearchTest) read the dev pack, whichever variant they
// run for, and the golden set of the same data root.
tasks.withType<Test>().configureEach {
    dependsOn("packDebugHymns")
    val devPack = layout.buildDirectory.file("generated/hymnpack/debug/hymns-pack.json")
    inputs.file(devPack).withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("kukilabu.devPack", devPack.get().asFile.absolutePath)
    val golden = File(hymnDataRoot, "test-data/golden-search.tsv")
    inputs.file(golden).withPathSensitivity(PathSensitivity.NONE)
    systemProperty("kukilabu.goldenSearch", golden.absolutePath)
}
