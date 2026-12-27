package com.example.ui

enum class NavSection(val title: String) {
    HOME("HOME"),
    WIFI("WI-FI"),
    NETWORK("NETWORK"),
    SYSTEM("SYSTEM"),
    TOOLS("TOOLS")
}

enum class ConsoleRoute(
    val title: String,
    val subtitle: String,
    val section: NavSection,
    val showInSidebar: Boolean = true,
    val keywords: String = ""
) {
    OVERVIEW("Overview", "Live status, throughput & health", NavSection.HOME, keywords = "home dashboard cpu ram storage speed"),
    TOPOLOGY("Topology", "Interactive network graph", NavSection.HOME, keywords = "map graph diagram mesh nodes"),
    DEVICES("Devices", "Connected clients & filters", NavSection.HOME, keywords = "clients dhcp mac ip block kick wake"),
    PARENTAL("Parental Controls", "Pause, schedules & limits", NavSection.HOME, keywords = "bedtime pause block kids limits"),

    WIFI_MAIN("Main Wi-Fi", "Radios, bands & SSIDs", NavSection.WIFI, keywords = "ssid radio 2.4 5 6 ghz power"),
    WIFI_SCHEDULE("Wi-Fi Schedule", "Quiet-hours & bedtime rules", NavSection.WIFI, keywords = "schedule quiet hours overnight"),
    WIFI_GUEST("Guest Wi-Fi", "Isolated visitor networks", NavSection.WIFI, keywords = "guest visitor isolation"),
    WIFI_IOT("IoT Wi-Fi", "Smart-home 2.4/5 GHz networks", NavSection.WIFI, keywords = "iot smart home isolation"),
    CHANNEL_SCANNER("Channel Scanner", "Interference & clearest channel", NavSection.WIFI, keywords = "scan channels bssid signal"),
    MESH_WIFI("Mesh Wi-Fi", "802.11r/k/v, usteer & steering", NavSection.WIFI, keywords = "mesh roaming usteer backhaul"),
    BEACONS("Beacons", "Adopt & manage AP fleet", NavSection.WIFI, keywords = "nodes ap beacons fleet adopt"),

    WAN("Internet / WAN", "Dual WAN, DDNS & IPv6", NavSection.NETWORK, keywords = "wan internet ipv6 ddns public ip"),
    LOCAL_NETWORK("Local Network", "IP, DHCP, interfaces & routes", NavSection.NETWORK, keywords = "lan dhcp pool leases routes ports"),
    DNS_NAMES("DNS & Local Names", "dnsmasq & upstream presets", NavSection.NETWORK, keywords = "dns domain forwarders rebind"),
    ADGUARD_HOME("AdGuard Home", "Redirect to DNS filter console", NavSection.NETWORK, keywords = "adguard adblock home port 3000"),
    SEGMENTS("Segments", "VLAN templates & port mapping", NavSection.NETWORK, keywords = "vlan segment guest iot kids cameras"),
    OPERATION_MODE("Operation Mode", "Gateway, Wired AP or Bridge", NavSection.NETWORK, keywords = "mode router bridge access point"),
    SMART_QUEUE("Smart Queue / QoS", "CAKE SQM traffic shaping", NavSection.NETWORK, keywords = "qos sqm cake download upload"),
    SPEED_UPTIME("Speed & Uptime", "Throughput tests & availability", NavSection.NETWORK, keywords = "speed test latency csv uptime"),
    VPN("VPN", "WireGuard, OpenVPN & Tailscale", NavSection.NETWORK, keywords = "vpn wireguard openvpn tailscale qr"),
    ACCESS_MAP("Access Map", "Zone-to-zone firewall policy", NavSection.NETWORK, keywords = "firewall zone policy reachability"),

    NETWORK_DOCTOR("Network Doctor", "Read-only health checks", NavSection.SYSTEM, keywords = "doctor health check verify"),
    CHANGE_HISTORY("Change History", "Audit trail & rollback", NavSection.SYSTEM, keywords = "audit log diff undo rollback"),
    SOFTWARE_UPDATES("Software & Updates", "Storage & package updates", NavSection.SYSTEM, keywords = "opkg updates storage packages"),
    LED_CONFIG("LED Config", "sysfs LED & netdev rules", NavSection.SYSTEM, keywords = "led blink netdev lights"),
    SYSTEM_SETTINGS("System Settings", "Hostname, timezone & password", NavSection.SYSTEM, keywords = "hostname timezone password reboot"),
    ROUTERS("Manage Routers", "Saved routers & switching", NavSection.SYSTEM, keywords = "gateway profiles switch"),
    ABOUT("About", "Console information", NavSection.SYSTEM, keywords = "about bosetech"),

    DIAGNOSTICS("Diagnostics", "Ping, traceroute & DNS lookup", NavSection.TOOLS, keywords = "ping traceroute nslookup"),
    LOGS("Logs", "System & kernel log viewer", NavSection.TOOLS, keywords = "log error warning dmesg"),
    MORE("More", "All views, tools & settings", NavSection.SYSTEM, showInSidebar = false, keywords = "menu more");

    companion object {
        val sidebarRoutesBySection: Map<NavSection, List<ConsoleRoute>>
            get() = entries.filter { it.showInSidebar }.groupBy { it.section }
    }
}

enum class BottomTab(val label: String, val rootRoute: ConsoleRoute) {
    OVERVIEW("Overview", ConsoleRoute.OVERVIEW),
    DEVICES("Devices", ConsoleRoute.DEVICES),
    WIFI("Wi-Fi", ConsoleRoute.WIFI_MAIN),
    MORE("More", ConsoleRoute.MORE)
}
