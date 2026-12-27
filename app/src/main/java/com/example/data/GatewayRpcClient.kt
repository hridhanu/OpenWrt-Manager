package com.example.data

import android.annotation.SuppressLint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLException
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import kotlin.math.roundToInt

data class ParsedRouterAddress(val host: String, val port: Int, val useHttps: Boolean)

data class GatewayProfile(
    val label: String = "",
    val host: String = "",
    val port: Int = 80,
    val useHttps: Boolean = false,
    val trustSelfSigned: Boolean = false,
    val username: String = "root",
    val fallbackAddress: String = ""
) {
    val displayTitle: String
        get() = label.trim().ifBlank { host.trim().ifBlank { "Router" } }

    val formattedAddress: String
        get() {
            val clean = host.trim()
            if (clean.isEmpty()) return ""
            val defaultPort = if (useHttps) 443 else 80
            val scheme = if (useHttps) "https://" else ""
            return if (port == defaultPort) "$scheme$clean" else "$scheme$clean:$port"
        }

    val baseUrl: String
        get() {
            val scheme = if (useHttps) "https" else "http"
            val cleanHost = host.trim().removePrefix("http://").removePrefix("https://").substringBefore("/")
            val hostPart = if (cleanHost.contains(":") && !cleanHost.startsWith("[")) "[$cleanHost]" else cleanHost
            val defaultPort = if (useHttps) 443 else 80
            return if (port == defaultPort) "$scheme://$hostPart" else "$scheme://$hostPart:$port"
        }
}

data class ActiveGatewaySession(
    val profile: GatewayProfile,
    val rpcToken: String,
    val connectedAddress: String = profile.baseUrl,
    val connectedAtMs: Long = System.currentTimeMillis()
)

sealed class RpcConnectResult {
    data class Success(val session: ActiveGatewaySession, val boardTitle: String) : RpcConnectResult()
    data class Error(
        val message: String,
        val isAuthFailure: Boolean = false,
        val isSslError: Boolean = false,
        val failedProfile: GatewayProfile? = null
    ) : RpcConnectResult()
}

data class LiveNetworkInterface(
    val name: String,
    val up: Boolean,
    val pending: Boolean,
    val proto: String,
    val device: String,
    val ipv4: String,
    val ipv6: String,
    val gateway: String,
    val dnsServers: List<String>,
    val uptimeSeconds: Long,
    val rxBytes: Long,
    val txBytes: Long,
    val rxPackets: Long,
    val txPackets: Long,
    val mac: String,
    val mtu: Int
)

data class LiveWifiRadio(
    val section: String,
    val radioName: String,
    val ifname: String,
    val ssid: String,
    val bandLabel: String,
    val channel: Int,
    val frequencyMhz: Int,
    val txPowerDbm: Int,
    val signalDbm: Int?,
    val noiseDbm: Int?,
    val bitrateKbps: Int,
    val encryption: String,
    val bssid: String,
    val associations: Int,
    val up: Boolean,
    val disabled: Boolean,
    val hidden: Boolean,
    val isolate: Boolean,
    val country: String,
    val htmode: String,
    val availableHtmodes: List<String>,
    val hardwareName: String,
    val ieee80211r: Boolean = false,
    val ieee80211k: Boolean = false,
    val ieee80211v: Boolean = false
)

data class LiveClient(
    val mac: String,
    val name: String,
    val ip: String,
    val ipv6: String = "",
    val isWireless: Boolean,
    val bandLabel: String,
    val radioInterface: String,
    val ssid: String,
    val signalDbm: Int?,
    val noiseDbm: Int?,
    val rxBytes: Long,
    val txBytes: Long,
    val rxRateKbps: Int,
    val txRateKbps: Int,
    val connectedSeconds: Long,
    val leaseExpiryEpoch: Long?,
    val isStaticIp: Boolean,
    val staticLeaseSection: String?,
    val isBlocked: Boolean,
    val blockRuleSection: String?,
    val isOnline: Boolean
)

data class LiveRouterSnapshot(
    val hostname: String,
    val model: String,
    val releaseVersion: String,
    val releaseTarget: String,
    val kernelVersion: String,
    val boardName: String,
    val uptimeSeconds: Long,
    val uptimeLabel: String,
    val cpuLoadPercent: Int,
    val loadAvg1m: Double,
    val loadAvg5m: Double,
    val loadAvg15m: Double,
    val ramUsedPercent: Int,
    val ramUsedMb: Int,
    val ramTotalMb: Int,
    val storage: StorageMetrics,
    val interfaces: List<LiveNetworkInterface>,
    val radios: List<LiveWifiRadio>,
    val clients: List<LiveClient>,
    val totalRxBytes: Long,
    val totalTxBytes: Long,
    val temperatureC: Int?,
    val serverEpochSec: Long,
    val fwActive: Boolean,
    val activeConnections: Int,
    val routes: List<RouteEntryItem> = emptyList()
)

data class RealPingLine(val seq: Int, val host: String, val rttMs: Float, val ttl: Int)

data class WifiScanEntry(
    val ssid: String,
    val bssid: String,
    val band: String,
    val channel: Int,
    val signalDbm: Int,
    val encryption: String,
    val device: String
)

data class RouterLogEntry(
    val id: Int,
    val severity: String,
    val source: String,
    val message: String,
    val isKernel: Boolean = false
)

data class FirewallZoneItem(
    val id: String,
    val name: String,
    val input: String,
    val output: String,
    val forward: String,
    val networks: List<String>
)

data class FirewallRuleItem(
    val id: String,
    val name: String,
    val type: String,
    val src: String,
    val dest: String,
    val proto: String,
    val srcPort: String,
    val destIp: String,
    val destPort: String,
    val srcMac: String,
    val target: String,
    val enabled: Boolean
)

data class FirewallState(
    val zones: List<FirewallZoneItem>,
    val forwardings: List<Pair<String, String>>,
    val rules: List<FirewallRuleItem>,
    val forwards: List<FirewallRuleItem>,
    val flowOffloading: Boolean
)

data class SqQueueConfig(
    val section: String,
    val enabled: Boolean,
    val interfaceName: String,
    val downloadKbps: Int,
    val uploadKbps: Int,
    val qdisc: String,
    val script: String,
    val modeName: String,
    val isNewSection: Boolean = false
)

data class SystemSettingsState(
    val section: String,
    val hostname: String,
    val description: String,
    val timezone: String,
    val zonename: String
)

/**
 * Direct LAN JSON-RPC client for real router administration over HTTP/HTTPS.
 * Credentials and session tokens stay strictly in memory and are never persisted or logged.
 */
class GatewayRpcClient {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val reqId = AtomicInteger(1)
    internal val safeHostRegex = Regex("^[a-zA-Z0-9.:\\[\\]-]+$")
    private val ipv4Regex = Regex("^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$")
    internal val macRegex = Regex("^([0-9A-F]{2}:){5}[0-9A-F]{2}$")

    private val defaultClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()

    private val diagClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    @SuppressLint("CustomX509TrustManager", "TrustAllX509TrustManager")
    internal fun buildClient(trustSelfSigned: Boolean, longTimeout: Boolean = false): OkHttpClient {
        val base = if (longTimeout) diagClient else defaultClient
        if (!trustSelfSigned) return base
        val trustAll = arrayOf<TrustManager>(
            object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = Unit
                override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) = Unit
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            }
        )
        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(null, trustAll, SecureRandom())
        return base.newBuilder()
            .sslSocketFactory(sslContext.socketFactory, trustAll[0] as X509TrustManager)
            .hostnameVerifier { _, _ -> true }
            .build()
    }

    fun parseRouterAddress(rawInput: String, defaultHttps: Boolean = false): ParsedRouterAddress? {
        var input = rawInput.trim()
        if (input.isEmpty()) return null
        var useHttps = defaultHttps
        when {
            input.startsWith("https://", ignoreCase = true) -> { useHttps = true; input = input.substring(8) }
            input.startsWith("http://", ignoreCase = true) -> { useHttps = false; input = input.substring(7) }
        }
        input = input.substringBefore("/").substringBefore("?").trim()
        if (input.isEmpty()) return null

        var host = input
        var port = if (useHttps) 443 else 80
        if (input.startsWith("[")) {
            val endBracket = input.indexOf(']')
            if (endBracket <= 1) return null
            host = input.substring(1, endBracket)
            val rest = input.substring(endBracket + 1)
            if (rest.startsWith(":")) port = rest.substring(1).toIntOrNull() ?: return null
        } else {
            val colonIdx = input.lastIndexOf(':')
            if (colonIdx > 0 && input.indexOf(':') == colonIdx) {
                port = input.substring(colonIdx + 1).toIntOrNull() ?: return null
                host = input.substring(0, colonIdx)
            }
        }
        if (port !in 1..65535 || host.isEmpty() || host.length > 253 || !safeHostRegex.matches(host)) return null
        return ParsedRouterAddress(host = host, port = port, useHttps = useHttps)
    }

    fun isValidHostOrIp(raw: String): Boolean {
        val clean = raw.trim()
        return clean.isNotEmpty() && clean.length <= 253 && safeHostRegex.matches(clean)
    }

    fun isValidIpv4(raw: String): Boolean = ipv4Regex.matches(raw.trim())

    suspend fun loginWithFallback(profile: GatewayProfile, password: String): RpcConnectResult = withContext(Dispatchers.IO) {
        val primary = loginSingle(profile, password)
        if (primary is RpcConnectResult.Success) return@withContext primary
        if (primary is RpcConnectResult.Error && (primary.isAuthFailure || primary.isSslError)) return@withContext primary
        val fallbackRaw = profile.fallbackAddress.trim()
        if (fallbackRaw.isNotEmpty()) {
            val parsed = parseRouterAddress(fallbackRaw, defaultHttps = profile.useHttps)
            if (parsed != null) {
                val fb = loginSingle(profile.copy(host = parsed.host, port = parsed.port, useHttps = parsed.useHttps), password)
                if (fb is RpcConnectResult.Success) return@withContext fb
                if (fb is RpcConnectResult.Error && (fb.isAuthFailure || fb.isSslError)) return@withContext fb
            }
        }
        primary
    }

    private fun loginSingle(profile: GatewayProfile, password: String): RpcConnectResult {
        if (!isValidHostOrIp(profile.host)) return RpcConnectResult.Error("Enter a valid router address (e.g. 192.168.1.1).")
        if (profile.port !in 1..65535) return RpcConnectResult.Error("Port must be between 1 and 65535.")
        val params = JSONArray()
            .put("00000000000000000000000000000000")
            .put("session")
            .put("login")
            .put(JSONObject().put("username", profile.username.trim()).put("password", password))
        val (root, err, isSsl) = postJsonRpc(profile, params, longTimeout = false)
        if (err != null) return RpcConnectResult.Error(err, isSslError = isSsl, failedProfile = if (isSsl) profile else null)
        val resultArr = root?.optJSONArray("result")
        if (resultArr == null || resultArr.length() == 0) {
            val rpcErr = root?.optJSONObject("error")?.optString("message")
            return RpcConnectResult.Error(if (!rpcErr.isNullOrBlank()) "Router refused request: $rpcErr" else "Unexpected response from ${profile.baseUrl}.")
        }
        val code = resultArr.optInt(0, -1)
        if (code == 6) return RpcConnectResult.Error("Invalid username or password.", isAuthFailure = true)
        if (code != 0) return RpcConnectResult.Error("Sign in failed (code $code). Check your router credentials.")
        val token = resultArr.optJSONObject(1)?.optString("ubus_rpc_session").orEmpty()
        if (token.isBlank()) return RpcConnectResult.Error("Router returned an empty session token.")
        val session = ActiveGatewaySession(profile = profile, rpcToken = token, connectedAddress = profile.baseUrl)
        val board = callObject(session, "system", "board", JSONObject())
        val model = board?.optString("model").orEmpty().ifBlank { board?.optString("hostname").orEmpty() }
        return RpcConnectResult.Success(session, model.ifBlank { profile.host })
    }

    suspend fun logout(session: ActiveGatewaySession) = withContext(Dispatchers.IO) {
        callObject(session, "session", "destroy", JSONObject())
    }

    suspend fun fetchLiveSnapshot(session: ActiveGatewaySession): Result<LiveRouterSnapshot> = withContext(Dispatchers.IO) {
        try {
            val board = callObject(session, "system", "board", JSONObject())
                ?: return@withContext Result.failure(IOException("Unable to reach router status service."))
            val info = callObject(session, "system", "info", JSONObject()) ?: JSONObject()
            val netDump = callObject(session, "network.interface", "dump", JSONObject())
            val devDump = callObject(session, "network.device", "status", JSONObject())
            val wirelessStatus = callObject(session, "network.wireless", "status", JSONObject())
                ?: callObject(session, "luci-rpc", "getWirelessDevices", JSONObject())
            val dhcpRpc = callObject(session, "luci-rpc", "getDHCPLeases", JSONObject())
            val hostHints = callObject(session, "luci-rpc", "getHostHints", JSONObject())
            val dhcpUci = callObject(session, "uci", "get", JSONObject().put("config", "dhcp"))
            val fwUci = callObject(session, "uci", "get", JSONObject().put("config", "firewall"))

            val hostname = board.optString("hostname").ifBlank { session.profile.displayTitle }
            val model = board.optString("model").ifBlank { board.optString("board_name").ifBlank { hostname } }
            val boardName = board.optString("board_name")
            val kernel = board.optString("kernel")
            val releaseObj = board.optJSONObject("release")
            val version = releaseObj?.optString("version")?.takeIf { it.isNotBlank() } ?: "—"
            val target = releaseObj?.optString("target").orEmpty()

            val uptimeSec = info.optLong("uptime", 0L)
            val serverEpoch = info.optLong("localtime", System.currentTimeMillis() / 1000L)
            val mem = info.optJSONObject("memory")
            val totalBytes = mem?.optLong("total", 0L) ?: 0L
            val freeBytes = mem?.optLong("free", 0L) ?: 0L
            val bufferedBytes = mem?.optLong("buffered", 0L) ?: 0L
            val cachedBytes = mem?.optLong("cached", 0L) ?: 0L
            val availBytes = mem?.optLong("available", freeBytes + bufferedBytes + cachedBytes)
                ?: (freeBytes + bufferedBytes + cachedBytes)
            val usedBytes = (totalBytes - availBytes).coerceAtLeast(0L)
            val ramPct = if (totalBytes > 0L) ((usedBytes * 100.0) / totalBytes).roundToInt().coerceIn(0, 100) else 0
            val ramTotalMb = (totalBytes / (1024L * 1024L)).toInt()
            val ramUsedMb = (usedBytes / (1024L * 1024L)).toInt()

            val loadArr = info.optJSONArray("load")
            fun normLoad(idx: Int): Double {
                val raw = loadArr?.optDouble(idx, 0.0) ?: 0.0
                return if (raw > 20.0) raw / 65536.0 else raw
            }
            val l1 = normLoad(0); val l5 = normLoad(1); val l15 = normLoad(2)
            val cpuPct = (l1 * 100.0).roundToInt().coerceIn(0, 100)

            // Parse device stats (both flat fields and nested statistics)
            data class DevStats(val rx: Long, val tx: Long, val rxPkt: Long, val txPkt: Long, val mac: String, val mtu: Int, val up: Boolean)
            val devStatsMap = mutableMapOf<String, DevStats>()
            if (devDump != null) {
                val keys = devDump.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val obj = devDump.optJSONObject(k) ?: continue
                    val st = obj.optJSONObject("statistics") ?: obj
                    devStatsMap[k] = DevStats(
                        rx = st.optLong("rx_bytes", 0L),
                        tx = st.optLong("tx_bytes", 0L),
                        rxPkt = st.optLong("rx_packets", 0L),
                        txPkt = st.optLong("tx_packets", 0L),
                        mac = obj.optString("mac").uppercase(),
                        mtu = obj.optInt("mtu", 0),
                        up = obj.optBoolean("up", true)
                    )
                }
            }

            // Logical interfaces & routes
            val interfaces = mutableListOf<LiveNetworkInterface>()
            val routeList = mutableListOf<RouteEntryItem>()
            var totalRx = 0L; var totalTx = 0L
            val countedDevices = mutableSetOf<String>()

            val ifacesArr = netDump?.optJSONArray("interface")
            if (ifacesArr != null) {
                for (i in 0 until ifacesArr.length()) {
                    val obj = ifacesArr.optJSONObject(i) ?: continue
                    val name = obj.optString("interface")
                    if (name.isBlank() || name == "loopback") continue
                    val up = obj.optBoolean("up", false)
                    val pending = obj.optBoolean("pending", false)
                    val proto = obj.optString("proto")
                    val dev = obj.optString("l3_device").ifBlank { obj.optString("device") }
                    val v4Obj = obj.optJSONArray("ipv4-address")?.optJSONObject(0)
                    val ipv4 = if (v4Obj != null) {
                        val ip = v4Obj.optString("address"); val mask = v4Obj.optInt("mask", -1)
                        if (ip.isNotBlank() && mask >= 0) "$ip/$mask" else ip
                    } else ""
                    val v6Obj = obj.optJSONArray("ipv6-address")?.optJSONObject(0)
                    val ipv6 = if (v6Obj != null) {
                        val ip = v6Obj.optString("address"); val mask = v6Obj.optInt("mask", -1)
                        if (ip.isNotBlank() && mask >= 0) "$ip/$mask" else ip
                    } else ""
                    var gw = ""
                    val routes = obj.optJSONArray("route")
                    if (routes != null) {
                        for (r in 0 until routes.length()) {
                            val rt = routes.optJSONObject(r) ?: continue
                            val targetRt = rt.optString("target")
                            val maskRt = rt.optInt("mask", 0)
                            val hop = rt.optString("nexthop")
                            if (targetRt == "0.0.0.0") gw = hop
                            if (targetRt.isNotBlank()) {
                                routeList.add(RouteEntryItem("$targetRt/$maskRt", hop.ifBlank { "direct" }, dev.ifBlank { name }, rt.optString("metric", "0")))
                            }
                        }
                    }
                    val dnsList = buildList {
                        val dnsArr = obj.optJSONArray("dns-server")
                        if (dnsArr != null) for (d in 0 until dnsArr.length()) dnsArr.optString(d).takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                    val st = devStatsMap[dev] ?: devStatsMap[obj.optString("device")]
                    interfaces.add(
                        LiveNetworkInterface(
                            name = name, up = up, pending = pending, proto = proto,
                            device = dev.ifBlank { obj.optString("device") }, ipv4 = ipv4, ipv6 = ipv6,
                            gateway = gw, dnsServers = dnsList, uptimeSeconds = obj.optLong("uptime", 0L),
                            rxBytes = st?.rx ?: 0L, txBytes = st?.tx ?: 0L,
                            rxPackets = st?.rxPkt ?: 0L, txPackets = st?.txPkt ?: 0L,
                            mac = st?.mac.orEmpty(), mtu = st?.mtu ?: 0
                        )
                    )
                    if (name.startsWith("wan") && up && dev.isNotBlank() && countedDevices.add(dev) && st != null) {
                        totalRx += st.rx; totalTx += st.tx
                    }
                }
            }
            if (totalRx == 0L && totalTx == 0L) {
                val uplink = devStatsMap["eth0"] ?: devStatsMap["wan"] ?: devStatsMap["br-lan"]
                if (uplink != null) { totalRx = uplink.rx; totalTx = uplink.tx }
            }

            // Parse static leases
            val staticByMac = mutableMapOf<String, Pair<String, String>>()
            val dhcpVals = dhcpUci?.optJSONObject("values")
            if (dhcpVals != null) {
                val keys = dhcpVals.keys()
                while (keys.hasNext()) {
                    val sec = keys.next(); val obj = dhcpVals.optJSONObject(sec) ?: continue
                    if (obj.optString(".type") == "host") {
                        val macs = when (val raw = obj.opt("mac")) {
                            is JSONArray -> (0 until raw.length()).map { raw.optString(it).trim().uppercase() }
                            is String -> raw.split(" ", ",").map { it.trim().uppercase() }
                            else -> emptyList()
                        }
                        val nm = obj.optString("name")
                        macs.filter { it.isNotBlank() }.forEach { staticByMac[it] = sec to nm }
                    }
                }
            }

            // Parse firewall rules & active status
            val blockRuleByMac = mutableMapOf<String, String>()
            val fwVals = fwUci?.optJSONObject("values")
            val fwActive = fwVals != null
            if (fwVals != null) {
                val keys = fwVals.keys()
                while (keys.hasNext()) {
                    val sec = keys.next(); val obj = fwVals.optJSONObject(sec) ?: continue
                    if (obj.optString(".type") == "rule") {
                        val t = obj.optString("target"); val en = obj.optString("enabled", "1") != "0"
                        if (en && (t.equals("REJECT", true) || t.equals("DROP", true))) {
                            val macVal = obj.optString("src_mac").trim().uppercase()
                            if (macVal.isNotBlank()) blockRuleByMac[macVal] = sec
                        }
                    }
                }
            }

            // MULTI-SOURCE WIRELESS RADIO & ASSOCIATED STATION DISCOVERY (fixes all-wired bug!)
            data class AssocStation(
                val mac: String, val bandLabel: String, val ifname: String, val ssid: String,
                val signalDbm: Int?, val noiseDbm: Int?, val rxBytes: Long, val txBytes: Long,
                val rxRateKbps: Int, val txRateKbps: Int, val connectedSec: Long
            )
            val radioList = mutableListOf<LiveWifiRadio>()
            val assocByMac = mutableMapOf<String, AssocStation>()
            val discoveredIfnames = mutableSetOf<String>()

            fun inferBand(bandRaw: String, freq: Int, ch: Int, nameHint: String): String {
                val n = nameHint.lowercase()
                return when {
                    bandRaw.contains("6") || freq >= 5900 || n.contains("6g") -> "6 GHz"
                    bandRaw.contains("5") || freq >= 4900 || ch > 14 || n.contains("5g") || n.contains("radio1") || n.contains("wlan1") || n.contains("phy1") -> "5 GHz"
                    else -> "2.4 GHz"
                }
            }

            fun collectStationsFromIfname(ifname: String, bandLabel: String, ssid: String): Int {
                if (ifname.isBlank()) return 0
                discoveredIfnames.add(ifname)
                var count = 0

                // Method 1: iwinfo assoclist
                val assoc = callObject(session, "iwinfo", "assoclist", JSONObject().put("device", ifname))
                val results = assoc?.optJSONArray("results")
                if (results != null && results.length() > 0) {
                    count = results.length()
                    for (c in 0 until results.length()) {
                        val st = results.optJSONObject(c) ?: continue
                        val mac = st.optString("mac").trim().uppercase()
                        if (mac.isBlank()) continue
                        assocByMac[mac] = AssocStation(
                            mac = mac, bandLabel = bandLabel, ifname = ifname, ssid = ssid,
                            signalDbm = if (st.has("signal")) st.optInt("signal") else null,
                            noiseDbm = if (st.has("noise")) st.optInt("noise") else null,
                            rxBytes = st.optLong("rx_bytes", 0L), txBytes = st.optLong("tx_bytes", 0L),
                            rxRateKbps = st.optJSONObject("rx")?.optInt("rate", 0) ?: 0,
                            txRateKbps = st.optJSONObject("tx")?.optInt("rate", 0) ?: 0,
                            connectedSec = st.optLong("connected_time", 0L)
                        )
                    }
                    return count
                }

                // Method 2: hostapd.<ifname> get_clients
                val hostapd = callObject(session, "hostapd.$ifname", "get_clients", JSONObject())
                val clientsObj = hostapd?.optJSONObject("clients")
                if (clientsObj != null) {
                    val cKeys = clientsObj.keys()
                    while (cKeys.hasNext()) {
                        val macRaw = cKeys.next()
                        val st = clientsObj.optJSONObject(macRaw) ?: continue
                        val mac = macRaw.trim().uppercase()
                        if (mac.isBlank()) continue
                        val bytes = st.optJSONObject("bytes")
                        val rate = st.optJSONObject("rate")
                        assocByMac[mac] = AssocStation(
                            mac = mac, bandLabel = bandLabel, ifname = ifname, ssid = ssid,
                            signalDbm = if (st.has("signal")) st.optInt("signal") else null,
                            noiseDbm = null,
                            rxBytes = bytes?.optLong("rx", 0L) ?: 0L,
                            txBytes = bytes?.optLong("tx", 0L) ?: 0L,
                            rxRateKbps = (rate?.optInt("rx", 0) ?: 0),
                            txRateKbps = (rate?.optInt("tx", 0) ?: 0),
                            connectedSec = st.optLong("connected_time", 0L)
                        )
                        count++
                    }
                    if (count > 0) return count
                }

                // Method 3: iw dev <ifname> station dump fallback
                if (Regex("^[a-zA-Z0-9_.-]+$").matches(ifname)) {
                    val exec = execFirstAvailable(session, listOf("/usr/sbin/iw", "/sbin/iw", "iw"), listOf("dev", ifname, "station", "dump"), longTimeout = false)
                    val out = exec?.optString("stdout").orEmpty()
                    if (out.contains("Station ")) {
                        var curMac = ""
                        var curSig: Int? = null
                        var curRx = 0L; var curTx = 0L; var curConn = 0L
                        fun flush() {
                            if (curMac.isNotBlank()) {
                                assocByMac[curMac] = AssocStation(curMac, bandLabel, ifname, ssid, curSig, null, curRx, curTx, 0, 0, curConn)
                                count++
                            }
                        }
                        out.lineSequence().forEach { raw ->
                            val line = raw.trim()
                            when {
                                line.startsWith("Station ") -> {
                                    flush()
                                    curMac = line.substringAfter("Station ").substringBefore(" ").trim().uppercase()
                                    curSig = null; curRx = 0L; curTx = 0L; curConn = 0L
                                }
                                line.startsWith("signal:") -> curSig = Regex("(-?\\d+)").find(line)?.groupValues?.get(1)?.toIntOrNull()
                                line.startsWith("rx bytes:") -> curRx = line.substringAfter(":").trim().toLongOrNull() ?: 0L
                                line.startsWith("tx bytes:") -> curTx = line.substringAfter(":").trim().toLongOrNull() ?: 0L
                                line.startsWith("connected time:") -> curConn = Regex("(\\d+)").find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                            }
                        }
                        flush()
                    }
                }
                return count
            }

            if (wirelessStatus != null) {
                val radioKeys = wirelessStatus.keys()
                while (radioKeys.hasNext()) {
                    val radioName = radioKeys.next()
                    val rObj = wirelessStatus.optJSONObject(radioName) ?: continue
                    val radioUp = rObj.optBoolean("up", false)
                    val radioDisabled = rObj.optBoolean("disabled", false)
                    val rCfg = rObj.optJSONObject("config") ?: JSONObject()
                    val hwName = rObj.optJSONObject("hardware")?.optString("name").orEmpty()
                    val country = rObj.optString("country").ifBlank { rCfg.optString("country") }
                    val htmodes = buildList {
                        val arr = rObj.optJSONArray("htmodes")
                        if (arr != null) for (h in 0 until arr.length()) add(arr.optString(h))
                    }
                    val radioCh = rObj.optInt("channel", rCfg.optString("channel").toIntOrNull() ?: 0)
                    val radioFreq = rObj.optInt("frequency", 0)
                    val bandRaw = rCfg.optString("band")

                    val ifArr = rObj.optJSONArray("interfaces")
                    if (ifArr != null) {
                        for (idx in 0 until ifArr.length()) {
                            val ifObj = ifArr.optJSONObject(idx) ?: continue
                            val section = ifObj.optString("section").ifBlank { "$radioName-$idx" }
                            val ifname = ifObj.optString("ifname").ifBlank { radioName }
                            val ifCfg = ifObj.optJSONObject("config") ?: JSONObject()
                            val iw = ifObj.optJSONObject("iwinfo") ?: JSONObject()
                            val ssid = iw.optString("ssid").ifBlank { ifCfg.optString("ssid") }
                            val ch = iw.optInt("channel", radioCh)
                            val freq = iw.optInt("frequency", radioFreq)
                            val bandLabel = inferBand(bandRaw, freq, ch, "$radioName $ifname $ssid")
                            val txPower = iw.optInt("txpower", rObj.optInt("txpower", 0))
                            val sig = if (iw.has("signal")) iw.optInt("signal") else if (rObj.has("signal")) rObj.optInt("signal") else null
                            val noise = if (iw.has("noise")) iw.optInt("noise") else if (rObj.has("noise")) rObj.optInt("noise") else null
                            val bitrate = iw.optInt("bitrate", rObj.optInt("bitrate", 0))
                            val bssid = iw.optString("bssid")
                            val encDesc = iw.optJSONObject("encryption")?.optString("description").orEmpty()
                                .ifBlank { friendlyEncryption(ifCfg.optString("encryption")) }
                            val disabled = radioDisabled || ifCfg.optBoolean("disabled", false)
                            val parsedCount = collectStationsFromIfname(ifname, bandLabel, ssid)
                            val assocCount = if (parsedCount > 0) parsedCount else iw.optInt("associations", 0)

                            radioList.add(
                                LiveWifiRadio(
                                    section = section, radioName = radioName, ifname = ifname,
                                    ssid = ssid.ifBlank { ifname }, bandLabel = bandLabel,
                                    channel = ch, frequencyMhz = freq, txPowerDbm = txPower,
                                    signalDbm = sig, noiseDbm = noise, bitrateKbps = bitrate,
                                    encryption = encDesc.ifBlank { "—" }, bssid = bssid,
                                    associations = assocCount, up = radioUp && !disabled,
                                    disabled = disabled, hidden = ifCfg.optBoolean("hidden", false),
                                    isolate = ifCfg.optBoolean("isolate", false),
                                    country = country, htmode = rCfg.optString("htmode"),
                                    availableHtmodes = htmodes, hardwareName = hwName,
                                    ieee80211r = ifCfg.optBoolean("ieee80211r", false) || ifCfg.optString("ieee80211r") == "1",
                                    ieee80211k = ifCfg.optBoolean("ieee80211k", false) || ifCfg.optString("ieee80211k") == "1",
                                    ieee80211v = ifCfg.optBoolean("ieee80211v", false) || ifCfg.optString("ieee80211v") == "1"
                                )
                            )
                        }
                    }
                }
            }

            // Extra pass: query iwinfo.devices in case wireless.status omitted phyX-ap0 interfaces
            val iwDevs = callObject(session, "iwinfo", "devices", JSONObject())?.optJSONArray("devices")
            if (iwDevs != null) {
                for (i in 0 until iwDevs.length()) {
                    val dev = iwDevs.optString(i)
                    if (dev.isNotBlank() && !discoveredIfnames.contains(dev)) {
                        val iwInfo = callObject(session, "iwinfo", "info", JSONObject().put("device", dev))
                        val ssid = iwInfo?.optString("ssid").orEmpty()
                        val freq = iwInfo?.optInt("frequency", 0) ?: 0
                        val ch = iwInfo?.optInt("channel", 0) ?: 0
                        val band = inferBand("", freq, ch, "$dev $ssid")
                        collectStationsFromIfname(dev, band, ssid)
                    }
                }
            }

            // Build ARP online MAC set to differentiate online Wired vs Offline clients
            val onlineArpMacs = mutableSetOf<String>()
            val arpText = readFileText(session, "/proc/net/arp")
            if (arpText != null) {
                arpText.lineSequence().drop(1).forEach { line ->
                    val cols = line.trim().split(Regex("\\s+"))
                    if (cols.size >= 4) {
                        val flags = cols[2]
                        val mac = cols[3].uppercase()
                        if (flags != "0x0" && mac != "00:00:00:00:00:00") onlineArpMacs.add(mac)
                    }
                }
            }

            // Build client list from DHCP leases + assocByMac + hostHints + static leases
            val clientMap = linkedMapOf<String, LiveClient>()
            data class LeaseRow(val mac: String, val ip: String, val name: String, val expiryEpoch: Long?)
            val leases = mutableListOf<LeaseRow>()
            val rpcLeases = dhcpRpc?.optJSONArray("dhcp_leases")
            if (rpcLeases != null && rpcLeases.length() > 0) {
                for (i in 0 until rpcLeases.length()) {
                    val l = rpcLeases.optJSONObject(i) ?: continue
                    val mac = l.optString("macaddr").trim().uppercase()
                    if (mac.isBlank()) continue
                    val exp = if (l.has("expires")) {
                        val v = l.optLong("expires", 0L)
                        if (v in 1..9_999_999L) serverEpoch + v else if (v > 0L) v else null
                    } else null
                    leases.add(LeaseRow(mac, l.optString("ipaddr"), l.optString("hostname").takeIf { it.isNotBlank() && it != "*" }.orEmpty(), exp))
                }
            } else {
                val leaseText = readFileText(session, "/tmp/dhcp.leases")
                leaseText?.lineSequence()?.forEach { line ->
                    val parts = line.trim().split(Regex("\\s+"))
                    if (parts.size >= 4) {
                        val mac = parts[1].trim().uppercase()
                        if (mac.isNotBlank()) leases.add(LeaseRow(mac, parts[2], parts[3].takeIf { it != "*" }.orEmpty(), parts[0].toLongOrNull()?.takeIf { it > 0L }))
                    }
                }
            }

            leases.forEach { l ->
                val assoc = assocByMac[l.mac]
                val hint = hostHints?.optJSONObject(l.mac)
                val staticPair = staticByMac[l.mac]
                val blockSec = blockRuleByMac[l.mac]
                val displayName = l.name
                    .ifBlank { staticPair?.second.orEmpty() }
                    .ifBlank { hint?.optString("name").orEmpty() }
                    .ifBlank { "Device-${l.mac.takeLast(5)}" }
                val ipv6Hint = hint?.optJSONArray("ip6addrs")?.optString(0).orEmpty()
                val online = assoc != null || onlineArpMacs.isEmpty() || onlineArpMacs.contains(l.mac)
                clientMap[l.mac] = LiveClient(
                    mac = l.mac, name = displayName,
                    ip = l.ip.ifBlank { hint?.optJSONArray("ipaddrs")?.optString(0).orEmpty() },
                    ipv6 = ipv6Hint,
                    isWireless = assoc != null,
                    bandLabel = assoc?.bandLabel ?: "Wired",
                    radioInterface = assoc?.ifname ?: "lan",
                    ssid = assoc?.ssid.orEmpty(),
                    signalDbm = assoc?.signalDbm, noiseDbm = assoc?.noiseDbm,
                    rxBytes = assoc?.rxBytes ?: 0L, txBytes = assoc?.txBytes ?: 0L,
                    rxRateKbps = assoc?.rxRateKbps ?: 0, txRateKbps = assoc?.txRateKbps ?: 0,
                    connectedSeconds = assoc?.connectedSec ?: 0L,
                    leaseExpiryEpoch = l.expiryEpoch,
                    isStaticIp = staticPair != null, staticLeaseSection = staticPair?.first,
                    isBlocked = blockSec != null, blockRuleSection = blockSec,
                    isOnline = online
                )
            }

            assocByMac.forEach { (mac, st) ->
                if (!clientMap.containsKey(mac)) {
                    val hint = hostHints?.optJSONObject(mac)
                    val staticPair = staticByMac[mac]
                    val blockSec = blockRuleByMac[mac]
                    val ip = hint?.optJSONArray("ipaddrs")?.optString(0).orEmpty()
                    val ipv6Hint = hint?.optJSONArray("ip6addrs")?.optString(0).orEmpty()
                    val name = staticPair?.second?.takeIf { it.isNotBlank() }
                        ?: hint?.optString("name")?.takeIf { it.isNotBlank() }
                        ?: "Client-${mac.takeLast(5)}"
                    clientMap[mac] = LiveClient(
                        mac = mac, name = name, ip = ip.ifBlank { "Static" }, ipv6 = ipv6Hint,
                        isWireless = true, bandLabel = st.bandLabel, radioInterface = st.ifname,
                        ssid = st.ssid, signalDbm = st.signalDbm, noiseDbm = st.noiseDbm,
                        rxBytes = st.rxBytes, txBytes = st.txBytes,
                        rxRateKbps = st.rxRateKbps, txRateKbps = st.txRateKbps,
                        connectedSeconds = st.connectedSec, leaseExpiryEpoch = null,
                        isStaticIp = staticPair != null, staticLeaseSection = staticPair?.first,
                        isBlocked = blockSec != null, blockRuleSection = blockSec, isOnline = true
                    )
                }
            }

            val tempC = readThermalCelsius(session)
            val storage = readStorageMetrics(session)
            val connCount = readFileText(session, "/proc/sys/net/netfilter/nf_conntrack_count")?.trim()?.toIntOrNull() ?: 0

            Result.success(
                LiveRouterSnapshot(
                    hostname = hostname, model = model, releaseVersion = version, releaseTarget = target,
                    kernelVersion = kernel, boardName = boardName,
                    uptimeSeconds = uptimeSec, uptimeLabel = formatUptime(uptimeSec),
                    cpuLoadPercent = cpuPct, loadAvg1m = l1, loadAvg5m = l5, loadAvg15m = l15,
                    ramUsedPercent = ramPct, ramUsedMb = ramUsedMb, ramTotalMb = ramTotalMb,
                    storage = storage, interfaces = interfaces, radios = radioList,
                    clients = clientMap.values.sortedWith(compareByDescending<LiveClient> { it.isOnline }.thenByDescending { it.isWireless }.thenBy { it.name.lowercase() }),
                    totalRxBytes = totalRx, totalTxBytes = totalTx,
                    temperatureC = tempC, serverEpochSec = serverEpoch,
                    fwActive = fwActive, activeConnections = connCount,
                    routes = routeList
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- ROBUST DIAGNOSTICS (longer timeout + multi-binary paths + honest device fallback) ---
    suspend fun runRealPing(session: ActiveGatewaySession, rawHost: String): Result<Pair<List<RealPingLine>, String>> = withContext(Dispatchers.IO) {
        val target = rawHost.trim()
        if (!isValidHostOrIp(target)) return@withContext Result.failure(IllegalArgumentException("Enter a valid IP or hostname."))
        val res = execFirstAvailable(session, listOf("/bin/ping", "/usr/bin/ping", "ping"), listOf("-c", "4", "-W", "2", target), longTimeout = true)
        if (res != null) {
            val stdout = res.optString("stdout") + "\n" + res.optString("stderr")
            val regex = Regex("(?:icmp_)?seq=(\\d+).*ttl=(\\d+).*time[=<]\\s*([0-9.]+)")
            val lines = regex.findAll(stdout).map { m ->
                RealPingLine(m.groupValues[1].toInt(), target, m.groupValues[3].toFloat(), m.groupValues[2].toInt())
            }.toList()
            if (lines.isNotEmpty()) return@withContext Result.success(lines to "Measured from router")
        }
        // Fallback: direct TCP latency probe from this phone if router blocks file.exec
        val probed = mutableListOf<RealPingLine>()
        for (seq in 1..4) {
            runCatching {
                val start = System.nanoTime()
                Socket().use { s -> s.connect(InetSocketAddress(target, 443), 2500) }
                val ms = (System.nanoTime() - start) / 1_000_000f
                probed.add(RealPingLine(seq, target, ms, 64))
            }.onFailure {
                runCatching {
                    val start = System.nanoTime()
                    Socket().use { s -> s.connect(InetSocketAddress(target, 80), 2500) }
                    val ms = (System.nanoTime() - start) / 1_000_000f
                    probed.add(RealPingLine(seq, target, ms, 64))
                }
            }
        }
        if (probed.isNotEmpty()) {
            Result.success(probed to "TCP probe from phone (router shell restricted)")
        } else {
            Result.failure(IOException("No replies received from $target."))
        }
    }

    suspend fun runTraceroute(session: ActiveGatewaySession, rawHost: String): Result<List<String>> = withContext(Dispatchers.IO) {
        val target = rawHost.trim()
        if (!isValidHostOrIp(target)) return@withContext Result.failure(IllegalArgumentException("Enter a valid IP or hostname."))
        val res = execFirstAvailable(
            session,
            listOf("/usr/bin/traceroute", "/bin/traceroute", "traceroute", "/usr/sbin/traceroute"),
            listOf("-n", "-m", "10", "-w", "1", "-q", "1", target),
            longTimeout = true
        )
        if (res != null) {
            val out = (res.optString("stdout") + "\n" + res.optString("stderr"))
                .lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (out.isNotEmpty()) return@withContext Result.success(out)
        }
        // Try busybox traceroute fallback
        val bb = callObject(
            session, "file", "exec",
            JSONObject().put("command", "/bin/busybox").put("params", JSONArray().put("traceroute").put("-n").put("-m").put("8").put("-w").put("1").put(target)),
            longTimeout = true
        )
        if (bb != null) {
            val out = bb.optString("stdout").lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (out.isNotEmpty()) return@withContext Result.success(out)
        }
        Result.failure(IOException("Traceroute unavailable on this router (check permission or install traceroute)."))
    }

    suspend fun runDnsLookup(session: ActiveGatewaySession, rawHost: String): Result<List<String>> = withContext(Dispatchers.IO) {
        val target = rawHost.trim()
        if (!isValidHostOrIp(target)) return@withContext Result.failure(IllegalArgumentException("Enter a valid domain or IP address."))
        val res = execFirstAvailable(session, listOf("/usr/bin/nslookup", "/bin/nslookup", "nslookup"), listOf(target), longTimeout = true)
        if (res != null) {
            val out = (res.optString("stdout") + "\n" + res.optString("stderr"))
                .lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (out.isNotEmpty()) return@withContext Result.success(out)
        }
        // Honest on-device DNS resolution fallback
        runCatching {
            val addrs = InetAddress.getAllByName(target)
            if (addrs.isNotEmpty()) {
                val lines = mutableListOf("Resolved from device DNS:")
                addrs.forEach { lines.add("${it.hostName} → ${it.hostAddress}") }
                return@withContext Result.success(lines)
            }
        }
        Result.failure(IOException("DNS lookup returned no records for $target."))
    }

    // --- SMART QUEUE / CAKE SQM (creates section if missing + restarts service!) ---
    suspend fun fetchSqmConfig(session: ActiveGatewaySession, fallbackWanDev: String = "eth0"): Result<SqQueueConfig> = withContext(Dispatchers.IO) {
        val res = callObject(session, "uci", "get", JSONObject().put("config", "sqm"))
        val vals = res?.optJSONObject("values")
        if (vals != null) {
            val keys = vals.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val obj = vals.optJSONObject(k) ?: continue
                if (obj.optString(".type") == "queue") {
                    val qdisc = obj.optString("qdisc", "cake")
                    val script = obj.optString("script", "piece_of_cake.qos")
                    val modeName = when {
                        script.contains("layer", true) -> QueueMode.CAKE_LAYER.title
                        qdisc.contains("fq_codel", true) -> QueueMode.FQ_SIMPLE.title
                        else -> QueueMode.CAKE_PIECE.title
                    }
                    return@withContext Result.success(
                        SqQueueConfig(
                            section = k,
                            enabled = obj.optString("enabled", "0") == "1",
                            interfaceName = obj.optString("interface", fallbackWanDev),
                            downloadKbps = obj.optString("download", "0").toIntOrNull() ?: 0,
                            uploadKbps = obj.optString("upload", "0").toIntOrNull() ?: 0,
                            qdisc = qdisc, script = script, modeName = modeName,
                            isNewSection = false
                        )
                    )
                }
            }
        }
        // Return editable template so user can create/apply a Smart Queue profile
        Result.success(
            SqQueueConfig(
                section = "wan_sqm",
                enabled = false,
                interfaceName = fallbackWanDev.ifBlank { "eth0" },
                downloadKbps = 0,
                uploadKbps = 0,
                qdisc = "cake",
                script = "piece_of_cake.qos",
                modeName = QueueMode.CAKE_PIECE.title,
                isNewSection = true
            )
        )
    }

    suspend fun saveSqmConfig(
        session: ActiveGatewaySession,
        config: SqQueueConfig,
        enabled: Boolean,
        interfaceName: String,
        downloadKbps: Int,
        uploadKbps: Int,
        mode: QueueMode
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val values = JSONObject()
            .put("enabled", if (enabled) "1" else "0")
            .put("interface", interfaceName.trim().ifBlank { "eth0" })
            .put("download", downloadKbps.coerceAtLeast(0).toString())
            .put("upload", uploadKbps.coerceAtLeast(0).toString())
            .put("qdisc", mode.qdisc)
            .put("script", mode.script)
            .put("linklayer", "none")

        val applied = if (config.isNewSection) {
            callObject(
                session, "uci", "add",
                JSONObject().put("config", "sqm").put("type", "queue").put("name", config.section).put("values", values)
            )
        } else {
            callObject(
                session, "uci", "set",
                JSONObject().put("config", "sqm").put("section", config.section).put("values", values)
            )
        }
        if (applied == null) {
            return@withContext Result.failure(IOException("Router could not save SQM settings (verify sqm-scripts is installed)."))
        }
        callObject(session, "uci", "commit", JSONObject().put("config", "sqm"))
        callObject(session, "service", "event", JSONObject().put("type", "config.change").put("data", JSONObject().put("package", "sqm")))
        execFirstAvailable(session, listOf("/etc/init.d/sqm"), listOf(if (enabled) "restart" else "stop"), longTimeout = false)
        Result.success(true)
    }

    // --- Core actions ---
    suspend fun reconnectInterface(session: ActiveGatewaySession, ifaceName: String): Boolean = withContext(Dispatchers.IO) {
        if (!Regex("^[a-zA-Z0-9_.-]+$").matches(ifaceName)) return@withContext false
        callObject(session, "network.interface.$ifaceName", "down", JSONObject())
        callObject(session, "network.interface.$ifaceName", "up", JSONObject()) != null
    }

    suspend fun setWifiEnabled(session: ActiveGatewaySession, section: String, enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        val ok = callObject(
            session, "uci", "set",
            JSONObject().put("config", "wireless").put("section", section).put("values", JSONObject().put("disabled", if (enabled) "0" else "1"))
        ) != null
        if (ok) { callObject(session, "uci", "commit", JSONObject().put("config", "wireless")); callObject(session, "network", "reload", JSONObject()) }
        ok
    }

    suspend fun updateWifiInterface(
        session: ActiveGatewaySession, section: String, radioName: String, ssid: String,
        hidden: Boolean, isolate: Boolean, channel: String, htmode: String, country: String,
        encryption: String? = null, key: String? = null, txPower: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val vals = JSONObject().put("ssid", ssid.trim()).put("hidden", if (hidden) "1" else "0").put("isolate", if (isolate) "1" else "0")
        if (!encryption.isNullOrBlank()) vals.put("encryption", encryption)
        if (!key.isNullOrBlank()) vals.put("key", key)
        val ok = callObject(session, "uci", "set", JSONObject().put("config", "wireless").put("section", section).put("values", vals)) != null
        val rVals = JSONObject()
        if (channel.isNotBlank()) rVals.put("channel", channel.trim())
        if (htmode.isNotBlank()) rVals.put("htmode", htmode.trim())
        if (country.isNotBlank()) rVals.put("country", country.trim().uppercase())
        if (!txPower.isNullOrBlank()) rVals.put("txpower", txPower.trim())
        if (rVals.length() > 0 && radioName.isNotBlank()) {
            callObject(session, "uci", "set", JSONObject().put("config", "wireless").put("section", radioName).put("values", rVals))
        }
        if (ok) { callObject(session, "uci", "commit", JSONObject().put("config", "wireless")); callObject(session, "network", "reload", JSONObject()) }
        ok
    }

    suspend fun scanNearbyWifi(session: ActiveGatewaySession, devices: List<String>): Result<List<WifiScanEntry>> = withContext(Dispatchers.IO) {
        val targetDevices = devices.distinct().ifEmpty { listOf("radio0") }
        val combined = mutableListOf<WifiScanEntry>()
        var lastError: String? = null
        targetDevices.forEach { dev ->
            val res = callObject(session, "iwinfo", "scan", JSONObject().put("device", dev), longTimeout = true)
            if (res == null) { lastError = "Wireless scan unavailable on $dev."; return@forEach }
            val arr = res.optJSONArray("results") ?: return@forEach
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val ch = item.optInt("channel", 0)
                val band = if (ch > 14) "5 GHz" else "2.4 GHz"
                val enc = item.optJSONObject("encryption")?.optString("description").orEmpty().ifBlank { "Open" }
                combined.add(WifiScanEntry(item.optString("ssid").ifBlank { "Hidden Network" }, item.optString("bssid"), band, ch, item.optInt("signal", -90), enc, dev))
            }
        }
        if (combined.isEmpty() && lastError != null) Result.failure(IOException(lastError))
        else Result.success(combined.sortedByDescending { it.signalDbm })
    }

    suspend fun setClientBlocked(session: ActiveGatewaySession, client: LiveClient, block: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (block) {
            val sectionName = "bosetech_block_${client.mac.replace(":", "").lowercase()}"
            val added = callObject(
                session, "uci", "add",
                JSONObject().put("config", "firewall").put("type", "rule").put("name", sectionName)
                    .put("values", JSONObject().put("name", "Block ${client.name}").put("src", "lan").put("dest", "*").put("src_mac", client.mac).put("target", "REJECT").put("enabled", "1"))
            ) != null
            if (added) { commitAndReload(session, "firewall") }
            added
        } else {
            val targetSection = client.blockRuleSection ?: "bosetech_block_${client.mac.replace(":", "").lowercase()}"
            val removed = callObject(session, "uci", "delete", JSONObject().put("config", "firewall").put("section", targetSection)) != null
            if (removed) { commitAndReload(session, "firewall") }
            removed
        }
    }

    suspend fun reserveStaticLease(session: ActiveGatewaySession, name: String, rawMac: String, ip: String): Boolean = withContext(Dispatchers.IO) {
        val mac = rawMac.trim().uppercase()
        if (!macRegex.matches(mac) || !isValidIpv4(ip)) return@withContext false
        val sec = "bt_${mac.replace(":", "").lowercase()}"
        val added = callObject(
            session, "uci", "add",
            JSONObject().put("config", "dhcp").put("type", "host").put("name", sec)
                .put("values", JSONObject().put("name", name.trim().ifBlank { "Device" }).put("mac", mac).put("ip", ip.trim()))
        ) != null
        if (added) commitAndReload(session, "dhcp")
        added
    }

    suspend fun removeStaticLease(session: ActiveGatewaySession, section: String): Boolean = withContext(Dispatchers.IO) {
        val removed = callObject(session, "uci", "delete", JSONObject().put("config", "dhcp").put("section", section)) != null
        if (removed) commitAndReload(session, "dhcp")
        removed
    }

    suspend fun kickWifiClient(session: ActiveGatewaySession, iface: String, rawMac: String): Boolean = withContext(Dispatchers.IO) {
        val mac = rawMac.trim().uppercase()
        if (!macRegex.matches(mac) || iface.isBlank()) return@withContext false
        callObject(session, "hostapd.$iface", "del_client", JSONObject().put("addr", mac).put("reason", 5).put("deauth", true).put("ban_time", 5000)) != null
    }

    suspend fun sendWakeOnLan(session: ActiveGatewaySession, rawMac: String): Boolean = withContext(Dispatchers.IO) {
        val mac = rawMac.trim().uppercase()
        if (!macRegex.matches(mac)) return@withContext false
        val res = execFirstAvailable(session, listOf("/usr/bin/etherwake", "/sbin/etherwake", "etherwake"), listOf("-i", "br-lan", mac), longTimeout = false)
        res != null && res.optInt("code", -1) == 0
    }

    suspend fun fetchFirewallState(session: ActiveGatewaySession): Result<FirewallState> = withContext(Dispatchers.IO) {
        val res = callObject(session, "uci", "get", JSONObject().put("config", "firewall"))
            ?: return@withContext Result.failure(IOException("Unable to read firewall configuration."))
        val values = res.optJSONObject("values")
            ?: return@withContext Result.success(FirewallState(emptyList(), emptyList(), emptyList(), emptyList(), false))
        val zones = mutableListOf<FirewallZoneItem>()
        val forwardings = mutableListOf<Pair<String, String>>()
        val rules = mutableListOf<FirewallRuleItem>()
        val forwards = mutableListOf<FirewallRuleItem>()
        var offloading = false
        val keys = values.keys()
        while (keys.hasNext()) {
            val k = keys.next(); val obj = values.optJSONObject(k) ?: continue
            when (obj.optString(".type")) {
                "defaults" -> offloading = obj.optString("flow_offloading", "0") == "1"
                "zone" -> {
                    val nets = buildList {
                        when (val raw = obj.opt("network")) {
                            is JSONArray -> for (i in 0 until raw.length()) add(raw.optString(i))
                            is String -> addAll(raw.split(" ").filter { it.isNotBlank() })
                        }
                    }
                    zones.add(FirewallZoneItem(k, obj.optString("name", k), obj.optString("input", "DROP"), obj.optString("output", "ACCEPT"), obj.optString("forward", "REJECT"), nets))
                }
                "forwarding" -> forwardings.add(obj.optString("src") to obj.optString("dest"))
                "rule" -> rules.add(FirewallRuleItem(k, obj.optString("name").ifBlank { k }, "rule", obj.optString("src", "any"), obj.optString("dest", "any"), obj.optString("proto", "all"), obj.optString("src_port"), obj.optString("dest_ip"), obj.optString("dest_port"), obj.optString("src_mac"), obj.optString("target", "ACCEPT"), obj.optString("enabled", "1") != "0"))
                "redirect" -> forwards.add(FirewallRuleItem(k, obj.optString("name").ifBlank { k }, "redirect", obj.optString("src", "wan"), obj.optString("dest", "lan"), obj.optString("proto", "tcp udp"), obj.optString("src_dport"), obj.optString("dest_ip"), obj.optString("dest_port"), "", obj.optString("target", "DNAT"), obj.optString("enabled", "1") != "0"))
            }
        }
        Result.success(FirewallState(zones, forwardings, rules, forwards, offloading))
    }

    suspend fun addPortForward(session: ActiveGatewaySession, name: String, proto: String, extPort: String, intIp: String, intPort: String): Boolean = withContext(Dispatchers.IO) {
        if (!isValidIpv4(intIp)) return@withContext false
        val ep = extPort.trim().toIntOrNull() ?: return@withContext false
        val ip = intPort.trim().toIntOrNull() ?: ep
        if (ep !in 1..65535 || ip !in 1..65535) return@withContext false
        val vals = JSONObject().put("name", name.trim().ifBlank { "Port $ep" }).put("src", "wan").put("dest", "lan").put("target", "DNAT").put("proto", proto).put("src_dport", ep.toString()).put("dest_ip", intIp.trim()).put("dest_port", ip.toString()).put("enabled", "1")
        val ok = callObject(session, "uci", "add", JSONObject().put("config", "firewall").put("type", "redirect").put("values", vals)) != null
        if (ok) commitAndReload(session, "firewall")
        ok
    }

    suspend fun deleteFirewallSection(session: ActiveGatewaySession, section: String): Boolean = withContext(Dispatchers.IO) {
        val ok = callObject(session, "uci", "delete", JSONObject().put("config", "firewall").put("section", section)) != null
        if (ok) commitAndReload(session, "firewall")
        ok
    }

    suspend fun fetchSystemSettings(session: ActiveGatewaySession): Result<SystemSettingsState?> = withContext(Dispatchers.IO) {
        val res = callObject(session, "uci", "get", JSONObject().put("config", "system"))
            ?: return@withContext Result.failure(IOException("Unable to read system configuration."))
        val vals = res.optJSONObject("values") ?: return@withContext Result.success(null)
        val keys = vals.keys()
        while (keys.hasNext()) {
            val k = keys.next(); val obj = vals.optJSONObject(k) ?: continue
            if (obj.optString(".type") == "system") {
                return@withContext Result.success(SystemSettingsState(k, obj.optString("hostname"), obj.optString("description"), obj.optString("timezone", "UTC"), obj.optString("zonename", "UTC")))
            }
        }
        Result.success(null)
    }

    suspend fun saveSystemSettings(session: ActiveGatewaySession, section: String, hostname: String, description: String, timezone: String): Boolean = withContext(Dispatchers.IO) {
        val vals = JSONObject().put("hostname", hostname.trim()).put("description", description.trim()).put("timezone", timezone.trim().ifBlank { "UTC" }).put("zonename", timezone.trim().ifBlank { "UTC" })
        val ok = callObject(session, "uci", "set", JSONObject().put("config", "system").put("section", section).put("values", vals)) != null
        if (ok) commitAndReload(session, "system")
        ok
    }

    suspend fun changeRootPassword(session: ActiveGatewaySession, newPassword: String): Boolean = withContext(Dispatchers.IO) {
        if (newPassword.length < 4) return@withContext false
        callObject(session, "luci", "setPassword", JSONObject().put("username", session.profile.username).put("password", newPassword)) != null
    }

    suspend fun fetchSystemLogs(session: ActiveGatewaySession): Result<List<RouterLogEntry>> = withContext(Dispatchers.IO) {
        val res = callObject(session, "log", "read", JSONObject().put("lines", 120))
            ?: return@withContext Result.failure(IOException("System log service unavailable."))
        val arr = res.optJSONArray("log") ?: return@withContext Result.success(emptyList())
        val out = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val text = obj.optString("msg").ifBlank { obj.optString("text") }
                if (text.isBlank()) continue
                val lower = text.lowercase()
                val sev = when {
                    lower.contains("err") || lower.contains("fail") || lower.contains("crit") -> "ERROR"
                    lower.contains("warn") || lower.contains("timeout") -> "WARN"
                    else -> "INFO"
                }
                val source = obj.optString("source").ifBlank { text.substringBefore(":").takeIf { it.length in 2..20 } ?: "system" }
                add(RouterLogEntry(i, sev, source, text, false))
            }
        }
        Result.success(out.reversed())
    }

    suspend fun fetchKernelLogs(session: ActiveGatewaySession): Result<List<RouterLogEntry>> = withContext(Dispatchers.IO) {
        val res = execFirstAvailable(session, listOf("/bin/dmesg", "/usr/bin/dmesg", "dmesg"), emptyList(), longTimeout = false)
            ?: return@withContext Result.failure(IOException("Kernel log unavailable."))
        val out = res.optString("stdout").lines().map { it.trim() }.filter { it.isNotEmpty() }.takeLast(120).mapIndexed { idx, text ->
            val lower = text.lowercase()
            val sev = when {
                lower.contains("err") || lower.contains("fail") || lower.contains("panic") -> "ERROR"
                lower.contains("warn") -> "WARN"
                else -> "INFO"
            }
            RouterLogEntry(idx, sev, "kernel", text, true)
        }
        Result.success(out.reversed())
    }

    suspend fun rebootGateway(session: ActiveGatewaySession): Boolean = withContext(Dispatchers.IO) {
        callObject(session, "system", "reboot", JSONObject()) != null
    }

    internal fun commitAndReload(session: ActiveGatewaySession, pkg: String) {
        callObject(session, "uci", "commit", JSONObject().put("config", pkg))
        callObject(session, "service", "event", JSONObject().put("type", "config.change").put("data", JSONObject().put("package", pkg)))
    }

    internal fun readStorageMetrics(session: ActiveGatewaySession): StorageMetrics {
        val res = execFirstAvailable(session, listOf("/bin/df", "/usr/bin/df", "df"), listOf("-k"), longTimeout = false) ?: return StorageMetrics()
        val lines = res.optString("stdout").lines().drop(1)
        var ovPct = 0; var ovUsed = 0; var ovTot = 0
        var tmpPct = 0; var tmpUsed = 0; var tmpTot = 0
        lines.forEach { raw ->
            val c = raw.trim().split(Regex("\\s+"))
            if (c.size >= 6) {
                val totKb = c[1].toLongOrNull() ?: 0L
                val usedKb = c[2].toLongOrNull() ?: 0L
                val pct = c[4].removeSuffix("%").toIntOrNull() ?: 0
                val mount = c[5]
                if (mount == "/overlay" || (mount == "/" && ovTot == 0)) {
                    ovPct = pct; ovUsed = (usedKb / 1024L).toInt(); ovTot = (totKb / 1024L).toInt()
                } else if (mount == "/tmp") {
                    tmpPct = pct; tmpUsed = (usedKb / 1024L).toInt(); tmpTot = (totKb / 1024L).toInt()
                }
            }
        }
        return StorageMetrics(ovPct, ovUsed, ovTot, tmpPct, tmpUsed, tmpTot)
    }

    internal fun readFileText(session: ActiveGatewaySession, path: String): String? {
        val read = callObject(session, "file", "read", JSONObject().put("path", path))
        val data = read?.optString("data")
        if (!data.isNullOrBlank()) return data
        val exec = execFirstAvailable(session, listOf("/bin/cat", "cat"), listOf(path), longTimeout = false)
        return exec?.optString("stdout")?.takeIf { it.isNotBlank() }
    }

    private fun readThermalCelsius(session: ActiveGatewaySession): Int? {
        val raw = readFileText(session, "/sys/class/thermal/thermal_zone0/temp")?.trim()?.toIntOrNull() ?: return null
        return if (raw > 1000) raw / 1000 else raw
    }

    internal fun execFirstAvailable(session: ActiveGatewaySession, candidates: List<String>, args: List<String>, longTimeout: Boolean): JSONObject? {
        val arr = JSONArray(); args.forEach { arr.put(it) }
        for (cmd in candidates) {
            val res = callObject(session, "file", "exec", JSONObject().put("command", cmd).put("params", arr), longTimeout = longTimeout)
            if (res != null && (res.has("stdout") || res.has("code"))) {
                val err = res.optString("stderr")
                if (err.contains("not found", true) || err.contains("No such file", true)) continue
                return res
            }
        }
        return null
    }

    internal fun callObject(
        session: ActiveGatewaySession,
        obj: String,
        method: String,
        args: JSONObject,
        longTimeout: Boolean = false
    ): JSONObject? {
        val params = JSONArray().put(session.rpcToken).put(obj).put(method).put(args)
        val (root, err, _) = postJsonRpc(session.profile, params, longTimeout = longTimeout)
        if (err != null) return null
        val resultArr = root?.optJSONArray("result") ?: return null
        if (resultArr.optInt(0, -1) != 0) return null
        return resultArr.optJSONObject(1) ?: JSONObject()
    }

    private fun postJsonRpc(profile: GatewayProfile, params: JSONArray, longTimeout: Boolean): Triple<JSONObject?, String?, Boolean> {
        val payload = JSONObject().put("jsonrpc", "2.0").put("id", reqId.getAndIncrement()).put("method", "call").put("params", params)
        val request = Request.Builder()
            .url("${profile.baseUrl}/ubus")
            .post(payload.toString().toRequestBody(jsonMedia))
            .header("Accept", "application/json")
            .build()
        return try {
            val client = buildClient(profile.trustSelfSigned, longTimeout = longTimeout)
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return Triple(null, "Router returned HTTP ${resp.code} at ${profile.baseUrl}.", false)
                val text = resp.body?.string().orEmpty()
                if (text.isBlank()) return Triple(null, "Empty response from ${profile.baseUrl}.", false)
                Triple(JSONObject(text), null, false)
            }
        } catch (e: SSLHandshakeException) {
            Triple(null, "Untrusted HTTPS certificate at ${profile.baseUrl}. Trust this local certificate to connect.", true)
        } catch (e: SSLException) {
            Triple(null, "Secure connection failed at ${profile.baseUrl}: ${e.localizedMessage ?: "TLS error"}.", true)
        } catch (e: IOException) {
            Triple(null, "Could not reach ${profile.baseUrl}. Check that you are on the router's network.", false)
        } catch (e: Exception) {
            Triple(null, "Unexpected response from ${profile.baseUrl}.", false)
        }
    }

    private fun friendlyEncryption(raw: String): String = when {
        raw.contains("sae-mixed") -> "WPA2 / WPA3"
        raw.contains("sae") -> "WPA3"
        raw.contains("psk2") -> "WPA2"
        raw.contains("psk") -> "WPA"
        raw.equals("none", true) -> "Open"
        else -> raw
    }

    private fun formatUptime(sec: Long): String {
        val d = sec / 86400; val h = (sec % 86400) / 3600; val m = (sec % 3600) / 60
        return when { d > 0 -> "${d}d ${h}h ${m}m"; h > 0 -> "${h}h ${m}m"; else -> "${m}m" }
    }
}
