// SPDX-License-Identifier: GPL-3.0-only
package net.cybercritters.app

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Bundle
import android.os.Message
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Completely sandboxed, horizontal (landscape) full-screen Android shell for CyberCritters.
 *
 * - Zero browser chrome / URL bar / Chrome menus.
 * - Locked to horizontal orientation (sensorLandscape) with immersive sticky system bars.
 * - Strictly sandboxes in-app navigation to https://www.cybercritters.net & https://cybercritters.net,
 *   routing third-party links (merch, socials, mailto) cleanly outside the app.
 * - Injects mobile-landscape layout rules and WebGL / touch stability guards so clicking and
 *   orbiting stay smooth without GPU compositor glitches.
 */
class MainActivity : ComponentActivity() {

    private lateinit var rootContainer: FrameLayout
    private lateinit var webViewHost: FrameLayout
    private lateinit var splashOverlay: LinearLayout
    private lateinit var offlineOverlay: LinearLayout
    private var webView: WebView? = null
    private var currentUrl: String = SandboxPolicy.DEFAULT_LAUNCH_URL
    private var hasCompletedInitialLoad: Boolean = false
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private val recentCrashTimestamps = ArrayDeque<Long>()

    // Privacy-first zero-permission system image picker for blog comment picture uploads
    private val pickCommentImage = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val callback = filePathCallback
        filePathCallback = null
        callback?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        applyImmersiveFullscreen()

        currentUrl = resolveLaunchUrl(intent)
        buildRootUi()
        mountFreshWebView(currentUrl)
        registerBackHandler()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val target = resolveLaunchUrl(intent)
        if (target != currentUrl) {
            currentUrl = target
            hideOfflineOverlay()
            webView?.loadUrl(target)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveFullscreen()
        }
    }

    override fun onResume() {
        super.onResume()
        applyImmersiveFullscreen()
        webView?.onResume()
        webView?.resumeTimers()
    }

    override fun onPause() {
        webView?.onPause()
        webView?.pauseTimers()
        super.onPause()
    }

    override fun onDestroy() {
        filePathCallback?.onReceiveValue(null)
        filePathCallback = null
        teardownWebView()
        super.onDestroy()
    }

    private fun applyImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    private fun resolveLaunchUrl(launchIntent: Intent?): String {
        val uri = launchIntent?.data
        if (uri != null && SandboxPolicy.isInAppOrigin(uri.scheme, uri.host, uri.port, uri.userInfo, uri.path)) {
            return uri.toString()
        }
        return SandboxPolicy.DEFAULT_LAUNCH_URL
    }

    private fun buildRootUi() {
        val bgDark = Color.parseColor("#07040E")
        val panelDark = Color.parseColor("#0D081D")
        val neonCyan = Color.parseColor("#00F3FF")
        val neonLime = Color.parseColor("#39FF14")
        val mutedText = Color.parseColor("#94A3B8")

        rootContainer = FrameLayout(this).apply {
            setBackgroundColor(bgDark)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        webViewHost = FrameLayout(this).apply {
            setBackgroundColor(bgDark)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        rootContainer.addView(webViewHost)

        // Native dark splash overlay while the 3D Digital Crib boots
        splashOverlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(panelDark)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            val icon = ImageView(this@MainActivity).apply {
                setImageResource(R.drawable.splash)
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LinearLayout.LayoutParams(dp(116), dp(116)).apply {
                    bottomMargin = dp(12)
                }
            }
            val title = TextView(this@MainActivity).apply {
                text = "CYBERCRITTERS"
                textSize = 20f
                typeface = Typeface.MONOSPACE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(neonCyan)
                gravity = Gravity.CENTER
            }
            val sub = TextView(this@MainActivity).apply {
                text = "// SECURE YOUR PAW!  LOADING 3D CRIB..."
                textSize = 12f
                typeface = Typeface.MONOSPACE
                setTextColor(neonLime)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(6)
                    bottomMargin = dp(18)
                }
            }
            val spinner = ProgressBar(this@MainActivity).apply {
                isIndeterminate = true
                layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
            }
            addView(icon)
            addView(title)
            addView(sub)
            addView(spinner)
        }
        rootContainer.addView(splashOverlay)

        // Native offline / retry overlay (replaces default browser error screens)
        offlineOverlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(panelDark)
            setPadding(dp(32), dp(24), dp(32), dp(24))
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )

            val icon = ImageView(this@MainActivity).apply {
                setImageResource(R.drawable.splash)
                layoutParams = LinearLayout.LayoutParams(dp(72), dp(72)).apply {
                    bottomMargin = dp(10)
                }
            }
            val heading = TextView(this@MainActivity).apply {
                text = "CONNECTION PAUSED // OFFLINE"
                textSize = 17f
                typeface = Typeface.MONOSPACE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(neonCyan)
                gravity = Gravity.CENTER
            }
            val msg = TextView(this@MainActivity).apply {
                text = "CyberCritters needs an active internet connection to load the 3D Digital Crib. Reconnect to Wi-Fi or mobile data and tap Retry."
                textSize = 13f
                setTextColor(mutedText)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(dp(460), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(8)
                    bottomMargin = dp(18)
                }
            }
            val retryBtn = Button(this@MainActivity).apply {
                text = "RETRY CONNECTION"
                typeface = Typeface.MONOSPACE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(neonLime)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#1F1442"))
                    setStroke(dp(2), neonCyan)
                    cornerRadius = dp(8).toFloat()
                }
                setPadding(dp(26), dp(12), dp(26), dp(12))
                setOnClickListener {
                    hideOfflineOverlay()
                    showSplashOverlay()
                    webView?.loadUrl(currentUrl) ?: mountFreshWebView(currentUrl)
                }
            }
            addView(icon)
            addView(heading)
            addView(msg)
            addView(retryBtn)
        }
        rootContainer.addView(offlineOverlay)

        setContentView(rootContainer)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun mountFreshWebView(urlToLoad: String) {
        teardownWebView()
        hasCompletedInitialLoad = false
        showSplashOverlay()
        hideOfflineOverlay()

        WebView.setWebContentsDebuggingEnabled(false)

        val wv = WebView(this).apply {
            setBackgroundColor(Color.parseColor("#07040E"))
            isHorizontalScrollBarEnabled = false
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(false)
                builtInZoomControls = false
                displayZoomControls = false
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = false
                allowContentAccess = false
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = false
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = false
                @Suppress("DEPRECATION")
                saveFormData = false
                setGeolocationEnabled(false)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    safeBrowsingEnabled = true
                }
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                cacheMode = WebSettings.LOAD_DEFAULT
                setSupportMultipleWindows(true)
                javaScriptCanOpenWindowsAutomatically = false
                userAgentString = "$userAgentString CyberCrittersAndroid/1.0.2"
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
            }

            webViewClient = CyberCrittersWebViewClient()
            webChromeClient = CyberCrittersWebChromeClient()
        }

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(wv, false)
        }

        webView = wv
        webViewHost.addView(wv)
        wv.loadUrl(urlToLoad)
    }

    private fun teardownWebView() {
        webView?.let { wv ->
            webViewHost.removeView(wv)
            wv.stopLoading()
            wv.webViewClient = WebViewClient()
            wv.webChromeClient = null
            wv.destroy()
        }
        webView = null
    }

    private fun registerBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val wv = webView
                if (wv == null) {
                    finish()
                    return
                }
                wv.evaluateJavascript(
                    "(function(){ return window.__ccHandleAndroidBack ? window.__ccHandleAndroidBack() : false; })();"
                ) { result ->
                    if (result == "true") {
                        return@evaluateJavascript
                    }
                    if (wv.canGoBack()) {
                        wv.goBack()
                    } else {
                        finish()
                    }
                }
            }
        })
    }

    private fun openExternalUri(uri: Uri) {
        try {
            val externalIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (uri.scheme.equals("https", ignoreCase = true)) {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                }
            }
            startActivity(externalIntent)
        } catch (_: ActivityNotFoundException) {
            // No handler installed for this scheme
        }
    }

    private fun showSplashOverlay() {
        splashOverlay.animate().cancel()
        splashOverlay.alpha = 1f
        splashOverlay.visibility = View.VISIBLE
    }

    private fun fadeOutSplashOverlay() {
        if (splashOverlay.visibility != View.VISIBLE) return
        splashOverlay.animate()
            .alpha(0f)
            .setDuration(260L)
            .withEndAction { splashOverlay.visibility = View.GONE }
            .start()
    }

    private fun showOfflineOverlay() {
        splashOverlay.visibility = View.GONE
        offlineOverlay.visibility = View.VISIBLE
    }

    private fun hideOfflineOverlay() {
        offlineOverlay.visibility = View.GONE
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private inner class CyberCrittersWebViewClient : WebViewClient() {

        override fun shouldInterceptRequest(
            view: WebView?,
            request: WebResourceRequest?
        ): WebResourceResponse? {
            val scheme = request?.url?.scheme?.lowercase()
            // Strictly block cleartext HTTP, file://, and content:// subresource requests
            if (scheme != null && scheme != "https" && scheme != "data" && scheme != "blob" && scheme != "about") {
                return WebResourceResponse(
                    "text/plain",
                    "utf-8",
                    403,
                    "Blocked by CyberCritters Sandbox",
                    emptyMap(),
                    ByteArrayInputStream(ByteArray(0))
                )
            }
            return super.shouldInterceptRequest(view, request)
        }

        override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest?
        ): Boolean {
            val uri = request?.url ?: return true
            return when (SandboxPolicy.classifyUrl(uri.scheme, uri.host, uri.port, uri.userInfo, uri.path)) {
                NavigationAction.ALLOW_IN_APP -> {
                    if (request.isForMainFrame) {
                        currentUrl = uri.toString()
                    }
                    false
                }
                NavigationAction.OPEN_EXTERNAL -> {
                    openExternalUri(uri)
                    true
                }
                NavigationAction.BLOCK -> true
            }
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            val parsed = url?.let { Uri.parse(it) }
            if (parsed != null && SandboxPolicy.isInAppOrigin(parsed.scheme, parsed.host, parsed.port, parsed.userInfo, parsed.path)) {
                view?.evaluateJavascript(APP_ENHANCEMENTS_JS, null)
            }
            if (!hasCompletedInitialLoad && offlineOverlay.visibility != View.VISIBLE) {
                hasCompletedInitialLoad = true
                fadeOutSplashOverlay()
            }
        }

        override fun onReceivedSslError(
            view: WebView?,
            handler: SslErrorHandler?,
            error: SslError?
        ) {
            // Never bypass TLS errors — strictly reject MITM or invalid certificates
            handler?.cancel()
            showOfflineOverlay()
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?
        ) {
            super.onReceivedError(view, request, error)
            if (request?.isForMainFrame == true) {
                showOfflineOverlay()
            }
        }

        override fun onRenderProcessGone(
            view: WebView?,
            detail: RenderProcessGoneDetail?
        ): Boolean {
            // Guard against infinite crash-reload loops (max 3 auto-recoveries per 15s)
            val now = System.currentTimeMillis()
            while (recentCrashTimestamps.isNotEmpty() && now - recentCrashTimestamps.first() > 15_000L) {
                recentCrashTimestamps.removeFirst()
            }
            recentCrashTimestamps.addLast(now)
            if (recentCrashTimestamps.size >= 3) {
                teardownWebView()
                showOfflineOverlay()
            } else {
                mountFreshWebView(currentUrl)
            }
            return true
        }
    }

    private inner class CyberCrittersWebChromeClient : WebChromeClient() {
        override fun onPermissionRequest(request: PermissionRequest?) {
            // Deny camera, microphone, protected media, and all hardware permission requests
            request?.deny()
        }

        override fun onGeolocationPermissionsShowPrompt(
            origin: String?,
            callback: GeolocationPermissions.Callback?
        ) {
            callback?.invoke(origin, false, false)
        }

        override fun onShowFileChooser(
            webView: WebView?,
            filePathCallback: ValueCallback<Array<Uri>>?,
            fileChooserParams: FileChooserParams?
        ): Boolean {
            val activeUri = webView?.url?.let { Uri.parse(it) }
            if (filePathCallback == null || activeUri == null ||
                !SandboxPolicy.isInAppOrigin(activeUri.scheme, activeUri.host, activeUri.port, activeUri.userInfo, activeUri.path)
            ) {
                filePathCallback?.onReceiveValue(null)
                return false
            }
            // Cancel any previous unresolved chooser callback before starting a new one
            this@MainActivity.filePathCallback?.onReceiveValue(null)
            this@MainActivity.filePathCallback = filePathCallback
            return try {
                pickCommentImage.launch("image/*")
                true
            } catch (_: ActivityNotFoundException) {
                this@MainActivity.filePathCallback = null
                filePathCallback.onReceiveValue(null)
                false
            }
        }

        override fun onCreateWindow(
            view: WebView?,
            isDialog: Boolean,
            isUserGesture: Boolean,
            resultMsg: Message?
        ): Boolean {
            // Safely handle target="_blank" / window.open() inside our strict sandbox
            val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
            val tempWebView = WebView(this@MainActivity).apply {
                settings.apply {
                    javaScriptEnabled = false
                    allowFileAccess = false
                    allowContentAccess = false
                    @Suppress("DEPRECATION")
                    allowFileAccessFromFileURLs = false
                    @Suppress("DEPRECATION")
                    allowUniversalAccessFromFileURLs = false
                    setGeolocationEnabled(false)
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val scheme = request?.url?.scheme?.lowercase()
                        // Strictly block cleartext HTTP, file://, and content:// subresource requests
                        if (scheme != null && scheme != "https" && scheme != "data" && scheme != "blob" && scheme != "about") {
                            return WebResourceResponse(
                                "text/plain",
                                "utf-8",
                                403,
                                "Blocked by CyberCritters Sandbox",
                                emptyMap(),
                                ByteArrayInputStream(ByteArray(0))
                            )
                        }
                        return super.shouldInterceptRequest(view, request)
                    }

                    override fun shouldOverrideUrlLoading(
                        popupView: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val uri = request?.url
                        if (uri != null) {
                            when (SandboxPolicy.classifyUrl(uri.scheme, uri.host, uri.port, uri.userInfo, uri.path)) {
                                NavigationAction.ALLOW_IN_APP -> {
                                    currentUrl = uri.toString()
                                    this@MainActivity.webView?.loadUrl(currentUrl)
                                }
                                NavigationAction.OPEN_EXTERNAL -> openExternalUri(uri)
                                NavigationAction.BLOCK -> Unit
                            }
                        }
                        popupView?.destroy()
                        return true
                    }
                }
            }
            // Auto-destroy unnavigated popup shells so they can never leak memory
            rootContainer.postDelayed({ runCatching { tempWebView.destroy() } }, 3_000L)
            transport.webView = tempWebView
            resultMsg.sendToTarget()
            return true
        }
    }

    companion object {
        /**
         * Injected into https://www.cybercritters.net inside our sandboxed Android app:
         * 1. Adapts the UI cleanly for horizontal phone screens (sensorLandscape).
         * 2. Eliminates WebGL GPU compositor glitches (disables backdrop-filter blur over
         *    the 3D canvas and turns off the heavy fixed CRT overlay by default).
         * 3. Adds WebGL context-loss recovery and prevents UI button taps from leaking to 3D.
         * 4. Bridges the native Android Back button to close open windows/drawers first.
         */
        private val APP_ENHANCEMENTS_JS = """
            (function () {
              if (window.__ccAndroidEnhanced) return;
              window.__ccAndroidEnhanced = true;
              document.documentElement.classList.add('cc-android-app');
              var isCribPage = !!document.getElementById('crib3d');
              if (isCribPage) {
                document.documentElement.classList.add('cc-android-crib');
              }

              var css = [
                'html.cc-android-crib, html.cc-android-crib body {',
                '  width: 100vw !important; height: 100dvh !important; max-width: 100vw !important;',
                '  overflow: hidden !important; overscroll-behavior: none !important;',
                '  background-color: #07040e !important; -webkit-tap-highlight-color: transparent !important;',
                '  user-select: none !important; -webkit-user-select: none !important;',
                '}',
                'html.cc-android-app input, html.cc-android-app textarea {',
                '  user-select: text !important; -webkit-user-select: text !important;',
                '}',
                'html.cc-android-app button, html.cc-android-app a, html.cc-android-app summary {',
                '  touch-action: manipulation !important; -webkit-tap-highlight-color: transparent !important;',
                '}',
                /* Prevent GPU compositor crashes from backdrop-filter readback + CRT scanline overlay over WebGL */
                'html.cc-android-app *, html.cc-android-app *::before, html.cc-android-app *::after {',
                '  backdrop-filter: none !important; -webkit-backdrop-filter: none !important;',
                '}',
                'html.cc-android-app #crtOverlay { display: none !important; }',
                'html.cc-android-app #crib3d, html.cc-android-app #crib3d canvas { background: #07040e !important; }',

                /* Mobile-style uncluttered top bar: hide desktop quicknav duplicates, CRT btn & long mascot name */
                'html.cc-android-app #desktopQuickDock, html.cc-android-app #hotspotTooltip, html.cc-android-app [data-admin-only], html.cc-android-app #win-editor { display: none !important; }',
                'html.cc-android-crib header {',
                '  height: 38px !important; min-height: 38px !important;',
                '  padding-left: max(10px, env(safe-area-inset-left, 0px)) !important;',
                '  padding-right: max(10px, env(safe-area-inset-right, 0px)) !important;',
                '  gap: 6px !important; overflow: hidden !important;',
                '}',
                'html.cc-android-crib header .crib-quicknav,',
                'html.cc-android-crib header #crtBtn,',
                'html.cc-android-crib header #topBarCritterName { display: none !important; }',
                'html.cc-android-crib header .crib-brand-text { font-size: 9px !important; letter-spacing: 0.02em !important; }',

                /* Touch-friendly floating mobile quick pills right under top bar */
                'html.cc-android-app #mobileQuickBar.mobile-only-ui {',
                '  display: flex !important; position: absolute !important;',
                '  top: 7px !important; left: max(10px, env(safe-area-inset-left, 0px)) !important;',
                '  right: max(10px, env(safe-area-inset-right, 0px)) !important;',
                '  z-index: 26 !important; gap: 8px !important; overflow-x: auto !important; scrollbar-width: none !important;',
                '}',
                'html.cc-android-app #mobileQuickBar::-webkit-scrollbar { display: none; }',
                'html.cc-android-app .mob-pill {',
                '  display: inline-flex !important; align-items: center !important; gap: 5px !important;',
                '  padding: 8px 13px !important; min-height: 34px !important; border-radius: 999px !important;',
                '  background: rgba(13, 8, 29, 0.94) !important; font-size: 8px !important; white-space: nowrap !important;',
                '  border: 1.5px solid #00f3ff; color: #e0f7ff; font-family: "Press Start 2P", monospace;',
                '  box-shadow: 0 3px 12px rgba(0, 0, 0, 0.55) !important;',
                '}',
                'html.cc-android-app .mob-pill:active { transform: scale(0.96); }',
                'html.cc-android-app .mob-pill-primary { border-color: #fff01f !important; color: #fff01f !important; background: rgba(28, 16, 52, 0.96) !important; }',
                'html.cc-android-app .mob-pill-pink { border-color: #ff00a0 !important; color: #ff8ad0 !important; }',
                'html.cc-android-app .mob-pill-lime { border-color: #39ff14 !important; color: #9eff8a !important; }',

                /* Touch-first 3-column Mobile Hub App Drawer */
                'html.cc-android-app #mobileDrawerBackdrop.mobile-only-ui:not(.hidden) {',
                '  display: block !important; position: fixed !important; inset: 0 !important;',
                '  z-index: 44 !important; background: rgba(5, 3, 14, 0.80) !important;',
                '}',
                'html.cc-android-app #mobileAppDrawer.mobile-only-ui:not(.hidden) {',
                '  display: flex !important; flex-direction: column !important; position: fixed !important;',
                '  top: 42px !important; left: max(16px, env(safe-area-inset-left, 0px)) !important;',
                '  right: max(16px, env(safe-area-inset-right, 0px)) !important;',
                '  max-height: calc(100dvh - 84px) !important; z-index: 46 !important;',
                '  background: #0b071a !important; border: 2px solid #00f3ff !important; border-radius: 12px !important;',
                '  overflow: hidden !important;',
                '}',
                'html.cc-android-app #mobileAppDrawer .mob-drawer-head {',
                '  display: flex !important; align-items: center !important; justify-content: space-between !important;',
                '  gap: 8px !important; padding: 8px 12px !important; flex-shrink: 0 !important;',
                '  background: linear-gradient(90deg, rgba(255, 0, 160, 0.22), rgba(0, 243, 255, 0.16)) !important;',
                '  border-bottom: 1px solid rgba(0, 243, 255, 0.45) !important;',
                '}',
                'html.cc-android-app #mobileAppDrawer .mob-drawer-grid {',
                '  display: grid !important; grid-template-columns: repeat(3, minmax(0, 1fr)) !important;',
                '  gap: 8px !important; padding: 10px !important; overflow-y: auto !important;',
                '}',
                'html.cc-android-app #mobileAppDrawer .mob-tile {',
                '  display: flex !important; flex-direction: column !important; gap: 3px !important;',
                '  padding: 9px 10px !important; min-height: 64px !important; border-radius: 10px !important;',
                '  background: #140d2b !important; border: 1.5px solid rgba(0, 243, 255, 0.5) !important; text-align: left !important;',
                '}',
                'html.cc-android-app #mobileAppDrawer .mob-tile:active { transform: scale(0.97); }',
                'html.cc-android-app #mobileAppDrawer .mob-tile-ico { font-size: 17px !important; line-height: 1 !important; }',
                'html.cc-android-app #mobileAppDrawer .mob-tile-name { font-family: "Press Start 2P", monospace !important; font-size: 7.5px !important; color: #ffffff !important; }',
                'html.cc-android-app #mobileAppDrawer .mob-tile-sub { font-size: 11px !important; color: #94a3b8 !important; line-height: 1.2 !important; }',

                /* Smooth swipeable touch bottom bar (hide desktop clock) */
                'html.cc-android-crib footer {',
                '  height: 40px !important; min-height: 40px !important;',
                '  padding-left: max(8px, env(safe-area-inset-left, 0px)) !important;',
                '  padding-right: max(8px, env(safe-area-inset-right, 0px)) !important;',
                '}',
                'html.cc-android-crib footer > div:first-child { scrollbar-width: none !important; gap: 6px !important; }',
                'html.cc-android-crib footer > div:first-child::-webkit-scrollbar { display: none; }',
                'html.cc-android-crib footer > div:last-child { display: none !important; }',
                'html.cc-android-crib footer .y2k-btn { padding: 5px 10px !important; min-height: 30px !important; font-size: 11px !important; border-radius: 6px !important; }',

                /* Compact touch-friendly 360 camera deck floating cleanly above bottom bar */
                'html.cc-android-app #cameraHud.cam-hud:not(.hidden) {',
                '  position: fixed !important; bottom: 44px !important; left: 50% !important;',
                '  transform: translateX(-50%) !important; max-width: calc(100vw - 20px) !important;',
                '  padding: 4px 8px !important; gap: 5px !important; border-radius: 10px !important;',
                '  background: rgba(11, 7, 26, 0.94) !important; z-index: 35 !important;',
                '  flex-wrap: nowrap !important; overflow-x: auto !important; scrollbar-width: none !important;',
                '}',
                'html.cc-android-app #cameraHud::-webkit-scrollbar { display: none; }',
                'html.cc-android-app #cameraHud .cam-zoom-slider,',
                'html.cc-android-app #cameraHud #camAngleLabel,',
                'html.cc-android-app #cameraHud #camZoomLabel,',
                'html.cc-android-app #cameraHud #camModeBadge,',
                'html.cc-android-app #cameraHud .cam-sep { display: none !important; }',
                'html.cc-android-app #cameraHud .cam-btn, html.cc-android-app #cameraHud .cam-preset-btn {',
                '  padding: 5px 8px !important; min-height: 28px !important; font-size: 7.5px !important; white-space: nowrap !important;',
                '}',
                'html.cc-android-app #camViewsPopover:not(.hidden) {',
                '  position: fixed !important; left: 50% !important; transform: translateX(-50%) !important;',
                '  bottom: 84px !important; width: min(92vw, 640px) !important; max-height: calc(100dvh - 130px) !important;',
                '  overflow-y: auto !important; z-index: 42 !important;',
                '}',

                /* Touch-first Free Roam HUD: Virtual Walk Thumbstick instead of WASD keyboard arrows! */
                'html.cc-android-app #freeRoamHud:not(.hidden) {',
                '  position: fixed !important; bottom: 44px !important; left: 50% !important; transform: translateX(-50%) !important;',
                '  width: min(94vw, 560px) !important; padding: 6px 12px !important; gap: 10px !important;',
                '  flex-wrap: nowrap !important; justify-content: space-between !important; z-index: 42 !important;',
                '}',
                'html.cc-android-app #freeRoamHud .roam-kbd-pad,',
                'html.cc-android-app #freeRoamHud span.hidden { display: none !important; }',
                'html.cc-android-app #freeRoamHud .mobile-only-ui { display: block !important; }',
                'html.cc-android-app #freeRoamHud .free-roam-joy {',
                '  display: block !important; position: relative !important; width: 68px !important; height: 68px !important;',
                '  border-radius: 50% !important; background: radial-gradient(circle, #0d2b1c 0%, #05120c 75%) !important;',
                '  border: 2px solid #39ff14 !important; touch-action: none !important; flex-shrink: 0 !important;',
                '}',
                'html.cc-android-app .free-roam-joy-ring {',
                '  position: absolute !important; inset: 12px !important; border-radius: 50% !important;',
                '  border: 1px dashed rgba(57, 255, 20, 0.45) !important; pointer-events: none !important;',
                '}',
                'html.cc-android-app .free-roam-joy-nub {',
                '  position: absolute !important; left: 50% !important; top: 50% !important; width: 30px !important; height: 30px !important;',
                '  border-radius: 50% !important; transform: translate(-50%, -50%) !important;',
                '  background: radial-gradient(circle at 35% 35%, #9eff8a, #15803d) !important;',
                '  border: 2px solid #e6ffe6 !important; pointer-events: none !important;',
                '}',
                'html.cc-android-app #freeRoamHud button { min-width: 40px !important; min-height: 36px !important; touch-action: none !important; }',
                'html.cc-android-app #trainCamHud:not(.hidden) { bottom: 44px !important; padding: 6px 10px !important; max-width: 96vw !important; }',

                /* Touch-first Cyber Arcade: Virtual Circular Thumbstick + Big Round Touch Buttons! */
                'html.cc-android-app #cyber-arcade { padding: 6px !important; }',
                'html.cc-android-app #cyber-arcade .ca-frame { width: min(96vw, 760px) !important; max-height: 98dvh !important; gap: 5px !important; }',
                'html.cc-android-app #cyber-arcade .ca-bar { padding: 4px 8px !important; }',
                'html.cc-android-app #cyber-arcade .ca-aud label { display: none !important; }',
                'html.cc-android-app #cyber-arcade .ca-screen { max-height: 54dvh !important; display: flex !important; align-items: center !important; justify-content: center !important; }',
                'html.cc-android-app #cyber-arcade canvas { max-height: 52dvh !important; width: auto !important; max-width: 100% !important; object-fit: contain !important; }',
                'html.cc-android-app #cyber-arcade .ca-pad { padding: 6px 14px !important; gap: 12px !important; flex-wrap: nowrap !important; justify-content: space-between !important; }',
                'html.cc-android-app #cyber-arcade .ca-joy { display: block !important; width: 84px !important; height: 84px !important; }',
                'html.cc-android-app #cyber-arcade .ca-joy-nub { width: 36px !important; height: 36px !important; }',
                'html.cc-android-app #cyber-arcade .ca-dpad { display: none !important; }',
                'html.cc-android-app #cyber-arcade .ca-pad button { min-width: 56px !important; min-height: 44px !important; font-size: 9.5px !important; border-radius: 999px !important; border-width: 2px !important; }',
                'html.cc-android-app #cyber-arcade .ca-acts { display: flex !important; gap: 8px !important; flex-wrap: nowrap !important; }',
                'html.cc-android-app #cyber-arcade .ca-acts button[data-k="fire"] { background: #300a28 !important; color: #ff5fa2 !important; border-color: #ff00a0 !important; }',
                'html.cc-android-app #cyber-arcade .ca-acts button[data-k="start"] { background: #0c2e1c !important; color: #39ff14 !important; border-color: #39ff14 !important; }',

                /* Touch-first Lounge & Modal Gamepads (replace keyboard hints with touch controls!) */
                'html.cc-android-app .mob-game-pad button { min-height: 44px !important; min-width: 48px !important; touch-action: none !important; }',
                'html.cc-android-app .mob-hide-kbd-hint { display: none !important; }',
                'html.cc-android-app .mob-show-touch-hint { display: block !important; }',

                /* Touch-first Critter OS PC: 4-column single-tap App Launcher Grid + full-screen touch app windows! */
                'html.cc-android-app #cyber-pc { height: 100dvh !important; }',
                'html.cc-android-app #cyber-pc .pc-desk { overflow: hidden !important; }',
                'html.cc-android-app #cyber-pc .pc-icons {',
                '  display: grid !important; grid-template-columns: repeat(4, minmax(0, 1fr)) !important;',
                '  gap: 8px !important; padding: 10px 12px 20px !important; overflow-y: auto !important; align-content: start !important;',
                '}',
                'html.cc-android-app #cyber-pc .pc-ico {',
                '  position: static !important; left: auto !important; top: auto !important; width: auto !important;',
                '  min-height: 68px !important; padding: 8px 6px !important; border-radius: 10px !important;',
                '  background: rgba(10, 18, 36, 0.84) !important; border: 1px solid rgba(0, 243, 255, 0.35) !important;',
                '  touch-action: manipulation !important; justify-content: center !important;',
                '}',
                'html.cc-android-app #cyber-pc .pc-ico:active { transform: scale(0.96); border-color: #00f3ff !important; }',
                'html.cc-android-app #cyber-pc .pc-win { left: 0 !important; top: 0 !important; width: 100% !important; height: 100% !important; border-width: 0 0 2px 0 !important; }',
                'html.cc-android-app #cyber-pc .pc-grip, html.cc-android-app #cyber-pc .pc-hint, html.cc-android-app #cyber-pc .pc-clock { display: none !important; }',
                'html.cc-android-app #cyber-pc .pc-btns button { min-width: 34px !important; min-height: 30px !important; font-size: 13px !important; }',
                'html.cc-android-app #cyber-pc .pc-bar { height: 42px !important; padding: 4px 8px !important; gap: 6px !important; }',
                'html.cc-android-app #cyber-pc .pc-quit { height: 34px !important; padding: 0 12px !important; font-size: 9px !important; }',
                'html.cc-android-app #cyber-pc .pc-quit .pc-quit-t { display: inline !important; }',
                'html.cc-android-app #cyber-pc .pc-snake-pad button { min-width: 52px !important; min-height: 44px !important; font-size: 18px !important; touch-action: none !important; }',

                /* Clean touch-sized modal windows */
                'html.cc-android-app .y2k-window:not(.hidden) {',
                '  position: fixed !important; top: 42px !important; left: 50% !important;',
                '  right: auto !important; bottom: auto !important; transform: translateX(-50%) !important;',
                '  width: min(92vw, 760px) !important; max-width: 92vw !important;',
                '  max-height: calc(100dvh - 86px) !important; display: flex !important;',
                '  flex-direction: column !important; overflow: hidden !important; z-index: 48 !important; border-radius: 10px !important;',
                '}',
                'html.cc-android-app .y2k-window .y2k-titlebar button { min-width: 34px !important; min-height: 30px !important; font-size: 11px !important; }',
                'html.cc-android-app .y2k-window > :last-child {',
                '  overflow-y: auto !important; max-height: calc(100dvh - 124px) !important;',
                '}'
              ].join('\n');

              if (!document.getElementById('cc-android-landscape-style')) {
                var styleEl = document.createElement('style');
                styleEl.id = 'cc-android-landscape-style';
                styleEl.textContent = css;
                document.head.appendChild(styleEl);
              }

              /* Mobile behavior parity: keep 3D room wide open on launch (hide desktop startup popup) */
              var habInit = document.getElementById('win-habitat');
              if (habInit && !window.__ccHidInitialHabitat) {
                window.__ccHidInitialHabitat = true;
                habInit.classList.add('hidden');
              }

              /* Mobile behavior parity: only one y2k modal window open at a time */
              if (typeof window.openWindow === 'function' && !window.__ccWrappedOpenWindow) {
                window.__ccWrappedOpenWindow = true;
                var origOpenWindow = window.openWindow;
                window.openWindow = function (winId) {
                  document.querySelectorAll('.y2k-window:not(.hidden)').forEach(function (w) {
                    if (w.id !== winId) w.classList.add('hidden');
                  });
                  return origOpenWindow.apply(this, arguments);
                };
              }

              /* Mobile behavior parity: single-tap opens Critter OS PC desktop icons on landscape touchscreens! */
              document.addEventListener('click', function (ev) {
                var ico = ev.target && ev.target.closest ? ev.target.closest('#cyber-pc .pc-ico') : null;
                if (ico && window.innerWidth > 768) {
                  setTimeout(function () {
                    ico.dispatchEvent(new MouseEvent('dblclick', { bubbles: true, cancelable: true }));
                  }, 15);
                }
              }, true);

              /* Keep CRT state synced as OFF inside app */
              var crtBtn = document.getElementById('crtBtn');
              if (crtBtn) crtBtn.textContent = 'CRT: OFF';

              /* Stop taps on UI overlays from bleeding through to the 3D canvas */
              var uiStopIds = ['mobileQuickBar', 'mobileAppDrawer', 'cameraHud', 'camViewsPopover', 'freeRoamHud', 'trainCamHud'];
              uiStopIds.forEach(function (id) {
                var el = document.getElementById(id);
                if (!el) return;
                ['pointerdown', 'pointerup', 'touchstart', 'touchend', 'click'].forEach(function (evtName) {
                  el.addEventListener(evtName, function (ev) { ev.stopPropagation(); }, { passive: true });
                });
              });

              /* WebGL context loss guard — prevent permanent white broken canvas */
              function attachCanvasGuard() {
                var cv = document.querySelector('#crib3d canvas');
                if (!cv || cv.__ccContextGuard) return;
                cv.__ccContextGuard = true;
                cv.addEventListener('webglcontextlost', function (ev) {
                  ev.preventDefault();
                  setTimeout(function () {
                    if (document.visibilityState === 'visible') {
                      window.location.reload();
                    }
                  }, 600);
                }, false);
                if (typeof window.setCrib3DQuality === 'function') {
                  try { window.setCrib3DQuality('low'); } catch (e) {}
                }
                window.dispatchEvent(new Event('resize'));
              }

              if (isCribPage) {
                attachCanvasGuard();
                var guardAttempts = 0;
                var guardTimer = setInterval(function () {
                  guardAttempts++;
                  attachCanvasGuard();
                  if ((document.querySelector('#crib3d canvas') && window.crib3d && window.crib3d.ready) || guardAttempts > 30) {
                    clearInterval(guardTimer);
                    window.dispatchEvent(new Event('resize'));
                  }
                }, 350);
                window.addEventListener('pagehide', function () { clearInterval(guardTimer); }, { once: true });
              }

              /* Native Android Back button bridge */
              window.__ccHandleAndroidBack = function () {
                var drawer = document.getElementById('mobileAppDrawer');
                if (drawer && !drawer.classList.contains('hidden')) {
                  if (typeof window.toggleMobileDrawer === 'function') window.toggleMobileDrawer(false);
                  else drawer.classList.add('hidden');
                  return true;
                }
                var camPop = document.getElementById('camViewsPopover');
                if (camPop && !camPop.classList.contains('hidden')) {
                  camPop.classList.add('hidden');
                  return true;
                }
                var arcade = document.getElementById('cyber-arcade');
                if (arcade && arcade.classList.contains('on')) {
                  var closeBtn = arcade.querySelector('button[onclick*="close"], .ca-close, .close-btn');
                  if (closeBtn) closeBtn.click();
                  else arcade.classList.remove('on');
                  return true;
                }
                var pc = document.getElementById('cyber-pc');
                if (pc && (pc.classList.contains('on') || !pc.classList.contains('hidden')) && getComputedStyle(pc).display !== 'none') {
                  var quitBtn = pc.querySelector('.pc-quit');
                  if (quitBtn) quitBtn.click();
                  else if (typeof window.closeCyberPC === 'function') window.closeCyberPC();
                  else pc.classList.remove('on');
                  return true;
                }
                var roam = document.getElementById('freeRoamHud');
                if (roam && !roam.classList.contains('hidden')) {
                  if (typeof window.crib3dToggleFreeRoam === 'function') window.crib3dToggleFreeRoam(false);
                  return true;
                }
                var openWins = document.querySelectorAll('.y2k-window:not(.hidden)');
                if (openWins.length > 0) {
                  var topWin = openWins[openWins.length - 1];
                  if (typeof window.closeWindow === 'function' && topWin.id) window.closeWindow(topWin.id);
                  else topWin.classList.add('hidden');
                  return true;
                }
                return false;
              };
            })();
        """.trimIndent()
    }
}
