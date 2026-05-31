package mmarca.tech.wanderer.core.network

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class WandererApiContractTest {
    private lateinit var server: MockWebServer
    private lateinit var api: WandererApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(WandererApi::class.java)
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun loginUsesAuthEndpointAndParsesUserRecord() = runTest {
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "application/json")
                .body("""{"token":"session-token","record":{"id":"u1","username":"marc","email":"m@example.test","verified":true}}""")
                .build(),
        )

        val result = api.login(
            buildJsonObject {
                put("email", "m@example.test")
                put("password", "secret")
            },
        )

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/auth/login", request.url.encodedPath)
        assertTrue(request.body?.utf8().orEmpty().contains("m@example.test"))
        assertEquals("session-token", result.token)
        assertEquals("marc", result.record?.username)
    }

    @Test
    fun trailSearchUsesIndexEndpointAndParsesHits() = runTest {
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "application/json")
                .body("""{"hits":[{"id":"t1","name":"Forest Loop"}],"page":1,"totalPages":1}""")
                .build(),
        )

        val result = api.search(
            index = "trails",
            body = WandererRepository.trailSearchBody(
                filter = mmarca.tech.wanderer.core.util.TrailFilter(query = "forest"),
                page = 1,
                perPage = 20,
                currentActor = "actor-1",
            ),
        )

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/search/trails", request.url.encodedPath)
        assertTrue(request.body?.utf8().orEmpty().contains("forest"))
        assertEquals(1, result.hits.size)
        assertEquals(1, result.totalPages)
    }
}
