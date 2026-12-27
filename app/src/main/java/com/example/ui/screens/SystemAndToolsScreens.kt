package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.ConsoleRoute
import com.example.ui.NavSection
import com.example.ui.components.*
import com.example.ui.theme.BoseTechThemeTokens
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.UUID

@Composable
fun NetworkDoctorScreen(
    results: List<DoctorCheckResult>,
    isRunning: Boolean,
    onRun: () -> Unit
) {
    val p = BoseTechThemeTokens.palette
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "Health Check", title = "Network Doctor", subtitle = "Read-only diagnostics for WAN, DNS, firewall, Wi-Fi & storage", actions = {
                ConsolePrimaryButton(if (isRunning) "Checking…" else "Run Checks", onRun, enabled = !isRunning)
            })
        }
        if (results.isEmpty() && !isRunning) {
            item { ConsoleCard { Text("Tap Run Checks to verify your router's live health.", color = p.textMuted) } }
        } else {
            items(results, key = { it.title }) { res ->
                val color = when (res.status) {
                    "PASS" -> p.online
                    "WARN" -> p.warning
                    else -> p.danger
                }
                ConsoleCard(padding = 14.dp) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(res.title, fontWeight = FontWeight.Bold, color = p.textPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        StatusPill(res.status, color, showDot = true)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(res.detail, fontSize = 12.sp, color = p.textSecondary)
                }
            }
        }
    }
}

@Composable
fun ChangeHistoryScreen(
    entries: List<ChangeAuditEntry>,
    onRollback: (ChangeAuditEntry) -> Unit,
    onRefresh: () -> Unit
) {
    val p = BoseTechThemeTokens.palette
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "Audit Trail", title = "Change History", subtitle = "Track configuration changes and rollback supported edits", actions = {
                ConsoleSecondaryButton("Refresh", onRefresh)
            })
        }
        if (entries.isEmpty()) {
            item { ConsoleCard { Text("No changes recorded yet.", color = p.textMuted) } }
        } else {
            items(entries, key = { it.id }) { e ->
                ConsoleCard(padding = 12.dp) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("${e.module} • ${e.source}", fontWeight = FontWeight.Bold, color = p.accent, fontSize = 12.sp)
                        Text(e.timestampLabel, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = p.textMuted)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(e.summary, color = p.textPrimary, fontSize = 13.sp)
                    if (e.previousValue.isNotBlank() || e.newValue.isNotBlank()) {
                        Text("${e.previousValue} → ${e.newValue}", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = p.textSecondary)
                    }
                    if (!e.rolledBack && e.configPackage.isNotBlank() && e.section.isNotBlank() && e.field.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        ConsoleSecondaryButton("Undo Change", { onRollback(e) })
                    } else if (e.rolledBack) {
                        Spacer(Modifier.height(4.dp))
                        StatusPill("Rolled back", p.warning)
                    }
                }
            }
        }
    }
}

@Composable
fun SoftwareUpdatesScreen(
    state: PackageUpdatesState,
    isLoading: Boolean,
    autoUpdateHours: Int,
    onSetAutoHours: (Int) -> Unit,
    onRefresh: () -> Unit,
    onRefreshFeeds: () -> Unit
) {
    val p = BoseTechThemeTokens.palette
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "Packages", title = "Software & Updates", subtitle = "Target info, flash storage & upgradable packages", actions = {
                ConsoleSecondaryButton(if (isLoading) "…" else "Check", onRefresh)
            })
        }
        item {
            ConsoleCard {
                KeyValueRow("Target Platform", state.target.ifBlank { "—" })
                KeyValueRow("Installed Packages", "${state.installedCount}")
                KeyValueRow("Last Checked", state.lastCheckedLabel, monospaceValue = false)
                Spacer(Modifier.height(8.dp))
                ProgressMetricRow("/overlay Flash (${state.storage.overlayUsedMb}/${state.storage.overlayTotalMb} MB)", state.storage.overlayUsedPercent, if (state.storage.overlayUsedPercent > 85) p.danger else p.accent)
                Spacer(Modifier.height(10.dp))
                Text("Auto-check interval (hours)", style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Manual", 12 to "12h", 24 to "24h", 168 to "Weekly").forEach { (h, lbl) ->
                        FilterChipPill(lbl, autoUpdateHours == h, { onSetAutoHours(h) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                ConsolePrimaryButton("Refresh Package Lists (opkg update)", onRefreshFeeds, Modifier.fillMaxWidth(), enabled = !isLoading)
            }
        }
        if (!state.error.isNullOrBlank()) {
            item { ConsoleCard(borderColor = p.danger.copy(alpha = 0.5f)) { Text(state.error, color = p.danger, fontSize = 12.sp) } }
        }
        item { Text("UPGRADABLE PACKAGES (${state.upgradablePackages.size})", style = MaterialTheme.typography.labelSmall, color = p.accent) }
        if (state.upgradablePackages.isEmpty()) {
            item { ConsoleCard { Text("All installed packages appear up to date.", color = p.textMuted) } }
        } else {
            items(state.upgradablePackages.take(40)) { pkg ->
                ConsoleCard(padding = 10.dp) {
                    Text(pkg, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = p.textPrimary)
                }
            }
        }
    }
}

@Composable
fun LedConfigScreen(
    state: LedState,
    snapshot: LiveRouterSnapshot?,
    onSaveRule: (LedRuleItem, Boolean) -> Unit,
    onDeleteRule: (String) -> Unit,
    onSetAll: (Boolean) -> Unit,
    onRefresh: () -> Unit
) {
    val p = BoseTechThemeTokens.palette
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "Hardware", title = "LED Config", subtitle = "Control sysfs LEDs & netdev blink rules", actions = {
                ConsoleSecondaryButton("Refresh", onRefresh)
                ConsolePrimaryButton("+ Rule", { showAdd = true })
            })
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ConsoleSecondaryButton("All LEDs On", { onSetAll(true) }, Modifier.weight(1f))
                ConsoleDangerButton("All LEDs Off (Stealth)", { onSetAll(false) }, Modifier.weight(1f))
            }
        }
        item { Text("AVAILABLE SYSFS LEDS (${state.availableSysfs.size})", style = MaterialTheme.typography.labelSmall, color = p.accent) }
        if (state.availableSysfs.isEmpty()) {
            item { ConsoleCard { Text("No sysfs LED devices exposed by router.", color = p.textMuted) } }
        }
        items(state.rules, key = { it.section }) { r ->
            ConsoleCard(padding = 12.dp) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text(r.name.ifBlank { r.sysfs }, fontWeight = FontWeight.Bold, color = p.textPrimary)
                        Text("${r.sysfs} • trigger: ${r.trigger}${if (r.dev.isNotBlank()) " (${r.dev})" else ""}", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = p.textMuted)
                    }
                    IconButton(onClick = { onDeleteRule(r.section) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete LED rule", tint = p.danger)
                    }
                }
            }
        }
    }

    if (showAdd) {
        val sysList = state.availableSysfs.ifEmpty { listOf("green:power") }
        var sysfs by remember { mutableStateOf(sysList.first()) }
        var name by remember { mutableStateOf("Status LED") }
        var trigger by remember { mutableStateOf("netdev") }
        var dev by remember { mutableStateOf(snapshot?.interfaces?.firstOrNull()?.device ?: "br-lan") }
        AlertDialog(
            onDismissRequest = { showAdd = false }, containerColor = p.card,
            title = { Text("Add LED Rule", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConsoleTextField(name, { name = it }, "Rule Name")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        sysList.take(6).forEach { s -> FilterChipPill(s, sysfs == s, { sysfs = s }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("default-on", "none", "netdev", "heartbeat").forEach { tr -> FilterChipPill(tr, trigger == tr, { trigger = tr }) }
                    }
                    if (trigger == "netdev") ConsoleTextField(dev, { dev = it }, "Network Device", monospace = true)
                }
            },
            confirmButton = {
                ConsolePrimaryButton("Save", {
                    onSaveRule(LedRuleItem("led_${UUID.randomUUID().toString().take(6)}", name, sysfs, trigger, dev, "link tx rx", "50", "50", trigger == "default-on"), true)
                    showAdd = false
                })
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel", color = p.textSecondary) } }
        )
    }
}

@Composable
fun DiagnosticsScreen(
    mode: String,
    isRunning: Boolean,
    pingResults: List<RealPingLine>,
    pingSource: String,
    diagOutput: List<String>,
    errorMessage: String?,
    onSelectMode: (String) -> Unit,
    onRun: (String) -> Unit
) {
    val p = BoseTechThemeTokens.palette
    var target by remember { mutableStateOf("1.1.1.1") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "Network Tools", title = "Diagnostics", subtitle = "Ping, traceroute & DNS lookup from router (with device fallback)")
        }
        item {
            SubTabBar(listOf("Ping" to "Ping", "Traceroute" to "Traceroute", "DNS" to "DNS Lookup"), mode, onSelectMode)
        }
        item {
            ConsoleCard {
                ConsoleTextField(target, { target = it }, "Target Host or IP", monospace = true, placeholder = "1.1.1.1 or google.com")
                Spacer(Modifier.height(10.dp))
                ConsolePrimaryButton(if (isRunning) "Running $mode…" else "Run $mode", { onRun(target.trim()) }, Modifier.fillMaxWidth(), enabled = !isRunning)
            }
        }
        if (!errorMessage.isNullOrBlank()) {
            item { ConsoleCard(borderColor = p.danger.copy(alpha = 0.5f)) { Text(errorMessage, color = p.danger, fontSize = 12.sp) } }
        }
        if (mode == "Ping" && pingResults.isNotEmpty()) {
            item {
                ConsoleCard {
                    if (pingSource.isNotBlank()) {
                        StatusPill(pingSource, if (pingSource.contains("router", true)) p.online else p.warning)
                        Spacer(Modifier.height(8.dp))
                    }
                    val avg = pingResults.map { it.rttMs }.average()
                    Text("Avg RTT: ${"%.1f".format(avg)} ms (${pingResults.size} replies)", fontWeight = FontWeight.Bold, color = p.accent, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    pingResults.forEach { line ->
                        KeyValueRow("seq=${line.seq} ttl=${line.ttl}", "${"%.1f".format(line.rttMs)} ms")
                    }
                }
            }
        }
        if (diagOutput.isNotEmpty()) {
            item {
                ConsoleCard {
                    diagOutput.forEach { ln ->
                        Text(ln, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = p.textPrimary, modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun LogsScreen(
    systemLogs: List<RouterLogEntry>,
    kernelLogs: List<RouterLogEntry>,
    isLoading: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit
) {
    val p = BoseTechThemeTokens.palette
    var tab by remember { mutableStateOf("System") }
    var search by remember { mutableStateOf("") }
    val source = if (tab == "System") systemLogs else kernelLogs
    val filtered = source.filter { search.isBlank() || it.message.contains(search, true) || it.severity.contains(search, true) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "Observability", title = "Logs", subtitle = "Live system and kernel ring buffer", actions = {
                ConsoleSecondaryButton(if (isLoading) "…" else "Refresh", onRefresh)
            })
        }
        item { SubTabBar(listOf("System" to "System (${systemLogs.size})", "Kernel" to "Kernel (${kernelLogs.size})"), tab, { tab = it }) }
        item { ConsoleTextField(search, { search = it }, "", placeholder = "Filter log lines…") }
        if (!errorMessage.isNullOrBlank()) {
            item { ConsoleCard(borderColor = p.danger.copy(alpha = 0.5f)) { Text(errorMessage, color = p.danger, fontSize = 12.sp) } }
        }
        items(filtered, key = { "${it.isKernel}_${it.id}" }) { entry ->
            val color = when (entry.severity) {
                "ERROR" -> p.danger
                "WARN" -> p.warning
                else -> p.textMuted
            }
            ConsoleCard(padding = 10.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(entry.severity, color)
                    Text(entry.source, fontSize = 11.sp, color = p.accent, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(4.dp))
                Text(entry.message, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = p.textPrimary)
            }
        }
    }
}

@Composable
fun SystemSettingsScreen(
    settings: SystemSettingsState?,
    snapshot: LiveRouterSnapshot?,
    errorMessage: String?,
    onSaveSettings: (String, String, String) -> Unit,
    onChangePassword: (String) -> Unit,
    onReboot: () -> Unit
) {
    val p = BoseTechThemeTokens.palette
    var hostname by remember(settings) { mutableStateOf(settings?.hostname ?: snapshot?.hostname.orEmpty()) }
    var desc by remember(settings) { mutableStateOf(settings?.description.orEmpty()) }
    var tz by remember(settings) { mutableStateOf(settings?.timezone ?: "UTC") }
    var newPw by remember { mutableStateOf("") }
    var confirmReboot by remember { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item { PageHeader(eyebrow = "Device", title = "System Settings", subtitle = "Hostname, timezone, password & safe reboot") }
        if (!errorMessage.isNullOrBlank()) {
            item { ConsoleCard(borderColor = p.danger.copy(alpha = 0.5f)) { Text(errorMessage, color = p.danger, fontSize = 12.sp) } }
        }
        item {
            ConsoleCard {
                ConsoleTextField(hostname, { hostname = it }, "Hostname")
                Spacer(Modifier.height(8.dp))
                ConsoleTextField(desc, { desc = it }, "Description / Location")
                Spacer(Modifier.height(8.dp))
                ConsoleTextField(tz, { tz = it }, "Timezone", monospace = true, placeholder = "UTC")
                Spacer(Modifier.height(10.dp))
                ConsolePrimaryButton("Save System Settings", { onSaveSettings(hostname, desc, tz) }, Modifier.fillMaxWidth())
            }
        }
        item {
            ConsoleCard {
                Text("Update Router Password", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                Spacer(Modifier.height(8.dp))
                ConsoleTextField(newPw, { newPw = it }, "New Password", visualTransformation = PasswordVisualTransformation())
                Spacer(Modifier.height(10.dp))
                ConsoleSecondaryButton("Change Password", {
                    if (newPw.length >= 4) { onChangePassword(newPw); newPw = "" }
                }, Modifier.fillMaxWidth())
            }
        }
        item {
            ConsoleCard(borderColor = p.danger.copy(alpha = 0.4f)) {
                Text("Reboot Router", style = MaterialTheme.typography.titleMedium, color = p.danger)
                Spacer(Modifier.height(4.dp))
                Text("Temporarily disconnects all wired and wireless clients.", fontSize = 12.sp, color = p.textMuted)
                Spacer(Modifier.height(10.dp))
                ConsoleDangerButton("Reboot Now", { confirmReboot = true }, Modifier.fillMaxWidth())
            }
        }
    }

    if (confirmReboot) {
        AlertDialog(
            onDismissRequest = { confirmReboot = false }, containerColor = p.card,
            title = { Text("Reboot Gateway?", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("The router will restart and briefly disconnect active devices.", color = p.textSecondary) },
            confirmButton = { ConsoleDangerButton("Reboot", { confirmReboot = false; onReboot() }) },
            dismissButton = { TextButton(onClick = { confirmReboot = false }) { Text("Cancel", color = p.textSecondary) } }
        )
    }
}

@Composable
fun ManageRoutersScreen(
    profiles: List<GatewayProfile>,
    activeProfile: GatewayProfile,
    onSwitchAndReconnect: () -> Unit,
    onRename: (GatewayProfile, String) -> Unit,
    onRemove: (GatewayProfile) -> Unit
) {
    val p = BoseTechThemeTokens.palette
    var renaming by remember { mutableStateOf<GatewayProfile?>(null) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PageHeader(eyebrow = "Profiles", title = "Manage Routers", subtitle = "Saved router addresses (passwords are never stored)", actions = {
                ConsolePrimaryButton("Switch", onSwitchAndReconnect)
            })
        }
        items(profiles, key = { "${it.host}:${it.port}:${it.username}" }) { pr ->
            val isActive = pr.host == activeProfile.host && pr.port == activeProfile.port
            ConsoleCard(padding = 14.dp, borderColor = if (isActive) p.accent else p.border) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text(pr.displayTitle, fontWeight = FontWeight.Bold, color = p.textPrimary)
                        Text("${pr.baseUrl} • ${pr.username}", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = p.textMuted)
                    }
                    if (isActive) StatusPill("Active", p.online, showDot = true)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConsoleSecondaryButton("Rename", { renaming = pr }, Modifier.weight(1f))
                    if (!isActive) ConsoleDangerButton("Remove", { onRemove(pr) })
                }
            }
        }
    }

    renaming?.let { pr ->
        var label by remember { mutableStateOf(pr.label) }
        AlertDialog(
            onDismissRequest = { renaming = null }, containerColor = p.card,
            title = { Text("Rename Router", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = { ConsoleTextField(label, { label = it }, "Label") },
            confirmButton = { ConsolePrimaryButton("Save", { onRename(pr, label.trim()); renaming = null }) },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel", color = p.textSecondary) } }
        )
    }
}

@Composable
fun AboutScreen() {
    val p = BoseTechThemeTokens.palette
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize().padding(top = 36.dp)) {
        BoseTechLogo(size = 72.dp)
        BoseTechWordmark(fontSize = 24f)
        Text("Network Console", style = MaterialTheme.typography.titleMedium, color = p.textSecondary)
        ConsoleCard(modifier = Modifier.fillMaxWidth()) {
            KeyValueRow("Edition", "BoseTech Router Console", monospaceValue = false)
            KeyValueRow("Connection", "Direct LAN RPC", monospaceValue = false)
            KeyValueRow("Credential Storage", "Memory only", monospaceValue = false)
        }
        Spacer(Modifier.weight(1f))
        Text("Made by BoseTech", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textMuted, modifier = Modifier.padding(bottom = 16.dp))
    }
}

@Composable
fun MoreScreen(
    isDarkTheme: Boolean,
    connectedAddress: String,
    onNavigate: (ConsoleRoute) -> Unit,
    onToggleTheme: () -> Unit,
    onRebootRequest: () -> Unit,
    onLogout: () -> Unit
) {
    val p = BoseTechThemeTokens.palette
    val grouped = remember { ConsoleRoute.sidebarRoutesBySection }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
        item {
            ConsoleCard(padding = 14.dp) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Connected Gateway", fontSize = 11.sp, color = p.textMuted)
                        Text(connectedAddress, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = p.accent, fontSize = 13.sp)
                    }
                    ConsoleSecondaryButton(if (isDarkTheme) "Light" else "Dark", onToggleTheme)
                }
            }
        }
        NavSection.entries.forEach { sec ->
            item { Text(sec.title, style = MaterialTheme.typography.labelSmall, color = p.accent, modifier = Modifier.padding(top = 6.dp, start = 4.dp)) }
            items(grouped[sec].orEmpty(), key = { it.name }) { route ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(p.card).border(1.dp, p.border, RoundedCornerShape(10.dp))
                        .clickable { onNavigate(route) }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(route.title, fontWeight = FontWeight.SemiBold, color = p.textPrimary, fontSize = 14.sp)
                        Text(route.subtitle, fontSize = 11.sp, color = p.textMuted)
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, tint = p.textMuted, modifier = Modifier.size(14.dp))
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                ConsoleDangerButton("Reboot", onRebootRequest, Modifier.weight(1f))
                OutlinedButton(
                    onClick = onLogout,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = p.textPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sign Out", color = p.textPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
