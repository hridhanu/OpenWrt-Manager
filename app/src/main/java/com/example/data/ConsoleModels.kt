package com.example.data

enum class OperationMode(val title: String, val subtitle: String) {
    GATEWAY("Gateway", "Full router with NAT, DHCP server, and firewall"),
    WIRED_AP("Wired Access Point", "Bridged AP connected via Ethernet to upstream router"),
    WIRELESS_BRIDGE("Wireless AP / Bridge", "Extends an existing Wi-Fi network wirelessly")
}

enum class QueueMode(val title: String, val qdisc: String, val script: String) {
    CAKE_PIECE("CAKE • Piece of Cake", "cake", "piece_of_cake.qos"),
    CAKE_LAYER("CAKE • Layer Cake", "cake", "layer_cake.qos"),
    FQ_SIMPLE("FQ_CoDel • Simple", "fq_codel", "simple.qos")
}

enum class DnsPreset(val label: String, val servers: List<String>) {
    ISP("ISP", emptyList()),
    CLOUDFLARE("Cloudflare", listOf("1.1.1.1", "1.0.0.1")),
    QUAD9("Quad9", listOf("9.9.9.9", "149.112.112.112")),
    ADGUARD("AdGuard DNS", listOf("94.140.14.14", "94.140.15.15")),
    GOOGLE("Google", listOf("8.8.8.8", "8.8.4.4")),
    CUSTOM("Custom", emptyList())
}

data class StorageMetrics(
    val overlayUsedPercent: Int = 0,
    val overlayUsedMb: Int = 0,
    val overlayTotalMb: Int = 0,
    val tmpUsedPercent: Int = 0,
    val tmpUsedMb: Int = 0,
    val tmpTotalMb: Int = 0
)

data class WifiScheduleRule(
    val id: String,
    val targetSsid: String,
    val offTime: String,
    val onTime: String,
    val daysCsv: String,
    val isOvernight: Boolean,
    val enabled: Boolean = true,
    val syncedNodes: Int = 0
)

data class ChangeAuditEntry(
    val id: String,
    val timestampLabel: String,
    val source: String, // "App" | "External"
    val module: String,
    val summary: String,
    val configPackage: String = "",
    val section: String = "",
    val field: String = "",
    val previousValue: String = "",
    val newValue: String = "",
    val rolledBack: Boolean = false
)

data class SpeedTestRecord(
    val id: String,
    val timestampLabel: String,
    val serverLabel: String,
    val downloadMbps: Float,
    val uploadMbps: Float,
    val latencyMs: Float,
    val availabilityPercent: Float = 100f
)

data class UptimeStats(
    val checksCount: Int = 0,
    val outageCount: Int = 0,
    val totalDowntimeSec: Long = 0L,
    val availabilityPercent: Float = 100f,
    val lastCheckMessage: String = "Not tested yet"
)

data class DnsConfigState(
    val section: String = "",
    val domain: String = "lan",
    val local: String = "/lan/",
    val rebindProtection: Boolean = true,
    val domainNeeded: Boolean = true,
    val localiseQueries: Boolean = true,
    val authoritative: Boolean = true,
    val forwarders: List<String> = emptyList(),
    val dhcpSection: String = "lan",
    val dhcpStart: String = "100",
    val dhcpLimit: String = "150",
    val leaseTime: String = "12h",
    val dhcpEnabled: Boolean = true
)

data class WanConfigState(
    val wanSection: String = "wan",
    val proto: String = "dhcp",
    val device: String = "",
    val vlanId: String = "",
    val publicIp: String = "",
    val ipv6Enabled: Boolean = true,
    val dualWanDetected: Boolean = false,
    val secondaryWanName: String = "",
    val secondaryWanUp: Boolean = false,
    val ddnsServices: List<DdnsServiceItem> = emptyList()
)

data class DdnsServiceItem(
    val section: String,
    val serviceName: String,
    val domain: String,
    val enabled: Boolean,
    val interfaceName: String
)

data class VlanSegmentItem(
    val section: String,
    val name: String,
    val vlanTag: Int,
    val device: String,
    val ipv4: String,
    val proto: String,
    val up: Boolean
)

data class MeshNodeItem(
    val id: String,
    val name: String,
    val ip: String,
    val mac: String,
    val role: String, // "Primary" | "Adopted AP" | "Monitored AP" | "Discovered"
    val model: String,
    val version: String,
    val online: Boolean,
    val backhaul: String
)

data class MeshSettingsState(
    val ieee80211r: Boolean = false,
    val ieee80211k: Boolean = false,
    val ieee80211v: Boolean = false,
    val usteerInstalled: Boolean = false,
    val usteerEnabled: Boolean = false,
    val bandSteering: Boolean = false,
    val roamingThresholdDbm: Int = -75
)

data class VpnPeerItem(
    val name: String,
    val publicKey: String,
    val endpoint: String,
    val allowedIps: String,
    val rxBytes: Long,
    val txBytes: Long,
    val latestHandshakeSec: Long
)

data class VpnInterfaceItem(
    val name: String,
    val kind: String, // "WireGuard" | "OpenVPN" | "Tailscale"
    val up: Boolean,
    val address: String,
    val listenPort: String,
    val peers: List<VpnPeerItem> = emptyList()
)

data class VpnFullState(
    val interfaces: List<VpnInterfaceItem> = emptyList(),
    val tailscaleInstalled: Boolean = false,
    val tailscaleRunning: Boolean = false,
    val tailscaleIp: String = "",
    val tailscaleHostname: String = "",
    val wireguardInstalled: Boolean = false,
    val openvpnInstalled: Boolean = false
)

data class DoctorCheckResult(
    val title: String,
    val status: String, // "PASS" | "WARN" | "FAIL"
    val detail: String
)

data class PackageUpdatesState(
    val target: String = "",
    val storage: StorageMetrics = StorageMetrics(),
    val upgradablePackages: List<String> = emptyList(),
    val installedCount: Int = 0,
    val lastCheckedLabel: String = "Never",
    val error: String? = null
)

data class LedRuleItem(
    val section: String,
    val name: String,
    val sysfs: String,
    val trigger: String,
    val dev: String,
    val mode: String,
    val delayOnMs: String,
    val delayOffMs: String,
    val defaultOn: Boolean
)

data class LedState(
    val availableSysfs: List<String> = emptyList(),
    val rules: List<LedRuleItem> = emptyList()
)

data class AdGuardStatusState(
    val url: String = "",
    val reachable: Boolean = false,
    val statusCode: Int = 0,
    val latencyMs: Long = 0L,
    val protectionLabel: String = "Not checked",
    val error: String? = null
)

data class DeviceParentalRule(
    val mac: String,
    val paused: Boolean = false,
    val scheduleEnabled: Boolean = false,
    val daysCsv: String = "Mon,Tue,Wed,Thu,Fri",
    val fromTime: String = "22:00",
    val toTime: String = "07:00",
    val downLimitMbps: Int = 0,
    val upLimitMbps: Int = 0
)

data class RouteEntryItem(
    val target: String,
    val nexthop: String,
    val device: String,
    val metric: String
)
