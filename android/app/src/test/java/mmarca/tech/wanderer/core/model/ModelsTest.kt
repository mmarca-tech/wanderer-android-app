package mmarca.tech.wanderer.core.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class ModelsTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    @Test
    fun actorParsesActivityPubFollowUrlsAndCounts() {
        val actor = json.decodeFromString<ActorDto>(
            """
            {
              "id": "actor-1",
              "preferred_username": "ramonsta",
              "follower_count": 11,
              "following_count": 4,
              "followers": "https://wadezimmer.de/api/v1/activitypub/user/ramonsta/followers",
              "following": "https://wadezimmer.de/api/v1/activitypub/user/ramonsta/following"
            }
            """.trimIndent(),
        )

        assertEquals("https://wadezimmer.de/api/v1/activitypub/user/ramonsta/followers", actor.followers)
        assertEquals("https://wadezimmer.de/api/v1/activitypub/user/ramonsta/following", actor.following)
        assertEquals(11, actor.followerCount)
        assertEquals(4, actor.followingCount)
    }
}
