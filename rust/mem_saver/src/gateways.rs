//! Rust-owned service gateway registry for NovaCraft Android UI.
//!
//! Centralizes all non-Java service endpoints (Microsoft/Xbox OAuth, Ely.by OAuth2
//! & Authlib, Skins & Capes, Minecraft News/Changelogs, Server Status, Mod Stores,
//! Loaders/Mirrors, DoH, SkinView assets, and local loopback bridge prefix) inside
//! the zero-dependency Rust crate so Android UI components resolve endpoints directly
//! through the Rust bridge without requiring a Java/JVM launch runtime.
//!
//! Non-runtime XML namespaces (`schemas.android.com`, `ns.adobe.com`), documentation
//! links (`developer.android.com`, `angleproject.org`), and GitHub attribution links
//! are intentionally excluded from this runtime routing table.

pub const GW_CAT_AUTH_MICROSOFT: i32 = 0;
pub const GW_CAT_AUTH_ELY_BY: i32 = 1;
pub const GW_CAT_SKIN_CAPE: i32 = 2;
pub const GW_CAT_NEWS: i32 = 3;
pub const GW_CAT_MOD_STORE: i32 = 4;
pub const GW_CAT_SERVER_STATUS: i32 = 5;
pub const GW_CAT_LOADER_MIRROR: i32 = 6;
pub const GW_CAT_NETWORK_LOCAL: i32 = 7;

#[derive(Copy, Clone)]
pub struct GatewayEntry {
    pub category: i32,
    pub requires_java: bool,
    pub url: &'static str,
}

/// Canonical ordered gateway table (index == Kotlin `RustGatewayRegistry.GW_*`).
pub const GATEWAYS: &[GatewayEntry] = &[
    // 0: Loopback bridge prefix (local Android <-> Rust/Authlib proxy only)
    GatewayEntry { category: GW_CAT_NETWORK_LOCAL, requires_java: false, url: "http://127.0.0.1:" },
    // 1..=6: Microsoft / Xbox Live / Minecraft Services Auth
    GatewayEntry { category: GW_CAT_AUTH_MICROSOFT, requires_java: false, url: "http://auth.xboxlive.com" },
    GatewayEntry { category: GW_CAT_AUTH_MICROSOFT, requires_java: false, url: "https://user.auth.xboxlive.com/user/authenticate" },
    GatewayEntry { category: GW_CAT_AUTH_MICROSOFT, requires_java: false, url: "https://xsts.auth.xboxlive.com/xsts/authorize" },
    GatewayEntry { category: GW_CAT_AUTH_MICROSOFT, requires_java: false, url: "https://api.minecraftservices.com" },
    GatewayEntry { category: GW_CAT_AUTH_MICROSOFT, requires_java: false, url: "https://api.minecraftservices.com/authentication/login_with_xbox" },
    GatewayEntry { category: GW_CAT_AUTH_MICROSOFT, requires_java: false, url: "https://api.minecraftservices.com/minecraft/profile" },
    // 7..=9: Official Minecraft Skins & Capes mutations
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://api.minecraftservices.com/minecraft/profile/capes/active" },
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://api.minecraftservices.com/minecraft/profile/skins" },
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://api.minecraftservices.com/minecraft/profile/skins/active" },
    // 10..=17: Ely.by OAuth2 & Authlib-Injector
    GatewayEntry { category: GW_CAT_AUTH_ELY_BY, requires_java: false, url: "https://account.ely.by" },
    GatewayEntry { category: GW_CAT_AUTH_ELY_BY, requires_java: false, url: "https://account.ely.by/api/account/v1/info" },
    GatewayEntry { category: GW_CAT_AUTH_ELY_BY, requires_java: false, url: "https://account.ely.by/api/oauth2/v1/devicecode" },
    GatewayEntry { category: GW_CAT_AUTH_ELY_BY, requires_java: false, url: "https://account.ely.by/api/oauth2/v1/token" },
    GatewayEntry { category: GW_CAT_AUTH_ELY_BY, requires_java: false, url: "https://account.ely.by/code" },
    GatewayEntry { category: GW_CAT_AUTH_ELY_BY, requires_java: false, url: "https://authserver.ely.by/api/authlib-injector" },
    GatewayEntry { category: GW_CAT_AUTH_ELY_BY, requires_java: false, url: "https://authserver.ely.by/api/authlib-injector/authserver/authenticate" },
    GatewayEntry { category: GW_CAT_AUTH_ELY_BY, requires_java: false, url: "https://authserver.ely.by/api/users/profiles/minecraft/" },
    // 18..=31: Skin & Cape Catalog / Profile APIs
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://api.mojang.com/users/profiles/minecraft/" },
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://api.ashcon.app/mojang/v2/user/" },
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://api.capes.dev/load/" },
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://capes.dev" },
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://api.minecraftcapes.net/profile/" },
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://api.mineskin.org/v2/skins" },
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://api.mineskin.org/v2/capes" },
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://api.mineskin.org/get/list/" },
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://api.crafty.gg/api/v2/skins" },
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://api.crafty.gg/api/v2/skins/trending" },
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://crafty.gg/skins" },
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://crafty.gg/capes" },
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://ely.by/skins" },
    GatewayEntry { category: GW_CAT_SKIN_CAPE, requires_java: false, url: "https://crafatar.com/skins/" },
    // 32..=34: 3 Minecraft News & Changelog Gateways
    GatewayEntry { category: GW_CAT_NEWS, requires_java: false, url: "https://feedback.minecraft.net/hc/en-us/sections/360001186971-Release-Changelogs" },
    GatewayEntry { category: GW_CAT_NEWS, requires_java: false, url: "https://feedback.minecraft.net/hc/en-us/sections/360001185332-Beta-and-Preview-Information-and-Changelogs" },
    GatewayEntry { category: GW_CAT_NEWS, requires_java: false, url: "https://launchercontent.mojang.com" },
    // 35..=37: DNS-over-HTTPS & Android SkinView Asset Bridge
    GatewayEntry { category: GW_CAT_NETWORK_LOCAL, requires_java: false, url: "https://1.1.1.1/dns-query?name=" },
    GatewayEntry { category: GW_CAT_NETWORK_LOCAL, requires_java: false, url: "https://appassets.androidplatform.net/assets/skinview/skinview.html" },
    GatewayEntry { category: GW_CAT_NETWORK_LOCAL, requires_java: false, url: "https://appassets.androidplatform.net/assets/steve.png" },
    // 38..=43: Server Status & Ranking Gateways
    GatewayEntry { category: GW_CAT_SERVER_STATUS, requires_java: false, url: "https://api.mcsrvstat.us/3/" },
    GatewayEntry { category: GW_CAT_SERVER_STATUS, requires_java: false, url: "https://api.mcsrvstat.us/icon/" },
    GatewayEntry { category: GW_CAT_SERVER_STATUS, requires_java: false, url: "https://api.mcstatus.io/v2/status/java/" },
    GatewayEntry { category: GW_CAT_SERVER_STATUS, requires_java: false, url: "https://api.minetools.eu/ping/" },
    GatewayEntry { category: GW_CAT_SERVER_STATUS, requires_java: false, url: "https://craftrank.org/api/v1/top" },
    GatewayEntry { category: GW_CAT_SERVER_STATUS, requires_java: false, url: "https://anyserver.pro/api/servers" },
    // 44..=49: Mod Store Gateways (Modrinth / CurseForge / Proxies)
    GatewayEntry { category: GW_CAT_MOD_STORE, requires_java: false, url: "https://api.modrinth.com/v2" },
    GatewayEntry { category: GW_CAT_MOD_STORE, requires_java: false, url: "https://api.curseforge.com/v1" },
    GatewayEntry { category: GW_CAT_MOD_STORE, requires_java: false, url: "https://api.curse.tools/v1/cf" },
    GatewayEntry { category: GW_CAT_MOD_STORE, requires_java: false, url: "https://cfproxy.fly.dev/v1" },
    GatewayEntry { category: GW_CAT_MOD_STORE, requires_java: false, url: "https://api.cfwidget.com/" },
    GatewayEntry { category: GW_CAT_MOD_STORE, requires_java: false, url: "https://edge.forgecdn.net/files/" },
    // 50..=52: Loader & Mirror Gateways
    GatewayEntry { category: GW_CAT_LOADER_MIRROR, requires_java: false, url: "https://bmclapi2.bangbang93.com" },
    GatewayEntry { category: GW_CAT_LOADER_MIRROR, requires_java: false, url: "https://files.minecraftforge.net/maven" },
    GatewayEntry { category: GW_CAT_LOADER_MIRROR, requires_java: false, url: "https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json" },
];

/// Static per-category transport & resilience policy (zero heap allocations).
#[derive(Copy, Clone, Debug, PartialEq, Eq)]
pub struct EndpointPolicy {
    pub connect_sec: u8,
    pub read_sec: u8,
    pub write_sec: u8,
    pub max_retries: u8,
    pub cache_ttl_sec: u16,
    pub idempotent_safe: bool,
}

const POLICY_AUTH_MICROSOFT: EndpointPolicy = EndpointPolicy {
    connect_sec: 10,
    read_sec: 15,
    write_sec: 12,
    max_retries: 3,
    cache_ttl_sec: 0,
    idempotent_safe: false,
};

const POLICY_AUTH_ELY_BY: EndpointPolicy = EndpointPolicy {
    connect_sec: 10,
    read_sec: 15,
    write_sec: 12,
    max_retries: 3,
    cache_ttl_sec: 0,
    idempotent_safe: false,
};

const POLICY_SKIN_CAPE: EndpointPolicy = EndpointPolicy {
    connect_sec: 6,
    read_sec: 10,
    write_sec: 10,
    max_retries: 2,
    cache_ttl_sec: 900,
    idempotent_safe: true,
};

const POLICY_NEWS: EndpointPolicy = EndpointPolicy {
    connect_sec: 8,
    read_sec: 12,
    write_sec: 8,
    max_retries: 2,
    cache_ttl_sec: 300,
    idempotent_safe: true,
};

const POLICY_MOD_STORE: EndpointPolicy = EndpointPolicy {
    connect_sec: 8,
    read_sec: 15,
    write_sec: 12,
    max_retries: 3,
    cache_ttl_sec: 180,
    idempotent_safe: true,
};

const POLICY_SERVER_STATUS: EndpointPolicy = EndpointPolicy {
    connect_sec: 5,
    read_sec: 7,
    write_sec: 5,
    max_retries: 1,
    cache_ttl_sec: 30,
    idempotent_safe: true,
};

const POLICY_LOADER_MIRROR: EndpointPolicy = EndpointPolicy {
    connect_sec: 10,
    read_sec: 20,
    write_sec: 10,
    max_retries: 4,
    cache_ttl_sec: 600,
    idempotent_safe: true,
};

const POLICY_NETWORK_LOCAL: EndpointPolicy = EndpointPolicy {
    connect_sec: 3,
    read_sec: 4,
    write_sec: 3,
    max_retries: 1,
    cache_ttl_sec: 60,
    idempotent_safe: true,
};

/// Canonical failover group IDs shared with Kotlin `RustGatewayRegistry`.
pub const FAILOVER_SKIN_PROFILE: i32 = 0;
pub const FAILOVER_SKIN_CATALOG: i32 = 1;
pub const FAILOVER_CAPE_LOOKUP: i32 = 2;
pub const FAILOVER_MC_NEWS: i32 = 3;
pub const FAILOVER_AUTH_ELY_BY: i32 = 4;
pub const FAILOVER_AUTH_MICROSOFT: i32 = 5;

const CHAIN_SKIN_PROFILE: &[i32] = &[18, 19, 17];
const CHAIN_SKIN_CATALOG: &[i32] = &[23, 27, 26, 25];
const CHAIN_CAPE_LOOKUP: &[i32] = &[24, 19, 22, 20];
const CHAIN_MC_NEWS: &[i32] = &[34, 32, 33];
const CHAIN_AUTH_ELY_BY: &[i32] = &[12, 13, 11, 17];
const CHAIN_AUTH_MICROSOFT: &[i32] = &[2, 3, 5, 6];

#[inline]
pub fn count() -> i32 {
    GATEWAYS.len() as i32
}

#[inline]
pub fn entry(id: i32) -> Option<&'static GatewayEntry> {
    if id < 0 {
        return None;
    }
    GATEWAYS.get(id as usize)
}

#[inline]
pub fn category(id: i32) -> i32 {
    entry(id).map(|e| e.category).unwrap_or(-1)
}

#[inline]
pub fn requires_java(id: i32) -> bool {
    entry(id).map(|e| e.requires_java).unwrap_or(false)
}

#[inline]
pub fn url_len(id: i32) -> i32 {
    entry(id).map(|e| e.url.len() as i32).unwrap_or(0)
}

#[inline]
pub fn url_byte_at(id: i32, index: i32) -> i32 {
    if index < 0 {
        return -1;
    }
    match entry(id) {
        Some(e) => e.url.as_bytes().get(index as usize).map(|b| *b as i32).unwrap_or(-1),
        None => -1,
    }
}

/// Returns the tuned transport policy for a gateway category.
#[inline]
pub fn policy_for_category(cat: i32) -> EndpointPolicy {
    match cat {
        GW_CAT_AUTH_MICROSOFT => POLICY_AUTH_MICROSOFT,
        GW_CAT_AUTH_ELY_BY => POLICY_AUTH_ELY_BY,
        GW_CAT_SKIN_CAPE => POLICY_SKIN_CAPE,
        GW_CAT_NEWS => POLICY_NEWS,
        GW_CAT_MOD_STORE => POLICY_MOD_STORE,
        GW_CAT_SERVER_STATUS => POLICY_SERVER_STATUS,
        GW_CAT_LOADER_MIRROR => POLICY_LOADER_MIRROR,
        _ => POLICY_NETWORK_LOCAL,
    }
}

/// Packs all policy fields for a gateway ID into a single `i64` for one JNI crossing:
/// bits 0..8   = connect_sec
/// bits 8..16  = read_sec
/// bits 16..24 = write_sec
/// bits 24..32 = max_retries
/// bits 32..48 = cache_ttl_sec
/// bit  48     = idempotent_safe (1 or 0)
#[inline]
pub fn pack_policy(id: i32) -> i64 {
    let Some(e) = entry(id) else {
        return 0;
    };
    let p = policy_for_category(e.category);
    (p.connect_sec as i64)
        | ((p.read_sec as i64) << 8)
        | ((p.write_sec as i64) << 16)
        | ((p.max_retries as i64) << 24)
        | ((p.cache_ttl_sec as i64) << 32)
        | ((if p.idempotent_safe { 1i64 } else { 0i64 }) << 48)
}

/// Adaptive circuit-breaker cooldown (ms) per category, HTTP status (`0` for network error),
/// and consecutive failure count.
#[inline]
pub fn cooldown_ms(cat: i32, http_code: i32, consecutive_failures: i32) -> i32 {
    let shift = 1i32 << (consecutive_failures.clamp(1, 3) - 1);
    match cat {
        GW_CAT_AUTH_MICROSOFT | GW_CAT_AUTH_ELY_BY => match http_code {
            429 | 503 => (8_000i32.saturating_mul(shift)).clamp(8_000, 30_000),
            400 | 401 | 403 => 0,
            500..=599 => (4_000i32.saturating_mul(shift)).clamp(4_000, 15_000),
            0 => (2_500i32.saturating_mul(shift)).clamp(2_500, 10_000),
            _ => 0,
        },
        GW_CAT_SKIN_CAPE => match http_code {
            429 => (15_000i32.saturating_mul(shift)).clamp(15_000, 45_000),
            404 => 2_000,
            500..=599 => (5_000i32.saturating_mul(shift)).clamp(5_000, 20_000),
            0 => (3_000i32.saturating_mul(shift)).clamp(3_000, 12_000),
            _ => 0,
        },
        GW_CAT_NEWS => match http_code {
            429 | 503 => (15_000i32.saturating_mul(shift)).clamp(15_000, 30_000),
            500..=599 => (10_000i32.saturating_mul(shift)).clamp(10_000, 25_000),
            0 => (6_000i32.saturating_mul(shift)).clamp(6_000, 18_000),
            _ => 0,
        },
        _ => match http_code {
            429 | 503 => (10_000i32.saturating_mul(shift)).clamp(10_000, 30_000),
            500..=599 => (5_000i32.saturating_mul(shift)).clamp(5_000, 15_000),
            0 => (2_000i32.saturating_mul(shift)).clamp(2_000, 8_000),
            _ => 0,
        },
    }
}

#[inline]
fn failover_chain(group: i32) -> &'static [i32] {
    match group {
        FAILOVER_SKIN_PROFILE => CHAIN_SKIN_PROFILE,
        FAILOVER_SKIN_CATALOG => CHAIN_SKIN_CATALOG,
        FAILOVER_CAPE_LOOKUP => CHAIN_CAPE_LOOKUP,
        FAILOVER_MC_NEWS => CHAIN_MC_NEWS,
        FAILOVER_AUTH_ELY_BY => CHAIN_AUTH_ELY_BY,
        FAILOVER_AUTH_MICROSOFT => CHAIN_AUTH_MICROSOFT,
        _ => &[],
    }
}

#[inline]
pub fn failover_group_len(group: i32) -> i32 {
    failover_chain(group).len() as i32
}

#[inline]
pub fn failover_group_id_at(group: i32, index: i32) -> i32 {
    if index < 0 {
        return -1;
    }
    failover_chain(group).get(index as usize).copied().unwrap_or(-1)
}

/// Validates allowed gateway transport rules: remote hosts must use HTTPS;
/// plaintext HTTP is restricted strictly to local loopback (`127.0.0.1:`) or
/// the immutable Xbox OAuth relying-party identifier (`http://auth.xboxlive.com`).
#[inline]
pub fn is_allowed_scheme(is_https: bool, is_loopback: bool, is_xbox_rp: bool) -> bool {
    is_https || is_loopback || is_xbox_rp
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn all_service_gateways_decoupled_from_java() {
        assert_eq!(count(), 53);
        for id in 0..count() {
            assert!(!requires_java(id), "gateway {} should not require Java", id);
            assert!(url_len(id) > 8, "gateway {} url too short", id);
            assert!(url_byte_at(id, 0) == b'h' as i32);
            assert_ne!(pack_policy(id), 0, "gateway {} policy should be valid", id);
        }
    }

    #[test]
    fn scheme_validation_enforces_https_or_loopback() {
        assert!(is_allowed_scheme(true, false, false));
        assert!(is_allowed_scheme(false, true, false));
        assert!(is_allowed_scheme(false, false, true));
        assert!(!is_allowed_scheme(false, false, false));
    }

    #[test]
    fn bounds_return_safe_sentinels() {
        assert_eq!(category(-1), -1);
        assert_eq!(category(999), -1);
        assert_eq!(url_len(-1), 0);
        assert_eq!(url_byte_at(0, 999), -1);
        assert_eq!(pack_policy(-1), 0);
        assert_eq!(failover_group_len(99), 0);
        assert_eq!(failover_group_id_at(FAILOVER_MC_NEWS, 99), -1);
    }

    #[test]
    fn packed_policies_match_category_tuning() {
        let auth = pack_policy(2);
        assert_eq!((auth & 0xFF) as i32, 10);
        assert_eq!(((auth >> 8) & 0xFF) as i32, 15);
        assert_eq!(((auth >> 16) & 0xFF) as i32, 12);
        assert_eq!(((auth >> 24) & 0xFF) as i32, 3);
        assert_eq!(((auth >> 32) & 0xFFFF) as i32, 0);
        assert_eq!(((auth >> 48) & 1) as i32, 0);

        let skin = pack_policy(23);
        assert_eq!((skin & 0xFF) as i32, 6);
        assert_eq!(((skin >> 8) & 0xFF) as i32, 10);
        assert_eq!(((skin >> 32) & 0xFFFF) as i32, 900);
        assert_eq!(((skin >> 48) & 1) as i32, 1);

        let news = pack_policy(34);
        assert_eq!((news & 0xFF) as i32, 8);
        assert_eq!(((news >> 8) & 0xFF) as i32, 12);
        assert_eq!(((news >> 32) & 0xFFFF) as i32, 300);
        assert_eq!(((news >> 48) & 1) as i32, 1);
    }

    #[test]
    fn cooldown_scales_and_fails_fast_on_auth_errors() {
        assert_eq!(cooldown_ms(GW_CAT_AUTH_MICROSOFT, 401, 2), 0);
        assert_eq!(cooldown_ms(GW_CAT_AUTH_ELY_BY, 429, 1), 8_000);
        assert_eq!(cooldown_ms(GW_CAT_AUTH_ELY_BY, 429, 3), 30_000);
        assert_eq!(cooldown_ms(GW_CAT_SKIN_CAPE, 404, 1), 2_000);
        assert_eq!(cooldown_ms(GW_CAT_SKIN_CAPE, 429, 2), 30_000);
        assert_eq!(cooldown_ms(GW_CAT_NEWS, 503, 1), 15_000);
        assert_eq!(cooldown_ms(GW_CAT_NEWS, 502, 2), 20_000);
    }

    #[test]
    fn failover_chains_reference_valid_gateways() {
        for group in 0..=5 {
            let len = failover_group_len(group);
            assert!(len >= 3, "group {} should have at least 3 gateways", group);
            for idx in 0..len {
                let id = failover_group_id_at(group, idx);
                assert!(entry(id).is_some(), "group {} idx {} invalid id {}", group, idx, id);
            }
        }
    }
}
