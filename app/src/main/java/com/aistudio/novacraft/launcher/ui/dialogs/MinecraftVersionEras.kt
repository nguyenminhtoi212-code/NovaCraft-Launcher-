package com.aistudio.novacraft.launcher.ui.dialogs

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.utils.VersionItem

internal data class MinecraftEraGroup(
    val key: String,
    val title: String,
    val subtitle: String,
    @DrawableRes val bannerRes: Int,
    val tintColor: Color,
    val versions: List<VersionItem>
)

private data class EraMeta(
    val subtitle: String,
    @DrawableRes val bannerRes: Int,
    val tintColor: Color,
    val sortKey: Int
)

private val ERA_CATALOG: Map<String, EraMeta> = mapOf(
    "26" to EraMeta("Tiny Takeover · Deep Freeze", R.drawable.img_era_26_1798336157978, Color(0xFF16A34A), 2600),
    "25" to EraMeta("2025 Drops", R.drawable.img_era_26_1798336157978, Color(0xFF0D9488), 2500),
    "1.21" to EraMeta("Tricky Trials", R.drawable.img_era_121_1798336159203, Color(0xFFD97706), 121),
    "1.20" to EraMeta("Trails & Tales", R.drawable.img_era_120_1798336157141, Color(0xFFEC4899), 120),
    "1.19" to EraMeta("The Wild Update", R.drawable.img_era_119_1798336160536, Color(0xFF10B981), 119),
    "1.18" to EraMeta("Caves & Cliffs: Part II", R.drawable.img_era_classic_1798336161416, Color(0xFF06B6D4), 118),
    "1.17" to EraMeta("Caves & Cliffs: Part I", R.drawable.img_era_classic_1798336161416, Color(0xFF8B5CF6), 117),
    "1.16" to EraMeta("Nether Update", R.drawable.img_era_classic_1798336161416, Color(0xFFDC2626), 116),
    "1.15" to EraMeta("Buzzy Bees", R.drawable.img_era_26_1798336157978, Color(0xFFEAB308), 115),
    "1.14" to EraMeta("Village & Pillage", R.drawable.img_era_120_1798336157141, Color(0xFF059669), 114),
    "1.13" to EraMeta("Update Aquatic", R.drawable.img_era_classic_1798336161416, Color(0xFF0284C7), 113),
    "1.12" to EraMeta("World of Color", R.drawable.img_era_26_1798336157978, Color(0xFF7C3AED), 112),
    "1.11" to EraMeta("Exploration Update", R.drawable.img_era_119_1798336160536, Color(0xFF64748B), 111),
    "1.10" to EraMeta("Frostburn Update", R.drawable.img_era_classic_1798336161416, Color(0xFFEA580C), 110),
    "1.9" to EraMeta("Combat Update", R.drawable.img_era_121_1798336159203, Color(0xFF6366F1), 109),
    "1.8" to EraMeta("Bountiful Update", R.drawable.img_era_119_1798336160536, Color(0xFF14B8A6), 108),
    "1.7" to EraMeta("Changed the World", R.drawable.img_era_120_1798336157141, Color(0xFF22C55E), 107)
)

/**
 * Classifies a Mojang version ID into its major release era key (e.g. "26", "1.21", "1.20").
 */
internal fun eraKeyForVersion(version: VersionItem): String {
    val id = version.id.trim()
    // Year-based drops (26.1, 26.2, 26.4.1, 26w14a, etc.)
    Regex("^(\\d{2})\\.").find(id)?.let { match ->
        val yy = match.groupValues[1].toIntOrNull()
        if (yy != null && yy >= 25) return yy.toString()
    }
    if (version.type == "snapshot") {
        Regex("^(\\d{2})w").find(id)?.let { match ->
            val yy = match.groupValues[1].toIntOrNull()
            if (yy != null && yy >= 25) return yy.toString()
            if (yy != null && yy >= 14) return "Snapshots ($yy)"
        }
    }
    // Traditional 1.x(.y)
    Regex("^(1\\.\\d+)").find(id)?.let { match ->
        val major = match.groupValues[1]
        val minor = major.removePrefix("1.").toIntOrNull() ?: 0
        return if (minor >= 7) major else "Classic"
    }
    if (version.type == "old_beta" || version.type == "old_alpha" || id.startsWith("b") || id.startsWith("a")) {
        return "Beta / Alpha"
    }
    return "Other"
}

/**
 * Groups Mojang versions into sorted expandable era banner cards with authentic titles and artwork.
 */
internal fun groupVersionsIntoEras(
    versions: List<VersionItem>,
    classicLabel: String
): List<MinecraftEraGroup> {
    if (versions.isEmpty()) return emptyList()
    val grouped = versions.groupBy { eraKeyForVersion(it) }
    return grouped.entries.map { (key, list) ->
        val meta = ERA_CATALOG[key]
        val fallbackBanner = when {
            key.startsWith("Snapshot") -> R.drawable.img_era_121_1798336159203
            key == "Beta / Alpha" -> R.drawable.img_era_classic_1798336161416
            key == "Classic" -> R.drawable.img_era_119_1798336160536
            else -> R.drawable.img_era_classic_1798336161416
        }
        val fallbackTint = when {
            key.startsWith("Snapshot") -> Color(0xFFF59E0B)
            key == "Beta / Alpha" -> Color(0xFF64748B)
            else -> Color(0xFF0EA5E9)
        }
        val subtitle = when {
            meta != null -> meta.subtitle
            key == "Beta / Alpha" -> "Old Beta & Alpha"
            key == "Classic" -> classicLabel
            key.startsWith("Snapshot") -> "Experimental"
            else -> classicLabel
        }
        val sortWeight = meta?.sortKey ?: when {
            key.toIntOrNull() != null -> key.toInt() * 100
            key.startsWith("Snapshot") -> 95
            key == "Classic" -> 80
            key == "Beta / Alpha" -> 50
            else -> 10
        }
        sortWeight to MinecraftEraGroup(
            key = key,
            title = key,
            subtitle = subtitle,
            bannerRes = meta?.bannerRes ?: fallbackBanner,
            tintColor = meta?.tintColor ?: fallbackTint,
            versions = list
        )
    }
        .sortedByDescending { it.first }
        .map { it.second }
}
