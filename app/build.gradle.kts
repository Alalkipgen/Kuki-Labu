import java.io.FileInputStream
import java.security.MessageDigest
import java.util.Base64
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
//
// The APK carries the pack sealed (docs/DATA.md): tool/PackSeal.java
// encrypts it with the variant's pack key into hymns-pack.klp, beside the
// plain hymns-pack.meta.json sidecar. The plain pack stays in
// build/generated/hymnpack-plain/ for the JVM tests and CI checks; it
// never enters an APK.

/**
 * The pack key a variant seals with, the data-update channel it reads, and
 * that channel's public signing key (empty: no updates).
 */
data class PackKeyChoice(val keyId: String, val keyB64: String, val channel: String, val signingKey: String = "") {
    val fingerprint: String
        get() = MessageDigest.getInstance("SHA-256")
            .digest("$keyId:$keyB64".toByteArray()).joinToString("") { "%02x".format(it) }
}

// Debug builds use the public dev key in tool/keys/ and no update channel.
// A test APK seals with the staging key (TEST_PACK_KEY_B64) and reads the
// staging channel; a release with the production key (PROD_PACK_KEY_B64,
// a secret of the release environment) and the production channel. A
// local release build without that key falls back to the dev key and no
// channel, but a versioned release never does.
fun packKeyFor(buildType: String?): PackKeyChoice {
    fun env(name: String) = providers.environmentVariable(name).orNull
        ?.replace(Regex("""\s"""), "")?.takeIf { it.isNotEmpty() }
    fun checked(choice: PackKeyChoice): PackKeyChoice = choice.also {
        val bytes = runCatching { Base64.getDecoder().decode(it.keyB64) }.getOrNull()
        if (bytes?.size != 32) throw GradleException("Pack key ${it.keyId} is not 32 bytes of base64.")
    }
    fun publicKey(name: String) = rootProject.file("tool/keys/$name").readText().replace(Regex("""\s"""), "")
    val dev = PackKeyChoice("dev-1", rootProject.file("tool/keys/dev-pack.key").readText().trim(), "dev")
    if (buildType != "release") return checked(dev)
    if (testApk) {
        val key = env("TEST_PACK_KEY_B64")
            ?: throw GradleException("A test APK needs TEST_PACK_KEY_B64, the staging pack key (docs/DATA.md).")
        return checked(PackKeyChoice("test-1", key, "staging", publicKey("staging-signing.pub")))
    }
    env("PROD_PACK_KEY_B64")?.let { return checked(PackKeyChoice("prod-1", it, "prod", publicKey("prod-signing.pub"))) }
    if (providers.gradleProperty("appVersionName").isPresent) {
        throw GradleException("A versioned release needs PROD_PACK_KEY_B64, the production pack key (docs/DATA.md).")
    }
    return checked(dev)
}

abstract class PackHymnsTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val dataDir: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val scripts: ConfigurableFileCollection

    @get:Input
    abstract val releaseMode: Property<Boolean>

    @get:Input
    abstract val keyId: Property<String>

    /** SHA-256 of the key id and key: a changed key re-seals, and the key itself is no task input. */
    @get:Input
    abstract val keyFingerprint: Property<String>

    @get:Internal
    abstract val keyB64: Property<String>

    /** hymns-pack.klp and hymns-pack.meta.json: the variant's generated assets. */
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    /** The plain hymns-pack.json and its sidecar, for JVM tests and CI checks only. */
    @get:OutputDirectory
    abstract val plainDir: DirectoryProperty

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
        val plain = plainDir.get().asFile
        listOf(outDir, plain).forEach { dir -> dir.listFiles()?.forEach { it.deleteRecursively() } }
        val script = scripts.files.first { it.name == "pack_data.py" }
        val plainPack = File(plain, "hymns-pack.json")
        val plainMeta = File(plain, "hymns-pack.meta.json")
        execOps.exec {
            commandLine(
                buildList {
                    add("python3")
                    add(script.absolutePath)
                    add("--data-root")
                    add(dataDir.get().asFile.parentFile.absolutePath)
                    if (releaseMode.get()) add("--release")
                    add("--output")
                    add(plainPack.absolutePath)
                    // The launch-time "already imported?" check reads this (see docs/DECISIONS.md).
                    add("--meta")
                    add(plainMeta.absolutePath)
                },
            )
        }
        @Suppress("UNCHECKED_CAST")
        val meta = groovy.json.JsonSlurper().parse(plainMeta) as Map<String, Any?>
        val java = File(System.getProperty("java.home"), "bin/java").absolutePath
        execOps.exec {
            environment("KUKI_PACK_KEY", keyB64.get())
            commandLine(
                java, scripts.files.first { it.name == "PackSeal.java" }.absolutePath, "seal",
                "--key-env", "KUKI_PACK_KEY",
                "--key-id", keyId.get(),
                "--data-version", meta.getValue("dataVersion").toString(),
                "--content-hash", meta.getValue("contentHash").toString(),
                "--pack-mode", meta.getValue("packMode").toString(),
                plainPack.absolutePath,
                File(outDir, "hymns-pack.klp").absolutePath,
            )
        }
        plainMeta.copyTo(File(outDir, "hymns-pack.meta.json"))
    }
}

/**
 * Writes com.kukilabu.data.pack.PackKeys for one variant: its pack key id,
 * the key (split in two masked halves, so it is not one readable string
 * in the APK), its data-update channel and that channel's public
 * signing key.
 */
abstract class GeneratePackKeysTask : DefaultTask() {
    @get:Input
    abstract val keyId: Property<String>

    @get:Input
    abstract val channel: Property<String>

    @get:Input
    abstract val keyFingerprint: Property<String>

    /** The channel's public manifest-signing key (base64 X.509); empty without a channel. */
    @get:Input
    abstract val signingKey: Property<String>

    @get:Internal
    abstract val keyB64: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val key = Base64.getDecoder().decode(keyB64.get())
        val mask = MessageDigest.getInstance("SHA-256")
            .digest("kuki-labu-pack-mask:${keyFingerprint.get()}".toByteArray())
        fun bytes(values: ByteArray) = values.joinToString(", ") { it.toInt().toString() }
        val masked = ByteArray(key.size) { (key[it].toInt() xor mask[it].toInt()).toByte() }
        val dir = File(outputDir.get().asFile, "com/kukilabu/data/pack")
        outputDir.get().asFile.deleteRecursively()
        dir.mkdirs()
        File(dir, "PackKeys.java").writeText(
            """
            |package com.kukilabu.data.pack;
            |
            |/** Generated by app/build.gradle.kts: this build's hymn pack key and data-update channel. */
            |public final class PackKeys {
            |    private PackKeys() {}
            |
            |    /** The id sealed packs name in their header; a pack for another key is refused. */
            |    public static final String KEY_ID = "${keyId.get()}";
            |
            |    /** "prod", "staging", or "dev" (no data updates). */
            |    public static final String CHANNEL = "${channel.get()}";
            |
            |    /** The channel's public key for update manifest signatures (base64 X.509); empty for "dev". */
            |    public static final String SIGNING_PUBLIC_KEY = "${signingKey.get()}";
            |
            |    private static final byte[] A = { ${bytes(masked)} };
            |    private static final byte[] B = { ${bytes(mask)} };
            |
            |    /** The 32-byte AES key; a fresh copy on every call. */
            |    public static byte[] key() {
            |        byte[] key = new byte[A.length];
            |        for (int i = 0; i < key.length; i++) key[i] = (byte) (A[i] ^ B[i]);
            |        return key;
            |    }
            |}
            |""".trimMargin(),
        )
    }
}

androidComponents {
    onVariants { variant ->
        val name = variant.name.replaceFirstChar { it.uppercase() }
        // Resolved only when a task that needs it runs, so a missing key fails
        // the build that would ship it, not every Gradle invocation.
        val packKey = providers.provider { packKeyFor(variant.buildType) }
        val packTask = tasks.register<PackHymnsTask>("pack${name}Hymns") {
            group = "build"
            description = "Validate the hymn data and pack and seal the ${variant.name} hymn pack."
            dataDir.set(File(hymnDataRoot, "data"))
            scripts.from(
                rootProject.file("tool/pack_data.py"),
                rootProject.file("tool/validate_data.py"),
                rootProject.file("tool/data_root.py"),
                rootProject.file("tool/PackSeal.java"),
            )
            releaseMode.set(variant.buildType == "release" && !testApk)
            keyId.set(packKey.map { it.keyId })
            keyFingerprint.set(packKey.map { it.fingerprint })
            keyB64.set(packKey.map { it.keyB64 })
            outputDir.set(layout.buildDirectory.dir("generated/hymnpack/${variant.name}"))
            plainDir.set(layout.buildDirectory.dir("generated/hymnpack-plain/${variant.name}"))
            legacyAsset.set(layout.projectDirectory.file("src/main/assets/hymns-pack.json"))
        }
        variant.sources.assets?.addGeneratedSourceDirectory(packTask, PackHymnsTask::outputDir)
        val keysTask = tasks.register<GeneratePackKeysTask>("generate${name}PackKeys") {
            keyId.set(packKey.map { it.keyId })
            channel.set(packKey.map { it.channel })
            signingKey.set(packKey.map { it.signingKey })
            keyFingerprint.set(packKey.map { it.fingerprint })
            keyB64.set(packKey.map { it.keyB64 })
            outputDir.set(layout.buildDirectory.dir("generated/packkeys/${variant.name}"))
        }
        variant.sources.java?.addGeneratedSourceDirectory(keysTask, GeneratePackKeysTask::outputDir)
    }
}

// JVM tests (GoldenSearchTest) read the dev pack, whichever variant they
// run for, and the golden set of the same data root.
tasks.withType<Test>().configureEach {
    dependsOn("packDebugHymns")
    val devPack = layout.buildDirectory.file("generated/hymnpack-plain/debug/hymns-pack.json")
    inputs.file(devPack).withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("kukilabu.devPack", devPack.get().asFile.absolutePath)
    val golden = File(hymnDataRoot, "test-data/golden-search.tsv")
    inputs.file(golden).withPathSensitivity(PathSensitivity.NONE)
    systemProperty("kukilabu.goldenSearch", golden.absolutePath)
}
