package mmarca.tech.wanderer.core.util

data class TrailFilter(
    val query: String = "",
    val categories: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val difficulty: List<Int> = listOf(0, 1, 2),
    val author: String? = null,
    val showPublic: Boolean = true,
    val showPrivate: Boolean = true,
    val showShared: Boolean = true,
    val liked: Boolean = false,
    val completed: Boolean? = null,
    val nearLat: Double? = null,
    val nearLon: Double? = null,
    val nearRadius: Int = 2000,
    val distanceMin: Int = 0,
    val distanceMax: Int = 0,
    val distanceLimit: Int = 0,
    val elevationGainMin: Int = 0,
    val elevationGainMax: Int = 0,
    val elevationGainLimit: Int = 0,
    val elevationLossMin: Int = 0,
    val elevationLossMax: Int = 0,
    val elevationLossLimit: Int = 0,
    val startDate: String? = null,
    val endDate: String? = null,
    val sort: String = "created",
    val sortOrder: String = "+",
)

fun TrailFilter.toMeiliFilter(currentActor: String?, includeGeo: Boolean = true): String {
    val clauses = mutableListOf<String>()
    clauses += "distance >= $distanceMin"
    clauses += "elevation_gain >= $elevationGainMin"
    clauses += "elevation_loss >= $elevationLossMin"

    if (distanceLimit > 0 && distanceMax in 1 until distanceLimit) clauses += "distance <= $distanceMax"
    if (elevationGainLimit > 0 && elevationGainMax in 1 until elevationGainLimit) clauses += "elevation_gain <= $elevationGainMax"
    if (elevationLossLimit > 0 && elevationLossMax in 1 until elevationLossLimit) clauses += "elevation_loss <= $elevationLossMax"
    if (difficulty.isNotEmpty()) clauses += "difficulty IN [${difficulty.joinToString(",")}]"
    if (!author.isNullOrBlank()) clauses += "author = $author"
    if (liked && !currentActor.isNullOrBlank()) clauses += "likes = $currentActor"
    if (!startDate.isNullOrBlank()) clauses += "date >= ${dateToEpochSeconds(startDate)}"
    if (!endDate.isNullOrBlank()) clauses += "date <= ${dateToEpochSeconds(endDate)}"
    if (categories.isNotEmpty()) clauses += "category IN [${categories.joinToString(",") { "'$it'" }}]"
    if (tags.isNotEmpty()) clauses += tags.joinToString(" OR ") { "tags = '$it'" }.let { "($it)" }
    completed?.let { clauses += "completed = $it" }

    val visibility = mutableListOf<String>()
    if (showPublic) visibility += "public = TRUE"
    if (showPrivate && !currentActor.isNullOrBlank()) visibility += "author = $currentActor"
    if (showShared && !currentActor.isNullOrBlank()) visibility += "shares = $currentActor"
    if (visibility.isNotEmpty()) clauses += visibility.joinToString(" OR ", prefix = "(", postfix = ")")

    if (includeGeo && nearLat != null && nearLon != null) {
        clauses += "_geoRadius($nearLat, $nearLon, $nearRadius)"
    }

    return clauses.joinToString(" AND ")
}

private fun dateToEpochSeconds(date: String): Long {
    return runCatching {
        java.time.LocalDate.parse(date).atStartOfDay(java.time.ZoneOffset.UTC).toEpochSecond()
    }.getOrDefault(0)
}
