package com.local.tvweblauncher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserErrorPageTest {
    @Test
    fun rendersEscapedUrlAndReadableErrorMessage() {
        val html = BrowserErrorPage.html(
            url = "https://bad.example/<script>alert(1)</script>",
            description = "net::ERR_NAME_NOT_RESOLVED",
        )

        assertTrue(html.contains("https://bad.example/&lt;script&gt;alert(1)&lt;/script&gt;"))
        assertTrue(html.contains("net::ERR_NAME_NOT_RESOLVED"))
        assertTrue(html.contains("&#25353;&#36820;&#22238;&#38190;"))
        assertFalse(html.contains("<script>alert(1)</script>"))
    }
}
