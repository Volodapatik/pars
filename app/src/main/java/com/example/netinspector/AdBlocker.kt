package com.example.netinspector

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream

/**
 * Дуже простий блокувальник реклами на основі списку доменів.
 * Це не заміна повноцінному uBlock-у, але блокує найпоширеніші
 * рекламні/трекінгові мережі, які зазвичай і відкривають зайві вкладки/банери.
 */
object AdBlocker {

    private val blockedHostFragments = listOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "adnxs.com",
        "adsterra.com",
        "exoclick.com",
        "juicyads.com",
        "trafficjunky.net",
        "revcontent.com",
        "taboola.com",
        "outbrain.com",
        "yandex.ru/clck",
        "mgid.com",
        "clickadu.com",
        "adcash.com",
        "hilltopads.net",
        "onclickmax.com",
        "adskeeper.co.uk",
        "smartadserver.com"
    )

    fun isAd(url: String): Boolean {
        val lower = url.lowercase()
        return blockedHostFragments.any { lower.contains(it) }
    }

    /** Пуста відповідь замість реального завантаження — запит "не пройде". */
    fun emptyResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "UTF-8",
            ByteArrayInputStream(ByteArray(0))
        )
    }
}
