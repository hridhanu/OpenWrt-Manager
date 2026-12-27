package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.BoseTechThemeTokens
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun SmartQueueSuiteScreen(
    config: SqQueueConfig?,
    error: String?,
    snapshot: LiveRouterSnapshot?,
    onRefresh: () -> Unit,
    onSave: (Boolean, String, Int, Int, QueueMode) -> Unit
) {
    val p = BoseTechThemeTokens.palette
    val wanDev = snapshot?.interfaces?.firstOrNull { it.name.startsWith("wan", true) }?.device?.ifBlank { "eth0" } ?: "eth0"
    var enabled by remember(config) { mutableStateOf(config?.enabled ?: false) }
    var ifName by remember(config) { mutableStateOf(config?.interfaceName?.ifBlank { wanDev } ?: wanDev) }
    var downKbps by remember(config) { mutableStateOf((config?.downloadKbps ?: 0).toString()) }
    var upKbps by remember(config) { mutableStateOf((config?.uploadKbps ?: 0).toString()) }
    var mode by remember(config) {
        mutableStateOf(QueueMode.entries.firstOrNull { it.title == config?.modeName } ?: QueueMode.CAKE_PIECE)
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(
                eyebrow = "Traffic Shaping",
                title = "Smart Queue / QoS",
                subtitle = "CAKE SQM & FQ_CoDel bufferbloat mitigation",
                actions = { ConsoleSecondaryButton("Refresh", onRefresh) }
            )
        }
        if (!error.isNullOrBlank()) {
            item { ConsoleCard(borderColor = p.danger.copy(alpha = 0.5f)) { Text(error, color = p.danger, fontSize = 12.sp) } }
        }
        if (config?.isNewSection == true) {
            item {
                ConsoleCard(borderColor = p.warning.copy(alpha = 0.5f), backgroundColor = p.warning.copy(alpha = 0.1f)) {
                    Text("No active SQM section detected yet. Saving below creates '${config.section}' and restarts Smart Queue.", color = p.warning, fontSize = 12.sp)
                }
            }
        }
        item {
            ConsoleCard {
                LabeledSwitchRow("Enable Smart Queue (SQM)", "Applies traffic shaping and restarts /etc/init.d/sqm", enabled, { enabled = it })
                Spacer(Modifier.height(10.dp))
                ConsoleTextField(ifName, { ifName = it }, "WAN Interface Device", monospace = true, placeholder = "eth0 / pppoe-wan")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConsoleTextField(downKbps, { downKbps = it.filter(Char::isDigit) }, "Download (Kbps)", monospace = true, modifier = Modifier.weight(1f))
                    ConsoleTextField(upKbps, { upKbps = it.filter(Char::isDigit) }, "Upload (Kbps)", monospace = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(4.dp))
                Text("Tip: set ~90–95% of your real line speed in Kbps (e.g. 90000 = 90 Mbps).", fontSize = 11.sp, color = p.textMuted)
                Spacer(Modifier.height(10.dp))
                Text("Queue Discipline / Script", style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    QueueMode.entries.forEach { m ->
                        val active = mode == m
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                .background(if (active) p.accentTint else p.inputBg)
                                .border(1.dp, if (active) p.accent else p.border, RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(m.title, fontWeight = FontWeight.Bold, color = if (active) p.accent else p.textPrimary, fontSize = 13.sp)
                                Text("${m.qdisc} • ${m.script}", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = p.textMuted)
                            }
                            RadioButton(selected = active, onClick = { mode = m })
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                ConsolePrimaryButton("Save & Apply Smart Queue", {
                    onSave(enabled, ifName.trim().ifBlank { wanDev }, downKbps.toIntOrNull() ?: 0, upKbps.toIntOrNull() ?: 0, mode)
                }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun SpeedUptimeScreen(
    records: List<SpeedTestRecord>,
    uptimeStats: UptimeStats,
    isTesting: Boolean,
    onCheckConnectivity: () -> Unit,
    onRunSpeedTest: (String, String) -> Unit,
    onClear: () -> Unit,
    onToast: (String) -> Unit
) {
    val p = BoseTechThemeTokens.palette
    val context = LocalContext.current
    val servers = listOf("Cloudflare Edge" to "https://speed.cloudflare.com/__down?bytes=10000000", "Fast Test (2MB)" to "https://speed.cloudflare.com/__down?bytes=2000000")
    var selected by remember { mutableStateOf(servers.first()) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "Performance", title = "Speed & Uptime", subtitle = "Real throughput tests, latency & availability history", actions = {
                if (records.isNotEmpty()) {
                    IconButton(onClick = {
                        val csv = buildString {
                            appendLine("Timestamp,Server,DownloadMbps,UploadMbps,LatencyMs")
                            records.forEach { appendLine("${it.timestampLabel},${it.serverLabel},${"%.2f".format(it.downloadMbps)},${"%.2f".format(it.uploadMbps)},${"%.1f".format(it.latencyMs)}") }
                        }
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Speed Tests CSV", csv))
                        onToast("Copied speed history CSV")
                    }) { Icon(Icons.Rounded.Download, contentDescription = "Export CSV", tint = p.accent) }
                }
            })
        }
        item {
            ConsoleCard {
                Text("Availability Monitor", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                Spacer(Modifier.height(6.dp))
                KeyValueRow("Checks Run", "${uptimeStats.checksCount}")
                KeyValueRow("Outages", "${uptimeStats.outageCount}")
                KeyValueRow("Availability", "${"%.1f".format(uptimeStats.availabilityPercent)}%")
                KeyValueRow("Last Check", uptimeStats.lastCheckMessage, monospaceValue = false)
                Spacer(Modifier.height(8.dp))
                ConsoleSecondaryButton("Check Internet Reachability", onCheckConnectivity, Modifier.fillMaxWidth())
            }
        }
        item {
            ConsoleCard {
                Text("Run Speed Test", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    servers.forEach { s -> FilterChipPill(s.first, selected == s, { selected = s }) }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConsolePrimaryButton(if (isTesting) "Testing…" else "Run Test", { onRunSpeedTest(selected.first, selected.second) }, Modifier.weight(1f), enabled = !isTesting)
                    if (records.isNotEmpty()) ConsoleDangerButton("Clear", onClear)
                }
            }
        }
        if (records.isEmpty()) {
            item { ConsoleCard { Text("No speed test results recorded yet.", color = p.textMuted) } }
        } else {
            items(records, key = { it.id }) { rec ->
                ConsoleCard(padding = 12.dp) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text(rec.serverLabel, fontWeight = FontWeight.Bold, color = p.textPrimary)
                            Text(rec.timestampLabel, fontSize = 11.sp, color = p.textMuted)
                        }
                        StatusPill("${"%.0f".format(rec.latencyMs)} ms", p.online)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("${"%.2f".format(rec.downloadMbps)} Mbps ↓   •   ${"%.2f".format(rec.uploadMbps)} Mbps ↑", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = p.accent, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun VpnSuiteScreen(
    vpnState: VpnFullState,
    isLoading: Boolean,
    onRefresh: () -> Unit
) {
    val p = BoseTechThemeTokens.palette
    var tab by remember { mutableStateOf("WireGuard") }
    var qrPeer by remember { mutableStateOf<VpnPeerItem?>(null) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "Encrypted Tunnels", title = "VPN", subtitle = "WireGuard, OpenVPN & Tailscale live status", actions = {
                ConsoleSecondaryButton(if (isLoading) "Loading…" else "Refresh", onRefresh)
            })
        }
        item {
            SubTabBar(listOf("WireGuard" to "WireGuard", "OpenVPN" to "OpenVPN", "Tailscale" to "Tailscale"), tab, { tab = it })
        }
        when (tab) {
            "WireGuard" -> {
                val wgIfs = vpnState.interfaces.filter { it.kind == "WireGuard" }
                if (wgIfs.isEmpty()) {
                    item { ConsoleCard { Text(if (vpnState.wireguardInstalled) "No WireGuard tunnels configured." else "WireGuard package not detected on this router.", color = p.textMuted) } }
                } else {
                    items(wgIfs, key = { it.name }) { iface ->
                        ConsoleCard {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text(iface.name, style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                                StatusPill(if (iface.up) "Up" else "Down", if (iface.up) p.online else p.danger, showDot = true)
                            }
                            KeyValueRow("Address", iface.address.ifBlank { "—" })
                            KeyValueRow("Listen Port", iface.listenPort.ifBlank { "—" })
                            iface.peers.forEach { peer ->
                                Spacer(Modifier.height(6.dp))
                                HorizontalDivider(color = p.border)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.weight(1f)) {
                                        Text(peer.name.ifBlank { peer.publicKey.take(12) + "…" }, fontWeight = FontWeight.Bold, color = p.textPrimary, fontSize = 13.sp)
                                        Text("${peer.allowedIps} • RX ${formatBytes(peer.rxBytes)} / TX ${formatBytes(peer.txBytes)}", fontSize = 11.sp, color = p.textMuted)
                                    }
                                    ConsoleSecondaryButton("QR", { qrPeer = peer })
                                }
                            }
                        }
                    }
                }
            }
            "OpenVPN" -> {
                val ovpn = vpnState.interfaces.filter { it.kind == "OpenVPN" }
                if (ovpn.isEmpty()) {
                    item { ConsoleCard { Text(if (vpnState.openvpnInstalled) "No active OpenVPN profiles found." else "OpenVPN not installed on this router.", color = p.textMuted) } }
                } else {
                    items(ovpn, key = { it.name }) { iface ->
                        ConsoleCard {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(iface.name, fontWeight = FontWeight.Bold, color = p.textPrimary)
                                StatusPill(if (iface.up) "Running" else "Stopped", if (iface.up) p.online else p.textMuted)
                            }
                        }
                    }
                }
            }
            else -> {
                item {
                    ConsoleCard {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Tailscale Mesh", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                            StatusPill(
                                when {
                                    !vpnState.tailscaleInstalled -> "Not installed"
                                    vpnState.tailscaleRunning -> "Connected"
                                    else -> "Stopped"
                                },
                                if (vpnState.tailscaleRunning) p.online else p.warning
                            )
                        }
                        if (vpnState.tailscaleInstalled) {
                            Spacer(Modifier.height(6.dp))
                            KeyValueRow("Tailnet IP", vpnState.tailscaleIp.ifBlank { "—" })
                            KeyValueRow("Hostname", vpnState.tailscaleHostname.ifBlank { "—" })
                        }
                    }
                }
            }
        }
    }

    qrPeer?.let { peer ->
        AlertDialog(
            onDismissRequest = { qrPeer = null }, containerColor = p.card,
            title = { Text("Peer QR Share", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    QrCodeCanvas(seed = peer.publicKey.ifBlank { peer.name }, size = 160.dp)
                    Spacer(Modifier.height(8.dp))
                    Text(peer.allowedIps, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = p.textSecondary)
                }
            },
            confirmButton = { TextButton(onClick = { qrPeer = null }) { Text("Close", color = p.accent) } }
        )
    }
}

@Composable
fun AccessMapScreen(
    fwState: FirewallState?,
    isLoading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onAddPortForward: (String, String, String, String, String) -> Unit,
    onDeleteSection: (String, String) -> Unit
) {
    val p = BoseTechThemeTokens.palette
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "fw4 Firewall", title = "Access Map", subtitle = "Zone-to-zone reachability, rules & port forwards", actions = {
                ConsoleSecondaryButton(if (isLoading) "…" else "Refresh", onRefresh)
                ConsolePrimaryButton("+ Forward", { showAdd = true })
            })
        }
        if (!error.isNullOrBlank()) {
            item { ConsoleCard(borderColor = p.danger.copy(alpha = 0.5f)) { Text(error, color = p.danger, fontSize = 12.sp) } }
        }
        item {
            ConsoleCard {
                Text("Firewall Zones (${fwState?.zones?.size ?: 0})", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                Spacer(Modifier.height(6.dp))
                Text("Hardware/Software Flow Offloading: ${if (fwState?.flowOffloading == true) "Enabled" else "Off"}", fontSize = 12.sp, color = p.textMuted)
                Spacer(Modifier.height(8.dp))
                fwState?.zones.orEmpty().forEach { z ->
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(z.name.uppercase(), fontWeight = FontWeight.Bold, color = p.textPrimary, fontSize = 13.sp)
                            Text("Nets: ${z.networks.joinToString(", ").ifBlank { "none" }}", fontSize = 11.sp, color = p.textMuted)
                        }
                        Text("IN:${z.input} OUT:${z.output} FWD:${z.forward}", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = p.accent)
                    }
                }
            }
        }
        if (!fwState?.forwardings.isNullOrEmpty()) {
            item {
                ConsoleCard {
                    Text("Allowed Zone Forwardings", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    fwState!!.forwardings.forEach { (src, dst) ->
                        KeyValueRow(src.uppercase(), "→ ${dst.uppercase()}", valueColor = p.online)
                    }
                }
            }
        }
        item { Text("PORT FORWARDS (${fwState?.forwards?.size ?: 0})", style = MaterialTheme.typography.labelSmall, color = p.accent) }
        items(fwState?.forwards.orEmpty(), key = { it.id }) { fwd ->
            ConsoleCard(padding = 12.dp) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text(fwd.name, fontWeight = FontWeight.Bold, color = p.textPrimary, fontSize = 13.sp)
                        Text("${fwd.proto.uppercase()} ${fwd.srcPort} → ${fwd.destIp}:${fwd.destPort}", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = p.textMuted)
                    }
                    IconButton(onClick = { onDeleteSection(fwd.id, fwd.name) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete forward", tint = p.danger)
                    }
                }
            }
        }
        item { Text("TRAFFIC RULES (${fwState?.rules?.size ?: 0})", style = MaterialTheme.typography.labelSmall, color = p.accent) }
        items(fwState?.rules.orEmpty().take(20), key = { it.id }) { rule ->
            ConsoleCard(padding = 12.dp) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text(rule.name, fontWeight = FontWeight.SemiBold, color = p.textPrimary, fontSize = 13.sp)
                        Text("${rule.src} → ${rule.dest} • ${rule.target}${if (rule.srcMac.isNotBlank()) " • ${rule.srcMac}" else ""}", fontSize = 11.sp, color = p.textMuted)
                    }
                    StatusPill(rule.target, if (rule.target.equals("ACCEPT", true)) p.online else p.danger)
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var proto by remember { mutableStateOf("tcp") }
        var extP by remember { mutableStateOf("8080") }
        var ip by remember { mutableStateOf("192.168.1.10") }
        var intP by remember { mutableStateOf("80") }
        AlertDialog(
            onDismissRequest = { showAdd = false }, containerColor = p.card,
            title = { Text("Add Port Forward", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConsoleTextField(name, { name = it }, "Rule Name", placeholder = "Home Server")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("tcp", "udp", "tcp udp").forEach { pr -> FilterChipPill(pr.uppercase(), proto == pr, { proto = pr }) }
                    }
                    ConsoleTextField(extP, { extP = it.filter(Char::isDigit) }, "External Port", monospace = true)
                    ConsoleTextField(ip, { ip = it }, "Internal IP", monospace = true)
                    ConsoleTextField(intP, { intP = it.filter(Char::isDigit) }, "Internal Port", monospace = true)
                }
            },
            confirmButton = {
                ConsolePrimaryButton("Create", {
                    onAddPortForward(name.ifBlank { "Port $extP" }, proto, extP, ip, intP)
                    showAdd = false
                })
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel", color = p.textSecondary) } }
        )
    }
}
