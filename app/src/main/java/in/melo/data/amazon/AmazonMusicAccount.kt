package `in`.melo.data.amazon

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

data class AmazonMusicAccountInfo(
    val name: String,
    val marketplace: String,
)

/**
 * Holds the connected Amazon Music web session on the device.
 */
object AmazonMusicAccount {
    private const val PREFS_NAME = "amazon_music_account"
    private const val KEY_COOKIE = "cookie"
    private const val KEY_INFO = "info"

    private var app: Context? = null
    private val mutableInfo = MutableStateFlow<AmazonMusicAccountInfo?>(null)
    val info: StateFlow<AmazonMusicAccountInfo?> = mutableInfo.asStateFlow()
    @Volatile private var cookieValue: String? = null

    fun init(context: Context) {
        if (app != null) return
        app = context.applicationContext
        cookieValue = preferences?.getString(KEY_COOKIE, null)?.takeIf { it.isNotBlank() }
        mutableInfo.value = cookieValue?.let { preferences?.getString(KEY_INFO, null) }?.let(::decodeInfo)
    }

    val signedIn: Boolean get() = cookieValue != null

    internal fun currentCookie(): String? = cookieValue

    fun connect(cookie: String, displayName: String, marketplace: String): AmazonMusicAccountInfo {
        val cleanName = displayName.trim().ifBlank { "Amazon Music" }
        val cleanMarket = marketplace.trim().ifBlank { "music.amazon.com" }
        val account = AmazonMusicAccountInfo(name = cleanName, marketplace = cleanMarket)
        cookieValue = cookie
        preferences?.edit {
            putString(KEY_COOKIE, cookie)
            putString(KEY_INFO, encodeInfo(account))
        }
        mutableInfo.value = account
        return account
    }

    fun clear() {
        cookieValue = null
        mutableInfo.value = null
        preferences?.edit {
            remove(KEY_COOKIE)
            remove(KEY_INFO)
        }
    }

    private val preferences get() = app?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun encodeInfo(info: AmazonMusicAccountInfo): String = JSONObject()
        .put("name", info.name)
        .put("marketplace", info.marketplace)
        .toString()

    private fun decodeInfo(raw: String): AmazonMusicAccountInfo? = runCatching {
        val json = JSONObject(raw)
        AmazonMusicAccountInfo(
            name = json.optString("name").ifBlank { "Amazon Music" },
            marketplace = json.optString("marketplace").ifBlank { "music.amazon.com" },
        )
    }.getOrNull()
}
