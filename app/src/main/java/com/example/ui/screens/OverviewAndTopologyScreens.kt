package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.ConsoleRoute
import com.example.ui.LiveThroughputState
import com.example.ui.components.*
import com.example.ui.theme.BoseTechThemeTokens
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun OverviewScreen(
    snapshot: LiveRouterSnapshot?,
    throughput: LiveThroughputState,
    pollError: String?,
    parentalRules: Map<String, DeviceParentalRule>,
    speedTests: List<SpeedTestRecord>,
    onRefresh: () -> Unit,
    onNavigate: (ConsoleRoute) -> Unit
) {
    val p = BoseTechThemeTokens.palette
    val wan = snapshot?.interfaces?.firstOrNull { it.name.equals("wan", true) }
        ?: snapshot?.interfaces?.firstOrNull { it.name.startsWith("wan", true) }
    val onlineClients = snapshot?.clients?.filter { it.isOnline }.orEmpty()
    val wifiCount = onlineClients.count { it.isWireless }
    val wiredCount = onlineClients.count { !it.isWireless }
    val blockedCount = snapshot?.clients?.count { it.isBlocked } ?: 0
    val pausedCount = parentalRules.values.count { it.paused }
    val parentalCount = parentalRules.values.count { it.scheduleEnabled || it.paused }
    val limitedCount = parentalRules.values.count { it.downLimitMbps > 0 || it.upLimitMbps > 0 }
    val latestSpeed = speedTests.firstOrNull()

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (!pollError.isNullOrBlank()) {
            item {
                ConsoleCard(borderColor = p.danger.copy(alpha = 0.55f), backgroundColor = p.danger.copy(alpha = 0.1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = p.danger)
                        Column(Modifier.weight(1f)) {
                            Text("Connection issue", color = p.danger, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(pollError, color = p.textSecondary, fontSize = 12.sp)
                        }
                        ConsoleSecondaryButton("Retry", onClick = onRefresh)
                    }
                }
            }
        }

        // Internet status card
        item {
            ConsoleCard(onClick = { onNavigate(ConsoleRoute.WAN) }) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(p.accentTint)
                        ) {
                            Icon(Icons.Rounded.Public, contentDescription = null, tint = p.accent)
                        }
                        Column {
                            Text("Internet Status", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                            Text(
                                snapshot?.model ?: "Connecting to router…",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    StatusPill(
                        label = if (wan?.up == true) "Online" else if (snapshot == null) "Loading" else "Offline",
                        color = if (wan?.up == true) p.online else if (snapshot == null) p.warning else p.danger,
                        showDot = true
                    )
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = p.border)
                Spacer(Modifier.height(8.dp))
                KeyValueRow("WAN IP", wan?.ipv4?.ifBlank { "—" } ?: "—")
                KeyValueRow("Protocol", wan?.proto?.uppercase()?.ifBlank { "—" } ?: "—")
                KeyValueRow("Gateway", wan?.gateway?.ifBlank { "—" } ?: "—")
                KeyValueRow("Uptime", snapshot?.uptimeLabel ?: "—")
            }
        }

        // Live speed graph + latest speed test
        item {
            ConsoleCard(onClick = { onNavigate(ConsoleRoute.SPEED_UPTIME) }) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ShowChart, contentDescription = null, tint = p.accent, modifier = Modifier.size(20.dp))
                        Text("Live Throughput", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                    }
                    if (latestSpeed != null) {
                        StatusPill("${"%.0f".format(latestSpeed.downloadMbps)}↓ / ${"%.0f".format(latestSpeed.uploadMbps)}↑", p.accent)
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (throughput.rxBpsSeries.size >= 2) {
                    LiveSpeedChart(
                        downloadSeries = throughput.rxBpsSeries,
                        uploadSeries = throughput.txBpsSeries,
                        modifier = Modifier.height(110.dp)
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(8.dp)).background(p.inputBg)
                    ) {
                        Text("Sampling live WAN traffic…", color = p.textMuted, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Download", fontSize = 11.sp, color = p.textMuted)
                        Text(formatRateBps(throughput.currentRxBps), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = p.accent, fontSize = 14.sp)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Upload", fontSize = 11.sp, color = p.textMuted)
                        Text(formatRateBps(throughput.currentTxBps), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = p.online, fontSize = 14.sp)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Total RX / TX", fontSize = 11.sp, color = p.textMuted)
                        Text(
                            "${formatBytes(snapshot?.totalRxBytes ?: 0)} / ${formatBytes(snapshot?.totalTxBytes ?: 0)}",
                            fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.SemiBold, color = p.textSecondary, fontSize = 11.sp, maxLines = 1
                        )
                    }
                }
            }
        }

        // Device breakdown & Wi-Fi summary row
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ConsoleCard(
                    modifier = Modifier.weight(1f).testTag("overview_devices_card"),
                    onClick = { onNavigate(ConsoleRoute.DEVICES) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Devices, contentDescription = null, tint = p.accent, modifier = Modifier.size(18.dp))
                        Text("Devices", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("${onlineClients.size} Online", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = p.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text("$wifiCount Wi-Fi • $wiredCount Wired", fontSize = 11.sp, color = p.textSecondary)
                    Text("${snapshot?.clients?.size ?: 0} Managed Total", fontSize = 11.sp, color = p.textMuted)
                }

                val activeRadios = snapshot?.radios?.filter { it.up }.orEmpty()
                ConsoleCard(
                    modifier = Modifier.weight(1f).testTag("overview_wifi_card"),
                    onClick = { onNavigate(ConsoleRoute.WIFI_MAIN) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Wifi, contentDescription = null, tint = p.online, modifier = Modifier.size(18.dp))
                        Text("Wi-Fi & Radios", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("${activeRadios.size} Active", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = p.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        activeRadios.firstOrNull()?.ssid ?: "No active SSID",
                        fontSize = 11.sp, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        activeRadios.map { it.bandLabel }.distinct().joinToString(" • ").ifBlank { "—" },
                        fontSize = 11.sp, color = p.textMuted
                    )
                }
            }
        }

        // Security counters (fw4, blocked, paused, parental, limited)
        item {
            ConsoleCard(onClick = { onNavigate(ConsoleRoute.ACCESS_MAP) }) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = p.online, modifier = Modifier.size(20.dp))
                        Text("Security & Controls", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                    }
                    StatusPill(
                        label = if (snapshot?.fwActive == true) "fw4 Active" else "fw4 Unknown",
                        color = if (snapshot?.fwActive == true) p.online else p.warning,
                        showDot = true
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SecurityMiniCounter("Blocked", blockedCount, if (blockedCount > 0) p.danger else p.textMuted, Modifier.weight(1f))
                    SecurityMiniCounter("Paused", pausedCount, if (pausedCount > 0) p.warning else p.textMuted, Modifier.weight(1f))
                    SecurityMiniCounter("Parental", parentalCount, if (parentalCount > 0) p.accent else p.textMuted, Modifier.weight(1f))
                    SecurityMiniCounter("Limited", limitedCount, if (limitedCount > 0) p.warning else p.textMuted, Modifier.weight(1f))
                }
                if ((snapshot?.activeConnections ?: 0) > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text("${snapshot!!.activeConnections} active NAT / firewall sessions", fontSize = 11.sp, color = p.textMuted)
                }
            }
        }

        // System health & resources
        item {
            ConsoleCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("System Resources", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                    val temp = snapshot?.temperatureC
                    if (temp != null) {
                        StatusPill("$temp°C", if (temp >= 75) p.danger else if (temp >= 62) p.warning else p.online)
                    }
                }
                Spacer(Modifier.height(10.dp))
                val cpu = snapshot?.cpuLoadPercent ?: 0
                val ram = snapshot?.ramUsedPercent ?: 0
                val ov = snapshot?.storage?.overlayUsedPercent ?: 0
                val tmp = snapshot?.storage?.tmpUsedPercent ?: 0
                ProgressMetricRow("CPU Load (1m ${"%.2f".format(snapshot?.loadAvg1m ?: 0.0)})", cpu, if (cpu > 85) p.danger else if (cpu > 65) p.warning else p.accent)
                Spacer(Modifier.height(8.dp))
                ProgressMetricRow("RAM (${snapshot?.ramUsedMb ?: 0} / ${snapshot?.ramTotalMb ?: 0} MB)", ram, if (ram > 85) p.danger else p.online)
                Spacer(Modifier.height(8.dp))
                ProgressMetricRow("Storage /overlay (${snapshot?.storage?.overlayUsedMb ?: 0} / ${snapshot?.storage?.overlayTotalMb ?: 0} MB)", ov, if (ov > 85) p.warning else p.linkNodes)
                Spacer(Modifier.height(8.dp))
                ProgressMetricRow("RAM Disk /tmp (${snapshot?.storage?.tmpUsedMb ?: 0} / ${snapshot?.storage?.tmpTotalMb ?: 0} MB)", tmp, p.band6G)
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = p.border)
                Spacer(Modifier.height(8.dp))
                val healthMsg = when {
                    snapshot == null -> "Waiting for telemetry…"
                    wan?.up != true -> "WAN link appears down — check Internet / WAN."
                    cpu > 85 || ram > 90 -> "High system resource usage detected."
                    else -> "All core router services healthy • BoseTech OS ${snapshot.releaseVersion}"
                }
                Text(healthMsg, fontSize = 12.sp, color = p.textSecondary)
            }
        }

        // Physical port indicator
        item {
            val wanUp = wan?.up == true
            val lanIf = snapshot?.interfaces?.firstOrNull { it.name.equals("lan", true) }
            val ports = listOf(
                Triple("WAN", wanUp, wan?.device?.ifBlank { "uplink" } ?: "uplink"),
                Triple("LAN1", lanIf?.up == true, "1G"),
                Triple("LAN2", wiredCount >= 1, if (wiredCount >= 1) "Link" else "Idle"),
                Triple("LAN3", wiredCount >= 2, if (wiredCount >= 2) "Link" else "Idle"),
                Triple("LAN4", wiredCount >= 3, if (wiredCount >= 3) "Link" else "Idle")
            )
            PhysicalPortsStrip(ports = ports, onPortClick = { onNavigate(ConsoleRoute.LOCAL_NETWORK) })
        }

        // Quick action shortcuts
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                QuickActionTile("Topology", Icons.Rounded.Hub, p.accent, { onNavigate(ConsoleRoute.TOPOLOGY) }, Modifier.weight(1f))
                QuickActionTile("AdGuard", Icons.Rounded.VerifiedUser, p.online, { onNavigate(ConsoleRoute.ADGUARD_HOME) }, Modifier.weight(1f))
                QuickActionTile("Doctor", Icons.Rounded.HealthAndSafety, p.warning, { onNavigate(ConsoleRoute.NETWORK_DOCTOR) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SecurityMiniCounter(label: String, count: Int, color: Color, modifier: Modifier) {
    val p = BoseTechThemeTokens.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(p.inputBg)
            .border(1.dp, p.border, RoundedCornerShape(8.dp))
            .padding(vertical = 8.dp)
    ) {
        Text("$count", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = color)
        Text(label, fontSize = 10.sp, color = p.textMuted)
    }
}

@Composable
private fun QuickActionTile(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, onClick: () -> Unit, modifier: Modifier) {
    val p = BoseTechThemeTokens.palette
    ConsoleCard(modifier = modifier, padding = 12.dp, onClick = onClick) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary, maxLines = 1)
        }
    }
}

@Composable
fun TopologyScreen(
    snapshot: LiveRouterSnapshot?,
    adoptedBeacons: List<MeshNodeItem>,
    autoRefresh: Boolean,
    onToggleAutoRefresh: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onInspectDevice: (String) -> Unit,
    displayName: (LiveClient) -> String
) {
    val p = BoseTechThemeTokens.palette
    var query by remember { mutableStateOf("") }
    val clients = snapshot?.clients.orEmpty()
    val filtered = clients.filter {
        query.isBlank() || displayName(it).contains(query, true) || it.ip.contains(query, true) || it.mac.contains(query, true) || it.bandLabel.contains(query, true)
    }
    val c24 = clients.count { it.isOnline && it.bandLabel.contains("2.4") }
    val c5 = clients.count { it.isOnline && it.bandLabel.contains("5") }
    val cWired = clients.count { it.isOnline && !it.isWireless }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            PageHeader(
                eyebrow = "Network Map",
                title = "Topology",
                subtitle = "Live hierarchy across Internet, gateway, bands, wired links & beacons",
                actions = {
                    ConsoleSecondaryButton("Refresh", onClick = onRefresh)
                }
            )
        }
        item {
            ConsoleCard(padding = 12.dp) {
                LabeledSwitchRow(
                    title = "Auto-refresh topology",
                    subtitle = "Poll live node and client counts automatically",
                    checked = autoRefresh,
                    onCheckedChange = onToggleAutoRefresh
                )
            }
        }
        item {
            ConsoleCard(padding = 14.dp) {
                val wanUp = snapshot?.interfaces?.any { it.name.startsWith("wan", true) && it.up } == true
                Box(modifier = Modifier.fillMaxWidth().height(250.dp)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val inet = Offset(cx, size.height * 0.14f)
                        val gw = Offset(cx, size.height * 0.48f)
                        val b24 = Offset(size.width * 0.16f, size.height * 0.84f)
                        val b5 = Offset(size.width * 0.39f, size.height * 0.84f)
                        val bw = Offset(size.width * 0.62f, size.height * 0.84f)
                        val bm = Offset(size.width * 0.85f, size.height * 0.84f)

                        drawLine(if (wanUp) p.online else p.danger, inet, gw, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(p.warning, gw, b24, strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(p.accent, gw, b5, strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(p.online, gw, bw, strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(p.linkNodes, gw, bm, strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)

                        fun drawNode(center: Offset, color: Color, radiusDp: Float) {
                            drawCircle(color.copy(alpha = 0.22f), radius = (radiusDp + 6f).dp.toPx(), center = center)
                            drawCircle(p.card, radius = radiusDp.dp.toPx(), center = center)
                            drawCircle(color, radius = radiusDp.dp.toPx(), center = center, style = Stroke(width = 2.5.dp.toPx()))
                        }
                        drawNode(inet, if (wanUp) p.online else p.danger, 18f)
                        drawNode(gw, p.accent, 24f)
                        drawNode(b24, p.warning, 16f)
                        drawNode(b5, p.accent, 16f)
                        drawNode(bw, p.online, 16f)
                        drawNode(bm, p.linkNodes, 16f)
                    }
                    // Node labels overlay
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                        Box(Modifier.fillMaxWidth().padding(top = 0.dp), contentAlignment = Alignment.Center) {
                            Text("Internet • ${if (wanUp) "Up" else "Down"}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (wanUp) p.online else p.danger)
                        }
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(snapshot?.hostname ?: "Gateway", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = p.textPrimary, modifier = Modifier.padding(top = 34.dp))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            TopoCountLabel("2.4 GHz", "$c24", p.warning)
                            TopoCountLabel("5 GHz", "$c5", p.accent)
                            TopoCountLabel("Wired", "$cWired", p.online)
                            TopoCountLabel("Beacons", "${adoptedBeacons.size}", p.linkNodes)
                        }
                    }
                }
            }
        }
        item {
            ConsoleCard {
                Text("Gateway Info", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                Spacer(Modifier.height(6.dp))
                KeyValueRow("Model", snapshot?.model ?: "—", monospaceValue = false)
                KeyValueRow("Firmware", snapshot?.releaseVersion ?: "—")
                KeyValueRow("Kernel", snapshot?.kernelVersion ?: "—")
                KeyValueRow("Uptime", snapshot?.uptimeLabel ?: "—")
            }
        }
        item {
            ConsoleTextField(query, { query = it }, "", placeholder = "Search connected devices by name, IP, MAC, or band…")
        }
        if (filtered.isEmpty()) {
            item {
                ConsoleCard { Text("No devices match your search.", color = p.textMuted, fontSize = 13.sp) }
            }
        } else {
            items(filtered, key = { it.mac }) { client ->
                val bandColor = when {
                    client.isBlocked -> p.danger
                    client.bandLabel.contains("5") -> p.accent
                    client.bandLabel.contains("2.4") -> p.warning
                    client.isWireless -> p.band6G
                    else -> p.online
                }
                ConsoleCard(padding = 12.dp, onClick = { onInspectDevice(client.mac) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text(displayName(client), fontWeight = FontWeight.Bold, color = p.textPrimary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${client.ip} • ${client.mac}", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = p.textMuted)
                        }
                        StatusPill(if (client.isBlocked) "Blocked" else client.bandLabel, bandColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun TopoCountLabel(title: String, count: String, color: Color) {
    val p = BoseTechThemeTokens.palette
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(count, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = color)
        Text(title, fontSize = 10.sp, color = p.textSecondary)
    }
}
