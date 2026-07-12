package com.local.tvweblauncher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebRequestPolicyTest {
    private val policy = WebRequestPolicy(HostBlocker(setOf("doubleclick.net")))

    @Test
    fun neverBlocksMainFrame() {
        assertFalse(policy.shouldBlock("https://doubleclick.net/page", true, true))
    }

    @Test
    fun blocksEnabledHttpAndHttpsSubresources() {
        assertTrue(policy.shouldBlock("https://ads.doubleclick.net/file.js", false, true))
        assertTrue(policy.shouldBlock("http://doubleclick.net/pixel", false, true))
    }

    @Test
    fun allowsSubresourcesWhenDisabled() {
        assertFalse(policy.shouldBlock("https://ads.doubleclick.net/file.js", false, false))
    }

    @Test
    fun allowsNonHttpSchemes() {
        assertFalse(policy.shouldBlock("data:text/plain,test", false, true))
        assertFalse(policy.shouldBlock("file:///tmp/doubleclick.net", false, true))
        assertFalse(policy.shouldBlock("ftp://doubleclick.net/file", false, true))
    }

    @Test
    fun allowsMalformedAndHostlessUrls() {
        assertFalse(policy.shouldBlock("https://[", false, true))
        assertFalse(policy.shouldBlock("https:///file.js", false, true))
        assertFalse(policy.shouldBlock("not a url", false, true))
    }

    @Test
    fun allowsUnlistedHttpHosts() {
        assertFalse(policy.shouldBlock("https://example.com/doubleclick.net/file.js", false, true))
    }
}
