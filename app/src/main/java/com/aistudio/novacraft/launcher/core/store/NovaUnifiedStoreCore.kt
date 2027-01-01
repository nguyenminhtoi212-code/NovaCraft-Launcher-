package com.aistudio.novacraft.launcher.core.store

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.account.SkinUtils
import com.aistudio.novacraft.launcher.core.launch.InstanceManager
import com.aistudio.novacraft.launcher.core.mods.HorizonSkinSync
import com.aistudio.novacraft.launcher.core.utils.Instance
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.InetAddress
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Shared HTTP & safety utilities for the unified Skin, Cape, Server, and Provider Sync core.
 * Centralizes connection pooling, bounded body reads, PNG header validation, and HTTPS guards.
 */
internal object SharedStoreHttp {
    const val USER_AGENT = "NovaCraftLauncher/1.0"
    const val MAX_JSON_BYTES = 2L * 1024L * 1024L

    val client: OkHttpClient = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.applyPolicy(
        OkHttpClient.Builder()
            .followRedirects(true)
            .retryOnConnectionFailure(true),
        com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_MINESKIN_V2_SKINS
    ).build()

    fun readBoundedString(resp: Response, maxBytes: Long = MAX_JSON_BYTES): String? {
        val body = resp.body ?: return null
        if (body.contentLength() > maxBytes) return null
        return body.byteStream().use { input ->
            val buffer = ByteArray(8192)
            val out = ByteArrayOutputStream()
            var total = 0L
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBytes) return null
                out.write(buffer, 0, read)
            }
            out.toString("UTF-8")
        }
    }

    data class HttpByteResult(
        val bytes: ByteArray?,
        val httpCode: Int,
        val latencyMs: Long,
        val error: String? = null
    )

    fun readBoundedBytesWithStatus(url: String, maxBytes: Long): HttpByteResult {
        val start = System.currentTimeMillis()
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "image/png,image/*;q=0.9,*/*;q=0.5")
            .get()
            .build()
        return try {
            client.newCall(req).execute().use { resp ->
                val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                if (!resp.isSuccessful) {
                    return@use HttpByteResult(null, resp.code, elapsed, "HTTP ${resp.code}")
                }
                val body = resp.body ?: return@use HttpByteResult(null, resp.code, elapsed, "Empty body")
                if (body.contentLength() > maxBytes) {
                    return@use HttpByteResult(null, resp.code, elapsed, "Response too large")
                }
                val bytes = body.byteStream().use { input ->
                    val buffer = ByteArray(8192)
                    val out = ByteArrayOutputStream()
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > maxBytes) return@use null
                        out.write(buffer, 0, read)
                    }
                    out.toByteArray()
                } ?: return@use HttpByteResult(null, resp.code, elapsed, "Response exceeded limit")
                if (bytes.isEmpty()) {
                    HttpByteResult(null, resp.code, elapsed, "Empty image")
                } else {
                    HttpByteResult(bytes, resp.code, elapsed, null)
                }
            }
        } catch (e: Exception) {
            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            HttpByteResult(null, 0, elapsed, e.localizedMessage ?: e.javaClass.simpleName)
        }
    }

    fun readBoundedBytes(url: String, maxBytes: Long): ByteArray? =
        readBoundedBytesWithStatus(url, maxBytes).bytes

    fun isPngHeader(bytes: ByteArray): Boolean =
        bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()

    fun probeImageUrl(url: String): Boolean = runCatching {
        val headResult = runCatching {
            val headReq = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .head()
                .build()
            client.newCall(headReq).execute().use { res ->
                when {
                    res.isSuccessful -> {
                        val ct = res.header("Content-Type").orEmpty().lowercase()
                        if (ct.isEmpty() || ct.startsWith("image/") || ct.contains("octet-stream")) true else null
                    }
                    res.code == 400 || res.code == 403 || res.code == 405 -> null
                    else -> false
                }
            }
        }.getOrNull()

        if (headResult != null) return@runCatching headResult

        val getReq = Request.Builder()
            .url(url)
            .header("Range", "bytes=0-15")
            .header("Accept", "image/png,image/*;q=0.9,*/*;q=0.5")
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        client.newCall(getReq).execute().use { r ->
            if (!r.isSuccessful) return@use false
            val ct = r.header("Content-Type").orEmpty().lowercase()
            if (ct.startsWith("image/")) return@use true
            if (ct.isEmpty() || ct.contains("octet-stream")) {
                val sample = ByteArray(8)
                val read = r.body?.byteStream()?.use { it.read(sample) } ?: 0
                return@use read >= 8 && isPngHeader(sample)
            }
            false
        }
    }.getOrDefault(false)

    fun safeString(el: JsonElement?): String? =
        el?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.takeIf { it.isNotEmpty() }

    fun safeLong(el: JsonElement?, default: Long = 0L): Long {
        val p = el?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive ?: return default
        return when {
            p.isNumber -> runCatching { p.asLong }.getOrElse { runCatching { p.asDouble.toLong() }.getOrDefault(default) }
            p.isString -> p.asString.trim().toLongOrNull() ?: default
            else -> default
        }
    }

    fun safeInt(el: JsonElement?, default: Int = 0): Int =
        safeLong(el, default.toLong()).coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()

    fun safeBoolean(el: JsonElement?, default: Boolean = false): Boolean {
        val p = el?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive ?: return default
        return when {
            p.isBoolean -> p.asBoolean
            p.isNumber -> p.asInt != 0
            p.isString -> when (p.asString.trim().lowercase()) {
                "true", "1", "yes" -> true
                "false", "0", "no" -> false
                else -> default
            }
            else -> default
        }
    }

    fun upgradeKnownHttp(raw: String, hosts: List<String>): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("http://", ignoreCase = true)) return trimmed
        val withoutScheme = trimmed.substring(7)
        val matched = hosts.any { withoutScheme.startsWith(it, ignoreCase = true) }
        return if (matched) "https://$withoutScheme" else trimmed
    }
}

// ============================================================================
// 1. UNIFIED PROVIDER REGISTRY (Global & Vietnam APIs + Web Portals)
// ============================================================================

enum class ProviderCategory(val id: String) {
    SKIN("skin"),
    CAPE("cape"),
    SERVER("server"),
    LOADER("loader");

    companion object {
        fun fromId(raw: String?): ProviderCategory = when (raw?.trim()?.lowercase()) {
            "skin", "skins" -> SKIN
            "cape", "capes", "cloak", "cloaks" -> CAPE
            "server", "servers" -> SERVER
            "loader", "loaders", "fabric", "meta", "engine" -> LOADER
            else -> SKIN
        }
    }
}

enum class ProviderKind(val id: String) {
    API("api"),
    PORTAL("portal");

    companion object {
        fun fromId(raw: String?): ProviderKind =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: PORTAL
    }
}

enum class ProviderRegion(val id: String) {
    GLOBAL("GLOBAL"),
    VIETNAM("VN");

    companion object {
        fun fromId(raw: String?): ProviderRegion =
            if (raw.equals("VN", ignoreCase = true) || raw.equals("VIETNAM", ignoreCase = true)) VIETNAM else GLOBAL
    }
}

data class UnifiedProviderEntry(
    val id: String,
    val name: String,
    val url: String,
    val category: ProviderCategory,
    val kind: ProviderKind,
    val region: ProviderRegion,
    val badge: String = "",
    val builtIn: Boolean = false,
    val enabled: Boolean = true
) {
    val host: String
        get() = url.toHttpUrlOrNull()?.host?.lowercase().orEmpty()
}

data class ProviderHealth(
    val id: String,
    val reachable: Boolean,
    val latencyMs: Long = 0L,
    val httpCode: Int = 0,
    val checkedAtMs: Long = System.currentTimeMillis()
)

data class ProviderSyncSummary(
    val totalChecked: Int,
    val onlineCount: Int,
    val importedCount: Int = 0,
    val timestampMs: Long = System.currentTimeMillis()
)

private data class StoredCustomProviders(
    val customProviders: List<StoredProviderItem> = emptyList(),
    val disabledBuiltInIds: List<String> = emptyList(),
    val lastFeedUrl: String = ""
)

private data class StoredProviderItem(
    val id: String = "",
    val name: String = "",
    val url: String = "",
    val category: String = "skin",
    val kind: String = "portal",
    val region: String = "GLOBAL",
    val badge: String = "",
    val enabled: Boolean = true
)

/**
 * Persistent, unlimited HTTPS provider registry syncing real-time Global & Vietnam
 * APIs and web portals across Skins, Capes, and Servers.
 */
object UnifiedProviderRegistry {

    private const val STORE_FILE = "unified_providers_registry.json"
    private const val MAX_JSON_BYTES = 2L * 1024L * 1024L
    private const val MAX_IMPORT_BATCH = 2000

    private val gson = Gson()
    private val probeClient = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.applyPolicy(
        SharedStoreHttp.client.newBuilder(),
        com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_SRV_MCSRVSTAT_V3
    ).build()

    val BUILT_IN_PROVIDERS: List<UnifiedProviderEntry> = listOf(
        // --- SKINS: Catalog & Trending JSON APIs ---
        UnifiedProviderEntry("skin_api_mineskin_v2", "MineSkin v2 API", com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_MINESKIN_V2_SKINS), ProviderCategory.SKIN, ProviderKind.API, ProviderRegion.GLOBAL, "Catalog", builtIn = true),
        UnifiedProviderEntry("skin_api_crafty_trending", "Crafty.gg Trending API", "${com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_CRAFTY_V2_TRENDING)}?page={page}", ProviderCategory.SKIN, ProviderKind.API, ProviderRegion.GLOBAL, "Trending", builtIn = true),
        UnifiedProviderEntry("skin_api_crafty_list", "Crafty.gg Skins API", "${com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_CRAFTY_V2_SKINS)}?page={page}", ProviderCategory.SKIN, ProviderKind.API, ProviderRegion.GLOBAL, "Catalog", builtIn = true),
        UnifiedProviderEntry("skin_api_mineskin_v1", "MineSkin Live v1", "${com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_MINESKIN_V1_LIST)}{page}", ProviderCategory.SKIN, ProviderKind.API, ProviderRegion.GLOBAL, "Live", builtIn = true),

        // --- SKINS: Profile, Texture & Avatar Render APIs ---
        UnifiedProviderEntry("skin_api_mojang_official", "Mojang Official API", "${com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_MOJANG_PROFILE_BY_NAME)}{username}", ProviderCategory.SKIN, ProviderKind.API, ProviderRegion.GLOBAL, "Official", builtIn = true),
        UnifiedProviderEntry("skin_api_ashcon", "Ashcon Mojang API", "${com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_ASHCON_USER)}{username}", ProviderCategory.SKIN, ProviderKind.API, ProviderRegion.GLOBAL, "Mojang", builtIn = true),
        UnifiedProviderEntry("skin_api_skinmc_render", "SkinMC Render API", "https://skinmc.net/api/v1/renders/skins/{username}", ProviderCategory.SKIN, ProviderKind.API, ProviderRegion.GLOBAL, "SkinMC", builtIn = true),
        UnifiedProviderEntry("skin_api_laby", "Laby.net API v3", "https://laby.net/api/v3/user/{username}", ProviderCategory.SKIN, ProviderKind.API, ProviderRegion.GLOBAL, "Profile", builtIn = true),
        UnifiedProviderEntry("skin_api_mcapi", "MC-API Profile", "https://mc-api.io/profile/{username}", ProviderCategory.SKIN, ProviderKind.API, ProviderRegion.GLOBAL, "Profile", builtIn = true),
        UnifiedProviderEntry("skin_api_elyby", "Ely.by SkinSystem", "https://skinsystem.ely.by/skins/{username}.png", ProviderCategory.SKIN, ProviderKind.API, ProviderRegion.VIETNAM, "VN/GL", builtIn = true),
        UnifiedProviderEntry("skin_api_mcheads_skin", "MC-Heads Skin API", "https://mc-heads.net/skin/{username}", ProviderCategory.SKIN, ProviderKind.API, ProviderRegion.GLOBAL, "Skin", builtIn = true),
        UnifiedProviderEntry("skin_api_mcheads_avatar", "MC-Heads Avatar API", "https://mc-heads.net/avatar/{username}/64", ProviderCategory.SKIN, ProviderKind.API, ProviderRegion.GLOBAL, "Avatar", builtIn = true),
        UnifiedProviderEntry("skin_api_mineskin_eu", "MineSkin.eu Skin API", "https://mineskin.eu/skin/{username}", ProviderCategory.SKIN, ProviderKind.API, ProviderRegion.GLOBAL, "Skin", builtIn = true),
        UnifiedProviderEntry("skin_api_minotar", "Minotar Skin API", "https://minotar.net/skin/{username}", ProviderCategory.SKIN, ProviderKind.API, ProviderRegion.GLOBAL, "Skin", builtIn = true),
        UnifiedProviderEntry("skin_api_crafatar", "Crafatar Render", "${com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_CRAFATAR_SKIN_SAMPLE)}069a79f444e94726a5befca90e38aaf5", ProviderCategory.SKIN, ProviderKind.API, ProviderRegion.GLOBAL, "3D", builtIn = true),

        // --- SKINS: Global & Vietnam Web Portals ---
        UnifiedProviderEntry("skin_web_skinmc_me", "SkinMC.me", "https://skinmc.me", ProviderCategory.SKIN, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Link", builtIn = true),
        UnifiedProviderEntry("skin_web_skinmc_net", "SkinMC Skins", "https://skinmc.net/skins", ProviderCategory.SKIN, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "3D", builtIn = true),
        UnifiedProviderEntry("skin_web_mineskin", "MineSkin", "https://mineskin.org", ProviderCategory.SKIN, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "API", builtIn = true),
        UnifiedProviderEntry("skin_web_namemc", "NameMC Skins", "https://namemc.com/minecraft-skins/trending", ProviderCategory.SKIN, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Global", builtIn = true),
        UnifiedProviderEntry("skin_web_laby", "Laby.net Skins", "https://laby.net/skins", ProviderCategory.SKIN, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "API", builtIn = true),
        UnifiedProviderEntry("skin_web_crafty", "Crafty.gg Skins", com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_CRAFTY_SKINS_WEB), ProviderCategory.SKIN, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "HD", builtIn = true),
        UnifiedProviderEntry("skin_web_skindex", "Skindex", "https://www.minecraftskins.com", ProviderCategory.SKIN, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Global", builtIn = true),
        UnifiedProviderEntry("skin_web_elyby", "Ely.by Skins", com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_ELY_SKINS_WEB), ProviderCategory.SKIN, ProviderKind.PORTAL, ProviderRegion.VIETNAM, "VN/GL", builtIn = true),
        UnifiedProviderEntry("skin_web_novaskin", "NovaSkin", "https://minecraft.novaskin.me", ProviderCategory.SKIN, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Editor", builtIn = true),
        UnifiedProviderEntry("skin_web_pmc", "PlanetMinecraft", "https://www.planetminecraft.com/skins/", ProviderCategory.SKIN, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Global", builtIn = true),
        UnifiedProviderEntry("skin_web_skinsmc", "SkinsMC", "https://skinsmc.org", ProviderCategory.SKIN, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "HD", builtIn = true),
        UnifiedProviderEntry("skin_web_mskins", "MSkins", "https://mskins.net", ProviderCategory.SKIN, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Catalog", builtIn = true),

        // --- CAPES: Real-time Public APIs ---
        UnifiedProviderEntry("cape_api_mineskin_v2", "MineSkin Capes v2 API", com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_MINESKIN_V2_CAPES), ProviderCategory.CAPE, ProviderKind.API, ProviderRegion.GLOBAL, "Live", builtIn = true),
        UnifiedProviderEntry("cape_api_ashcon", "Mojang / Ashcon Capes", "${com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_ASHCON_USER)}Notch", ProviderCategory.CAPE, ProviderKind.API, ProviderRegion.GLOBAL, "Official", builtIn = true),
        UnifiedProviderEntry("cape_api_laby", "Laby.net Capes API", "https://laby.net/api/v3/user/", ProviderCategory.CAPE, ProviderKind.API, ProviderRegion.GLOBAL, "API", builtIn = true),
        UnifiedProviderEntry("cape_api_capesdev", "Capes.dev API", "${com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_CAPES_DEV_LOAD)}Notch", ProviderCategory.CAPE, ProviderKind.API, ProviderRegion.GLOBAL, "Multi", builtIn = true),
        UnifiedProviderEntry("cape_api_minecraftcapes", "MinecraftCapes.net API", "${com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_MINECRAFTCAPES_PROFILE)}069a79f444e94726a5befca90e38aaf5", ProviderCategory.CAPE, ProviderKind.API, ProviderRegion.GLOBAL, "API", builtIn = true),
        UnifiedProviderEntry("cape_api_optifine", "OptiFine Cape CDN", "https://s.optifine.net/capes/Notch.png", ProviderCategory.CAPE, ProviderKind.API, ProviderRegion.GLOBAL, "OptiFine", builtIn = true),
        UnifiedProviderEntry("cape_api_elyby", "Ely.by Cloaks API", "https://skinsystem.ely.by/cloaks/", ProviderCategory.CAPE, ProviderKind.API, ProviderRegion.VIETNAM, "VN/GL", builtIn = true),

        // --- CAPES: Global Web Portals ---
        UnifiedProviderEntry("cape_web_namemc", "NameMC Capes", "https://namemc.com/capes", ProviderCategory.CAPE, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Global", builtIn = true),
        UnifiedProviderEntry("cape_web_skinmc", "SkinMC Capes", "https://skinmc.net/capes", ProviderCategory.CAPE, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "SkinMC", builtIn = true),
        UnifiedProviderEntry("cape_web_laby", "Laby.net Capes", "https://laby.net/capes", ProviderCategory.CAPE, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "API", builtIn = true),
        UnifiedProviderEntry("cape_web_crafty", "Crafty.gg Capes", com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_CRAFTY_CAPES_WEB), ProviderCategory.CAPE, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Catalog", builtIn = true),
        UnifiedProviderEntry("cape_web_capesdev", "Capes.dev", com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_CAPES_DEV_HOME), ProviderCategory.CAPE, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "API", builtIn = true),
        UnifiedProviderEntry("cape_web_minecraftcapes", "MinecraftCapes", "https://minecraftcapes.net", ProviderCategory.CAPE, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Global", builtIn = true),
        UnifiedProviderEntry("cape_web_optifine", "OptiFine Capes", "https://optifine.net/capes", ProviderCategory.CAPE, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Classic", builtIn = true),
        UnifiedProviderEntry("cape_web_pmc", "PMC Capes", "https://www.planetminecraft.com/skins/tag/cape/", ProviderCategory.CAPE, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Global", builtIn = true),
        UnifiedProviderEntry("cape_web_minecraft", "Minecraft.net", "https://www.minecraft.net/en-us/profile", ProviderCategory.CAPE, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Official", builtIn = true),

        // --- SERVERS: Real-time Multi-API Status Gateways ---
        UnifiedProviderEntry("srv_api_mcsrvstat", "mcsrvstat.us v3", "${com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_SRV_MCSRVSTAT_V3)}mc.hypixel.net", ProviderCategory.SERVER, ProviderKind.API, ProviderRegion.GLOBAL, "v3", builtIn = true),
        UnifiedProviderEntry("srv_api_mcstatus", "mcstatus.io v2", "${com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_SRV_MCSTATUS_JAVA)}mc.hypixel.net", ProviderCategory.SERVER, ProviderKind.API, ProviderRegion.VIETNAM, "v2", builtIn = true),
        UnifiedProviderEntry("srv_api_minetools", "Minetools Ping API", "${com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_SRV_MINETOOLS_PING)}mc.hypixel.net", ProviderCategory.SERVER, ProviderKind.API, ProviderRegion.GLOBAL, "Ping", builtIn = true),
        UnifiedProviderEntry("srv_api_mcapitr", "MCAPI.TR Status", "https://mcapi.tr/v1/status/java/mc.hypixel.net", ProviderCategory.SERVER, ProviderKind.API, ProviderRegion.GLOBAL, "Fast", builtIn = true),
        UnifiedProviderEntry("srv_api_craftrank", "CraftRank Top API", com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_SRV_CRAFTRANK_TOP), ProviderCategory.SERVER, ProviderKind.API, ProviderRegion.GLOBAL, "Live", builtIn = true),
        UnifiedProviderEntry("srv_api_anyserver", "AnyServer.pro API", com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_SRV_ANYSERVER_LIST), ProviderCategory.SERVER, ProviderKind.API, ProviderRegion.GLOBAL, "List", builtIn = true),
        UnifiedProviderEntry("srv_api_mcapi_io", "MC-API.io Status", "https://mc-api.io/server/JAVA/mc.hypixel.net", ProviderCategory.SERVER, ProviderKind.API, ProviderRegion.GLOBAL, "Java", builtIn = true),

        // --- SERVERS: Global & Vietnam Server Directories ---
        UnifiedProviderEntry("srv_web_namemc", "NameMC Servers", "https://namemc.com/minecraft-servers", ProviderCategory.SERVER, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Global", builtIn = true),
        UnifiedProviderEntry("srv_web_mcmp", "Minecraft-MP", "https://minecraft-mp.com", ProviderCategory.SERVER, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Global", builtIn = true),
        UnifiedProviderEntry("srv_web_topmc", "TopMCServers", "https://topminecraftservers.org", ProviderCategory.SERVER, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Live", builtIn = true),
        UnifiedProviderEntry("srv_web_mcservers", "MCServers.org", "https://minecraftservers.org", ProviderCategory.SERVER, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Global", builtIn = true),
        UnifiedProviderEntry("srv_web_tracky", "TrackyServer", "https://www.trackyserver.com", ProviderCategory.SERVER, ProviderKind.PORTAL, ProviderRegion.GLOBAL, "Live", builtIn = true),
        UnifiedProviderEntry("srv_web_vn_mcmp", "Minecraft-MP VN", "https://minecraft-mp.com/country/vietnam/", ProviderCategory.SERVER, ProviderKind.PORTAL, ProviderRegion.VIETNAM, "VN", builtIn = true),
        UnifiedProviderEntry("srv_web_vn_topg", "TopG Vietnam", "https://topg.org/minecraft-servers/type/vietnam/", ProviderCategory.SERVER, ProviderKind.PORTAL, ProviderRegion.VIETNAM, "VN", builtIn = true),
        UnifiedProviderEntry("srv_web_vn_tracky", "TrackyServer VN", "https://www.trackyserver.com/minecraft-server/country/vn", ProviderCategory.SERVER, ProviderKind.PORTAL, ProviderRegion.VIETNAM, "VN", builtIn = true),
        UnifiedProviderEntry("srv_web_vn_list", "MC Server List VN", "https://minecraft-server-list.com/country/vietnam/", ProviderCategory.SERVER, ProviderKind.PORTAL, ProviderRegion.VIETNAM, "VN", builtIn = true),
        UnifiedProviderEntry("srv_web_vn_minerank", "Minerank VN", "https://minerank.com/minecraft/vietnam", ProviderCategory.SERVER, ProviderKind.PORTAL, ProviderRegion.VIETNAM, "VN", builtIn = true),

        // --- LOADERS: Mod Loader & Engine Meta APIs ---
        UnifiedProviderEntry("loader_api_fabric_loader", "Fabric Meta Loader API", "https://meta.fabricmc.net/v2/versions/loader/{mcVersion}", ProviderCategory.LOADER, ProviderKind.API, ProviderRegion.GLOBAL, "Fabric", builtIn = true),
        UnifiedProviderEntry("loader_api_fabric_game", "Fabric Meta Game API", "https://meta.fabricmc.net/v2/versions/game", ProviderCategory.LOADER, ProviderKind.API, ProviderRegion.GLOBAL, "Game", builtIn = true),
        UnifiedProviderEntry("loader_api_fabric_mirror", "BMCLAPI Fabric Mirror", "${com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_MIRROR_BMCLAPI_BASE)}/fabric-meta/v2/versions/loader/{mcVersion}", ProviderCategory.LOADER, ProviderKind.API, ProviderRegion.VIETNAM, "Mirror", builtIn = true)
    )

    private var loaded = false
    private val _providers = MutableStateFlow(BUILT_IN_PROVIDERS)
    val providers: StateFlow<List<UnifiedProviderEntry>> = _providers.asStateFlow()

    private val _healthMap = MutableStateFlow<Map<String, ProviderHealth>>(emptyMap())
    val healthMap: StateFlow<Map<String, ProviderHealth>> = _healthMap.asStateFlow()

    private val _lastSync = MutableStateFlow<ProviderSyncSummary?>(null)
    val lastSync: StateFlow<ProviderSyncSummary?> = _lastSync.asStateFlow()

    private val _lastFeedUrl = MutableStateFlow("")
    val lastFeedUrl: StateFlow<String> = _lastFeedUrl.asStateFlow()

    private var customList: MutableList<UnifiedProviderEntry> = mutableListOf()
    private var disabledBuiltIns: MutableSet<String> = mutableSetOf()

    @Synchronized
    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val file = File(context.applicationContext.filesDir, STORE_FILE)
        if (file.isFile && file.length() <= MAX_JSON_BYTES) {
            runCatching {
                val parsed = gson.fromJson(file.readText(), StoredCustomProviders::class.java)
                if (parsed != null) {
                    disabledBuiltIns = parsed.disabledBuiltInIds.toMutableSet()
                    _lastFeedUrl.value = parsed.lastFeedUrl
                    customList = parsed.customProviders.mapNotNull { item ->
                        val safe = normalizeSafeHttpsUrl(item.url) ?: return@mapNotNull null
                        val cleanName = item.name.trim().take(64).ifEmpty { return@mapNotNull null }
                        UnifiedProviderEntry(
                            id = item.id.ifBlank { "custom_${UUID.randomUUID().toString().take(8)}" },
                            name = cleanName,
                            url = safe,
                            category = ProviderCategory.fromId(item.category),
                            kind = ProviderKind.fromId(item.kind),
                            region = ProviderRegion.fromId(item.region),
                            badge = item.badge.trim().take(12).ifEmpty {
                                if (item.region.equals("VN", true)) "VN" else "Custom"
                            },
                            builtIn = false,
                            enabled = item.enabled
                        )
                    }.toMutableList()
                }
            }
        }
        publish()
    }

    @Synchronized
    private fun persist(context: Context) {
        val snapshot = StoredCustomProviders(
            customProviders = customList.map {
                StoredProviderItem(
                    id = it.id,
                    name = it.name,
                    url = it.url,
                    category = it.category.id,
                    kind = it.kind.id,
                    region = it.region.id,
                    badge = it.badge,
                    enabled = it.enabled
                )
            },
            disabledBuiltInIds = disabledBuiltIns.toList(),
            lastFeedUrl = _lastFeedUrl.value
        )
        runCatching {
            val file = File(context.applicationContext.filesDir, STORE_FILE)
            val tmp = File(context.applicationContext.filesDir, "$STORE_FILE.tmp")
            tmp.writeText(gson.toJson(snapshot))
            if (file.exists()) file.delete()
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
        }
    }

    private fun publish() {
        val builtIns = BUILT_IN_PROVIDERS.map { it.copy(enabled = it.id !in disabledBuiltIns) }
        _providers.value = builtIns + customList.toList()
    }

    fun normalizeSafeHttpsUrl(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        val sample = trimmed
            .replace("{address}", "example.com")
            .replace("{username}", "Notch")
            .replace("{query}", "steve")
            .replace("{page}", "1")
            .replace("{mcVersion}", "1.21.4")
        val parsed = sample.toHttpUrlOrNull() ?: return null
        if (!parsed.scheme.equals("https", ignoreCase = true)) return null
        val host = parsed.host.lowercase()
        if (host.isBlank() || host == "localhost" || host.endsWith(".local")) return null
        if (isPrivateIpLiteral(host)) return null
        return trimmed
    }

    private fun isPrivateIpLiteral(host: String): Boolean {
        val isIpV4 = host.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}$"))
        val isIpV6 = host.contains(':')
        if (!isIpV4 && !isIpV6) return false
        return runCatching {
            val addr = InetAddress.getByName(host)
            addr.isLoopbackAddress ||
                addr.isSiteLocalAddress ||
                addr.isLinkLocalAddress ||
                addr.isAnyLocalAddress
        }.getOrDefault(true)
    }

    fun portalsFor(category: ProviderCategory): List<UnifiedProviderEntry> =
        _providers.value.filter { it.category == category && it.kind == ProviderKind.PORTAL && it.enabled }

    fun apisFor(category: ProviderCategory): List<UnifiedProviderEntry> =
        _providers.value.filter { it.category == category && it.kind == ProviderKind.API && it.enabled }

    fun allowedHostsFor(category: ProviderCategory): Set<String> =
        _providers.value
            .filter { it.category == category && it.enabled }
            .mapNotNull { it.host.takeIf { h -> h.isNotBlank() } }
            .toSet()

    fun addCustomProvider(
        context: Context,
        name: String,
        rawUrl: String,
        category: ProviderCategory,
        kind: ProviderKind,
        region: ProviderRegion,
        badge: String = ""
    ): Result<UnifiedProviderEntry> {
        ensureLoaded(context)
        val cleanName = name.trim().take(64)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Provider name is too short"))
        }
        val safeUrl = normalizeSafeHttpsUrl(rawUrl)
            ?: return Result.failure(IllegalArgumentException("Only valid public HTTPS URLs are allowed"))
        val entry = UnifiedProviderEntry(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            url = safeUrl,
            category = category,
            kind = kind,
            region = region,
            badge = badge.trim().take(12).ifEmpty {
                if (region == ProviderRegion.VIETNAM) "VN"
                else if (kind == ProviderKind.API) "API"
                else "Custom"
            },
            builtIn = false,
            enabled = true
        )
        synchronized(this) {
            customList.removeAll { it.url.equals(safeUrl, ignoreCase = true) && it.category == category }
            customList.add(0, entry)
            publish()
            persist(context)
        }
        return Result.success(entry)
    }

    fun toggleProvider(context: Context, id: String, enabled: Boolean) {
        ensureLoaded(context)
        synchronized(this) {
            if (BUILT_IN_PROVIDERS.any { it.id == id }) {
                if (enabled) disabledBuiltIns.remove(id) else disabledBuiltIns.add(id)
            } else {
                val idx = customList.indexOfFirst { it.id == id }
                if (idx >= 0) {
                    customList[idx] = customList[idx].copy(enabled = enabled)
                }
            }
            publish()
            persist(context)
        }
    }

    fun removeCustomProvider(context: Context, id: String) {
        ensureLoaded(context)
        synchronized(this) {
            if (customList.removeAll { it.id == id }) {
                publish()
                persist(context)
            }
        }
    }

    suspend fun syncRemoteFeed(
        context: Context,
        rawFeedUrl: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        ensureLoaded(context)
        runCatching {
            val safeUrl = normalizeSafeHttpsUrl(rawFeedUrl)
                ?: throw IllegalArgumentException("Feed URL must be a valid public HTTPS URL")
            val req = Request.Builder()
                .url(safeUrl)
                .header("User-Agent", SharedStoreHttp.USER_AGENT)
                .build()
            val body = probeClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                SharedStoreHttp.readBoundedString(resp, MAX_JSON_BYTES)
                    ?: throw IllegalStateException("Feed exceeds 2 MB limit or is empty")
            }
            val parsed = JsonParser.parseString(body)
            val arr = when {
                parsed.isJsonArray -> parsed.asJsonArray
                parsed.isJsonObject && parsed.asJsonObject.has("providers") ->
                    parsed.asJsonObject.getAsJsonArray("providers")
                else -> throw IllegalArgumentException("Invalid provider JSON format")
            }

            val imported = mutableListOf<UnifiedProviderEntry>()
            for (elem in arr.take(MAX_IMPORT_BATCH)) {
                val obj = elem.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                val name = obj.get("name")?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.take(64).orEmpty()
                val raw = obj.get("url")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                val safe = normalizeSafeHttpsUrl(raw) ?: continue
                if (name.length < 2) continue
                val cat = ProviderCategory.fromId(obj.get("category")?.takeIf { it.isJsonPrimitive }?.asString)
                val kind = ProviderKind.fromId(obj.get("kind")?.takeIf { it.isJsonPrimitive }?.asString)
                val reg = ProviderRegion.fromId(obj.get("region")?.takeIf { it.isJsonPrimitive }?.asString)
                val badge = obj.get("badge")?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.take(12).orEmpty()
                    .ifEmpty { if (reg == ProviderRegion.VIETNAM) "VN" else if (kind == ProviderKind.API) "API" else "Sync" }
                imported.add(
                    UnifiedProviderEntry(
                        id = "sync_${Math.abs((safe + cat.id).hashCode())}",
                        name = name,
                        url = safe,
                        category = cat,
                        kind = kind,
                        region = reg,
                        badge = badge,
                        builtIn = false,
                        enabled = true
                    )
                )
            }

            synchronized(this@UnifiedProviderRegistry) {
                val existingUrls = customList.map { "${it.category.id}|${it.url.lowercase()}" }.toMutableSet()
                val builtInUrls = BUILT_IN_PROVIDERS.map { "${it.category.id}|${it.url.lowercase()}" }.toSet()
                var addedCount = 0
                for (entry in imported) {
                    val key = "${entry.category.id}|${entry.url.lowercase()}"
                    if (key !in existingUrls && key !in builtInUrls) {
                        customList.add(entry)
                        existingUrls.add(key)
                        addedCount++
                    }
                }
                _lastFeedUrl.value = safeUrl
                publish()
                persist(context)
                _lastSync.value = ProviderSyncSummary(
                    totalChecked = _providers.value.size,
                    onlineCount = _healthMap.value.values.count { it.reachable },
                    importedCount = addedCount
                )
                addedCount
            }
        }
    }

    suspend fun syncAllHealth(
        context: Context,
        filterCategory: ProviderCategory? = null
    ): ProviderSyncSummary = withContext(Dispatchers.IO) {
        ensureLoaded(context)
        val targets = _providers.value.filter {
            it.enabled && (filterCategory == null || it.category == filterCategory)
        }
        val results = coroutineScope {
            targets.map { entry ->
                async {
                    val probeUrl = entry.url
                        .replace("{address}", "mc.hypixel.net")
                        .replace("{username}", "Notch")
                        .replace("{query}", "steve")
                        .replace("{page}", "1")
                        .replace("{mcVersion}", "1.21.4")
                    val start = System.currentTimeMillis()
                    val headOutcome = runCatching {
                        val req = Request.Builder()
                            .url(probeUrl)
                            .head()
                            .header("User-Agent", SharedStoreHttp.USER_AGENT)
                            .build()
                        probeClient.newCall(req).execute().use { resp ->
                            val code = resp.code
                            when {
                                code in 200..399 -> true to code
                                code == 400 || code == 403 || code == 404 || code == 405 -> null
                                else -> false to code
                            }
                        }
                    }.getOrNull()

                    val outcome = headOutcome ?: runCatching {
                        val req = Request.Builder()
                            .url(probeUrl)
                            .header("Accept", "application/json,image/*,*/*;q=0.8")
                            .header("User-Agent", SharedStoreHttp.USER_AGENT)
                            .get()
                            .build()
                        probeClient.newCall(req).execute().use { resp ->
                            val code = resp.code
                            (code in 200..399) to code
                        }
                    }.getOrDefault(false to 0)

                    val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                    entry.id to ProviderHealth(
                        id = entry.id,
                        reachable = outcome.first,
                        latencyMs = elapsed,
                        httpCode = outcome.second
                    )
                }
            }.awaitAll()
        }
        val updated = _healthMap.value.toMutableMap()
        results.forEach { (id, h) -> updated[id] = h }
        _healthMap.value = updated
        val summary = ProviderSyncSummary(
            totalChecked = results.size,
            onlineCount = results.count { it.second.reachable }
        )
        _lastSync.value = summary
        summary
    }
}

// ============================================================================
// 2. UNIFIED SKIN STORE SERVICE (MineSkin v2/v1, Mojang, Laby, MC-API, Ely.by, Minotar)
// ============================================================================

enum class SkinStoreRegion {
    GLOBAL,
    VIETNAM
}

enum class SkinStoreProvider(val displayName: String) {
    ALL("Auto Multi-API"),
    MINESKIN_V2("MineSkin v2"),
    CRAFTY_GG("Crafty.gg v2"),
    SKINMC("SkinMC.me"),
    MINESKIN_V1("MineSkin Live"),
    LABY("Laby.net"),
    MOJANG("Mojang / MC-API")
}

enum class SkinStoreCategory(val keywords: List<String>) {
    ALL(emptyList()),
    HD(listOf("hd", "128x128")),
    ANIME(listOf("anime", "naruto", "gojo")),
    MONSTERS(listOf("monster", "creeper", "zombie", "demon")),
    HEROES(listOf("hero", "knight", "spiderman")),
    CUTE(listOf("cute", "kawaii", "cat")),
    GAMING(listOf("gamer", "cyber", "neon"))
}

enum class SkinStoreSort {
    TRENDING,
    NEWEST
}

data class SkinWebPortal(
    val id: String,
    val name: String,
    val url: String,
    val badge: String
)

data class SkinStoreItem(
    val id: String,
    val name: String,
    val variant: String,
    val views: Long,
    val timestamp: Long,
    val skinTextureUrl: String,
    val previewHeadUrl: String? = null,
    val isPlayerLookup: Boolean = false,
    val providerName: String = "MineSkin"
) {
    val isSlim: Boolean
        get() = variant.equals("slim", ignoreCase = true)
}

data class SkinHeadPreview(
    val head: ImageBitmap,
    val widthPx: Int,
    val heightPx: Int
) {
    val isHd: Boolean
        get() = widthPx > 64 || heightPx > 64
}

data class SkinStorePage(
    val items: List<SkinStoreItem>,
    val nextCursor: String? = null,
    val usedFallback: Boolean = false,
    val activeProvider: String = "MineSkin v2"
)

enum class SkinRenderProvider(
    val id: String,
    val displayName: String,
    val shortBadge: String,
    val hostLabel: String
) {
    ELY_BY("elyby", "Ely.by SkinSystem", "VN/GL", "skinsystem.ely.by"),
    MINOTAR("minotar", "Minotar", "Avatar", "minotar.net"),
    MC_HEADS("mcheads", "MC-Heads", "Render", "mc-heads.net")
}

data class SkinAvatarProviderResult(
    val provider: SkinRenderProvider,
    val username: String,
    val skinUrl: String,
    val avatarUrl: String,
    val helmUrl: String?,
    val bustOrBodyUrl: String?,
    val skinBitmap: Bitmap?,
    val avatarBitmap: Bitmap?,
    val helmBitmap: Bitmap?,
    val bustOrBodyBitmap: Bitmap?,
    val capeBitmap: Bitmap? = null,
    val capeUrl: String? = null,
    val isSlim: Boolean = false,
    val httpCode: Int = 0,
    val latencyMs: Long = 0L,
    val errorMessage: String? = null
) {
    val hasSkin: Boolean get() = skinBitmap != null && !skinBitmap.isRecycled
    val hasAnyImage: Boolean get() = hasSkin || avatarBitmap != null || helmBitmap != null || bustOrBodyBitmap != null
    val widthPx: Int get() = skinBitmap?.width ?: 0
    val heightPx: Int get() = skinBitmap?.height ?: 0
    val isHd: Boolean get() = widthPx > 64 || heightPx > 64

    fun toSkinStoreItem(): SkinStoreItem = SkinStoreItem(
        id = "${provider.id}_${username.lowercase()}",
        name = username,
        variant = if (isSlim) "slim" else "classic",
        views = 0L,
        timestamp = System.currentTimeMillis(),
        skinTextureUrl = skinUrl,
        previewHeadUrl = avatarUrl,
        isPlayerLookup = true,
        providerName = provider.displayName
    )
}

data class SkinViewerBundle(
    val username: String,
    val results: List<SkinAvatarProviderResult>,
    val fetchedAtMs: Long = System.currentTimeMillis()
)

object SkinStoreService {

    private val MINESKIN_V2_ENDPOINT: String
        get() = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
            com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_MINESKIN_V2_SKINS
        )
    private val MINESKIN_V1_LIST_ENDPOINT: String
        get() = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
            com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_MINESKIN_V1_LIST
        )
    private val CRAFTY_TRENDING_ENDPOINT: String
        get() = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
            com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_CRAFTY_V2_TRENDING
        )
    private val CRAFTY_LIST_ENDPOINT: String
        get() = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
            com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_CRAFTY_V2_SKINS
        )
    private val ASHCON_PROFILE_ENDPOINT: String
        get() = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
            com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_ASHCON_USER
        )
    private const val LABY_USER_ENDPOINT = "https://laby.net/api/v3/user/"
    private const val MC_API_PROFILE_ENDPOINT = "https://mc-api.io/profile/"
    private const val ELYBY_SKIN_ENDPOINT = "https://skinsystem.ely.by/skins/"
    private const val MCHEADS_SKIN_ENDPOINT = "https://mc-heads.net/skin/"
    private const val MCHEADS_AVATAR_ENDPOINT = "https://mc-heads.net/avatar/"
    private const val MINESKIN_EU_SKIN_ENDPOINT = "https://mineskin.eu/skin/"
    private const val MINOTAR_SKIN_ENDPOINT = "https://minotar.net/skin/"
    private val MOJANG_PROFILE_ENDPOINT: String
        get() = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
            com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_MOJANG_PROFILE_BY_NAME
        )
    private const val MOJANG_SESSION_ENDPOINT = "https://sessionserver.mojang.com/session/minecraft/profile/"
    private const val SKINMC_RENDER_SKIN_ENDPOINT = "https://skinmc.net/api/v1/renders/skins/"
    private const val SKINMC_RENDER_PROFILE_ENDPOINT = "https://skinmc.net/api/v1/renders/profiles/"
    private const val MAX_SKIN_BYTES = 4L * 1024L * 1024L
    private const val MAX_THUMB_BYTES = 3L * 1024L * 1024L
    private const val PAGE_SIZE = 24

    val CONNECTED_WEB_PORTALS = listOf(
        SkinWebPortal("skinmc_me", "SkinMC.me", "https://skinmc.me", "Link"),
        SkinWebPortal("skinmc_net", "SkinMC", "https://skinmc.net/skins", "3D"),
        SkinWebPortal("mineskin", "MineSkin", "https://mineskin.org", "API"),
        SkinWebPortal("namemc", "NameMC", "https://namemc.com/minecraft-skins/trending", "Global"),
        SkinWebPortal("laby", "Laby.net", "https://laby.net/skins", "API"),
        SkinWebPortal("crafty", "Crafty.gg", com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_CRAFTY_SKINS_WEB), "HD"),
        SkinWebPortal("skindex", "Skindex", "https://www.minecraftskins.com", "Global"),
        SkinWebPortal("elyby", "Ely.by", com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_ELY_SKINS_WEB), "VN/Global")
    )

    private val ALLOWED_API_HOSTS = setOf(
        "api.mojang.com",
        "sessionserver.mojang.com",
        "api.mineskin.org",
        "api.crafty.gg",
        "skinmc.net",
        "skinmc.me",
        "textures.minecraft.net",
        "mineskin.eu",
        "render.crafty.gg",
        "crafatar.com",
        "api.ashcon.app",
        "laby.net",
        "mc-api.io",
        "mc-heads.net",
        "skinsystem.ely.by",
        "minotar.net"
    )

    private val ALLOWED_PORTAL_HOSTS = setOf(
        "skinmc.me",
        "skinmc.net",
        "skinsmc.org",
        "mineskin.org",
        "namemc.com",
        "laby.net",
        "crafty.gg",
        "www.minecraftskins.com",
        "ely.by",
        "mineskin.eu"
    )

    private val USERNAME_REGEX = Regex("^[A-Za-z0-9_]{3,16}$")

    private val httpClient = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.applyPolicy(
        SharedStoreHttp.client.newBuilder(),
        com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_MINESKIN_V2_SKINS
    ).build()

    private val headPreviewCache = LruCache<String, SkinHeadPreview>(96)
    private val fullBitmapCache = LruCache<String, Bitmap>(28)

    fun allConnectedPortals(): List<SkinWebPortal> {
        val dynamic = UnifiedProviderRegistry.portalsFor(ProviderCategory.SKIN)
        if (dynamic.isEmpty()) return CONNECTED_WEB_PORTALS
        return dynamic.map { entry ->
            SkinWebPortal(
                id = entry.id,
                name = entry.name,
                url = entry.url,
                badge = entry.badge.ifBlank { entry.region.id }
            )
        }
    }

    fun openSkinWebPortal(context: Context, portal: SkinWebPortal): Boolean {
        return try {
            val parsed = Uri.parse(portal.url)
            if (parsed.scheme != "https") return false
            val host = parsed.host?.lowercase() ?: return false
            val allowed = host in ALLOWED_PORTAL_HOSTS ||
                host in UnifiedProviderRegistry.allowedHostsFor(ProviderCategory.SKIN)
            if (!allowed) return false
            val intent = Intent(Intent.ACTION_VIEW, parsed).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun normalizeAllowedHttpsUrl(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val upgraded = SharedStoreHttp.upgradeKnownHttp(
            raw,
            listOf("textures.minecraft.net/", "skinsystem.ely.by/", "skinmc.net/", "skinmc.me/")
        )
        val parsed = upgraded.toHttpUrlOrNull() ?: return null
        if (parsed.scheme != "https") return null
        val host = parsed.host.lowercase()
        val allowed = host in ALLOWED_API_HOSTS ||
            host in UnifiedProviderRegistry.allowedHostsFor(ProviderCategory.SKIN)
        if (!allowed) return null
        return parsed.toString()
    }

    suspend fun fetchSkins(
        region: SkinStoreRegion,
        provider: SkinStoreProvider = SkinStoreProvider.ALL,
        category: SkinStoreCategory = SkinStoreCategory.ALL,
        query: String,
        sort: SkinStoreSort,
        afterCursor: String? = null
    ): Result<SkinStorePage> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()

        if (provider == SkinStoreProvider.LABY) {
            return@withContext fetchFromProfileProvider(
                trimmed = trimmed,
                provider = SkinStoreProvider.LABY,
                region = region,
                sort = sort
            )
        }
        if (provider == SkinStoreProvider.MOJANG) {
            return@withContext fetchFromProfileProvider(
                trimmed = trimmed,
                provider = SkinStoreProvider.MOJANG,
                region = region,
                sort = sort
            )
        }
        if (provider == SkinStoreProvider.CRAFTY_GG) {
            val pageNum = afterCursor?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val craftyRes = fetchCraftySkinsPage(
                pageNum = pageNum,
                sort = sort,
                trending = sort == SkinStoreSort.TRENDING && trimmed.isBlank()
            )
            val livePlayerItems = if (trimmed.matches(USERNAME_REGEX) && afterCursor.isNullOrBlank()) {
                lookupPlayerAcrossAllProviders(trimmed)
            } else {
                emptyList()
            }
            val craftyOk = craftyRes.getOrNull()
            if (craftyOk != null && (craftyOk.items.isNotEmpty() || livePlayerItems.isNotEmpty())) {
                val merged = (livePlayerItems + craftyOk.items).distinctBy { it.skinTextureUrl }
                return@withContext Result.success(craftyOk.copy(items = merged))
            }
            if (livePlayerItems.isNotEmpty()) {
                return@withContext Result.success(
                    SkinStorePage(
                        items = livePlayerItems,
                        nextCursor = null,
                        usedFallback = true,
                        activeProvider = livePlayerItems.first().providerName
                    )
                )
            }
            return@withContext craftyRes
        }
        if (provider == SkinStoreProvider.SKINMC) {
            return@withContext fetchFromProfileProvider(
                trimmed = trimmed,
                provider = SkinStoreProvider.SKINMC,
                region = region,
                sort = sort
            )
        }
        if (provider == SkinStoreProvider.MINESKIN_V1) {
            val pageNum = afterCursor?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val v1Res = fetchMineSkinLegacyPage(pageNum = pageNum, sort = sort)
            val livePlayerItems = if (trimmed.matches(USERNAME_REGEX) && afterCursor.isNullOrBlank()) {
                lookupPlayerAcrossAllProviders(trimmed)
            } else {
                emptyList()
            }
            val v1Ok = v1Res.getOrNull()
            if (v1Ok != null && (v1Ok.items.isNotEmpty() || livePlayerItems.isNotEmpty())) {
                val merged = (livePlayerItems + v1Ok.items).distinctBy { it.skinTextureUrl }
                return@withContext Result.success(v1Ok.copy(items = merged))
            }
            return@withContext if (livePlayerItems.isNotEmpty()) {
                Result.success(
                    SkinStorePage(
                        items = livePlayerItems,
                        nextCursor = null,
                        usedFallback = true,
                        activeProvider = livePlayerItems.first().providerName
                    )
                )
            } else {
                v1Res
            }
        }

        val primaryResult = when {
            trimmed.isNotBlank() -> {
                val filterTerm = if (category == SkinStoreCategory.ALL) {
                    trimmed
                } else {
                    "$trimmed ${category.keywords.firstOrNull().orEmpty()}".trim()
                }
                val primary = fetchMineSkinV2Page(filter = filterTerm, sort = sort, afterCursor = afterCursor)
                if (primary.isSuccess && primary.getOrThrow().items.isNotEmpty()) {
                    primary
                } else {
                    fetchMineSkinV2Page(filter = trimmed, sort = sort, afterCursor = afterCursor)
                }
            }
            region == SkinStoreRegion.VIETNAM && afterCursor.isNullOrBlank() -> {
                fetchVietnamDiscoveryPage(category = category, sort = sort)
            }
            category != SkinStoreCategory.ALL && afterCursor.isNullOrBlank() -> {
                fetchCategoryDiscoveryPage(category = category, sort = sort)
            }
            else -> {
                val effectiveFilter = when {
                    category != SkinStoreCategory.ALL -> category.keywords.firstOrNull().orEmpty()
                    region == SkinStoreRegion.VIETNAM -> "vietnam"
                    else -> ""
                }
                fetchMineSkinV2Page(filter = effectiveFilter, sort = sort, afterCursor = afterCursor)
            }
        }

        val livePlayerItems = if (trimmed.matches(USERNAME_REGEX) && afterCursor.isNullOrBlank()) {
            lookupPlayerAcrossAllProviders(trimmed)
        } else {
            emptyList()
        }

        val primaryOk = primaryResult.getOrNull()
        if (primaryOk != null && (primaryOk.items.isNotEmpty() || provider == SkinStoreProvider.MINESKIN_V2)) {
            val merged = (livePlayerItems + primaryOk.items).distinctBy { it.skinTextureUrl }
            return@withContext Result.success(primaryOk.copy(items = merged))
        }

        if (provider == SkinStoreProvider.ALL) {
            val pageNum = afterCursor?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val craftyRes = fetchCraftySkinsPage(
                pageNum = pageNum,
                sort = sort,
                trending = sort == SkinStoreSort.TRENDING
            )
            craftyRes.onSuccess { craftyPage ->
                if (craftyPage.items.isNotEmpty()) {
                    val merged = (livePlayerItems + craftyPage.items).distinctBy { it.skinTextureUrl }
                    return@withContext Result.success(
                        craftyPage.copy(
                            items = merged,
                            usedFallback = true,
                            activeProvider = if (livePlayerItems.isNotEmpty()) {
                                "Crafty.gg / Profile APIs"
                            } else {
                                "Crafty.gg v2"
                            }
                        )
                    )
                }
            }
            val v1Res = fetchMineSkinLegacyPage(pageNum = pageNum, sort = sort)
            v1Res.onSuccess { v1Page ->
                val merged = (livePlayerItems + v1Page.items).distinctBy { it.skinTextureUrl }
                return@withContext Result.success(
                    v1Page.copy(
                        items = merged,
                        usedFallback = true,
                        activeProvider = if (livePlayerItems.isNotEmpty()) {
                            "Mojang / Laby / MineSkin"
                        } else {
                            "MineSkin Live"
                        }
                    )
                )
            }
        }

        if (livePlayerItems.isNotEmpty()) {
            return@withContext Result.success(
                SkinStorePage(
                    items = livePlayerItems,
                    nextCursor = null,
                    usedFallback = true,
                    activeProvider = livePlayerItems.first().providerName
                )
            )
        }

        primaryResult
    }

    private suspend fun fetchFromProfileProvider(
        trimmed: String,
        provider: SkinStoreProvider,
        region: SkinStoreRegion,
        sort: SkinStoreSort
    ): Result<SkinStorePage> = coroutineScope {
        val lookupTargets = if (trimmed.matches(USERNAME_REGEX)) {
            listOf(trimmed)
        } else if (trimmed.isNotBlank()) {
            val clean = trimmed.replace(Regex("[^A-Za-z0-9_]"), "").take(16)
            if (clean.length >= 3) listOf(clean) else emptyList()
        } else {
            if (region == SkinStoreRegion.VIETNAM) {
                listOf("Notch", "Steve", "Alex", "Dream", "Technoblade", "Jeb_")
            } else {
                listOf("Notch", "Jeb_", "Dream", "Technoblade", "Grian", "MumboJumbo", "Ph1LzA", "Illumina", "Fruitberries")
            }
        }

        val fetched = lookupTargets.map { name ->
            async {
                when (provider) {
                    SkinStoreProvider.SKINMC -> {
                        lookupSkinMcPlayer(name)
                            ?: lookupMojangOfficialPlayer(name)
                            ?: lookupAshconPlayer(name)
                            ?: lookupLabyPlayer(name)
                            ?: lookupMcApiPlayer(name)
                            ?: lookupElyByPlayer(name)
                            ?: lookupMcHeadsPlayer(name)
                            ?: lookupMineSkinEuPlayer(name)
                            ?: lookupMinotarPlayer(name)
                    }
                    SkinStoreProvider.LABY -> lookupLabyPlayer(name)
                        ?: lookupMojangOfficialPlayer(name)
                        ?: lookupAshconPlayer(name)
                        ?: lookupMcHeadsPlayer(name)
                    else -> lookupMojangOfficialPlayer(name)
                        ?: lookupAshconPlayer(name)
                        ?: lookupMcApiPlayer(name)
                        ?: lookupSkinMcPlayer(name)
                        ?: lookupElyByPlayer(name)
                        ?: lookupMcHeadsPlayer(name)
                        ?: lookupMineSkinEuPlayer(name)
                        ?: lookupMinotarPlayer(name)
                }
            }
        }.awaitAll().filterNotNull().distinctBy { it.skinTextureUrl }

        if (fetched.isNotEmpty()) {
            val usedCrossApiFallback = provider == SkinStoreProvider.SKINMC && fetched.none { it.providerName == "SkinMC.me" }
            val label = if (usedCrossApiFallback) {
                "SkinMC.me / Multi-API (${fetched.first().providerName})"
            } else {
                provider.displayName
            }
            return@coroutineScope Result.success(
                SkinStorePage(
                    items = fetched,
                    nextCursor = null,
                    usedFallback = usedCrossApiFallback,
                    activeProvider = label
                )
            )
        }

        val fallbackCrafty = fetchCraftySkinsPage(pageNum = 1, sort = sort, trending = sort == SkinStoreSort.TRENDING)
        if (fallbackCrafty.isSuccess && fallbackCrafty.getOrThrow().items.isNotEmpty()) {
            return@coroutineScope Result.success(
                fallbackCrafty.getOrThrow().copy(
                    usedFallback = true,
                    activeProvider = "Crafty.gg v2"
                )
            )
        }

        val fallback = fetchMineSkinV2Page(filter = trimmed, sort = sort, afterCursor = null)
        if (fallback.isSuccess && fallback.getOrThrow().items.isNotEmpty()) {
            return@coroutineScope Result.success(
                fallback.getOrThrow().copy(
                    usedFallback = true,
                    activeProvider = "MineSkin v2"
                )
            )
        }

        fetchMineSkinLegacyPage(pageNum = 1, sort = sort).map { it.copy(usedFallback = true) }
    }

    suspend fun lookupPlayerAllProviders(username: String): List<SkinStoreItem> = withContext(Dispatchers.IO) {
        val cleaned = username.trim().replace(Regex("[^A-Za-z0-9_]"), "")
        if (!cleaned.matches(USERNAME_REGEX)) return@withContext emptyList()
        lookupPlayerAcrossAllProviders(cleaned)
    }

    private suspend fun lookupPlayerAcrossAllProviders(username: String): List<SkinStoreItem> = coroutineScope {
        val jobs = listOf(
            async { lookupMojangOfficialPlayer(username) },
            async { lookupAshconPlayer(username) },
            async { lookupLabyPlayer(username) },
            async { lookupMcApiPlayer(username) },
            async { lookupSkinMcPlayer(username) },
            async { lookupElyByPlayer(username) }
        )
        val primary = jobs.awaitAll().filterNotNull().distinctBy { it.skinTextureUrl }
        if (primary.isNotEmpty()) return@coroutineScope primary
        val fallbackJobs = listOf(
            async { lookupMcHeadsPlayer(username) },
            async { lookupMineSkinEuPlayer(username) },
            async { lookupMinotarPlayer(username) }
        )
        fallbackJobs.awaitAll().filterNotNull().distinctBy { it.skinTextureUrl }
    }

    private suspend fun fetchCategoryDiscoveryPage(
        category: SkinStoreCategory,
        sort: SkinStoreSort
    ): Result<SkinStorePage> = coroutineScope {
        val queries = category.keywords.take(3)
        if (queries.isEmpty()) {
            return@coroutineScope fetchMineSkinV2Page(filter = "", sort = sort, afterCursor = null)
        }
        val responses = queries.map { q ->
            async { fetchMineSkinV2Page(filter = q, sort = sort, afterCursor = null) }
        }.awaitAll()
        mergePages(responses, sort, "Unable to load ${category.name} skins", "MineSkin v2")
    }

    private suspend fun fetchVietnamDiscoveryPage(
        category: SkinStoreCategory,
        sort: SkinStoreSort
    ): Result<SkinStorePage> = coroutineScope {
        val catWord = category.keywords.firstOrNull()
        val queries = if (catWord != null) {
            listOf("vietnam $catWord", "vn $catWord", "vietnam")
        } else {
            listOf("vietnam", "viet", "vn", "ao dai")
        }
        val responses = queries.map { q ->
            async { fetchMineSkinV2Page(filter = q, sort = sort, afterCursor = null) }
        }.awaitAll()
        mergePages(responses, sort, "Unable to load Vietnam skins", "MineSkin v2 • VN")
    }

    private fun mergePages(
        responses: List<Result<SkinStorePage>>,
        sort: SkinStoreSort,
        fallbackError: String,
        providerName: String
    ): Result<SkinStorePage> {
        val merged = mutableListOf<SkinStoreItem>()
        var primaryCursor: String? = null
        var anySuccess = false

        responses.forEachIndexed { idx, res ->
            res.onSuccess { page ->
                anySuccess = true
                if (idx == 0) primaryCursor = page.nextCursor
                merged.addAll(page.items)
            }
        }

        if (!anySuccess) {
            return responses.firstOrNull() ?: Result.failure(Exception(fallbackError))
        }

        return Result.success(
            SkinStorePage(
                items = sortItems(merged.distinctBy { it.id }, sort),
                nextCursor = primaryCursor,
                activeProvider = providerName
            )
        )
    }

    private fun fetchMineSkinV2Page(
        filter: String,
        sort: SkinStoreSort,
        afterCursor: String?
    ): Result<SkinStorePage> {
        return try {
            val urlBuilder = StringBuilder(MINESKIN_V2_ENDPOINT).append("?size=").append(PAGE_SIZE)
            if (filter.isNotBlank()) {
                urlBuilder.append("&filter=").append(URLEncoder.encode(filter, "UTF-8"))
            }
            if (!afterCursor.isNullOrBlank()) {
                urlBuilder.append("&after=").append(URLEncoder.encode(afterCursor, "UTF-8"))
            }
            val safeUrl = normalizeAllowedHttpsUrl(urlBuilder.toString())
                ?: return Result.failure(Exception("Invalid MineSkin v2 endpoint"))

            val req = Request.Builder()
                .url(safeUrl)
                .header("Accept", "application/json")
                .header("User-Agent", SharedStoreHttp.USER_AGENT)
                .header("MineSkin-User-Agent", SharedStoreHttp.USER_AGENT)
                .get()
                .build()

            httpClient.newCall(req).execute().use { response ->
                if (!response.isSuccessful) {
                    return Result.failure(Exception("MineSkin v2 HTTP ${response.code}"))
                }
                val body = SharedStoreHttp.readBoundedString(response).orEmpty()
                if (body.isBlank()) {
                    return Result.success(SkinStorePage(emptyList(), null, activeProvider = "MineSkin v2"))
                }
                val root = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject
                    ?: return Result.failure(Exception("Invalid MineSkin v2 JSON"))
                val parsed = parseMineSkinArray(root, providerLabel = "MineSkin v2")
                val paginationObj = root.get("pagination")?.takeIf { it.isJsonObject }?.asJsonObject
                val nextCursor = paginationObj
                    ?.get("next")
                    ?.takeIf { it.isJsonObject }
                    ?.asJsonObject
                    ?.get("after")
                    ?.takeIf { it.isJsonPrimitive }
                    ?.asString
                    ?: if (parsed.size >= PAGE_SIZE) parsed.lastOrNull()?.id else null

                Result.success(
                    SkinStorePage(
                        items = sortItems(parsed.distinctBy { it.id }, sort),
                        nextCursor = nextCursor,
                        activeProvider = "MineSkin v2"
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchMineSkinLegacyPage(
        pageNum: Int,
        sort: SkinStoreSort
    ): Result<SkinStorePage> {
        return try {
            val safeUrl = normalizeAllowedHttpsUrl("$MINESKIN_V1_LIST_ENDPOINT$pageNum?size=$PAGE_SIZE")
                ?: return Result.failure(Exception("Invalid MineSkin list endpoint"))

            val req = Request.Builder()
                .url(safeUrl)
                .header("Accept", "application/json")
                .header("User-Agent", SharedStoreHttp.USER_AGENT)
                .get()
                .build()

            httpClient.newCall(req).execute().use { response ->
                if (!response.isSuccessful) {
                    return Result.failure(Exception("MineSkin list HTTP ${response.code}"))
                }
                val body = SharedStoreHttp.readBoundedString(response).orEmpty()
                if (body.isBlank()) {
                    return Result.success(SkinStorePage(emptyList(), null, activeProvider = "MineSkin Live"))
                }
                val root = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject
                    ?: return Result.failure(Exception("Invalid MineSkin list JSON"))
                val parsed = parseMineSkinArray(root, providerLabel = "MineSkin Live")
                val pageObj = root.get("page")?.takeIf { it.isJsonObject }?.asJsonObject
                val totalPages = SharedStoreHttp.safeInt(pageObj?.get("amount"), default = 1).coerceAtLeast(1)
                val nextCursor = if (pageNum < totalPages && parsed.isNotEmpty()) (pageNum + 1).toString() else null

                Result.success(
                    SkinStorePage(
                        items = sortItems(parsed.distinctBy { it.id }, sort),
                        nextCursor = nextCursor,
                        activeProvider = "MineSkin Live"
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchCraftySkinsPage(
        pageNum: Int,
        sort: SkinStoreSort,
        trending: Boolean
    ): Result<SkinStorePage> {
        val safePage = pageNum.coerceAtLeast(1)
        val endpoint = if (trending) CRAFTY_TRENDING_ENDPOINT else CRAFTY_LIST_ENDPOINT
        val providerLabel = if (trending) "Crafty.gg Trending" else "Crafty.gg v2"
        return try {
            val safeUrl = normalizeAllowedHttpsUrl("$endpoint?page=$safePage")
                ?: return Result.failure(Exception("Invalid Crafty.gg endpoint"))

            val req = Request.Builder()
                .url(safeUrl)
                .header("Accept", "application/json")
                .header("User-Agent", SharedStoreHttp.USER_AGENT)
                .get()
                .build()

            httpClient.newCall(req).execute().use { response ->
                if (!response.isSuccessful) {
                    return Result.failure(Exception("Crafty.gg HTTP ${response.code}"))
                }
                val body = SharedStoreHttp.readBoundedString(response).orEmpty()
                if (body.isBlank()) {
                    return Result.success(SkinStorePage(emptyList(), null, activeProvider = providerLabel))
                }
                val parsedRoot = JsonParser.parseString(body)
                val arr = when {
                    parsedRoot.isJsonArray -> parsedRoot.asJsonArray
                    parsedRoot.isJsonObject -> {
                        val rootObj = parsedRoot.asJsonObject
                        rootObj.get("data")?.takeIf { it.isJsonArray }?.asJsonArray
                            ?: rootObj.get("skins")?.takeIf { it.isJsonArray }?.asJsonArray
                            ?: rootObj.get("items")?.takeIf { it.isJsonArray }?.asJsonArray
                    }
                    else -> null
                } ?: return Result.failure(Exception("Invalid Crafty.gg JSON"))

                val hashRegex = Regex("^[A-Za-z0-9]{16,128}$")
                val now = System.currentTimeMillis()
                val items = mutableListOf<SkinStoreItem>()
                arr.forEachIndexed { idx, el ->
                    val obj = el.takeIf { it.isJsonObject }?.asJsonObject ?: return@forEachIndexed
                    val hash = (obj.get("hash") ?: obj.get("texture_hash") ?: obj.get("textureHash"))
                        ?.takeIf { it.isJsonPrimitive }?.asString?.trim()
                        ?.takeIf { it.matches(hashRegex) }
                    val rawSkinUrl = obj.get("texture_url")?.takeIf { it.isJsonPrimitive }?.asString
                        ?: obj.get("url")?.takeIf { it.isJsonPrimitive }?.asString
                        ?: obj.get("texture")?.takeIf { it.isJsonPrimitive }?.asString
                        ?: hash?.let { "https://textures.minecraft.net/texture/$it" }
                    val safeSkinUrl = normalizeAllowedHttpsUrl(rawSkinUrl) ?: return@forEachIndexed

                    val itemIdRaw = hash
                        ?: obj.get("id")?.takeIf { it.isJsonPrimitive }?.asString
                        ?: obj.get("uuid")?.takeIf { it.isJsonPrimitive }?.asString
                        ?: idx.toString()
                    val nameRaw = obj.get("name")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                    val displayName = nameRaw.ifBlank { "Crafty ${itemIdRaw.take(6).uppercase()}" }

                    val modelStr = obj.get("model")?.takeIf { it.isJsonPrimitive }?.asString
                        ?: obj.get("variant")?.takeIf { it.isJsonPrimitive }?.asString
                    val isSlim = modelStr.equals("slim", ignoreCase = true) ||
                        obj.get("slim")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }?.asBoolean == true

                    val views = (obj.get("views") ?: obj.get("player_count"))
                        ?.takeIf { it.isJsonPrimitive }?.asString?.toLongOrNull() ?: 0L
                    val ts = (obj.get("timestamp") ?: obj.get("created_at_ms"))
                        ?.takeIf { it.isJsonPrimitive }?.asString?.toLongOrNull()
                        ?: (now - idx * 1000L)
                    val headUrl = hash?.let { normalizeAllowedHttpsUrl("https://render.crafty.gg/2d/head/$it?size=64") }

                    items.add(
                        SkinStoreItem(
                            id = "crafty_$itemIdRaw",
                            name = displayName,
                            variant = if (isSlim) "slim" else "classic",
                            views = views,
                            timestamp = ts,
                            skinTextureUrl = safeSkinUrl,
                            previewHeadUrl = headUrl,
                            providerName = "Crafty.gg"
                        )
                    )
                }

                val nextCursor = if (items.size >= 8) (safePage + 1).toString() else null
                Result.success(
                    SkinStorePage(
                        items = sortItems(items.distinctBy { it.skinTextureUrl }, sort),
                        nextCursor = nextCursor,
                        activeProvider = providerLabel
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseMineSkinArray(root: JsonObject, providerLabel: String): List<SkinStoreItem> {
        val skinsArray = root.get("skins")?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()
        val parsed = mutableListOf<SkinStoreItem>()
        for (el in skinsArray) {
            val obj = el.takeIf { it.isJsonObject }?.asJsonObject ?: continue
            val uuid = obj.get("uuid")?.takeIf { it.isJsonPrimitive }?.asString
                ?: obj.get("id")?.takeIf { it.isJsonPrimitive }?.asString
                ?: continue
            if (uuid.isBlank()) continue

            val urlObj = obj.get("url")?.takeIf { it.isJsonObject }?.asJsonObject
            val rawSkinUrl = urlObj?.get("skin")?.takeIf { it.isJsonPrimitive }?.asString
                ?: obj.get("url")?.takeIf { it.isJsonPrimitive }?.asString
            val safeSkinUrl = normalizeAllowedHttpsUrl(rawSkinUrl) ?: continue

            val rawName = obj.get("name")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
            val displayName = rawName.ifBlank { "Skin ${uuid.take(6).uppercase()}" }
            val variant = obj.get("variant")?.takeIf { it.isJsonPrimitive }?.asString
                ?: obj.get("model")?.takeIf { it.isJsonPrimitive }?.asString
                ?: "classic"
            val views = SharedStoreHttp.safeLong(obj.get("views"), 0L)
            val genTs = obj.get("generator")?.takeIf { it.isJsonObject }?.asJsonObject
                ?.let { SharedStoreHttp.safeLong(it.get("timestamp"), 0L) }
                ?.takeIf { it > 0L }
            val rootTs = SharedStoreHttp.safeLong(obj.get("timestamp"), 0L)
            val finalTs = genTs ?: rootTs

            parsed.add(
                SkinStoreItem(
                    id = uuid,
                    name = displayName,
                    variant = variant,
                    views = views,
                    timestamp = finalTs,
                    skinTextureUrl = safeSkinUrl,
                    providerName = providerLabel
                )
            )
        }
        return parsed
    }

    private fun lookupAshconPlayer(username: String): SkinStoreItem? {
        return try {
            val safeUrl = normalizeAllowedHttpsUrl(ASHCON_PROFILE_ENDPOINT + URLEncoder.encode(username, "UTF-8"))
                ?: return null
            val req = Request.Builder()
                .url(safeUrl)
                .header("Accept", "application/json")
                .header("User-Agent", SharedStoreHttp.USER_AGENT)
                .get()
                .build()

            httpClient.newCall(req).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = SharedStoreHttp.readBoundedString(response).orEmpty()
                if (body.isBlank()) return null
                val json = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject ?: return null
                val uuid = json.get("uuid")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                val realName = json.get("username")?.takeIf { it.isJsonPrimitive }?.asString ?: username
                val skinObj = json.get("textures")?.takeIf { it.isJsonObject }?.asJsonObject
                    ?.get("skin")?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
                val safeSkinUrl = normalizeAllowedHttpsUrl(
                    skinObj.get("url")?.takeIf { it.isJsonPrimitive }?.asString
                ) ?: return null
                val isSlim = SharedStoreHttp.safeBoolean(skinObj.get("slim"), false)
                val headUrl = normalizeAllowedHttpsUrl(
                    "https://render.crafty.gg/2d/head/${URLEncoder.encode(realName, "UTF-8")}?size=64"
                )

                SkinStoreItem(
                    id = "ashcon_${uuid.ifBlank { realName.lowercase() }}",
                    name = realName,
                    variant = if (isSlim) "slim" else "classic",
                    views = 0L,
                    timestamp = System.currentTimeMillis(),
                    skinTextureUrl = safeSkinUrl,
                    previewHeadUrl = headUrl,
                    isPlayerLookup = true,
                    providerName = "Mojang"
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun lookupLabyPlayer(username: String): SkinStoreItem? {
        return try {
            val safeUrl = normalizeAllowedHttpsUrl(LABY_USER_ENDPOINT + URLEncoder.encode(username, "UTF-8"))
                ?: return null
            val req = Request.Builder()
                .url(safeUrl)
                .header("Accept", "application/json")
                .header("User-Agent", SharedStoreHttp.USER_AGENT)
                .get()
                .build()

            httpClient.newCall(req).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = SharedStoreHttp.readBoundedString(response).orEmpty()
                if (body.isBlank()) return null
                val json = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject ?: return null
                val uuid = json.get("uuid")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                val realName = json.get("username")?.takeIf { it.isJsonPrimitive }?.asString ?: username
                val texturesObj = json.get("textures")?.takeIf { it.isJsonObject }?.asJsonObject
                val skinArr = texturesObj?.get("SKIN")?.takeIf { it.isJsonArray }?.asJsonArray
                val activeSkin = skinArr?.firstOrNull {
                    it.isJsonObject && SharedStoreHttp.safeBoolean(it.asJsonObject.get("active"), false)
                }?.asJsonObject ?: skinArr?.firstOrNull()?.takeIf { it.isJsonObject }?.asJsonObject
                val hash = activeSkin?.get("image_hash")?.takeIf { it.isJsonPrimitive }?.asString
                val directUrl = activeSkin?.get("url")?.takeIf { it.isJsonPrimitive }?.asString
                    ?: if (!hash.isNullOrBlank()) "https://laby.net/api/v3/render/skin/$hash.png" else null
                val safeSkinUrl = normalizeAllowedHttpsUrl(directUrl) ?: return null
                val isSlim = SharedStoreHttp.safeBoolean(activeSkin?.get("slim_skin"), false)

                SkinStoreItem(
                    id = "laby_${uuid.ifBlank { realName.lowercase() }}",
                    name = realName,
                    variant = if (isSlim) "slim" else "classic",
                    views = 0L,
                    timestamp = System.currentTimeMillis(),
                    skinTextureUrl = safeSkinUrl,
                    isPlayerLookup = true,
                    providerName = "Laby.net"
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun lookupMcApiPlayer(username: String): SkinStoreItem? {
        return try {
            val safeUrl = normalizeAllowedHttpsUrl(MC_API_PROFILE_ENDPOINT + URLEncoder.encode(username, "UTF-8"))
                ?: return null
            val req = Request.Builder()
                .url(safeUrl)
                .header("Accept", "application/json")
                .header("User-Agent", SharedStoreHttp.USER_AGENT)
                .get()
                .build()

            httpClient.newCall(req).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = SharedStoreHttp.readBoundedString(response).orEmpty()
                if (body.isBlank()) return null
                val json = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject ?: return null
                val uuid = json.get("id")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                val realName = json.get("name")?.takeIf { it.isJsonPrimitive }?.asString ?: username
                val skinObj = json.get("textures")?.takeIf { it.isJsonObject }?.asJsonObject
                    ?.get("skin")?.takeIf { it.isJsonObject }?.asJsonObject
                val rawUrl = skinObj?.get("url")?.takeIf { it.isJsonPrimitive }?.asString
                    ?: "https://mineskin.eu/skin/${URLEncoder.encode(realName, "UTF-8")}"
                val safeSkinUrl = normalizeAllowedHttpsUrl(rawUrl) ?: return null
                val modelStr = skinObj?.get("model")?.takeIf { it.isJsonPrimitive }?.asString ?: "classic"

                SkinStoreItem(
                    id = "mcapi_${uuid.ifBlank { realName.lowercase() }}",
                    name = realName,
                    variant = if (modelStr.equals("slim", ignoreCase = true)) "slim" else "classic",
                    views = 0L,
                    timestamp = System.currentTimeMillis(),
                    skinTextureUrl = safeSkinUrl,
                    isPlayerLookup = true,
                    providerName = "MC-API"
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun lookupElyByPlayer(username: String): SkinStoreItem? {
        val encoded = URLEncoder.encode(username, "UTF-8")
        val safeUrl = normalizeAllowedHttpsUrl("$ELYBY_SKIN_ENDPOINT$encoded.png") ?: return null
        if (!SharedStoreHttp.probeImageUrl(safeUrl)) return null
        return SkinStoreItem(
            id = "elyby_${username.lowercase()}",
            name = username,
            variant = "classic",
            views = 0L,
            timestamp = System.currentTimeMillis(),
            skinTextureUrl = safeUrl,
            isPlayerLookup = true,
            providerName = "Ely.by"
        )
    }

    /**
     * Direct 2-step Official Mojang profile resolution (api.mojang.com -> sessionserver.mojang.com)
     * so official Java player skins work even when third-party wrappers are down or rate-limited.
     */
    private fun lookupMojangOfficialPlayer(username: String): SkinStoreItem? {
        return try {
            val encoded = URLEncoder.encode(username, "UTF-8")
            val uuidUrl = normalizeAllowedHttpsUrl("$MOJANG_PROFILE_ENDPOINT$encoded") ?: return null
            val uuidReq = Request.Builder()
                .url(uuidUrl)
                .header("Accept", "application/json")
                .header("User-Agent", SharedStoreHttp.USER_AGENT)
                .get()
                .build()
            val (uuid, realName) = httpClient.newCall(uuidReq).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = SharedStoreHttp.readBoundedString(resp).orEmpty()
                if (body.isBlank()) return null
                val obj = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject ?: return null
                val id = SharedStoreHttp.safeString(obj.get("id")) ?: return null
                val name = SharedStoreHttp.safeString(obj.get("name")) ?: username
                id to name
            }

            val profileUrl = normalizeAllowedHttpsUrl("$MOJANG_SESSION_ENDPOINT${URLEncoder.encode(uuid, "UTF-8")}")
                ?: return null
            val profReq = Request.Builder()
                .url(profileUrl)
                .header("Accept", "application/json")
                .header("User-Agent", SharedStoreHttp.USER_AGENT)
                .get()
                .build()
            httpClient.newCall(profReq).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = SharedStoreHttp.readBoundedString(resp).orEmpty()
                if (body.isBlank()) return null
                val obj = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject ?: return null
                val props = obj.get("properties")?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
                val texProp = props.firstOrNull {
                    it.isJsonObject && SharedStoreHttp.safeString(it.asJsonObject.get("name")) == "textures"
                }?.asJsonObject ?: return null
                val b64 = SharedStoreHttp.safeString(texProp.get("value")) ?: return null
                val decodedJson = String(Base64.decode(b64, Base64.DEFAULT), Charsets.UTF_8)
                val texRoot = JsonParser.parseString(decodedJson).takeIf { it.isJsonObject }?.asJsonObject ?: return null
                val skinObj = texRoot.get("textures")?.takeIf { it.isJsonObject }?.asJsonObject
                    ?.get("SKIN")?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
                val safeSkinUrl = normalizeAllowedHttpsUrl(SharedStoreHttp.safeString(skinObj.get("url")))
                    ?: return null
                val model = skinObj.get("metadata")?.takeIf { it.isJsonObject }?.asJsonObject
                    ?.let { SharedStoreHttp.safeString(it.get("model")) }
                val isSlim = model.equals("slim", ignoreCase = true)
                SkinStoreItem(
                    id = "mojang_$uuid",
                    name = realName,
                    variant = if (isSlim) "slim" else "classic",
                    views = 0L,
                    timestamp = System.currentTimeMillis(),
                    skinTextureUrl = safeSkinUrl,
                    previewHeadUrl = normalizeAllowedHttpsUrl("$MCHEADS_AVATAR_ENDPOINT${URLEncoder.encode(realName, "UTF-8")}/64"),
                    isPlayerLookup = true,
                    providerName = "Mojang Official"
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Connects to SkinMC's render endpoints (skinmc.net / skinmc.me ecosystem) while strictly
     * verifying PNG/image responses so Cloudflare/HTML pages are never mistaken for textures.
     */
    private fun lookupSkinMcPlayer(username: String): SkinStoreItem? {
        val encoded = URLEncoder.encode(username, "UTF-8")
        val candidates = listOf(
            "$SKINMC_RENDER_SKIN_ENDPOINT$encoded" to "$SKINMC_RENDER_PROFILE_ENDPOINT$encoded/head/64",
            "$SKINMC_RENDER_SKIN_ENDPOINT$encoded/skin" to "$SKINMC_RENDER_SKIN_ENDPOINT$encoded/head/64"
        )
        for ((skinCandidate, headCandidate) in candidates) {
            val safeSkinUrl = normalizeAllowedHttpsUrl(skinCandidate) ?: continue
            if (SharedStoreHttp.probeImageUrl(safeSkinUrl)) {
                return SkinStoreItem(
                    id = "skinmc_${username.lowercase()}",
                    name = username,
                    variant = "classic",
                    views = 0L,
                    timestamp = System.currentTimeMillis(),
                    skinTextureUrl = safeSkinUrl,
                    previewHeadUrl = normalizeAllowedHttpsUrl(headCandidate),
                    isPlayerLookup = true,
                    providerName = "SkinMC.me"
                )
            }
        }
        return null
    }

    private fun lookupMcHeadsPlayer(username: String): SkinStoreItem? {
        val encoded = URLEncoder.encode(username, "UTF-8")
        val safeUrl = normalizeAllowedHttpsUrl("$MCHEADS_SKIN_ENDPOINT$encoded") ?: return null
        val headUrl = normalizeAllowedHttpsUrl("$MCHEADS_AVATAR_ENDPOINT$encoded/64")
        if (!SharedStoreHttp.probeImageUrl(safeUrl)) return null
        return SkinStoreItem(
            id = "mcheads_${username.lowercase()}",
            name = username,
            variant = "classic",
            views = 0L,
            timestamp = System.currentTimeMillis(),
            skinTextureUrl = safeUrl,
            previewHeadUrl = headUrl,
            isPlayerLookup = true,
            providerName = "MC-Heads"
        )
    }

    private fun lookupMineSkinEuPlayer(username: String): SkinStoreItem? {
        val encoded = URLEncoder.encode(username, "UTF-8")
        val safeUrl = normalizeAllowedHttpsUrl("$MINESKIN_EU_SKIN_ENDPOINT$encoded") ?: return null
        val headUrl = normalizeAllowedHttpsUrl("https://mineskin.eu/helm/$encoded/64.png")
        if (!SharedStoreHttp.probeImageUrl(safeUrl)) return null
        return SkinStoreItem(
            id = "mineskin_eu_${username.lowercase()}",
            name = username,
            variant = "classic",
            views = 0L,
            timestamp = System.currentTimeMillis(),
            skinTextureUrl = safeUrl,
            previewHeadUrl = headUrl,
            isPlayerLookup = true,
            providerName = "MineSkin.eu"
        )
    }

    private fun lookupMinotarPlayer(username: String): SkinStoreItem? {
        val encoded = URLEncoder.encode(username, "UTF-8")
        val safeUrl = normalizeAllowedHttpsUrl("$MINOTAR_SKIN_ENDPOINT$encoded") ?: return null
        val headUrl = normalizeAllowedHttpsUrl("https://minotar.net/helm/$encoded/64.png")
        if (!SharedStoreHttp.probeImageUrl(safeUrl)) return null
        return SkinStoreItem(
            id = "minotar_${username.lowercase()}",
            name = username,
            variant = "classic",
            views = 0L,
            timestamp = System.currentTimeMillis(),
            skinTextureUrl = safeUrl,
            previewHeadUrl = headUrl,
            isPlayerLookup = true,
            providerName = "Minotar"
        )
    }

    private fun sortItems(items: List<SkinStoreItem>, sort: SkinStoreSort): List<SkinStoreItem> =
        when (sort) {
            SkinStoreSort.TRENDING -> items.sortedWith(
                compareByDescending<SkinStoreItem> { it.views }
                    .thenByDescending { it.timestamp }
            )
            SkinStoreSort.NEWEST -> items.sortedByDescending { it.timestamp }
        }

    suspend fun loadFullSkinBitmap(item: SkinStoreItem): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = item.skinTextureUrl
        fullBitmapCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return@withContext it }

        val safeUrl = normalizeAllowedHttpsUrl(cacheKey) ?: return@withContext null
        val bytes = SharedStoreHttp.readBoundedBytes(safeUrl, MAX_THUMB_BYTES) ?: return@withContext null
        val decoded = runCatching {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull() ?: return@withContext null

        fullBitmapCache.put(cacheKey, decoded)
        if (headPreviewCache.get(cacheKey) == null) {
            runCatching {
                SkinUtils.extractHeadFromSkin(decoded, 96).asImageBitmap()
            }.getOrNull()?.let { headImg ->
                headPreviewCache.put(cacheKey, SkinHeadPreview(headImg, decoded.width, decoded.height))
            }
        }
        decoded
    }

    suspend fun loadHeadPreview(item: SkinStoreItem): SkinHeadPreview? = withContext(Dispatchers.IO) {
        val cacheKey = item.skinTextureUrl
        headPreviewCache.get(cacheKey)?.let { return@withContext it }

        val full = loadFullSkinBitmap(item) ?: return@withContext null
        headPreviewCache.get(cacheKey)?.let { return@withContext it }

        val head = runCatching {
            SkinUtils.extractHeadFromSkin(full, 96).asImageBitmap()
        }.getOrNull() ?: return@withContext null

        val preview = SkinHeadPreview(head, full.width, full.height)
        headPreviewCache.put(cacheKey, preview)
        preview
    }

    suspend fun downloadSkinToAccount(
        context: Context,
        accountId: String,
        item: SkinStoreItem
    ): Result<Pair<File, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val safeUrl = normalizeAllowedHttpsUrl(item.skinTextureUrl)
                ?: throw IllegalArgumentException("Unapproved skin URL")
            val skinsDir = SkinUtils.getSkinsDir(context)
            val targetFile = SkinUtils.getSkinFileForAccount(context, accountId)
            val canonicalBase = skinsDir.canonicalPath + File.separator
            if (!targetFile.canonicalPath.startsWith(canonicalBase)) {
                throw SecurityException("Invalid target path")
            }

            val bytes = SharedStoreHttp.readBoundedBytes(safeUrl, MAX_SKIN_BYTES)
                ?: throw IllegalStateException("Failed to download skin texture")

            if (!SharedStoreHttp.isPngHeader(bytes)) {
                throw IllegalStateException("Downloaded skin is not a valid PNG")
            }

            val tempFile = File(skinsDir, "${targetFile.name}.store.tmp")
            if (!tempFile.canonicalPath.startsWith(canonicalBase)) {
                throw SecurityException("Invalid temp path")
            }
            try {
                FileOutputStream(tempFile).use { out ->
                    out.write(bytes)
                    out.flush()
                }
                if (!HorizonSkinSync.normalizeSkinPng(tempFile, targetFile)) {
                    throw IllegalStateException("Invalid skin dimensions")
                }
                val isSlim = if (item.variant.equals("slim", ignoreCase = true)) {
                    true
                } else {
                    SkinUtils.isSlimModel(targetFile)
                }
                SkinUtils.invalidateHeadCache(accountId)
                targetFile to if (isSlim) "slim" else "classic"
            } finally {
                tempFile.delete()
            }
        }
    }

    /**
     * Fetches live skin textures & avatar/helm/bust renders simultaneously from
     * Ely.by SkinSystem, Minotar, and MC-Heads for the dedicated Skin Viewer screen.
     */
    suspend fun fetchSkinViewerBundle(
        rawUsername: String,
        avatarSize: Int = 128
    ): SkinViewerBundle = withContext(Dispatchers.IO) {
        val username = rawUsername.trim()
        val safeSize = avatarSize.coerceIn(32, 256)
        if (!username.matches(USERNAME_REGEX)) {
            return@withContext SkinViewerBundle(username = username, results = emptyList())
        }
        val encoded = URLEncoder.encode(username, "UTF-8")
        val results = coroutineScope {
            listOf(
                async { fetchElyByViewerEntry(username, encoded, safeSize) },
                async { fetchMinotarViewerEntry(username, encoded, safeSize) },
                async { fetchMcHeadsViewerEntry(username, encoded, safeSize) }
            ).awaitAll()
        }
        SkinViewerBundle(username = username, results = results)
    }

    private fun decodeValidBitmap(bytes: ByteArray?): Bitmap? {
        if (bytes == null || bytes.isEmpty()) return null
        return runCatching {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun isLikelySlimBitmap(skin: Bitmap?): Boolean {
        if (skin == null || skin.isRecycled) return false
        if (skin.width < 64 || skin.height < 64) return false
        val scale = skin.width / 64f
        val x1 = (54 * scale).toInt().coerceIn(0, skin.width - 1)
        val x2 = (55 * scale).toInt().coerceIn(0, skin.width - 1)
        val yStart = (20 * scale).toInt().coerceIn(0, skin.height - 1)
        val yEnd = (31 * scale).toInt().coerceIn(0, skin.height - 1)
        for (y in yStart..yEnd) {
            if (android.graphics.Color.alpha(skin.getPixel(x1, y)) > 16) return false
            if (android.graphics.Color.alpha(skin.getPixel(x2, y)) > 16) return false
        }
        return true
    }

    private fun fetchElyByViewerEntry(
        username: String,
        encoded: String,
        avatarSize: Int
    ): SkinAvatarProviderResult {
        var skinUrl = "$ELYBY_SKIN_ENDPOINT$encoded.png"
        var capeUrl: String? = null
        var metaSlim: Boolean? = null

        // First read optional Ely.by textures metadata for exact model + cloak URL
        runCatching {
            val metaUrl = normalizeAllowedHttpsUrl("https://skinsystem.ely.by/textures/$encoded")
                ?: return@runCatching
            val req = Request.Builder()
                .url(metaUrl)
                .header("Accept", "application/json")
                .header("User-Agent", SharedStoreHttp.USER_AGENT)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val body = SharedStoreHttp.readBoundedString(resp, 512L * 1024L).orEmpty()
                if (body.isBlank()) return@use
                val root = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject ?: return@use
                val skinObj = root.get("SKIN")?.takeIf { it.isJsonObject }?.asJsonObject
                val capeObj = root.get("CAPE")?.takeIf { it.isJsonObject }?.asJsonObject
                skinObj?.get("url")?.takeIf { it.isJsonPrimitive }?.asString?.let { raw ->
                    normalizeAllowedHttpsUrl(raw)?.let { skinUrl = it }
                }
                capeObj?.get("url")?.takeIf { it.isJsonPrimitive }?.asString?.let { raw ->
                    capeUrl = normalizeAllowedHttpsUrl(raw)
                }
                val model = skinObj?.get("metadata")?.takeIf { it.isJsonObject }?.asJsonObject
                    ?.get("model")?.takeIf { it.isJsonPrimitive }?.asString
                if (model != null) metaSlim = model.equals("slim", ignoreCase = true)
            }
        }

        val skinRes = SharedStoreHttp.readBoundedBytesWithStatus(skinUrl, MAX_SKIN_BYTES)
        val skinBmp = if (skinRes.bytes != null && SharedStoreHttp.isPngHeader(skinRes.bytes)) {
            decodeValidBitmap(skinRes.bytes)
        } else {
            null
        }
        val avatarBmp = skinBmp?.let {
            runCatching { SkinUtils.extractHeadFromSkin(it, avatarSize) }.getOrNull()
        }

        val resolvedCapeUrl = capeUrl ?: "https://skinsystem.ely.by/cloaks/$encoded.png"
        val capeBmp = if (capeUrl != null || skinBmp != null) {
            val safeCape = normalizeAllowedHttpsUrl(resolvedCapeUrl)
            safeCape?.let { url ->
                val cRes = SharedStoreHttp.readBoundedBytesWithStatus(url, MAX_THUMB_BYTES)
                if (cRes.bytes != null && SharedStoreHttp.isPngHeader(cRes.bytes)) {
                    decodeValidBitmap(cRes.bytes)
                } else {
                    null
                }
            }
        } else {
            null
        }

        val isSlim = metaSlim ?: isLikelySlimBitmap(skinBmp)
        return SkinAvatarProviderResult(
            provider = SkinRenderProvider.ELY_BY,
            username = username,
            skinUrl = skinUrl,
            avatarUrl = skinUrl,
            helmUrl = null,
            bustOrBodyUrl = null,
            skinBitmap = skinBmp,
            avatarBitmap = avatarBmp,
            helmBitmap = avatarBmp,
            bustOrBodyBitmap = null,
            capeBitmap = capeBmp,
            capeUrl = if (capeBmp != null) resolvedCapeUrl else null,
            isSlim = isSlim,
            httpCode = skinRes.httpCode,
            latencyMs = skinRes.latencyMs,
            errorMessage = if (skinBmp == null) (skinRes.error ?: "No Ely.by skin") else null
        )
    }

    private suspend fun fetchMinotarViewerEntry(
        username: String,
        encoded: String,
        avatarSize: Int
    ): SkinAvatarProviderResult = coroutineScope {
        val skinUrl = "$MINOTAR_SKIN_ENDPOINT$encoded"
        val avatarUrl = "https://minotar.net/avatar/$encoded/$avatarSize.png"
        val helmUrl = "https://minotar.net/helm/$encoded/$avatarSize.png"
        val bustUrl = "https://minotar.net/armor/bust/$encoded/$avatarSize.png"

        val skinJob = async { SharedStoreHttp.readBoundedBytesWithStatus(skinUrl, MAX_SKIN_BYTES) }
        val avatarJob = async { SharedStoreHttp.readBoundedBytesWithStatus(avatarUrl, MAX_THUMB_BYTES) }
        val helmJob = async { SharedStoreHttp.readBoundedBytesWithStatus(helmUrl, MAX_THUMB_BYTES) }
        val bustJob = async { SharedStoreHttp.readBoundedBytesWithStatus(bustUrl, MAX_THUMB_BYTES) }

        val skinRes = skinJob.await()
        val avatarRes = avatarJob.await()
        val helmRes = helmJob.await()
        val bustRes = bustJob.await()

        val skinBmp = decodeValidBitmap(skinRes.bytes)
        val avatarBmp = decodeValidBitmap(avatarRes.bytes)
        val helmBmp = decodeValidBitmap(helmRes.bytes)
        val bustBmp = decodeValidBitmap(bustRes.bytes)

        val anyOk = skinBmp != null || avatarBmp != null || helmBmp != null || bustBmp != null
        SkinAvatarProviderResult(
            provider = SkinRenderProvider.MINOTAR,
            username = username,
            skinUrl = skinUrl,
            avatarUrl = avatarUrl,
            helmUrl = helmUrl,
            bustOrBodyUrl = bustUrl,
            skinBitmap = skinBmp,
            avatarBitmap = avatarBmp,
            helmBitmap = helmBmp,
            bustOrBodyBitmap = bustBmp,
            isSlim = isLikelySlimBitmap(skinBmp),
            httpCode = if (skinRes.httpCode != 0) skinRes.httpCode else avatarRes.httpCode,
            latencyMs = skinRes.latencyMs.takeIf { it > 0L } ?: avatarRes.latencyMs,
            errorMessage = if (!anyOk) (skinRes.error ?: avatarRes.error ?: "Unavailable") else null
        )
    }

    private suspend fun fetchMcHeadsViewerEntry(
        username: String,
        encoded: String,
        avatarSize: Int
    ): SkinAvatarProviderResult = coroutineScope {
        val skinUrl = "$MCHEADS_SKIN_ENDPOINT$encoded"
        val avatarUrl = "$MCHEADS_AVATAR_ENDPOINT$encoded/$avatarSize"
        val headUrl = "https://mc-heads.net/head/$encoded/$avatarSize"
        val bodyUrl = "https://mc-heads.net/body/$encoded/$avatarSize"

        val skinJob = async { SharedStoreHttp.readBoundedBytesWithStatus(skinUrl, MAX_SKIN_BYTES) }
        val avatarJob = async { SharedStoreHttp.readBoundedBytesWithStatus(avatarUrl, MAX_THUMB_BYTES) }
        val headJob = async { SharedStoreHttp.readBoundedBytesWithStatus(headUrl, MAX_THUMB_BYTES) }
        val bodyJob = async { SharedStoreHttp.readBoundedBytesWithStatus(bodyUrl, MAX_THUMB_BYTES) }

        val skinRes = skinJob.await()
        val avatarRes = avatarJob.await()
        val headRes = headJob.await()
        val bodyRes = bodyJob.await()

        val skinBmp = decodeValidBitmap(skinRes.bytes)
        val avatarBmp = decodeValidBitmap(avatarRes.bytes)
        val headBmp = decodeValidBitmap(headRes.bytes)
        val bodyBmp = decodeValidBitmap(bodyRes.bytes)

        val anyOk = skinBmp != null || avatarBmp != null || headBmp != null || bodyBmp != null
        SkinAvatarProviderResult(
            provider = SkinRenderProvider.MC_HEADS,
            username = username,
            skinUrl = skinUrl,
            avatarUrl = avatarUrl,
            helmUrl = headUrl,
            bustOrBodyUrl = bodyUrl,
            skinBitmap = skinBmp,
            avatarBitmap = avatarBmp,
            helmBitmap = headBmp,
            bustOrBodyBitmap = bodyBmp,
            isSlim = isLikelySlimBitmap(skinBmp),
            httpCode = if (skinRes.httpCode != 0) skinRes.httpCode else avatarRes.httpCode,
            latencyMs = skinRes.latencyMs.takeIf { it > 0L } ?: avatarRes.latencyMs,
            errorMessage = if (!anyOk) (skinRes.error ?: avatarRes.error ?: "Unavailable") else null
        )
    }
}

// ============================================================================
// 3. UNIFIED CAPE STORE SERVICE (MineSkin v2, Mojang, Laby, MinecraftCapes, Capes.dev, OptiFine, Ely.by)
// ============================================================================

data class CapeWebPortal(
    val id: String,
    val name: String,
    val url: String,
    val badge: String
)

data class CapeStoreItem(
    val id: String,
    val name: String,
    val source: String,
    val presetId: String? = null,
    val capeUrl: String? = null,
    val base64Png: String? = null,
    val supportLevel: String? = null,
    val previewColorHex: Long = 0xFF8B5CF6L
)

object CapeStoreService {

    private val MINESKIN_CAPES_ENDPOINT: String
        get() = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
            com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_MINESKIN_V2_CAPES
        )
    private val ASHCON_PROFILE_ENDPOINT: String
        get() = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
            com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_ASHCON_USER
        )
    private const val LABY_USER_ENDPOINT = "https://laby.net/api/v3/user/"
    private val MINECRAFTCAPES_ENDPOINT: String
        get() = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
            com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_MINECRAFTCAPES_PROFILE
        )
    private val CAPESDEV_ENDPOINT: String
        get() = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
            com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_CAPES_DEV_LOAD
        )
    private const val OPTIFINE_CAPE_CDN = "https://s.optifine.net/capes/"
    private const val ELYBY_CLOAK_ENDPOINT = "https://skinsystem.ely.by/cloaks/"
    private const val MAX_CAPE_BYTES = 2L * 1024L * 1024L

    private val ALLOWED_CAPE_HOSTS = setOf(
        "textures.minecraft.net",
        "api.mineskin.org",
        "api.ashcon.app",
        "laby.net",
        "dl.labymod.net",
        "crafatar.com",
        "s.optifine.net",
        "optifine.net",
        "api.capes.dev",
        "capes.dev",
        "api.minecraftcapes.net",
        "minecraftcapes.net",
        "cdn.minecraftcapes.net",
        "static.capes.dev",
        "skinsystem.ely.by",
        "ely.by",
        "skinmc.net",
        "skinmc.me"
    )

    val CONNECTED_CAPE_PORTALS = listOf(
        CapeWebPortal("namemc_capes", "NameMC Capes", "https://namemc.com/capes", "Global"),
        CapeWebPortal("skinmc_capes", "SkinMC Capes", "https://skinmc.net/capes", "SkinMC"),
        CapeWebPortal("laby_capes", "Laby.net", "https://laby.net/capes", "API"),
        CapeWebPortal("crafty_capes", "Crafty.gg", com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_CRAFTY_CAPES_WEB), "Catalog"),
        CapeWebPortal("capes_dev", "Capes.dev", com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_CAPES_DEV_HOME), "API"),
        CapeWebPortal("optifine_capes", "OptiFine", "https://optifine.net/capes", "Classic"),
        CapeWebPortal("minecraft_net", "Minecraft.net", "https://www.minecraft.net/en-us/profile", "Official")
    )

    val PRESET_CAPES = listOf(
        Triple("mojang_red", R.string.cape_preset_mojang_red, 0xFFB31217L),
        Triple("anniversary_15", R.string.cape_preset_anniversary_15, 0xFF15803DL),
        Triple("migrator", R.string.cape_preset_migrator, 0xFF1E3A8AL),
        Triple("cherry_blossom", R.string.cape_preset_cherry_blossom, 0xFFF472B6L),
        Triple("founders", R.string.cape_preset_founders, 0xFFD97706L),
        Triple("vanilla", R.string.cape_preset_vanilla, 0xFF6B4F3BL)
    )

    private val client = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.applyPolicy(
        SharedStoreHttp.client.newBuilder(),
        com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_MINESKIN_V2_CAPES
    ).build()

    private val bitmapCache = object : LruCache<String, Bitmap>(20) {}

    fun presetItems(context: Context): List<CapeStoreItem> = PRESET_CAPES.map { (id, labelRes, color) ->
        CapeStoreItem(
            id = "preset_$id",
            name = context.getString(labelRes),
            source = "NovaCraft",
            presetId = id,
            previewColorHex = color
        )
    }

    fun openCapeWebPortal(context: Context, portal: CapeWebPortal): Boolean {
        val uri = runCatching { Uri.parse(portal.url) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        val allowed = host in ALLOWED_CAPE_HOSTS ||
            host == "namemc.com" || host == "crafty.gg" || host == "www.minecraft.net" ||
            host in UnifiedProviderRegistry.allowedHostsFor(ProviderCategory.CAPE)
        if (!allowed) return false
        return runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    fun allConnectedPortals(): List<CapeWebPortal> {
        val dynamic = UnifiedProviderRegistry.portalsFor(ProviderCategory.CAPE)
        if (dynamic.isEmpty()) return CONNECTED_CAPE_PORTALS
        return dynamic.map { entry ->
            CapeWebPortal(
                id = entry.id,
                name = entry.name,
                url = entry.url,
                badge = entry.badge.ifBlank { entry.region.id }
            )
        }
    }

    private fun normalizeAllowedHttpsUrl(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val upgraded = SharedStoreHttp.upgradeKnownHttp(
            raw,
            listOf("textures.minecraft.net/", "skinsystem.ely.by/", "skinmc.net/", "skinmc.me/")
        )
        val parsed = upgraded.toHttpUrlOrNull() ?: return null
        if (!parsed.scheme.equals("https", ignoreCase = true)) return null
        val host = parsed.host.lowercase()
        val allowed = host in ALLOWED_CAPE_HOSTS ||
            host in UnifiedProviderRegistry.allowedHostsFor(ProviderCategory.CAPE)
        if (!allowed) return null
        return parsed.toString()
    }

    suspend fun fetchLiveCapeCatalog(): Result<List<CapeStoreItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val catalog = mutableListOf<CapeStoreItem>()

            runCatching {
                val req = Request.Builder()
                    .url(MINESKIN_CAPES_ENDPOINT)
                    .header("Accept", "application/json")
                    .header("User-Agent", SharedStoreHttp.USER_AGENT)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val body = SharedStoreHttp.readBoundedString(resp) ?: return@use
                    val root = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject
                        ?: return@use
                    val arr = root.get("capes")?.takeIf { it.isJsonArray }?.asJsonArray ?: return@use
                    for (el in arr) {
                        val obj = el.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                        val rawUrl = obj.get("url")?.takeIf { it.isJsonPrimitive }?.asString
                        val safeUrl = normalizeAllowedHttpsUrl(rawUrl) ?: continue
                        val uuid = obj.get("uuid")?.takeIf { it.isJsonPrimitive }?.asString
                            ?: obj.get("hash")?.takeIf { it.isJsonPrimitive }?.asString
                            ?: safeUrl.hashCode().toString()
                        val alias = obj.get("alias")?.takeIf { it.isJsonPrimitive }?.asString
                            ?.trim().orEmpty().ifBlank { "Official Cape" }
                        val support = obj.get("support")?.takeIf { it.isJsonPrimitive }?.asString
                            ?.trim()?.lowercase().orEmpty()
                        val color = when {
                            alias.contains("15th", true) || alias.contains("anniversary", true) -> 0xFF15803DL
                            alias.contains("migrator", true) -> 0xFF1E3A8AL
                            alias.contains("cherry", true) -> 0xFFF472B6L
                            alias.contains("founder", true) || alias.contains("minecon", true) -> 0xFFD97706L
                            alias.contains("purple", true) || alias.contains("mcc", true) -> 0xFF8B5CF6L
                            alias.contains("mojang", true) || alias.contains("menace", true) -> 0xFFB31217L
                            else -> 0xFF0EA5E9L
                        }
                        if (catalog.none { it.capeUrl.equals(safeUrl, ignoreCase = true) }) {
                            catalog.add(
                                CapeStoreItem(
                                    id = "ms_cape_$uuid",
                                    name = alias,
                                    source = if (support == "public") "MineSkin • Public" else "MineSkin Live",
                                    capeUrl = safeUrl,
                                    supportLevel = support.ifBlank { null },
                                    previewColorHex = color
                                )
                            )
                        }
                    }
                }
            }

            if (catalog.isEmpty()) {
                val featured = listOf("Notch", "jeb_", "Dinnerbone", "Dream", "Grian")
                val extra = coroutineScope {
                    featured.map { user ->
                        async { lookupPlayerCapes(user).getOrDefault(emptyList()) }
                    }.awaitAll().flatten()
                }
                for (item in extra) {
                    val key = item.capeUrl ?: item.id
                    if (catalog.none { (it.capeUrl ?: it.id).equals(key, ignoreCase = true) }) {
                        catalog.add(item)
                    }
                }
            }

            catalog
        }
    }

    suspend fun lookupPlayerCapes(username: String): Result<List<CapeStoreItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleaned = username.trim().replace(Regex("[^A-Za-z0-9_]"), "")
            if (cleaned.length < 2) return@runCatching emptyList()
            val encoded = URLEncoder.encode(cleaned, "UTF-8")

            val batches = coroutineScope {
                val mojangChainJob = async {
                    val out = mutableListOf<CapeStoreItem>()
                    var resolvedUuid: String? = null

                    runCatching {
                        val req = Request.Builder()
                            .url("$ASHCON_PROFILE_ENDPOINT$encoded")
                            .header("User-Agent", SharedStoreHttp.USER_AGENT)
                            .build()
                        client.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) return@use
                            val body = SharedStoreHttp.readBoundedString(resp) ?: return@use
                            val json = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject
                                ?: return@use
                            resolvedUuid = json.get("uuid")?.takeIf { it.isJsonPrimitive }?.asString?.trim()
                            val display = json.get("username")?.takeIf { it.isJsonPrimitive }?.asString ?: cleaned
                            val rawCapeUrl = json.get("textures")?.takeIf { it.isJsonObject }?.asJsonObject
                                ?.get("cape")?.takeIf { it.isJsonObject }?.asJsonObject
                                ?.get("url")?.takeIf { it.isJsonPrimitive }?.asString
                            val safeCape = normalizeAllowedHttpsUrl(rawCapeUrl)
                            if (safeCape != null) {
                                out.add(
                                    CapeStoreItem(
                                        id = "mojang_$display",
                                        name = "$display (Mojang)",
                                        source = "Mojang",
                                        capeUrl = safeCape,
                                        previewColorHex = 0xFF10B981L
                                    )
                                )
                            }
                        }
                    }

                    val uuid = resolvedUuid
                    if (!uuid.isNullOrBlank()) {
                        val cleanUuid = uuid.replace("-", "")
                        val labyJob = async { lookupLabyCapesByUuid(cleaned, uuid) }
                        val mcCapesJob = async { lookupMinecraftCapesByUuid(cleaned, cleanUuid) }
                        out.addAll(labyJob.await())
                        mcCapesJob.await()?.let(out::add)
                    }
                    out
                }
                val capesDevJob = async { lookupCapesDev(cleaned, encoded) }
                val optifineJob = async { probeDirectCape(cleaned, encoded, OPTIFINE_CAPE_CDN, "optifine", "OptiFine", 0xFFF59E0BL) }
                val elyByJob = async { probeDirectCape(cleaned, encoded, ELYBY_CLOAK_ENDPOINT, "elyby", "Ely.by", 0xFF22C55EL) }

                listOf(
                    mojangChainJob.await(),
                    capesDevJob.await(),
                    listOfNotNull(optifineJob.await()),
                    listOfNotNull(elyByJob.await())
                )
            }

            val found = mutableListOf<CapeStoreItem>()
            for (item in batches.flatten()) {
                val key = item.capeUrl ?: item.id
                if (found.none { (it.capeUrl ?: it.id).equals(key, ignoreCase = true) }) {
                    found.add(item)
                }
            }
            found
        }
    }

    private fun lookupLabyCapesByUuid(cleaned: String, uuid: String): List<CapeStoreItem> = runCatching {
        val out = mutableListOf<CapeStoreItem>()
        val labyReq = Request.Builder()
            .url("$LABY_USER_ENDPOINT$uuid/get-profile")
            .header("User-Agent", SharedStoreHttp.USER_AGENT)
            .build()
        client.newCall(labyReq).execute().use { labyResp ->
            if (!labyResp.isSuccessful) return@use
            val labyBody = SharedStoreHttp.readBoundedString(labyResp) ?: return@use
            val labyJson = JsonParser.parseString(labyBody).takeIf { it.isJsonObject }?.asJsonObject
                ?: return@use
            val textures = labyJson.get("textures")?.takeIf { it.isJsonObject }?.asJsonObject
            val capeArr = textures?.get("CAPE")?.takeIf { it.isJsonArray }?.asJsonArray ?: return@use
            for (capeElem in capeArr.take(4)) {
                val capeObj = capeElem.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                val labyCapeUrl = normalizeAllowedHttpsUrl(
                    capeObj.get("url")?.takeIf { it.isJsonPrimitive }?.asString
                ) ?: continue
                if (out.none { it.capeUrl.equals(labyCapeUrl, ignoreCase = true) }) {
                    out.add(
                        CapeStoreItem(
                            id = "laby_${cleaned}_${labyCapeUrl.hashCode()}",
                            name = "$cleaned (Laby.net)",
                            source = "Laby.net",
                            capeUrl = labyCapeUrl,
                            previewColorHex = 0xFF3B82F6L
                        )
                    )
                }
            }
        }
        out
    }.getOrDefault(emptyList())

    private fun lookupMinecraftCapesByUuid(cleaned: String, cleanUuid: String): CapeStoreItem? = runCatching {
        val mcCapesReq = Request.Builder()
            .url("$MINECRAFTCAPES_ENDPOINT$cleanUuid")
            .header("User-Agent", SharedStoreHttp.USER_AGENT)
            .build()
        client.newCall(mcCapesReq).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val body = SharedStoreHttp.readBoundedString(resp) ?: return@use null
            val root = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject
                ?: return@use null
            val capeField = root.get("textures")?.takeIf { it.isJsonObject }?.asJsonObject
                ?.get("cape")?.takeIf { it.isJsonPrimitive }?.asString
                ?: root.get("cape")?.takeIf { it.isJsonPrimitive }?.asString
                ?: return@use null
            if (capeField.startsWith("https://", ignoreCase = true) ||
                capeField.startsWith("http://", ignoreCase = true)
            ) {
                val safeUrl = normalizeAllowedHttpsUrl(capeField) ?: return@use null
                CapeStoreItem(
                    id = "mccapes_$cleanUuid",
                    name = "$cleaned (MinecraftCapes)",
                    source = "MinecraftCapes",
                    capeUrl = safeUrl,
                    previewColorHex = 0xFF06B6D4L
                )
            } else if (capeField.length in 64..600_000) {
                CapeStoreItem(
                    id = "mccapes_b64_$cleanUuid",
                    name = "$cleaned (MinecraftCapes)",
                    source = "MinecraftCapes",
                    base64Png = capeField,
                    previewColorHex = 0xFF06B6D4L
                )
            } else {
                null
            }
        }
    }.getOrNull()

    private fun lookupCapesDev(cleaned: String, encoded: String): List<CapeStoreItem> = runCatching {
        val out = mutableListOf<CapeStoreItem>()
        val capesDevReq = Request.Builder()
            .url("$CAPESDEV_ENDPOINT$encoded")
            .header("User-Agent", SharedStoreHttp.USER_AGENT)
            .build()
        client.newCall(capesDevReq).execute().use { resp ->
            if (!resp.isSuccessful) return@use
            val body = SharedStoreHttp.readBoundedString(resp) ?: return@use
            val obj = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject ?: return@use
            if (obj.has("capes") && obj.get("capes").isJsonArray) {
                for (el in obj.getAsJsonArray("capes")) {
                    val c = el.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                    val rawUrl = c.get("url")?.takeIf { it.isJsonPrimitive }?.asString
                        ?: c.get("imageUrl")?.takeIf { it.isJsonPrimitive }?.asString
                    val safeUrl = normalizeAllowedHttpsUrl(rawUrl) ?: continue
                    val providerName = c.get("type")?.takeIf { it.isJsonPrimitive }?.asString ?: "Capes.dev"
                    val alias = c.get("name")?.takeIf { it.isJsonPrimitive }?.asString ?: "$cleaned ($providerName)"
                    out.add(
                        CapeStoreItem(
                            id = "capesdev_${providerName}_${safeUrl.hashCode()}",
                            name = alias,
                            source = "Capes.dev",
                            capeUrl = safeUrl,
                            previewColorHex = 0xFF8B5CF6L
                        )
                    )
                }
            } else {
                for ((providerKey, value) in obj.entrySet()) {
                    val capeObj = value.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                    val exists = SharedStoreHttp.safeBoolean(capeObj.get("exists"), false)
                    if (!exists) continue
                    val rawUrl = capeObj.get("imageUrl")?.takeIf { it.isJsonPrimitive }?.asString
                        ?: capeObj.get("url")?.takeIf { it.isJsonPrimitive }?.asString
                    val safeUrl = normalizeAllowedHttpsUrl(rawUrl) ?: continue
                    val niceProvider = providerKey.replaceFirstChar { it.uppercase() }
                    out.add(
                        CapeStoreItem(
                            id = "capesdev_${providerKey}_$cleaned",
                            name = "$cleaned ($niceProvider)",
                            source = "Capes.dev",
                            capeUrl = safeUrl,
                            previewColorHex = 0xFF8B5CF6L
                        )
                    )
                }
            }
        }
        out
    }.getOrDefault(emptyList())

    private fun probeDirectCape(
        cleaned: String,
        encoded: String,
        baseEndpoint: String,
        idPrefix: String,
        sourceLabel: String,
        colorHex: Long
    ): CapeStoreItem? {
        val url = "$baseEndpoint$encoded.png"
        if (!SharedStoreHttp.probeImageUrl(url)) return null
        return CapeStoreItem(
            id = "${idPrefix}_$cleaned",
            name = "$cleaned ($sourceLabel)",
            source = sourceLabel,
            capeUrl = url,
            previewColorHex = colorHex
        )
    }

    fun extractCapeFrontPreview(bitmap: Bitmap): Bitmap? {
        if (bitmap.isRecycled || bitmap.width < 2 || bitmap.height < 2) return null
        return runCatching {
            val scale = (bitmap.width / 64).coerceAtLeast(1)
            val x = (1 * scale).coerceIn(0, bitmap.width - 1)
            val y = (1 * scale).coerceIn(0, bitmap.height - 1)
            val w = (10 * scale).coerceIn(1, bitmap.width - x)
            val h = (16 * scale).coerceIn(1, bitmap.height - y)
            if (w >= 4 && h >= 6) Bitmap.createBitmap(bitmap, x, y, w, h) else bitmap
        }.getOrNull()
    }

    private fun decodeBase64Png(raw: String): ByteArray? {
        val clean = raw.substringAfter("base64,", raw).trim()
        if (clean.isEmpty()) return null
        val bytes = runCatching { Base64.decode(clean, Base64.DEFAULT) }.getOrNull() ?: return null
        return if (bytes.size.toLong() <= MAX_CAPE_BYTES && SharedStoreHttp.isPngHeader(bytes)) bytes else null
    }

    suspend fun loadCapeBitmap(item: CapeStoreItem): Bitmap? = withContext(Dispatchers.IO) {
        bitmapCache.get(item.id)?.takeIf { !it.isRecycled }?.let { return@withContext it }
        val loaded = when {
            item.presetId != null -> SkinUtils.createPresetCape(item.presetId)
            item.base64Png != null -> {
                val bytes = decodeBase64Png(item.base64Png) ?: return@withContext null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
            item.capeUrl != null -> {
                val safeUrl = normalizeAllowedHttpsUrl(item.capeUrl) ?: return@withContext null
                val bytes = SharedStoreHttp.readBoundedBytes(safeUrl, MAX_CAPE_BYTES) ?: return@withContext null
                if (!SharedStoreHttp.isPngHeader(bytes)) return@withContext null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
            else -> null
        }
        if (loaded != null && !loaded.isRecycled) {
            bitmapCache.put(item.id, loaded)
        }
        loaded
    }

    suspend fun applyCapeToAccount(
        context: Context,
        accountId: String,
        item: CapeStoreItem
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (item.presetId != null) {
                val file = SkinUtils.applyPresetCape(context, accountId, item.presetId)
                    ?: throw IllegalStateException("Failed to generate preset cape")
                return@runCatching file
            }

            val bytes = when {
                item.base64Png != null -> decodeBase64Png(item.base64Png)
                    ?: throw IllegalStateException("Invalid base64 cape PNG")
                else -> {
                    val safeUrl = normalizeAllowedHttpsUrl(item.capeUrl)
                        ?: throw IllegalArgumentException("Unapproved cape URL")
                    SharedStoreHttp.readBoundedBytes(safeUrl, MAX_CAPE_BYTES)
                        ?: throw IllegalStateException("Failed to download cape texture")
                }
            }

            if (!SharedStoreHttp.isPngHeader(bytes)) {
                throw IllegalStateException("Downloaded cape is not a valid PNG")
            }

            val capesDir = SkinUtils.getCapesDir(context)
            val targetFile = SkinUtils.getCapeFileForAccount(context, accountId)
            val canonicalBase = capesDir.canonicalPath + File.separator
            if (!targetFile.canonicalPath.startsWith(canonicalBase)) {
                throw SecurityException("Invalid target cape path")
            }

            val tempFile = File(capesDir, "${targetFile.name}.store.tmp")
            if (!tempFile.canonicalPath.startsWith(canonicalBase)) {
                throw SecurityException("Invalid temp cape path")
            }
            try {
                FileOutputStream(tempFile).use { out ->
                    out.write(bytes)
                    out.flush()
                }
                if (!HorizonSkinSync.normalizeCapePng(tempFile, targetFile)) {
                    throw IllegalStateException("Invalid cape dimensions")
                }
                targetFile
            } finally {
                tempFile.delete()
            }
        }
    }
}

// ============================================================================
// 4. UNIFIED SERVER STORE SERVICE (CraftRank, AnyServer, 5 Live Status APIs, NBT Writer)
// ============================================================================

enum class ServerStoreProvider(val id: String) {
    GLOBAL_MCSRVSTAT("mcsrvstat"),
    VIETNAM_MCSTATUS("mcstatus")
}

enum class ServerCategory {
    ALL,
    SURVIVAL,
    MINIGAMES
}

data class ServerCatalogEntry(
    val id: String,
    val name: String,
    val address: String,
    val region: String,
    val category: ServerCategory,
    val store: ServerStoreProvider,
    val summary: String
)

data class ServerLiveStatus(
    val address: String,
    val online: Boolean,
    val playersOnline: Int = 0,
    val playersMax: Int = 0,
    val versionName: String = "",
    val motd: String = "",
    val iconBitmap: Bitmap? = null,
    val sourceApi: String = "",
    val latencyMs: Long = 0L
)

data class ServerWebPortal(
    val id: String,
    val name: String,
    val url: String,
    val badge: String
)

enum class AddServerResult {
    ADDED,
    ALREADY_EXISTS
}

object ServerStoreService {

    private val MCSRVSTAT_ENDPOINT: String
        get() = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
            com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_SRV_MCSRVSTAT_V3
        )
    private val MCSTATUS_ENDPOINT: String
        get() = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
            com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_SRV_MCSTATUS_JAVA
        )
    private val MINETOOLS_ENDPOINT: String
        get() = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
            com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_SRV_MINETOOLS_PING
        )
    private const val MCAPITR_ENDPOINT = "https://mcapi.tr/v1/status/java/"
    private val CRAFTRANK_TOP_ENDPOINT: String
        get() = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
            com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_SRV_CRAFTRANK_TOP
        )
    private val ANYSERVER_LIST_ENDPOINT: String
        get() = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
            com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_SRV_ANYSERVER_LIST
        )
    private const val MCAPIIO_STATUS_ENDPOINT = "https://mc-api.io/server/JAVA/"
    private const val MAX_JSON_BYTES = 1L * 1024L * 1024L

    private val HOST_REGEX = Regex("^[A-Za-z0-9.-]+(:[0-9]{1,5})?$")

    val GLOBAL_SERVERS = listOf(
        ServerCatalogEntry("hypixel", "Hypixel Network", "mc.hypixel.net", "GLOBAL", ServerCategory.MINIGAMES, ServerStoreProvider.GLOBAL_MCSRVSTAT, "SkyBlock, BedWars, SkyWars, Duels"),
        ServerCatalogEntry("cubecraft", "CubeCraft Games", "play.cubecraft.net", "GLOBAL", ServerCategory.MINIGAMES, ServerStoreProvider.GLOBAL_MCSRVSTAT, "EggWars, Lucky Islands, SkyWars"),
        ServerCatalogEntry("wynncraft", "Wynncraft MMORPG", "play.wynncraft.com", "GLOBAL", ServerCategory.SURVIVAL, ServerStoreProvider.GLOBAL_MCSRVSTAT, "Open-world RPG, quests, dungeons"),
        ServerCatalogEntry("mccisland", "MCC Island", "mccisland.net", "GLOBAL", ServerCategory.MINIGAMES, ServerStoreProvider.GLOBAL_MCSRVSTAT, "Official Noxcrew tournament hub"),
        ServerCatalogEntry("originrealms", "Origin Realms", "play.originrealms.com", "GLOBAL", ServerCategory.SURVIVAL, ServerStoreProvider.GLOBAL_MCSRVSTAT, "Enhanced vanilla survival adventure"),
        ServerCatalogEntry("2b2t", "2b2t", "2b2t.org", "GLOBAL", ServerCategory.SURVIVAL, ServerStoreProvider.GLOBAL_MCSRVSTAT, "Classic anarchy survival world"),
        ServerCatalogEntry("pika", "PikaNetwork", "play.pika-network.net", "GLOBAL", ServerCategory.MINIGAMES, ServerStoreProvider.GLOBAL_MCSRVSTAT, "BedWars, SkyBlock, Practice PvP"),
        ServerCatalogEntry("jartex", "JartexNetwork", "play.jartexnetwork.com", "GLOBAL", ServerCategory.MINIGAMES, ServerStoreProvider.GLOBAL_MCSRVSTAT, "Prison, Factions, BedWars")
    )

    val VIETNAM_SERVERS = listOf(
        ServerCatalogEntry("heromc", "HeroMC", "mc.heromc.net", "VN", ServerCategory.MINIGAMES, ServerStoreProvider.VIETNAM_MCSTATUS, "BedWars, SkyBlock, Sinh tồn VN"),
        ServerCatalogEntry("luckyvn", "LuckyVN", "play.luckyvn.com", "VN", ServerCategory.SURVIVAL, ServerStoreProvider.VIETNAM_MCSTATUS, "SkyBlock, BoxPvP, SMP Việt Nam"),
        ServerCatalogEntry("minevn", "MineVN", "play.minevn.net", "VN", ServerCategory.SURVIVAL, ServerStoreProvider.VIETNAM_MCSTATUS, "Cộng đồng Minecraft Việt Nam"),
        ServerCatalogEntry("minefc", "MineFC", "mc.minefc.com", "VN", ServerCategory.MINIGAMES, ServerStoreProvider.VIETNAM_MCSTATUS, "BedWars, PvP, SkyBlock VN"),
        ServerCatalogEntry("3fmc", "3FMC", "play.3fmc.com", "VN", ServerCategory.SURVIVAL, ServerStoreProvider.VIETNAM_MCSTATUS, "Sinh tồn, SkyBlock cộng đồng"),
        ServerCatalogEntry("aemine", "AEMine VN", "mc.aemine.vn", "VN", ServerCategory.SURVIVAL, ServerStoreProvider.VIETNAM_MCSTATUS, "SMP, Economy, Clan Wars"),
        ServerCatalogEntry("hanzumc", "HanzuMC", "hanzumc.com", "VN", ServerCategory.SURVIVAL, ServerStoreProvider.VIETNAM_MCSTATUS, "Sinh tồn, SkyBlock, RPG Việt Nam"),
        ServerCatalogEntry("hypervn", "HyperVN", "play.hypervn.net", "VN", ServerCategory.MINIGAMES, ServerStoreProvider.VIETNAM_MCSTATUS, "BedWars, PvP, SkyBlock VN"),
        ServerCatalogEntry("langbangvn", "LangBangVN", "langbangvn.net", "VN", ServerCategory.SURVIVAL, ServerStoreProvider.VIETNAM_MCSTATUS, "Survival, SMP cộng đồng VN"),
        ServerCatalogEntry("cherrymc", "CherryMC Asia", "cherrymc.asia", "VN", ServerCategory.SURVIVAL, ServerStoreProvider.VIETNAM_MCSTATUS, "Cozy Survival, Cross-play SEA/VN")
    )

    val CONNECTED_SERVER_PORTALS = listOf(
        ServerWebPortal("namemc_srv", "NameMC", "https://namemc.com/minecraft-servers", "Global"),
        ServerWebPortal("minecraft_mp", "Minecraft-MP", "https://minecraft-mp.com", "Store 1"),
        ServerWebPortal("topmc", "TopMCServers", "https://topminecraftservers.org", "Store 2"),
        ServerWebPortal("mcservers_org", "MCServers.org", "https://minecraftservers.org", "Global"),
        ServerWebPortal("tracky", "TrackyServer", "https://www.trackyserver.com", "Live"),
        ServerWebPortal("vn_mc", "MinecraftVN", "https://minecraft-mp.com/country/vietnam/", "VN")
    )

    private val client = com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.applyPolicy(
        SharedStoreHttp.client.newBuilder(),
        com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_SRV_MCSRVSTAT_V3
    ).build()

    fun allConnectedPortals(): List<ServerWebPortal> {
        val dynamic = UnifiedProviderRegistry.portalsFor(ProviderCategory.SERVER)
        if (dynamic.isEmpty()) return CONNECTED_SERVER_PORTALS
        return dynamic.map { entry ->
            ServerWebPortal(
                id = entry.id,
                name = entry.name,
                url = entry.url,
                badge = entry.badge.ifBlank { entry.region.id }
            )
        }
    }

    fun isValidServerAddress(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.length in 3..128 && HOST_REGEX.matches(trimmed)
    }

    fun openServerPortal(context: Context, portal: ServerWebPortal): Boolean {
        val uri = runCatching { Uri.parse(portal.url) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrBlank()) return false
        return runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    suspend fun fetchLiveStatus(
        address: String,
        preferredStore: ServerStoreProvider
    ): ServerLiveStatus = withContext(Dispatchers.IO) {
        val cleaned = address.trim()
        if (!isValidServerAddress(cleaned)) {
            return@withContext ServerLiveStatus(address = cleaned, online = false, sourceApi = preferredStore.id)
        }

        val primary = when (preferredStore) {
            ServerStoreProvider.GLOBAL_MCSRVSTAT -> queryMcSrvStat(cleaned)
            ServerStoreProvider.VIETNAM_MCSTATUS -> queryMcStatusIo(cleaned)
        }
        if (primary != null) return@withContext primary

        val fallback = when (preferredStore) {
            ServerStoreProvider.GLOBAL_MCSRVSTAT -> queryMcStatusIo(cleaned)
            ServerStoreProvider.VIETNAM_MCSTATUS -> queryMcSrvStat(cleaned)
        }
        if (fallback != null) return@withContext fallback

        queryMinetools(cleaned)?.let { return@withContext it }
        queryMcApiTr(cleaned)?.let { return@withContext it }
        queryMcApiIo(cleaned)?.let { return@withContext it }

        val customApis = UnifiedProviderRegistry.apisFor(ProviderCategory.SERVER)
            .filter { !it.builtIn && it.kind == ProviderKind.API && it.url.contains("{address}") }
        for (api in customApis) {
            queryCustomApiTemplate(api, cleaned)?.let { return@withContext it }
        }

        ServerLiveStatus(address = cleaned, online = false, sourceApi = preferredStore.id)
    }

    suspend fun fetchLiveTopServers(): Result<List<ServerCatalogEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val (craftRankList, anyServerList) = coroutineScope {
                val crJob = async { runCatching { fetchFromCraftRank() }.getOrDefault(emptyList()) }
                val asJob = async { runCatching { fetchFromAnyServer() }.getOrDefault(emptyList()) }
                crJob.await() to asJob.await()
            }
            val merged = (craftRankList + anyServerList).distinctBy { it.address.lowercase() }
            if (merged.isEmpty()) {
                throw IllegalStateException("No live discovery servers returned")
            }
            merged.take(24)
        }
    }

    private fun fetchFromCraftRank(): List<ServerCatalogEntry> {
        val req = Request.Builder()
            .url(CRAFTRANK_TOP_ENDPOINT)
            .header("Accept", "application/json")
            .header("User-Agent", SharedStoreHttp.USER_AGENT)
            .get()
            .build()
        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use emptyList()
            val body = SharedStoreHttp.readBoundedString(resp, MAX_JSON_BYTES) ?: return@use emptyList()
            val parsedRoot = JsonParser.parseString(body)
            val array = when {
                parsedRoot.isJsonArray -> parsedRoot.asJsonArray
                parsedRoot.isJsonObject -> {
                    val obj = parsedRoot.asJsonObject
                    obj.get("servers")?.takeIf { it.isJsonArray }?.asJsonArray
                        ?: obj.get("data")?.takeIf { it.isJsonArray }?.asJsonArray
                        ?: return@use emptyList()
                }
                else -> return@use emptyList()
            }

            val out = mutableListOf<ServerCatalogEntry>()
            for (el in array) {
                val obj = el.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                val address = obj.get("address")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                if (!isValidServerAddress(address)) continue
                val name = obj.get("name")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                    .ifBlank { address }
                    .take(48)
                val idRaw = obj.get("id")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                val safeId = "cr_${(idRaw.ifBlank { address }).lowercase().replace(Regex("[^a-z0-9_-]"), "_")}"
                val version = extractVersionString(obj.get("version"))
                val rank = SharedStoreHttp.safeInt(obj.get("rank"))
                val votes = SharedStoreHttp.safeInt(obj.get("votes"))
                val parts = buildList {
                    if (rank > 0) add("Rank #$rank")
                    if (version.isNotBlank()) add(version.take(18))
                    if (votes > 0) add("$votes votes")
                    add("CraftRank Live")
                }
                out.add(
                    ServerCatalogEntry(
                        id = safeId,
                        name = name,
                        address = address,
                        region = "LIVE",
                        category = inferServerCategory(name, address),
                        store = ServerStoreProvider.GLOBAL_MCSRVSTAT,
                        summary = parts.joinToString(" • ")
                    )
                )
                if (out.size >= 16) break
            }
            out
        }
    }

    private fun fetchFromAnyServer(): List<ServerCatalogEntry> {
        val req = Request.Builder()
            .url(ANYSERVER_LIST_ENDPOINT)
            .header("Accept", "application/json")
            .header("User-Agent", SharedStoreHttp.USER_AGENT)
            .get()
            .build()
        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use emptyList()
            val body = SharedStoreHttp.readBoundedString(resp, MAX_JSON_BYTES) ?: return@use emptyList()
            val parsedRoot = JsonParser.parseString(body)
            val array = when {
                parsedRoot.isJsonArray -> parsedRoot.asJsonArray
                parsedRoot.isJsonObject -> {
                    val obj = parsedRoot.asJsonObject
                    obj.get("servers")?.takeIf { it.isJsonArray }?.asJsonArray
                        ?: obj.get("data")?.takeIf { it.isJsonArray }?.asJsonArray
                        ?: obj.get("items")?.takeIf { it.isJsonArray }?.asJsonArray
                        ?: return@use emptyList()
                }
                else -> return@use emptyList()
            }

            val out = mutableListOf<ServerCatalogEntry>()
            for (el in array) {
                val obj = el.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                val address = obj.get("address")?.takeIf { it.isJsonPrimitive }?.asString?.trim()
                    ?: obj.get("ip")?.takeIf { it.isJsonPrimitive }?.asString?.trim()
                    ?: obj.get("host")?.takeIf { it.isJsonPrimitive }?.asString?.trim()
                    ?: continue
                if (!isValidServerAddress(address)) continue
                val name = obj.get("name")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                    .ifBlank { address }
                    .take(48)
                val idRaw = obj.get("id")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                val safeId = "as_${(idRaw.ifBlank { address }).lowercase().replace(Regex("[^a-z0-9_-]"), "_")}"
                val version = extractVersionString(obj.get("version"))
                val votes = SharedStoreHttp.safeInt(obj.get("votes"))
                val parts = buildList {
                    if (version.isNotBlank()) add(version.take(18))
                    if (votes > 0) add("$votes votes")
                    add("AnyServer Live")
                }
                out.add(
                    ServerCatalogEntry(
                        id = safeId,
                        name = name,
                        address = address,
                        region = "LIVE",
                        category = inferServerCategory(name, address),
                        store = ServerStoreProvider.GLOBAL_MCSRVSTAT,
                        summary = parts.joinToString(" • ")
                    )
                )
                if (out.size >= 16) break
            }
            out
        }
    }

    private fun inferServerCategory(name: String, address: String): ServerCategory {
        val lower = "$name $address".lowercase()
        return if (
            lower.contains("bedwars") || lower.contains("skywars") ||
            lower.contains("pvp") || lower.contains("mini") ||
            lower.contains("hypixel") || lower.contains("cube") ||
            lower.contains("duel") || lower.contains("arcade") ||
            lower.contains("prison") || lower.contains("pika")
        ) {
            ServerCategory.MINIGAMES
        } else {
            ServerCategory.SURVIVAL
        }
    }

    private fun extractVersionString(element: JsonElement?): String {
        if (element == null || element.isJsonNull) return ""
        return when {
            element.isJsonPrimitive -> element.asString.trim()
            element.isJsonObject -> {
                val obj = element.asJsonObject
                obj.get("name_clean")?.takeIf { it.isJsonPrimitive }?.asString?.trim()
                    ?: obj.get("name")?.takeIf { it.isJsonPrimitive }?.asString?.trim()
                    ?: ""
            }
            else -> ""
        }
    }

    private fun stripFormatting(raw: String): String =
        raw.replace(Regex("§[0-9a-fk-orA-FK-OR]"), "")
            .replace("\n", " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun queryMcSrvStat(address: String): ServerLiveStatus? = runCatching {
        val encoded = URLEncoder.encode(address, "UTF-8")
        val req = Request.Builder()
            .url("$MCSRVSTAT_ENDPOINT$encoded")
            .header("User-Agent", SharedStoreHttp.USER_AGENT)
            .build()
        val startMs = System.currentTimeMillis()
        client.newCall(req).execute().use { resp ->
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            if (!resp.isSuccessful) return@use null
            val body = SharedStoreHttp.readBoundedString(resp, MAX_JSON_BYTES) ?: return@use null
            val root = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject ?: return@use null
            val online = SharedStoreHttp.safeBoolean(root.get("online"))
            val players = root.get("players")?.takeIf { it.isJsonObject }?.asJsonObject
            val playersOnline = SharedStoreHttp.safeInt(players?.get("online"))
            val playersMax = SharedStoreHttp.safeInt(players?.get("max"))
            val version = extractVersionString(root.get("version"))
            val motdClean = root.get("motd")?.takeIf { it.isJsonObject }?.asJsonObject
                ?.get("clean")
                ?.let { cleanEl ->
                    when {
                        cleanEl.isJsonArray -> cleanEl.asJsonArray
                            .mapNotNull { it.takeIf { p -> p.isJsonPrimitive }?.asString?.trim() }
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                        cleanEl.isJsonPrimitive -> cleanEl.asString
                        else -> ""
                    }
                }
                ?.let(::stripFormatting)
                .orEmpty()
            val icon = decodeDataUriBitmap(root.get("icon")?.takeIf { it.isJsonPrimitive }?.asString)
            ServerLiveStatus(address, online, playersOnline, playersMax, version, motdClean, icon, "mcsrvstat.us", elapsed)
        }
    }.getOrNull()

    private fun queryMcStatusIo(address: String): ServerLiveStatus? = runCatching {
        val encoded = URLEncoder.encode(address, "UTF-8")
        val req = Request.Builder()
            .url("$MCSTATUS_ENDPOINT$encoded")
            .header("User-Agent", SharedStoreHttp.USER_AGENT)
            .build()
        val startMs = System.currentTimeMillis()
        client.newCall(req).execute().use { resp ->
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            if (!resp.isSuccessful) return@use null
            val body = SharedStoreHttp.readBoundedString(resp, MAX_JSON_BYTES) ?: return@use null
            val root = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject ?: return@use null
            val online = SharedStoreHttp.safeBoolean(root.get("online"))
            val players = root.get("players")?.takeIf { it.isJsonObject }?.asJsonObject
            val playersOnline = SharedStoreHttp.safeInt(players?.get("online"))
            val playersMax = SharedStoreHttp.safeInt(players?.get("max"))
            val version = extractVersionString(root.get("version"))
            val motd = root.get("motd")?.takeIf { it.isJsonObject }?.asJsonObject
                ?.get("clean")?.takeIf { it.isJsonPrimitive }?.asString?.let(::stripFormatting).orEmpty()
            val icon = decodeDataUriBitmap(root.get("icon")?.takeIf { it.isJsonPrimitive }?.asString)
            ServerLiveStatus(address, online, playersOnline, playersMax, version, motd, icon, "mcstatus.io", elapsed)
        }
    }.getOrNull()

    private fun queryMinetools(address: String): ServerLiveStatus? = runCatching {
        val encoded = URLEncoder.encode(address, "UTF-8")
        val req = Request.Builder()
            .url("$MINETOOLS_ENDPOINT$encoded")
            .header("User-Agent", SharedStoreHttp.USER_AGENT)
            .build()
        val startMs = System.currentTimeMillis()
        client.newCall(req).execute().use { resp ->
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            if (!resp.isSuccessful) return@use null
            val body = SharedStoreHttp.readBoundedString(resp, MAX_JSON_BYTES) ?: return@use null
            val root = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject ?: return@use null
            if (root.has("error") && !root.get("error").isJsonNull) return@use null
            val players = root.get("players")?.takeIf { it.isJsonObject }?.asJsonObject ?: return@use null
            val playersOnline = SharedStoreHttp.safeInt(players.get("online"))
            val playersMax = SharedStoreHttp.safeInt(players.get("max"))
            val version = extractVersionString(root.get("version"))
            val desc = root.get("description")?.let { d ->
                when {
                    d.isJsonPrimitive -> d.asString
                    d.isJsonObject -> d.asJsonObject.get("text")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                    else -> ""
                }
            }?.let(::stripFormatting).orEmpty()
            val reportedLatency = SharedStoreHttp.safeLong(root.get("latency"), elapsed)
                .takeIf { it in 1L..9999L } ?: elapsed
            val icon = decodeDataUriBitmap(root.get("favicon")?.takeIf { it.isJsonPrimitive }?.asString)
            ServerLiveStatus(address, true, playersOnline, playersMax, version, desc, icon, "minetools.eu", reportedLatency)
        }
    }.getOrNull()

    private fun queryMcApiTr(address: String): ServerLiveStatus? = runCatching {
        val encoded = URLEncoder.encode(address, "UTF-8")
        val req = Request.Builder()
            .url("$MCAPITR_ENDPOINT$encoded")
            .header("User-Agent", SharedStoreHttp.USER_AGENT)
            .build()
        val startMs = System.currentTimeMillis()
        client.newCall(req).execute().use { resp ->
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            if (!resp.isSuccessful) return@use null
            val body = SharedStoreHttp.readBoundedString(resp, MAX_JSON_BYTES) ?: return@use null
            val root = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject ?: return@use null
            val online = SharedStoreHttp.safeBoolean(root.get("online"))
            val players = root.get("players")?.takeIf { it.isJsonObject }?.asJsonObject
            val playersOnline = SharedStoreHttp.safeInt(players?.get("online"))
            val playersMax = SharedStoreHttp.safeInt(players?.get("max"))
            val version = extractVersionString(root.get("version"))
            val motd = root.get("motd")?.let { m ->
                when {
                    m.isJsonPrimitive -> m.asString
                    m.isJsonObject -> m.asJsonObject.get("clean")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                    else -> ""
                }
            }?.let(::stripFormatting).orEmpty()
            val icon = decodeDataUriBitmap(root.get("icon")?.takeIf { it.isJsonPrimitive }?.asString)
            ServerLiveStatus(address, online, playersOnline, playersMax, version, motd, icon, "mcapi.tr", elapsed)
        }
    }.getOrNull()

    private fun queryMcApiIo(address: String): ServerLiveStatus? = runCatching {
        val encoded = URLEncoder.encode(address, "UTF-8")
        val req = Request.Builder()
            .url("$MCAPIIO_STATUS_ENDPOINT$encoded")
            .header("User-Agent", SharedStoreHttp.USER_AGENT)
            .build()
        val startMs = System.currentTimeMillis()
        client.newCall(req).execute().use { resp ->
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            if (!resp.isSuccessful) return@use null
            val body = SharedStoreHttp.readBoundedString(resp, MAX_JSON_BYTES) ?: return@use null
            val root = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject ?: return@use null
            val onlineEl = root.get("online")?.takeIf { it.isJsonPrimitive } ?: return@use null
            val online = SharedStoreHttp.safeBoolean(onlineEl)
            val players = root.get("players")?.takeIf { it.isJsonObject }?.asJsonObject
            val playersOnline = SharedStoreHttp.safeInt(players?.get("online"))
            val playersMax = SharedStoreHttp.safeInt(players?.get("max"))
            val version = extractVersionString(root.get("version"))
            val motd = root.get("motd")?.let { m ->
                when {
                    m.isJsonPrimitive -> m.asString
                    m.isJsonObject -> m.asJsonObject.get("clean")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                    else -> ""
                }
            }?.let(::stripFormatting).orEmpty()
            val icon = decodeDataUriBitmap(root.get("favicon")?.takeIf { it.isJsonPrimitive }?.asString)
            ServerLiveStatus(address, online, playersOnline, playersMax, version, motd, icon, "mc-api.io", elapsed)
        }
    }.getOrNull()

    private fun queryCustomApiTemplate(entry: UnifiedProviderEntry, address: String): ServerLiveStatus? = runCatching {
        val encoded = URLEncoder.encode(address, "UTF-8")
        val target = entry.url.replace("{address}", encoded)
        val safe = UnifiedProviderRegistry.normalizeSafeHttpsUrl(target) ?: return@runCatching null
        val req = Request.Builder()
            .url(safe)
            .header("User-Agent", SharedStoreHttp.USER_AGENT)
            .build()
        val startMs = System.currentTimeMillis()
        client.newCall(req).execute().use { resp ->
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            if (!resp.isSuccessful) return@use null
            val body = SharedStoreHttp.readBoundedString(resp, MAX_JSON_BYTES) ?: return@use null
            val root = JsonParser.parseString(body).takeIf { it.isJsonObject }?.asJsonObject ?: return@use null
            val onlineEl = root.get("online")?.takeIf { it.isJsonPrimitive } ?: return@use null
            val online = SharedStoreHttp.safeBoolean(onlineEl)
            val players = root.get("players")?.takeIf { it.isJsonObject }?.asJsonObject
            val playersOnline = SharedStoreHttp.safeInt(players?.get("online"))
            val playersMax = SharedStoreHttp.safeInt(players?.get("max"))
            val version = extractVersionString(root.get("version"))
            ServerLiveStatus(address, online, playersOnline, playersMax, version, sourceApi = entry.name, latencyMs = elapsed)
        }
    }.getOrNull()

    private fun decodeDataUriBitmap(dataUri: String?): Bitmap? {
        if (dataUri.isNullOrBlank()) return null
        val commaIdx = dataUri.indexOf(',')
        val b64 = if (commaIdx >= 0) dataUri.substring(commaIdx + 1) else dataUri
        return runCatching {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    // --- Real Minecraft servers.dat (uncompressed NBT) reader & atomic writer ---

    private data class SavedServerEntry(
        val name: String,
        val ip: String,
        val hideAddress: Byte = 0
    )

    suspend fun getSavedServerAddresses(context: Context, instance: Instance): Set<String> = withContext(Dispatchers.IO) {
        val file = File(InstanceManager.getInstanceGameDir(context, instance), "servers.dat")
        readServersDat(file).map { it.ip.lowercase() }.toSet()
    }

    suspend fun addServerToInstance(
        context: Context,
        instance: Instance,
        name: String,
        address: String
    ): Result<AddServerResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanAddress = address.trim()
            if (!isValidServerAddress(cleanAddress)) {
                throw IllegalArgumentException("Invalid server address")
            }
            val cleanName = name.trim().ifBlank { cleanAddress }.take(64)
            val instDir = InstanceManager.getInstanceGameDir(context, instance)
            if (!instDir.exists()) instDir.mkdirs()
            val file = File(instDir, "servers.dat")
            val existing = readServersDat(file).toMutableList()
            if (existing.any { it.ip.equals(cleanAddress, ignoreCase = true) }) {
                return@runCatching AddServerResult.ALREADY_EXISTS
            }
            existing.add(SavedServerEntry(name = cleanName, ip = cleanAddress, hideAddress = 0))
            writeServersDatAtomic(file, existing)
            AddServerResult.ADDED
        }
    }

    private fun readServersDat(file: File): List<SavedServerEntry> {
        if (!file.exists() || !file.isFile || file.length() > 4L * 1024L * 1024L) return emptyList()
        return runCatching {
            DataInputStream(FileInputStream(file)).use { input ->
                val rootType = input.readUnsignedByte()
                if (rootType != 10) return@use emptyList()
                input.readUTF()
                var servers = emptyList<SavedServerEntry>()
                while (true) {
                    val tagType = input.readUnsignedByte()
                    if (tagType == 0) break
                    val tagName = input.readUTF()
                    if (tagType == 9 && tagName == "servers") {
                        val listElemType = input.readUnsignedByte()
                        val listSize = input.readInt().coerceIn(0, 512)
                        if (listElemType == 10) {
                            val parsed = ArrayList<SavedServerEntry>(listSize)
                            repeat(listSize) {
                                parsed.add(readServerCompound(input))
                            }
                            servers = parsed.filter { it.ip.isNotBlank() }
                        } else {
                            repeat(listSize) { skipTagPayload(input, listElemType) }
                        }
                    } else {
                        skipTagPayload(input, tagType)
                    }
                }
                servers
            }
        }.getOrDefault(emptyList())
    }

    private fun readServerCompound(input: DataInputStream): SavedServerEntry {
        var name = ""
        var ip = ""
        var hideAddress: Byte = 0
        while (true) {
            val tagType = input.readUnsignedByte()
            if (tagType == 0) break
            val tagName = input.readUTF()
            when {
                tagType == 8 && tagName == "name" -> name = input.readUTF()
                tagType == 8 && tagName == "ip" -> ip = input.readUTF()
                tagType == 1 && tagName == "hideAddress" -> hideAddress = input.readByte()
                else -> skipTagPayload(input, tagType)
            }
        }
        return SavedServerEntry(name = name, ip = ip, hideAddress = hideAddress)
    }

    private fun skipTagPayload(input: DataInputStream, tagType: Int) {
        when (tagType) {
            1 -> input.readByte()
            2 -> input.readShort()
            3 -> input.readInt()
            4 -> input.readLong()
            5 -> input.readFloat()
            6 -> input.readDouble()
            7 -> {
                val len = input.readInt().coerceAtLeast(0)
                input.skipBytes(len)
            }
            8 -> input.readUTF()
            9 -> {
                val elemType = input.readUnsignedByte()
                val len = input.readInt().coerceAtLeast(0)
                repeat(len) { skipTagPayload(input, elemType) }
            }
            10 -> {
                while (true) {
                    val t = input.readUnsignedByte()
                    if (t == 0) break
                    input.readUTF()
                    skipTagPayload(input, t)
                }
            }
            11 -> {
                val len = input.readInt().coerceAtLeast(0)
                input.skipBytes(len * 4)
            }
            12 -> {
                val len = input.readInt().coerceAtLeast(0)
                input.skipBytes(len * 8)
            }
        }
    }

    private fun writeServersDatAtomic(file: File, entries: List<SavedServerEntry>) {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.writeByte(10)
            out.writeUTF("")
            out.writeByte(9)
            out.writeUTF("servers")
            out.writeByte(10)
            out.writeInt(entries.size)
            for (entry in entries) {
                out.writeByte(8); out.writeUTF("name"); out.writeUTF(entry.name)
                out.writeByte(8); out.writeUTF("ip"); out.writeUTF(entry.ip)
                out.writeByte(1); out.writeUTF("hideAddress"); out.writeByte(entry.hideAddress.toInt())
                out.writeByte(0)
            }
            out.writeByte(0)
            out.flush()
        }
        val tmp = File(file.parentFile, "${file.name}.tmp")
        FileOutputStream(tmp).use { fos ->
            fos.write(baos.toByteArray())
            fos.flush()
        }
        if (file.exists()) file.delete()
        if (!tmp.renameTo(file)) {
            tmp.copyTo(file, overwrite = true)
            tmp.delete()
        }
    }
}
