package com.aistudio.novacraft.launcher.core.utils

import android.content.Context
import java.io.IOException

/**
 * Safe JNI bridge to the zero-dependency Rust crate `novacraft_rust_assets` (`rust/assets_core`).
 *
 * Connects all Minecraft Java versions (`1.8`..`1.21.x`, `26.x+`, and snapshots) to Rust for:
 * - JRE runtime selection (`jre-8`, `jre-17`, `jre-21`, `jre-25`)
 * - LWJGL version selection (`3.3.3` vs `3.4.1`)
 * - Default Minecraft `options.txt` generation (replaces deleted `assets/game/options.txt`)
 * - Memory trim threshold sanitization and asset marker verification
 *
 * When `libnovacraft_rust_assets.so` is not packaged in a local build, every function falls back
 * transparently to identical Kotlin logic so Java launching never breaks.
 */
object RustAssetsBridge {
    private const val LIB_NAME = "novacraft_rust_assets"

    private const val OPT_RENDER_DISTANCE = 0
    private const val OPT_SIMULATION_DISTANCE = 1
    private const val OPT_PARTICLES = 2
    private const val OPT_MAX_FPS = 3
    private const val OPT_AO = 4
    private const val OPT_MIPMAP_LEVELS = 5
    private const val OPT_ANISOTROPIC_FILTERING = 6
    private const val OPT_NARRATOR = 7

    const val CFG_MEMORY_SAVER_ENABLED = 0
    const val CFG_MEMORY_TRIM_THRESHOLD_MB = 1
    const val CFG_LOW_END_AGGRESSIVE_TRIM = 2
    const val CFG_WAITING_SCREEN_ENABLED = 3
    const val CFG_WAITING_LOG_CAP = 4
    const val CFG_WAITING_TICK_MS = 5
    const val CFG_MEM_POLL_MS = 6
    const val CFG_JAVA_GC_COOLDOWN_MS = 7
    const val CFG_JAVA_FAST_BOOT = 8
    const val CFG_SKIP_SYNC_GC_ON_WAIT = 9
    const val CFG_GC_ON_CRITICAL_TRIM = 10
    const val CFG_DISABLE_BACKDROP_BLUR_ON_WAIT = 11
    const val CFG_INSTALL_MAX_CONCURRENCY = 12
    const val CFG_MOD_MAX_CONCURRENCY = 13
    const val CFG_DOWNLOAD_MAX_RETRIES = 14
    const val CFG_PROFILE_CODE = 15
    const val CFG_SIZE_OPT_CODE = 16
    const val CFG_UNIFIED_UI_STYLE_CODE = 17
    const val CFG_GITHUB_CONNECTED = 18

    val isNativeLoaded: Boolean by lazy {
        try {
            System.loadLibrary(LIB_NAME)
            nativeVersion() >= 4
        } catch (_: Throwable) {
            false
        }
    }

    private inline fun <T> safeNative(fallback: T, block: () -> T): T {
        if (!isNativeLoaded) return fallback
        return try {
            block()
        } catch (_: Throwable) {
            fallback
        }
    }

    val configBackendLabel: String
        get() = if (isNativeLoaded) "RUST·ASSETS·SO" else "BUILDCONFIG·FALLBACK"

    @JvmStatic
    private external fun nativeVersion(): Int

    @JvmStatic
    private external fun nativeCatalogCount(): Int

    @JvmStatic
    private external fun nativeRequiredJavaCount(): Int

    @JvmStatic
    private external fun nativeSelectJreMajor(
        major: Int,
        minor: Int,
        patch: Int,
        explicitJavaMajor: Int
    ): Int

    @JvmStatic
    private external fun nativeSelectLwjglCode(
        major: Int,
        minor: Int,
        force341: Int
    ): Int

    @JvmStatic
    private external fun nativeSanitizeTrimMb(rawMb: Int): Int

    @JvmStatic
    private external fun nativeDefaultOptionInt(kind: Int): Int

    @JvmStatic
    private external fun nativeGetConfigInt(key: Int): Int

    @JvmStatic
    private external fun nativeHasGitHubSource(): Int

    @JvmStatic
    private external fun nativeManifestCount(): Int

    @JvmStatic
    private external fun nativeJavaCriticalCount(): Int

    @JvmStatic
    private external fun nativeSkinAssetCount(): Int

    @JvmStatic
    private external fun nativeConfigAssetCount(): Int

    @JvmStatic
    private external fun nativeComputeIdleCapeRotX(elapsedMs: Int): Int

    @JvmStatic
    private external fun nativeComputeIdleCapeRotZ(elapsedMs: Int): Int

    @JvmStatic
    private external fun nativeComputeResetAlpha(dtMs: Int): Int

    @JvmStatic
    private external fun nativeVerifyManifestSize(index: Int, actualBytes: Long): Int

    /** Read an integer config entry from `libnovacraft_rust_assets.so`, falling back to `BuildConfig`. */
    fun getConfigInt(key: Int, fallback: Int): Int {
        val v = safeNative(-1) { nativeGetConfigInt(key) }
        return if (v >= 0) v else fallback
    }

    /** Read a boolean config entry from `libnovacraft_rust_assets.so`, falling back to `BuildConfig`. */
    fun getConfigBool(key: Int, fallback: Boolean): Boolean {
        val v = safeNative(-1) { nativeGetConfigInt(key) }
        return if (v == 0 || v == 1) v == 1 else fallback
    }

    /** Read a millisecond duration config entry from `libnovacraft_rust_assets.so`. */
    fun getConfigLong(key: Int, fallback: Long): Long {
        val v = safeNative(-1) { nativeGetConfigInt(key) }
        return if (v >= 0) v.toLong() else fallback
    }

    /** Resolved Horizon Rust build profile (`release` or `fast`). */
    fun getHorizonProfile(fallback: String): String {
        val code = getConfigInt(CFG_PROFILE_CODE, if (fallback.equals("fast", true)) 1 else 0)
        return if (code == 1) "fast" else "release"
    }

    /** Resolved Rust binary size optimization flag (`s`, `z`, or `off`). */
    fun getSizeOpt(fallback: String = "s"): String {
        val defaultCode = when (fallback.lowercase()) {
            "z" -> 1
            "off" -> 2
            else -> 0
        }
        return when (getConfigInt(CFG_SIZE_OPT_CODE, defaultCode)) {
            1 -> "z"
            2 -> "off"
            else -> "s"
        }
    }

    /** Resolved unified UI style (`default`, `liquid`, or `simple`). */
    fun getUnifiedUiStyle(fallback: String): String {
        val defaultCode = when (fallback.trim().lowercase()) {
            "liquid" -> 1
            "simple" -> 2
            else -> 0
        }
        return when (getConfigInt(CFG_UNIFIED_UI_STYLE_CODE, defaultCode)) {
            1 -> "liquid"
            2 -> "simple"
            else -> "default"
        }
    }

    /** True when `libnovacraft_rust_assets.so` was built with GitHub repository/commit metadata. */
    fun isGitHubBuildConnected(): Boolean {
        return safeNative(false) { nativeHasGitHubSource() == 1 }
    }

    private val embeddedMcVersionRegex = Regex("""(?:^|[^0-9])(2\d\.\d+(?:\.\d+)?|1\.\d+(?:\.\d+)?)""")

    /** Parse `major.minor.patch` cleanly (including Fabric/Forge/NeoForge decorated IDs like `fabric-loader-0.16.9-1.21.4`). */
    private fun parseMcVersionParts(raw: String): Triple<Int, Int, Int>? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val direct = trimmed.takeWhile { it.isDigit() || it == '.' }
        val token = if (direct.contains('.')) {
            direct
        } else {
            embeddedMcVersionRegex.findAll(trimmed).lastOrNull()?.groupValues?.getOrNull(1)
                ?: direct
        }
        if (token.isEmpty()) return null
        val parts = token.split('.').filter { it.isNotEmpty() }
        val major = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val patch = parts.getOrNull(2)?.toIntOrNull() ?: 0
        return Triple(major, minor, patch)
    }

    /** Resolve the bundled JRE major version (`8`, `17`, `21`, or `25`) via Rust when available. */
    fun selectJreMajor(mcVersion: String, explicitJavaMajor: Int? = null): Int {
        val parsed = parseMcVersionParts(mcVersion)
        val major = parsed?.first ?: 0
        val minor = parsed?.second ?: 0
        val patch = parsed?.third ?: 0
        val explicit = explicitJavaMajor ?: 0

        if (isNativeLoaded) {
            return safeNative(21) { nativeSelectJreMajor(major, minor, patch, explicit) }
        }
        if (explicit > 0) {
            return when {
                explicit >= 25 -> 25
                explicit >= 21 -> 21
                explicit >= 17 -> 17
                else -> 8
            }
        }
        if (major >= 26 || mcVersion.startsWith("26.")) return 25
        return when {
            major == 1 && minor <= 16 -> 8
            major == 1 && minor <= 19 -> 17
            major == 1 && minor == 20 && patch <= 4 -> 17
            major == 1 && minor <= 21 -> 21
            major == 1 -> 25
            mcVersion.startsWith("1.21") || mcVersion.startsWith("1.20.5") || mcVersion.startsWith("1.20.6") -> 21
            mcVersion.startsWith("1.20") || mcVersion.startsWith("1.19") || mcVersion.startsWith("1.18") || mcVersion.startsWith("1.17") -> 17
            mcVersion.startsWith("1.") -> 8
            else -> 21
        }
    }

    /** Return runtime ID (`jre-8`, `jre-17`, `jre-21`, `jre-25`) via Rust when available. */
    fun getRecommendedRuntimeId(mcVersion: String, explicitJavaMajor: Int? = null): String {
        return "jre-${selectJreMajor(mcVersion, explicitJavaMajor)}"
    }

    /** Resolve the bundled LWJGL runtime directory (`3.3.3` or `3.4.1`) via Rust when available. */
    fun selectLwjglVersion(mcVersion: String, force341: Boolean = false): String {
        val lower = mcVersion.trim().lowercase()
        val is34Snapshot = lower.startsWith("26.") ||
            lower.startsWith("25w4") ||
            lower.startsWith("25w5") ||
            lower.contains("26w")
        val flag = if (force341 || is34Snapshot) 1 else 0
        val parsed = parseMcVersionParts(mcVersion)
        val major = parsed?.first ?: 0
        val minor = parsed?.second ?: 0

        val code = if (isNativeLoaded) {
            safeNative(if (flag != 0 || major >= 26 || (major == 1 && minor >= 22)) 341 else 333) {
                nativeSelectLwjglCode(major, minor, flag)
            }
        } else {
            if (flag != 0 || major >= 26 || (major == 1 && minor >= 22)) 341 else 333
        }
        return if (code == 341) "3.4.1" else "3.3.3"
    }

    private fun optInt(kind: Int, fallback: Int): Int {
        return safeNative(fallback) { nativeDefaultOptionInt(kind) }
    }

    /**
     * Generates default mobile-friendly `options.txt` directly from Rust (`libnovacraft_rust_assets.so`)
     * so `app/src/main/assets/game/options.txt` is no longer needed inside the APK.
     */
    fun defaultOptionsText(): String {
        val renderDist = optInt(OPT_RENDER_DISTANCE, 2)
        val simDist = optInt(OPT_SIMULATION_DISTANCE, 2)
        val particles = optInt(OPT_PARTICLES, 2)
        val maxFps = optInt(OPT_MAX_FPS, 260)
        val ao = optInt(OPT_AO, 0)
        val mipmap = optInt(OPT_MIPMAP_LEVELS, 0)
        val aniso = optInt(OPT_ANISOTROPIC_FILTERING, 1)
        val narrator = optInt(OPT_NARRATOR, 0)
        return buildString {
            appendLine("fov:0.0")
            appendLine("renderDistance:$renderDist")
            appendLine("simulationDistance:$simDist")
            appendLine("particles:$particles")
            appendLine("bobView:true")
            appendLine("anaglyph3d:false")
            appendLine("advancedOpengl:false")
            appendLine("maxFps:$maxFps")
            appendLine("fboEnable:true")
            appendLine("fancyGraphics:false")
            appendLine("ao:$ao")
            appendLine("clouds:false")
            appendLine("renderClouds:false")
            appendLine("entityShadows:false")
            appendLine("snooperEnabled:true")
            appendLine("enableVsync:false")
            appendLine("pauseOnLostFocus:true")
            appendLine("touchscreen:false")
            appendLine("heldItemTooltips:true")
            appendLine("showInventoryAchievementHint:false")
            appendLine("mipmapLevels:$mipmap")
            appendLine("anisotropicFiltering:$aniso")
            appendLine("narrator:$narrator")
            appendLine("options.narrator:$narrator")
            appendLine("onboardAccessibility:false")
            appendLine("realmsNotifications:false")
            appendLine("fullscreen:false")
        }
    }

    /** Clamp memory trim threshold to the shared Gradle/Rust range `[256, 4096]` MiB. */
    fun sanitizeTrimThresholdMb(rawMb: Int): Int {
        return safeNative(rawMb.coerceIn(256, 4096)) { nativeSanitizeTrimMb(rawMb) }
    }

    /** Number of catalog entries tracked by `rust/assets_core`. */
    fun catalogCount(): Int = safeNative(14) { nativeCatalogCount() }

    /** Number of Java-critical catalog marker entries tracked by `rust/assets_core`. */
    fun requiredJavaAssetCount(): Int = safeNative(9) { nativeRequiredJavaCount() }

    /** Total real files tracked in `rust/assets_core::manifest::FULL_ASSET_MANIFEST`. */
    fun manifestCount(): Int = safeNative(73) { nativeManifestCount() }

    /** Count of Java-critical files (JREs, JNA, LWJGL, auth libs, launcher agents). */
    fun javaCriticalCount(): Int = safeNative(66) { nativeJavaCriticalCount() }

    /** Count of protected 3D skin viewer & default Steve skin files. */
    fun skinAssetCount(): Int = safeNative(4) { nativeSkinAssetCount() }

    /** Count of APK config seed files tracked inside `assets/`. */
    fun configAssetCount(): Int = safeNative(2) { nativeConfigAssetCount() }

    /** Compute `skinview.js` idle cape rotation (radians) via Rust JNI when loaded. */
    fun computeIdleCapeRotation(elapsedSec: Double): Pair<Double, Double> {
        val wave1 = kotlin.math.sin(elapsedSec * Math.PI * 2.0 * 0.3)
        val wave2 = kotlin.math.sin(elapsedSec * Math.PI * 2.0 * 0.25) * 0.3
        val norm = ((wave1 + wave2 + 1.3) / 2.6).coerceIn(0.0, 1.0)
        val fallbackX = 0.15 + norm * 0.15
        val fallbackZ = 0.03 + (kotlin.math.sin(elapsedSec * Math.PI * 2.0 * 0.35) + 1.0) / 2.0 * 0.03
        return safeNative(Pair(fallbackX, fallbackZ)) {
            val ms = (elapsedSec.coerceAtLeast(0.0) * 1000.0).toInt()
            Pair(
                nativeComputeIdleCapeRotX(ms) / 10_000.0,
                nativeComputeIdleCapeRotZ(ms) / 10_000.0
            )
        }
    }

    /** Compute exponential camera reset decay factor via Rust JNI when loaded. */
    fun computeCameraResetAlpha(rawDtSec: Double): Double {
        val dt = rawDtSec.coerceIn(0.0, 0.1)
        val fallback = 1.0 - kotlin.math.exp(-6.0 * dt)
        return safeNative(fallback) {
            val dtMs = (rawDtSec.coerceAtLeast(0.0) * 1000.0).toInt()
            nativeComputeResetAlpha(dtMs) / 10_000.0
        }
    }

    /** Verify a manifest asset file size against Rust's 72-entry table. */
    fun verifyManifestFileSize(index: Int, actualBytes: Long): Boolean {
        return safeNative(actualBytes > 0L) { nativeVerifyManifestSize(index, actualBytes) == 1 }
    }

    /** Non-destructive check verifying the APK-bundled runtime markers and skin assets exist cleanly. */
    fun verifyBundledJavaAssetsPresent(context: Context): Boolean {
        val required = listOf(
            "app_runtime/lwjgl/3.3.3/version",
            "app_runtime/lwjgl/3.4.1/version",
            "components/auth_libs/version",
            "components/launcher/version",
            "runtimes/jna/version",
            "runtimes/jre-8/version",
            "runtimes/jre-17/version",
            "runtimes/jre-21/version",
            "runtimes/jre-25/version"
        )
        return required.all { rel ->
            try {
                context.assets.open(rel).use { stream -> stream.read() != -1 }
            } catch (_: IOException) {
                false
            }
        }
    }

    /** Verify all protected 3D skin viewer files and default Steve skin exist inside the APK. */
    fun verifySkinAssetsPresent(context: Context): Boolean {
        val skinFiles = listOf(
            "skinview/skinview.html",
            "skinview/skinview.js",
            "skinview/skinview3d.bundle.js",
            "steve.png"
        )
        return skinFiles.all { rel ->
            try {
                context.assets.open(rel).use { stream -> stream.read() != -1 }
            } catch (_: IOException) {
                false
            }
        }
    }
}
