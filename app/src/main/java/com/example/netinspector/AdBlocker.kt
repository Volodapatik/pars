package com.example.netinspector

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.BufferedReader
import java.io.ByteArrayInputStream

/**
 * Блокувальник реклами на основі великого hosts-списку (StevenBlack/hosts),
 * що вшивається в APK під час збірки на GitHub Actions (десятки тисяч доменів).
 * Невеликий вбудований список лишається як резерв, якщо файл з assets
 * з якоїсь причини не завантажився під час збірки.
 */
object AdBlocker {

    private val seedHosts = setOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "adservice.google.com", "popads.net", "popcash.net", "propellerads.com",
        "adnxs.com", "adsterra.com", "exoclick.com", "juicyads.com",
        "trafficjunky.net", "revcontent.com", "taboola.com", "outbrain.com",
        "mgid.com", "clickadu.com", "adcash.com", "hilltopads.net",
        "onclickmax.com", "adskeeper.co.uk", "smartadserver.com"
    )

    private var blockedHosts: HashSet<String> = HashSet(seedHosts)
    private var isLoaded = false

    /** Викликати один раз при старті застосунку (наприклад, в MainActivity.onCreate). */
    fun init(context: Context) {
        if (isLoaded) return
        isLoaded = true

        try {
            context.assets.open("adblock_hosts.txt").use { stream ->
                val reader: BufferedReader = stream.bufferedReader()
                var count = 0
                reader.forEachLine { rawLine ->
                    val line = rawLine.trim()
                    if (line.isEmpty() || line.startsWith("#")) return@forEachLine

                    // Формат hosts: "0.0.0.0 domain.com" або "127.0.0.1 domain.com"
                    val parts = line.split(Regex("\\s+"))
                    if (parts.size >= 2) {
                        val domain = parts[1].lowercase()
                        if (domain.isNotEmpty() &&
                            domain != "localhost" &&
                            domain != "localhost.localdomain" &&
                            domain != "local" &&
                            domain != "broadcasthost" &&
                            domain != "0.0.0.0"
                        ) {
                            blockedHosts.add(domain)
                            count++
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // Файл відсутній/пошкоджений — лишаємось на seed-списку, застосунок не крашиться.
        }
    }

    fun isAd(url: String): Boolean {
        val host = try {
            Uri.parse(url).host?.lowercase()
        } catch (e: Exception) {
            null
        } ?: return false

        // Перевіряємо сам хост і всі його батьківські домени:
        // ads.tracker.example.com -> tracker.example.com -> example.com -> com
        var current = host
        while (true) {
            if (blockedHosts.contains(current)) return true
            val dotIndex = current.indexOf('.')
            if (dotIndex == -1) break
            current = current.substring(dotIndex + 1)
        }
        return false
    }

    fun blockedCount(): Int = blockedHosts.size

    /** Пуста відповідь замість реального завантаження — запит "не пройде". */
    fun emptyResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "UTF-8",
            ByteArrayInputStream(ByteArray(0))
        )
    }
}
