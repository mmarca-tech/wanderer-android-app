package mmarca.tech.wanderer.core.util

import java.util.Locale
import kotlin.math.roundToInt

fun formatDistance(meters: Double?, unit: String = "metric"): String {
    val value = meters ?: 0.0
    return if (unit == "imperial") {
        val miles = value / 1609.344
        String.format(Locale.getDefault(), "%.1f mi", miles)
    } else {
        val kilometers = value / 1000.0
        String.format(Locale.getDefault(), "%.1f km", kilometers)
    }
}

fun formatElevation(meters: Double?, unit: String = "metric"): String {
    val value = meters ?: 0.0
    return if (unit == "imperial") {
        "${(value * 3.28084).roundToInt()} ft"
    } else {
        "${value.roundToInt()} m"
    }
}

fun formatDuration(seconds: Double?): String {
    val total = (seconds ?: 0.0).roundToInt().coerceAtLeast(0)
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    return "%d:%02d".format(hours, minutes)
}

fun fileUrl(baseUrl: String, collection: String, recordId: String?, file: String?): String? {
    if (recordId.isNullOrBlank() || file.isNullOrBlank()) return null
    val base = baseUrl.trimEnd('/')
    return "$base/api/v1/files/$collection/$recordId/$file"
}

fun actorHandle(actor: mmarca.tech.wanderer.core.model.ActorDto?): String {
    if (actor == null) return "@unknown"
    return if (actor.domain.isNullOrBlank()) {
        "@${actor.preferredUsername}"
    } else {
        "@${actor.preferredUsername}@${actor.domain}"
    }
}
