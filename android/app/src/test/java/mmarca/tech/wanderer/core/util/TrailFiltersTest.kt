package mmarca.tech.wanderer.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrailFiltersTest {
    @Test
    fun buildsVisibilityAndOwnershipClauses() {
        val filter = TrailFilter(
            author = "actor-1",
            liked = true,
            completed = true,
            showPublic = true,
            showPrivate = true,
            showShared = true,
        )

        val result = filter.toMeiliFilter(currentActor = "actor-1")

        assertTrue(result.contains("author = actor-1"))
        assertTrue(result.contains("likes = actor-1"))
        assertTrue(result.contains("completed = true"))
        assertTrue(result.contains("public = TRUE"))
        assertTrue(result.contains("shares = actor-1"))
    }

    @Test
    fun omitsActorScopedFiltersWhenSignedOut() {
        val result = TrailFilter(liked = true, showPublic = false, showPrivate = true, showShared = true)
            .toMeiliFilter(currentActor = null)

        assertFalse(result.contains("likes ="))
        assertFalse(result.contains("shares ="))
        assertFalse(result.contains("author ="))
    }

    @Test
    fun convertsDateFiltersAndGeoRadius() {
        val result = TrailFilter(
            startDate = "2024-01-01",
            endDate = "2024-01-02",
            nearLat = 59.437,
            nearLon = 24.7536,
            nearRadius = 5000,
            showPublic = false,
        ).toMeiliFilter(currentActor = null)

        assertTrue(result.contains("date >= 1704067200"))
        assertTrue(result.contains("date <= 1704153600"))
        assertTrue(result.contains("_geoRadius(59.437, 24.7536, 5000)"))
    }

    @Test
    fun supportsRangeCategoriesAndTags() {
        val result = TrailFilter(
            categories = listOf("hike", "bike"),
            tags = listOf("forest", "ridge"),
            distanceMax = 12000,
            distanceLimit = 50000,
            elevationGainMax = 900,
            elevationGainLimit = 2000,
            showPublic = false,
        ).toMeiliFilter(currentActor = null, includeGeo = false)

        assertTrue(result.contains("distance <= 12000"))
        assertTrue(result.contains("elevation_gain <= 900"))
        assertTrue(result.contains("category IN ['hike','bike']"))
        assertTrue(result.contains("(tags = 'forest' OR tags = 'ridge')"))
        assertEquals(false, result.contains("_geoRadius"))
    }
}
