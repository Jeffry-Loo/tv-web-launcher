package com.local.tvweblauncher

object BrowserErrorPage {
    fun html(url: String, description: String): String {
        val safeUrl = escapeHtml(url)
        val safeDescription = escapeHtml(description.ifBlank { "Unknown error" })
        return """
            <!doctype html>
            <html>
              <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <style>
                  html, body {
                    width: 100%;
                    height: 100%;
                    margin: 0;
                    background: #0d1117;
                    color: #e6edf3;
                    font-family: sans-serif;
                  }
                  body {
                    box-sizing: border-box;
                    display: flex;
                    align-items: center;
                    justify-content: center;
                    padding: 48px;
                  }
                  main {
                    width: min(980px, 100%);
                  }
                  h1 {
                    margin: 0 0 20px;
                    font-size: 40px;
                    font-weight: 700;
                  }
                  p {
                    margin: 14px 0;
                    font-size: 22px;
                    line-height: 1.45;
                  }
                  .label {
                    color: #7dd3c7;
                    font-weight: 700;
                  }
                  .value {
                    overflow-wrap: anywhere;
                    color: #b7c9ff;
                  }
                </style>
              </head>
              <body>
                <main>
                  <h1>&#32593;&#39029;&#26080;&#27861;&#25171;&#24320;</h1>
                  <p><span class="label">&#32593;&#22336;</span> <span class="value">$safeUrl</span></p>
                  <p><span class="label">&#21407;&#22240;</span> <span class="value">$safeDescription</span></p>
                  <p>&#25353;&#36820;&#22238;&#38190;&#22238;&#21040;&#20027;&#39029;&#65292;&#26816;&#26597;&#32593;&#22336;&#21518;&#20877;&#25171;&#24320;&#12290;</p>
                </main>
              </body>
            </html>
        """.trimIndent()
    }

    private fun escapeHtml(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}
