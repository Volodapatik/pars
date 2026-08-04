package com.example.netinspector

import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.appcompat.app.AppCompatActivity

class PreviewActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_preview)

        val url = intent.getStringExtra(EXTRA_URL) ?: ""

        webView = findViewById(R.id.previewWebView)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.mediaPlaybackRequiresUserGesture = false
        webView.webChromeClient = WebChromeClient()

        webView.loadDataWithBaseURL(url, buildPlayerHtml(url), "text/html", "UTF-8", url)
    }

    /**
     * Формує HTML-сторінку з <video>. Для .m3u8 підключає hls.js (через CDN),
     * бо стандартний Chromium WebView не вміє грати HLS без нього.
     * Для звичайних файлів (.mp4 тощо) просто ставить src напряму.
     */
    private fun buildPlayerHtml(videoUrl: String): String {
        val escapedUrl = videoUrl.replace("\"", "\\\"")
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <style>
                    html, body { margin:0; padding:0; background:#000; height:100%; }
                    video { width:100%; height:100%; background:#000; }
                    #status { color:#fff; font-family:sans-serif; padding:12px; }
                </style>
            </head>
            <body>
                <video id="video" controls autoplay playsinline></video>
                <div id="status"></div>
                <script src="https://cdn.jsdelivr.net/npm/hls.js@1"></script>
                <script>
                    var video = document.getElementById('video');
                    var statusEl = document.getElementById('status');
                    var videoSrc = "$escapedUrl";

                    function showStatus(text) { statusEl.textContent = text; }

                    if (videoSrc.indexOf('.m3u8') !== -1) {
                        if (window.Hls && Hls.isSupported()) {
                            var hls = new Hls();
                            hls.loadSource(videoSrc);
                            hls.attachMedia(video);
                            hls.on(Hls.Events.ERROR, function(event, data) {
                                showStatus('Помилка HLS: ' + data.type + ' / ' + data.details);
                            });
                        } else if (video.canPlayType('application/vnd.apple.mpegurl')) {
                            video.src = videoSrc;
                        } else {
                            showStatus('HLS не підтримується цим WebView');
                        }
                    } else {
                        video.src = videoSrc;
                    }

                    video.addEventListener('error', function() {
                        showStatus('Не вдалося завантажити відео (посилання мертве або заблоковано)');
                    });
                </script>
            </body>
            </html>
        """.trimIndent()
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_URL = "extra_url"
    }
}
