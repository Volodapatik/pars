package com.example.netinspector

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient

class InspectorWebViewClient(
    private val onRequest: (NetworkLogEntry) -> Unit
) : WebViewClient() {

    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest
    ): WebResourceResponse? {
        val entry = NetworkLogEntry(
            url = request.url.toString(),
            method = request.method,
            headers = request.requestHeaders
        )
        onRequest(entry)
        // Повертаємо null — не підміняємо відповідь, дозволяємо звичайне завантаження.
        return super.shouldInterceptRequest(view, request)
    }
}
