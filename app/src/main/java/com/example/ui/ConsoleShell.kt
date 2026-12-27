package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Subject
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DeviceParentalRule
import com.example.ui.components.BoseTechLogo
import com.example.ui.components.BoseTechWordmark
import com.example.ui.components.ConsoleTextField
import com.example.ui.screens.*
import com.example.ui.theme.BoseTechTheme
import com.example.ui.theme.BoseTechThemeTokens
import kotlinx.coroutines.launch

@Composable
fun BoseTechApp(viewModel: RouterConsoleViewModel) {
    val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val autoRefresh by viewModel.autoRefresh.collectAsStateWithLifecycle()
    val autoUpdateHours by viewModel.autoUpdateHours.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val isConnecting by viewModel.isConnecting.collectAsStateWithLifecycle()
    val connectError by viewModel.connectError.collectAsStateWithLifecycle()
    val sslPromptProfile by viewModel.sslPromptProfile.collectAsStateWithLifecycle()
    val savedProfiles by viewModel.savedProfiles.collectAsStateWithLifecycle()
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val pollError by viewModel.pollError.collectAsStateWithLifecycle()
    val throughput by viewModel.throughput.collectAsStateWithLifecycle()
    val currentRoute by viewModel.currentRoute.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val inspectedMac by viewModel.inspectedDeviceMac.collectAsStateWithLifecycle()
    val nicknames by viewModel.nicknames.collectAsStateWithLifecycle()
    val parentalRules by viewModel.parentalRules.collectAsStateWithLifecycle()
    val wifiSchedules by viewModel.wifiSchedules.collectAsStateWithLifecycle()
    val adoptedBeacons by viewModel.adoptedBeacons.collectAsStateWithLifecycle()
    val auditLog by viewModel.auditLog.collectAsStateWithLifecycle()
    val speedTests by viewModel.speedTests.collectAsStateWithLifecycle()
    val uptimeStats by viewModel.uptimeStats.collectAsStateWithLifecycle()
    val speedTesting by viewModel.speedTesting.collectAsStateWithLifecycle()
    val firewallState by viewModel.firewallState.collectAsStateWithLifecycle()
    val firewallLoading by viewModel.firewallLoading.collectAsStateWithLifecycle()
    val firewallError by viewModel.firewallError.collectAsStateWithLifecycle()
    val sqmConfig by viewModel.sqmConfig.collectAsStateWithLifecycle()
    val sqmError by viewModel.sqmError.collectAsStateWithLifecycle()
    val dnsConfig by viewModel.dnsConfig.collectAsStateWithLifecycle()
    val dnsError by viewModel.dnsError.collectAsStateWithLifecycle()
    val wanConfig by viewModel.wanConfig.collectAsStateWithLifecycle()
    val publicIpLookup by viewModel.publicIpLookup.collectAsStateWithLifecycle()
    val vlanSegments by viewModel.vlanSegments.collectAsStateWithLifecycle()
    val operationMode by viewModel.operationMode.collectAsStateWithLifecycle()
    val meshSettings by viewModel.meshSettings.collectAsStateWithLifecycle()
    val vpnState by viewModel.vpnState.collectAsStateWithLifecycle()
    val vpnLoading by viewModel.vpnLoading.collectAsStateWithLifecycle()
    val doctorResults by viewModel.doctorResults.collectAsStateWithLifecycle()
    val doctorRunning by viewModel.doctorRunning.collectAsStateWithLifecycle()
    val updatesState by viewModel.updatesState.collectAsStateWithLifecycle()
    val updatesLoading by viewModel.updatesLoading.collectAsStateWithLifecycle()
    val ledState by viewModel.ledState.collectAsStateWithLifecycle()
    val adGuardUrl by viewModel.adGuardUrl.collectAsStateWithLifecycle()
    val adGuardStatus by viewModel.adGuardStatus.collectAsStateWithLifecycle()
    val adGuardChecking by viewModel.adGuardChecking.collectAsStateWithLifecycle()
    val systemSettings by viewModel.systemSettings.collectAsStateWithLifecycle()
    val systemSettingsError by viewModel.systemSettingsError.collectAsStateWithLifecycle()
    val scanResults by viewModel.scanResults.collectAsStateWithLifecycle()
    val scanLoading by viewModel.scanLoading.collectAsStateWithLifecycle()
    val scanError by viewModel.scanError.collectAsStateWithLifecycle()
    val systemLogs by viewModel.systemLogs.collectAsStateWithLifecycle()
    val kernelLogs by viewModel.kernelLogs.collectAsStateWithLifecycle()
    val logsLoading by viewModel.logsLoading.collectAsStateWithLifecycle()
    val logsError by viewModel.logsError.collectAsStateWithLifecycle()
    val diagMode by viewModel.diagMode.collectAsStateWithLifecycle()
    val diagRunning by viewModel.diagRunning.collectAsStateWithLifecycle()
    val pingResults by viewModel.pingResults.collectAsStateWithLifecycle()
    val pingSource by viewModel.pingSource.collectAsStateWithLifecycle()
    val diagOutput by viewModel.diagOutput.collectAsStateWithLifecycle()
    val diagError by viewModel.diagError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.toastEvents.collect { snackbarHostState.showSnackbar(it) } }

    BoseTechTheme(darkTheme = isDarkTheme) {
        if (activeSession == null) {
            SignInScreen(
                initialAddress = savedProfiles.firstOrNull()?.formattedAddress.orEmpty(),
                initialUsername = savedProfiles.firstOrNull()?.username ?: "root",
                isConnecting = isConnecting,
                errorMessage = connectError,
                sslPromptProfile = sslPromptProfile,
                onConnect = { a, f, u, p -> viewModel.connectWithAddress(a, f, u, p) },
                onTrustSslAndRetry = { viewModel.approveSslAndRetry() },
                onClearError = { viewModel.clearConnectError() }
            )
            return@BoseTechTheme
        }

        val session = activeSession!!
        var showSearch by remember { mutableStateOf(false) }
        val drawerState = rememberDrawerState(DrawerValue.Closed)
        val scope = rememberCoroutineScope()

        BackHandler(enabled = currentRoute != ConsoleRoute.OVERVIEW || inspectedMac != null || drawerState.isOpen) {
            when {
                drawerState.isOpen -> scope.launch { drawerState.close() }
                else -> viewModel.navigateBack()
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(BoseTechThemeTokens.palette.canvas)) {
            val isWide = maxWidth >= 840.dp
            val p = BoseTechThemeTokens.palette

            val content: @Composable () -> Unit = {
                Scaffold(
                    containerColor = p.canvas,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Column(modifier = Modifier.fillMaxWidth().background(p.bar).windowInsetsPadding(WindowInsets.statusBars)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = if (isWide) 16.dp else 4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    if (!isWide) {
                                        if (currentRoute in setOf(ConsoleRoute.OVERVIEW, ConsoleRoute.DEVICES, ConsoleRoute.WIFI_MAIN, ConsoleRoute.MORE)) {
                                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                                Icon(Icons.Rounded.Menu, contentDescription = "Open menu", tint = p.textPrimary)
                                            }
                                        } else {
                                            IconButton(onClick = { viewModel.navigateBack() }) {
                                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = p.textPrimary)
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (currentRoute == ConsoleRoute.OVERVIEW) snapshot?.hostname ?: session.profile.displayTitle else currentRoute.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = p.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { showSearch = true }) { Icon(Icons.Rounded.Search, contentDescription = "Search", tint = p.textSecondary) }
                                    IconButton(onClick = { viewModel.refreshNow() }, modifier = Modifier.testTag("refresh_button")) {
                                        if (isRefreshing) CircularProgressIndicator(strokeWidth = 2.dp, color = p.accent, modifier = Modifier.size(18.dp))
                                        else Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = p.textSecondary)
                                    }
                                    IconButton(onClick = { viewModel.toggleTheme() }) {
                                        Icon(if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode, contentDescription = "Theme", tint = p.accent)
                                    }
                                    if (isWide) {
                                        IconButton(onClick = { viewModel.logout() }) {
                                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Logout", tint = p.textSecondary)
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = p.border)
                        }
                    },
                    bottomBar = {
                        if (!isWide) {
                            Column(modifier = Modifier.fillMaxWidth().background(p.bar)) {
                                HorizontalDivider(color = p.border)
                                NavigationBar(containerColor = p.bar, tonalElevation = 0.dp, windowInsets = WindowInsets.navigationBars) {
                                    BottomTab.entries.forEach { tab ->
                                        val selected = when (tab) {
                                            BottomTab.OVERVIEW -> currentRoute == ConsoleRoute.OVERVIEW || currentRoute == ConsoleRoute.TOPOLOGY
                                            BottomTab.DEVICES -> currentRoute == ConsoleRoute.DEVICES || currentRoute == ConsoleRoute.PARENTAL
                                            BottomTab.WIFI -> currentRoute.section == NavSection.WIFI
                                            BottomTab.MORE -> currentRoute == ConsoleRoute.MORE || (currentRoute.section != NavSection.WIFI && currentRoute !in setOf(ConsoleRoute.OVERVIEW, ConsoleRoute.TOPOLOGY, ConsoleRoute.DEVICES, ConsoleRoute.PARENTAL))
                                        }
                                        val icon = when (tab) {
                                            BottomTab.OVERVIEW -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
                                            BottomTab.DEVICES -> if (selected) Icons.Rounded.Devices else Icons.Outlined.Devices
                                            BottomTab.WIFI -> if (selected) Icons.Rounded.Wifi else Icons.Outlined.Wifi
                                            BottomTab.MORE -> if (selected) Icons.Rounded.MoreHoriz else Icons.Outlined.MoreHoriz
                                        }
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.navigateTo(tab.rootRoute, clearStack = true) },
                                            icon = { Icon(icon, contentDescription = tab.label) },
                                            label = { Text(tab.label, fontSize = 11.sp, maxLines = 1) },
                                            colors = NavigationBarItemDefaults.colors(selectedIconColor = p.accent, selectedTextColor = p.accent, indicatorColor = p.accentTint, unselectedIconColor = p.textMuted, unselectedTextColor = p.textMuted)
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = if (isWide) 24.dp else 14.dp, vertical = 10.dp)) {
                        Crossfade(targetState = currentRoute, label = "route") { route ->
                            when (route) {
                                ConsoleRoute.OVERVIEW -> OverviewScreen(snapshot, throughput, pollError, parentalRules, speedTests, { viewModel.refreshNow() }, { viewModel.navigateTo(it) })
                                ConsoleRoute.TOPOLOGY -> TopologyScreen(snapshot, adoptedBeacons, autoRefresh, { viewModel.setAutoRefresh(it) }, { viewModel.refreshNow() }, { viewModel.inspectDevice(it) }, { viewModel.displayClientName(it) })
                                ConsoleRoute.DEVICES -> DevicesScreen(snapshot, nicknames, parentalRules, adoptedBeacons, autoRefresh, { viewModel.setAutoRefresh(it) }, { viewModel.inspectDevice(it) }, { viewModel.toggleClientBlock(it) }, { viewModel.kickClient(it) }, { viewModel.sendWakeOnLan(it) }, { m, n -> viewModel.saveDeviceNickname(m, n) }, { viewModel.emitToast(it) })
                                ConsoleRoute.PARENTAL -> ParentalControlsScreen(snapshot, nicknames, parentalRules, { c, r -> viewModel.saveParentalRule(c, r) }, { viewModel.clearAllParentalLimits(it) }, { viewModel.toggleClientBlock(it) })
                                ConsoleRoute.WIFI_MAIN -> MainWifiScreen(snapshot, { r, en -> viewModel.toggleWifi(r, en) }, { r, s, h, i, c, hm, co, enc, k, tx -> viewModel.saveWifiConfig(r, s, h, i, c, hm, co, enc, k, tx) }, { dev, ss, enc, pw, net, iso -> viewModel.addWifiNetwork(dev, ss, enc, pw, net, iso) }, { viewModel.deleteWifiNetwork(it) }, { viewModel.navigateTo(it) })
                                ConsoleRoute.WIFI_SCHEDULE -> WifiScheduleScreen(snapshot, wifiSchedules, adoptedBeacons.size, { viewModel.addSchedule(it) }, { viewModel.toggleSchedule(it) }, { viewModel.removeSchedule(it) }, { viewModel.refreshNow() })
                                ConsoleRoute.WIFI_GUEST -> GuestWifiScreen(snapshot, { r, en -> viewModel.toggleWifi(r, en) }, { dev, ss, enc, pw -> viewModel.addWifiNetwork(dev, ss, enc, pw, "lan", true) }, { viewModel.deleteWifiNetwork(it) })
                                ConsoleRoute.WIFI_IOT -> IotWifiScreen(snapshot, { r, en -> viewModel.toggleWifi(r, en) }, { dev, ss, pw -> viewModel.addWifiNetwork(dev, ss, "psk2", pw, "lan", true) }, { viewModel.deleteWifiNetwork(it) })
                                ConsoleRoute.CHANNEL_SCANNER -> ChannelScannerScreen(scanResults, scanLoading, scanError, snapshot, { viewModel.runWifiScan() }, { r, ch -> viewModel.saveWifiConfig(r, r.ssid, r.hidden, r.isolate, ch.toString(), r.htmode, r.country) })
                                ConsoleRoute.MESH_WIFI -> MeshWifiScreen(snapshot, meshSettings, adoptedBeacons, { r, k, v, u, bs, t -> viewModel.saveMeshSettings(r, k, v, u, bs, t) }, { viewModel.navigateTo(ConsoleRoute.BEACONS) })
                                ConsoleRoute.BEACONS -> BeaconsScreen(snapshot, adoptedBeacons, autoRefresh, { viewModel.setAutoRefresh(it) }, { n, role -> viewModel.adoptBeacon(n, role) }, { viewModel.removeBeacon(it) }, { viewModel.refreshNow() })
                                ConsoleRoute.WAN -> WanSuiteScreen(snapshot, wanConfig, publicIpLookup, { viewModel.reconnectInterface(it) }, { viewModel.lookupPublicIp() }, { viewModel.runConnectivityCheck() }, { viewModel.refreshWanInfo() })
                                ConsoleRoute.LOCAL_NETWORK -> LocalNetworkScreen(snapshot, dnsConfig, { start, lim, lease, en -> viewModel.saveDhcpPool(start, lim, lease, en) }, { viewModel.navigateTo(ConsoleRoute.DNS_NAMES) })
                                ConsoleRoute.DNS_NAMES -> DnsNamesScreen(dnsConfig, dnsError, { viewModel.saveDnsConfig(it) }, { viewModel.navigateTo(ConsoleRoute.ADGUARD_HOME) })
                                ConsoleRoute.ADGUARD_HOME -> AdGuardHomeScreen(adGuardUrl, adGuardStatus, adGuardChecking, { viewModel.saveAndCheckAdGuard(it) }, { viewModel.checkAdGuard() })
                                ConsoleRoute.SEGMENTS -> SegmentsScreen(vlanSegments, { n, t, ip -> viewModel.createVlanSegment(n, t, ip) }, { viewModel.deleteVlanSegment(it) })
                                ConsoleRoute.OPERATION_MODE -> OperationModeScreen(operationMode, snapshot, { viewModel.setOperationMode(it) })
                                ConsoleRoute.SMART_QUEUE -> SmartQueueSuiteScreen(sqmConfig, sqmError, snapshot, { viewModel.refreshSqm() }, { en, ifc, dn, up, m -> viewModel.saveSqm(en, ifc, dn, up, m) })
                                ConsoleRoute.SPEED_UPTIME -> SpeedUptimeScreen(speedTests, uptimeStats, speedTesting, { viewModel.runConnectivityCheck() }, { l, u -> viewModel.runSpeedTest(l, u) }, { viewModel.clearSpeedTests() }, { viewModel.emitToast(it) })
                                ConsoleRoute.VPN -> VpnSuiteScreen(vpnState, vpnLoading, { viewModel.refreshVpn() })
                                ConsoleRoute.ACCESS_MAP -> AccessMapScreen(firewallState, firewallLoading, firewallError, { viewModel.refreshFirewall() }, { n, pr, ep, ip, inp -> viewModel.addPortForward(n, pr, ep, ip, inp) }, { sec, lbl -> viewModel.deleteFirewallSection(sec, lbl) })
                                ConsoleRoute.NETWORK_DOCTOR -> NetworkDoctorScreen(doctorResults, doctorRunning, { viewModel.runDoctor() })
                                ConsoleRoute.CHANGE_HISTORY -> ChangeHistoryScreen(auditLog, { viewModel.rollbackAudit(it) }, { viewModel.refreshNow() })
                                ConsoleRoute.SOFTWARE_UPDATES -> SoftwareUpdatesScreen(updatesState, updatesLoading, autoUpdateHours, { viewModel.setAutoUpdateHours(it) }, { viewModel.refreshUpdates() }, { viewModel.refreshPackageFeeds() })
                                ConsoleRoute.LED_CONFIG -> LedConfigScreen(ledState, snapshot, { r, isNew -> viewModel.saveLedRule(r, isNew) }, { viewModel.deleteLedRule(it) }, { viewModel.setAllLeds(it) }, { viewModel.refreshLeds() })
                                ConsoleRoute.DIAGNOSTICS -> DiagnosticsScreen(diagMode, diagRunning, pingResults, pingSource, diagOutput, diagError, { viewModel.setDiagMode(it) }, { viewModel.runDiagnostic(it) })
                                ConsoleRoute.LOGS -> LogsScreen(systemLogs, kernelLogs, logsLoading, logsError, { viewModel.refreshLogs() })
                                ConsoleRoute.SYSTEM_SETTINGS -> SystemSettingsScreen(systemSettings, snapshot, systemSettingsError, { h, d, t -> viewModel.saveSystemSettings(h, d, t) }, { viewModel.changePassword(it) }, { viewModel.rebootRouter() })
                                ConsoleRoute.ROUTERS -> ManageRoutersScreen(savedProfiles, session.profile, { viewModel.logout() }, { pr, l -> viewModel.updateSavedProfileLabel(pr, l) }, { viewModel.removeSavedProfile(it) })
                                ConsoleRoute.ABOUT -> AboutScreen()
                                ConsoleRoute.MORE -> MoreScreen(isDarkTheme, session.connectedAddress, { viewModel.navigateTo(it) }, { viewModel.toggleTheme() }, { viewModel.rebootRouter() }, { viewModel.logout() })
                            }
                        }
                    }
                }
            }

            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    SidebarMenu(currentRoute, { viewModel.navigateTo(it, clearStack = true) }, Modifier.width(236.dp).fillMaxHeight().background(p.bar).windowInsetsPadding(WindowInsets.statusBars))
                    Box(Modifier.width(1.dp).fillMaxHeight().background(p.border))
                    Box(Modifier.weight(1f).fillMaxHeight()) { content() }
                }
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(drawerContainerColor = p.bar, modifier = Modifier.width(280.dp)) {
                            SidebarMenu(currentRoute, { viewModel.navigateTo(it, clearStack = true); scope.launch { drawerState.close() } }, Modifier.fillMaxSize())
                        }
                    },
                    content = content
                )
            }

            // Device Slide-over Inspector Dialog (6/27)
            inspectedMac?.let { mac ->
                snapshot?.clients?.firstOrNull { it.mac.equals(mac, true) }?.let { client ->
                    DeviceInspectorDrawer(
                        client = client,
                        friendlyName = viewModel.displayClientName(client),
                        parentalRule = parentalRules[client.mac.uppercase()],
                        onDismiss = { viewModel.inspectDevice(null) },
                        onSaveName = { viewModel.saveDeviceNickname(client.mac, it) },
                        onReserveIp = { n, ip -> viewModel.reserveStaticIp(client, n, ip) },
                        onRemoveStatic = { viewModel.removeStaticIp(client) },
                        onToggleBlock = { viewModel.toggleClientBlock(client) },
                        onKick = { viewModel.kickClient(client) },
                        onWake = { viewModel.sendWakeOnLan(client) },
                        onSaveLimits = { dn, up ->
                            val cur = parentalRules[client.mac.uppercase()] ?: DeviceParentalRule(client.mac)
                            viewModel.saveParentalRule(client, cur.copy(downLimitMbps = dn, upLimitMbps = up))
                        }
                    )
                }
            }

            if (showSearch) {
                QuickSearchDialog(snapshot, nicknames, { viewModel.navigateTo(it); showSearch = false }, { viewModel.inspectDevice(it); showSearch = false }, { showSearch = false })
            }
        }
    }
}

@Composable
private fun SidebarMenu(activeRoute: ConsoleRoute, onSelect: (ConsoleRoute) -> Unit, modifier: Modifier) {
    val p = BoseTechThemeTokens.palette
    val sections = remember { ConsoleRoute.sidebarRoutesBySection }
    Column(verticalArrangement = Arrangement.SpaceBetween, modifier = modifier.padding(12.dp)) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
                BoseTechLogo(size = 30.dp)
                Spacer(Modifier.width(10.dp))
                BoseTechWordmark(fontSize = 16f)
            }
            HorizontalDivider(color = p.border, modifier = Modifier.padding(bottom = 8.dp))
            NavSection.entries.forEach { sec ->
                Text(sec.title, style = MaterialTheme.typography.labelSmall, color = p.textMuted, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                sections[sec].orEmpty().forEach { r ->
                    val active = r == activeRoute
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (active) p.accentTint else Color.Transparent)
                            .then(if (active) Modifier.border(1.dp, p.accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp)) else Modifier)
                            .clickable { onSelect(r) }
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                    ) {
                        Icon(routeIcon(r), contentDescription = null, tint = if (active) p.accent else p.textSecondary, modifier = Modifier.size(18.dp))
                        Text(r.title, color = if (active) p.accent else p.textSecondary, fontSize = 13.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 6.dp))
            Text("Made by BoseTech", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = p.textMuted, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun QuickSearchDialog(snapshot: com.example.data.LiveRouterSnapshot?, nicknames: Map<String, String>, onRoute: (ConsoleRoute) -> Unit, onDevice: (String) -> Unit, onDismiss: () -> Unit) {
    val p = BoseTechThemeTokens.palette
    var q by remember { mutableStateOf("") }
    val routes = ConsoleRoute.entries.filter { it != ConsoleRoute.MORE && (q.isBlank() || it.title.contains(q, true) || it.keywords.contains(q, true)) }.take(10)
    val clients = if (q.isBlank()) emptyList() else snapshot?.clients.orEmpty().filter {
        val nm = nicknames[it.mac] ?: it.name
        nm.contains(q, true) || it.ip.contains(q, true) || it.mac.contains(q, true)
    }.take(5)
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = p.card,
        title = { Text("Search Console", color = p.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                ConsoleTextField(q, { q = it }, "", placeholder = "Jump to page or device…")
                if (clients.isNotEmpty()) {
                    Text("DEVICES", style = MaterialTheme.typography.labelSmall, color = p.accent)
                    clients.forEach { c ->
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onDevice(c.mac) }.padding(8.dp)) {
                            Text(nicknames[c.mac] ?: c.name, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(c.ip, color = p.textMuted, fontSize = 11.sp)
                        }
                    }
                }
                Text("PAGES", style = MaterialTheme.typography.labelSmall, color = p.accent)
                routes.forEach { r ->
                    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onRoute(r) }.padding(vertical = 6.dp, horizontal = 8.dp)) {
                        Text(r.title, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(r.subtitle, color = p.textMuted, fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = p.accent) } }
    )
}

private fun routeIcon(r: ConsoleRoute): ImageVector = when (r) {
    ConsoleRoute.OVERVIEW -> Icons.Rounded.Dashboard
    ConsoleRoute.TOPOLOGY -> Icons.Rounded.Hub
    ConsoleRoute.DEVICES -> Icons.Rounded.Devices
    ConsoleRoute.PARENTAL -> Icons.Rounded.FamilyRestroom
    ConsoleRoute.WIFI_MAIN -> Icons.Rounded.Wifi
    ConsoleRoute.WIFI_SCHEDULE -> Icons.Rounded.Schedule
    ConsoleRoute.WIFI_GUEST -> Icons.Rounded.PersonAdd
    ConsoleRoute.WIFI_IOT -> Icons.Rounded.Memory
    ConsoleRoute.CHANNEL_SCANNER -> Icons.Rounded.Radar
    ConsoleRoute.MESH_WIFI -> Icons.Rounded.DeviceHub
    ConsoleRoute.BEACONS -> Icons.Rounded.Router
    ConsoleRoute.WAN -> Icons.Rounded.Public
    ConsoleRoute.LOCAL_NETWORK -> Icons.Rounded.Lan
    ConsoleRoute.DNS_NAMES -> Icons.Rounded.Dns
    ConsoleRoute.ADGUARD_HOME -> Icons.Rounded.VerifiedUser
    ConsoleRoute.SEGMENTS -> Icons.Rounded.Layers
    ConsoleRoute.OPERATION_MODE -> Icons.Rounded.Tune
    ConsoleRoute.SMART_QUEUE -> Icons.Rounded.Speed
    ConsoleRoute.SPEED_UPTIME -> Icons.Rounded.TrendingUp
    ConsoleRoute.VPN -> Icons.Rounded.VpnKey
    ConsoleRoute.ACCESS_MAP -> Icons.Rounded.Shield
    ConsoleRoute.NETWORK_DOCTOR -> Icons.Rounded.HealthAndSafety
    ConsoleRoute.CHANGE_HISTORY -> Icons.Rounded.History
    ConsoleRoute.SOFTWARE_UPDATES -> Icons.Rounded.SystemUpdate
    ConsoleRoute.LED_CONFIG -> Icons.Rounded.Lightbulb
    ConsoleRoute.SYSTEM_SETTINGS -> Icons.Rounded.Settings
    ConsoleRoute.ROUTERS -> Icons.Rounded.SwitchAccount
    ConsoleRoute.ABOUT -> Icons.Rounded.Info
    ConsoleRoute.DIAGNOSTICS -> Icons.Rounded.NetworkCheck
    ConsoleRoute.LOGS -> Icons.AutoMirrored.Rounded.Subject
    ConsoleRoute.MORE -> Icons.Rounded.MoreHoriz
}
