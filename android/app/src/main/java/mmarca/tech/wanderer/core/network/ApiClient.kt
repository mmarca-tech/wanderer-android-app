package mmarca.tech.wanderer.core.network

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class ApiClientFactory(
    private val cookieJar: CookieJar,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        isLenient = true
        encodeDefaults = true
    }

    fun create(baseUrl: String): WandererApi {
        val normalizedBaseUrl = baseUrl.trim().trimEnd('/') + "/"
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(request)
            }
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(normalizedBaseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(WandererApi::class.java)
    }
}

class PersistentCookieJar(context: Context) : CookieJar {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("wanderer_cookies", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val existing = readCookies().toMutableMap()
        cookies.forEach { cookie ->
            existing[cookie.key()] = StoredCookie.from(cookie)
        }
        prefs.edit().putString(COOKIES_KEY, json.encodeToString(existing.values.toList())).apply()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val all = readCookies()
        val valid = all.values.filter { it.expiresAt > now }
        if (valid.size != all.size) {
            prefs.edit().putString(COOKIES_KEY, json.encodeToString(valid)).apply()
        }
        return valid
            .mapNotNull { it.toCookie() }
            .filter { it.matches(url) }
    }

    fun clear() {
        prefs.edit().remove(COOKIES_KEY).apply()
    }

    fun cookieValue(name: String): String? {
        return readCookies().values.firstOrNull { it.name == name }?.value
    }

    private fun readCookies(): Map<String, StoredCookie> {
        val raw = prefs.getString(COOKIES_KEY, null) ?: return emptyMap()
        return runCatching {
            json.decodeFromString<List<StoredCookie>>(raw).associateBy { it.key() }
        }.getOrDefault(emptyMap())
    }

    private fun Cookie.key() = "${name}|${domain}|${path}"

    private companion object {
        const val COOKIES_KEY = "cookies"
    }
}

@Serializable
private data class StoredCookie(
    val name: String,
    val value: String,
    val expiresAt: Long,
    val domain: String,
    val path: String,
    val secure: Boolean,
    val httpOnly: Boolean,
    val hostOnly: Boolean,
) {
    fun key() = "$name|$domain|$path"

    fun toCookie(): Cookie? = runCatching {
        val builder = Cookie.Builder()
            .name(name)
            .value(value)
            .expiresAt(expiresAt)
            .path(path)
        if (hostOnly) builder.hostOnlyDomain(domain) else builder.domain(domain)
        if (secure) builder.secure()
        if (httpOnly) builder.httpOnly()
        builder.build()
    }.getOrNull()

    companion object {
        fun from(cookie: Cookie) = StoredCookie(
            name = cookie.name,
            value = cookie.value,
            expiresAt = cookie.expiresAt,
            domain = cookie.domain,
            path = cookie.path,
            secure = cookie.secure,
            httpOnly = cookie.httpOnly,
            hostOnly = cookie.hostOnly,
        )
    }
}
