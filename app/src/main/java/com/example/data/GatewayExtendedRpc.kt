package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Extended live router operations covering DNS/DHCP, WAN/DDNS, VLANs, Mesh (802.11r/k/v/usteer),
 * VPN (WireGuard/OpenVPN/Tailscale), Software updates, LEDs, AdGuard Home check, and Speed test.
 */
class GatewayExtendedRpc(private val rpc: GatewayRpcClient) {

    suspend fun fetchDnsDhcpConfig(session: ActiveGatewaySession): Result<DnsConfigState> = withContext(Dispatchers.IO) {
        val res = rpc.callObject(session, "uci", "get", JSONObject().put("config", "dhcp"))
            ?: return@withContext Result.failure(IOException("Unable to read DHCP/DNS configuration."))
        val vals = res.optJSONObject("values") ?: return@withContext Result.success(DnsConfigState())
        var dnsSec = ""; var domain = "lan"; var local = "/lan/"; var rebind = true; var dn = true; var lq = true; var auth = true
        val forwarders = mutableListOf<String>()
        var dhcpSec = "lan"; var start = "100"; var limit = "150"; var lease = "12h"; var dhcpOn = true

        val keys = vals.keys()
        while (keys.hasNext()) {
            val k = keys.next(); val obj = vals.optJSONObject(k) ?: continue
            when (obj.optString(".type")) {
                "dnsmasq" -> {
                    dnsSec = k
                    domain = obj.optString("domain", "lan")
                    local = obj.optString("local", "/lan/")
                    rebind = obj.optString("rebind_protection", "1") == "1"
                    dn = obj.optString("domainneeded", "1") == "1"
                    lq = obj.optString("localise_queries", "1") == "1"
                    auth = obj.optString("authoritative", "1") == "1"
                    when (val srv = obj.opt("server")) {
                        is JSONArray -> for (i in 0 until srv.length()) forwarders.add(srv.optString(i))
                        is String -> if (srv.isNotBlank()) forwarders.add(srv)
                    }
                }
                "dhcp" -> if (obj.optString("interface") == "lan" || k == "lan") {
                    dhcpSec = k
                    start = obj.optString("start", "100")
                    limit = obj.optString("limit", "150")
                    lease = obj.optString("leasetime", "12h")
                    dhcpOn = obj.optString("ignore", "0") != "1"
                }
            }
        }
        Result.success(DnsConfigState(dnsSec, domain, local, rebind, dn, lq, auth, forwarders, dhcpSec, start, limit, lease, dhcpOn))
    }

    suspend fun saveDnsConfig(session: ActiveGatewaySession, state: DnsConfigState): Boolean = withContext(Dispatchers.IO) {
        if (state.section.isBlank()) return@withContext false
        val vals = JSONObject()
            .put("domain", state.domain.trim().ifBlank { "lan" })
            .put("local", state.local.trim().ifBlank { "/lan/" })
            .put("rebind_protection", if (state.rebindProtection) "1" else "0")
            .put("domainneeded", if (state.domainNeeded) "1" else "0")
            .put("localise_queries", if (state.localiseQueries) "1" else "0")
            .put("authoritative", if (state.authoritative) "1" else "0")
        val srvArr = JSONArray()
        state.forwarders.map { it.trim() }.filter { it.isNotBlank() && rpc.isValidHostOrIp(it) }.forEach { srvArr.put(it) }
        vals.put("server", srvArr)
        val ok = rpc.callObject(session, "uci", "set", JSONObject().put("config", "dhcp").put("section", state.section).put("values", vals)) != null
        if (ok) rpc.commitAndReload(session, "dhcp")
        ok
    }

    suspend fun saveDhcpPool(session: ActiveGatewaySession, section: String, start: String, limit: String, lease: String, enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        val vals = JSONObject()
            .put("start", start.trim().ifBlank { "100" })
            .put("limit", limit.trim().ifBlank { "150" })
            .put("leasetime", lease.trim().ifBlank { "12h" })
            .put("ignore", if (enabled) "0" else "1")
        val ok = rpc.callObject(session, "uci", "set", JSONObject().put("config", "dhcp").put("section", section).put("values", vals)) != null
        if (ok) rpc.commitAndReload(session, "dhcp")
        ok
    }

    suspend fun fetchWanAndDdns(session: ActiveGatewaySession, snap: LiveRouterSnapshot?): WanConfigState = withContext(Dispatchers.IO) {
        val wanIf = snap?.interfaces?.firstOrNull { it.name == "wan" }
        val wan6If = snap?.interfaces?.firstOrNull { it.name == "wan6" }
        val wan2If = snap?.interfaces?.firstOrNull { it.name == "wanb" || it.name == "wan2" }
        val ddnsRes = rpc.callObject(session, "uci", "get", JSONObject().put("config", "ddns"))
        val ddnsList = mutableListOf<DdnsServiceItem>()
        val dVals = ddnsRes?.optJSONObject("values")
        if (dVals != null) {
            val keys = dVals.keys()
            while (keys.hasNext()) {
                val k = keys.next(); val obj = dVals.optJSONObject(k) ?: continue
                if (obj.optString(".type") == "service") {
                    ddnsList.add(
                        DdnsServiceItem(
                            section = k,
                            serviceName = obj.optString("service_name").ifBlank { obj.optString("lookup_host") },
                            domain = obj.optString("domain").ifBlank { obj.optString("lookup_host") },
                            enabled = obj.optString("enabled", "0") == "1",
                            interfaceName = obj.optString("interface", "wan")
                        )
                    )
                }
            }
        }
        WanConfigState(
            wanSection = "wan",
            proto = wanIf?.proto ?: "dhcp",
            device = wanIf?.device.orEmpty(),
            publicIp = wanIf?.ipv4?.substringBefore("/").orEmpty(),
            ipv6Enabled = wan6If != null && wan6If.up,
            dualWanDetected = wan2If != null,
            secondaryWanName = wan2If?.name.orEmpty(),
            secondaryWanUp = wan2If?.up ?: false,
            ddnsServices = ddnsList
        )
    }

    suspend fun lookupPublicIp(session: ActiveGatewaySession): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("https://api.ipify.org").get().build()
            rpc.buildClient(false).newCall(req).execute().use { resp ->
                val text = resp.body?.string()?.trim().orEmpty()
                if (resp.isSuccessful && text.isNotBlank()) return@withContext Result.success(text)
            }
        }
        val exec = rpc.execFirstAvailable(session, listOf("/usr/bin/curl", "/bin/wget"), listOf("-s", "https://api.ipify.org"), longTimeout = false)
        val ip = exec?.optString("stdout")?.trim().orEmpty()
        if (ip.isNotBlank()) Result.success(ip) else Result.failure(IOException("Unable to look up public IP."))
    }

    suspend fun createWifiNetwork(
        session: ActiveGatewaySession,
        radioName: String,
        ssid: String,
        encryption: String,
        password: String,
        network: String,
        isolate: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        val vals = JSONObject()
            .put("device", radioName.ifBlank { "radio0" })
            .put("mode", "ap")
            .put("ssid", ssid.trim())
            .put("network", network)
            .put("encryption", encryption)
            .put("isolate", if (isolate) "1" else "0")
            .put("disabled", "0")
        if (password.isNotBlank() && encryption != "none") vals.put("key", password)
        val ok = rpc.callObject(session, "uci", "add", JSONObject().put("config", "wireless").put("type", "wifi-iface").put("values", vals)) != null
        if (ok) {
            rpc.callObject(session, "uci", "commit", JSONObject().put("config", "wireless"))
            rpc.callObject(session, "network", "reload", JSONObject())
        }
        ok
    }

    suspend fun deleteWifiSection(session: ActiveGatewaySession, section: String): Boolean = withContext(Dispatchers.IO) {
        val ok = rpc.callObject(session, "uci", "delete", JSONObject().put("config", "wireless").put("section", section)) != null
        if (ok) {
            rpc.callObject(session, "uci", "commit", JSONObject().put("config", "wireless"))
            rpc.callObject(session, "network", "reload", JSONObject())
        }
        ok
    }

    suspend fun saveMeshRoaming(session: ActiveGatewaySession, radios: List<LiveWifiRadio>, r: Boolean, k: Boolean, v: Boolean): Boolean = withContext(Dispatchers.IO) {
        var any = false
        radios.forEach { radio ->
            val ok = rpc.callObject(
                session, "uci", "set",
                JSONObject().put("config", "wireless").put("section", radio.section).put(
                    "values",
                    JSONObject()
                        .put("ieee80211r", if (r) "1" else "0")
                        .put("ieee80211k", if (k) "1" else "0")
                        .put("ieee80211v", if (v) "1" else "0")
                )
            ) != null
            if (ok) any = true
        }
        if (any) {
            rpc.callObject(session, "uci", "commit", JSONObject().put("config", "wireless"))
            rpc.callObject(session, "network", "reload", JSONObject())
        }
        any
    }

    suspend fun fetchVlanSegments(session: ActiveGatewaySession, snap: LiveRouterSnapshot?): List<VlanSegmentItem> = withContext(Dispatchers.IO) {
        val out = mutableListOf<VlanSegmentItem>()
        snap?.interfaces?.forEach { iface ->
            val tag = Regex("\\.(\\d+)$").find(iface.device)?.groupValues?.get(1)?.toIntOrNull()
                ?: when {
                    iface.name.contains("guest", true) -> 10
                    iface.name.contains("iot", true) -> 20
                    iface.name.contains("kids", true) -> 30
                    iface.name.contains("cam", true) -> 40
                    iface.name.contains("srv", true) || iface.name.contains("server", true) -> 50
                    else -> 0
                }
            if (tag > 0 || (iface.name != "wan" && iface.name != "wan6" && iface.name != "lan")) {
                out.add(VlanSegmentItem(iface.name, iface.name.replaceFirstChar { it.uppercase() }, tag, iface.device, iface.ipv4, iface.proto, iface.up))
            }
        }
        out
    }

    suspend fun createVlanSegment(session: ActiveGatewaySession, name: String, tag: Int, subnetIp: String): Boolean = withContext(Dispatchers.IO) {
        val sec = name.lowercase().replace(Regex("[^a-z0-9_]"), "_").ifBlank { "vlan_$tag" }
        val vals = JSONObject()
            .put("proto", "static")
            .put("device", "br-lan.$tag")
            .put("ipaddr", subnetIp.trim())
            .put("netmask", "255.255.255.0")
        val ok = rpc.callObject(session, "uci", "add", JSONObject().put("config", "network").put("type", "interface").put("name", sec).put("values", vals)) != null
        if (ok) {
            rpc.commitAndReload(session, "network")
            rpc.callObject(session, "network", "reload", JSONObject())
        }
        ok
    }

    suspend fun deleteVlanSegment(session: ActiveGatewaySession, section: String): Boolean = withContext(Dispatchers.IO) {
        val ok = rpc.callObject(session, "uci", "delete", JSONObject().put("config", "network").put("section", section)) != null
        if (ok) {
            rpc.commitAndReload(session, "network")
            rpc.callObject(session, "network", "reload", JSONObject())
        }
        ok
    }

    suspend fun setParentalFirewallSchedule(
        session: ActiveGatewaySession,
        mac: String,
        name: String,
        enabled: Boolean,
        fromTime: String,
        toTime: String,
        daysCsv: String
    ): Boolean = withContext(Dispatchers.IO) {
        val sec = "bt_parental_${mac.replace(":", "").lowercase()}"
        if (!enabled) {
            val del = rpc.callObject(session, "uci", "delete", JSONObject().put("config", "firewall").put("section", sec)) != null
            if (del) rpc.commitAndReload(session, "firewall")
            return@withContext del
        }
        val weekdays = daysCsv.split(",").map { it.trim().take(3) }.filter { it.isNotBlank() }.joinToString(" ")
        val vals = JSONObject()
            .put("name", "Bedtime $name")
            .put("src", "lan")
            .put("dest", "wan")
            .put("src_mac", mac.uppercase())
            .put("start_time", fromTime)
            .put("stop_time", toTime)
            .put("weekdays", weekdays)
            .put("target", "REJECT")
            .put("enabled", "1")
        rpc.callObject(session, "uci", "delete", JSONObject().put("config", "firewall").put("section", sec))
        val ok = rpc.callObject(session, "uci", "add", JSONObject().put("config", "firewall").put("type", "rule").put("name", sec).put("values", vals)) != null
        if (ok) rpc.commitAndReload(session, "firewall")
        ok
    }

    suspend fun fetchVpnState(session: ActiveGatewaySession): VpnFullState = withContext(Dispatchers.IO) {
        val ifaces = mutableListOf<VpnInterfaceItem>()
        val netRes = rpc.callObject(session, "uci", "get", JSONObject().put("config", "network"))
        val netVals = netRes?.optJSONObject("values")
        var wgFound = false
        if (netVals != null) {
            val keys = netVals.keys()
            while (keys.hasNext()) {
                val k = keys.next(); val obj = netVals.optJSONObject(k) ?: continue
                if (obj.optString("proto") == "wireguard") {
                    wgFound = true
                    val addrs = buildString {
                        when (val a = obj.opt("addresses")) {
                            is JSONArray -> for (i in 0 until a.length()) { if (i > 0) append(", "); append(a.optString(i)) }
                            is String -> append(a)
                        }
                    }
                    ifaces.add(VpnInterfaceItem(k, "WireGuard", true, addrs, obj.optString("listen_port")))
                }
            }
        }
        val ovpnRes = rpc.callObject(session, "uci", "get", JSONObject().put("config", "openvpn"))
        val ovpnFound = ovpnRes?.optJSONObject("values") != null
        if (ovpnFound) {
            val oVals = ovpnRes?.optJSONObject("values")
            oVals?.keys()?.forEach { k ->
                val obj = oVals.optJSONObject(k) ?: return@forEach
                if (obj.optString(".type") == "openvpn") {
                    ifaces.add(VpnInterfaceItem(k, "OpenVPN", obj.optString("enabled", "0") == "1", obj.optString("server"), obj.optString("port")))
                }
            }
        }
        var tsInstalled = false; var tsRunning = false; var tsIp = ""; var tsHost = ""
        val tsExec = rpc.execFirstAvailable(session, listOf("/usr/bin/tailscale", "/usr/sbin/tailscale", "tailscale"), listOf("status", "--json"), longTimeout = false)
        if (tsExec != null) {
            val raw = tsExec.optString("stdout")
            if (raw.startsWith("{")) {
                tsInstalled = true
                runCatching {
                    val o = JSONObject(raw)
                    tsRunning = o.optString("BackendState") == "Running"
                    val self = o.optJSONObject("Self")
                    tsHost = self?.optString("HostName").orEmpty()
                    tsIp = self?.optJSONArray("TailscaleIPs")?.optString(0).orEmpty()
                }
            }
        }
        VpnFullState(ifaces, tsInstalled, tsRunning, tsIp, tsHost, wgFound, ovpnFound)
    }

    suspend fun fetchUpdatesState(session: ActiveGatewaySession, snap: LiveRouterSnapshot?): PackageUpdatesState = withContext(Dispatchers.IO) {
        val upgRes = rpc.execFirstAvailable(session, listOf("/bin/opkg", "/usr/bin/opkg", "opkg"), listOf("list-upgradable"), longTimeout = true)
        val upgradable = upgRes?.optString("stdout")?.lines()?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
        val instRes = rpc.execFirstAvailable(session, listOf("/bin/opkg", "/usr/bin/opkg", "opkg"), listOf("list-installed"), longTimeout = true)
        val instCount = instRes?.optString("stdout")?.lines()?.count { it.isNotBlank() } ?: 0
        val stamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        PackageUpdatesState(
            target = snap?.releaseTarget.orEmpty(),
            storage = snap?.storage ?: StorageMetrics(),
            upgradablePackages = upgradable,
            installedCount = instCount,
            lastCheckedLabel = stamp,
            error = if (upgRes == null) "Package manager unavailable on this router." else null
        )
    }

    suspend fun refreshPackageFeeds(session: ActiveGatewaySession): Boolean = withContext(Dispatchers.IO) {
        val res = rpc.execFirstAvailable(session, listOf("/bin/opkg", "/usr/bin/opkg", "opkg"), listOf("update"), longTimeout = true)
        res != null && res.optInt("code", -1) == 0
    }

    suspend fun fetchLedState(session: ActiveGatewaySession): LedState = withContext(Dispatchers.IO) {
        val listRes = rpc.execFirstAvailable(session, listOf("/bin/ls", "ls"), listOf("/sys/class/leds"), longTimeout = false)
        val sysfsList = listRes?.optString("stdout")?.lines()?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
        val rules = mutableListOf<LedRuleItem>()
        val sysRes = rpc.callObject(session, "uci", "get", JSONObject().put("config", "system"))
        val vals = sysRes?.optJSONObject("values")
        if (vals != null) {
            vals.keys().forEach { k ->
                val o = vals.optJSONObject(k) ?: return@forEach
                if (o.optString(".type") == "led") {
                    rules.add(
                        LedRuleItem(
                            section = k, name = o.optString("name", k), sysfs = o.optString("sysfs"),
                            trigger = o.optString("trigger", "none"), dev = o.optString("dev"),
                            mode = o.optString("mode"), delayOnMs = o.optString("delayon"),
                            delayOffMs = o.optString("delayoff"), defaultOn = o.optString("default", "0") == "1"
                        )
                    )
                }
            }
        }
        LedState(sysfsList, rules)
    }

    suspend fun saveLedRule(session: ActiveGatewaySession, rule: LedRuleItem, isNew: Boolean): Boolean = withContext(Dispatchers.IO) {
        val vals = JSONObject()
            .put("name", rule.name.ifBlank { rule.sysfs })
            .put("sysfs", rule.sysfs)
            .put("trigger", rule.trigger.ifBlank { "none" })
            .put("default", if (rule.defaultOn) "1" else "0")
        if (rule.dev.isNotBlank()) vals.put("dev", rule.dev)
        if (rule.mode.isNotBlank()) vals.put("mode", rule.mode)
        if (rule.delayOnMs.isNotBlank()) vals.put("delayon", rule.delayOnMs)
        if (rule.delayOffMs.isNotBlank()) vals.put("delayoff", rule.delayOffMs)
        val res = if (isNew) {
            rpc.callObject(session, "uci", "add", JSONObject().put("config", "system").put("type", "led").put("values", vals))
        } else {
            rpc.callObject(session, "uci", "set", JSONObject().put("config", "system").put("section", rule.section).put("values", vals))
        }
        if (res != null) rpc.commitAndReload(session, "system")
        res != null
    }

    suspend fun deleteLedRule(session: ActiveGatewaySession, section: String): Boolean = withContext(Dispatchers.IO) {
        val ok = rpc.callObject(session, "uci", "delete", JSONObject().put("config", "system").put("section", section)) != null
        if (ok) rpc.commitAndReload(session, "system")
        ok
    }

    suspend fun checkAdGuardHome(url: String): AdGuardStatusState = withContext(Dispatchers.IO) {
        val clean = url.trim().let { if (it.startsWith("http://") || it.startsWith("https://")) it else "http://$it" }
        val start = System.currentTimeMillis()
        try {
            val req = Request.Builder().url(clean).get().build()
            rpc.buildClient(trustSelfSigned = true).newCall(req).execute().use { resp ->
                val ms = System.currentTimeMillis() - start
                val ok = resp.code in 200..499
                AdGuardStatusState(
                    url = clean, reachable = ok, statusCode = resp.code, latencyMs = ms,
                    protectionLabel = if (ok) "Console Reachable (${resp.code})" else "HTTP ${resp.code}"
                )
            }
        } catch (e: Exception) {
            AdGuardStatusState(
                url = clean, reachable = false, statusCode = 0, latencyMs = 0L,
                protectionLabel = "Unreachable", error = e.localizedMessage ?: "Connection failed"
            )
        }
    }

    suspend fun runRealSpeedTest(serverUrl: String, serverLabel: String): Result<SpeedTestRecord> = withContext(Dispatchers.IO) {
        try {
            val client = rpc.buildClient(trustSelfSigned = false, longTimeout = true)
            val dlUrl = "$serverUrl/__down?bytes=5000000"
            val t0 = System.nanoTime()
            val reqDl = Request.Builder().url(dlUrl).get().build()
            var dlBytes = 0L
            client.newCall(reqDl).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IOException("Speed test server returned HTTP ${resp.code}"))
                dlBytes = resp.body?.bytes()?.size?.toLong() ?: 0L
            }
            val dlSecs = ((System.nanoTime() - t0) / 1_000_000_000.0).coerceAtLeast(0.05)
            val dlMbps = ((dlBytes * 8.0) / (dlSecs * 1_000_000.0)).toFloat()

            val payload = ByteArray(1_000_000)
            val t1 = System.nanoTime()
            val reqUl = Request.Builder().url("$serverUrl/__up").post(payload.toRequestBody("application/octet-stream".toMediaType())).build()
            var ulOk = false
            client.newCall(reqUl).execute().use { resp -> ulOk = resp.isSuccessful }
            val ulSecs = ((System.nanoTime() - t1) / 1_000_000_000.0).coerceAtLeast(0.05)
            val ulMbps = if (ulOk) ((payload.size * 8.0) / (ulSecs * 1_000_000.0)).toFloat() else 0f

            val tLat = System.nanoTime()
            client.newCall(Request.Builder().url("$serverUrl/__down?bytes=1").get().build()).execute().close()
            val latMs = ((System.nanoTime() - tLat) / 1_000_000.0).toFloat()

            val stamp = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())
            Result.success(SpeedTestRecord("spd-${System.currentTimeMillis()}", stamp, serverLabel, dlMbps, ulMbps, latMs, 100f))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun rollbackUciField(session: ActiveGatewaySession, entry: ChangeAuditEntry): Boolean = withContext(Dispatchers.IO) {
        if (entry.configPackage.isBlank() || entry.section.isBlank() || entry.field.isBlank()) return@withContext false
        val ok = rpc.callObject(
            session, "uci", "set",
            JSONObject().put("config", entry.configPackage).put("section", entry.section)
                .put("values", JSONObject().put(entry.field, entry.previousValue))
        ) != null
        if (ok) rpc.commitAndReload(session, entry.configPackage)
        ok
    }
}
