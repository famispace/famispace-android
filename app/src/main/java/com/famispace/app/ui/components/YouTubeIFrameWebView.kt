package com.famispace.app.ui.components

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeIFramePlayer(
    videoId: String,
    controls: Boolean = true,
    startSeconds: Int = 0,
    isPaused: Boolean = false,
    isMuted: Boolean = false,
    onVideoEnded: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val latestOnVideoEnded by rememberUpdatedState(onVideoEnded)
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var loadedConfigKey by remember { mutableStateOf<String?>(null) }
    var customView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    fun exitFullscreen() {
        if (customView == null && customViewCallback == null) return
        val act = activity ?: return
        val decor = act.window.decorView as? FrameLayout
        customView?.let { decor?.removeView(it) }
        customView = null
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
        act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        WindowCompat.getInsetsController(act.window, act.window.decorView)
            .show(WindowInsetsCompat.Type.systemBars())
    }

    DisposableEffect(Unit) {
        onDispose {
            exitFullscreen()
        }
    }

    DisposableEffect(lifecycleOwner, webViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> webViewRef?.onPause()
                Lifecycle.Event.ON_RESUME -> webViewRef?.onResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(videoId, startSeconds, controls, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        val key = "$videoId:$startSeconds:$controls"
        if (loadedConfigKey == key) return@LaunchedEffect
        loadedConfigKey = key
        val origin = "https://${wv.context.packageName}"
        val html = buildYouTubeEmbedHtml(
            videoId = videoId,
            origin = origin,
            controls = if (controls) 1 else 0,
            startSeconds = startSeconds.coerceAtLeast(0),
            muted = if (isMuted) 1 else 0
        )
        wv.loadDataWithBaseURL(origin, html, "text/html", "utf-8", null)
    }

    LaunchedEffect(isPaused, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        val cmd = if (isPaused) "pauseVideo" else "playVideo"
        wv.evaluateJavascript(
            """
            (function() {
              var f = document.getElementById('yt-player');
              if (f && f.contentWindow) {
                f.contentWindow.postMessage('{"event":"command","func":"$cmd","args":""}', '*');
              }
            })();
            """.trimIndent(),
            null
        )
    }

    LaunchedEffect(isMuted, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        val cmd = if (isMuted) "mute" else "unMute"
        wv.evaluateJavascript(
            """
            (function() {
              window.__famiMuted = ${if (isMuted) "true" else "false"};
              var f = document.getElementById('yt-player');
              if (f && f.contentWindow) {
                f.contentWindow.postMessage('{"event":"command","func":"$cmd","args":""}', '*');
              }
            })();
            """.trimIndent(),
            null
        )
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(Color.BLACK)
                keepScreenOn = true
                isFocusable = true
                isFocusableInTouchMode = true
                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                val webView = this
                CookieManager.getInstance().apply {
                    setAcceptCookie(true)
                    setAcceptThirdPartyCookies(webView, true)
                }
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                        val act = activity ?: return
                        if (customView != null) {
                            callback?.onCustomViewHidden()
                            return
                        }
                        val decor = act.window.decorView as? FrameLayout ?: return
                        customView = view
                        customViewCallback = callback
                        decor.addView(
                            view,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                        act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        val controller = WindowCompat.getInsetsController(act.window, decor)
                        controller.systemBarsBehavior =
                            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        controller.hide(WindowInsetsCompat.Type.systemBars())
                    }

                    override fun onHideCustomView() {
                        exitFullscreen()
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val host = request?.url?.host?.lowercase() ?: return true
                        // Keep playback sandboxed inside FamiSpace; block external YouTube navigation
                        val allowed = host.endsWith("youtube.com") ||
                            host.endsWith("youtube-nocookie.com") ||
                            host.endsWith("googlevideo.com") ||
                            host.endsWith("ytimg.com") ||
                            host == ctx.packageName.lowercase()
                        return !allowed
                    }
                }
                webViewRef = this
                addJavascriptInterface(
                    object {
                        @android.webkit.JavascriptInterface
                        fun onStateChanged(stateCode: Int) {
                            if (stateCode == 0) {
                                post { latestOnVideoEnded?.invoke() }
                            }
                        }
                    },
                    "FamiSpaceBridge"
                )
            }
        },
        onRelease = { view ->
            view.stopLoading()
            view.destroy()
            if (webViewRef === view) webViewRef = null
        },
        modifier = modifier
    )
}

private fun buildYouTubeEmbedHtml(
    videoId: String,
    origin: String,
    controls: Int,
    startSeconds: Int,
    muted: Int = 0
): String {
    val safeVideoId = Uri.encode(videoId)
    val safeOrigin = Uri.encode(origin)
    val embedSrc =
        "https://www.youtube.com/embed/$safeVideoId" +
            "?autoplay=1&playsinline=1&fs=1&rel=0&modestbranding=1&iv_load_policy=3" +
            "&controls=$controls&start=$startSeconds&mute=$muted&enablejsapi=1&origin=$safeOrigin"
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
          <style>
            html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
            iframe { width: 100%; height: 100%; border: 0; display: block; }
          </style>
        </head>
        <body>
          <iframe
            id="yt-player"
            src="$embedSrc"
            allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
            referrerpolicy="strict-origin-when-cross-origin"
            allowfullscreen>
          </iframe>
          <script>
            (function() {
              var iframe = document.getElementById('yt-player');
              var notifiedEnd = false;
              function subscribeYtEvents() {
                try {
                  if (iframe && iframe.contentWindow) {
                    iframe.contentWindow.postMessage(JSON.stringify({ event: 'listening', id: 1, channel: 'widget' }), '*');
                  }
                } catch (e) {}
              }
              if (iframe) {
                iframe.addEventListener('load', function() {
                  subscribeYtEvents();
                  setTimeout(subscribeYtEvents, 800);
                });
              }
              window.addEventListener('message', function(evt) {
                if (!evt || !evt.data) return;
                try {
                  var msg = typeof evt.data === 'string' ? JSON.parse(evt.data) : evt.data;
                  var state = null;
                  if (msg && msg.event === 'infoDelivery' && msg.info && typeof msg.info.playerState === 'number') {
                    state = msg.info.playerState;
                  } else if (msg && msg.event === 'onStateChange' && typeof msg.info === 'number') {
                    state = msg.info;
                  }
                  if (state === 1) notifiedEnd = false;
                  if (state === 0 && !notifiedEnd && window.FamiSpaceBridge) {
                    notifiedEnd = true;
                    window.FamiSpaceBridge.onStateChanged(0);
                  }
                } catch (e) {}
              });
            })();
          </script>
        </body>
        </html>
    """.trimIndent()
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
