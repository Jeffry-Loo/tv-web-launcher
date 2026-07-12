package com.local.tvweblauncher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HostBlockerTest {
    private val blocker = HostBlocker(setOf("doubleclick.net", "cpro.baidu.com"))

    @Test
    fun blocksExactAndSubdomainHosts() {
        assertTrue(blocker.blocks("doubleclick.net"))
        assertTrue(blocker.blocks("pagead.doubleclick.net"))
    }

    @Test
    fun doesNotBlockSuffixWithoutDotBoundary() {
        assertFalse(blocker.blocks("notdoubleclick.net"))
        assertFalse(blocker.blocks("example.com"))
    }

    @Test
    fun normalizesCaseTrailingDotsAndEmptyHosts() {
        assertTrue(blocker.blocks("  PAGEAD.DOUBLECLICK.NET.  "))
        assertFalse(blocker.blocks(null))
        assertFalse(blocker.blocks(""))
        assertFalse(blocker.blocks("..."))
    }

    @Test
    fun normalizesConfiguredDomains() {
        val configured = HostBlocker(setOf(" DOUBLECLICK.NET. ", "", "."))

        assertTrue(configured.blocks("ads.doubleclick.net"))
        assertFalse(configured.blocks("example.com"))
    }

    @Test
    fun defaultSetBlocksCommonGlobalAndChineseAdNetworks() {
        val defaultBlocker = HostBlocker()
        val blockedHosts = listOf(
            "doubleclick.net",
            "googlesyndication.com",
            "googleadservices.com",
            "adnxs.com",
            "criteo.com",
            "taboola.com",
            "outbrain.com",
            "rubiconproject.com",
            "pubmatic.com",
            "openx.net",
            "moatads.com",
            "quantserve.com",
            "amazon-adsystem.com",
            "cpro.baidu.com",
            "pos.baidu.com",
            "tanx.com",
            "gdt.qq.com",
            "union.youdao.com",
            "cnzz.com",
            "umeng.com",
            "twtbagv.com",
            "armrpxg.com",
        )

        blockedHosts.forEach { host ->
            assertTrue("Expected default blocker to block $host", defaultBlocker.blocks(host))
        }
    }

    @Test
    fun defaultSetDoesNotContainContentSites() {
        val defaultBlocker = HostBlocker()

        assertFalse(defaultBlocker.blocks("yinhuadm"))
        assertFalse(defaultBlocker.blocks("yinhuadm.com"))
        assertFalse(defaultBlocker.blocks("www.yinhuadm.com"))
        assertFalse(defaultBlocker.blocks("example.com"))
    }
}
