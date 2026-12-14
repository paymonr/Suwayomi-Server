package xyz.nulldev.androidcompat.webkit

/**
 * The URL to pass to WebViewClient.onPageStarted for a CEF load start, or null when Android would not call it.
 *
 * Android calls onPageStarted once per main-frame load and never with a null URL. Extensions rely on both:
 * keiyoushi's runWebView helper looks the URL up in a ConcurrentHashMap key set, which throws on null.
 * Same rule as upstream Suwayomi #2544.
 */
internal fun pageStartedUrl(
    frameUrl: String?,
    isMainFrame: Boolean,
): String? = if (isMainFrame) frameUrl ?: "" else null
