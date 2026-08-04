package com.example.netinspector

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient

class InspectorWebViewClient(
    private val onRequest: (NetworkLogEntry) -> Unit,
    private val onBlockedRedirect: (String) -> Unit = {}
) : WebViewClient() {

    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest
    ): WebResourceResponse? {
        val url = request.url.toString()
        val blocked = AdBlocker.isAd(url)

        val entry = NetworkLogEntry(
            url = if (blocked) "🚫 $url" else url,
            method = request.method,
            headers = request.requestHeaders
        )
        onRequest(entry)

        if (blocked) {
            return AdBlocker.emptyResponse()
        }
        return super.shouldInterceptRequest(view, request)
    }

    /**
     * Класична схема рекламних редіректів: користувач нічого не натискав,
     * а сторінка сама (через setTimeout/onblur/onvisibilitychange) перекидає
     * на інший домен. Справжня навігація по кліку користувача завжди має
     * hasGesture() == true — тож блокуємо тільки "фонові" переходи на верхньому фреймі.
     */
    override fun shouldOverrideUrlLoading(
        view: WebView,
        request: WebResourceRequest
    ): Boolean {
        if (request.isForMainFrame && !request.hasGesture()) {
            onBlockedRedirect(request.url.toString())
            return true // блокуємо навігацію
        }
        return false
    }
}
