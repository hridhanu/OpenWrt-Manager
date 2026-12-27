package com.example.ui.components

import java.util.Locale

fun formatRateBps(bps: Float): String {
    val v = bps.coerceAtLeast(0f)
    return when {
        v >= 1_000_000f -> String.format(Locale.US, "%.2f Mbps", v / 1_000_000f)
        v >= 1_000f -> String.format(Locale.US, "%.1f Kbps", v / 1_000f)
        else -> String.format(Locale.US, "%.0f bps", v)
    }
}

fun formatBytes(bytes: Long): String {
    val b = bytes.coerceAtLeast(0L).toDouble()
    return when {
        b >= 1_099_511_627_776.0 -> String.format(Locale.US, "%.2f TB", b / 1_099_511_627_776.0)
        b >= 1_073_741_824.0 -> String.format(Locale.US, "%.2f GB", b / 1_073_741_824.0)
        b >= 1_048_576.0 -> String.format(Locale.US, "%.1f MB", b / 1_048_576.0)
        b >= 1_024.0 -> String.format(Locale.US, "%.0f KB", b / 1_024.0)
        else -> "${bytes.coerceAtLeast(0L)} B"
    }
}

fun formatDuration(seconds: Long): String {
    if (seconds <= 0L) return "—"
    val d = seconds / 86400
    val h = (seconds % 86400) / 3600
    val m = (seconds % 3600) / 60
    return when {
        d > 0 -> "${d}d ${h}h ${m}m"
        h > 0 -> "${h}h ${m}m"
        else -> "${m}m"
    }
}

fun formatLeaseRemaining(expiryEpochSec: Long?, serverEpochSec: Long): String {
    if (expiryEpochSec == null || expiryEpochSec <= 0L) return "—"
    val rem = expiryEpochSec - serverEpochSec
    if (rem <= 0L) return "Expired"
    return formatDuration(rem)
}

fun formatLinkRateKbps(kbps: Int): String {
    if (kbps <= 0) return "—"
    return if (kbps >= 1000) String.format(Locale.US, "%.1f Mbps", kbps / 1000f) else "$kbps Kbps"
}
