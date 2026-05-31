package mmarca.tech.wanderer.core.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class FormattersTest {
    @Test
    fun formatsMetricDistanceElevationAndDuration() {
        Locale.setDefault(Locale.US)

        assertEquals("12.3 km", formatDistance(12345.0, "metric"))
        assertEquals("456 m", formatElevation(456.2, "metric"))
        assertEquals("1:01", formatDuration(3661.0))
    }

    @Test
    fun formatsImperialDistanceAndElevation() {
        Locale.setDefault(Locale.US)

        assertEquals("1.0 mi", formatDistance(1609.344, "imperial"))
        assertEquals("328 ft", formatElevation(100.0, "imperial"))
    }

    @Test
    fun buildsFileUrlOnlyWhenRecordAndFileExist() {
        assertEquals(
            "https://example.test/api/v1/files/trails/abc/route.gpx",
            fileUrl("https://example.test/", "trails", "abc", "route.gpx"),
        )
        assertEquals(null, fileUrl("https://example.test", "trails", "", "route.gpx"))
    }
}
