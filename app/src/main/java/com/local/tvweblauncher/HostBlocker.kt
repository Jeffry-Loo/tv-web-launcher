package com.local.tvweblauncher

class HostBlocker(blockedDomains: Set<String> = DEFAULT_BLOCKED_DOMAINS) {
    private val blockedDomains = blockedDomains.mapNotNull(::normalize).toSet()

    fun blocks(rawHost: String?): Boolean {
        val host = normalize(rawHost) ?: return false
        return blockedDomains.any { domain ->
            host == domain || host.endsWith(".$domain")
        }
    }

    private fun normalize(rawHost: String?): String? = rawHost
        ?.trim()
        ?.trimEnd('.')
        ?.lowercase()
        ?.takeIf(String::isNotEmpty)

    private companion object {
        val DEFAULT_BLOCKED_DOMAINS = setOf(
            "doubleclick.net",
            "googlesyndication.com",
            "googleadservices.com",
            "googletagservices.com",
            "adnxs.com",
            "criteo.com",
            "criteo.net",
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
    }
}
