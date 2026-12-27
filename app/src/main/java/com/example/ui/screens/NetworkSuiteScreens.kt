package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.BoseTechThemeTokens
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun WanSuiteScreen(
    snapshot: LiveRouterSnapshot?,
    wanConfig: WanConfigState,
    publicIpLookup: String,
    onReconnect: (String) -> Unit,
    onLookupPublicIp: () -> Unit,
    onTestInternet: () -> Unit,
    onRefresh: () -> Unit
) {
    val p = BoseTechThemeTokens.palette
    val wans = snapshot?.interfaces?.filter { it.name.startsWith("wan", true) }.orEmpty()

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(
                eyebrow = "Uplink",
                title = "Internet / WAN",
                subtitle = "WAN status, IPv6, dual-WAN detection, DDNS & public IP",
                actions = { ConsoleSecondaryButton("Refresh", onRefresh) }
            )
        }
        item {
            ConsoleCard {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Public IP & Health", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                    if (wanConfig.dualWanDetected) StatusPill("Dual WAN", p.accent)
                }
                Spacer(Modifier.height(6.dp))
                KeyValueRow("Public IP", publicIpLookup.ifBlank { wanConfig.publicIp.ifBlank { "Tap lookup" } })
                KeyValueRow("IPv6", if (wanConfig.ipv6Enabled) "Enabled" else "Disabled")
                if (wanConfig.dualWanDetected) {
                    KeyValueRow("Secondary WAN", "${wanConfig.secondaryWanName} (${if (wanConfig.secondaryWanUp) "Up" else "Down"})")
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConsoleSecondaryButton("Lookup Public IP", onLookupPublicIp, Modifier.weight(1f))
                    ConsolePrimaryButton("Test Internet", onTestInternet, Modifier.weight(1f))
                }
            }
        }
        if (wans.isEmpty()) {
            item { ConsoleCard { Text("No WAN interface detected in router dump.", color = p.textMuted) } }
        } else {
            items(wans, key = { it.name }) { iface ->
                ConsoleCard {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(iface.name.uppercase(), style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                        StatusPill(if (iface.up) "Connected" else "Down", if (iface.up) p.online else p.danger, showDot = true)
                    }
                    Spacer(Modifier.height(6.dp))
                    KeyValueRow("Protocol", iface.proto.uppercase().ifBlank { "—" })
                    KeyValueRow("Device", iface.device.ifBlank { "—" })
                    KeyValueRow("IPv4", iface.ipv4.ifBlank { "—" })
                    if (iface.ipv6.isNotBlank()) KeyValueRow("IPv6", iface.ipv6)
                    KeyValueRow("Gateway", iface.gateway.ifBlank { "—" })
                    KeyValueRow("DNS", iface.dnsServers.joinToString(", ").ifBlank { "—" })
                    KeyValueRow("Uptime", formatDuration(iface.uptimeSeconds))
                    Spacer(Modifier.height(8.dp))
                    ConsoleSecondaryButton("Reconnect ${iface.name.uppercase()}", { onReconnect(iface.name) }, Modifier.fillMaxWidth())
                }
            }
        }
        if (wanConfig.ddnsServices.isNotEmpty()) {
            item {
                ConsoleCard {
                    Text("DDNS Services", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    wanConfig.ddnsServices.forEach { d ->
                        KeyValueRow(d.domain.ifBlank { d.section }, if (d.enabled) "Active (${d.interfaceName})" else "Disabled")
                    }
                }
            }
        }
    }
}

@Composable
fun LocalNetworkScreen(
    snapshot: LiveRouterSnapshot?,
    dnsConfig: DnsConfigState,
    onSavePool: (String, String, String, Boolean) -> Unit,
    onOpenDns: () -> Unit
) {
    val p = BoseTechThemeTokens.palette
    val lan = snapshot?.interfaces?.firstOrNull { it.name.equals("lan", true) }
    var start by remember(dnsConfig) { mutableStateOf(dnsConfig.dhcpStart) }
    var limit by remember(dnsConfig) { mutableStateOf(dnsConfig.dhcpLimit) }
    var lease by remember(dnsConfig) { mutableStateOf(dnsConfig.leaseTime) }
    var enabled by remember(dnsConfig) { mutableStateOf(dnsConfig.dhcpEnabled) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "LAN", title = "Local Network", subtitle = "Bridge IP, DHCP server pool, interfaces & routing table", actions = {
                ConsoleSecondaryButton("DNS", onOpenDns)
            })
        }
        item {
            ConsoleCard {
                Text("LAN Interface", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                Spacer(Modifier.height(6.dp))
                KeyValueRow("IPv4 Address", lan?.ipv4?.ifBlank { "—" } ?: "—")
                KeyValueRow("Device", lan?.device?.ifBlank { "—" } ?: "—")
                KeyValueRow("MAC", lan?.mac?.ifBlank { "—" } ?: "—")
                KeyValueRow("MTU", if ((lan?.mtu ?: 0) > 0) "${lan?.mtu}" else "—")
                KeyValueRow("Active Leases", "${snapshot?.clients?.size ?: 0}")
            }
        }
        item {
            ConsoleCard {
                Text("DHCP Pool Settings", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                Spacer(Modifier.height(6.dp))
                LabeledSwitchRow("DHCP Server Enabled", "Assign IPv4 addresses automatically", enabled, { enabled = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConsoleTextField(start, { start = it.filter(Char::isDigit) }, "Start Offset", monospace = true, modifier = Modifier.weight(1f))
                    ConsoleTextField(limit, { limit = it.filter(Char::isDigit) }, "Pool Limit", monospace = true, modifier = Modifier.weight(1f))
                    ConsoleTextField(lease, { lease = it }, "Lease Time", monospace = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                ConsolePrimaryButton("Save DHCP Pool", { onSavePool(start, limit, lease, enabled) }, Modifier.fillMaxWidth())
            }
        }
        val routes = snapshot?.routes.orEmpty()
        if (routes.isNotEmpty()) {
            item {
                ConsoleCard {
                    Text("Routing Table (${routes.size})", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    routes.take(15).forEach { r ->
                        KeyValueRow(r.target, "${r.nexthop} via ${r.device}")
                    }
                }
            }
        }
    }
}

@Composable
fun DnsNamesScreen(
    dnsConfig: DnsConfigState,
    dnsError: String?,
    onSave: (DnsConfigState) -> Unit,
    onOpenAdGuard: () -> Unit
) {
    val p = BoseTechThemeTokens.palette
    var domain by remember(dnsConfig) { mutableStateOf(dnsConfig.domain) }
    var rebind by remember(dnsConfig) { mutableStateOf(dnsConfig.rebindProtection) }
    var domainNeeded by remember(dnsConfig) { mutableStateOf(dnsConfig.domainNeeded) }
    var localise by remember(dnsConfig) { mutableStateOf(dnsConfig.localiseQueries) }
    var authoritative by remember(dnsConfig) { mutableStateOf(dnsConfig.authoritative) }
    var serversText by remember(dnsConfig) { mutableStateOf(dnsConfig.forwarders.joinToString(", ")) }
    var selectedPreset by remember(dnsConfig) {
        mutableStateOf(DnsPreset.entries.firstOrNull { it.servers.isNotEmpty() && it.servers == dnsConfig.forwarders } ?: if (dnsConfig.forwarders.isEmpty()) DnsPreset.ISP else DnsPreset.CUSTOM)
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "dnsmasq", title = "DNS & Local Names", subtitle = "Local domain suffix, rebind protection & upstream resolvers", actions = {
                ConsoleSecondaryButton("AdGuard Home", onOpenAdGuard)
            })
        }
        if (!dnsError.isNullOrBlank()) {
            item { ConsoleCard(borderColor = p.danger.copy(alpha = 0.5f)) { Text(dnsError, color = p.danger, fontSize = 12.sp) } }
        }
        item {
            ConsoleCard {
                Text("Upstream DNS Presets", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    DnsPreset.entries.forEach { preset ->
                        FilterChipPill(preset.label, selectedPreset == preset, {
                            selectedPreset = preset
                            if (preset != DnsPreset.CUSTOM) serversText = preset.servers.joinToString(", ")
                        })
                    }
                }
                Spacer(Modifier.height(10.dp))
                ConsoleTextField(serversText, {
                    serversText = it
                    selectedPreset = DnsPreset.CUSTOM
                }, "Forwarder IPs (comma-separated)", monospace = true, placeholder = "1.1.1.1, 1.0.0.1")
                Spacer(Modifier.height(8.dp))
                ConsoleTextField(domain, { domain = it }, "Local Domain Suffix", monospace = true, placeholder = "lan")
                Spacer(Modifier.height(8.dp))
                LabeledSwitchRow("Rebind Protection", "Block upstream private IP responses", rebind, { rebind = it })
                LabeledSwitchRow("Domain Needed", "Don't forward plain names without dots", domainNeeded, { domainNeeded = it })
                LabeledSwitchRow("Localise Queries", "Return subnet-matched local IP records", localise, { localise = it })
                LabeledSwitchRow("Authoritative DHCP", "Respond faster for local clients", authoritative, { authoritative = it })
                Spacer(Modifier.height(12.dp))
                ConsolePrimaryButton("Save DNS Settings", {
                    val list = serversText.split(",", " ").map { it.trim() }.filter { it.isNotBlank() }
                    onSave(
                        dnsConfig.copy(
                            domain = domain.trim().ifBlank { "lan" },
                            local = "/${domain.trim().ifBlank { "lan" }}/",
                            rebindProtection = rebind, domainNeeded = domainNeeded,
                            localiseQueries = localise, authoritative = authoritative,
                            forwarders = list
                        )
                    )
                }, Modifier.fillMaxWidth())
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AdGuardHomeScreen(
    url: String,
    status: AdGuardStatusState,
    isChecking: Boolean,
    onSaveAndCheck: (String) -> Unit,
    onRefresh: () -> Unit
) {
    val p = BoseTechThemeTokens.palette
    val context = LocalContext.current
    var inputUrl by remember(url) { mutableStateOf(url) }
    var showEmbedded by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val safeUrl = remember(url) {
        val trimmed = url.trim()
        if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) trimmed else "http://$trimmed"
    }

    if (showEmbedded) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ConsoleSecondaryButton("Back", { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() else showEmbedded = false })
                    ConsoleSecondaryButton("Reload", { webViewRef?.reload() })
                }
                ConsoleSecondaryButton("Close Console", { showEmbedded = false })
            }
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = WebViewClient()
                        loadUrl(safeUrl)
                        webViewRef = this
                    }
                },
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).border(1.dp, p.border, RoundedCornerShape(12.dp))
            )
        }
        return
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "DNS Filtering", title = "AdGuard Home", subtitle = "Check status, open in browser, or launch embedded dashboard", actions = {
                ConsoleSecondaryButton("Check", onRefresh)
            })
        }
        item {
            ConsoleCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = if (status.reachable) p.online else p.warning)
                        Text("AdGuard Home Status", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                    }
                    StatusPill(
                        label = when {
                            isChecking -> "Checking…"
                            status.reachable -> "Online (${status.latencyMs}ms)"
                            else -> "Unreachable"
                        },
                        color = if (status.reachable) p.online else p.warning,
                        showDot = true
                    )
                }
                Spacer(Modifier.height(8.dp))
                KeyValueRow("Endpoint", safeUrl)
                KeyValueRow("HTTP Status", if (status.statusCode > 0) "${status.statusCode}" else "—")
                KeyValueRow("State", status.protectionLabel, monospaceValue = false)
                if (!status.error.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(status.error, color = p.danger, fontSize = 12.sp)
                }
            }
        }
        item {
            ConsoleCard {
                ConsoleTextField(inputUrl, { inputUrl = it }, "AdGuard Home URL", monospace = true, placeholder = "http://192.168.1.1:3000")
                Spacer(Modifier.height(10.dp))
                ConsolePrimaryButton(if (isChecking) "Testing…" else "Save & Check Connection", { onSaveAndCheck(inputUrl.trim()) }, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConsoleSecondaryButton("Open Embedded", { showEmbedded = true }, Modifier.weight(1f))
                    OutlinedButton(
                        onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))) }
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = p.accent)
                        Spacer(Modifier.width(6.dp))
                        Text("Browser", color = p.accent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun SegmentsScreen(
    segments: List<VlanSegmentItem>,
    onCreate: (String, Int, String) -> Unit,
    onDelete: (VlanSegmentItem) -> Unit
) {
    val p = BoseTechThemeTokens.palette
    var showCreate by remember { mutableStateOf(false) }
    val templates = listOf(Triple("Guest", 20, "192.168.20.1"), Triple("IoT", 30, "192.168.30.1"), Triple("Kids", 40, "192.168.40.1"), Triple("Cameras", 50, "192.168.50.1"))

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "Isolation", title = "Segments / VLANs", subtitle = "Separate guest, IoT, kids, and camera networks", actions = {
                ConsolePrimaryButton("+ New", { showCreate = true })
            })
        }
        item {
            ConsoleCard {
                Text("Quick Templates", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    templates.forEach { (nm, tag, ip) ->
                        ConsoleSecondaryButton("$nm (.$tag)", { onCreate(nm.lowercase(), tag, ip) })
                    }
                }
            }
        }
        if (segments.isEmpty()) {
            item { ConsoleCard { Text("No custom VLAN segments found on this router.", color = p.textMuted) } }
        } else {
            items(segments, key = { it.section }) { seg ->
                ConsoleCard(padding = 14.dp) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text("${seg.name} • VLAN ${seg.vlanTag}", fontWeight = FontWeight.Bold, color = p.textPrimary)
                            Text("${seg.ipv4.ifBlank { "No IP" }} • ${seg.device}", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = p.textMuted)
                        }
                        StatusPill(if (seg.up) "Up" else "Down", if (seg.up) p.online else p.textMuted)
                    }
                    Spacer(Modifier.height(8.dp))
                    ConsoleDangerButton("Delete Segment", { onDelete(seg) })
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("iot") }
        var tag by remember { mutableStateOf("30") }
        var ip by remember { mutableStateOf("192.168.30.1") }
        AlertDialog(
            onDismissRequest = { showCreate = false }, containerColor = p.card,
            title = { Text("Create VLAN Segment", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConsoleTextField(name, { name = it }, "Segment Name", placeholder = "guest")
                    ConsoleTextField(tag, { tag = it.filter(Char::isDigit) }, "VLAN Tag ID", monospace = true)
                    ConsoleTextField(ip, { ip = it }, "Gateway IPv4", monospace = true)
                }
            },
            confirmButton = {
                ConsolePrimaryButton("Create", {
                    val t = tag.toIntOrNull() ?: 20
                    if (name.isNotBlank() && ip.isNotBlank()) onCreate(name.trim(), t, ip.trim())
                    showCreate = false
                })
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel", color = p.textSecondary) } }
        )
    }
}

@Composable
fun OperationModeScreen(
    currentMode: OperationMode,
    snapshot: LiveRouterSnapshot?,
    onSelectMode: (OperationMode) -> Unit
) {
    val p = BoseTechThemeTokens.palette
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "Role", title = "Operation Mode", subtitle = "Current topology role for ${snapshot?.hostname ?: "router"}")
        }
        items(OperationMode.entries) { mode ->
            val selected = mode == currentMode
            ConsoleCard(
                borderColor = if (selected) p.accent else p.border,
                backgroundColor = if (selected) p.accentTint else p.card,
                onClick = { onSelectMode(mode) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text(mode.title, style = MaterialTheme.typography.titleMedium, color = if (selected) p.accent else p.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(mode.subtitle, fontSize = 12.sp, color = p.textSecondary)
                    }
                    if (selected) StatusPill("Active", p.accent, showDot = true)
                }
            }
        }
    }
}
