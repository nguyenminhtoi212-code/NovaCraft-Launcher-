package com.aistudio.novacraft.launcher.core.utils

import okhttp3.ConnectionPool
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Android <-> Rust service gateway registry mirroring `rust/mem_saver/src/gateways.rs` (ABI v6).
 *
 * All Microsoft/Xbox Auth, Ely.by OAuth2/Authlib, Skins & Capes, 3 Minecraft News/Changelog
 * gateways, Server Status APIs, Mod Store APIs, Loader Mirrors, Cloudflare DoH, SkinView assets,
 * and the local loopback bridge prefix (`http://127.0.0.1:`) resolve directly through the Rust
 * core bridge (`RustMemoryBridge`) without depending on a Java/JVM game runtime.
 *
 * Non-API XML namespaces (`schemas.android.com`, `ns.adobe.com`), documentation links
 * (`developer.android.com`, `angleproject.org`), and GitHub attribution URLs are intentionally
 * excluded from runtime network routing.
 */
object RustGatewayRegistry {
    const val CAT_AUTH_MICROSOFT = 0
    const val CAT_AUTH_ELY_BY = 1
    const val CAT_SKIN_CAPE = 2
    const val CAT_NEWS = 3
    const val CAT_MOD_STORE = 4
    const val CAT_SERVER_STATUS = 5
    const val CAT_LOADER_MIRROR = 6
    const val CAT_NETWORK_LOCAL = 7

    // 0: Loopback bridge prefix
    const val GW_LOCAL_LOOPBACK_PREFIX = 0

    // 1..=6: Microsoft / Xbox / Minecraft Services
    const val GW_XBL_RELYING_PARTY = 1
    const val GW_XBL_AUTHENTICATE = 2
    const val GW_XSTS_AUTHORIZE = 3
    const val GW_MC_SERVICES_BASE = 4
    const val GW_MC_LOGIN_WITH_XBOX = 5
    const val GW_MC_PROFILE = 6

    // 7..=9: Official Minecraft Skins & Capes
    const val GW_MC_CAPES_ACTIVE = 7
    const val GW_MC_SKINS = 8
    const val GW_MC_SKINS_ACTIVE = 9

    // 10..=17: Ely.by OAuth2 & Authlib-Injector
    const val GW_ELY_ACCOUNT_BASE = 10
    const val GW_ELY_ACCOUNT_INFO = 11
    const val GW_ELY_OAUTH_DEVICECODE = 12
    const val GW_ELY_OAUTH_TOKEN = 13
    const val GW_ELY_CODE = 14
    const val GW_ELY_AUTHLIB_INJECTOR = 15
    const val GW_ELY_AUTHLIB_AUTHENTICATE = 16
    const val GW_ELY_PROFILE_BY_NAME = 17

    // 18..=31: Skins & Capes APIs
    const val GW_MOJANG_PROFILE_BY_NAME = 18
    const val GW_ASHCON_USER = 19
    const val GW_CAPES_DEV_LOAD = 20
    const val GW_CAPES_DEV_HOME = 21
    const val GW_MINECRAFTCAPES_PROFILE = 22
    const val GW_MINESKIN_V2_SKINS = 23
    const val GW_MINESKIN_V2_CAPES = 24
    const val GW_MINESKIN_V1_LIST = 25
    const val GW_CRAFTY_V2_SKINS = 26
    const val GW_CRAFTY_V2_TRENDING = 27
    const val GW_CRAFTY_SKINS_WEB = 28
    const val GW_CRAFTY_CAPES_WEB = 29
    const val GW_ELY_SKINS_WEB = 30
    const val GW_CRAFATAR_SKIN_SAMPLE = 31

    // 32..=34: 3 Minecraft News & Changelog Gateways
    const val GW_NEWS_RELEASE_CHANGELOGS = 32
    const val GW_NEWS_BETA_CHANGELOGS = 33
    const val GW_NEWS_LAUNCHER_CONTENT_BASE = 34

    // 35..=37: DNS-over-HTTPS & Android SkinView Asset Bridge
    const val GW_DOH_CLOUDFLARE = 35
    const val GW_APPASSET_SKINVIEW_HTML = 36
    const val GW_APPASSET_STEVE_PNG = 37

    // 38..=43: Server Status & Ranking APIs
    const val GW_SRV_MCSRVSTAT_V3 = 38
    const val GW_SRV_MCSRVSTAT_ICON = 39
    const val GW_SRV_MCSTATUS_JAVA = 40
    const val GW_SRV_MINETOOLS_PING = 41
    const val GW_SRV_CRAFTRANK_TOP = 42
    const val GW_SRV_ANYSERVER_LIST = 43

    // 44..=49: Mod Store Gateways
    const val GW_MOD_MODRINTH_V2 = 44
    const val GW_MOD_CURSEFORGE_V1 = 45
    const val GW_MOD_CURSE_TOOLS = 46
    const val GW_MOD_CFPROXY = 47
    const val GW_MOD_CFWIDGET = 48
    const val GW_MOD_FORGECDN_FILES = 49

    // 50..=52: Loader & Mirror Gateways
    const val GW_MIRROR_BMCLAPI_BASE = 50
    const val GW_MIRROR_FORGE_MAVEN = 51
    const val GW_MIRROR_FORGE_PROMO = 52

    // Canonical failover group IDs (mirrors `rust/mem_saver/src/gateways.rs` v6)
    const val FAILOVER_SKIN_PROFILE = 0
    const val FAILOVER_SKIN_CATALOG = 1
    const val FAILOVER_CAPE_LOOKUP = 2
    const val FAILOVER_MC_NEWS = 3
    const val FAILOVER_AUTH_ELY_BY = 4
    const val FAILOVER_AUTH_MICROSOFT = 5

    /** Unpacked per-gateway transport & resilience policy resolved from Rust (`engineVersion >= 6`). */
    data class GatewayPolicy(
        val connectSec: Int,
        val readSec: Int,
        val writeSec: Int,
        val maxRetries: Int,
        val cacheTtlSec: Int,
        val idempotentSafe: Boolean
    ) {
        val cacheTtlMs: Long get() = cacheTtlSec.toLong() * 1000L
    }

    /** 1:1 mirror of `rust/mem_saver/src/gateways.rs` used only when `.so` is unavailable. */
    private val FALLBACK_URLS: Array<String> = arrayOf(
        "http://127.0.0.1:",
        "http://auth.xboxlive.com",
        "https://user.auth.xboxlive.com/user/authenticate",
        "https://xsts.auth.xboxlive.com/xsts/authorize",
        "https://api.minecraftservices.com",
        "https://api.minecraftservices.com/authentication/login_with_xbox",
        "https://api.minecraftservices.com/minecraft/profile",
        "https://api.minecraftservices.com/minecraft/profile/capes/active",
        "https://api.minecraftservices.com/minecraft/profile/skins",
        "https://api.minecraftservices.com/minecraft/profile/skins/active",
        "https://account.ely.by",
        "https://account.ely.by/api/account/v1/info",
        "https://account.ely.by/api/oauth2/v1/devicecode",
        "https://account.ely.by/api/oauth2/v1/token",
        "https://account.ely.by/code",
        "https://authserver.ely.by/api/authlib-injector",
        "https://authserver.ely.by/api/authlib-injector/authserver/authenticate",
        "https://authserver.ely.by/api/users/profiles/minecraft/",
        "https://api.mojang.com/users/profiles/minecraft/",
        "https://api.ashcon.app/mojang/v2/user/",
        "https://api.capes.dev/load/",
        "https://capes.dev",
        "https://api.minecraftcapes.net/profile/",
        "https://api.mineskin.org/v2/skins",
        "https://api.mineskin.org/v2/capes",
        "https://api.mineskin.org/get/list/",
        "https://api.crafty.gg/api/v2/skins",
        "https://api.crafty.gg/api/v2/skins/trending",
        "https://crafty.gg/skins",
        "https://crafty.gg/capes",
        "https://ely.by/skins",
        "https://crafatar.com/skins/",
        "https://feedback.minecraft.net/hc/en-us/sections/360001186971-Release-Changelogs",
        "https://feedback.minecraft.net/hc/en-us/sections/360001185332-Beta-and-Preview-Information-and-Changelogs",
        "https://launchercontent.mojang.com",
        "https://1.1.1.1/dns-query?name=",
        "https://appassets.androidplatform.net/assets/skinview/skinview.html",
        "https://appassets.androidplatform.net/assets/steve.png",
        "https://api.mcsrvstat.us/3/",
        "https://api.mcsrvstat.us/icon/",
        "https://api.mcstatus.io/v2/status/java/",
        "https://api.minetools.eu/ping/",
        "https://craftrank.org/api/v1/top",
        "https://anyserver.pro/api/servers",
        "https://api.modrinth.com/v2",
        "https://api.curseforge.com/v1",
        "https://api.curse.tools/v1/cf",
        "https://cfproxy.fly.dev/v1",
        "https://api.cfwidget.com/",
        "https://edge.forgecdn.net/files/",
        "https://bmclapi2.bangbang93.com",
        "https://files.minecraftforge.net/maven",
        "https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json"
    )

    private val urlCache = ConcurrentHashMap<Int, String>()
    private val policyCache = ConcurrentHashMap<Int, GatewayPolicy>()
    private val cooldownUntilMs = ConcurrentHashMap<Int, Long>()
    private val failureCounts = ConcurrentHashMap<Int, Int>()

    private fun fallbackCategoryOf(id: Int): Int = when (id) {
        0, in 35..37 -> CAT_NETWORK_LOCAL
        in 1..6 -> CAT_AUTH_MICROSOFT
        in 7..9, in 18..31 -> CAT_SKIN_CAPE
        in 10..17 -> CAT_AUTH_ELY_BY
        in 32..34 -> CAT_NEWS
        in 38..43 -> CAT_SERVER_STATUS
        in 44..49 -> CAT_MOD_STORE
        in 50..52 -> CAT_LOADER_MIRROR
        else -> -1
    }

    fun gatewayCount(): Int = RustMemoryBridge.gatewayCount(FALLBACK_URLS.size)

    fun requiresJava(id: Int): Boolean = RustMemoryBridge.gatewayRequiresJava(id)

    fun categoryOf(id: Int): Int {
        val nativeCat = RustMemoryBridge.gatewayCategory(id)
        return if (nativeCat >= 0) nativeCat else fallbackCategoryOf(id)
    }

    /**
     * Resolves a canonical gateway URL directly from Rust JNI memory (`engineVersion >= 5`),
     * caching the decoded UTF-8 string for zero-overhead reuse across Android UI screens.
     */
    fun url(id: Int): String {
        urlCache[id]?.let { return it }
        val resolved = RustMemoryBridge.gatewayUrlFromNative(id)
            ?.takeIf { it.isNotEmpty() && isAllowedUrl(it) }
            ?: FALLBACK_URLS.getOrElse(id) { "" }
        if (resolved.isNotEmpty()) {
            urlCache.putIfAbsent(id, resolved)
        }
        return resolved
    }

    /** Fetches and caches the unpacked Rust endpoint policy in a single JNI crossing. */
    fun policyFor(id: Int): GatewayPolicy {
        policyCache[id]?.let { return it }
        val packed = RustMemoryBridge.gatewayPackPolicy(id, fallbackCategoryOf(id))
        val parsed = if (packed != 0L) {
            GatewayPolicy(
                connectSec = (packed and 0xFFL).toInt().coerceIn(2, 30),
                readSec = ((packed ushr 8) and 0xFFL).toInt().coerceIn(3, 60),
                writeSec = ((packed ushr 16) and 0xFFL).toInt().coerceIn(3, 60),
                maxRetries = ((packed ushr 24) and 0xFFL).toInt().coerceIn(0, 6),
                cacheTtlSec = ((packed ushr 32) and 0xFFFFL).toInt().coerceIn(0, 3600),
                idempotentSafe = ((packed ushr 48) and 1L) == 1L
            )
        } else {
            GatewayPolicy(connectSec = 10, readSec = 15, writeSec = 10, maxRetries = 2, cacheTtlSec = 0, idempotentSafe = true)
        }
        policyCache.putIfAbsent(id, parsed)
        return parsed
    }

    fun connectTimeoutSec(id: Int): Long = policyFor(id).connectSec.toLong()
    fun readTimeoutSec(id: Int): Long = policyFor(id).readSec.toLong()
    fun writeTimeoutSec(id: Int): Long = policyFor(id).writeSec.toLong()
    fun maxRetries(id: Int): Int = policyFor(id).maxRetries
    fun cacheTtlMs(id: Int): Long = policyFor(id).cacheTtlMs
    fun isIdempotentSafe(id: Int): Boolean = policyFor(id).idempotentSafe

    /** Adaptive cooldown (ms) from Rust for a gateway failure (`httpCode = 0` on network timeout/IO). */
    fun cooldownMsFor(id: Int, httpCode: Int, consecutiveFailures: Int = 1): Int =
        RustMemoryBridge.gatewayCooldownMs(categoryOf(id), httpCode, consecutiveFailures)

    fun isCoolingDown(id: Int): Boolean {
        val until = cooldownUntilMs[id] ?: return false
        if (System.currentTimeMillis() >= until) {
            cooldownUntilMs.remove(id, until)
            return false
        }
        return true
    }

    fun recordSuccess(id: Int) {
        failureCounts.remove(id)
        cooldownUntilMs.remove(id)
    }

    fun recordFailure(id: Int, httpCode: Int) {
        val count = failureCounts.compute(id) { _, prev -> ((prev ?: 0) + 1).coerceAtMost(8) } ?: 1
        val cooldown = cooldownMsFor(id, httpCode, count)
        if (cooldown > 0) {
            cooldownUntilMs[id] = System.currentTimeMillis() + cooldown.toLong()
        }
    }

    /** Matches a request URL back to its canonical Rust gateway ID (longest prefix match). */
    fun resolveIdByUrl(rawUrl: String): Int {
        if (rawUrl.isBlank()) return -1
        var bestId = -1
        var bestLen = 0
        for (id in FALLBACK_URLS.indices) {
            val prefix = url(id)
            if (prefix.length > bestLen && rawUrl.startsWith(prefix, ignoreCase = true)) {
                bestId = id
                bestLen = prefix.length
            }
        }
        return bestId
    }

    fun failoverIds(group: Int): IntArray = RustMemoryBridge.gatewayFailoverIds(group)

    /** Returns failover IDs with healthy gateways prioritized first; falls back to full chain if all cool down. */
    fun orderedFailoverIds(group: Int): List<Int> {
        val all = failoverIds(group)
        if (all.isEmpty()) return emptyList()
        val healthy = ArrayList<Int>(all.size)
        val cooling = ArrayList<Int>(all.size)
        for (id in all) {
            if (isCoolingDown(id)) cooling.add(id) else healthy.add(id)
        }
        return if (healthy.isNotEmpty()) healthy + cooling else all.toList()
    }

    fun orderedFailoverUrls(group: Int): List<String> = orderedFailoverIds(group).map { url(it) }

    /** Pre-warms cached URLs and policies for a gateway category (e.g. Login, Skin, News). */
    fun prewarmCategory(category: Int) {
        for (id in FALLBACK_URLS.indices) {
            if (fallbackCategoryOf(id) == category) {
                url(id)
                policyFor(id)
            }
        }
    }

    /** Shared keep-alive pool for Rust-governed Login, Skin/Cape, and News HTTP connections. */
    private val sharedConnectionPool = ConnectionPool(12, 3, TimeUnit.MINUTES)

    /**
     * OkHttp interceptor that tracks live success/failure status per Rust gateway ID
     * to drive adaptive circuit-breaker cooldowns and healthy-first failover ordering.
     */
    val healthInterceptor: Interceptor = Interceptor { chain ->
        val request = chain.request()
        val gwId = resolveIdByUrl(request.url.toString())
        try {
            val response = chain.proceed(request)
            if (gwId >= 0) {
                if (response.isSuccessful) {
                    recordSuccess(gwId)
                } else if (response.code == 429 || response.code == 404 || response.code >= 500) {
                    recordFailure(gwId, response.code)
                }
            }
            response
        } catch (io: IOException) {
            if (gwId >= 0) {
                recordFailure(gwId, 0)
            }
            throw io
        }
    }

    /** Applies Rust-tuned connect/read/write timeouts, shared keep-alive pool, and health tracking. */
    fun applyPolicy(
        builder: OkHttpClient.Builder,
        gatewayId: Int,
        sharePool: Boolean = true
    ): OkHttpClient.Builder {
        val policy = policyFor(gatewayId)
        builder
            .connectTimeout(policy.connectSec.toLong(), TimeUnit.SECONDS)
            .readTimeout(policy.readSec.toLong(), TimeUnit.SECONDS)
            .writeTimeout(policy.writeSec.toLong(), TimeUnit.SECONDS)
        if (sharePool) {
            builder.connectionPool(sharedConnectionPool)
        }
        if (healthInterceptor !in builder.interceptors()) {
            builder.addInterceptor(healthInterceptor)
        }
        return builder
    }

    /** Builds a validated local Android <-> Rust loopback URL (`http://127.0.0.1:<port>`). */
    fun localLoopbackUrl(port: Int): String {
        val safePort = port.coerceIn(1, 65535)
        return "${url(GW_LOCAL_LOOPBACK_PREFIX)}$safePort"
    }

    /** Enforces Rust gateway transport rules (HTTPS for remote, HTTP only for loopback/Xbox RP). */
    fun isAllowedUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        val isHttps = trimmed.startsWith("https://", ignoreCase = true)
        val isLoopback = trimmed.startsWith(FALLBACK_URLS[GW_LOCAL_LOOPBACK_PREFIX], ignoreCase = true)
        val isXboxRp = trimmed.equals(FALLBACK_URLS[GW_XBL_RELYING_PARTY], ignoreCase = true)
        return RustMemoryBridge.gatewayIsAllowedScheme(isHttps, isLoopback, isXboxRp)
    }

    /** Returns the 3 official Minecraft News & Changelog gateway URLs resolved via Rust. */
    fun minecraftNewsGateways(): List<String> = orderedFailoverUrls(FAILOVER_MC_NEWS)
}
