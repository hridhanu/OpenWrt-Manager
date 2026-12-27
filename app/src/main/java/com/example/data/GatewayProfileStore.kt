package com.example.data

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists saved router profiles (without passwords), theme, AdGuard Home URL,
 * local audit history, speed test logs, device nicknames, and schedules.
 */
class GatewayProfileStore(private val prefs: SharedPreferences?) {
    private val profilesKey = "saved_gateway_profiles_v2"
    private val themeKey = "is_dark_theme"
    private val adguardUrlKey = "adguard_home_url"
    private val autoRefreshKey = "auto_refresh_enabled"
    private val autoUpdateHoursKey = "auto_update_hours"
    private val nicknamesKey = "device_nicknames_v1"
    private val schedulesKey = "wifi_schedules_v1"
    private val auditKey = "change_audit_v1"
    private val speedsKey = "speed_tests_v1"
    private val beaconsKey = "adopted_beacons_v1"
    private val parentalKey = "parental_rules_v1"

    fun loadDarkTheme(): Boolean = prefs?.getBoolean(themeKey, true) ?: true
    fun saveDarkTheme(dark: Boolean) { prefs?.edit()?.putBoolean(themeKey, dark)?.apply() }

    fun loadAutoRefresh(): Boolean = prefs?.getBoolean(autoRefreshKey, true) ?: true
    fun saveAutoRefresh(enabled: Boolean) { prefs?.edit()?.putBoolean(autoRefreshKey, enabled)?.apply() }

    fun loadAutoUpdateHours(): Int = prefs?.getInt(autoUpdateHoursKey, 24) ?: 24
    fun saveAutoUpdateHours(hours: Int) { prefs?.edit()?.putInt(autoUpdateHoursKey, hours)?.apply() }

    fun loadAdGuardUrl(fallbackHost: String): String {
        val saved = prefs?.getString(adguardUrlKey, "").orEmpty()
        if (saved.isNotBlank()) return saved
        return if (fallbackHost.isNotBlank()) "http://$fallbackHost:3000" else ""
    }

    fun saveAdGuardUrl(url: String) {
        prefs?.edit()?.putString(adguardUrlKey, url.trim())?.apply()
    }

    fun loadProfiles(): List<GatewayProfile> {
        val raw = prefs?.getString(profilesKey, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val host = o.optString("host").trim()
                    if (host.isEmpty()) continue
                    add(
                        GatewayProfile(
                            label = o.optString("label"),
                            host = host,
                            port = o.optInt("port", 80),
                            useHttps = o.optBoolean("useHttps", false),
                            trustSelfSigned = o.optBoolean("trustSelfSigned", false),
                            username = o.optString("username", "root").ifBlank { "root" },
                            fallbackAddress = o.optString("fallbackAddress")
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun saveProfiles(profiles: List<GatewayProfile>) {
        val arr = JSONArray()
        profiles.forEach { p ->
            if (p.host.isNotBlank()) {
                arr.put(
                    JSONObject()
                        .put("label", p.label)
                        .put("host", p.host)
                        .put("port", p.port)
                        .put("useHttps", p.useHttps)
                        .put("trustSelfSigned", p.trustSelfSigned)
                        .put("username", p.username)
                        .put("fallbackAddress", p.fallbackAddress)
                )
            }
        }
        prefs?.edit()?.putString(profilesKey, arr.toString())?.apply()
    }

    fun upsertProfile(profile: GatewayProfile): List<GatewayProfile> {
        val current = loadProfiles().toMutableList()
        val idx = current.indexOfFirst {
            it.host.equals(profile.host, true) && it.port == profile.port && it.useHttps == profile.useHttps
        }
        if (idx >= 0) current[idx] = profile else current.add(0, profile)
        saveProfiles(current)
        return current
    }

    fun removeProfile(profile: GatewayProfile): List<GatewayProfile> {
        val updated = loadProfiles().filterNot {
            it.host.equals(profile.host, true) && it.port == profile.port && it.useHttps == profile.useHttps
        }
        saveProfiles(updated)
        return updated
    }

    fun loadNicknames(): Map<String, String> {
        val raw = prefs?.getString(nicknamesKey, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { k -> put(k.uppercase(), obj.optString(k)) }
            }
        }.getOrElse { emptyMap() }
    }

    fun saveNickname(mac: String, name: String) {
        val current = loadNicknames().toMutableMap()
        if (name.isBlank()) current.remove(mac.uppercase()) else current[mac.uppercase()] = name.trim()
        val obj = JSONObject()
        current.forEach { (k, v) -> obj.put(k, v) }
        prefs?.edit()?.putString(nicknamesKey, obj.toString())?.apply()
    }

    fun loadSchedules(): List<WifiScheduleRule> {
        val raw = prefs?.getString(schedulesKey, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        WifiScheduleRule(
                            id = o.optString("id"),
                            targetSsid = o.optString("targetSsid"),
                            offTime = o.optString("offTime"),
                            onTime = o.optString("onTime"),
                            daysCsv = o.optString("daysCsv"),
                            isOvernight = o.optBoolean("isOvernight", false),
                            enabled = o.optBoolean("enabled", true),
                            syncedNodes = o.optInt("syncedNodes", 0)
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun saveSchedules(rules: List<WifiScheduleRule>) {
        val arr = JSONArray()
        rules.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("targetSsid", r.targetSsid)
                    .put("offTime", r.offTime)
                    .put("onTime", r.onTime)
                    .put("daysCsv", r.daysCsv)
                    .put("isOvernight", r.isOvernight)
                    .put("enabled", r.enabled)
                    .put("syncedNodes", r.syncedNodes)
            )
        }
        prefs?.edit()?.putString(schedulesKey, arr.toString())?.apply()
    }

    fun loadAuditLog(): List<ChangeAuditEntry> {
        val raw = prefs?.getString(auditKey, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        ChangeAuditEntry(
                            id = o.optString("id"),
                            timestampLabel = o.optString("timestampLabel"),
                            source = o.optString("source", "App"),
                            module = o.optString("module"),
                            summary = o.optString("summary"),
                            configPackage = o.optString("configPackage"),
                            section = o.optString("section"),
                            field = o.optString("field"),
                            previousValue = o.optString("previousValue"),
                            newValue = o.optString("newValue"),
                            rolledBack = o.optBoolean("rolledBack", false)
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun saveAuditLog(entries: List<ChangeAuditEntry>) {
        val arr = JSONArray()
        entries.take(100).forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("timestampLabel", e.timestampLabel)
                    .put("source", e.source)
                    .put("module", e.module)
                    .put("summary", e.summary)
                    .put("configPackage", e.configPackage)
                    .put("section", e.section)
                    .put("field", e.field)
                    .put("previousValue", e.previousValue)
                    .put("newValue", e.newValue)
                    .put("rolledBack", e.rolledBack)
            )
        }
        prefs?.edit()?.putString(auditKey, arr.toString())?.apply()
    }

    fun loadSpeedTests(): List<SpeedTestRecord> {
        val raw = prefs?.getString(speedsKey, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        SpeedTestRecord(
                            id = o.optString("id"),
                            timestampLabel = o.optString("timestampLabel"),
                            serverLabel = o.optString("serverLabel"),
                            downloadMbps = o.optDouble("downloadMbps", 0.0).toFloat(),
                            uploadMbps = o.optDouble("uploadMbps", 0.0).toFloat(),
                            latencyMs = o.optDouble("latencyMs", 0.0).toFloat(),
                            availabilityPercent = o.optDouble("availabilityPercent", 100.0).toFloat()
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun saveSpeedTests(records: List<SpeedTestRecord>) {
        val arr = JSONArray()
        records.take(50).forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("timestampLabel", r.timestampLabel)
                    .put("serverLabel", r.serverLabel)
                    .put("downloadMbps", r.downloadMbps.toDouble())
                    .put("uploadMbps", r.uploadMbps.toDouble())
                    .put("latencyMs", r.latencyMs.toDouble())
                    .put("availabilityPercent", r.availabilityPercent.toDouble())
            )
        }
        prefs?.edit()?.putString(speedsKey, arr.toString())?.apply()
    }

    fun loadAdoptedBeacons(): List<MeshNodeItem> {
        val raw = prefs?.getString(beaconsKey, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        MeshNodeItem(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            ip = o.optString("ip"),
                            mac = o.optString("mac"),
                            role = o.optString("role", "Adopted AP"),
                            model = o.optString("model"),
                            version = o.optString("version"),
                            online = o.optBoolean("online", false),
                            backhaul = o.optString("backhaul", "Ethernet")
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun saveAdoptedBeacons(nodes: List<MeshNodeItem>) {
        val arr = JSONArray()
        nodes.forEach { n ->
            arr.put(
                JSONObject()
                    .put("id", n.id)
                    .put("name", n.name)
                    .put("ip", n.ip)
                    .put("mac", n.mac)
                    .put("role", n.role)
                    .put("model", n.model)
                    .put("version", n.version)
                    .put("online", n.online)
                    .put("backhaul", n.backhaul)
            )
        }
        prefs?.edit()?.putString(beaconsKey, arr.toString())?.apply()
    }

    fun loadParentalRules(): Map<String, DeviceParentalRule> {
        val raw = prefs?.getString(parentalKey, null) ?: return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            buildMap {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val mac = o.optString("mac").uppercase()
                    if (mac.isNotBlank()) {
                        put(
                            mac,
                            DeviceParentalRule(
                                mac = mac,
                                paused = o.optBoolean("paused", false),
                                scheduleEnabled = o.optBoolean("scheduleEnabled", false),
                                daysCsv = o.optString("daysCsv", "Mon,Tue,Wed,Thu,Fri"),
                                fromTime = o.optString("fromTime", "22:00"),
                                toTime = o.optString("toTime", "07:00"),
                                downLimitMbps = o.optInt("downLimitMbps", 0),
                                upLimitMbps = o.optInt("upLimitMbps", 0)
                            )
                        )
                    }
                }
            }
        }.getOrElse { emptyMap() }
    }

    fun saveParentalRules(rules: Map<String, DeviceParentalRule>) {
        val arr = JSONArray()
        rules.values.forEach { r ->
            arr.put(
                JSONObject()
                    .put("mac", r.mac)
                    .put("paused", r.paused)
                    .put("scheduleEnabled", r.scheduleEnabled)
                    .put("daysCsv", r.daysCsv)
                    .put("fromTime", r.fromTime)
                    .put("toTime", r.toTime)
                    .put("downLimitMbps", r.downLimitMbps)
                    .put("upLimitMbps", r.upLimitMbps)
            )
        }
        prefs?.edit()?.putString(parentalKey, arr.toString())?.apply()
    }
}
