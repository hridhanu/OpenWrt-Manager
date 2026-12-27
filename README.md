# OpenWrt-Manager

**BoseTech gateway management console and companion app.**

Control your home Wi-Fi directly from your phone — no browser logins, no complicated menus, and no typing addresses.

---

## Highlights

- **Overview & Live Health:** Check internet status, uptime, memory/storage usage, and real-time throughput at a glance.
- **Connected Devices:** View, search, and filter all online/offline devices, reserve static IPs, or pause, block, and wake clients in one tap.
- **Parental Controls:** Set bedtime or study-hour internet schedules and per-device bandwidth limits.
- **Wi-Fi & Mesh Management:** Manage Main, Guest, and IoT Wi-Fi networks, quiet-hours schedules, channel interference scans, and mesh roaming.
- **Smart Queue & Speed Testing:** Prioritize video calls and gaming, run speed checks, and monitor connection uptime.
- **Security & Privacy:** Integrated DNS filtering console, network access map, VPN controls with QR sharing, and in-memory-only sign-in credentials.
- **Diagnostics & Recovery:** Built-in ping, traceroute, DNS lookup (with automatic fallback), change history with rollback, and LED indicator controls.
- **One-Tap Gateway Switching:** Switch cleanly between `.1.1` (`192.168.1.1`), `.0.1` (`192.168.0.1`), and your custom service port (default `:3000`) with a built-in reload button and offline retry screen.

---

## Download & Verify

1. Go to the **Releases** page and download the latest `BoseTech.apk` (and `SHA256SUMS` if included).
2. Verify the integrity of the APK before installing:
   ```sh
   sha256sum -c SHA256SUMS
