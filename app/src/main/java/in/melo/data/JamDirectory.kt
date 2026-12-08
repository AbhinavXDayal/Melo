package `in`.melo.data

import android.content.Context
import android.provider.Settings
import `in`.melo.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed interface UsernameResult {
    data class Registered(val username: String) : UsernameResult
    data object Taken : UsernameResult
    data object Invalid : UsernameResult
}

data class JamUserResult(
    val username: String,
    val online: Boolean = false,
)

class JamDirectory(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val http = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val mutableUsername = MutableStateFlow(prefs.getString(KEY_USERNAME, null)?.takeIf(String::isNotBlank))
    val username: StateFlow<String?> = mutableUsername.asStateFlow()

    private val deviceId: String by lazy {
        runCatching {
            Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().ifBlank { "melo-device" }
    }

    private fun apiBaseUrl(): String? {
        val endpoint = BuildConfig.MELO_STATS_ENDPOINT.trim()
        if (endpoint.isEmpty()) return null
        return endpoint.removeSuffix("/api/presence").removeSuffix("/")
    }

    fun normalize(raw: String): String =
        raw.trim().removePrefix("@").lowercase(Locale.ROOT)

    fun isValid(raw: String): Boolean = USERNAME_REGEX.matches(normalize(raw))

    suspend fun registerUsername(raw: String): UsernameResult = withContext(Dispatchers.IO) {
        val clean = normalize(raw)
        if (!USERNAME_REGEX.matches(clean)) return@withContext UsernameResult.Invalid

        val base = apiBaseUrl()
        if (base != null) {
            val body = JSONObject()
                .put("username", clean)
                .put("deviceId", deviceId)
                .toString()
                .toRequestBody(JSON_MEDIA)
            val request = Request.Builder()
                .url("$base/api/username/register")
                .post(body)
                .build()
            val code = runCatching {
                http.newCall(request).execute().use { it.code }
            }.getOrNull()
            if (code == 409) return@withContext UsernameResult.Taken
        }

        saveLocalUsername(clean)
        UsernameResult.Registered(clean)
    }

    suspend fun searchUsernames(rawQuery: String): List<JamUserResult> = withContext(Dispatchers.IO) {
        val q = normalize(rawQuery)
        if (q.isEmpty()) return@withContext emptyList()

        val remote = mutableListOf<JamUserResult>()
        val base = apiBaseUrl()
        if (base != null) {
            val encoded = URLEncoder.encode(q, "UTF-8")
            val request = Request.Builder()
                .url("$base/api/username/search?q=$encoded")
                .get()
                .build()
            runCatching {
                http.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val json = JSONObject(response.body.string())
                        val arr = json.optJSONArray("users") ?: JSONArray()
                        for (i in 0 until arr.length()) {
                            val item = arr.optJSONObject(i) ?: continue
                            val name = item.optString("username").takeIf(String::isNotBlank) ?: continue
                            remote += JamUserResult(name, item.optBoolean("online", false))
                        }
                    }
                }
            }
        }

        val current = mutableUsername.value
        val known = knownUsernames().filter { it.contains(q) && it != current }
            .map { JamUserResult(it, online = false) }
        (remote + known)
            .filter { it.username != current }
            .distinctBy { it.username }
            .take(15)
    }

    suspend fun sendInvite(toUsername: String, jamCode: String): Boolean = withContext(Dispatchers.IO) {
        val target = normalize(toUsername)
        val from = mutableUsername.value ?: return@withContext false
        if (target.isEmpty()) return@withContext false

        rememberKnownUsername(target)
        val base = apiBaseUrl() ?: return@withContext false
        val body = JSONObject()
            .put("fromUsername", from)
            .put("toUsername", target)
            .put("jamCode", jamCode)
            .toString()
            .toRequestBody(JSON_MEDIA)
        val request = Request.Builder()
            .url("$base/api/jam/invite")
            .post(body)
            .build()
        runCatching {
            http.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    private fun saveLocalUsername(clean: String) {
        prefs.edit().putString(KEY_USERNAME, clean).apply()
        mutableUsername.value = clean
        rememberKnownUsername(clean)
    }

    private fun knownUsernames(): Set<String> =
        prefs.getStringSet(KEY_KNOWN_USERNAMES, emptySet()).orEmpty()

    private fun rememberKnownUsername(clean: String) {
        val updated = knownUsernames().toMutableSet().apply { add(clean) }
        prefs.edit().putStringSet(KEY_KNOWN_USERNAMES, updated).apply()
    }

    private companion object {
        const val PREFS_NAME = "melo_jam"
        const val KEY_USERNAME = "username"
        const val KEY_KNOWN_USERNAMES = "known_usernames"
        val USERNAME_REGEX = Regex("^[a-z0-9_]{3,20}$")
        val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }
}
