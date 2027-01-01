package com.aistudio.novacraft.launcher.core.utils

import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.os.Build
import com.aistudio.novacraft.launcher.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Đọc cấu hình APK ưu tiên trực tiếp từ `libnovacraft_rust_assets.so` (`RustAssetsBridge`),
 * tự động dự phòng về `BuildConfig` nếu thư viện native chưa được đóng gói ở bản cục bộ.
 */
object ApkEngineConfig {
    val memorySaverEnabled: Boolean
        get() = RustAssetsBridge.getConfigBool(
            RustAssetsBridge.CFG_MEMORY_SAVER_ENABLED,
            BuildConfig.RUST_MEMORY_SAVER_ENABLED
        )

    val trimThresholdMb: Int
        get() = RustAssetsBridge.getConfigInt(
            RustAssetsBridge.CFG_MEMORY_TRIM_THRESHOLD_MB,
            BuildConfig.RUST_MEMORY_TRIM_THRESHOLD_MB
        ).coerceIn(256, 4096)

    val lowEndAggressiveTrim: Boolean
        get() = RustAssetsBridge.getConfigBool(
            RustAssetsBridge.CFG_LOW_END_AGGRESSIVE_TRIM,
            BuildConfig.RUST_LOW_END_AGGRESSIVE_TRIM
        )

    val rustWaitingScreenEnabled: Boolean
        get() = RustAssetsBridge.getConfigBool(
            RustAssetsBridge.CFG_WAITING_SCREEN_ENABLED,
            BuildConfig.RUST_WAITING_SCREEN_ENABLED
        )

    val waitingLogCap: Int
        get() = RustAssetsBridge.getConfigInt(
            RustAssetsBridge.CFG_WAITING_LOG_CAP,
            BuildConfig.RUST_WAITING_LOG_CAP
        ).coerceIn(12, 200)

    val waitingTickMs: Long
        get() = RustAssetsBridge.getConfigLong(
            RustAssetsBridge.CFG_WAITING_TICK_MS,
            BuildConfig.RUST_WAITING_TICK_MS
        ).coerceIn(160L, 2000L)

    val memPollMs: Long
        get() = RustAssetsBridge.getConfigLong(
            RustAssetsBridge.CFG_MEM_POLL_MS,
            BuildConfig.RUST_MEM_POLL_MS
        ).coerceIn(1000L, 10000L)

    val javaGcCooldownMs: Long
        get() = RustAssetsBridge.getConfigLong(
            RustAssetsBridge.CFG_JAVA_GC_COOLDOWN_MS,
            BuildConfig.RUST_JAVA_GC_COOLDOWN_MS
        ).coerceIn(3000L, 60000L)

    val javaFastBootEnabled: Boolean
        get() = RustAssetsBridge.getConfigBool(
            RustAssetsBridge.CFG_JAVA_FAST_BOOT,
            BuildConfig.RUST_JAVA_FAST_BOOT_ENABLED
        )

    val skipSyncGcOnWait: Boolean
        get() = RustAssetsBridge.getConfigBool(
            RustAssetsBridge.CFG_SKIP_SYNC_GC_ON_WAIT,
            BuildConfig.RUST_SKIP_SYNC_GC_ON_WAIT
        )

    val gcOnCriticalTrim: Boolean
        get() = RustAssetsBridge.getConfigBool(
            RustAssetsBridge.CFG_GC_ON_CRITICAL_TRIM,
            BuildConfig.RUST_GC_ON_CRITICAL_TRIM
        )

    val disableBackdropBlurOnWait: Boolean
        get() = RustAssetsBridge.getConfigBool(
            RustAssetsBridge.CFG_DISABLE_BACKDROP_BLUR_ON_WAIT,
            BuildConfig.RUST_DISABLE_BACKDROP_BLUR_ON_WAIT
        )

    val installMaxConcurrency: Int
        get() = RustAssetsBridge.getConfigInt(
            RustAssetsBridge.CFG_INSTALL_MAX_CONCURRENCY,
            BuildConfig.RUST_INSTALL_MAX_CONCURRENCY
        ).coerceIn(4, 32)

    val modMaxConcurrency: Int
        get() = RustAssetsBridge.getConfigInt(
            RustAssetsBridge.CFG_MOD_MAX_CONCURRENCY,
            BuildConfig.RUST_MOD_MAX_CONCURRENCY
        ).coerceIn(2, 10)

    val downloadMaxRetries: Int
        get() = RustAssetsBridge.getConfigInt(
            RustAssetsBridge.CFG_DOWNLOAD_MAX_RETRIES,
            BuildConfig.RUST_DOWNLOAD_MAX_RETRIES
        ).coerceIn(1, 6)

    val defaultUnifiedUiStyle: String
        get() = RustAssetsBridge.getUnifiedUiStyle(BuildConfig.APK_UNIFIED_UI_STYLE)

    val horizonProfile: String
        get() = RustAssetsBridge.getHorizonProfile(BuildConfig.HORIZON_ENGINE_PROFILE)

    val horizonPatchSet: String
        get() = BuildConfig.HORIZON_PATCH_SET.trim()

    val isGitHubConnected: Boolean
        get() = RustAssetsBridge.isGitHubBuildConnected()

    val configSourceLabel: String
        get() = RustAssetsBridge.configBackendLabel

    val cargoCrateName: String
        get() = BuildConfig.RUST_CARGO_CRATE.trim().ifEmpty { "novacraft_rust_mem" }

    val cargoCrateVersion: String
        get() = BuildConfig.RUST_CARGO_VERSION.trim().ifEmpty { "0.1.0" }

    val cargoCrateSpec: String
        get() = "$cargoCrateName@$cargoCrateVersion"

    val compactBadgeLabel: String
        get() = buildString {
            append(if (RustAssetsBridge.isNativeLoaded) "SO·" else "APK·")
            append(horizonProfile.uppercase())
            if (memorySaverEnabled) {
                append("·MEM")
            }
        }
}

/**
 * Cầu nối JNI siêu nhẹ tới thư viện Rust `libnovacraft_rust_mem.so` (`rust/mem_saver/src/lib.rs`).
 * Tự động chuyển sang logic Kotlin tương đương nếu bản APK hiện tại chưa đóng gói `.so` cho ABI máy.
 */
object RustMemoryBridge {
    const val ACTION_CLEAR_CACHES: Int = 1
    const val ACTION_ALLOW_GC: Int = 1 shl 1
    const val ACTION_CRITICAL_PRESSURE: Int = 1 shl 2
    const val ACTION_LOW_MEMORY: Int = 1 shl 3

    const val CRASH_SOURCE_LAUNCHER: Int = 0
    const val CRASH_SOURCE_MEMORY: Int = 1
    const val CRASH_SOURCE_GRAPHICS: Int = 2
    const val CRASH_SOURCE_GAME_OR_MODS: Int = 3
    const val CRASH_SOURCE_UNKNOWN: Int = 4

    const val JVM_PRESET_LOW_END: Int = 0
    const val JVM_PRESET_BALANCED: Int = 1
    const val JVM_PRESET_HIGH_PERFORMANCE: Int = 2
    const val JVM_PRESET_CUSTOM: Int = 3

    const val RUST_SETTING_RENDER_SCALE: Int = 0
    const val RUST_SETTING_WORKER_LIMIT: Int = 1
    const val RUST_SETTING_CACHE_BUDGET_MIB: Int = 2
    const val RUST_SETTING_DISPLAY_HZ: Int = 3
    const val RUST_SETTING_UI_SCALE_PERCENT: Int = 4

    private const val TRIM_MEMORY_RUNNING_LOW = 10
    private const val TRIM_MEMORY_RUNNING_CRITICAL = 15
    private const val TRIM_MEMORY_UI_HIDDEN = 20
    private const val TRIM_MEMORY_COMPLETE = 80

    val isNativeLoaded: Boolean by lazy {
        try {
            System.loadLibrary("novacraft_rust_mem")
            nativeVersion() >= 1
        } catch (_: Throwable) {
            false
        }
    }

    val engineVersion: Int
        get() = if (isNativeLoaded) {
            try {
                nativeVersion()
            } catch (_: Throwable) {
                0
            }
        } else {
            0
        }

    val backendLabel: String
        get() = if (isNativeLoaded) "RUST·JNI" else "RUST·FALLBACK"

    @JvmStatic
    private external fun nativeVersion(): Int

    @JvmStatic
    private external fun nativeRecommendedCacheBudgetMib(
        totalMb: Int,
        availMb: Int,
        thresholdMb: Int,
        saverEnabled: Boolean
    ): Int

    @JvmStatic
    private external fun nativeComputePressurePercent(totalMb: Int, availMb: Int): Int

    @JvmStatic
    private external fun nativeShouldTrim(
        availMb: Int,
        thresholdMb: Int,
        trimLevel: Int,
        lowMemory: Boolean,
        saverEnabled: Boolean
    ): Boolean

    @JvmStatic
    private external fun nativeCapLogCount(currentSize: Int, maxCap: Int): Int

    @JvmStatic
    private external fun nativeEvaluateTrimAction(
        beforeMb: Int,
        afterMb: Int,
        level: Int,
        gcOnCritical: Boolean
    ): Int

    @JvmStatic
    private external fun nativeClampProgressPercent(
        stageIndex: Int,
        stageCount: Int,
        elapsedSec: Int
    ): Int

    @JvmStatic
    private external fun nativeRecommendedJavaMaxHeapMb(
        requestedMb: Int,
        availMb: Int,
        totalMb: Int,
        is64Bit: Boolean
    ): Int

    @JvmStatic
    private external fun nativeRecommendedJavaInitHeapMb(
        maxHeapMb: Int,
        currentInitMb: Int,
        availMb: Int,
        isJava8: Boolean,
        fastBoot: Boolean
    ): Int

    @JvmStatic
    private external fun nativeShouldSkipWaitGc(
        availMb: Int,
        thresholdMb: Int,
        elapsedSinceGcMs: Long,
        cooldownMs: Long,
        skipSyncGc: Boolean
    ): Boolean

    @JvmStatic
    private external fun nativeRecommendedDownloadConcurrency(
        baseMax: Int,
        availMb: Int,
        totalMb: Int,
        isModApi: Boolean,
        saverEnabled: Boolean
    ): Int

    @JvmStatic
    private external fun nativeRecommendedBufferBytes(
        availMb: Int,
        totalMb: Int,
        expectedSizeKb: Int,
        saverEnabled: Boolean
    ): Int

    @JvmStatic
    private external fun nativeComputeRetryBackoffMs(
        attempt: Int,
        httpCode: Int,
        retryAfterSec: Int
    ): Int

    @JvmStatic
    private external fun nativeShouldEmitProgress(
        elapsedMs: Long,
        current: Int,
        total: Int
    ): Boolean

    @JvmStatic
    private external fun nativeComputeDeadzoneMilli(baseMilli: Int, deadzoneScalePct: Int): Int

    @JvmStatic
    private external fun nativeComputeStickCurveMilli(magMilli: Int, deadzoneMilli: Int): Int

    @JvmStatic
    private external fun nativeSnapGridMilli(rawMilli: Int, stepMilli: Int, minMilli: Int, maxMilli: Int): Int

    @JvmStatic
    private external fun nativeSnapSizeDp(rawDp: Int, stepDp: Int, minDp: Int, maxDp: Int): Int

    @JvmStatic
    private external fun nativeJvmRecommendedRamMb(presetCode: Int, totalDeviceRamMb: Int): Int

    @JvmStatic
    private external fun nativeJvmAutoInitialHeapMb(
        requestedInitMb: Int,
        maxMb: Int,
        legacyThresholdMb: Int
    ): Int

    @JvmStatic
    private external fun nativeJvmHeapSafetyScore(ramMb: Int, maxAllocMb: Int, totalRamMb: Int): Int

    @JvmStatic
    private external fun nativeClassifyCrashSource(
        isLauncherCrash: Boolean,
        isSignal: Boolean,
        exitCode: Int,
        hasOomMarker: Boolean
    ): Int

    @JvmStatic
    private external fun nativeSanitizeRustSettingRange(kind: Int, rawValue: Int): Int

    @JvmStatic
    private external fun nativeGatewayCount(): Int

    @JvmStatic
    private external fun nativeGatewayCategory(id: Int): Int

    @JvmStatic
    private external fun nativeGatewayRequiresJava(id: Int): Boolean

    @JvmStatic
    private external fun nativeGatewayUrlLen(id: Int): Int

    @JvmStatic
    private external fun nativeGatewayByteAt(id: Int, index: Int): Int

    @JvmStatic
    private external fun nativeGatewayIsAllowedScheme(
        isHttps: Boolean,
        isLoopback: Boolean,
        isXboxRp: Boolean
    ): Boolean

    @JvmStatic
    private external fun nativeGatewayPackPolicy(id: Int): Long

    @JvmStatic
    private external fun nativeGatewayCooldownMs(
        category: Int,
        httpCode: Int,
        consecutiveFailures: Int
    ): Int

    @JvmStatic
    private external fun nativeGatewayFailoverLen(group: Int): Int

    @JvmStatic
    private external fun nativeGatewayFailoverIdAt(group: Int, index: Int): Int

    fun recommendedCacheBudgetMib(
        totalMb: Int,
        availMb: Int,
        thresholdMb: Int,
        saverEnabled: Boolean
    ): Int {
        if (isNativeLoaded) {
            try {
                return nativeRecommendedCacheBudgetMib(totalMb, availMb, thresholdMb, saverEnabled)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        if (!saverEnabled) return 0
        val threshold = thresholdMb.coerceIn(256, 4096)
        val halfThreshold = (threshold / 2).coerceAtLeast(128)
        return when {
            totalMb in 1..3600 || availMb in 1..halfThreshold -> 128
            totalMb in 3601..5600 || availMb in 1..threshold -> 192
            totalMb in 5601..7600 -> 256
            else -> 384
        }
    }

    fun computePressurePercent(totalMb: Int, availMb: Int): Int {
        if (isNativeLoaded) {
            try {
                return nativeComputePressurePercent(totalMb, availMb)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        if (totalMb <= 0) return 0
        val clampedAvail = availMb.coerceIn(0, totalMb)
        return (((totalMb - clampedAvail).toLong() * 100L) / totalMb.toLong()).toInt().coerceIn(0, 100)
    }

    fun shouldTrim(
        availMb: Int,
        thresholdMb: Int,
        trimLevel: Int,
        lowMemory: Boolean,
        saverEnabled: Boolean
    ): Boolean {
        if (isNativeLoaded) {
            try {
                return nativeShouldTrim(availMb, thresholdMb, trimLevel, lowMemory, saverEnabled)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        if (!saverEnabled) return false
        val threshold = thresholdMb.coerceIn(256, 4096)
        val memUnderThreshold = availMb in 1..threshold
        val trimRequested = trimLevel >= TRIM_MEMORY_RUNNING_LOW ||
            trimLevel >= TRIM_MEMORY_UI_HIDDEN ||
            trimLevel == TRIM_MEMORY_COMPLETE
        return lowMemory || memUnderThreshold || trimRequested
    }

    fun capLogCount(currentSize: Int, maxCap: Int): Int {
        if (isNativeLoaded) {
            try {
                return nativeCapLogCount(currentSize, maxCap)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        val cap = maxCap.coerceIn(12, 200)
        return currentSize.coerceIn(0, cap)
    }

    fun evaluateTrimAction(
        beforeMb: Int,
        afterMb: Int,
        level: Int,
        gcOnCritical: Boolean
    ): Int {
        if (isNativeLoaded) {
            try {
                return nativeEvaluateTrimAction(beforeMb, afterMb, level, gcOnCritical)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        val isCritical = level == TRIM_MEMORY_RUNNING_CRITICAL || level >= TRIM_MEMORY_COMPLETE
        val isLow = level in TRIM_MEMORY_RUNNING_LOW until TRIM_MEMORY_UI_HIDDEN
        val isBackground = level >= TRIM_MEMORY_UI_HIDDEN
        var mask = 0
        if (isCritical) {
            mask = mask or ACTION_CRITICAL_PRESSURE or ACTION_LOW_MEMORY or ACTION_CLEAR_CACHES
            if (gcOnCritical) mask = mask or ACTION_ALLOW_GC
        } else if (isLow) {
            mask = mask or ACTION_LOW_MEMORY or ACTION_CLEAR_CACHES
            if (beforeMb > 0 && afterMb > 0 && (afterMb - beforeMb) > 64) {
                mask = mask or ACTION_ALLOW_GC
            }
        } else if (isBackground) {
            mask = mask or ACTION_CLEAR_CACHES
        }
        return mask
    }

    fun clampProgressPercent(stageIndex: Int, stageCount: Int, elapsedSec: Int): Int {
        if (isNativeLoaded) {
            try {
                return nativeClampProgressPercent(stageIndex, stageCount, elapsedSec)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        val count = stageCount.coerceAtLeast(1)
        val idx = stageIndex.coerceIn(0, count - 1)
        val base = 20 + (idx * 70) / count
        val micro = (elapsedSec.coerceAtLeast(0) % 16) * 5 / 16
        return (base + micro).coerceIn(8, 96)
    }

    fun recommendedJavaMaxHeapMb(
        requestedMb: Int,
        availMb: Int,
        totalMb: Int,
        is64Bit: Boolean
    ): Int {
        if (isNativeLoaded) {
            try {
                return nativeRecommendedJavaMaxHeapMb(requestedMb, availMb, totalMb, is64Bit)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        var target = requestedMb.coerceAtLeast(512)
        if (!is64Bit && target > 1280) target = 1280
        if (totalMb > 0) {
            val safeTotalCap = (totalMb * 0.62f).toInt().coerceAtLeast(1024)
            if (target > safeTotalCap) target = safeTotalCap
        }
        if (availMb in 1..1399) {
            val safeAvailCap = (availMb - 256).coerceAtLeast(512)
            if (target > safeAvailCap) target = safeAvailCap
        }
        return target.coerceAtLeast(512)
    }

    fun recommendedJavaInitHeapMb(
        maxHeapMb: Int,
        currentInitMb: Int,
        availMb: Int,
        isJava8: Boolean,
        fastBoot: Boolean
    ): Int {
        if (isNativeLoaded) {
            try {
                return nativeRecommendedJavaInitHeapMb(maxHeapMb, currentInitMb, availMb, isJava8, fastBoot)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        val safeMax = maxHeapMb.coerceAtLeast(512)
        var init = currentInitMb.coerceIn(128, safeMax)
        if (fastBoot) {
            val fastCap = when {
                isJava8 -> (safeMax / 4).coerceIn(192, 512)
                availMb in 1..1799 -> (safeMax / 4).coerceIn(192, 384)
                else -> (safeMax / 3).coerceIn(256, 768)
            }
            if (init > fastCap) init = fastCap
        }
        return init.coerceIn(128, safeMax)
    }

    fun shouldSkipWaitGc(
        availMb: Int,
        thresholdMb: Int,
        elapsedSinceGcMs: Long,
        cooldownMs: Long,
        skipSyncGc: Boolean
    ): Boolean {
        if (isNativeLoaded) {
            try {
                return nativeShouldSkipWaitGc(availMb, thresholdMb, elapsedSinceGcMs, cooldownMs, skipSyncGc)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        val safeCooldown = cooldownMs.coerceIn(3_000L, 60_000L)
        if (elapsedSinceGcMs < safeCooldown) return true
        if (skipSyncGc) {
            val criticalFloor = (thresholdMb.coerceIn(256, 4096) / 2).coerceAtLeast(256)
            return availMb <= 0 || availMb > criticalFloor
        }
        return false
    }

    fun recommendedDownloadConcurrency(
        baseMax: Int,
        availMb: Int,
        totalMb: Int,
        isModApi: Boolean,
        saverEnabled: Boolean
    ): Int {
        if (isNativeLoaded) {
            try {
                return nativeRecommendedDownloadConcurrency(baseMax, availMb, totalMb, isModApi, saverEnabled)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        val hardCap = if (isModApi) 8 else 24
        val floor = if (isModApi) 2 else 4
        var limit = baseMax.coerceIn(floor, hardCap)
        if (totalMb in 1..2999) {
            limit = minOf(limit, if (isModApi) 3 else 6)
        } else if (totalMb in 3000..4499) {
            limit = minOf(limit, if (isModApi) 4 else 12)
        }
        if (saverEnabled && availMb > 0) {
            when {
                availMb < 512 -> limit = minOf(limit, if (isModApi) 2 else 4)
                availMb < 1024 -> limit = minOf(limit, if (isModApi) 3 else 8)
                availMb < 1600 -> limit = minOf(limit, if (isModApi) 5 else 14)
            }
        }
        return limit.coerceIn(floor, hardCap)
    }

    fun recommendedBufferBytes(
        availMb: Int,
        totalMb: Int,
        expectedSizeKb: Int,
        saverEnabled: Boolean
    ): Int {
        if (isNativeLoaded) {
            try {
                return nativeRecommendedBufferBytes(availMb, totalMb, expectedSizeKb, saverEnabled)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        if (expectedSizeKb in 1..64) return 16 * 1024
        if (saverEnabled && ((availMb in 1..639) || (totalMb in 1..2999))) return 32 * 1024
        if (expectedSizeKb >= 2048 && (!saverEnabled || availMb >= 1600 || availMb <= 0)) return 128 * 1024
        return 64 * 1024
    }

    fun computeRetryBackoffMs(attempt: Int, httpCode: Int, retryAfterSec: Int): Int {
        if (isNativeLoaded) {
            try {
                return nativeComputeRetryBackoffMs(attempt, httpCode, retryAfterSec)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        return when (httpCode) {
            400, 401, 403, 404, 410, 451 -> -1
            429, 503 -> {
                if (retryAfterSec > 0) (retryAfterSec * 1000).coerceIn(300, 15_000)
                else (650 * (1 shl (attempt.coerceIn(1, 5) - 1))).coerceIn(650, 10_000)
            }
            500, 502, 504 -> (350 * (1 shl (attempt.coerceIn(1, 4) - 1))).coerceIn(350, 4_000)
            else -> (150 * (1 shl (attempt.coerceIn(1, 4) - 1))).coerceIn(150, 2_000)
        }
    }

    fun shouldEmitProgress(elapsedMs: Long, current: Int, total: Int): Boolean {
        if (isNativeLoaded) {
            try {
                return nativeShouldEmitProgress(elapsedMs, current, total)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        return current <= 1 || (total > 0 && current >= total) || elapsedMs >= 60L
    }

    fun computeDeadzoneMilli(baseMilli: Int, deadzoneScalePct: Int): Int {
        if (isNativeLoaded && engineVersion >= 4) {
            try {
                return nativeComputeDeadzoneMilli(baseMilli, deadzoneScalePct)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        val clampedScale = deadzoneScalePct.coerceIn(50, 200).toLong()
        val raw = (baseMilli.coerceAtLeast(0).toLong() * clampedScale) / 100L
        return raw.coerceIn(50L, 700L).toInt()
    }

    fun computeStickCurveMilli(magMilli: Int, deadzoneMilli: Int): Int {
        if (isNativeLoaded && engineVersion >= 4) {
            try {
                return nativeComputeStickCurveMilli(magMilli, deadzoneMilli)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        val dz = deadzoneMilli.coerceIn(50, 950)
        if (magMilli <= dz) return 0
        val span = (1000 - dz).coerceAtLeast(1).toFloat()
        val m = ((magMilli - dz).toFloat() / span).coerceIn(0f, 1f)
        val curve = m * (0.4f + 0.6f * m)
        return (curve * 1000f + 0.5f).coerceIn(0f, 1000f).toInt()
    }

    fun snapGridMilli(rawMilli: Int, stepMilli: Int, minMilli: Int, maxMilli: Int): Int {
        if (isNativeLoaded && engineVersion >= 4) {
            try {
                return nativeSnapGridMilli(rawMilli, stepMilli, minMilli, maxMilli)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        if (minMilli > maxMilli) return (minMilli + maxMilli) / 2
        val snapped = if (stepMilli > 0) {
            val half = stepMilli / 2
            if (rawMilli >= 0) ((rawMilli + half) / stepMilli) * stepMilli
            else ((rawMilli - half) / stepMilli) * stepMilli
        } else {
            rawMilli
        }
        return snapped.coerceIn(minMilli, maxMilli)
    }

    fun snapSizeDp(rawDp: Int, stepDp: Int, minDp: Int, maxDp: Int): Int {
        if (isNativeLoaded && engineVersion >= 4) {
            try {
                return nativeSnapSizeDp(rawDp, stepDp, minDp, maxDp)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        val lo = minOf(minDp, maxDp)
        val hi = maxOf(minDp, maxDp)
        val base = rawDp.coerceIn(lo, hi)
        if (stepDp <= 1) return base
        val rounded = kotlin.math.floor((base.toFloat() / stepDp.toFloat()) + 0.5f).toInt() * stepDp
        return rounded.coerceIn(lo, hi)
    }

    fun jvmRecommendedRamMb(presetCode: Int, totalDeviceRamMb: Int): Int {
        if (isNativeLoaded && engineVersion >= 4) {
            try {
                return nativeJvmRecommendedRamMb(presetCode, totalDeviceRamMb)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        val maxCap = maxOf((totalDeviceRamMb * 0.6f).toInt(), 1024)
        val balanced = when {
            totalDeviceRamMb >= 12_000 -> 4096
            totalDeviceRamMb >= 8_000 -> 3072
            totalDeviceRamMb >= 6_000 -> 2560
            totalDeviceRamMb >= 4_000 -> 2048
            totalDeviceRamMb >= 3_000 -> 1280
            totalDeviceRamMb >= 2_500 -> 1024
            else -> 768
        }
        val raw = when (presetCode) {
            JVM_PRESET_LOW_END -> minOf(1536, balanced)
            JVM_PRESET_HIGH_PERFORMANCE -> maxOf(balanced, minOf(4096, (totalDeviceRamMb * 0.45f).toInt()))
            else -> balanced
        }
        return ((raw / 128) * 128).coerceIn(1024, maxCap)
    }

    fun jvmAutoInitialHeapMb(requestedInitMb: Int, maxMb: Int, legacyThresholdMb: Int): Int {
        if (isNativeLoaded && engineVersion >= 4) {
            try {
                return nativeJvmAutoInitialHeapMb(requestedInitMb, maxMb, legacyThresholdMb)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        val safeMax = maxMb.coerceAtLeast(128)
        return if (requestedInitMb <= legacyThresholdMb) safeMax else minOf(requestedInitMb, safeMax)
    }

    fun jvmHeapSafetyScore(ramMb: Int, maxAllocMb: Int, totalRamMb: Int): Int {
        if (isNativeLoaded && engineVersion >= 4) {
            try {
                return nativeJvmHeapSafetyScore(ramMb, maxAllocMb, totalRamMb)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        val total = totalRamMb.coerceAtLeast(1024).toFloat()
        val alloc = maxAllocMb.coerceAtLeast(512).toFloat()
        val used = ramMb.coerceAtLeast(0).toFloat()
        val ratioTotal = (used / total).coerceIn(0f, 1f)
        val ratioAlloc = (used / alloc).coerceIn(0f, 1f)
        var score = 100f
        if (ratioTotal > 0.35f) score -= (ratioTotal - 0.35f) * 110f
        if (ratioAlloc > 0.78f) score -= (ratioAlloc - 0.78f) * 150f
        return (score + 0.5f).coerceIn(0f, 100f).toInt()
    }

    fun classifyCrashSource(
        isLauncherCrash: Boolean,
        isSignal: Boolean,
        exitCode: Int,
        hasOomMarker: Boolean
    ): Int {
        if (isNativeLoaded && engineVersion >= 4) {
            try {
                return nativeClassifyCrashSource(isLauncherCrash, isSignal, exitCode, hasOomMarker)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        if (isLauncherCrash) return CRASH_SOURCE_LAUNCHER
        if (exitCode == 137 || (isSignal && exitCode == 9) || hasOomMarker) return CRASH_SOURCE_MEMORY
        if (exitCode == 134 || exitCode == 139 || (isSignal && exitCode in setOf(4, 6, 7, 8, 11))) {
            return CRASH_SOURCE_GRAPHICS
        }
        if (!isSignal && exitCode == 1) return CRASH_SOURCE_GAME_OR_MODS
        return CRASH_SOURCE_UNKNOWN
    }

    fun sanitizeRustSettingRange(kind: Int, rawValue: Int): Int {
        if (isNativeLoaded && engineVersion >= 4) {
            try {
                return nativeSanitizeRustSettingRange(kind, rawValue)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        return when (kind) {
            RUST_SETTING_RENDER_SCALE -> rawValue.coerceIn(25, 100)
            RUST_SETTING_WORKER_LIMIT -> rawValue.coerceIn(0, 64)
            RUST_SETTING_CACHE_BUDGET_MIB -> rawValue.coerceIn(0, 1024)
            RUST_SETTING_DISPLAY_HZ -> when (rawValue) {
                0, 30, 60, 90, 120, 144, 165 -> rawValue
                else -> 0
            }
            RUST_SETTING_UI_SCALE_PERCENT -> when (rawValue) {
                85, 100, 115, 130 -> rawValue
                else -> 100
            }
            else -> rawValue
        }
    }

    fun gatewayCount(fallbackCount: Int): Int {
        if (isNativeLoaded && engineVersion >= 5) {
            try {
                return nativeGatewayCount()
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        return fallbackCount
    }

    fun gatewayCategory(id: Int): Int {
        if (isNativeLoaded && engineVersion >= 5) {
            try {
                return nativeGatewayCategory(id)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        return -1
    }

    fun gatewayRequiresJava(id: Int): Boolean {
        if (isNativeLoaded && engineVersion >= 5) {
            try {
                return nativeGatewayRequiresJava(id)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        return false
    }

    fun gatewayUrlFromNative(id: Int): String? {
        if (!(isNativeLoaded && engineVersion >= 5)) return null
        return try {
            val len = nativeGatewayUrlLen(id)
            if (len <= 0 || len > 512) return null
            val bytes = ByteArray(len)
            for (i in 0 until len) {
                val b = nativeGatewayByteAt(id, i)
                if (b < 0) return null
                bytes[i] = b.toByte()
            }
            String(bytes, Charsets.UTF_8)
        } catch (_: UnsatisfiedLinkError) {
            null
        }
    }

    fun gatewayIsAllowedScheme(
        isHttps: Boolean,
        isLoopback: Boolean,
        isXboxRp: Boolean
    ): Boolean {
        if (isNativeLoaded && engineVersion >= 5) {
            try {
                return nativeGatewayIsAllowedScheme(isHttps, isLoopback, isXboxRp)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        return isHttps || isLoopback || isXboxRp
    }

    /** ABI v6: single-crossing packed policy `(connect|read<<8|write<<16|retries<<24|cacheTtl<<32|idempotent<<48)`. */
    fun gatewayPackPolicy(id: Int, categoryFallback: Int): Long {
        if (isNativeLoaded && engineVersion >= 6) {
            try {
                return nativeGatewayPackPolicy(id)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        val p = when (categoryFallback) {
            0 -> intArrayOf(10, 15, 12, 3, 0, 0)     // AUTH_MICROSOFT
            1 -> intArrayOf(10, 15, 12, 3, 0, 0)     // AUTH_ELY_BY
            2 -> intArrayOf(6, 10, 10, 2, 900, 1)    // SKIN_CAPE
            3 -> intArrayOf(8, 12, 8, 2, 300, 1)     // NEWS
            4 -> intArrayOf(8, 15, 12, 3, 180, 1)    // MOD_STORE
            5 -> intArrayOf(5, 7, 5, 1, 30, 1)       // SERVER_STATUS
            6 -> intArrayOf(10, 20, 10, 4, 600, 1)   // LOADER_MIRROR
            else -> intArrayOf(3, 4, 3, 1, 60, 1)    // NETWORK_LOCAL
        }
        return (p[0].toLong() and 0xFFL) or
            ((p[1].toLong() and 0xFFL) shl 8) or
            ((p[2].toLong() and 0xFFL) shl 16) or
            ((p[3].toLong() and 0xFFL) shl 24) or
            ((p[4].toLong() and 0xFFFFL) shl 32) or
            ((p[5].toLong() and 1L) shl 48)
    }

    /** ABI v6: adaptive circuit-breaker cooldown (ms) per category, HTTP status (`0` = network error), and failures. */
    fun gatewayCooldownMs(category: Int, httpCode: Int, consecutiveFailures: Int): Int {
        if (isNativeLoaded && engineVersion >= 6) {
            try {
                return nativeGatewayCooldownMs(category, httpCode, consecutiveFailures)
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        val shift = 1 shl (consecutiveFailures.coerceIn(1, 3) - 1)
        return when (category) {
            0, 1 -> when (httpCode) {
                429, 503 -> (8_000 * shift).coerceIn(8_000, 30_000)
                400, 401, 403 -> 0
                in 500..599 -> (4_000 * shift).coerceIn(4_000, 15_000)
                0 -> (2_500 * shift).coerceIn(2_500, 10_000)
                else -> 0
            }
            2 -> when (httpCode) {
                429 -> (15_000 * shift).coerceIn(15_000, 45_000)
                404 -> 2_000
                in 500..599 -> (5_000 * shift).coerceIn(5_000, 20_000)
                0 -> (3_000 * shift).coerceIn(3_000, 12_000)
                else -> 0
            }
            3 -> when (httpCode) {
                429, 503 -> (15_000 * shift).coerceIn(15_000, 30_000)
                in 500..599 -> (10_000 * shift).coerceIn(10_000, 25_000)
                0 -> (6_000 * shift).coerceIn(6_000, 18_000)
                else -> 0
            }
            else -> when (httpCode) {
                429, 503 -> (10_000 * shift).coerceIn(10_000, 30_000)
                in 500..599 -> (5_000 * shift).coerceIn(5_000, 15_000)
                0 -> (2_000 * shift).coerceIn(2_000, 8_000)
                else -> 0
            }
        }
    }

    /** ABI v6: ordered failover gateway IDs for Login, Skin, Cape, and Minecraft News groups. */
    fun gatewayFailoverIds(group: Int): IntArray {
        if (isNativeLoaded && engineVersion >= 6) {
            try {
                val len = nativeGatewayFailoverLen(group)
                if (len in 1..16) {
                    val out = IntArray(len)
                    var valid = true
                    for (i in 0 until len) {
                        val id = nativeGatewayFailoverIdAt(group, i)
                        if (id < 0) {
                            valid = false
                            break
                        }
                        out[i] = id
                    }
                    if (valid) return out
                }
            } catch (_: UnsatisfiedLinkError) {
            }
        }
        return when (group) {
            0 -> intArrayOf(18, 19, 17)     // SKIN_PROFILE
            1 -> intArrayOf(23, 27, 26, 25) // SKIN_CATALOG
            2 -> intArrayOf(24, 19, 22, 20) // CAPE_LOOKUP
            3 -> intArrayOf(34, 32, 33)     // MC_NEWS
            4 -> intArrayOf(12, 13, 11, 17) // AUTH_ELY_BY
            5 -> intArrayOf(2, 3, 5, 6)     // AUTH_MICROSOFT
            else -> IntArray(0)
        }
    }
}

/**
 * Ảnh chụp số liệu bộ nhớ thực tế để hiển thị trên màn hình chờ trò chơi (Java & Rust).
 */
data class RustMemoryTelemetry(
    val appUsedMb: Int = 0,
    val appMaxMb: Int = 0,
    val deviceAvailMb: Int = 0,
    val deviceTotalMb: Int = 0,
    val devicePressurePercent: Int = 0,
    val lastTrimSavedMb: Int = 0,
    val totalSavedMb: Int = 0,
    val trimCount: Int = 0,
    val lowMemory: Boolean = false,
    val saverActive: Boolean = ApkEngineConfig.memorySaverEnabled,
    val cacheBudgetMib: Int = 0,
    val nativeLoaded: Boolean = false,
    val backendLabel: String = RustMemoryBridge.backendLabel,
    val cargoCrate: String = ApkEngineConfig.cargoCrateSpec,
    val lastAction: String = ""
) {
    val devicePressureFraction: Float
        get() = (devicePressurePercent.coerceIn(0, 100) / 100f)

    val appHeapFraction: Float
        get() = if (appMaxMb <= 0) 0f
        else (appUsedMb.toFloat() / appMaxMb.toFloat()).coerceIn(0f, 1f)
}

/**
 * Trạng thái hiển thị màn hình chờ trước khi tiến trình Rust (Horizon) tiếp quản toàn màn hình.
 */
data class RustLaunchWaitState(
    val visible: Boolean = false,
    val instanceName: String = "",
    val mcVersion: String = "",
    val stageIndex: Int = 0,
    val statusText: String = "",
    val progress: Float = 0.15f,
    val savedMb: Int = 0,
    val cacheBudgetMib: Int = 0
)

/**
 * Bộ quản lý tiết kiệm bộ nhớ trung tâm cho màn hình chờ trò chơi & tiến trình Rust (Horizon).
 * Tất cả ngưỡng, chính sách dọn RAM và giới hạn log đều đi qua [RustMemoryBridge] (Rust JNI + fallback)
 * và được điều chỉnh thông qua cấu hình APK ([ApkEngineConfig]).
 */
object RustMemoryManager {
    private const val TEMP_DIR_AGE_MS = 10 * 60 * 1000L
    private const val PRESSURE_TEMP_AGE_MS = 60 * 1000L
    private const val MIN_GC_INTERVAL_MS = 4_000L
    private const val LOW_END_RAM_MB = 4096

    private val trimCount = AtomicInteger(0)
    private val lastTrimSavedMb = AtomicInteger(0)
    private val totalSavedMb = AtomicInteger(0)
    private val lastGcTimeMs = AtomicLong(0L)
    private val launchInProgress = AtomicBoolean(false)
    private val trimScheduled = AtomicBoolean(false)

    private val trimExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "novacraft-rust-mem").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY - 1
        }
    }

    private val _telemetry = MutableStateFlow(RustMemoryTelemetry())
    val telemetry: StateFlow<RustMemoryTelemetry> = _telemetry.asStateFlow()

    private val _launchWaitState = MutableStateFlow(RustLaunchWaitState())
    val launchWaitState: StateFlow<RustLaunchWaitState> = _launchWaitState.asStateFlow()

    @Volatile
    private var lastAppliedBudgetMib: Int = 0

    private fun effectiveTrimThresholdMb(context: Context, totalMb: Int): Int {
        val base = ApkEngineConfig.trimThresholdMb
        if (!ApkEngineConfig.lowEndAggressiveTrim) return base
        val isLowRam = runCatching {
            (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice == true
        }.getOrDefault(false)
        return if (isLowRam || totalMb in 1..LOW_END_RAM_MB) {
            maxOf(base, 1152).coerceIn(256, 4096)
        } else {
            base
        }
    }

    /**
     * Tính ngân sách bộ nhớ đệm (MiB) an toàn cho máy Rust (Horizon) dựa trên RAM thiết bị thực tế.
     * Giá trị 0 = để máy Rust tự quyết định; nhỏ hơn = chủ động tiết kiệm RAM hơn.
     */
    @JvmStatic
    fun recommendedCacheBudgetMib(context: Context): Int {
        if (!ApkEngineConfig.memorySaverEnabled) return 0
        val (lowMem, availMb, totalMb) = readMemoryInfo(context)
        val threshold = effectiveTrimThresholdMb(context, totalMb)
        val budget = RustMemoryBridge.recommendedCacheBudgetMib(
            totalMb = totalMb,
            availMb = availMb,
            thresholdMb = threshold,
            saverEnabled = true
        )
        return if (ApkEngineConfig.lowEndAggressiveTrim && budget > 0 && (lowMem || totalMb in 1..3600 || availMb in 1..(threshold / 2))) {
            budget.coerceAtMost(96)
        } else {
            budget
        }
    }

    /**
     * Tính tiến độ hiển thị màn hình chờ mượt mà và giới hạn an toàn thông qua Rust bridge.
     */
    fun computeWaitingProgress(stageIndex: Int, stageCount: Int, elapsedSec: Int): Float {
        return RustMemoryBridge.clampProgressPercent(stageIndex, stageCount, elapsedSec) / 100f
    }

    /**
     * Đọc nhanh thông số bộ nhớ hiện tại (không cấp phát lớn, an toàn để gọi định kỳ từ UI).
     */
    @JvmStatic
    fun snapshot(context: Context, lastAction: String = _telemetry.value.lastAction): RustMemoryTelemetry {
        val (lowMem, availMb, totalMb) = readMemoryInfo(context)
        val rt = Runtime.getRuntime()
        val usedMb = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).toInt().coerceAtLeast(0)
        val maxMb = (rt.maxMemory() / (1024L * 1024L)).toInt().coerceAtLeast(1)
        val pressurePct = RustMemoryBridge.computePressurePercent(totalMb, availMb)
        val saverOn = ApkEngineConfig.memorySaverEnabled
        val isLow = lowMem || (availMb in 1..ApkEngineConfig.trimThresholdMb)
        val snap = RustMemoryTelemetry(
            appUsedMb = usedMb,
            appMaxMb = maxMb,
            deviceAvailMb = availMb,
            deviceTotalMb = totalMb,
            devicePressurePercent = pressurePct,
            lastTrimSavedMb = lastTrimSavedMb.get(),
            totalSavedMb = totalSavedMb.get(),
            trimCount = trimCount.get(),
            lowMemory = isLow,
            saverActive = saverOn,
            cacheBudgetMib = lastAppliedBudgetMib,
            nativeLoaded = RustMemoryBridge.isNativeLoaded,
            backendLabel = RustMemoryBridge.backendLabel,
            lastAction = lastAction
        )
        _telemetry.value = snap
        return snap
    }

    /**
     * Thu hồi bộ nhớ an toàn ngay lập tức (dọn tệp tạm cũ, cắt bộ đệm cache & thu gọn heap khi cần).
     * Trả về ảnh chụp bộ nhớ mới nhất. Tránh dùng `System.runFinalization()` để không gây treo màn hình chờ.
     */
    @JvmStatic
    fun reclaimNow(
        context: Context,
        reason: String = "manual",
        allowGc: Boolean = true,
        clearCaches: Boolean = true
    ): RustMemoryTelemetry {
        if (!ApkEngineConfig.memorySaverEnabled && reason != "manual") {
            return snapshot(context)
        }
        val appCtx = context.applicationContext ?: context
        val (lowMem, availMb, totalMb) = readMemoryInfo(appCtx)
        val threshold = effectiveTrimThresholdMb(appCtx, totalMb)
        val underPressure = lowMem || (availMb in 1..threshold)
        val rt = Runtime.getRuntime()
        val beforeMb = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).toInt().coerceAtLeast(0)

        var filesCleared = 0
        if (clearCaches) {
            filesCleared = cleanStaleTempFiles(
                appCtx,
                aggressive = ApkEngineConfig.lowEndAggressiveTrim && underPressure
            )
        }

        val now = System.currentTimeMillis()
        val prevGc = lastGcTimeMs.get()
        val isManual = reason == "manual" || reason == "manual-wait"
        val skipGc = !isManual && RustMemoryBridge.shouldSkipWaitGc(
            availMb = availMb,
            thresholdMb = threshold,
            elapsedSinceGcMs = now - prevGc,
            cooldownMs = ApkEngineConfig.javaGcCooldownMs,
            skipSyncGc = ApkEngineConfig.skipSyncGcOnWait
        )
        if (allowGc && !skipGc && (now - prevGc >= MIN_GC_INTERVAL_MS) && lastGcTimeMs.compareAndSet(prevGc, now)) {
            runCatching { System.gc() }
        }

        val afterMb = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).toInt().coerceAtLeast(0)
        val saved = (beforeMb - afterMb).coerceAtLeast(0)
        lastTrimSavedMb.set(saved)
        if (saved > 0) {
            totalSavedMb.addAndGet(saved)
        }
        trimCount.incrementAndGet()

        val actionLabel = when {
            saved > 0 -> "-$saved MB ($reason)"
            filesCleared > 0 -> "Cleared $filesCleared temp ($reason)"
            else -> "Trimmed ($reason)"
        }
        runCatching {
            LauncherLog.event(
                "Memory",
                "RustMemGuard/${RustMemoryBridge.backendLabel} [$reason]: before=${beforeMb}MB after=${afterMb}MB saved=${saved}MB temp=$filesCleared"
            )
        }
        return snapshot(appCtx, actionLabel)
    }

    /**
     * Xử lý callback `onTrimMemory` không chặn luồng chính (I/O & GC chạy trên thread daemon riêng)
     * cho cả launcher, `:game` và tiến trình `:horizon` (Rust).
     */
    @JvmStatic
    fun handleTrimMemory(context: Context, level: Int, processLabel: String) {
        if (!ApkEngineConfig.memorySaverEnabled) return
        val appCtx = context.applicationContext ?: context
        val current = _telemetry.value
        val (freshLowMem, freshAvailMb, freshTotalMb) = readMemoryInfo(appCtx)
        val threshold = effectiveTrimThresholdMb(appCtx, freshTotalMb)
        val shouldTrimNow = RustMemoryBridge.shouldTrim(
            availMb = freshAvailMb,
            thresholdMb = threshold,
            trimLevel = level,
            lowMemory = freshLowMem,
            saverEnabled = true
        )
        if (!shouldTrimNow) return

        val actionMask = RustMemoryBridge.evaluateTrimAction(
            beforeMb = current.appUsedMb,
            afterMb = current.appUsedMb,
            level = level,
            gcOnCritical = ApkEngineConfig.gcOnCriticalTrim
        )
        val aggressiveFallback = actionMask == 0 && ApkEngineConfig.lowEndAggressiveTrim && (freshLowMem || freshAvailMb in 1..threshold)
        if (actionMask == 0 && !aggressiveFallback) return

        if (!trimScheduled.compareAndSet(false, true)) return
        val shouldGc = (actionMask and RustMemoryBridge.ACTION_ALLOW_GC) != 0
        val clearCaches = ((actionMask and RustMemoryBridge.ACTION_CLEAR_CACHES) != 0) || aggressiveFallback
        val reason = "$processLabel:L$level"

        runCatching {
            trimExecutor.execute {
                try {
                    reclaimNow(
                        context = appCtx,
                        reason = reason,
                        allowGc = shouldGc,
                        clearCaches = clearCaches
                    )
                } catch (_: Throwable) {
                } finally {
                    trimScheduled.set(false)
                }
            }
        }.onFailure {
            trimScheduled.set(false)
        }
    }

    /**
     * Giữ số dòng log tối đa theo cấu hình APK (`rust_waiting_log_cap`) qua Rust bridge để tránh phình RAM.
     */
    fun capWaitingLogs(logs: List<String>): List<String> {
        val snapshot = try {
            logs.toList()
        } catch (_: ConcurrentModificationException) {
            return emptyList()
        } catch (_: IndexOutOfBoundsException) {
            return emptyList()
        }
        if (snapshot.isEmpty()) return emptyList()
        val keep = RustMemoryBridge.capLogCount(snapshot.size, ApkEngineConfig.waitingLogCap)
        return when {
            keep <= 0 -> emptyList()
            keep >= snapshot.size -> java.util.Collections.unmodifiableList(ArrayList(snapshot))
            else -> java.util.Collections.unmodifiableList(ArrayList(snapshot.subList(snapshot.size - keep, snapshot.size)))
        }
    }

    fun updateLaunchWaitState(state: RustLaunchWaitState) {
        _launchWaitState.value = state
    }

    fun clearLaunchWaitState() {
        launchInProgress.set(false)
        _launchWaitState.value = RustLaunchWaitState(visible = false)
    }

    fun tryBeginLaunchWait(): Boolean = launchInProgress.compareAndSet(false, true)

    fun recordAppliedBudget(budgetMib: Int) {
        lastAppliedBudgetMib = budgetMib.coerceAtLeast(0)
        _telemetry.value = _telemetry.value.copy(cacheBudgetMib = lastAppliedBudgetMib)
    }

    /**
     * Tính cặp `(initialHeapMb, maxHeapMb)` tối ưu cho Minecraft Java thông qua Rust bridge
     * để khởi động nhanh hơn và tránh chiếm RAM dư thừa trong lúc chờ màn hình tải.
     */
    fun optimizeJavaHeap(
        context: Context,
        requestedMaxMb: Int,
        currentInitMb: Int,
        isJava8: Boolean,
        is64Bit: Boolean
    ): Pair<Int, Int> {
        val (_, availMb, totalMb) = readMemoryInfo(context)
        val safeMax = RustMemoryBridge.recommendedJavaMaxHeapMb(
            requestedMb = requestedMaxMb,
            availMb = availMb,
            totalMb = totalMb,
            is64Bit = is64Bit
        )
        val fastInit = RustMemoryBridge.recommendedJavaInitHeapMb(
            maxHeapMb = safeMax,
            currentInitMb = currentInitMb,
            availMb = availMb,
            isJava8 = isJava8,
            fastBoot = ApkEngineConfig.javaFastBootEnabled
        )
        return fastInit to safeMax
    }

    /**
     * Dọn bộ đệm tạm và cập nhật số liệu cho Minecraft Java hoàn toàn bất đồng bộ trên thread nền
     * để không chặn `VMLauncher.launchJVM(...)` và rút ngắn thời gian màn hình chờ.
     */
    fun prepareForJavaLaunchAsync(context: Context) {
        if (!ApkEngineConfig.memorySaverEnabled) return
        val appCtx = context.applicationContext ?: context
        if (!trimScheduled.compareAndSet(false, true)) return
        runCatching {
            trimExecutor.execute {
                try {
                    val (_, availMb, _) = readMemoryInfo(appCtx)
                    val critical = availMb in 1..(ApkEngineConfig.trimThresholdMb / 2).coerceAtLeast(256)
                    reclaimNow(
                        context = appCtx,
                        reason = "java-fast-boot",
                        allowGc = critical && !ApkEngineConfig.skipSyncGcOnWait,
                        clearCaches = true
                    )
                } catch (_: Throwable) {
                } finally {
                    trimScheduled.set(false)
                }
            }
        }.onFailure {
            trimScheduled.set(false)
        }
    }

    private val hostCooldownUntilMs = ConcurrentHashMap<String, Long>()

    /**
     * Trả về số luồng tải game (libraries/assets/Fabric) tối ưu theo RAM thực tế & cấu hình APK qua Rust bridge.
     */
    fun recommendedInstallConcurrency(context: Context, requestedBase: Int): Int {
        val (_, availMb, totalMb) = readMemoryInfo(context)
        val cappedBase = minOf(requestedBase, ApkEngineConfig.installMaxConcurrency)
        return RustMemoryBridge.recommendedDownloadConcurrency(
            baseMax = cappedBase,
            availMb = availMb,
            totalMb = totalMb,
            isModApi = false,
            saverEnabled = ApkEngineConfig.memorySaverEnabled
        )
    }

    /**
     * Trả về số luồng tải mod song song an toàn (Modrinth/CurseForge) để tăng tốc mà không vượt giới hạn API.
     */
    fun recommendedModConcurrency(context: Context? = null): Int {
        val (availMb, totalMb) = if (context != null) {
            val (_, a, t) = readMemoryInfo(context)
            a to t
        } else {
            val snap = _telemetry.value
            snap.deviceAvailMb to snap.deviceTotalMb
        }
        return RustMemoryBridge.recommendedDownloadConcurrency(
            baseMax = ApkEngineConfig.modMaxConcurrency,
            availMb = availMb,
            totalMb = totalMb,
            isModApi = true,
            saverEnabled = ApkEngineConfig.memorySaverEnabled
        )
    }

    /**
     * Chọn kích thước bộ đệm stream tối ưu (`16KB..128KB`) thông qua Rust bridge.
     */
    fun recommendedDownloadBufferBytes(context: Context? = null, expectedSizeBytes: Long = 0L): Int {
        val (availMb, totalMb) = if (context != null) {
            val (_, a, t) = readMemoryInfo(context)
            a to t
        } else {
            val snap = _telemetry.value
            snap.deviceAvailMb to snap.deviceTotalMb
        }
        val sizeKb = if (expectedSizeBytes > 0L) (expectedSizeBytes / 1024L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt() else 0
        return RustMemoryBridge.recommendedBufferBytes(
            availMb = availMb,
            totalMb = totalMb,
            expectedSizeKb = sizeKb,
            saverEnabled = ApkEngineConfig.memorySaverEnabled
        )
    }

    /**
     * Tính thời gian chờ retry (ms) qua Rust bridge, hoặc `-1` nếu lỗi HTTP không nên thử lại.
     */
    fun computeDownloadBackoffMs(attempt: Int, httpCode: Int, retryAfterHeader: String? = null): Int {
        val retryAfterSec = retryAfterHeader?.trim()?.toIntOrNull()?.coerceIn(0, 60) ?: 0
        return RustMemoryBridge.computeRetryBackoffMs(attempt, httpCode, retryAfterSec)
    }

    fun shouldEmitProgress(elapsedMs: Long, current: Int, total: Int): Boolean {
        return RustMemoryBridge.shouldEmitProgress(elapsedMs, current, total)
    }

    /**
     * Ghi nhận host bị HTTP 429/503 để các luồng tải song song tạm giãn nhịp, tránh vượt giới hạn máy chủ.
     */
    fun notifyRateLimited(host: String?, backoffMs: Int) {
        if (host.isNullOrBlank() || backoffMs <= 0) return
        val key = host.lowercase()
        val until = System.currentTimeMillis() + backoffMs.coerceAtMost(15_000)
        hostCooldownUntilMs.merge(key, until) { old, next -> maxOf(old, next) }
    }

    /**
     * Chờ nếu host đang trong thời gian giãn nhịp do HTTP 429/503 (không chặn vô hạn).
     */
    fun awaitHostCooldown(host: String?) {
        if (host.isNullOrBlank()) return
        val until = hostCooldownUntilMs[host.lowercase()] ?: return
        val waitMs = (until - System.currentTimeMillis()).coerceAtMost(15_000L)
        if (waitMs > 0L) {
            try {
                Thread.sleep(waitMs)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
    }

    /**
     * Dọn bộ đệm tạm bất đồng bộ sau khi cài game hoặc tải gói mod lớn, không chặn luồng người dùng.
     */
    fun scheduleCacheTrimAsync(context: Context, reason: String) {
        if (!ApkEngineConfig.memorySaverEnabled) return
        val appCtx = context.applicationContext ?: context
        if (!trimScheduled.compareAndSet(false, true)) return
        runCatching {
            trimExecutor.execute {
                try {
                    reclaimNow(
                        context = appCtx,
                        reason = reason,
                        allowGc = false,
                        clearCaches = true
                    )
                } catch (_: Throwable) {
                } finally {
                    trimScheduled.set(false)
                }
            }
        }.onFailure {
            trimScheduled.set(false)
        }
    }

    /**
     * Áp dụng tối ưu hóa RAM trước khi bàn giao sang tiến trình Rust (`:horizon`) hoặc Java (`:game`).
     */
    fun prepareForEngineLaunch(context: Context, engineTag: String): RustMemoryTelemetry {
        val appCtx = context.applicationContext ?: context
        val (_, availMb, totalMb) = readMemoryInfo(appCtx)
        val threshold = effectiveTrimThresholdMb(appCtx, totalMb)
        val isRust = engineTag.equals("rust", ignoreCase = true)
        val budget = if (isRust) {
            recommendedCacheBudgetMib(appCtx).also { recordAppliedBudget(it) }
        } else {
            lastAppliedBudgetMib
        }
        val allowGc = ApkEngineConfig.memorySaverEnabled &&
            !ApkEngineConfig.skipSyncGcOnWait &&
            (availMb in 1..threshold || isRust)
        val snap = reclaimNow(
            context = appCtx,
            reason = "launch-$engineTag",
            allowGc = allowGc,
            clearCaches = true
        )
        return snap.copy(cacheBudgetMib = budget)
    }

    /**
     * Chỉ dọn dẹp các thư mục staging/cache tạm thời đã cũ, không chạm vào saves, mods, tài khoản hay dữ liệu game.
     */
    private fun cleanStaleTempFiles(context: Context, aggressive: Boolean = false): Int {
        var removed = 0
        val now = System.currentTimeMillis()
        val maxAgeMs = if (aggressive) PRESSURE_TEMP_AGE_MS else TEMP_DIR_AGE_MS
        val roots = listOfNotNull(
            context.cacheDir,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) context.codeCacheDir else null
        )
        val safeSubdirs = listOf("shared_logs", "http_cache", "tmp", "image_cache")
        for (root in roots) {
            for (name in safeSubdirs) {
                val dir = File(root, name)
                if (!dir.isDirectory) continue
                val children = dir.listFiles() ?: continue
                for (child in children) {
                    if (child.isFile && (now - child.lastModified() > maxAgeMs)) {
                        if (runCatching { child.delete() }.getOrDefault(false)) {
                            removed++
                        }
                    }
                }
            }
        }
        return removed
    }

    private fun readMemoryInfo(context: Context): Triple<Boolean, Int, Int> = try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (am == null) {
            Triple(false, 0, 0)
        } else {
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            val availMb = (mi.availMem / (1024L * 1024L)).toInt().coerceAtLeast(0)
            val totalMb = (mi.totalMem / (1024L * 1024L)).toInt().coerceAtLeast(0)
            Triple(mi.lowMemory, availMb, totalMb)
        }
    } catch (_: Throwable) {
        Triple(false, 0, 0)
    }
}
