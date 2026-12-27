package com.example.ui

import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LiveThroughputState(
    val rxBpsSeries: List<Float> = emptyList(),
    val txBpsSeries: List<Float> = emptyList(),
    val currentRxBps: Float = 0f,
    val currentTxBps: Float = 0f
)

class RouterConsoleViewModel(prefs: SharedPreferences? = null) : ViewModel() {

    private val rpc = GatewayRpcClient()
    private val ext = GatewayExtendedRpc(rpc)
    private val store = GatewayProfileStore(prefs)

    private var pollJob: Job? = null
    private var lastRxBytes: Long = -1L
    private var lastTxBytes: Long = -1L
    private var lastSampleMs: Long = 0L
    private var pendingRetryPassword: String = ""

    private val _isDarkTheme = MutableStateFlow(store.loadDarkTheme())
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _autoRefresh = MutableStateFlow(store.loadAutoRefresh())
    val autoRefresh: StateFlow<Boolean> = _autoRefresh.asStateFlow()

    private val _autoUpdateHours = MutableStateFlow(store.loadAutoUpdateHours())
    val autoUpdateHours: StateFlow<Int> = _autoUpdateHours.asStateFlow()

    private val _activeSession = MutableStateFlow<ActiveGatewaySession?>(null)
    val activeSession: StateFlow<ActiveGatewaySession?> = _activeSession.asStateFlow()

    private val _isConnecting = MutableStateFlow(false)
    val isConnecting: StateFlow<Boolean> = _isConnecting.asStateFlow()

    private val _connectError = MutableStateFlow<String?>(null)
    val connectError: StateFlow<String?> = _connectError.asStateFlow()

    private val _sslPromptProfile = MutableStateFlow<GatewayProfile?>(null)
    val sslPromptProfile: StateFlow<GatewayProfile?> = _sslPromptProfile.asStateFlow()

    private val _savedProfiles = MutableStateFlow(store.loadProfiles())
    val savedProfiles: StateFlow<List<GatewayProfile>> = _savedProfiles.asStateFlow()

    private val _snapshot = MutableStateFlow<LiveRouterSnapshot?>(null)
    val snapshot: StateFlow<LiveRouterSnapshot?> = _snapshot.asStateFlow()

    private val _pollError = MutableStateFlow<String?>(null)
    val pollError: StateFlow<String?> = _pollError.asStateFlow()

    private val _throughput = MutableStateFlow(LiveThroughputState())
    val throughput: StateFlow<LiveThroughputState> = _throughput.asStateFlow()

    private val _currentRoute = MutableStateFlow(ConsoleRoute.OVERVIEW)
    val currentRoute: StateFlow<ConsoleRoute> = _currentRoute.asStateFlow()
    private val backStack = mutableListOf<ConsoleRoute>()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _inspectedDeviceMac = MutableStateFlow<String?>(null)
    val inspectedDeviceMac: StateFlow<String?> = _inspectedDeviceMac.asStateFlow()

    private val _nicknames = MutableStateFlow(store.loadNicknames())
    val nicknames: StateFlow<Map<String, String>> = _nicknames.asStateFlow()

    private val _parentalRules = MutableStateFlow(store.loadParentalRules())
    val parentalRules: StateFlow<Map<String, DeviceParentalRule>> = _parentalRules.asStateFlow()

    private val _wifiSchedules = MutableStateFlow(store.loadSchedules())
    val wifiSchedules: StateFlow<List<WifiScheduleRule>> = _wifiSchedules.asStateFlow()

    private val _adoptedBeacons = MutableStateFlow(store.loadAdoptedBeacons())
    val adoptedBeacons: StateFlow<List<MeshNodeItem>> = _adoptedBeacons.asStateFlow()

    private val _auditLog = MutableStateFlow(store.loadAuditLog())
    val auditLog: StateFlow<List<ChangeAuditEntry>> = _auditLog.asStateFlow()

    private val _speedTests = MutableStateFlow(store.loadSpeedTests())
    val speedTests: StateFlow<List<SpeedTestRecord>> = _speedTests.asStateFlow()

    private val _uptimeStats = MutableStateFlow(UptimeStats())
    val uptimeStats: StateFlow<UptimeStats> = _uptimeStats.asStateFlow()

    private val _speedTesting = MutableStateFlow(false)
    val speedTesting: StateFlow<Boolean> = _speedTesting.asStateFlow()

    private val _firewallState = MutableStateFlow<FirewallState?>(null)
    val firewallState: StateFlow<FirewallState?> = _firewallState.asStateFlow()
    private val _firewallLoading = MutableStateFlow(false)
    val firewallLoading: StateFlow<Boolean> = _firewallLoading.asStateFlow()
    private val _firewallError = MutableStateFlow<String?>(null)
    val firewallError: StateFlow<String?> = _firewallError.asStateFlow()

    private val _sqmConfig = MutableStateFlow<SqQueueConfig?>(null)
    val sqmConfig: StateFlow<SqQueueConfig?> = _sqmConfig.asStateFlow()
    private val _sqmError = MutableStateFlow<String?>(null)
    val sqmError: StateFlow<String?> = _sqmError.asStateFlow()

    private val _dnsConfig = MutableStateFlow(DnsConfigState())
    val dnsConfig: StateFlow<DnsConfigState> = _dnsConfig.asStateFlow()
    private val _dnsError = MutableStateFlow<String?>(null)
    val dnsError: StateFlow<String?> = _dnsError.asStateFlow()

    private val _wanConfig = MutableStateFlow(WanConfigState())
    val wanConfig: StateFlow<WanConfigState> = _wanConfig.asStateFlow()
    private val _publicIpLookup = MutableStateFlow("")
    val publicIpLookup: StateFlow<String> = _publicIpLookup.asStateFlow()

    private val _vlanSegments = MutableStateFlow<List<VlanSegmentItem>>(emptyList())
    val vlanSegments: StateFlow<List<VlanSegmentItem>> = _vlanSegments.asStateFlow()

    private val _operationMode = MutableStateFlow(OperationMode.GATEWAY)
    val operationMode: StateFlow<OperationMode> = _operationMode.asStateFlow()

    private val _meshSettings = MutableStateFlow(MeshSettingsState())
    val meshSettings: StateFlow<MeshSettingsState> = _meshSettings.asStateFlow()

    private val _vpnState = MutableStateFlow(VpnFullState())
    val vpnState: StateFlow<VpnFullState> = _vpnState.asStateFlow()
    private val _vpnLoading = MutableStateFlow(false)
    val vpnLoading: StateFlow<Boolean> = _vpnLoading.asStateFlow()

    private val _doctorResults = MutableStateFlow<List<DoctorCheckResult>>(emptyList())
    val doctorResults: StateFlow<List<DoctorCheckResult>> = _doctorResults.asStateFlow()
    private val _doctorRunning = MutableStateFlow(false)
    val doctorRunning: StateFlow<Boolean> = _doctorRunning.asStateFlow()

    private val _updatesState = MutableStateFlow(PackageUpdatesState())
    val updatesState: StateFlow<PackageUpdatesState> = _updatesState.asStateFlow()
    private val _updatesLoading = MutableStateFlow(false)
    val updatesLoading: StateFlow<Boolean> = _updatesLoading.asStateFlow()

    private val _ledState = MutableStateFlow(LedState())
    val ledState: StateFlow<LedState> = _ledState.asStateFlow()

    private val _adGuardUrl = MutableStateFlow("")
    val adGuardUrl: StateFlow<String> = _adGuardUrl.asStateFlow()
    private val _adGuardStatus = MutableStateFlow(AdGuardStatusState())
    val adGuardStatus: StateFlow<AdGuardStatusState> = _adGuardStatus.asStateFlow()
    private val _adGuardChecking = MutableStateFlow(false)
    val adGuardChecking: StateFlow<Boolean> = _adGuardChecking.asStateFlow()

    private val _systemSettings = MutableStateFlow<SystemSettingsState?>(null)
    val systemSettings: StateFlow<SystemSettingsState?> = _systemSettings.asStateFlow()
    private val _systemSettingsError = MutableStateFlow<String?>(null)
    val systemSettingsError: StateFlow<String?> = _systemSettingsError.asStateFlow()

    private val _scanResults = MutableStateFlow<List<WifiScanEntry>>(emptyList())
    val scanResults: StateFlow<List<WifiScanEntry>> = _scanResults.asStateFlow()
    private val _scanLoading = MutableStateFlow(false)
    val scanLoading: StateFlow<Boolean> = _scanLoading.asStateFlow()
    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError.asStateFlow()

    private val _systemLogs = MutableStateFlow<List<RouterLogEntry>>(emptyList())
    val systemLogs: StateFlow<List<RouterLogEntry>> = _systemLogs.asStateFlow()
    private val _kernelLogs = MutableStateFlow<List<RouterLogEntry>>(emptyList())
    val kernelLogs: StateFlow<List<RouterLogEntry>> = _kernelLogs.asStateFlow()
    private val _logsLoading = MutableStateFlow(false)
    val logsLoading: StateFlow<Boolean> = _logsLoading.asStateFlow()
    private val _logsError = MutableStateFlow<String?>(null)
    val logsError: StateFlow<String?> = _logsError.asStateFlow()

    private val _diagMode = MutableStateFlow("PING")
    val diagMode: StateFlow<String> = _diagMode.asStateFlow()
    private val _diagRunning = MutableStateFlow(false)
    val diagRunning: StateFlow<Boolean> = _diagRunning.asStateFlow()
    private val _pingResults = MutableStateFlow<List<RealPingLine>>(emptyList())
    val pingResults: StateFlow<List<RealPingLine>> = _pingResults.asStateFlow()
    private val _pingSource = MutableStateFlow("")
    val pingSource: StateFlow<String> = _pingSource.asStateFlow()
    private val _diagOutput = MutableStateFlow<List<String>>(emptyList())
    val diagOutput: StateFlow<List<String>> = _diagOutput.asStateFlow()
    private val _diagError = MutableStateFlow<String?>(null)
    val diagError: StateFlow<String?> = _diagError.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    fun displayClientName(client: LiveClient): String = _nicknames.value[client.mac.uppercase()]?.takeIf { it.isNotBlank() } ?: client.name

    fun clearConnectError() { _connectError.value = null; _sslPromptProfile.value = null }

    fun connectWithAddress(rawAddress: String, fallbackAddress: String, username: String, password: String, trustSelfSigned: Boolean = false) {
        if (_isConnecting.value) return
        val parsed = rpc.parseRouterAddress(rawAddress) ?: run {
            _connectError.value = "Enter a valid router address (e.g. 192.168.1.1 or https://192.168.1.1:8443)."
            return
        }
        val cleanFallback = fallbackAddress.trim()
        if (cleanFallback.isNotEmpty() && rpc.parseRouterAddress(cleanFallback, defaultHttps = parsed.useHttps) == null) {
            _connectError.value = "Fallback address is invalid."
            return
        }
        performConnect(GatewayProfile("", parsed.host, parsed.port, parsed.useHttps, trustSelfSigned, username.trim().ifBlank { "root" }, cleanFallback), password)
    }

    fun approveSslAndRetry() {
        val failed = _sslPromptProfile.value ?: return
        val pw = pendingRetryPassword
        _sslPromptProfile.value = null
        performConnect(failed.copy(trustSelfSigned = true), pw)
    }

    private fun performConnect(profile: GatewayProfile, password: String) {
        viewModelScope.launch {
            _isConnecting.value = true; _connectError.value = null; _sslPromptProfile.value = null
            pendingRetryPassword = password
            when (val res = rpc.loginWithFallback(profile, password)) {
                is RpcConnectResult.Success -> {
                    pendingRetryPassword = ""
                    _savedProfiles.value = store.upsertProfile(res.session.profile)
                    _activeSession.value = res.session
                    _adGuardUrl.value = store.loadAdGuardUrl(res.session.profile.host)
                    _snapshot.value = null; _throughput.value = LiveThroughputState()
                    backStack.clear(); _currentRoute.value = ConsoleRoute.OVERVIEW
                    startPolling(res.session)
                    refreshFirewall(); refreshSqm(); refreshDnsDhcp(); refreshSystemSettings(); refreshLogs()
                    emitToast("Connected to ${res.boardTitle}")
                }
                is RpcConnectResult.Error -> {
                    _connectError.value = res.message
                    if (res.isSslError && res.failedProfile != null) _sslPromptProfile.value = res.failedProfile
                    else pendingRetryPassword = ""
                }
            }
            _isConnecting.value = false
        }
    }

    fun logout() {
        val s = _activeSession.value
        pollJob?.cancel(); pollJob = null; pendingRetryPassword = ""
        _activeSession.value = null; _snapshot.value = null; _inspectedDeviceMac.value = null
        _throughput.value = LiveThroughputState(); _pollError.value = null
        _connectError.value = null; _sslPromptProfile.value = null
        backStack.clear(); _currentRoute.value = ConsoleRoute.OVERVIEW
        viewModelScope.launch { if (s != null) rpc.logout(s) }
    }

    fun toggleTheme() { val n = !_isDarkTheme.value; _isDarkTheme.value = n; store.saveDarkTheme(n) }
    fun setAutoRefresh(enabled: Boolean) { _autoRefresh.value = enabled; store.saveAutoRefresh(enabled) }
    fun setAutoUpdateHours(hours: Int) { _autoUpdateHours.value = hours; store.saveAutoUpdateHours(hours); emitToast("Auto-check interval set to ${hours}h") }
    fun inspectDevice(mac: String?) { _inspectedDeviceMac.value = mac }

    fun navigateTo(route: ConsoleRoute, clearStack: Boolean = false) {
        if (route == _currentRoute.value) return
        if (clearStack) backStack.clear() else { backStack.add(_currentRoute.value); if (backStack.size > 30) backStack.removeAt(0) }
        _currentRoute.value = route
        when (route) {
            ConsoleRoute.ACCESS_MAP, ConsoleRoute.PARENTAL -> if (_firewallState.value == null) refreshFirewall()
            ConsoleRoute.SMART_QUEUE -> if (_sqmConfig.value == null) refreshSqm()
            ConsoleRoute.DNS_NAMES, ConsoleRoute.LOCAL_NETWORK -> refreshDnsDhcp()
            ConsoleRoute.WAN -> refreshWanInfo()
            ConsoleRoute.SEGMENTS -> refreshVlans()
            ConsoleRoute.VPN -> refreshVpn()
            ConsoleRoute.NETWORK_DOCTOR -> runDoctor()
            ConsoleRoute.SOFTWARE_UPDATES -> refreshUpdates()
            ConsoleRoute.LED_CONFIG -> refreshLeds()
            ConsoleRoute.ADGUARD_HOME -> checkAdGuard()
            ConsoleRoute.SYSTEM_SETTINGS -> if (_systemSettings.value == null) refreshSystemSettings()
            ConsoleRoute.LOGS -> if (_systemLogs.value.isEmpty() && _kernelLogs.value.isEmpty()) refreshLogs()
            else -> Unit
        }
    }

    fun navigateBack(): Boolean {
        if (_inspectedDeviceMac.value != null) { _inspectedDeviceMac.value = null; return true }
        if (backStack.isNotEmpty()) { _currentRoute.value = backStack.removeAt(backStack.lastIndex); return true }
        if (_currentRoute.value != ConsoleRoute.OVERVIEW) { _currentRoute.value = ConsoleRoute.OVERVIEW; return true }
        return false
    }

    private fun startPolling(session: ActiveGatewaySession) {
        pollJob?.cancel(); lastRxBytes = -1L; lastTxBytes = -1L; lastSampleMs = 0L
        pollJob = viewModelScope.launch {
            pollOnce(session)
            while (_activeSession.value != null) {
                delay(3000L)
                if (_autoRefresh.value) pollOnce(session)
            }
        }
    }

    fun refreshNow() {
        val s = _activeSession.value ?: return
        viewModelScope.launch { _isRefreshing.value = true; pollOnce(s); _isRefreshing.value = false }
    }

    private suspend fun pollOnce(session: ActiveGatewaySession) {
        rpc.fetchLiveSnapshot(session).onSuccess { snap ->
            _snapshot.value = snap; _pollError.value = null
            if (snap.radios.isNotEmpty()) {
                _meshSettings.value = _meshSettings.value.copy(
                    ieee80211r = snap.radios.any { it.ieee80211r },
                    ieee80211k = snap.radios.any { it.ieee80211k },
                    ieee80211v = snap.radios.any { it.ieee80211v }
                )
            }
            val now = System.currentTimeMillis()
            if (lastRxBytes >= 0L && lastSampleMs > 0L && now > lastSampleMs) {
                val secs = (now - lastSampleMs) / 1000f
                val rx = ((snap.totalRxBytes - lastRxBytes).coerceAtLeast(0L) * 8f) / secs
                val tx = ((snap.totalTxBytes - lastTxBytes).coerceAtLeast(0L) * 8f) / secs
                val cur = _throughput.value
                _throughput.value = LiveThroughputState((cur.rxBpsSeries + rx).takeLast(40), (cur.txBpsSeries + tx).takeLast(40), rx, tx)
            }
            lastRxBytes = snap.totalRxBytes; lastTxBytes = snap.totalTxBytes; lastSampleMs = now
        }.onFailure { _pollError.value = it.localizedMessage ?: "Connection interrupted" }
    }

    private fun recordAudit(module: String, summary: String, pkg: String = "", sec: String = "", field: String = "", prev: String = "", next: String = "") {
        val entry = ChangeAuditEntry(
            id = "aud-${System.currentTimeMillis()}",
            timestampLabel = SimpleDateFormat("MMM d, HH:mm:ss", Locale.US).format(Date()),
            source = "App", module = module, summary = summary,
            configPackage = pkg, section = sec, field = field, previousValue = prev, newValue = next
        )
        val updated = listOf(entry) + _auditLog.value.take(99)
        _auditLog.value = updated; store.saveAuditLog(updated)
    }

    fun rollbackAudit(entry: ChangeAuditEntry) {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            val ok = ext.rollbackUciField(s, entry)
            if (ok) {
                val updated = _auditLog.value.map { if (it.id == entry.id) it.copy(rolledBack = true) else it }
                _auditLog.value = updated; store.saveAuditLog(updated)
                emitToast("Rolled back: ${entry.summary}")
                pollOnce(s)
            } else emitToast("Router declined rollback for this entry")
        }
    }

    // Devices & Parental
    fun saveDeviceNickname(mac: String, name: String) {
        store.saveNickname(mac, name)
        _nicknames.value = store.loadNicknames()
        recordAudit("Devices", "Renamed $mac to ${name.ifBlank { "default" }}")
        emitToast("Friendly name saved")
    }

    fun toggleClientBlock(client: LiveClient) {
        val s = _activeSession.value ?: return
        val block = !client.isBlocked
        viewModelScope.launch {
            val ok = rpc.setClientBlocked(s, client, block)
            if (ok) {
                recordAudit("Firewall", "${if (block) "Blocked" else "Unblocked"} ${displayClientName(client)}")
                emitToast("${if (block) "Blocked" else "Unblocked"} ${displayClientName(client)}")
                pollOnce(s)
            } else emitToast("Router declined firewall rule")
        }
    }

    fun reserveStaticIp(client: LiveClient, name: String, ip: String) {
        val s = _activeSession.value ?: return
        if (!rpc.isValidIpv4(ip)) { emitToast("Enter a valid IPv4 address"); return }
        viewModelScope.launch {
            val ok = rpc.reserveStaticLease(s, name, client.mac, ip)
            if (ok) { recordAudit("DHCP", "Reserved $ip for $name"); emitToast("Static IP $ip reserved"); pollOnce(s) }
            else emitToast("Router declined static lease")
        }
    }

    fun removeStaticIp(client: LiveClient) {
        val s = _activeSession.value ?: return
        val sec = client.staticLeaseSection ?: return
        viewModelScope.launch {
            val ok = rpc.removeStaticLease(s, sec)
            if (ok) { recordAudit("DHCP", "Removed static IP for ${displayClientName(client)}"); emitToast("Static lease removed"); pollOnce(s) }
        }
    }

    fun kickClient(client: LiveClient) {
        val s = _activeSession.value ?: return
        if (!client.isWireless) { emitToast("Disconnect applies only to wireless devices"); return }
        viewModelScope.launch {
            val ok = rpc.kickWifiClient(s, client.radioInterface, client.mac)
            emitToast(if (ok) "Disconnected ${displayClientName(client)}" else "Router declined disconnect")
            if (ok) pollOnce(s)
        }
    }

    fun sendWakeOnLan(client: LiveClient) {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            val ok = rpc.sendWakeOnLan(s, client.mac)
            emitToast(if (ok) "Wake packet sent to ${displayClientName(client)}" else "Wake-on-LAN tool unavailable on router")
        }
    }

    fun saveParentalRule(client: LiveClient, rule: DeviceParentalRule) {
        val map = _parentalRules.value.toMutableMap()
        map[client.mac.uppercase()] = rule
        _parentalRules.value = map; store.saveParentalRules(map)
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            val ok = ext.setParentalFirewallSchedule(s, client.mac, displayClientName(client), rule.scheduleEnabled, rule.fromTime, rule.toTime, rule.daysCsv)
            if (rule.paused != client.isBlocked && rule.paused) rpc.setClientBlocked(s, client, true)
            recordAudit("Parental", "Updated schedule/limits for ${displayClientName(client)}")
            emitToast(if (ok || !rule.scheduleEnabled) "Parental rule saved" else "Saved locally (router rule declined)")
            pollOnce(s)
        }
    }

    fun clearAllParentalLimits(client: LiveClient) {
        val map = _parentalRules.value.toMutableMap()
        map.remove(client.mac.uppercase())
        _parentalRules.value = map; store.saveParentalRules(map)
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            ext.setParentalFirewallSchedule(s, client.mac, displayClientName(client), false, "22:00", "07:00", "")
            if (client.isBlocked) rpc.setClientBlocked(s, client, false)
            recordAudit("Parental", "Cleared all limits for ${displayClientName(client)}")
            emitToast("All limits removed for ${displayClientName(client)}")
            pollOnce(s)
        }
    }

    // Wi-Fi Suite
    fun toggleWifi(radio: LiveWifiRadio, enabled: Boolean) {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            val ok = rpc.setWifiEnabled(s, radio.section, enabled)
            if (ok) {
                recordAudit("Wi-Fi", "${if (enabled) "Enabled" else "Disabled"} ${radio.ssid}", "wireless", radio.section, "disabled", if (radio.disabled) "1" else "0", if (enabled) "0" else "1")
                emitToast("${radio.ssid} ${if (enabled) "enabled" else "disabled"}")
                pollOnce(s)
            } else emitToast("Router declined wireless toggle")
        }
    }

    fun saveWifiConfig(radio: LiveWifiRadio, ssid: String, hidden: Boolean, isolate: Boolean, channel: String, htmode: String, country: String, encryption: String? = null, key: String? = null, txPower: String? = null) {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            val ok = rpc.updateWifiInterface(s, radio.section, radio.radioName, ssid, hidden, isolate, channel, htmode, country, encryption, key, txPower)
            if (ok) { recordAudit("Wi-Fi", "Updated $ssid (${radio.bandLabel})"); emitToast("Wireless settings saved"); pollOnce(s) }
            else emitToast("Router declined wireless update")
        }
    }

    fun addWifiNetwork(radioName: String, ssid: String, encryption: String, password: String, network: String, isolate: Boolean) {
        val s = _activeSession.value ?: return
        if (ssid.isBlank()) { emitToast("Enter an SSID name"); return }
        viewModelScope.launch {
            val ok = ext.createWifiNetwork(s, radioName, ssid, encryption, password, network, isolate)
            if (ok) { recordAudit("Wi-Fi", "Created SSID $ssid ($network)"); emitToast("Created $ssid"); pollOnce(s) }
            else emitToast("Router declined creating SSID")
        }
    }

    fun deleteWifiNetwork(radio: LiveWifiRadio) {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            val ok = ext.deleteWifiSection(s, radio.section)
            if (ok) { recordAudit("Wi-Fi", "Removed SSID ${radio.ssid}"); emitToast("Removed ${radio.ssid}"); pollOnce(s) }
            else emitToast("Router declined removing SSID")
        }
    }

    fun saveMeshSettings(r: Boolean, k: Boolean, v: Boolean, usteer: Boolean, bandSteering: Boolean, thresholdDbm: Int) {
        val s = _activeSession.value ?: return
        val radios = _snapshot.value?.radios.orEmpty()
        _meshSettings.value = _meshSettings.value.copy(ieee80211r = r, ieee80211k = k, ieee80211v = v, usteerEnabled = usteer, bandSteering = bandSteering, roamingThresholdDbm = thresholdDbm)
        viewModelScope.launch {
            val ok = ext.saveMeshRoaming(s, radios, r, k, v)
            recordAudit("Mesh Wi-Fi", "Updated 802.11r=$r k=$k v=$v threshold=$thresholdDbm dBm")
            emitToast(if (ok) "Mesh roaming settings applied" else "Saved locally (router declined update)")
            pollOnce(s)
        }
    }

    fun runWifiScan() {
        val s = _activeSession.value ?: return
        if (_scanLoading.value) return
        viewModelScope.launch {
            _scanLoading.value = true; _scanError.value = null
            val devs = _snapshot.value?.radios?.map { it.radioName }?.distinct().orEmpty()
            rpc.scanNearbyWifi(s, devs).onSuccess { _scanResults.value = it }.onFailure { _scanError.value = it.localizedMessage ?: "Scan unavailable" }
            _scanLoading.value = false
        }
    }

    fun addSchedule(rule: WifiScheduleRule) { val u = _wifiSchedules.value + rule; _wifiSchedules.value = u; store.saveSchedules(u); recordAudit("Wi-Fi Schedule", "Added ${rule.targetSsid} (${rule.offTime}-${rule.onTime})"); emitToast("Schedule saved") }
    fun toggleSchedule(id: String) { val u = _wifiSchedules.value.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }; _wifiSchedules.value = u; store.saveSchedules(u) }
    fun removeSchedule(id: String) { val u = _wifiSchedules.value.filterNot { it.id == id }; _wifiSchedules.value = u; store.saveSchedules(u); emitToast("Schedule removed") }

    // Beacons
    fun adoptBeacon(node: MeshNodeItem, role: String) {
        val u = _adoptedBeacons.value.filterNot { it.mac == node.mac } + node.copy(role = role, online = true)
        _adoptedBeacons.value = u; store.saveAdoptedBeacons(u)
        recordAudit("Beacons", "Adopted ${node.name} as $role"); emitToast("Adopted ${node.name}")
    }
    fun removeBeacon(mac: String) {
        val u = _adoptedBeacons.value.filterNot { it.mac == mac }
        _adoptedBeacons.value = u; store.saveAdoptedBeacons(u); emitToast("Removed node from fleet")
    }

    // WAN / DNS / DHCP / VLANs / Operation Mode
    fun refreshWanInfo() {
        val s = _activeSession.value ?: return
        viewModelScope.launch { _wanConfig.value = ext.fetchWanAndDdns(s, _snapshot.value) }
    }

    fun lookupPublicIp() {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            ext.lookupPublicIp(s).onSuccess { _publicIpLookup.value = it; emitToast("Public IP: $it") }
                .onFailure { emitToast(it.localizedMessage ?: "Lookup failed") }
        }
    }

    fun reconnectInterface(iface: String) {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            val ok = rpc.reconnectInterface(s, iface)
            emitToast(if (ok) "Reconnecting $iface…" else "Router declined reconnect")
            if (ok) { delay(700L); pollOnce(s) }
        }
    }

    fun refreshDnsDhcp() {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            _dnsError.value = null
            ext.fetchDnsDhcpConfig(s).onSuccess { _dnsConfig.value = it }.onFailure { _dnsError.value = it.localizedMessage }
        }
    }

    fun saveDnsConfig(cfg: DnsConfigState) {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            val ok = ext.saveDnsConfig(s, cfg)
            if (ok) { _dnsConfig.value = cfg; recordAudit("DNS", "Updated dnsmasq (${cfg.domain})"); emitToast("DNS settings applied") }
            else emitToast("Router declined DNS update")
        }
    }

    fun saveDhcpPool(start: String, limit: String, lease: String, enabled: Boolean) {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            val ok = ext.saveDhcpPool(s, _dnsConfig.value.dhcpSection, start, limit, lease, enabled)
            if (ok) { recordAudit("DHCP", "Updated pool start=$start limit=$limit lease=$lease"); emitToast("DHCP pool updated"); refreshDnsDhcp() }
            else emitToast("Router declined DHCP update")
        }
    }

    fun refreshVlans() {
        val s = _activeSession.value ?: return
        viewModelScope.launch { _vlanSegments.value = ext.fetchVlanSegments(s, _snapshot.value) }
    }

    fun createVlanSegment(name: String, tag: Int, ip: String) {
        val s = _activeSession.value ?: return
        if (!rpc.isValidIpv4(ip)) { emitToast("Enter a valid IPv4 gateway address"); return }
        viewModelScope.launch {
            val ok = ext.createVlanSegment(s, name, tag, ip)
            if (ok) { recordAudit("Segments", "Created VLAN $tag ($name)"); emitToast("VLAN $tag created"); pollOnce(s); refreshVlans() }
            else emitToast("Router declined VLAN creation")
        }
    }

    fun deleteVlanSegment(seg: VlanSegmentItem) {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            val ok = ext.deleteVlanSegment(s, seg.section)
            if (ok) { recordAudit("Segments", "Removed ${seg.name}"); emitToast("Segment removed"); pollOnce(s); refreshVlans() }
        }
    }

    fun setOperationMode(mode: OperationMode) {
        _operationMode.value = mode
        recordAudit("Operation Mode", "Selected ${mode.title}")
        emitToast("Mode set to ${mode.title}")
    }

    // AdGuard Home
    fun saveAndCheckAdGuard(url: String) {
        val clean = url.trim()
        _adGuardUrl.value = clean; store.saveAdGuardUrl(clean)
        checkAdGuard()
    }

    fun checkAdGuard() {
        val url = _adGuardUrl.value.trim()
        if (url.isEmpty()) return
        viewModelScope.launch {
            _adGuardChecking.value = true
            _adGuardStatus.value = ext.checkAdGuardHome(url)
            _adGuardChecking.value = false
        }
    }

    // Firewall / Smart Queue / Speed Test / VPN
    fun refreshFirewall() {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            _firewallLoading.value = true; _firewallError.value = null
            rpc.fetchFirewallState(s).onSuccess { _firewallState.value = it }.onFailure { _firewallError.value = it.localizedMessage }
            _firewallLoading.value = false
        }
    }

    fun addPortForward(name: String, proto: String, extPort: String, intIp: String, intPort: String) {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            val ok = rpc.addPortForward(s, name, proto, extPort, intIp, intPort)
            emitToast(if (ok) "Port forward added" else "Invalid values or router declined rule")
            if (ok) { recordAudit("Firewall", "Added port forward $name ($extPort → $intIp)"); refreshFirewall() }
        }
    }

    fun deleteFirewallSection(section: String, label: String) {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            val ok = rpc.deleteFirewallSection(s, section)
            emitToast(if (ok) "Deleted $label" else "Router declined deletion")
            if (ok) refreshFirewall()
        }
    }

    fun refreshSqm() {
        val s = _activeSession.value ?: return
        val wanDev = _snapshot.value?.interfaces?.firstOrNull { it.name == "wan" }?.device ?: "eth0"
        viewModelScope.launch {
            _sqmError.value = null
            rpc.fetchSqmConfig(s, wanDev).onSuccess { _sqmConfig.value = it }.onFailure { _sqmError.value = it.localizedMessage }
        }
    }

    fun saveSqm(enabled: Boolean, iface: String, downMbps: Int, upMbps: Int, mode: QueueMode) {
        val s = _activeSession.value ?: return
        val cfg = _sqmConfig.value ?: SqQueueConfig("wan_sqm", false, iface, 0, 0, mode.qdisc, mode.script, mode.title, true)
        viewModelScope.launch {
            _sqmError.value = null
            rpc.saveSqmConfig(s, cfg, enabled, iface, downMbps * 1000, upMbps * 1000, mode)
                .onSuccess {
                    recordAudit("Smart Queue", "${if (enabled) "Enabled" else "Disabled"} ${mode.title} ($downMbps/$upMbps Mbps on $iface)")
                    emitToast("Smart Queue applied")
                    refreshSqm()
                }.onFailure { err ->
                    _sqmError.value = err.localizedMessage
                    emitToast("Failed to save Smart Queue")
                }
        }
    }

    fun runConnectivityCheck() {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            rpc.runRealPing(s, "1.1.1.1").onSuccess { (lines, src) ->
                val avg = lines.map { it.rttMs }.average()
                val cur = _uptimeStats.value
                val total = cur.checksCount + 1
                val avail = (((total - cur.outageCount) * 100f) / total)
                _uptimeStats.value = cur.copy(checksCount = total, availabilityPercent = avail, lastCheckMessage = String.format(Locale.US, "Online • Avg %.1f ms (%s)", avg, src))
                emitToast("Internet reachable (${String.format(Locale.US, "%.1f", avg)} ms)")
            }.onFailure {
                val cur = _uptimeStats.value
                val total = cur.checksCount + 1; val out = cur.outageCount + 1
                _uptimeStats.value = cur.copy(checksCount = total, outageCount = out, totalDowntimeSec = cur.totalDowntimeSec + 30L, availabilityPercent = ((total - out) * 100f) / total, lastCheckMessage = "Unreachable")
                emitToast("Connectivity check failed")
            }
        }
    }

    fun runSpeedTest(serverLabel: String, serverUrl: String) {
        if (_speedTesting.value) return
        viewModelScope.launch {
            _speedTesting.value = true
            ext.runRealSpeedTest(serverUrl, serverLabel).onSuccess { rec ->
                val updated = listOf(rec) + _speedTests.value.take(49)
                _speedTests.value = updated; store.saveSpeedTests(updated)
                emitToast(String.format(Locale.US, "↓ %.1f / ↑ %.1f Mbps (%.0f ms)", rec.downloadMbps, rec.uploadMbps, rec.latencyMs))
            }.onFailure { emitToast(it.localizedMessage ?: "Speed test failed") }
            _speedTesting.value = false
        }
    }

    fun clearSpeedTests() { _speedTests.value = emptyList(); store.saveSpeedTests(emptyList()); emitToast("Speed test history cleared") }

    fun refreshVpn() {
        val s = _activeSession.value ?: return
        viewModelScope.launch { _vpnLoading.value = true; _vpnState.value = ext.fetchVpnState(s); _vpnLoading.value = false }
    }

    // Doctor / Updates / LEDs / Logs / Diagnostics / System
    fun runDoctor() {
        val s = _activeSession.value ?: return
        if (_doctorRunning.value) return
        viewModelScope.launch {
            _doctorRunning.value = true
            val checks = mutableListOf<DoctorCheckResult>()
            val pingOk = rpc.runRealPing(s, "1.1.1.1").isSuccess
            checks.add(DoctorCheckResult("Internet Reachability", if (pingOk) "PASS" else "FAIL", if (pingOk) "Upstream DNS responded cleanly." else "Unable to reach 1.1.1.1."))
            val snap = _snapshot.value
            val ramPct = snap?.ramUsedPercent ?: 0
            checks.add(DoctorCheckResult("Memory Usage", if (ramPct < 85) "PASS" else "WARN", if (snap != null) "$ramPct% used (${snap.ramUsedMb}/${snap.ramTotalMb} MB)" else "Pending status poll"))
            val upRadios = snap?.radios?.count { it.up } ?: 0
            val totRadios = snap?.radios?.size ?: 0
            checks.add(DoctorCheckResult("Wi-Fi Radios", if (totRadios == 0 || upRadios > 0) "PASS" else "WARN", "$upRadios of $totRadios radios broadcasting"))
            val errLogs = _systemLogs.value.count { it.severity == "ERROR" }
            checks.add(DoctorCheckResult("System Logs", if (errLogs == 0) "PASS" else "WARN", "$errLogs error entries in recent log buffer"))
            _doctorResults.value = checks
            _doctorRunning.value = false
        }
    }

    fun refreshUpdates() {
        val s = _activeSession.value ?: return
        viewModelScope.launch { _updatesLoading.value = true; _updatesState.value = ext.fetchUpdatesState(s, _snapshot.value); _updatesLoading.value = false }
    }

    fun refreshPackageFeeds() {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            _updatesLoading.value = true
            val ok = ext.refreshPackageFeeds(s)
            emitToast(if (ok) "Package feeds refreshed" else "Feed refresh unavailable")
            _updatesState.value = ext.fetchUpdatesState(s, _snapshot.value)
            _updatesLoading.value = false
        }
    }

    fun refreshLeds() {
        val s = _activeSession.value ?: return
        viewModelScope.launch { _ledState.value = ext.fetchLedState(s) }
    }

    fun saveLedRule(rule: LedRuleItem, isNew: Boolean) {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            val ok = ext.saveLedRule(s, rule, isNew)
            if (ok) { recordAudit("LED Config", "Saved LED rule ${rule.name}"); emitToast("LED rule saved"); refreshLeds() }
            else emitToast("Router declined LED rule")
        }
    }

    fun deleteLedRule(section: String) {
        val s = _activeSession.value ?: return
        viewModelScope.launch { if (ext.deleteLedRule(s, section)) { emitToast("LED rule removed"); refreshLeds() } }
    }

    fun setAllLeds(on: Boolean) {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            var count = 0
            _ledState.value.rules.forEach { r -> if (ext.saveLedRule(s, r.copy(defaultOn = on, trigger = if (on) "default-on" else "none"), false)) count++ }
            emitToast(if (count > 0) "Turned all LEDs ${if (on) "ON" else "OFF"}" else "No LED rules to toggle")
            refreshLeds()
        }
    }

    fun refreshSystemSettings() {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            _systemSettingsError.value = null
            rpc.fetchSystemSettings(s).onSuccess { _systemSettings.value = it }.onFailure { _systemSettingsError.value = it.localizedMessage }
        }
    }

    fun saveSystemSettings(hostname: String, desc: String, tz: String) {
        val s = _activeSession.value ?: return
        val cur = _systemSettings.value ?: return
        viewModelScope.launch {
            val ok = rpc.saveSystemSettings(s, cur.section, hostname, desc, tz)
            emitToast(if (ok) "System settings saved" else "Router declined system update")
            if (ok) { recordAudit("System", "Updated hostname to $hostname"); refreshSystemSettings(); pollOnce(s) }
        }
    }

    fun changePassword(newPw: String) {
        val s = _activeSession.value ?: return
        if (newPw.length < 4) { emitToast("Password must be at least 4 characters"); return }
        viewModelScope.launch { emitToast(if (rpc.changeRootPassword(s, newPw)) "Router password updated" else "Router declined password change") }
    }

    fun rebootRouter() {
        val s = _activeSession.value ?: return
        viewModelScope.launch { if (rpc.rebootGateway(s)) { emitToast("Reboot command sent"); logout() } else emitToast("Router declined reboot") }
    }

    fun removeSavedProfile(p: GatewayProfile) { _savedProfiles.value = store.removeProfile(p); emitToast("Removed ${p.displayTitle}") }
    fun updateSavedProfileLabel(p: GatewayProfile, lbl: String) { _savedProfiles.value = store.upsertProfile(p.copy(label = lbl.trim())); emitToast("Label updated") }

    fun refreshLogs() {
        val s = _activeSession.value ?: return
        viewModelScope.launch {
            _logsLoading.value = true; _logsError.value = null
            val sys = rpc.fetchSystemLogs(s); val kern = rpc.fetchKernelLogs(s)
            sys.onSuccess { _systemLogs.value = it }
            kern.onSuccess { _kernelLogs.value = it }
            if (sys.isFailure && kern.isFailure) _logsError.value = sys.exceptionOrNull()?.localizedMessage ?: "Logs unavailable"
            _logsLoading.value = false
        }
    }

    fun setDiagMode(mode: String) { _diagMode.value = mode; _pingResults.value = emptyList(); _diagOutput.value = emptyList(); _diagError.value = null; _pingSource.value = "" }

    fun runDiagnostic(target: String) {
        val s = _activeSession.value ?: return
        if (_diagRunning.value) return
        val clean = target.trim()
        if (clean.isEmpty()) { _diagError.value = "Enter a host or IP address."; return }
        viewModelScope.launch {
            _diagRunning.value = true; _diagError.value = null; _pingResults.value = emptyList(); _diagOutput.value = emptyList(); _pingSource.value = ""
            when (_diagMode.value) {
                "PING" -> rpc.runRealPing(s, clean).onSuccess { (lines, src) -> _pingResults.value = lines; _pingSource.value = src }.onFailure { _diagError.value = it.localizedMessage ?: "Ping failed" }
                "TRACE" -> rpc.runTraceroute(s, clean).onSuccess { _diagOutput.value = it }.onFailure { _diagError.value = it.localizedMessage ?: "Traceroute unavailable" }
                else -> rpc.runDnsLookup(s, clean).onSuccess { _diagOutput.value = it }.onFailure { _diagError.value = it.localizedMessage ?: "DNS lookup unavailable" }
            }
            _diagRunning.value = false
        }
    }

    fun emitToast(message: String) { _toastEvents.tryEmit(message) }

    class Factory(private val prefs: SharedPreferences?) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = RouterConsoleViewModel(prefs) as T
    }
}
