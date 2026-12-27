package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.ConsoleRoute
import com.example.ui.components.*
import com.example.ui.theme.BoseTechThemeTokens
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.UUID

@Composable
fun MainWifiScreen(
    snapshot: LiveRouterSnapshot?,
    onToggleWifi: (LiveWifiRadio, Boolean) -> Unit,
    onSaveWifi: (LiveWifiRadio, String, Boolean, Boolean, String, String, String, String?, String?, String?) -> Unit,
    onAddWifi: (String, String, String, String, String, Boolean) -> Unit,
    onDeleteWifi: (LiveWifiRadio) -> Unit,
    onNavigate: (ConsoleRoute) -> Unit
) {
    val p = BoseTechThemeTokens.palette
    var bandTab by remember { mutableStateOf("All") }
    var editing by remember { mutableStateOf<LiveWifiRadio?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    val radios = snapshot?.radios.orEmpty()
    val shown = radios.filter { bandTab == "All" || it.bandLabel == bandTab }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            PageHeader(
                eyebrow = "Wireless",
                title = "Main Wi-Fi",
                subtitle = "${radios.count { it.up }}/${radios.size} SSIDs active • Manage bands, channels & power",
                actions = { ConsolePrimaryButton("+ Add SSID", onClick = { showAdd = true }) }
            )
        }
        item {
            SubTabBar(
                items = listOf("All" to "All Bands", "2.4 GHz" to "2.4 GHz", "5 GHz" to "5 GHz", "6 GHz" to "6 GHz"),
                selected = bandTab,
                onSelect = { bandTab = it }
            )
        }
        if (shown.isEmpty()) {
            item { ConsoleCard { Text("No wireless interfaces found for $bandTab.", color = p.textMuted) } }
        } else {
            items(shown, key = { it.section }) { r ->
                ConsoleCard(padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(r.bandLabel, if (r.bandLabel.contains("5")) p.accent else if (r.bandLabel.contains("6")) p.band6G else p.warning)
                                if (r.hidden) StatusPill("Hidden", p.textMuted)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(r.ssid, style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                            Text("Ch ${r.channel} • ${r.txPowerDbm} dBm • ${r.encryption} • ${r.associations} clients", fontSize = 11.sp, color = p.textMuted)
                        }
                        Switch(checked = !r.disabled, onCheckedChange = { onToggleWifi(r, it) })
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ConsoleSecondaryButton("Configure", { editing = r }, Modifier.weight(1f))
                        ConsoleDangerButton("Remove", { onDeleteWifi(r) })
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ConsoleSecondaryButton("Channel Scanner", { onNavigate(ConsoleRoute.CHANNEL_SCANNER) }, Modifier.weight(1f))
                ConsoleSecondaryButton("Mesh Settings", { onNavigate(ConsoleRoute.MESH_WIFI) }, Modifier.weight(1f))
            }
        }
    }

    editing?.let { r ->
        var ssid by remember { mutableStateOf(r.ssid) }
        var hidden by remember { mutableStateOf(r.hidden) }
        var isolate by remember { mutableStateOf(r.isolate) }
        var ch by remember { mutableStateOf(r.channel.toString()) }
        var tx by remember { mutableStateOf(r.txPowerDbm.toString()) }
        var pw by remember { mutableStateOf("") }
        var enc by remember { mutableStateOf("sae-mixed") }

        AlertDialog(
            onDismissRequest = { editing = null }, containerColor = p.card,
            title = { Text("Edit ${r.ssid}", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ConsoleTextField(ssid, { ssid = it }, "SSID Name")
                    ConsoleTextField(pw, { pw = it }, "New Password (leave blank to keep)", visualTransformation = PasswordVisualTransformation())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ConsoleTextField(ch, { ch = it.filter(Char::isDigit) }, "Channel", monospace = true, modifier = Modifier.weight(1f))
                        ConsoleTextField(tx, { tx = it.filter(Char::isDigit) }, "Power (dBm)", monospace = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("sae-mixed" to "WPA2/WPA3", "psk2" to "WPA2", "sae" to "WPA3").forEach { (k, lbl) ->
                            FilterChipPill(lbl, enc == k, { enc = k })
                        }
                    }
                    LabeledSwitchRow("Hide SSID", null, hidden, { hidden = it })
                    LabeledSwitchRow("Client Isolation", null, isolate, { isolate = it })
                }
            },
            confirmButton = {
                ConsolePrimaryButton("Save", onClick = {
                    onSaveWifi(r, ssid, hidden, isolate, ch, r.htmode, r.country, enc, pw.takeIf { it.isNotBlank() }, tx)
                    editing = null
                })
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel", color = p.textSecondary) } }
        )
    }

    if (showAdd) {
        val radioDevs = radios.map { it.radioName }.distinct().ifEmpty { listOf("radio0") }
        var dev by remember { mutableStateOf(radioDevs.first()) }
        var ssid by remember { mutableStateOf("") }
        var pw by remember { mutableStateOf("") }
        var isolate by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAdd = false }, containerColor = p.card,
            title = { Text("Add Wi-Fi SSID", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        radioDevs.forEach { d -> FilterChipPill(d, dev == d, { dev = d }) }
                    }
                    ConsoleTextField(ssid, { ssid = it }, "SSID Name", placeholder = "MyNetwork")
                    ConsoleTextField(pw, { pw = it }, "Password (min 8 chars)", visualTransformation = PasswordVisualTransformation())
                    PasswordStrengthBar(pw)
                    LabeledSwitchRow("Client Isolation", null, isolate, { isolate = it })
                }
            },
            confirmButton = {
                ConsolePrimaryButton("Create", onClick = {
                    if (ssid.isNotBlank() && pw.length >= 8) {
                        onAddWifi(dev, ssid.trim(), "sae-mixed", pw, "lan", isolate)
                        showAdd = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel", color = p.textSecondary) } }
        )
    }
}

@Composable
fun WifiScheduleScreen(
    snapshot: LiveRouterSnapshot?,
    schedules: List<WifiScheduleRule>,
    adoptedNodeCount: Int,
    onAdd: (WifiScheduleRule) -> Unit,
    onToggle: (String) -> Unit,
    onRemove: (String) -> Unit,
    onRefresh: () -> Unit
) {
    val p = BoseTechThemeTokens.palette
    var showAdd by remember { mutableStateOf(false) }
    val ssids = snapshot?.radios?.map { it.ssid }?.distinct().orEmpty().ifEmpty { listOf("All SSIDs") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(
                eyebrow = "Quiet Hours",
                title = "Wi-Fi Schedule",
                subtitle = "Overnight weekday/weekend rules • Synced across $adoptedNodeCount adopted AP(s)",
                actions = {
                    ConsoleSecondaryButton("Refresh", onRefresh)
                    ConsolePrimaryButton("+ Rule", { showAdd = true })
                }
            )
        }
        if (schedules.isEmpty()) {
            item { ConsoleCard { Text("No Wi-Fi quiet-hours schedules added yet.", color = p.textMuted) } }
        } else {
            items(schedules, key = { it.id }) { s ->
                ConsoleCard(padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(s.targetSsid, fontWeight = FontWeight.Bold, color = p.textPrimary)
                                if (s.isOvernight) StatusPill("Overnight", p.band6G)
                            }
                            Text("Off ${s.offTime} → On ${s.onTime} • ${s.daysCsv}", fontSize = 12.sp, color = p.textSecondary)
                            Text("AP Sync: ${adoptedNodeCount + 1}/${adoptedNodeCount + 1}", fontSize = 11.sp, color = p.online)
                        }
                        Switch(checked = s.enabled, onCheckedChange = { onToggle(s.id) })
                    }
                    Spacer(Modifier.height(6.dp))
                    ConsoleDangerButton("Remove Rule", { onRemove(s.id) })
                }
            }
        }
    }

    if (showAdd) {
        var target by remember { mutableStateOf(ssids.first()) }
        var off by remember { mutableStateOf("23:00") }
        var on by remember { mutableStateOf("06:30") }
        var days by remember { mutableStateOf(setOf("Mon", "Tue", "Wed", "Thu", "Fri")) }
        val allDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        AlertDialog(
            onDismissRequest = { showAdd = false }, containerColor = p.card,
            title = { Text("Add Quiet-Hours Rule", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        ssids.forEach { s -> FilterChipPill(s, target == s, { target = s }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ConsoleTextField(off, { off = it }, "Off Time", monospace = true, modifier = Modifier.weight(1f))
                        ConsoleTextField(on, { on = it }, "On Time", monospace = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        allDays.forEach { d -> FilterChipPill(d, days.contains(d), { days = if (days.contains(d)) days - d else days + d }) }
                    }
                }
            },
            confirmButton = {
                ConsolePrimaryButton("Save", onClick = {
                    val overnight = off > on
                    onAdd(WifiScheduleRule(UUID.randomUUID().toString(), target, off, on, allDays.filter { days.contains(it) }.joinToString(","), overnight, true, adoptedNodeCount))
                    showAdd = false
                })
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel", color = p.textSecondary) } }
        )
    }
}

@Composable
fun GuestWifiScreen(
    snapshot: LiveRouterSnapshot?,
    onToggleWifi: (LiveWifiRadio, Boolean) -> Unit,
    onAddGuest: (String, String, String, String) -> Unit,
    onDeleteWifi: (LiveWifiRadio) -> Unit
) {
    val p = BoseTechThemeTokens.palette
    val guestRadios = snapshot?.radios.orEmpty().filter { it.ssid.contains("guest", true) || it.isolate }
    val radioDevs = snapshot?.radios?.map { it.radioName }?.distinct().orEmpty().ifEmpty { listOf("radio0") }
    var selectedDev by remember { mutableStateOf(radioDevs.first()) }
    var ssid by remember { mutableStateOf("BoseTech-Guest") }
    var pw by remember { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "Visitors", title = "Guest Wi-Fi", subtitle = "Isolated 2.4 GHz & 5 GHz guest networks with WPA2/WPA3 Mixed")
        }
        item {
            ConsoleCard {
                Text("Create Guest SSID", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    radioDevs.forEach { d -> FilterChipPill(d, selectedDev == d, { selectedDev = d }) }
                }
                Spacer(Modifier.height(8.dp))
                ConsoleTextField(ssid, { ssid = it }, "Guest SSID Name")
                Spacer(Modifier.height(8.dp))
                ConsoleTextField(pw, { pw = it }, "Password (min 8 chars)", visualTransformation = PasswordVisualTransformation())
                Spacer(Modifier.height(6.dp))
                PasswordStrengthBar(pw)
                Spacer(Modifier.height(10.dp))
                ConsolePrimaryButton("Create Isolated Guest Wi-Fi", {
                    if (ssid.isNotBlank() && pw.length >= 8) {
                        onAddGuest(selectedDev, ssid.trim(), "sae-mixed", pw)
                        pw = ""
                    }
                }, Modifier.fillMaxWidth())
            }
        }
        if (guestRadios.isEmpty()) {
            item { ConsoleCard { Text("No isolated guest networks configured yet.", color = p.textMuted) } }
        } else {
            items(guestRadios, key = { it.section }) { r ->
                ConsoleCard(padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text(r.ssid, fontWeight = FontWeight.Bold, color = p.textPrimary)
                            Text("${r.bandLabel} • ${r.encryption} • ${r.associations} active • Isolated", fontSize = 11.sp, color = p.textMuted)
                        }
                        Switch(checked = !r.disabled, onCheckedChange = { onToggleWifi(r, it) })
                    }
                    Spacer(Modifier.height(8.dp))
                    ConsoleDangerButton("Delete", { onDeleteWifi(r) })
                }
            }
        }
    }
}

@Composable
fun IotWifiScreen(
    snapshot: LiveRouterSnapshot?,
    onToggleWifi: (LiveWifiRadio, Boolean) -> Unit,
    onAddIot: (String, String, String) -> Unit,
    onDeleteWifi: (LiveWifiRadio) -> Unit
) {
    val p = BoseTechThemeTokens.palette
    val iotRadios = snapshot?.radios.orEmpty().filter { it.ssid.contains("iot", true) || it.ssid.contains("smart", true) }
    val radioDevs = snapshot?.radios?.map { it.radioName }?.distinct().orEmpty().ifEmpty { listOf("radio0") }
    var dev by remember { mutableStateOf(radioDevs.first()) }
    var ssid by remember { mutableStateOf("BoseTech-IoT") }
    var pw by remember { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "Smart Home", title = "IoT Wi-Fi", subtitle = "Dedicated WPA2-PSK SSID with IoT-to-IoT client isolation")
        }
        item {
            ConsoleCard {
                Text("Create IoT SSID", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    radioDevs.forEach { d -> FilterChipPill(d, dev == d, { dev = d }) }
                }
                Spacer(Modifier.height(8.dp))
                ConsoleTextField(ssid, { ssid = it }, "IoT SSID Name")
                Spacer(Modifier.height(8.dp))
                ConsoleTextField(pw, { pw = it }, "WPA2 Password (min 8 chars)", visualTransformation = PasswordVisualTransformation())
                Spacer(Modifier.height(6.dp))
                PasswordStrengthBar(pw)
                Spacer(Modifier.height(10.dp))
                ConsolePrimaryButton("Create Isolated IoT Network", {
                    if (ssid.isNotBlank() && pw.length >= 8) {
                        onAddIot(dev, ssid.trim(), pw)
                        pw = ""
                    }
                }, Modifier.fillMaxWidth())
            }
        }
        if (iotRadios.isEmpty()) {
            item { ConsoleCard { Text("No dedicated IoT SSID configured yet.", color = p.textMuted) } }
        } else {
            items(iotRadios, key = { it.section }) { r ->
                ConsoleCard(padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text(r.ssid, fontWeight = FontWeight.Bold, color = p.textPrimary)
                            Text("${r.bandLabel} • WPA2-PSK • Client Isolation On", fontSize = 11.sp, color = p.textMuted)
                        }
                        Switch(checked = !r.disabled, onCheckedChange = { onToggleWifi(r, it) })
                    }
                    Spacer(Modifier.height(8.dp))
                    ConsoleDangerButton("Delete", { onDeleteWifi(r) })
                }
            }
        }
    }
}

@Composable
fun ChannelScannerScreen(
    results: List<WifiScanEntry>,
    isLoading: Boolean,
    error: String?,
    snapshot: LiveRouterSnapshot?,
    onScan: () -> Unit,
    onSwitchChannel: (LiveWifiRadio, Int) -> Unit
) {
    val p = BoseTechThemeTokens.palette
    val best24 = remember(results) {
        val counts = listOf(1, 6, 11).associateWith { ch -> results.count { it.band == "2.4 GHz" && kotlin.math.abs(it.channel - ch) <= 2 } }
        counts.minByOrNull { it.value }?.key ?: 1
    }
    val best5 = remember(results) {
        val cands = listOf(36, 40, 44, 48, 149, 153, 157, 161)
        cands.minByOrNull { ch -> results.count { it.band == "5 GHz" && it.channel == ch } } ?: 36
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(
                eyebrow = "RF Analysis",
                title = "Channel Scanner",
                subtitle = "Scan nearby access points & jump to the clearest channel",
                actions = { ConsolePrimaryButton(if (isLoading) "Scanning…" else "Rescan", onScan, enabled = !isLoading) }
            )
        }
        if (!error.isNullOrBlank()) {
            item { ConsoleCard(borderColor = p.danger.copy(alpha = 0.5f)) { Text(error, color = p.danger, fontSize = 12.sp) } }
        }
        item {
            ConsoleCard {
                Text("Recommended Channels", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val r24 = snapshot?.radios?.firstOrNull { it.bandLabel == "2.4 GHz" }
                    val r5 = snapshot?.radios?.firstOrNull { it.bandLabel == "5 GHz" }
                    if (r24 != null) {
                        ConsoleSecondaryButton("2.4G → Ch $best24", { onSwitchChannel(r24, best24) }, Modifier.weight(1f))
                    }
                    if (r5 != null) {
                        ConsoleSecondaryButton("5G → Ch $best5", { onSwitchChannel(r5, best5) }, Modifier.weight(1f))
                    }
                }
            }
        }
        if (results.isEmpty() && !isLoading) {
            item { ConsoleCard { Text("Tap Rescan to inspect nearby Wi-Fi networks and channel congestion.", color = p.textMuted) } }
        } else {
            items(results, key = { "${it.bssid}_${it.device}" }) { ap ->
                val sigPct = ((ap.signalDbm + 100) * 1.6f).toInt().coerceIn(5, 100)
                ConsoleCard(padding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text(ap.ssid, fontWeight = FontWeight.Bold, color = p.textPrimary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${ap.bssid} • ${ap.encryption}", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = p.textMuted)
                        }
                        StatusPill("${ap.band} Ch ${ap.channel}", if (ap.band == "5 GHz") p.accent else p.warning)
                    }
                    Spacer(Modifier.height(6.dp))
                    ProgressMetricRow("Signal (${ap.signalDbm} dBm)", sigPct, if (ap.signalDbm >= -60) p.online else if (ap.signalDbm >= -75) p.warning else p.danger)
                }
            }
        }
    }
}

@Composable
fun MeshWifiScreen(
    snapshot: LiveRouterSnapshot?,
    settings: MeshSettingsState,
    adoptedBeacons: List<MeshNodeItem>,
    onSave: (Boolean, Boolean, Boolean, Boolean, Boolean, Int) -> Unit,
    onOpenBeacons: () -> Unit
) {
    val p = BoseTechThemeTokens.palette
    var r by remember(settings) { mutableStateOf(settings.ieee80211r) }
    var k by remember(settings) { mutableStateOf(settings.ieee80211k) }
    var v by remember(settings) { mutableStateOf(settings.ieee80211v) }
    var usteer by remember(settings) { mutableStateOf(settings.usteerEnabled) }
    var bandSteer by remember(settings) { mutableStateOf(settings.bandSteering) }
    var thresh by remember(settings) { mutableStateOf(settings.roamingThresholdDbm) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "Roaming", title = "Mesh Wi-Fi", subtitle = "802.11r/k/v, usteer, band steering & roaming assistant thresholds")
        }
        item {
            ConsoleCard {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("Backhaul & Fleet", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                        Text("${adoptedBeacons.size + 1} active node(s) • ${snapshot?.radios?.size ?: 0} radios", fontSize = 12.sp, color = p.textMuted)
                    }
                    ConsoleSecondaryButton("Beacons", onOpenBeacons)
                }
            }
        }
        item {
            ConsoleCard {
                LabeledSwitchRow("802.11r Fast Transition", "Seamless handoff between APs", r, { r = it })
                LabeledSwitchRow("802.11k Neighbor Reports", "Helps clients discover nearby APs", k, { k = it })
                LabeledSwitchRow("802.11v BSS Transition", "Guides clients toward stronger nodes", v, { v = it })
                LabeledSwitchRow("usteer Daemon", if (settings.usteerInstalled) "Installed on router" else "Optional package (not detected)", usteer, { usteer = it })
                LabeledSwitchRow("Band Steering", "Prefer 5 GHz for dual-band clients", bandSteer, { bandSteer = it })
                Spacer(Modifier.height(10.dp))
                Text("Roaming Assistant Threshold", style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(-80, -75, -70).forEach { t ->
                        FilterChipPill("$t dBm", thresh == t, { thresh = t }, Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(14.dp))
                ConsolePrimaryButton("Apply Mesh Settings", { onSave(r, k, v, usteer, bandSteer, thresh) }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun BeaconsScreen(
    snapshot: LiveRouterSnapshot?,
    adoptedBeacons: List<MeshNodeItem>,
    autoRefresh: Boolean,
    onToggleAutoRefresh: (Boolean) -> Unit,
    onAdopt: (MeshNodeItem, String) -> Unit,
    onRemove: (String) -> Unit,
    onRefresh: () -> Unit
) {
    val p = BoseTechThemeTokens.palette
    val discovered = remember(snapshot, adoptedBeacons) {
        snapshot?.clients.orEmpty()
            .filter { c -> adoptedBeacons.none { it.mac.equals(c.mac, true) } }
            .filter { c -> c.name.contains("ap", true) || c.name.contains("mesh", true) || c.name.contains("beacon", true) || c.name.contains("router", true) || c.name.contains("node", true) }
            .map { MeshNodeItem(it.mac, it.name, it.ip, it.mac, "Discovered", "LAN Node", snapshot?.releaseVersion.orEmpty(), it.isOnline, if (it.isWireless) "Wireless" else "Wired") }
    }
    var showAddManual by remember { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(
                eyebrow = "AP Fleet",
                title = "Beacons",
                subtitle = "Discover & adopt access points across your network",
                actions = {
                    ConsoleSecondaryButton("Refresh", onRefresh)
                    ConsolePrimaryButton("+ Add AP", { showAddManual = true })
                }
            )
        }
        item {
            ConsoleCard(padding = 12.dp) {
                LabeledSwitchRow("Auto-refresh fleet status", null, autoRefresh, onToggleAutoRefresh)
            }
        }
        item {
            ConsoleCard(padding = 14.dp) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(snapshot?.hostname ?: "Primary Gateway", fontWeight = FontWeight.Bold, color = p.textPrimary)
                        Text("${snapshot?.model ?: "Router"} • BoseTech OS ${snapshot?.releaseVersion ?: "—"}", fontSize = 11.sp, color = p.textMuted)
                    }
                    StatusPill("Primary", p.online, showDot = true)
                }
            }
        }
        if (discovered.isNotEmpty()) {
            item { Text("DISCOVERED ON LAN", style = MaterialTheme.typography.labelSmall, color = p.accent) }
            items(discovered, key = { it.id }) { n ->
                ConsoleCard(padding = 12.dp) {
                    Text("${n.name} (${n.ip})", fontWeight = FontWeight.Bold, color = p.textPrimary)
                    Text(n.mac, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = p.textMuted)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ConsolePrimaryButton("Adopt AP", { onAdopt(n, "Adopted AP") }, Modifier.weight(1f))
                        ConsoleSecondaryButton("Monitor Only", { onAdopt(n, "Monitored AP") }, Modifier.weight(1f))
                    }
                }
            }
        }
        item { Text("ADOPTED FLEET (${adoptedBeacons.size})", style = MaterialTheme.typography.labelSmall, color = p.accent) }
        if (adoptedBeacons.isEmpty()) {
            item { ConsoleCard { Text("No secondary beacons adopted yet. Add an AP manually or wait for LAN discovery.", color = p.textMuted, fontSize = 13.sp) } }
        } else {
            items(adoptedBeacons, key = { it.id }) { b ->
                ConsoleCard(padding = 12.dp) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text(b.name, fontWeight = FontWeight.Bold, color = p.textPrimary)
                            Text("${b.ip} • ${b.backhaul} • ${b.role}", fontSize = 11.sp, color = p.textMuted)
                        }
                        ConsoleDangerButton("Remove", { onRemove(b.id) })
                    }
                }
            }
        }
    }

    if (showAddManual) {
        var name by remember { mutableStateOf("") }
        var ip by remember { mutableStateOf("") }
        var mac by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddManual = false }, containerColor = p.card,
            title = { Text("Adopt Access Point", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConsoleTextField(name, { name = it }, "Node Name", placeholder = "Upstairs AP")
                    ConsoleTextField(ip, { ip = it }, "IP Address", placeholder = "192.168.1.2", monospace = true)
                    ConsoleTextField(mac, { mac = it }, "MAC Address", placeholder = "AA:BB:CC:DD:EE:FF", monospace = true)
                }
            },
            confirmButton = {
                ConsolePrimaryButton("Adopt", onClick = {
                    if (name.isNotBlank() && ip.isNotBlank()) {
                        val id = mac.ifBlank { ip }.uppercase()
                        onAdopt(MeshNodeItem(id, name.trim(), ip.trim(), mac.trim().uppercase(), "Adopted AP", "Beacon", "", true, "Wired"), "Adopted AP")
                        showAddManual = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showAddManual = false }) { Text("Cancel", color = p.textSecondary) } }
        )
    }
}

@Composable
private fun PasswordStrengthBar(password: String) {
    val p = BoseTechThemeTokens.palette
    val score = remember(password) {
        var s = 0
        if (password.length >= 8) s += 35
        if (password.length >= 12) s += 25
        if (password.any { it.isDigit() }) s += 20
        if (password.any { !it.isLetterOrDigit() }) s += 20
        s.coerceIn(0, 100)
    }
    val label = when {
        password.isEmpty() -> "Enter password"
        score < 40 -> "Weak"
        score < 75 -> "Fair"
        else -> "Strong"
    }
    val color = if (score < 40) p.danger else if (score < 75) p.warning else p.online
    ProgressMetricRow("Password Strength • $label", score, color)
}
