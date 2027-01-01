import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    // AGP 9.x tích hợp sẵn Kotlin; giữ kotlin.android sẽ xung đột classpath plugin.
    // alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp.plugin)
    // Đã tắt plugin kotlin.serialization vì chưa khai báo trong libs.versions.toml và mã nguồn không dùng.
    // alias(libs.plugins.kotlin.serialization)
}

fun baseVersionName(): String =
    rootProject.file("VERSION").takeIf { it.isFile }
        ?.readText()?.trim()?.takeIf { it.isNotEmpty() }
        ?: "2.3.0"

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use { stream ->
        localProperties.load(stream)
    }
}

// Kiểm tra khóa ký phát hành từ biến môi trường (hỗ trợ cả NOVACRAFT_* và AMBER_*)
val releaseKeystoreFile: File? = (System.getenv("NOVACRAFT_KEYSTORE_FILE") ?: System.getenv("AMBER_KEYSTORE_FILE"))
    ?.takeIf { it.isNotBlank() }
    ?.let { File(it) }
    ?.takeIf { it.isFile }
val releaseKeystorePassword: String? = (System.getenv("NOVACRAFT_KEYSTORE_PASSWORD") ?: System.getenv("AMBER_KEYSTORE_PASSWORD"))
    ?.trim()
    ?.takeIf { it.isNotEmpty() }
val hasReleaseKey = releaseKeystoreFile != null && releaseKeystorePassword != null

val rootDebugKeystore = rootProject.file("debug.keystore")

android {
    namespace = "com.aistudio.novacraft.launcher"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.aistudio.novacraft.launcher"
        minSdk = 26
        targetSdk = 35
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()?.let { 200 + it } ?: 220
        versionName = (System.getenv("NOVACRAFT_VERSION_NAME") ?: System.getenv("AMBER_VERSION_NAME"))
            ?.trim()?.takeIf { it.isNotEmpty() } ?: baseVersionName()

        // Cấu hình khóa buildKeys & CURSEFORGE_API_KEY được khai báo bên dưới sau khi xác định ABI.

        // Cấu hình APK cho màn hình chờ trò chơi, tiết kiệm bộ nhớ qua Rust (Horizon) và kiểu giao diện hợp nhất.
        val horizonProps = Properties()
        val rootHorizonPropsFile = rootProject.file("horizon-engine.properties")
        if (rootHorizonPropsFile.isFile) {
            rootHorizonPropsFile.inputStream().use { stream ->
                horizonProps.load(stream)
            }
        }
        val apkHorizonPropsFile = file("src/main/assets/horizon-engine.properties")
        if (apkHorizonPropsFile.isFile) {
            apkHorizonPropsFile.inputStream().use { stream ->
                horizonProps.load(stream)
            }
        }
        fun hProp(key: String, envKey: String, default: String): String =
            (System.getenv(envKey) ?: horizonProps.getProperty(key) ?: default).trim().ifEmpty { default }
        fun hBool(key: String, envKey: String, default: Boolean): Boolean =
            hProp(key, envKey, default.toString()).equals("true", ignoreCase = true)
        fun hInt(key: String, envKey: String, default: Int, minVal: Int, maxVal: Int): Int =
            hProp(key, envKey, default.toString()).toIntOrNull()?.coerceIn(minVal, maxVal) ?: default
        fun hLong(key: String, envKey: String, default: Long, minVal: Long, maxVal: Long): Long =
            hProp(key, envKey, default.toString()).toLongOrNull()?.coerceIn(minVal, maxVal) ?: default
        fun hSafeStr(raw: String): String = raw.replace("\\", "").replace("\"", "").take(32)

        buildConfigField("boolean", "RUST_MEMORY_SAVER_ENABLED", hBool("rust_memory_saver_enabled", "NOVACRAFT_RUST_MEM_SAVER", true).toString())
        val rustTrimThresholdMb = hInt("rust_memory_trim_threshold_mb", "NOVACRAFT_RUST_TRIM_MB", 1024, 256, 4096)
        val rustLowEndAggressiveTrim = hBool("rust_low_end_aggressive_trim", "NOVACRAFT_RUST_AGGRESSIVE_TRIM", true)
        buildConfigField("int", "RUST_MEMORY_TRIM_THRESHOLD_MB", rustTrimThresholdMb.toString())
        buildConfigField("boolean", "RUST_LOW_END_AGGRESSIVE_TRIM", rustLowEndAggressiveTrim.toString())
        buildConfigField("boolean", "RUST_WAITING_SCREEN_ENABLED", hBool("rust_waiting_screen_enabled", "NOVACRAFT_RUST_WAIT_UI", true).toString())
        buildConfigField("int", "RUST_WAITING_LOG_CAP", hInt("rust_waiting_log_cap", "NOVACRAFT_RUST_WAIT_LOG_CAP", 24, 12, 200).toString())
        buildConfigField("long", "RUST_WAITING_TICK_MS", "${hLong("rust_waiting_tick_ms", "NOVACRAFT_RUST_WAIT_TICK_MS", 350L, 160L, 2000L)}L")
        buildConfigField("long", "RUST_MEM_POLL_MS", "${hLong("rust_mem_poll_ms", "NOVACRAFT_RUST_MEM_POLL_MS", 1500L, 1000L, 10000L)}L")
        buildConfigField("long", "RUST_JAVA_GC_COOLDOWN_MS", "${hLong("rust_java_gc_cooldown_ms", "NOVACRAFT_RUST_GC_COOLDOWN_MS", 6000L, 3000L, 60000L)}L")
        buildConfigField("boolean", "RUST_JAVA_FAST_BOOT_ENABLED", hBool("rust_java_fast_boot", "NOVACRAFT_RUST_JAVA_FAST_BOOT", true).toString())
        buildConfigField("boolean", "RUST_SKIP_SYNC_GC_ON_WAIT", hBool("rust_skip_sync_gc_on_wait", "NOVACRAFT_RUST_SKIP_SYNC_GC", true).toString())
        buildConfigField("boolean", "RUST_GC_ON_CRITICAL_TRIM", hBool("rust_gc_on_critical_trim", "NOVACRAFT_RUST_GC_CRITICAL", true).toString())
        buildConfigField("boolean", "RUST_DISABLE_BACKDROP_BLUR_ON_WAIT", hBool("rust_disable_backdrop_blur_on_wait", "NOVACRAFT_RUST_NO_BLUR_WAIT", true).toString())
        buildConfigField("int", "RUST_INSTALL_MAX_CONCURRENCY", hInt("rust_install_max_concurrency", "NOVACRAFT_RUST_INSTALL_CONC", 16, 4, 32).toString())
        buildConfigField("int", "RUST_MOD_MAX_CONCURRENCY", hInt("rust_mod_max_concurrency", "NOVACRAFT_RUST_MOD_CONC", 4, 2, 10).toString())
        buildConfigField("int", "RUST_DOWNLOAD_MAX_RETRIES", hInt("rust_download_max_retries", "NOVACRAFT_RUST_DL_RETRIES", 4, 1, 6).toString())
        buildConfigField("String", "APK_UNIFIED_UI_STYLE", "\"" + hSafeStr(hProp("unified_ui_style", "NOVACRAFT_UNIFIED_UI_STYLE", "default").lowercase()) + "\"")
        buildConfigField("String", "HORIZON_ENGINE_PROFILE", "\"" + hSafeStr(hProp("profile", "HORIZON_ENGINE_PROFILE", "release").lowercase()) + "\"")
        buildConfigField("String", "HORIZON_PATCH_SET", "\"" + hSafeStr(hProp("patch_set", "HORIZON_ENGINE_PATCH_SET", "")) + "\"")
        project.extensions.extraProperties["novacraftRustTrimThresholdMb"] = rustTrimThresholdMb
        project.extensions.extraProperties["novacraftRustAggressiveTrim"] = rustLowEndAggressiveTrim

        // Đọc thông tin crate trực tiếp từ Cargo workspace gốc để đồng bộ cấu hình Kotlin ↔ Rust.
        val rootCargoText = rootProject.file("Cargo.toml").takeIf { it.isFile }?.readText().orEmpty()
        val memCargoText = rootProject.file("rust/mem_saver/Cargo.toml").takeIf { it.isFile }?.readText().orEmpty()
        val cargoCrateName = Regex("""(?m)^\s*name\s*=\s*"([^"]+)"""")
            .find(memCargoText)?.groupValues?.getOrNull(1) ?: "novacraft_rust_mem"
        val cargoCrateVersion = Regex("""(?m)^\s*version\s*=\s*"([^"]+)"""")
            .find(memCargoText)?.groupValues?.getOrNull(1)
            ?: Regex("""(?m)^\s*version\s*=\s*"([^"]+)"""")
                .find(rootCargoText)?.groupValues?.getOrNull(1)
            ?: "0.1.0"
        buildConfigField("String", "RUST_CARGO_CRATE", "\"" + hSafeStr(cargoCrateName) + "\"")
        buildConfigField("String", "RUST_CARGO_VERSION", "\"" + hSafeStr(cargoCrateVersion) + "\"")

        // Tự động phát hiện kiến trúc máy host & hỗ trợ đóng gói nhiều ABI NDK cùng arm64-v8a khi cần.
        val hostOsRaw = System.getProperty("os.name").orEmpty().lowercase()
        val hostArchRaw = System.getProperty("os.arch").orEmpty().lowercase()
        val ndkHostTag = when {
            hostOsRaw.contains("mac") || hostOsRaw.contains("darwin") ->
                if (hostArchRaw.contains("aarch64") || hostArchRaw.contains("arm64")) "darwin-arm64" else "darwin-x86_64"
            hostOsRaw.contains("win") -> "windows-x86_64"
            else ->
                if (hostArchRaw.contains("aarch64") || hostArchRaw.contains("arm64")) "linux-arm64" else "linux-x86_64"
        }
        val supportedAbis = linkedSetOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
        val explicitAbisProp = (System.getenv("NOVACRAFT_ABIS")
            ?: (project.findProperty("novacraft.abis") as? String)
            ?: "").trim()
        val extraAbisProp = (System.getenv("NOVACRAFT_EXTRA_ABIS")
            ?: (project.findProperty("novacraft.extraAbis") as? String)
            ?: hProp("extra_abis", "NOVACRAFT_EXTRA_ABIS", "")).trim()
        val autoDetectExtraAbis = (System.getenv("NOVACRAFT_AUTO_ABIS") ?: "true")
            .equals("true", ignoreCase = true)

        val resolvedAbis = linkedSetOf<String>()
        if (explicitAbisProp.isNotEmpty()) {
            explicitAbisProp.split(',', ';', ' ')
                .map { it.trim() }
                .filter { it in supportedAbis }
                .forEach { resolvedAbis.add(it) }
        }
        if (resolvedAbis.isEmpty()) {
            resolvedAbis.add("arm64-v8a")
        }
        if (extraAbisProp.isNotEmpty()) {
            extraAbisProp.split(',', ';', ' ')
                .map { it.trim() }
                .filter { it in supportedAbis }
                .forEach { resolvedAbis.add(it) }
        }
        if (autoDetectExtraAbis) {
            file("src/main/jniLibs").listFiles()
                ?.filter { dir ->
                    dir.isDirectory &&
                        dir.name in supportedAbis &&
                        (dir.listFiles { f -> f.isFile && f.extension == "so" }?.isNotEmpty() == true)
                }
                ?.sortedBy { it.name }
                ?.forEach { resolvedAbis.add(it.name) }
        }
        val enabledNdkAbis = resolvedAbis.toList()
        project.extensions.extraProperties["novacraftEnabledAbis"] = enabledNdkAbis
        project.extensions.extraProperties["novacraftNdkHostTag"] = ndkHostTag

        buildConfigField("String", "HOST_ARCH", "\"" + hSafeStr(hostArchRaw.ifEmpty { "unknown" }) + "\"")
        buildConfigField("String", "NDK_HOST_TAG", "\"" + hSafeStr(ndkHostTag) + "\"")
        buildConfigField("String", "ENABLED_NDK_ABIS", "\"" + hSafeStr(enabledNdkAbis.joinToString(",")) + "\"")

        // Đọc bí mật từ biến môi trường, tệp .env (không commit), hoặc tệp khóa tùy chọn ở thư mục gốc.
        val dotEnvProps = mutableMapOf<String, String>()
        val dotEnvFile = rootProject.file(".env")
        if (dotEnvFile.isFile) {
            dotEnvFile.forEachLine { rawLine ->
                val line = rawLine.trim()
                if (line.isEmpty() || line.startsWith("#")) return@forEachLine
                val sep = line.indexOf('=')
                if (sep <= 0) return@forEachLine
                val k = line.substring(0, sep).trim()
                val v = line.substring(sep + 1).trim().removeSurrounding("\"").removeSurrounding("'")
                if (k.isNotEmpty() && v.isNotEmpty()) dotEnvProps[k] = v
            }
        }
        fun getKeyFromLocal(envKey: String, fileName: String, defaultValue: String): String {
            System.getenv(envKey)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
            dotEnvProps[envKey]?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
            val keyFile = rootProject.file(fileName)
            if (keyFile.isFile) {
                keyFile.readText().trim().takeIf { it.isNotEmpty() }?.let { return it }
            }
            return defaultValue
        }
        fun escapeBuildConfigStr(raw: String): String =
            raw.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "")
                .replace("\r", "")
        fun sanitizeApiKey(raw: String): String =
            raw.filter { !it.isWhitespace() && it != '"' && it != '\\' }
        class BuildKeysScope(private val emitter: (String, String) -> Unit) {
            fun string(name: String, value: String, @Suppress("UNUSED_PARAMETER") escape: Boolean = true) {
                emitter(name, value)
            }
        }
        fun buildKeys(block: BuildKeysScope.() -> Unit) {
            BuildKeysScope { name, value ->
                buildConfigField("String", name, "\"" + escapeBuildConfigStr(value) + "\"")
            }.block()
        }

        val launcherAPPName = "NovaCraft Launcher"
        val launcherName = "novacraft"
        val launcherShortName = "NovaCraft"
        val launcherUrl = "https://www.xbox.com/games/store/minecraft-java-bedrock-edition-for-pc/9nxp44l49shj"
        val defaultOAuthClientID = "00000000402b5328"
        val defaultCurseForgeApiKey = ""
        val projectArch = enabledNdkAbis.joinToString(",")
        val resolvedCurseForgeApiKey = sanitizeApiKey(
            getKeyFromLocal("CURSEFORGE_API_KEY", ".curseforge_api.txt", defaultCurseForgeApiKey)
        )
        val resolvedOAuthClientId = sanitizeApiKey(
            getKeyFromLocal("OAUTH_CLIENT_ID", ".oauth_client_id.txt", defaultOAuthClientID)
        ).ifEmpty { defaultOAuthClientID }

        buildKeys {
            string("OAUTH_CLIENT_ID", resolvedOAuthClientId, true)
            string("MS_OAUTH_CLIENT_ID", defaultOAuthClientID, true)
            string("LAUNCHER_NAME", launcherAPPName, true)
            string("LAUNCHER_IDENTIFIER", launcherName, true)
            string("LAUNCHER_SHORT_NAME", launcherShortName, true)
            string("URL_HOME", launcherUrl, true)
            string("CURSEFORGE_API", resolvedCurseForgeApiKey, true)
            string("BUILD_ARCH", projectArch)
        }
        // Tương thích ngược với BuildConfig.CURSEFORGE_API_KEY hiện có trong mã nguồn.
        buildConfigField("String", "CURSEFORGE_API_KEY", "\"" + resolvedCurseForgeApiKey + "\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        multiDexEnabled = false

        ndk {
            abiFilters.clear()
            abiFilters.addAll(enabledNdkAbis)
        }
    }

    signingConfigs {
        if (rootDebugKeystore.isFile) {
            create("debugConfig") {
                storeFile = rootDebugKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
        if (hasReleaseKey) {
            create("amberRelease") {
                storeFile = releaseKeystoreFile
                storeType = "pkcs12"
                storePassword = releaseKeystorePassword
                keyAlias = "amber"
                keyPassword = releaseKeystorePassword
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    val resolvedDebugSigning = if (rootDebugKeystore.isFile) {
        signingConfigs.getByName("debugConfig")
    } else {
        signingConfigs.getByName("debug")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            signingConfig = if (hasReleaseKey) {
                signingConfigs.getByName("amberRelease")
            } else {
                resolvedDebugSigning
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        create("productionRelease") {
            initWith(getByName("release"))
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            matchingFallbacks.add("release")
            signingConfig = if (hasReleaseKey) {
                signingConfigs.getByName("amberRelease")
            } else {
                resolvedDebugSigning
            }
        }
        debug {
            isMinifyEnabled = true
            isShrinkResources = false
            isDebuggable = true
            signingConfig = resolvedDebugSigning
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // minSdk = 26 đã hỗ trợ sẵn java.time & java.nio.file; tắt desugaring giúp gộp trọn vào 1 classes.dex duy nhất.
        isCoreLibraryDesugaringEnabled = false
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    androidResources {
        noCompress += listOf("zip", "xz")
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
            pickFirsts += listOf(
                "**/libc++_shared.so",
                "**/libhorizon_android.so",
                "**/libnovacraft_rust_mem.so",
                "**/libnovacraft_rust_assets.so",
                "**/libopenal.so",
                "**/libSDL2.so",
                "**/libSDL3.so",
                "**/libbytehook.so"
            )
        }

        resources {
            pickFirsts += setOf("**/kotlin/**", "**/org/**")
            excludes += listOf(
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
                "META-INF/*.kotlin_module",
                "META-INF/DEPENDENCIES",
                "META-INF/com/android/build/**",
                "META-INF/version-control-info.textproto",
                "META-INF/*.version",
                "google/**",
                "kotlin/**",
                "okhttp3/internal/publicsuffix/publicsuffixes.gz",
                "org/mozilla/javascript/resources/Messages_*.properties",
                "DebugProbesKt.bin",
                "META-INF/**/LICENSE.txt",
                "META-INF/**/LICENSE",
                "META-INF/**/LICENSE.md",
                "META-INF/*.md",
                "/META-INF/CONTRIBUTORS.md",
                "/META-INF/README*",
                "/META-INF/INDEX.LIST",
                "**/*.proto"
            )
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

configurations.all {
    exclude(group = "androidx.privacysandbox.ads", module = "ads-adservices")
    exclude(group = "androidx.privacysandbox.ads", module = "ads-adservices-java")
    exclude(group = "com.google.android.gms", module = "play-services-ads-identifier")
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-annotation-processing-gradle")
}

dependencies {
    // Tắt coreLibraryDesugaring (minSdk 26 hỗ trợ gốc NIO/Time) để tránh tách classes2.dex
    // coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation("androidx.compose.material:material-icons-extended")

    implementation(libs.gson)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.commons.compress)
    implementation(libs.xz)
    implementation(libs.bytehook)
    // Klien proxy resmi mod TouchController (LGPL-3.0). Dipanggil lewat refleksi, lihat TouchControllerBridge.
    implementation(libs.proxy.client.android)
    implementation("androidx.webkit:webkit:1.12.1")
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)

    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.coil.compose)

    // ---- Các thư viện không được mã nguồn sử dụng (đã chú thích để tối ưu dung lượng APK & tốc độ build) ----
    // implementation("androidx.multidex:multidex:2.0.1")
    // implementation("androidx.appcompat:appcompat:1.7.0")
    // implementation("androidx.lifecycle:lifecycle-process:2.7.0")
    // implementation("androidx.datastore:datastore-preferences:1.1.1")
    // implementation("androidx.work:work-runtime-ktx:2.9.1")
    // implementation("androidx.biometric:biometric-ktx:1.2.0-alpha05")
    // implementation("androidx.navigation:navigation-compose:2.8.5")
    // implementation("androidx.media3:media3-exoplayer:1.5.1")
    // implementation("io.ktor:ktor-client-core:2.3.8")
    // implementation("io.coil-kt:coil-compose:2.7.0")
    // implementation("com.github.bumptech.glide:glide:4.16.0")
    // implementation("com.google.android.gms:play-services-cast-framework:21.4.0")
    // implementation("com.google.guava:guava:33.3.1-android")
    // implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.2")
    // implementation("com.jakewharton.timber:timber:5.0.1")
    // implementation("com.materialkolor:material-kolor:1.4.0")
    // implementation("com.valentinilk.shimmer:compose-shimmer:1.2.0")
    // implementation("sh.calvin.reorderable:reorderable:1.3.2")
    // implementation("com.atilika.kuromoji:kuromoji-ipadic:0.9.0")
    // implementation("com.github.TeamNewPipe:NewPipeExtractor:v0.26.5")
    // implementation("com.github.yalantis:ucrop:2.2.8")
    // implementation("org.apache.commons:commons-lang3:3.14.0")
    // implementation("androidx.palette:palette-ktx:1.0.0")
    // implementation("androidx.graphics:graphics-shapes:1.0.0-alpha05")
    // implementation("androidx.mediarouter:mediarouter:1.7.0")
    // implementation("androidx.browser:browser:1.8.0")
    // implementation(files("libs/opennbt-1.6-full.jar"))
    // implementation(files("libs/horizon-natives-merged.aar")) // Trùng .so với jniLibs/arm64-v8a & kéo theo libspirv-cross 40MB + 32-bit
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        freeCompilerArgs.addAll(
            "-opt-in=kotlin.RequiresOptIn",
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi",
            "-opt-in=androidx.compose.foundation.layout.ExperimentalLayoutApi",
            "-opt-in=androidx.compose.ui.ExperimentalComposeUiApi",
            "-opt-in=kotlinx.coroutines.ExperimentalCoroutinesApi",
            "-opt-in=kotlinx.coroutines.FlowPreview"
        )
    }
}

tasks.matching { it.name.contains("AarMetadata") }.configureEach {
    enabled = false
}

fun publishApkAtomically(src: File, destDirs: List<File>) {
    if (!src.isFile) return
    for (dir in destDirs) {
        dir.mkdirs()
        val tmp = File(dir, "${src.name}.tmp")
        val target = File(dir, src.name)
        src.copyTo(tmp, overwrite = true)
        Files.move(
            tmp.toPath(),
            target.toPath(),
            StandardCopyOption.REPLACE_EXISTING,
            StandardCopyOption.ATOMIC_MOVE
        )
    }
}

tasks.register("copyDebugApkToOutputs") {
    val srcApk = layout.buildDirectory.file("outputs/apk/debug/app-debug.apk")
    val outDir = rootProject.layout.projectDirectory.dir("build-outputs").asFile
    val dotOutDir = rootProject.layout.projectDirectory.dir(".build-outputs").asFile
    doLast {
        publishApkAtomically(srcApk.get().asFile, listOf(outDir, dotOutDir))
    }
}

tasks.matching { it.name == "assembleDebug" }.configureEach {
    finalizedBy("copyDebugApkToOutputs")
}

tasks.register("copyReleaseApkToOutputs") {
    val releaseDir = layout.buildDirectory.dir("outputs/apk/release")
    val prodReleaseDir = layout.buildDirectory.dir("outputs/apk/productionRelease")
    val outDir = rootProject.layout.projectDirectory.dir("build-outputs").asFile
    val dotOutDir = rootProject.layout.projectDirectory.dir(".build-outputs").asFile
    doLast {
        for (dir in listOf(releaseDir.get().asFile, prodReleaseDir.get().asFile)) {
            dir.listFiles { f -> f.isFile && f.extension == "apk" }?.forEach { apk ->
                publishApkAtomically(apk, listOf(outDir, dotOutDir))
            }
        }
    }
}

tasks.matching { it.name == "assembleRelease" || it.name == "assembleProductionRelease" }.configureEach {
    finalizedBy("copyReleaseApkToOutputs")
}

// ---- Pemangkasan simbol pustaka native (jaring pengaman ukuran) ----
fun findLlvmStrip(): File? {
    val exe = if (System.getProperty("os.name").lowercase().contains("win")) "llvm-strip.exe" else "llvm-strip"
    val roots = mutableListOf<File>()
    for (key in listOf("ANDROID_NDK_HOME", "ANDROID_NDK_ROOT", "ANDROID_NDK_LATEST_HOME")) {
        System.getenv(key)?.takeIf { it.isNotBlank() }?.let { roots.add(File(it)) }
    }
    for (key in listOf("ANDROID_HOME", "ANDROID_SDK_ROOT")) {
        System.getenv(key)?.takeIf { it.isNotBlank() }?.let { sdk ->
            File(sdk, "ndk").listFiles()?.sortedByDescending { it.name }?.let { roots.addAll(it) }
        }
    }
    for (root in roots) {
        val hosts = File(root, "toolchains/llvm/prebuilt").listFiles() ?: continue
        for (host in hosts) {
            val tool = File(host, "bin/$exe")
            if (tool.isFile) return tool
        }
    }
    for (dir in (System.getenv("PATH") ?: "").split(File.pathSeparator)) {
        if (dir.isBlank()) continue
        val tool = File(dir, exe)
        if (tool.isFile && tool.canExecute()) return tool
    }
    return null
}

// True bila berkas ELF 64-bit little-endian punya tabel simbol (.symtab, SHT_SYMTAB = 2)
// atau bagian debug (.debug* / .zdebug*).
fun elfHasSymbolsOrDebug(file: File): Boolean {
    try {
        RandomAccessFile(file, "r").use { raf ->
            val len = raf.length()
            if (len < 64) return false
            val header = ByteArray(64)
            raf.readFully(header)
            val isElf = header[0].toInt() == 0x7F && header[1].toInt() == 'E'.code &&
                header[2].toInt() == 'L'.code && header[3].toInt() == 'F'.code
            if (!isElf || header[4].toInt() != 2 || header[5].toInt() != 1) return false
            val head = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
            val shoff = head.getLong(0x28)
            val shentsize = head.getShort(0x3A).toInt() and 0xFFFF
            val shnum = head.getShort(0x3C).toInt() and 0xFFFF
            val shstrndx = head.getShort(0x3E).toInt() and 0xFFFF
            if (shoff <= 0L || shentsize < 64 || shnum == 0) return false
            if (shoff + shentsize.toLong() * shnum > len) return false

            var shstr = ByteArray(0)
            if (shstrndx in 0 until shnum) {
                val strSh = ByteArray(64)
                raf.seek(shoff + shstrndx.toLong() * shentsize)
                raf.readFully(strSh)
                val sBuf = ByteBuffer.wrap(strSh).order(ByteOrder.LITTLE_ENDIAN)
                val strOff = sBuf.getLong(0x18)
                val strSize = sBuf.getLong(0x20)
                if (strOff >= 0L && strSize in 1L..(4L * 1024L * 1024L) && strOff + strSize <= len) {
                    shstr = ByteArray(strSize.toInt())
                    raf.seek(strOff)
                    raf.readFully(shstr)
                }
            }

            val entry = ByteArray(8)
            for (i in 0 until shnum) {
                raf.seek(shoff + i.toLong() * shentsize)
                raf.readFully(entry)
                val eBuf = ByteBuffer.wrap(entry).order(ByteOrder.LITTLE_ENDIAN)
                if (eBuf.getInt(4) == 2) return true
                val nameOff = eBuf.getInt(0)
                if (shstr.isNotEmpty() && nameOff in 0 until shstr.size) {
                    var end = nameOff
                    while (end < shstr.size && shstr[end] != 0.toByte()) end++
                    val secName = String(shstr, nameOff, end - nameOff, Charsets.UTF_8)
                    if (secName.startsWith(".debug") || secName.startsWith(".zdebug")) return true
                }
            }
        }
    } catch (_: Throwable) {
    }
    return false
}

tasks.configureEach {
    if (name == "stripReleaseDebugSymbols" ||
        name == "stripProductionReleaseDebugSymbols" ||
        name == "stripDebugDebugSymbols"
    ) {
        doLast {
            try {
                val unstripped = outputs.files.files
                    .flatMap { root -> if (root.isDirectory) root.walkTopDown().toList() else listOf(root) }
                    .filter { it.isFile && it.name.endsWith(".so") && elfHasSymbolsOrDebug(it) }
                if (unstripped.isNotEmpty()) {
                    val tool = findLlvmStrip()
                    if (tool == null) {
                        logger.warn("[NovaCraft] ${unstripped.size} pustaka native masih berisi simbol/debug, tetapi llvm-strip tidak ditemukan (NDK belum terpasang).")
                    } else {
                        var saved = 0L
                        var done = 0
                        for (lib in unstripped) {
                            val before = lib.length()
                            val proc = ProcessBuilder(tool.absolutePath, "--strip-unneeded", lib.absolutePath)
                                .redirectErrorStream(true)
                                .start()
                            proc.inputStream.readBytes()
                            if (proc.waitFor() == 0) {
                                saved += before - lib.length()
                                done++
                            }
                        }
                        logger.lifecycle("[NovaCraft] Simbol/debug dipangkas dari $done dari ${unstripped.size} pustaka native, hemat ${saved / 1024 / 1024} MB.")
                    }
                }
            } catch (e: Throwable) {
                logger.warn("[NovaCraft] Pemangkasan simbol dilewati: ${e.message}")
            }
        }
    }
}

// ---- Mesin Rust (Horizon): dipasang otomatis sebelum build ----

val localHorizonBundle = listOf(
    File(rootDir, "horizon-engine-arm64-v8a.zip"),
    File(rootDir, "horizon-engine/horizon-engine-arm64-v8a.zip"),
    File(rootDir, "dist/horizon-engine-arm64-v8a.zip")
).firstOrNull { it.isFile }

val horizonRequested = System.getenv("HORIZON_ENGINE")?.trim()?.lowercase()
val hasBundledHorizon = file("src/main/jniLibs/arm64-v8a/libhorizon_android.so").let { it.isFile && it.length() > 64L } &&
    file("src/main/assets/engine-data.zip").let { it.isFile && it.length() > 0L }
val inCiBuild = System.getenv("GITHUB_ACTIONS")?.equals("true", ignoreCase = true) == true ||
    System.getenv("CI")?.equals("true", ignoreCase = true) == true

val fetchHorizonEngine by tasks.registering(Exec::class) {
    group = "novacraft"
    description = "Memasang mesin Rust (Horizon) dari Release resmi atau paket lokal ke APK"
    workingDir = rootDir
    if (localHorizonBundle != null) {
        commandLine("bash", "scripts/fetch-horizon-engine.sh", "--bundle", localHorizonBundle.absolutePath)
    } else {
        commandLine("bash", "scripts/fetch-horizon-engine.sh")
    }
    isIgnoreExitValue = true
    outputs.upToDateWhen { false }
    enabled = !System.getProperty("os.name").lowercase().contains("win") &&
        horizonRequested != "off" &&
        (localHorizonBundle != null || (!gradle.startParameter.isOffline && (horizonRequested == "on" || (inCiBuild && !hasBundledHorizon)))) &&
        File(rootDir, "scripts/fetch-horizon-engine.sh").isFile
}

val rustMemBuildRequested = System.getenv("NOVACRAFT_BUILD_RUST_MEM")?.trim()?.lowercase()
@Suppress("UNCHECKED_CAST")
val enabledRustAbis = (project.extensions.extraProperties.get("novacraftEnabledAbis") as? List<String>)
    ?.takeIf { it.isNotEmpty() } ?: listOf("arm64-v8a")
val rustMemOutputFiles = enabledRustAbis.map { abi -> file("src/main/jniLibs/$abi/libnovacraft_rust_mem.so") }
val allRustMemOutputsExist = rustMemOutputFiles.all { it.isFile }
val rootCargoToml = File(rootDir, "Cargo.toml")
val rootCargoConfig = File(rootDir, ".cargo/config.toml")
val rootRustToolchain = File(rootDir, "rust-toolchain.toml")

val buildRustMemLib by tasks.registering(Exec::class) {
    group = "novacraft"
    description = "Membangun pustaka Rust libnovacraft_rust_mem.so qua Cargo workspace cho các ABI đã bật"
    workingDir = rootDir
    environment("CARGO_TERM_COLOR", "never")
    environment("NOVACRAFT_ABIS", enabledRustAbis.joinToString(","))
    environment("NOVACRAFT_RUST_TRIM_MB", (project.extensions.extraProperties.get("novacraftRustTrimThresholdMb") ?: 1024).toString())
    environment("NOVACRAFT_RUST_AGGRESSIVE_TRIM", (project.extensions.extraProperties.get("novacraftRustAggressiveTrim") ?: true).toString())
    commandLine("bash", "scripts/build-rust-mem.sh", "--abis", enabledRustAbis.joinToString(","))
    isIgnoreExitValue = true
    if (rootCargoToml.isFile) inputs.file(rootCargoToml)
    if (rootCargoConfig.isFile) inputs.file(rootCargoConfig)
    if (rootRustToolchain.isFile) inputs.file(rootRustToolchain)
    inputs.file(File(rootDir, "rust/mem_saver/Cargo.toml"))
    inputs.file(File(rootDir, "rust/mem_saver/src/lib.rs"))
    inputs.file(File(rootDir, "rust/mem_saver/src/gateways.rs"))
    inputs.file(File(rootDir, "scripts/build-rust-mem.sh"))
    inputs.property("rustTrimThresholdMb", project.extensions.extraProperties.get("novacraftRustTrimThresholdMb") ?: 1024)
    inputs.property("rustAggressiveTrim", project.extensions.extraProperties.get("novacraftRustAggressiveTrim") ?: true)
    outputs.files(rustMemOutputFiles)
    enabled = !System.getProperty("os.name").lowercase().contains("win") &&
        rustMemBuildRequested != "off" &&
        File(rootDir, "scripts/build-rust-mem.sh").isFile &&
        rootCargoToml.isFile &&
        !(inCiBuild && allRustMemOutputsExist)
}

val testRustMemLib by tasks.registering(Exec::class) {
    group = "novacraft"
    description = "Chạy unit test Cargo cho workspace novacraft_rust_mem (bỏ qua nếu chưa có cargo)"
    workingDir = rootDir
    environment("CARGO_TERM_COLOR", "never")
    commandLine("bash", "-c", """if command -v cargo >/dev/null 2>&1; then cargo test --workspace --lib; else echo "testRustMemLib: cargo not installed; skipping."; fi""")
    isIgnoreExitValue = true
    enabled = !System.getProperty("os.name").lowercase().contains("win") && rootCargoToml.isFile
}

val rustAssetsOutputFiles = enabledRustAbis.map { abi -> file("src/main/jniLibs/$abi/libnovacraft_rust_assets.so") }
val allRustAssetsOutputsExist = rustAssetsOutputFiles.all { it.isFile }

val buildRustAssetsLib by tasks.registering(Exec::class) {
    group = "novacraft"
    description = "Biên dịch thư viện cấu hình Rust libnovacraft_rust_assets.so từ rust/assets_core cho các ABI đã bật"
    workingDir = rootDir
    environment("CARGO_TERM_COLOR", "never")
    environment("NOVACRAFT_ABIS", enabledRustAbis.joinToString(","))
    val apkCfgFile = file("src/main/assets/horizon-engine.properties")
    val rootCfgFile = rootProject.file("horizon-engine.properties")
    if (apkCfgFile.isFile) environment("NOVACRAFT_CONFIG_FILE", apkCfgFile.absolutePath)
    System.getenv("GITHUB_REPOSITORY")?.takeIf { it.isNotBlank() }?.let {
        environment("NOVACRAFT_GITHUB_REPO", it)
    }
    System.getenv("GITHUB_SHA")?.takeIf { it.isNotBlank() }?.let {
        environment("NOVACRAFT_GITHUB_SHA", it)
    }
    commandLine("bash", "scripts/build-rust-assets.sh", "--abis", enabledRustAbis.joinToString(","))
    isIgnoreExitValue = true
    if (rootCargoToml.isFile) inputs.file(rootCargoToml)
    if (rootCargoConfig.isFile) inputs.file(rootCargoConfig)
    if (rootRustToolchain.isFile) inputs.file(rootRustToolchain)
    if (apkCfgFile.isFile) inputs.file(apkCfgFile)
    if (rootCfgFile.isFile) inputs.file(rootCfgFile)
    inputs.file(File(rootDir, "rust/assets_core/Cargo.toml"))
    inputs.file(File(rootDir, "rust/assets_core/build.rs"))
    inputs.file(File(rootDir, "rust/assets_core/src/lib.rs"))
    inputs.file(File(rootDir, "rust/assets_core/src/config.rs"))
    inputs.file(File(rootDir, "rust/assets_core/src/manifest.rs"))
    inputs.file(File(rootDir, "rust/assets_core/src/recovery.rs"))
    inputs.file(File(rootDir, "rust/assets_core/src/runtime.rs"))
    inputs.file(File(rootDir, "rust/assets_core/src/skinview.rs"))
    inputs.file(File(rootDir, "rust/assets_core/src/jni_bridge.rs"))
    inputs.file(File(rootDir, "scripts/build-rust-assets.sh"))
    outputs.files(rustAssetsOutputFiles)
    enabled = !System.getProperty("os.name").lowercase().contains("win") &&
        rustMemBuildRequested != "off" &&
        File(rootDir, "scripts/build-rust-assets.sh").isFile &&
        rootCargoToml.isFile &&
        !(inCiBuild && allRustAssetsOutputsExist)
}

tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn(fetchHorizonEngine)
    dependsOn(buildRustMemLib)
    dependsOn(buildRustAssetsLib)
}
