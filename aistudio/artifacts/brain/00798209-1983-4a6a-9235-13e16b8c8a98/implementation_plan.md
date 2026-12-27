# BoseTech Router Console

A proprietary, closed-source–style router management and network console delivering all 27 requested views inside a fast, cohesive **BoseTech** interface with real on-device persistence, live telemetry graphs, adaptive tablet/phone navigation, and one-tap configuration rollback.

## User Review & Critical Decisions

> [!IMPORTANT]
> Your four confirmed choices from planning are locked in below and will guide the entire build. Please review the branding asset handling note before approving.

- **Confirmed — Local Persistence Engine**: Interactive local gateway state with real on-device SQLite persistence via Room so device rules, Wi-Fi schedules, VLAN segments, VPN profiles, LED policies, and audit snapshots survive app restarts.
- **Confirmed — Entry Flow**: Starts on the **Sign In** screen (`admin` pre-filled, password visibility toggle, and instant sign-in access) with Logout returning cleanly to Sign In.
- **Confirmed — Mobile Navigation**: Dual navigation on phones — **4 quick-access bottom tabs** (*Overview*, *Devices*, *Wi-Fi*, *System*) paired with a **full slide-out navigation drawer** exposing every section and view. On tablets/wide screens, the drawer upgrades to a persistent **left sidebar**.
- **Confirmed — Theme Toggle**: Launches in the signature **Deep Navy dark theme** (`#0A192F`) with a live top-bar **Theme toggle** switching smoothly to a crisp **Ice Light** console theme.
- **Closed-Source Branding Asset Note**: Because the attached company banner graphic contains third-party names inside the artwork, it will **not** be embedded anywhere in visible UI. Instead, we will use your clean geometric hexagon **BoseTech** emblem (`icon_d45c5396`) for the launcher icon and in-app brand lockups alongside pure BoseTech-branded typography (`"Made by BoseTech"`). Every visible label, dialog, tooltip, badge, and error state will remain 100% proprietary BoseTech with zero third-party mentions.

---

## 1. Overview & Core Concept

- **What It Does**: A complete local network operations console for monitoring and managing a **BoseTech Gateway** and its adopted **BoseTech Nodes** mesh fleet — spanning onboarding, live traffic curves, interactive network topology, client device inspection and parental controls, multi-band Wi-Fi/IoT/Guest management, channel scanning, WAN/LAN/DNS/VLAN segmentation, Smart Queue QoS, speed & uptime telemetry, private VPN setup, firewall Access Map, automated Network Doctor diagnostics, configuration change history with one-tap Undo, OS fleet updates, and indicator LED control.
- **Target Audience**: Home power users, prosumers, and small-office administrators managing a multi-node BoseTech network directly from a phone or tablet.
- **Key Value**: Enterprise-grade gateway visibility and safe, reversible configuration wrapped in an ultra-clean proprietary console where every toggle, filter, chart, search dialog, and rollback button works end-to-end.

---

## 2. User Experience & Visual Design

### Visual Identity & Theme
- **Aesthetic Direction**: Precision network-ops command deck — high-contrast navy surfaces, razor-thin slate hairline dividers, glowing electric cyan focal accents, tabular monospace telemetry readouts, and crisp semantic status pills.
- **Dark Palette (Default — Deep Navy)**:
  - Canvas / Window Background: `#0A192F`
  - Left Sidebar & Top Bar: `#071222`
  - Cards, Panels & Modal Surfaces: `#0F233F`
  - Inputs, Pill Buttons & Inactive Tabs: `#17345C`
  - Subtle Borders / Dividers: `#1E3A5F`
  - Primary Accent (Active borders, wordmark, CTAs, toggles, curves): Electric Cyan `#32D6EC`
  - Primary Text: Ice White `#E6F4F8` · Secondary Text: Muted Steel `#7F9BB2`
- **Light Palette (Ice Light Toggle)**:
  - Crisp frost canvas (`#EFF5FA`), cool white elevated cards (`#FFFFFF`), ice-tinted top bar and sidebar (`#E4EEF6`), muted blue-gray dividers (`#C6D8E8`), deep ocean cyan primary accent (`#008AA1`) for WCAG-safe contrast, and dark navy primary ink (`#091B30`).
- **Semantic Status Pills** (consistent across both themes):
  - Online / Healthy / Active / Wired: Soft Emerald `#2ECC71`
  - Warning / Out-of-Sync / Limited / Parental / 2.4 GHz: Warm Amber `#F5A623`
  - Blocked / Offline / Critical / Remove: Soft Coral `#FF5C5C`
  - Primary Link / 5 GHz / Active Focus: Electric Cyan `#32D6EC`
- **Typography & Hierarchy**:
  - Locally bundled **Inter** for clean geometric UI chrome, headings, and card titles.
  - Locally bundled **JetBrains Mono** for IP addresses, MAC identifiers, speeds (Mbps), dBm signal levels, port labels, latency, blink intervals, and audit timestamps.
  - Uppercase `BOSETECH` wordmark (`18sp`, wide tracking `0.08em`, Electric Cyan) paired with the geometric hexagon emblem.
- **Component Styling & Accessibility**:
  - Cards use `12dp` corner radius with `1dp` hairline borders; buttons/inputs use `8dp`; badges/filter chips use full pill radii.
  - Strict `48dp × 48dp` minimum touch targets on every interactive control, meaningful content descriptions on all icons/images, edge-to-edge system bar insets, and responsive `BoxWithConstraints` layouts switching gracefully between compact phones and wide tablets.
- **Interactive Feedback & Motion**:
  - Smooth spring transitions for drawer/sheet reveals and sub-tab switching, live animated download/upload bezier area graph (`1s` tick loop), animated channel congestion bars, pulsing green `Online` indicator dot, ripple feedback on all interactive tiles, interactive search overlay (quick jump to any of the 27 views, devices, or settings), notification popover with badge count, and non-intrusive toast/snackbar confirmations after every saved change or Undo rollback.

### Key User Flows (Complete 27-View Console Map)
- **A. Onboarding & Entry**
  1. **Sign In**: Split-screen card layout (stacked on mobile) with the BOSETECH emblem, `"Your network, simplified."`, 4 highlight cards (existing admin account, local on-device operation, unified node control, rollback safety), Username (`admin`), Password with eye toggle, and cyan **Sign in** button.
  2. **Setup Wizard**: 4-step horizontal stepper (*1. Gateway & Password → 2. Internet → 3. Wi-Fi → 4. Summary*) with Hostname, Time zone, Country/Region, Admin Password confirmation, WAN mode, primary SSID setup, and summary apply.
- **B. Home & Visibility**
  3. **Overview Dashboard**: Status card grid covering Internet (WAN IP/gateway/uptime), Wi-Fi (2.4/5/6 GHz bands & SSIDs), Devices (online breakdown), Live Speed curve + latest readout, Security Shield (sessions/blocked/paused/parental/limited), Health (findings/critical/Network Doctor), System (temp, uptime, CPU/RAM/Storage/Cache bars), Physical Ports strip (`WAN`, `LAN1`–`LAN4`), plus quick-switch gateway shortcuts inspired by the mobile console layout.
  4. **Topology Map**: Interactive hub-and-spoke diagram (`Internet → Gateway → 5 GHz / 2.4 GHz / Wired / Nodes`) with tappable nodes, **This Gateway** specification card, and searchable attached-devices table.
  5. **Devices Manager**: Filter tabs (*All, Online, Offline, Static IP, Parental, Limited, Blocked*), AP/Node pills, band pills (*Wired, 2.4 GHz, 5 GHz, 6 GHz*), **+ Add static device** modal, CSV/JSON export, signal indicators, IP reservation badge, Internet Block toggle, and Kick action.
  6. **Device Inspector Drawer**: Slide-over modal/panel with online badge, node, IP, band, signal dBm, radio interface, DHCP/Static status, parental schedule, editable Friendly Name, Static IP assignment, and Bandwidth Limit (Download/Upload Mbps) toggle.
- **C. Wi-Fi & Mesh Suite**
  7. **Main Wi-Fi**: Sub-tab hub (*Main Wi-Fi, Schedule, Guest Wi-Fi, IoT Wi-Fi, Channel Scanner, Operation Mode, Extend Wi-Fi, Mesh Wi-Fi*), band switcher (*2.4 / 5 / 6 GHz / All*), **+ Add SSID** dialog, DHCP range readout, Radio On toggle, Hide SSID toggle, and rendered QR sharing card.
  8. **Wi-Fi Schedule**: Quiet-hours rules with overnight weekday/weekend support, active status badges, **+ Add schedule**, Edit/Remove actions, and synced-node badges.
  9. **Guest Wi-Fi**: Isolated 2.4 GHz & 5 GHz visitor cards with WPA2/WPA3 selector, real-time password strength bar, and Client Isolation toggle.
  10. **IoT Wi-Fi**: Isolated 2.4 GHz smart-home card (with optional 5 GHz toggle) and IoT-to-IoT / Admin isolation switch.
  11. **Channel Scanner**: Animated congestion bars (2.4 / 5 / 6 GHz), **Rescan** button, one-tap **Use clearest channel** action, and nearby networks table (SSID, channel, signal dBm, identifier).
  12. **Mesh Wi-Fi**: Gateway + Nodes count, Backhaul status, Seamless Roaming toggle, Band Steering toggle, and Roaming Threshold selector (`-80 / -75 / -70 dBm`).
  13. **Operation Mode**: 3 selectable cards (*Gateway / Router, Wired Access Point, Wireless Bridge*) with IP address and subnet mask fields.
  14. **Nodes (Fleet Manager)**: Discovery section showing ready-to-add nodes with **Add** buttons, plus fleet table with Node IP, Mode, Status (*Online / In Sync*), Link type, and Manage/Remove actions.
- **D. Internet, LAN & Segmentation**
  15. **Internet (WAN)**: Sub-tabs (*Connection & VLAN, Dual WAN, Dynamic DNS, IPv6*), live WAN status card with **Test internet** and **Reconnect** actions, Public IP lookup, connection type selector, and Upstream DNS presets.
  16. **Local Network**: Sub-tabs (*IP & DHCP, Interfaces, Active Leases, DNS & Local Names, Ports & Routes*) with Gateway Address, Subnet Mask, DHCP pool range, and server toggle.
  17. **DNS & Local Names**: Local domain suffix (`.lan`), upstream DNS preset pills, custom DNS forwarder input, encrypted port readout (`:3000`), and DNS Rebind Protection toggle.
  18. **Network Segments**: Quick templates (*Guest VLAN 10, IoT VLAN 20, Kids VLAN 30, Cameras VLAN 40, Servers VLAN 50, Custom*), **+ New Segment** dialog, VLAN Mode toggle, and interactive `LAN1`–`LAN4` port assignment strip.
- **E. Traffic, Speed & VPN**
  19. **Traffic & Smart Queue (QoS)**: Sub-tabs (*Live Monitor, Speed & Uptime, Usage History, Smart Queue*), active queue toggle, measured Download/Upload Mbps inputs, queue mode selector, and **Apply** action.
  20. **Speed & Uptime**: Availability percentage, outage count/downtime, **Check connectivity** & animated **Run speed test** actions, latest Download/Upload/Loaded Latency readout, and CSV export.
  21. **VPN**: Sub-tabs (*Built-in VPN, Mesh VPN*), *Server / Client / Routing* mode toggles, tunnel subnet & UDP port inputs, **Create VPN server** CTA, and generated QR code card.
- **F. Security, Diagnostics & System**
  22. **Parental Controls**: Searchable device picker paired with **Pause Internet** / **Block Internet**, Mon–Sun day chips, overnight Blocked Hours time pickers, **Remove all limits**, and per-device bandwidth limit toggle.
  23. **Access Map**: Read-only zone-to-zone firewall reachability matrix (*Allowed / Blocked / Partly* pills) with zone purpose selector.
  24. **Network Doctor**: Automated read-only health check list with emerald checkmarks (*Internet up, Memory healthy, Wi-Fi radios responding, No error logs*) and animated **Re-run** verification.
  25. **Change History**: Timestamped audit log created automatically by real edits across the app, complete with **View diff** modal and working one-tap **Undo** rollback restoring the prior persisted value.
  26. **Software & Updates**: BoseTech OS version info, free storage readout, auto-check interval selector, and fleet update table with interactive per-node **Update** progress actions.
  27. **LED Config**: Indicator LED rules with LED Name selector, Default State toggle, **Turn all LEDs off / on** quick actions, Trigger selector, Blink Interval (`ms`), and Device binding.
- **Bonus Companion Views (From Sidebar Shell)**
  - **Storage & Services**: Storage utilization breakdown, RAM cache status, and local service toggles (DNS Filter, DHCP Service, Telemetry Collector, Remote Tunnel).
  - **Diagnostics & Ping Tool**: Interactive Ping / Traceroute diagnostic runner displaying clean synthetic RTT latency samples, packet loss summary, and live log viewer.
  - **Global Search & Notification Center**: Accessible directly from the top bar to jump instantly to any of the 27 views or inspect recent system alerts.

---

## 3. Key Product Decisions & Trade-Offs

- **Unified Room Persistence + Rollback Engine**
  - *Chosen Approach*: Store all mutable router entities (devices, Wi-Fi radios/SSIDs, schedules, nodes, VLAN segments, VPN profiles, LED rules, gateway settings, speed test history, alerts, and change log entries) in a local Room database with seeded initial state on first launch.
  - *Why*: Every single toggle, rename, static IP assignment, schedule edit, node adoption, and speed test persists cleanly across restarts and records a reversible JSON diff snapshot in **Change History**, making **Undo** genuinely functional.
  - *Alternatives Considered*: In-memory state was rejected because edits would vanish on restart; cloud Firestore was rejected because the console explicitly operates locally on-device with strict closed-source rules.
- **Pure BoseTech Proprietary Copy & Assets**
  - *Chosen Approach*: Run all visible copy through a strict BoseTech naming taxonomy (*BoseTech OS*, *BoseTech Core*, *BoseTech Nodes*, *BoseTech DNS*, *BoseTech VPN*, *BoseTech Smart Queue*, *BoseTech Shield*) and generate crisp vector/Canvas QR codes, speed curves, topology graphs, and channel bars locally.
  - *Why*: Guarantees zero visual leakage of third-party/open-source names while keeping APK size lean and UI super sharp at any DPI.
- **Adaptive Single-Shell Architecture**
  - *Chosen Approach*: One responsive console shell driven by a central `ConsoleRoute` enum/sealed hierarchy — `ModalNavigationDrawer` + 4-item `NavigationBar` on compact widths (`< 840dp`), upgrading automatically to a persistent `236dp` Midnight Navy left sidebar on expanded tablets/desktops (`>= 840dp`).
  - *Why*: Matches both the tablet/desktop console deck and the mobile screenshot experience without duplicating screens.
- **Zero-Permission Export Flow**
  - *Chosen Approach*: Use Android's Storage Access Framework (`CreateDocument`) or share intent when exporting CSV/JSON device lists or speed test logs so no broad storage permissions are ever requested.
  - *Why*: Fully Play-policy compliant and works seamlessly on every supported OS version.

---

## 4. Technical Architecture & Data Strategy

### Architecture & Component Diagram

```
┌────────────────────────────────────────────────────────────────────────┐
│                          BoseTech UI Layer                             │
│  ┌──────────────────────────────────────────────────────────────────┐  │
│  │  Adaptive Shell: TopBar + Search + Alerts + Theme + Logout       │  │
│  │  Compact (<840dp): Slide-Out Drawer + 4 Bottom Tabs              │  │
│  │  Expanded (≥840dp): Persistent Left Sidebar (#071222)            │  │
│  └──────────────────────────┬───────────────────────────────────────┘  │
│                             ▼                                          │
│  ┌──────────────────────────────────────────────────────────────────┐  │
│  │  27 Console Views + Tools (Grouped into 6 Feature Modules)       │  │
│  │  • Entry & Wizard   • Home & Topology   • Devices & Inspector    │  │
│  │  • Wi-Fi & Mesh     • WAN/LAN/VLAN/DNS  • QoS, Speed & VPN       │  │
│  │  • Security, Parental, Access Map, Doctor, History, OS & LED     │  │
│  └──────────────────────────┬───────────────────────────────────────┘  │
└─────────────────────────────┼──────────────────────────────────────────┘
                              │ StateFlow (collectAsStateWithLifecycle)
                              ▼
┌────────────────────────────────────────────────────────────────────────┐
│                        State & ViewModel Layer                         │
│  • RouterConsoleViewModel: orchestrates navigation, auth session,      │
│    live 1s telemetry ticker, search filter, speed test & ping runners, │
│    theme toggle, toast events, and rollback execution                  │
└─────────────────────────────┬──────────────────────────────────────────┘
                              │ Repository API (suspend + Flow<T>)
                              ▼
┌────────────────────────────────────────────────────────────────────────┐
│                        Local Persistence Layer                         │
│  • BoseTechRepository (single source of truth + audit diff logger)     │
│  • BoseTechDatabase (Room + KSP):                                      │
│     - Devices · Nodes · WifiNetworks · WifiSchedules · VlanSegments    │
│     - LedRules · SpeedTests · Alerts · ChangeHistory · GatewayConfig   │
└────────────────────────────────────────────────────────────────────────┘
```

### Data Model & State
- **GatewayConfig** (singleton record): hostname, timezone, region, admin password hash, dark/light theme preference, operation mode, WAN IP/mode/DNS, LAN IP/mask/DHCP range, DNS suffix/port/rebind flag, Smart Queue enabled/down/up/mode, Mesh roaming/band steering/threshold, VPN mode/subnet/port/server state, OS version & auto-check interval.
- **ManagedDevice**: id, friendly name, MAC, IP, node name, connection band (`WIRED`, `GHZ_2_4`, `GHZ_5`, `GHZ_6`), signal dBm, online status, static reservation flag, blocked/paused flags, parental enabled/days/from/to, bandwidth limit enabled/down/up Mbps.
- **MeshNode**: id, name, IP, mode, status (*Online/In Sync* or *Ready to Add*), link type, current/latest OS version, client count.
- **WifiNetwork & WifiSchedule**: band (`2.4`, `5`, `6`), category (`MAIN`, `GUEST`, `IOT`), SSID, security mode, password, channel/width, radio enabled, hidden, client isolation; schedules with overnight time windows and weekday flags.
- **VlanSegment**: VLAN ID (`10`–`50` or custom), name, subnet, isolation policy, assigned LAN ports.
- **SpeedTestRecord, AlertItem, LedRule, ChangeHistoryEntry**: complete telemetry, notifications, indicator hardware rules, and timestamped audit records carrying `previousPayload` + `newPayload` for true one-tap Undo rollback.

### Interactive Component & State Mapping
- **Sign In → Console**: Validates non-empty username/password (pre-filled `admin` / demo password for immediate access); transitions to **Overview** and persists session state for Logout reset.
- **Device Inspector / Parental Controls / Devices Table**: Every toggle (Block, Pause, Static IP, Bandwidth Limit, Kick, Friendly Name edit, Schedule save) updates Room, refreshes all counters/badges across Overview/Topology/Security instantaneously, and logs an undoable entry in **Change History**.
- **Wi-Fi / Channel Scanner / Mesh / Nodes**: Band switcher dynamically binds the active SSID card; **Use clearest channel** commits the optimal channel to the 2.4/5/6 GHz radio; **Add Node** promotes discovered nodes into the active fleet and updates Overview/Topology node counts.
- **WAN / LAN / DNS / VLAN Segments**: Inline validation for IPv4/subnet/port inputs; **LAN1–LAN4** port chips cycle assigned VLAN segments; **Test internet** & **Reconnect** drive animated status states and update WAN uptime/readout.
- **Speed Test / Smart Queue / Ping Tool**: Coroutine-driven live progress curves record new `SpeedTestRecord` rows into Room, auto-updating Overview's latest readout and Uptime metrics.
- **Change History Undo**: Pressing **Undo** restores the exact prior persisted configuration record, marks the entry rolled back, and triggers a confirmation snackbar.
- **Brand & Packaging Integrity**: Update `applicationId` to `com.bosetech.router` (keeping `namespace` stable for resource bindings), update `app_name` and root project name to `BoseTech`, install bundled `Inter` + `JetBrains Mono` fonts, and configure the custom adaptive launcher icon from `icon_d45c5396.png` across all mipmap densities (deleting default `.webp` icons).
