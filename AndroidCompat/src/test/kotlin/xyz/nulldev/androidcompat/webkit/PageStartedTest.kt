package xyz.nulldev.androidcompat.webkit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Android calls WebViewClient.onPageStarted once per main-frame load, always with a URL.
// keiyoushi's runWebView helper looks the URL up in a ConcurrentHashMap key set, which throws on null,
// so a null URL stops every onPageStarted hook (AllManga's chapter script) from running.
class PageStartedTest {
    @Test
    fun `main frame reports its url`() {
        assertEquals("https://mkissa.to/manga/abc", pageStartedUrl("https://mkissa.to/manga/abc", isMainFrame = true))
    }

    @Test
    fun `main frame without a url reports an empty url, never null`() {
        assertEquals("", pageStartedUrl(null, isMainFrame = true))
    }

    @Test
    fun `a sub-frame is not reported`() {
        assertNull(pageStartedUrl("about:srcdoc", isMainFrame = false))
    }
}
