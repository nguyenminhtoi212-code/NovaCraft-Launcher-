package com.aistudio.novacraft.launcher.core.account

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import com.aistudio.novacraft.launcher.core.mods.HorizonSkinSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class SkinLayerTarget {
    ALL,
    HEAD,
    TORSO,
    ARMS,
    LEGS,
    OUTER
}

data class SkinLayerTint(
    val colorArgb: Int? = null,
    val strength: Float = 0f,
    val hueShiftDeg: Float = 0f,
    val brightness: Float = 0f
) {
    val isModified: Boolean
        get() = (colorArgb != null && strength > 0.005f) ||
            kotlin.math.abs(hueShiftDeg) > 0.5f ||
            kotlin.math.abs(brightness) > 0.005f
}

data class SkinPaletteConfig(
    val tints: Map<SkinLayerTarget, SkinLayerTint> = emptyMap()
) {
    val hasEdits: Boolean
        get() = tints.values.any { it.isModified }

    fun tintFor(layer: SkinLayerTarget): SkinLayerTint = tints[layer] ?: SkinLayerTint()

    fun withLayerTint(layer: SkinLayerTarget, tint: SkinLayerTint): SkinPaletteConfig {
        val next = tints.toMutableMap()
        if (tint.isModified) {
            next[layer] = tint
        } else {
            next.remove(layer)
        }
        return SkinPaletteConfig(next)
    }

    fun resetLayer(layer: SkinLayerTarget): SkinPaletteConfig =
        SkinPaletteConfig(tints - layer)

    fun resetAll(): SkinPaletteConfig = SkinPaletteConfig()
}

object SkinPaletteEngine {

    /** Curated Minecraft-friendly tint palette swatches (ARGB ints). */
    val SWATCH_COLORS: List<Int> = listOf(
        0xFFEF4444.toInt(), // Crimson
        0xFFF97316.toInt(), // Coral Orange
        0xFFF59E0B.toInt(), // Amber
        0xFFFDE047.toInt(), // Gold
        0xFF84CC16.toInt(), // Lime
        0xFF10B981.toInt(), // Emerald
        0xFF14B8A6.toInt(), // Teal
        0xFF06B6D4.toInt(), // Cyan
        0xFF38BDF8.toInt(), // Sky Blue
        0xFF3B82F6.toInt(), // Cobalt
        0xFF6366F1.toInt(), // Indigo
        0xFFA855F7.toInt(), // Amethyst
        0xFFEC4899.toInt(), // Sakura Pink
        0xFFF43F5E.toInt(), // Rose
        0xFF94A3B8.toInt(), // Steel
        0xFF334155.toInt()  // Obsidian Slate
    )

    private data class PixelRegion(val x: Int, val y: Int, val w: Int, val h: Int)

    /**
     * Produces a tinted copy of [source] preserving pixel alpha and natural shading.
     * Supports 64x64 modern skins, 64x32 legacy skins, and HD skins (128x128, 256x256, etc.).
     */
    fun applyPalette(
        source: Bitmap,
        config: SkinPaletteConfig,
        isSlim: Boolean = false
    ): Bitmap {
        if (source.isRecycled || !config.hasEdits) return source
        val w = source.width
        val h = source.height
        if (w <= 0 || h <= 0) return source

        val out = source.copy(Bitmap.Config.ARGB_8888, true) ?: return source
        val pixels = IntArray(w * h)
        out.getPixels(pixels, 0, w, 0, 0, w, h)

        val scale = (w / 64).coerceAtLeast(1)
        val isModern64 = h * 10 >= w * 9
        val hsvBuf = FloatArray(3)

        // 1. Apply global tint first across all pixels
        val globalTint = config.tintFor(SkinLayerTarget.ALL)
        if (globalTint.isModified) {
            applyTintToRect(pixels, w, h, 0, 0, w, h, globalTint, hsvBuf)
        }

        // 2. Apply targeted body-layer UV regions
        val layerOrder = listOf(
            SkinLayerTarget.HEAD,
            SkinLayerTarget.TORSO,
            SkinLayerTarget.ARMS,
            SkinLayerTarget.LEGS,
            SkinLayerTarget.OUTER
        )
        for (layer in layerOrder) {
            val tint = config.tintFor(layer)
            if (!tint.isModified) continue
            val regions = regionsForLayer(layer, isModern64, isSlim)
            for (r in regions) {
                val rx = (r.x * scale).coerceIn(0, w)
                val ry = (r.y * scale).coerceIn(0, h)
                val rw = (r.w * scale).coerceIn(0, w - rx)
                val rh = (r.h * scale).coerceIn(0, h - ry)
                if (rw > 0 && rh > 0) {
                    applyTintToRect(pixels, w, h, rx, ry, rw, rh, tint, hsvBuf)
                }
            }
        }

        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun regionsForLayer(
        layer: SkinLayerTarget,
        isModern64: Boolean,
        isSlim: Boolean
    ): List<PixelRegion> {
        val armW = if (isSlim) 14 else 16 // full UV block width of an arm net
        return when (layer) {
            SkinLayerTarget.ALL -> listOf(PixelRegion(0, 0, 64, if (isModern64) 64 else 32))
            SkinLayerTarget.HEAD -> listOf(
                PixelRegion(0, 0, 32, 16),   // Base head
                PixelRegion(32, 0, 32, 16)   // Hat overlay
            )
            SkinLayerTarget.TORSO -> if (isModern64) {
                listOf(
                    PixelRegion(16, 16, 24, 16), // Base torso
                    PixelRegion(16, 32, 24, 16)  // Jacket overlay
                )
            } else {
                listOf(PixelRegion(16, 16, 24, 16))
            }
            SkinLayerTarget.ARMS -> if (isModern64) {
                listOf(
                    PixelRegion(40, 16, armW, 16), // Right arm
                    PixelRegion(40, 32, armW, 16), // Right sleeve
                    PixelRegion(32, 48, armW, 16), // Left arm
                    PixelRegion(48, 48, armW, 16)  // Left sleeve
                )
            } else {
                listOf(PixelRegion(40, 16, armW, 16))
            }
            SkinLayerTarget.LEGS -> if (isModern64) {
                listOf(
                    PixelRegion(0, 16, 16, 16),  // Right leg
                    PixelRegion(0, 32, 16, 16),  // Right pant
                    PixelRegion(16, 48, 16, 16), // Left leg
                    PixelRegion(0, 48, 16, 16)   // Left pant
                )
            } else {
                listOf(PixelRegion(0, 16, 16, 16))
            }
            SkinLayerTarget.OUTER -> if (isModern64) {
                listOf(
                    PixelRegion(32, 0, 32, 16),  // Hat
                    PixelRegion(16, 32, 24, 16), // Jacket
                    PixelRegion(40, 32, 16, 16), // Right sleeve
                    PixelRegion(0, 32, 16, 16),  // Right pant
                    PixelRegion(0, 48, 16, 16),  // Left pant
                    PixelRegion(48, 48, 16, 16)  // Left sleeve
                )
            } else {
                listOf(PixelRegion(32, 0, 32, 16)) // Hat only on legacy 64x32
            }
        }
    }

    private fun applyTintToRect(
        pixels: IntArray,
        imgW: Int,
        imgH: Int,
        rx: Int,
        ry: Int,
        rw: Int,
        rh: Int,
        tint: SkinLayerTint,
        hsvBuf: FloatArray
    ) {
        val hasColor = tint.colorArgb != null && tint.strength > 0.005f
        val tr = if (hasColor) AndroidColor.red(tint.colorArgb!!) else 255
        val tg = if (hasColor) AndroidColor.green(tint.colorArgb!!) else 255
        val tb = if (hasColor) AndroidColor.blue(tint.colorArgb!!) else 255
        val strength = tint.strength.coerceIn(0f, 1f)
        val hueShift = tint.hueShiftDeg.coerceIn(-180f, 180f)
        val bright = tint.brightness.coerceIn(-0.5f, 0.5f)
        val hasHue = kotlin.math.abs(hueShift) > 0.5f
        val hasBright = kotlin.math.abs(bright) > 0.005f

        val yEnd = (ry + rh).coerceAtMost(imgH)
        val xEnd = (rx + rw).coerceAtMost(imgW)

        for (y in ry until yEnd) {
            val rowOffset = y * imgW
            for (x in rx until xEnd) {
                val idx = rowOffset + x
                val px = pixels[idx]
                val a = (px ushr 24) and 0xFF
                if (a == 0) continue // Preserve full transparency

                var r = (px ushr 16) and 0xFF
                var g = (px ushr 8) and 0xFF
                var b = px and 0xFF

                if (hasColor) {
                    // Blend luminance-preserving multiply tint with slight overlay lift so dark fabrics still tint cleanly
                    val multR = (r * tr) / 255f
                    val multG = (g * tg) / 255f
                    val multB = (b * tb) / 255f
                    val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                    val lift = (0.35f + lum * 0.65f)
                    val targetR = multR * 0.62f + (tr * lift) * 0.38f
                    val targetG = multG * 0.62f + (tg * lift) * 0.38f
                    val targetB = multB * 0.62f + (tb * lift) * 0.38f
                    r = (r + (targetR - r) * strength).toInt().coerceIn(0, 255)
                    g = (g + (targetG - g) * strength).toInt().coerceIn(0, 255)
                    b = (b + (targetB - b) * strength).toInt().coerceIn(0, 255)
                }

                if (hasHue || hasBright) {
                    AndroidColor.RGBToHSV(r, g, b, hsvBuf)
                    if (hasHue) {
                        var h = (hsvBuf[0] + hueShift) % 360f
                        if (h < 0f) h += 360f
                        hsvBuf[0] = h
                    }
                    if (hasBright) {
                        hsvBuf[2] = (hsvBuf[2] + bright).coerceIn(0f, 1f)
                    }
                    val converted = AndroidColor.HSVToColor(a, hsvBuf)
                    pixels[idx] = converted
                } else {
                    pixels[idx] = (a shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }
    }

    /** Exports the customized skin bitmap as PNG to a user-selected SAF Uri (zero permissions). */
    suspend fun exportSkinPngToUri(
        context: Context,
        bitmap: Bitmap,
        uri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (bitmap.isRecycled) throw IllegalStateException("Bitmap is recycled")
            val outStream = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Could not open export destination")
            outStream.use { os ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, os)) {
                    throw IllegalStateException("PNG encoding failed")
                }
                os.flush()
            }
        }
    }

    /** Saves a customized tinted skin bitmap into the active account's skins directory safely. */
    suspend fun saveSkinToAccountFile(
        context: Context,
        accountId: String,
        bitmap: Bitmap,
        isSlim: Boolean
    ): Result<Pair<File, String>> = withContext(Dispatchers.IO) {
        runCatching {
            if (bitmap.isRecycled) throw IllegalStateException("Bitmap is recycled")
            val skinsDir = SkinUtils.getSkinsDir(context)
            val targetFile = SkinUtils.getSkinFileForAccount(context, accountId)
            val canonicalBase = skinsDir.canonicalPath + File.separator
            if (!targetFile.canonicalPath.startsWith(canonicalBase)) {
                throw SecurityException("Invalid target skin path")
            }
            val tempFile = File(skinsDir, "${targetFile.name}.palette.tmp")
            if (!tempFile.canonicalPath.startsWith(canonicalBase)) {
                throw SecurityException("Invalid temp skin path")
            }
            try {
                FileOutputStream(tempFile).use { fos ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                        throw IllegalStateException("PNG compression failed")
                    }
                    fos.flush()
                }
                if (!HorizonSkinSync.normalizeSkinPng(tempFile, targetFile)) {
                    throw IllegalStateException("Invalid skin dimensions")
                }
                SkinUtils.invalidateHeadCache(accountId)
                targetFile to if (isSlim) "slim" else "classic"
            } finally {
                tempFile.delete()
            }
        }
    }
}
