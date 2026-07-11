package com.local.tvweblauncher

import android.content.Context
import android.net.Uri
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainActivityWebViewTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        BrowserPreferences(context).apply {
            performanceMode = true
            adProtection = true
        }
        HomeUrlStore(context).save("https://example.com")
    }

    @Test
    fun configuresProtectedPerformanceWebView() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val webView = activity.findWebView()

        assertTrue(webView.settings.mediaPlaybackRequiresUserGesture)
        assertTrue(webView.settings.supportMultipleWindows())
        assertEquals(View.LAYER_TYPE_HARDWARE, webView.layerType)
    }

    @Test
    fun blockedSubresourceReturnsEmptyNoContentResponse() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val webView = activity.findWebView()

        val response = shadowOf(webView).webViewClient.shouldInterceptRequest(
            webView,
            request("https://doubleclick.net/ad.js", isForMainFrame = false),
        )

        assertNotNull(response)
        val blockedResponse = requireNotNull(response)
        assertEquals(204, blockedResponse.statusCode)
        assertEquals("No Content", blockedResponse.reasonPhrase)
        assertEquals(0, blockedResponse.data.readBytes().size)
    }

    @Test
    fun rejectsNewWindowWhenAdProtectionIsEnabled() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val webView = activity.findWebView()

        val created = shadowOf(webView).webChromeClient.onCreateWindow(
            webView,
            false,
            true,
            Message.obtain(),
        )

        assertFalse(created)
    }

    @Test
    fun pausesAndResumesWebViewInPerformanceMode() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val webView = controller.get().findWebView()
        val shadowWebView = shadowOf(webView)

        controller.pause()
        controller.resume()

        assertTrue(shadowWebView.wasOnPauseCalled())
        assertTrue(shadowWebView.wasOnResumeCalled())
    }

    @Test
    fun doesNotPauseOrResumeWebViewOutsidePerformanceMode() {
        BrowserPreferences(context).performanceMode = false
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val webView = controller.get().findWebView()
        val shadowWebView = shadowOf(webView)

        controller.pause()
        controller.resume()

        assertFalse(shadowWebView.wasOnPauseCalled())
        assertFalse(shadowWebView.wasOnResumeCalled())
    }

    private fun MainActivity.findWebView(): WebView {
        val content = findViewById<ViewGroup>(android.R.id.content)
        return content.descendants().filterIsInstance<WebView>().first()
    }

    private fun View.descendants(): Sequence<View> = sequence {
        yield(this@descendants)
        if (this@descendants is ViewGroup) {
            for (index in 0 until childCount) {
                yieldAll(getChildAt(index).descendants())
            }
        }
    }

    private fun request(url: String, isForMainFrame: Boolean): WebResourceRequest {
        return object : WebResourceRequest {
            override fun getUrl(): Uri = Uri.parse(url)
            override fun isForMainFrame(): Boolean = isForMainFrame
            override fun isRedirect(): Boolean = false
            override fun hasGesture(): Boolean = false
            override fun getMethod(): String = "GET"
            override fun getRequestHeaders(): Map<String, String> = emptyMap()
        }
    }
}
