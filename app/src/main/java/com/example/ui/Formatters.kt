package com.example.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 100 -> String.format(Locale.US, "%.0f GB", gb)
            gb >= 1 -> String.format(Locale.US, "%.1f GB", gb)
            mb >= 1 -> String.format(Locale.US, "%.0f MB", mb)
            kb >= 1 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    fun formatBandwidth(kbps: Float): String {
        return when {
            kbps >= 1024f -> String.format(Locale.US, "%.1f Mb/s", kbps / 1024f)
            kbps >= 1f -> String.format(Locale.US, "%.0f Kb/s", kbps)
            else -> "0 Kb/s"
        }
    }

    fun formatDuration(millis: Long): String {
        val totalSec = (millis / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        return when {
            hours > 0 -> "${hours}s ${minutes}dk"
            minutes > 0 -> "${minutes}dk ${seconds}sn"
            else -> "${seconds}sn"
        }
    }

    fun formatUptime(millis: Long): String {
        val totalMin = (millis / 60_000L).coerceAtLeast(0L)
        val days = totalMin / (60L * 24L)
        val hours = (totalMin % (60L * 24L)) / 60L
        val mins = totalMin % 60L
        return when {
            days > 0 -> "${days}g ${hours}s ${mins}dk"
            hours > 0 -> "${hours}s ${mins}dk"
            else -> "${mins}dk"
        }
    }

    fun formatDateShort(epochMillis: Long): String {
        if (epochMillis <= 0L) return "—"
        return SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("tr-TR")).format(Date(epochMillis))
    }

    fun formatClock(nowMillis: Long, is24Hour: Boolean): Triple<String, String, String> {
        val date = Date(nowMillis)
        val hourFmt = if (is24Hour) "HH" else "hh"
        val hour = SimpleDateFormat(hourFmt, Locale.getDefault()).format(date)
        val min = SimpleDateFormat("mm", Locale.getDefault()).format(date)
        val sec = SimpleDateFormat("ss", Locale.getDefault()).format(date)
        return Triple(hour, min, sec)
    }

    fun formatFullDateTr(nowMillis: Long): String {
        return SimpleDateFormat("EEEE, d MMMM yyyy", Locale.forLanguageTag("tr-TR"))
            .format(Date(nowMillis))
            .replaceFirstChar { it.uppercase(Locale.forLanguageTag("tr-TR")) }
    }

    fun formatGreeting(nowMillis: Long): String {
        val hour = SimpleDateFormat("HH", Locale.getDefault()).format(Date(nowMillis)).toIntOrNull() ?: 12
        return when (hour) {
            in 5..11 -> "Günaydın"
            in 12..17 -> "İyi günler"
            in 18..22 -> "İyi akşamlar"
            else -> "İyi geceler"
        }
    }
}
