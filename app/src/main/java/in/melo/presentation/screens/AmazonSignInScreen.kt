package `in`.melo.presentation.screens

import `in`.melo.MeloModel
import `in`.melo.R
import `in`.melo.presentation.icons.MeloIcons
import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val AMAZON_MUSIC_URL = "https://music.amazon.com/"

private fun isAmazonMusicHost(host: String): Boolean =
    host == "music.amazon.com" || host.startsWith("music.amazon.")

private fun signedInAmazonCookie(host: String): String? {
    val targetHost = if (isAmazonMusicHost(host)) host else "music.amazon.com"
    val raw = CookieManager.getInstance().getCookie("https://$targetHost") ?: return null
    val hasAuthCookie = raw.split(';').any { pair ->
        val name = pair.substringBefore('=').trim()
        name.startsWith("at-") || name.startsWith("sess-at-") || name == "x-main" || name.startsWith("x-acb")
    }
    return raw.takeIf { hasAuthCookie }
}

private const val READ_AMAZON_NAME =
    "(function(){try{" +
        "var el=document.querySelector('[data-testid=\"account-name\"],music-menu-item[icon-name=\"account\"],#accountMenu');" +
        "var t=(el&&el.innerText)||'';" +
        "return t.trim().split('\\n')[0]||'';" +
        "}catch(e){return '';}})()"

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AmazonSignInScreen(model: MeloModel, navController: NavHostController) {
    val scope = rememberCoroutineScope()
    val failed = stringResource(R.string.amazon_signin_failed)
    var checking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var signedIn by remember { mutableStateOf(false) }

    fun finish(view: WebView, cookie: String, host: String) {
        if (checking) return
        checking = true
        error = null
        view.evaluateJavascript(READ_AMAZON_NAME) { rawName ->
            val cleaned = rawName?.trim('"')?.replace("\\\"", "\"")?.trim().orEmpty()
            scope.launch {
                try {
                    model.connectAmazonMusic(
                        cookie = cookie,
                        displayName = cleaned.ifBlank { "Amazon Music" },
                        marketplace = host.ifBlank { "music.amazon.com" },
                    )
                    navController.popBackStack()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    error = failed
                    checking = false
                }
            }
        }
    }

    fun leave() {
        val view = webView
        val host = view?.url?.let { Uri.parse(it).host }.orEmpty()
        val cookie = signedInAmazonCookie(host)
        if (view == null || cookie == null || checking) {
            navController.popBackStack()
            return
        }
        finish(view, cookie, host)
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(700)
            val view = webView ?: continue
            val host = view.url?.let { Uri.parse(it).host }.orEmpty()
            val cookie = signedInAmazonCookie(host)
            signedIn = cookie != null
            if (cookie != null && !checking && error == null && isAmazonMusicHost(host)) {
                finish(view, cookie, host)
            }
        }
    }

    BackHandler {
        val view = webView
        val host = view?.url?.let { Uri.parse(it).host }.orEmpty()
        when {
            checking -> Unit
            signedInAmazonCookie(host) != null -> leave()
            view != null && view.canGoBack() -> view.goBack()
            else -> navController.popBackStack()
        }
    }

    val stable by model.ui.stablePlayerState.collectAsStateWithLifecycle()
    val hasSong = stable.currentSong != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.amazon_signin_title)) },
                navigationIcon = {
                    IconButton(onClick = ::leave) {
                        Icon(MeloIcons.ArrowBack, stringResource(R.string.action_cancel))
                    }
                },
            )
        },
    ) { inner ->
        val pageColor = MaterialTheme.colorScheme.background.toArgb()
        Box(
            Modifier
                .padding(inner)
                .padding(bottom = if (hasSong) `in`.melo.presentation.components.MiniPlayerHeight else 0.dp)
                .fillMaxSize(),
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = true
                        CookieManager.getInstance().setAcceptCookie(true)
                        visibility = android.view.View.INVISIBLE
                        setBackgroundColor(pageColor)
                        webViewClient = object : WebViewClient() {
                            override fun onPageCommitVisible(view: WebView, url: String?) {
                                if (view.visibility == android.view.View.INVISIBLE) view.visibility = android.view.View.VISIBLE
                            }

                            override fun onPageFinished(view: WebView, url: String?) {
                                val host = url?.let { Uri.parse(it).host }.orEmpty()
                                if (!isAmazonMusicHost(host)) return
                                val cookie = signedInAmazonCookie(host) ?: return
                                finish(view, cookie, host)
                            }
                        }
                        CookieManager.getInstance().removeAllCookies { loadUrl(AMAZON_MUSIC_URL) }
                        webView = this
                    }
                },
                onRelease = { it.stopLoading(); it.destroy() },
            )
            if (checking) Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ContainedLoadingIndicator()
                    Text(
                        stringResource(R.string.amazon_signin_checking),
                        Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            if (signedIn && !checking && error == null) `in`.melo.presentation.components.MeloButton(
                text = stringResource(R.string.amazon_signin_use_account),
                onClick = ::leave,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            )
            error?.let { message ->
                Surface(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(message, color = MaterialTheme.colorScheme.onErrorContainer)
                        TextButton(onClick = { error = null; webView?.loadUrl(AMAZON_MUSIC_URL) }) {
                            Text(stringResource(R.string.google_signin_retry))
                        }
                    }
                }
            }
        }
    }
}
