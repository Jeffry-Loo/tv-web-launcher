package com.local.tvweblauncher

import java.net.URI

object UrlTools {
    fun normalize(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed
        }
        return "https://$trimmed"
    }

    fun displayHost(input: String): String {
        val normalized = normalize(input)
        if (normalized.isEmpty()) return ""
        return runCatching {
            URI(normalized).host.orEmpty().removePrefix("www.")
        }.getOrDefault(normalized)
    }
}
