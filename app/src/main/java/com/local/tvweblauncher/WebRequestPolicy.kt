package com.local.tvweblauncher

import java.net.URI

class WebRequestPolicy(private val blocker: HostBlocker = HostBlocker()) {
    fun shouldBlock(url: String, isForMainFrame: Boolean, enabled: Boolean): Boolean {
        if (!enabled || isForMainFrame) return false

        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        val isHttp = uri.scheme.equals("http", ignoreCase = true) ||
            uri.scheme.equals("https", ignoreCase = true)
        if (!isHttp) return false

        return blocker.blocks(uri.host)
    }
}
