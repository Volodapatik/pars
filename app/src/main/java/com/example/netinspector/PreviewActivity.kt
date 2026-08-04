package com.example.netinspector

import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.appcompat.app.AppCompatActivity

class PreviewActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        enableFullscreen()

        // Примусово горизонтальна орієнтація для відео, незалежно від
        // системного перемикача "Автоповорот" — не потребує його вимкнення.
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

        setContentView(R.layout.activity_preview)

        val url = intent.getStringExtra(EXTRA_URL) ?: ""

        webView = findViewById(R.id.previewWebView)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.mediaPlaybackRequiresUserGesture = false
        webView.settings.loadWithOverviewMode = true
        webView.settings.useWideViewPort = true
        webView.webChromeClient = WebChromeClient()

        webView.loadDataWithBaseURL(url, buildPlayerHtml(url), "text/html", "UTF-8", url)
    }

    /** Приховує статус-бар і навігаційні кнопки, щоб відео займало весь екран. */
    private fun enableFullscreen() {
        window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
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
                    * { margin:0; padding:0; box-sizing:border-box; }
                    html, body {
                        background:#000;
                        width:100%;
                        height:100%;
                        overflow:hidden;
                    }
                    #video {
                        position:fixed;
                        top:0; left:0;
                        width:100%;
                        height:100%;
                        object-fit:contain;
                        background:#000;
                    }
                    #status { color:#fff; font-family:sans-serif; padding:12px; position:relative; z-index:2; }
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

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableFullscreen()
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_URL = "extra_url"
    }
}
