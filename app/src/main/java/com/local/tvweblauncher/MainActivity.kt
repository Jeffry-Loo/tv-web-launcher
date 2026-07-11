package com.local.tvweblauncher

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.io.ByteArrayInputStream
import java.util.UUID

class MainActivity : Activity() {
    private val bookmarkStore by lazy { BookmarkStore(this) }
    private val browserPreferences by lazy { BrowserPreferences(this) }
    private val homeUrlStore by lazy { HomeUrlStore(this) }
    private val webRequestPolicy = WebRequestPolicy()
    private val pointerHandler = Handler(Looper.getMainLooper())
    private var webView: WebView? = null
    private var pointerOverlay: RemotePointerOverlay? = null
    private var pointerState = RemotePointerState.inactive()
    private var pendingPointerActivation: Runnable? = null
    private var heldConfirmKeyCode: Int? = null
    private var consumedPointerKeyUpCode: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        val savedHomeUrl = homeUrlStore.load()
        if (savedHomeUrl.isNullOrBlank()) {
            showHome()
        } else {
            showBrowser(savedHomeUrl)
        }
    }

    private fun showHome(statusMessage: String? = null) {
        destroyBrowser()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(13, 17, 23))
            setPadding(56.dp(), 40.dp(), 56.dp(), 40.dp())
        }

        root.addView(
            textView(
                text = "网页启动器",
                textSize = 34f,
                color = Color.rgb(230, 237, 243),
                style = android.graphics.Typeface.BOLD,
            ),
        )
        root.addView(
            textView(
                text = "输入网址后打开；以后启动会直接连接这个主页",
                textSize = 20f,
                color = Color.rgb(139, 183, 255),
            ).withTopMargin(8.dp()),
        )

        statusMessage?.let {
            root.addView(
                textView(
                    text = it,
                    textSize = 18f,
                    color = Color.rgb(125, 211, 199),
                ).withTopMargin(18.dp()),
            )
        }

        val addressInput = EditText(this).apply {
            hint = "https://example.com"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.rgb(139, 148, 158))
            textSize = 18f
            setPadding(18.dp(), 8.dp(), 18.dp(), 8.dp())
        }

        val openButton = button("打开") {
            openAndSaveHome(addressInput.text.toString())
        }
        val saveBookmarkButton = button("保存书签") {
            saveBookmark(addressInput.text.toString())
        }

        val addressRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(
                addressInput,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
            )
            addView(openButton.withLeftMargin(14.dp()))
            addView(saveBookmarkButton.withLeftMargin(14.dp()))
        }
        root.addView(addressRow.withTopMargin(28.dp()))

        val settingsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(
                settingSwitch("性能模式", browserPreferences.performanceMode) { enabled ->
                    browserPreferences.performanceMode = enabled
                },
            )
            addView(
                settingSwitch("广告与弹窗保护", browserPreferences.adProtection) { enabled ->
                    browserPreferences.adProtection = enabled
                }.withLeftMargin(14.dp()),
            )
        }
        root.addView(settingsRow.withTopMargin(20.dp()))

        root.addView(
            textView(
                text = "书签",
                textSize = 24f,
                color = Color.rgb(230, 237, 243),
                style = android.graphics.Typeface.BOLD,
            ).withTopMargin(30.dp()),
        )

        val bookmarkList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        bookmarkStore.load().forEach { bookmark ->
            bookmarkList.addView(bookmarkButton(bookmark).withTopMargin(12.dp()))
        }

        val scrollView = ScrollView(this).apply {
            addView(bookmarkList)
        }
        root.addView(
            scrollView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f,
            ).apply {
                topMargin = 10.dp()
            },
        )

        setContentView(root)
        addressInput.requestFocus()
    }

    private fun openAndSaveHome(rawUrl: String) {
        val normalized = UrlTools.normalize(rawUrl)
        if (normalized.isBlank()) {
            showHome("请输入网址")
            return
        }

        homeUrlStore.save(normalized)
        showBrowser(normalized)
    }

    private fun saveBookmark(rawUrl: String) {
        val normalized = UrlTools.normalize(rawUrl)
        if (normalized.isBlank()) {
            showHome("请输入网址后再保存书签")
            return
        }

        val bookmarks = bookmarkStore.load().toMutableList()
        if (bookmarks.any { it.url == normalized }) {
            showHome("这个书签已经存在")
            return
        }

        val title = UrlTools.displayHost(normalized).ifBlank { "网页" }
        bookmarks.add(
            Bookmark(
                id = UUID.randomUUID().toString(),
                title = title,
                url = normalized,
            ),
        )
        bookmarkStore.save(bookmarks)
        showHome("书签已保存")
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun showBrowser(rawUrl: String) {
        val normalized = UrlTools.normalize(rawUrl)
        if (normalized.isBlank()) {
            showHome("请输入网址")
            return
        }

        destroyBrowser()

        val frame = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        val loadingText = textView(
            text = "正在连接...",
            textSize = 22f,
            color = Color.rgb(230, 237, 243),
        )
        frame.addView(
            loadingText,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            ),
        )
        setContentView(frame)

        val createdWebView = runCatching { WebView(this) }.getOrElse {
            frame.removeAllViews()
            frame.addView(
                textView(
                    text = "这台设备没有可用的 Android WebView",
                    textSize = 22f,
                    color = Color.WHITE,
                ),
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER,
                ),
            )
            return
        }

        webView = createdWebView
        createdWebView.apply {
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            setBackgroundColor(Color.BLACK)
            isFocusable = true
            isFocusableInTouchMode = true
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                loadWithOverviewMode = true
                useWideViewPort = true
                mediaPlaybackRequiresUserGesture = browserPreferences.performanceMode
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(browserPreferences.adProtection)
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                setSupportZoom(true)
                builtInZoomControls = false
                displayZoomControls = false
            }
            webChromeClient = object : WebChromeClient() {
                override fun onCreateWindow(
                    view: WebView,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: android.os.Message,
                ): Boolean {
                    if (browserPreferences.adProtection) return false

                    val targetUrl = view.hitTestResult.extra ?: return false
                    if (targetUrl.startsWith("http://") || targetUrl.startsWith("https://")) {
                        view.loadUrl(targetUrl)
                    }
                    return false
                }
            }
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest,
                ): WebResourceResponse? {
                    val shouldBlock = webRequestPolicy.shouldBlock(
                        url = request.url.toString(),
                        isForMainFrame = request.isForMainFrame,
                        enabled = browserPreferences.adProtection,
                    )
                    if (!shouldBlock) return null

                    return WebResourceResponse(
                        "text/plain",
                        "UTF-8",
                        204,
                        "No Content",
                        emptyMap(),
                        ByteArrayInputStream(byteArrayOf()),
                    )
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest,
                ): Boolean {
                    val targetUrl = request.url.toString()
                    return !targetUrl.startsWith("http://") && !targetUrl.startsWith("https://")
                }

                override fun onPageFinished(view: WebView, url: String) {
                    super.onPageFinished(view, url)
                    view.requestFocus()
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: WebResourceError,
                ) {
                    super.onReceivedError(view, request, error)
                    if (request.isForMainFrame) {
                        view.loadDataWithBaseURL(
                            request.url.toString(),
                            BrowserErrorPage.html(
                                url = request.url.toString(),
                                description = error.description?.toString().orEmpty(),
                            ),
                            "text/html",
                            "UTF-8",
                            null,
                        )
                        Toast.makeText(
                            this@MainActivity,
                            "网页加载失败，按返回键回到主页",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
            }
            loadUrl(normalized)
        }

        frame.removeAllViews()
        frame.addView(
            createdWebView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        pointerOverlay = RemotePointerOverlay(this)
        frame.addView(
            pointerOverlay,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        createdWebView.requestFocus()
    }

    private fun bookmarkButton(bookmark: Bookmark): View {
        val host = UrlTools.displayHost(bookmark.url)
        return button("${bookmark.title}\n$host") {
            openAndSaveHome(bookmark.url)
        }.apply {
            textAlignment = View.TEXT_ALIGNMENT_TEXT_START
            setPadding(18.dp(), 14.dp(), 18.dp(), 14.dp())
            setOnLongClickListener {
                bookmarkStore.save(bookmarkStore.load().filterNot { it.id == bookmark.id })
                showHome("书签已删除")
                true
            }
        }
    }

    private fun button(text: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            this.text = text
            isAllCaps = false
            textSize = 18f
            setTextColor(Color.WHITE)
            background = buttonBackground()
            setOnClickListener { onClick() }
            minHeight = 52.dp()
            minWidth = 120.dp()
            isFocusable = true
        }
    }

    private fun settingSwitch(
        text: String,
        isChecked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
    ): Switch {
        return Switch(this).apply {
            this.text = text
            this.isChecked = isChecked
            textSize = 18f
            setTextColor(Color.WHITE)
            background = buttonBackground()
            setPadding(18.dp(), 8.dp(), 18.dp(), 8.dp())
            minHeight = 52.dp()
            isFocusable = true
            isFocusableInTouchMode = true
            setOnCheckedChangeListener { _, checked -> onCheckedChange(checked) }
        }
    }

    private fun textView(
        text: String,
        textSize: Float,
        color: Int,
        style: Int = android.graphics.Typeface.NORMAL,
    ): TextView {
        return TextView(this).apply {
            this.text = text
            this.textSize = textSize
            setTextColor(color)
            typeface = android.graphics.Typeface.DEFAULT_BOLD.takeIf { style == android.graphics.Typeface.BOLD }
                ?: android.graphics.Typeface.DEFAULT
        }
    }

    private fun View.withTopMargin(top: Int): View {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = top
        }
        return this
    }

    private fun View.withLeftMargin(left: Int): View {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            leftMargin = left
        }
        return this
    }

    private fun Int.dp(): Int {
        return (this * resources.displayMetrics.density).toInt()
    }

    private fun buttonBackground(): StateListDrawable {
        fun rounded(color: Int, hasFocusOutline: Boolean = false): GradientDrawable {
            return GradientDrawable().apply {
                setColor(color)
                cornerRadius = 8.dp().toFloat()
                if (hasFocusOutline) {
                    setStroke(4.dp(), Color.rgb(250, 204, 21))
                }
            }
        }

        return StateListDrawable().apply {
            addState(
                intArrayOf(android.R.attr.state_pressed),
                rounded(Color.rgb(55, 65, 81), hasFocusOutline = true),
            )
            addState(
                intArrayOf(android.R.attr.state_focused),
                rounded(Color.rgb(31, 41, 55), hasFocusOutline = true),
            )
            addState(
                intArrayOf(),
                rounded(Color.rgb(31, 111, 235)),
            )
        }
    }

    override fun onPause() {
        if (browserPreferences.performanceMode) {
            webView?.apply {
                onPause()
                pauseTimers()
            }
        }
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (browserPreferences.performanceMode) {
            webView?.apply {
                resumeTimers()
                onResume()
            }
        }
    }

    @Deprecated("Deprecated in Android API, still reliable for this simple Activity.")
    override fun onBackPressed() {
        if (pointerState.isActive) {
            hidePointer()
            return
        }

        val browser = webView
        when {
            browser?.canGoBack() == true -> browser.goBack()
            browser != null -> showHome()
            else -> super.onBackPressed()
        }
    }

    override fun onDestroy() {
        destroyBrowser()
        super.onDestroy()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        return when (event.action) {
            KeyEvent.ACTION_DOWN -> handleRemoteKeyDown(event) || super.dispatchKeyEvent(event)
            KeyEvent.ACTION_UP -> handleRemoteKeyUp(event) || super.dispatchKeyEvent(event)
            else -> super.dispatchKeyEvent(event)
        }
    }

    private fun handleRemoteKeyDown(event: KeyEvent): Boolean {
        if (
            event.repeatCount > 0 &&
            consumedPointerKeyUpCode == event.keyCode &&
            event.keyCode.isPointerSingleActionKey()
        ) {
            return true
        }

        val pointerAction = RemotePointerInput.actionFor(
            event.keyCode,
            pointerState.isActive,
            event.repeatCount,
        )
        if (pointerAction != null) {
            if (event.repeatCount == 0) {
                consumedPointerKeyUpCode = event.keyCode
            }
            when (pointerAction) {
                is RemotePointerInput.Action.Move -> movePointer(
                    horizontal = pointerAction.horizontal,
                    vertical = pointerAction.vertical,
                )
                RemotePointerInput.Action.Tap -> dispatchPointerTap()
                RemotePointerInput.Action.Hide -> hidePointer()
            }
            return true
        }

        if (event.repeatCount == 0 && event.keyCode.isConfirmKey()) {
            schedulePointerActivation(event.keyCode)
        }
        return false
    }

    private fun handleRemoteKeyUp(event: KeyEvent): Boolean {
        if (event.keyCode.isConfirmKey()) {
            cancelPointerActivation()
        }

        if (consumedPointerKeyUpCode == event.keyCode) {
            consumedPointerKeyUpCode = null
            return true
        }
        return false
    }

    private fun schedulePointerActivation(keyCode: Int) {
        cancelPointerActivation()
        heldConfirmKeyCode = keyCode
        val activation = Runnable {
            if (heldConfirmKeyCode == keyCode) {
                activatePointer()
                heldConfirmKeyCode = null
                consumedPointerKeyUpCode = keyCode
            }
        }
        pendingPointerActivation = activation
        pointerHandler.postDelayed(activation, POINTER_HOLD_DURATION_MS)
    }

    private fun cancelPointerActivation() {
        pendingPointerActivation?.let(pointerHandler::removeCallbacks)
        pendingPointerActivation = null
        heldConfirmKeyCode = null
    }

    private fun activatePointer() {
        val browser = webView ?: return
        if (browser.width <= 0 || browser.height <= 0) {
            Toast.makeText(this, "网页还在加载，请稍后再试", Toast.LENGTH_SHORT).show()
            return
        }

        pointerState = pointerState.activate(browser.width, browser.height)
        pointerOverlay?.showPointer(pointerState.x, pointerState.y)
    }

    private fun movePointer(horizontal: Int, vertical: Int) {
        val browser = webView ?: return
        val viewport = browser.parent as? View ?: browser
        val minimumStep = 56.dp().toFloat()
        pointerState = pointerState.moveBy(
            deltaX = horizontal * PointerMovement.horizontalStep(viewport.width, minimumStep),
            deltaY = vertical * PointerMovement.verticalStep(viewport.height, minimumStep),
            width = viewport.width,
            height = viewport.height,
        )
        pointerOverlay?.movePointer(pointerState.x, pointerState.y)
    }

    private fun dispatchPointerTap() {
        val browser = webView ?: return
        val downTime = SystemClock.uptimeMillis()
        val downEvent = MotionEvent.obtain(
            downTime,
            downTime,
            MotionEvent.ACTION_DOWN,
            pointerState.x,
            pointerState.y,
            0,
        )
        val upEvent = MotionEvent.obtain(
            downTime,
            SystemClock.uptimeMillis(),
            MotionEvent.ACTION_UP,
            pointerState.x,
            pointerState.y,
            0,
        )
        try {
            browser.dispatchTouchEvent(downEvent)
            browser.dispatchTouchEvent(upEvent)
        } finally {
            downEvent.recycle()
            upEvent.recycle()
        }
    }

    private fun hidePointer() {
        pointerState = pointerState.deactivate()
        pointerOverlay?.hidePointer()
    }

    private fun destroyBrowser() {
        cancelPointerActivation()
        consumedPointerKeyUpCode = null
        hidePointer()
        pointerOverlay = null
        webView?.let {
            it.stopLoading()
            it.webChromeClient = null
            it.webViewClient = WebViewClient()
            it.destroy()
        }
        webView = null
    }

    private fun Int.isConfirmKey(): Boolean =
        this == KeyEvent.KEYCODE_DPAD_CENTER || this == KeyEvent.KEYCODE_ENTER

    private fun Int.isPointerSingleActionKey(): Boolean =
        isConfirmKey() || this == KeyEvent.KEYCODE_BACK

    private companion object {
        const val POINTER_HOLD_DURATION_MS = 700L
    }
}
