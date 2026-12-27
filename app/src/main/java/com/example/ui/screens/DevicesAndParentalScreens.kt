package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.BoseTechThemeTokens
import com.example.ui.theme.JetBrainsMonoFamily
import org.json.JSONArray
import org.json.JSONObject

private enum class ClientFilter(val label: String) {
    ALL("All"), ONLINE("Online"), OFFLINE("Offline"), STATIC("Static IP"),
    PARENTAL("Parental"), LIMITED("Limited"), BLOCKED("Blocked")
}

@Composable
fun DevicesScreen(
    snapshot: LiveRouterSnapshot?,
    nicknames: Map<String, String>,
    parentalRules: Map<String, DeviceParentalRule>,
    adoptedBeacons: List<MeshNodeItem>,
    autoRefresh: Boolean,
    onToggleAutoRefresh: (Boolean) -> Unit,
    onInspectDevice: (String) -> Unit,
    onToggleBlock: (LiveClient) -> Unit,
    onKick: (LiveClient) -> Unit,
    onWake: (LiveClient) -> Unit,
    onSaveNickname: (String, String) -> Unit,
    onToast: (String) -> Unit
) {
    val p = BoseTechThemeTokens.palette
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ClientFilter.ALL) }
    var connFilter by remember { mutableStateOf("All") } // All | Wi-Fi | Wired
    var showAddStatic by remember { mutableStateOf(false) }

    val allClients = snapshot?.clients.orEmpty()
    val filtered = remember(allClients, search, filter, connFilter, nicknames, parentalRules) {
        allClients.filter { c ->
            val nm = nicknames[c.mac.uppercase()] ?: c.name
            val pr = parentalRules[c.mac.uppercase()]
            val matchQ = search.isBlank() || nm.contains(search, true) || c.ip.contains(search, true) || c.mac.contains(search, true)
            val matchFilter = when (filter) {
                ClientFilter.ALL -> true
                ClientFilter.ONLINE -> c.isOnline
                ClientFilter.OFFLINE -> !c.isOnline
                ClientFilter.STATIC -> c.isStaticIp
                ClientFilter.PARENTAL -> pr?.scheduleEnabled == true || pr?.paused == true
                ClientFilter.LIMITED -> (pr?.downLimitMbps ?: 0) > 0 || (pr?.upLimitMbps ?: 0) > 0
                ClientFilter.BLOCKED -> c.isBlocked
            }
            val matchConn = when (connFilter) {
                "Wi-Fi" -> c.isWireless
                "Wired" -> !c.isWireless
                else -> true
            }
            matchQ && matchFilter && matchConn
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            PageHeader(
                eyebrow = "Clients",
                title = "Devices (${filtered.size})",
                subtitle = "${allClients.count { it.isWireless }} wireless • ${allClients.count { !it.isWireless }} wired • ${adoptedBeacons.size + 1} AP node(s)",
                actions = {
                    IconButton(onClick = {
                        val csv = buildString {
                            appendLine("Name,IP,MAC,Connection,Band,SignalDbm,Static,Blocked,Online")
                            filtered.forEach { c ->
                                val nm = (nicknames[c.mac.uppercase()] ?: c.name).replace(",", " ")
                                appendLine("$nm,${c.ip},${c.mac},${if (c.isWireless) "Wi-Fi" else "Wired"},${c.bandLabel},${c.signalDbm ?: ""},${c.isStaticIp},${c.isBlocked},${c.isOnline}")
                            }
                        }
                        copyText(context, "BoseTech Devices CSV", csv)
                        onToast("Copied CSV (${filtered.size} devices)")
                    }) { Icon(Icons.Rounded.TableChart, contentDescription = "Export CSV", tint = p.accent) }
                    IconButton(onClick = {
                        val arr = JSONArray()
                        filtered.forEach { c ->
                            arr.put(
                                JSONObject().put("name", nicknames[c.mac.uppercase()] ?: c.name)
                                    .put("ip", c.ip).put("mac", c.mac)
                                    .put("wireless", c.isWireless).put("band", c.bandLabel)
                                    .put("signal", c.signalDbm).put("static", c.isStaticIp)
                                    .put("blocked", c.isBlocked).put("online", c.isOnline)
                            )
                        }
                        copyText(context, "BoseTech Devices JSON", arr.toString(2))
                        onToast("Copied JSON (${filtered.size} devices)")
                    }) { Icon(Icons.Rounded.DataObject, contentDescription = "Export JSON", tint = p.online) }
                }
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                ConsoleTextField(search, { search = it }, "", placeholder = "Search name, IP, or MAC…", modifier = Modifier.weight(1f))
                ConsolePrimaryButton("+ Label", onClick = { showAddStatic = true })
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                ClientFilter.entries.forEach { f ->
                    FilterChipPill(f.label, filter == f, { filter = f })
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("All", "Wi-Fi", "Wired").forEach { c ->
                        FilterChipPill(c, connFilter == c, { connFilter = c }, accentColor = p.online)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Auto", fontSize = 11.sp, color = p.textMuted)
                    Switch(checked = autoRefresh, onCheckedChange = onToggleAutoRefresh)
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                ConsoleCard {
                    Text("No devices match this filter.", color = p.textMuted, fontSize = 13.sp)
                }
            }
        } else {
            items(filtered, key = { it.mac }) { client ->
                val display = nicknames[client.mac.uppercase()] ?: client.name
                val pr = parentalRules[client.mac.uppercase()]
                val badgeColor = when {
                    client.isBlocked -> p.danger
                    pr?.paused == true -> p.warning
                    client.bandLabel.contains("5") -> p.accent
                    client.bandLabel.contains("2.4") -> p.warning
                    client.isWireless -> p.band6G
                    else -> p.online
                }
                ConsoleCard(padding = 12.dp, onClick = { onInspectDevice(client.mac) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(if (client.isOnline) p.online else p.textMuted))
                                Text(display, fontWeight = FontWeight.Bold, color = p.textPrimary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                "${client.ip.ifBlank { "—" }} • ${client.mac}${if (client.signalDbm != null) " • ${client.signalDbm} dBm" else ""}",
                                fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = p.textMuted
                            )
                        }
                        StatusPill(
                            label = when {
                                client.isBlocked -> "Blocked"
                                pr?.paused == true -> "Paused"
                                else -> client.bandLabel
                            },
                            color = badgeColor
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ConsoleSecondaryButton(if (client.isBlocked) "Unblock" else "Block", { onToggleBlock(client) }, Modifier.weight(1f))
                        if (client.isWireless) {
                            ConsoleSecondaryButton("Kick", { onKick(client) }, Modifier.weight(1f))
                        } else {
                            ConsoleSecondaryButton("Wake", { onWake(client) }, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    if (showAddStatic) {
        var mac by remember { mutableStateOf("") }
        var label by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddStatic = false }, containerColor = p.card,
            title = { Text("Add Friendly Device Label", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ConsoleTextField(mac, { mac = it }, "MAC Address", placeholder = "AA:BB:CC:DD:EE:FF", monospace = true)
                    ConsoleTextField(label, { label = it }, "Friendly Name", placeholder = "Living Room TV")
                }
            },
            confirmButton = {
                ConsolePrimaryButton("Save", onClick = {
                    if (mac.isNotBlank() && label.isNotBlank()) onSaveNickname(mac.trim().uppercase(), label.trim())
                    showAddStatic = false
                })
            },
            dismissButton = { TextButton(onClick = { showAddStatic = false }) { Text("Cancel", color = p.textSecondary) } }
        )
    }
}

@Composable
fun DeviceInspectorDrawer(
    client: LiveClient,
    friendlyName: String,
    parentalRule: DeviceParentalRule?,
    onDismiss: () -> Unit,
    onSaveName: (String) -> Unit,
    onReserveIp: (String, String) -> Unit,
    onRemoveStatic: () -> Unit,
    onToggleBlock: () -> Unit,
    onKick: () -> Unit,
    onWake: () -> Unit,
    onSaveLimits: (Int, Int) -> Unit
) {
    val p = BoseTechThemeTokens.palette
    var nameInput by remember(client.mac) { mutableStateOf(friendlyName) }
    var ipInput by remember(client.mac) { mutableStateOf(client.ip.takeIf { it != "Static" }.orEmpty()) }
    var downLim by remember(client.mac) { mutableStateOf((parentalRule?.downLimitMbps ?: 0).toString()) }
    var upLim by remember(client.mac) { mutableStateOf((parentalRule?.upLimitMbps ?: 0).toString()) }

    Dialog(onDismissRequest = onDismiss) {
        ConsoleCard(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), padding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("DEVICE INSPECTOR", style = MaterialTheme.typography.labelSmall, color = p.accent)
                    Text(friendlyName, style = MaterialTheme.typography.titleLarge, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = p.textSecondary) }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(if (client.isOnline) "Online" else "Offline", if (client.isOnline) p.online else p.textMuted, showDot = true)
                StatusPill(client.bandLabel, if (client.isWireless) p.accent else p.online)
                if (client.isBlocked) StatusPill("Blocked", p.danger)
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = p.border)
            Spacer(Modifier.height(8.dp))
            KeyValueRow("MAC Address", client.mac)
            KeyValueRow("IPv4", client.ip.ifBlank { "—" })
            if (client.ipv6.isNotBlank()) KeyValueRow("IPv6", client.ipv6)
            KeyValueRow("Interface", client.radioInterface)
            if (client.ssid.isNotBlank()) KeyValueRow("SSID", client.ssid, monospaceValue = false)
            if (client.signalDbm != null) KeyValueRow("Signal / Noise", "${client.signalDbm} dBm / ${client.noiseDbm ?: 0} dBm")
            if (client.rxRateKbps > 0 || client.txRateKbps > 0) {
                KeyValueRow("Link Rate", "${formatLinkRateKbps(client.rxRateKbps)} ↓ / ${formatLinkRateKbps(client.txRateKbps)} ↑")
            }
            KeyValueRow("Traffic RX / TX", "${formatBytes(client.rxBytes)} / ${formatBytes(client.txBytes)}")
            Spacer(Modifier.height(10.dp))

            ConsoleTextField(nameInput, { nameInput = it }, "Friendly Name")
            Spacer(Modifier.height(6.dp))
            ConsoleSecondaryButton("Save Friendly Name", { onSaveName(nameInput.trim()) }, Modifier.fillMaxWidth())

            Spacer(Modifier.height(12.dp))
            ConsoleTextField(ipInput, { ipInput = it }, "Static IP Reservation (IPv4)", monospace = true, placeholder = "192.168.1.50")
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ConsolePrimaryButton("Reserve IP", { onReserveIp(nameInput.trim(), ipInput.trim()) }, Modifier.weight(1f))
                if (client.isStaticIp) ConsoleDangerButton("Remove Static", onRemoveStatic, Modifier.weight(1f))
            }

            Spacer(Modifier.height(12.dp))
            Text("Per-device bandwidth limit (Mbps, 0 = unlimited)", style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ConsoleTextField(downLim, { downLim = it.filter(Char::isDigit) }, "Down Mbps", monospace = true, modifier = Modifier.weight(1f))
                ConsoleTextField(upLim, { upLim = it.filter(Char::isDigit) }, "Up Mbps", monospace = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            ConsoleSecondaryButton("Save Bandwidth Limit", { onSaveLimits(downLim.toIntOrNull() ?: 0, upLim.toIntOrNull() ?: 0) }, Modifier.fillMaxWidth())

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ConsoleDangerButton(if (client.isBlocked) "Unblock" else "Block Internet", onToggleBlock, Modifier.weight(1f))
                if (client.isWireless) ConsoleSecondaryButton("Disconnect", onKick, Modifier.weight(1f))
                else ConsoleSecondaryButton("Wake (WoL)", onWake, Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun ParentalControlsScreen(
    snapshot: LiveRouterSnapshot?,
    nicknames: Map<String, String>,
    parentalRules: Map<String, DeviceParentalRule>,
    onSaveRule: (LiveClient, DeviceParentalRule) -> Unit,
    onClearLimits: (LiveClient) -> Unit,
    onToggleBlock: (LiveClient) -> Unit
) {
    val p = BoseTechThemeTokens.palette
    val clients = snapshot?.clients.orEmpty()
    var editingClient by remember { mutableStateOf<LiveClient?>(null) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            PageHeader(
                eyebrow = "Family Safety",
                title = "Parental Controls",
                subtitle = "Pause internet, set overnight bedtime schedules & per-device limits"
            )
        }
        if (clients.isEmpty()) {
            item { ConsoleCard { Text("Connect to a router with active clients to configure parental controls.", color = p.textMuted) } }
        } else {
            items(clients, key = { it.mac }) { c ->
                val pr = parentalRules[c.mac.uppercase()] ?: DeviceParentalRule(c.mac)
                val name = nicknames[c.mac.uppercase()] ?: c.name
                ConsoleCard(padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text(name, fontWeight = FontWeight.Bold, color = p.textPrimary, fontSize = 14.sp)
                            Text("${c.ip} • ${c.mac}", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = p.textMuted)
                        }
                        if (c.isBlocked || pr.paused) StatusPill("Paused", p.danger)
                        else if (pr.scheduleEnabled) StatusPill("${pr.fromTime}–${pr.toTime}", p.warning)
                        else StatusPill("Allowed", p.online)
                    }
                    if (pr.scheduleEnabled || pr.downLimitMbps > 0 || pr.upLimitMbps > 0) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            buildString {
                                if (pr.scheduleEnabled) append("Schedule: ${pr.daysCsv} (${pr.fromTime} → ${pr.toTime})  ")
                                if (pr.downLimitMbps > 0 || pr.upLimitMbps > 0) append("Limit: ${pr.downLimitMbps}↓ / ${pr.upLimitMbps}↑ Mbps")
                            },
                            fontSize = 11.sp, color = p.textSecondary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ConsoleSecondaryButton(if (c.isBlocked) "Resume" else "Pause", { onToggleBlock(c) }, Modifier.weight(1f))
                        ConsolePrimaryButton("Schedule", { editingClient = c }, Modifier.weight(1f))
                        if (pr.scheduleEnabled || pr.paused || pr.downLimitMbps > 0 || pr.upLimitMbps > 0) {
                            ConsoleDangerButton("Clear", { onClearLimits(c) })
                        }
                    }
                }
            }
        }
    }

    editingClient?.let { c ->
        val existing = parentalRules[c.mac.uppercase()] ?: DeviceParentalRule(c.mac)
        var schedEn by remember { mutableStateOf(existing.scheduleEnabled) }
        var fromTime by remember { mutableStateOf(existing.fromTime) }
        var toTime by remember { mutableStateOf(existing.toTime) }
        var days by remember { mutableStateOf(existing.daysCsv.split(",").filter { it.isNotBlank() }.toSet()) }
        var dn by remember { mutableStateOf(existing.downLimitMbps.toString()) }
        var up by remember { mutableStateOf(existing.upLimitMbps.toString()) }
        val allDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

        AlertDialog(
            onDismissRequest = { editingClient = null }, containerColor = p.card,
            title = { Text("Rules: ${nicknames[c.mac.uppercase()] ?: c.name}", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    LabeledSwitchRow("Bedtime / Pause Schedule", "Blocks traffic via firewall rule during window", schedEn, { schedEn = it })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ConsoleTextField(fromTime, { fromTime = it }, "From (HH:MM)", monospace = true, modifier = Modifier.weight(1f))
                        ConsoleTextField(toTime, { toTime = it }, "To (HH:MM)", monospace = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        allDays.forEach { d ->
                            FilterChipPill(d, days.contains(d), { days = if (days.contains(d)) days - d else days + d })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ConsoleTextField(dn, { dn = it.filter(Char::isDigit) }, "Down Mbps", monospace = true, modifier = Modifier.weight(1f))
                        ConsoleTextField(up, { up = it.filter(Char::isDigit) }, "Up Mbps", monospace = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                ConsolePrimaryButton("Apply", onClick = {
                    onSaveRule(
                        c, existing.copy(
                            scheduleEnabled = schedEn, fromTime = fromTime.trim(), toTime = toTime.trim(),
                            daysCsv = allDays.filter { days.contains(it) }.joinToString(","),
                            downLimitMbps = dn.toIntOrNull() ?: 0, upLimitMbps = up.toIntOrNull() ?: 0
                        )
                    )
                    editingClient = null
                })
            },
            dismissButton = { TextButton(onClick = { editingClient = null }) { Text("Cancel", color = p.textSecondary) } }
        )
    }
}

private fun copyText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}
