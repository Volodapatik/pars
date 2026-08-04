package com.example.netinspector

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var recyclerView: RecyclerView
    private lateinit var urlInput: EditText
    private lateinit var filterInput: EditText
    private lateinit var countText: TextView
    private lateinit var adapter: LogAdapter
    private lateinit var fullscreenContainer: FrameLayout

    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    // Скільки останніх запитів тримати в пам'яті. Старі автоматично видаляються.
    private val maxLogEntries = 500

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        AdBlocker.init(applicationContext)
        Toast.makeText(this, "AdBlock: ${AdBlocker.blockedCount()} доменів у списку", Toast.LENGTH_SHORT).show()

        webView = findViewById(R.id.webView)
        recyclerView = findViewById(R.id.logRecyclerView)
        urlInput = findViewById(R.id.urlInput)
        filterInput = findViewById(R.id.filterInput)
        countText = findViewById(R.id.countText)
        fullscreenContainer = findViewById(R.id.fullscreenContainer)

        adapter = LogAdapter(
            onItemClick = { entry -> showEntryDetails(entry) },
            maxEntries = maxLogEntries
        )
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.mediaPlaybackRequiresUserGesture = false
        // Блокуємо створення нових вікон/вкладок — саме так спрацьовує
        // редирект на рекламний сайт при кліку на плей.
        webView.settings.setSupportMultipleWindows(false)
        webView.settings.javaScriptCanOpenWindowsAutomatically = false

        webView.webViewClient = InspectorWebViewClient(
            onRequest = { entry ->
                runOnUiThread {
                    adapter.addEntry(entry)
                    updateCount()
                }
            },
            onBlockedRedirect = { url ->
                runOnUiThread {
                    Toast.makeText(this, "🚫 Блоковано редірект: $url", Toast.LENGTH_SHORT).show()
                }
            }
        )

        webView.webChromeClient = object : WebChromeClient() {

            // Викликається, коли сторінка тисне свою кнопку "fullscreen" на відео.
            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                if (customView != null) {
                    callback.onCustomViewHidden()
                    return
                }
                customView = view
                customViewCallback = callback

                webView.visibility = View.GONE
                fullscreenContainer.visibility = View.VISIBLE
                fullscreenContainer.addView(
                    view,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )

                // Одразу горизонтально + приховати системні панелі.
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                enterImmersiveMode()
            }

            override fun onHideCustomView() {
                fullscreenContainer.visibility = View.GONE
                fullscreenContainer.removeView(customView)
                customView = null
                customViewCallback?.onCustomViewHidden()
                customViewCallback = null
                webView.visibility = View.VISIBLE

                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                exitImmersiveMode()
            }

            // Спроба сайту відкрити нове вікно (popup) — блокуємо, лишаємось на сторінці.
            override fun onCreateWindow(
                view: WebView,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: android.os.Message
            ): Boolean {
                return false
            }
        }

        findViewById<android.widget.Button>(R.id.goButton).setOnClickListener {
            val url = urlInput.text.toString().trim()
            if (url.isNotEmpty()) {
                adapter.clear()
                updateCount()
                val finalUrl = if (!url.startsWith("http")) "https://$url" else url
                webView.loadUrl(finalUrl)
            }
        }

        findViewById<android.widget.Button>(R.id.clearButton).setOnClickListener {
            adapter.clear()
            updateCount()
        }

        filterInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                adapter.applyFilter(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun enterImmersiveMode() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
    }

    private fun exitImmersiveMode() {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
    }

    private fun updateCount() {
        countText.text = "${adapter.itemCount}/${adapter.totalCount()}"
    }

    private fun showEntryDetails(entry: NetworkLogEntry) {
        val headersText = entry.headers.entries.joinToString("\n") { "${it.key}: ${it.value}" }
        val message = "Method: ${entry.method}\n\nURL:\n${entry.url}\n\nHeaders:\n$headersText"

        AlertDialog.Builder(this)
            .setTitle("Request details")
            .setMessage(message)
            .setPositiveButton("Перегляд") { _, _ -> openPreview(entry.url) }
            .setNeutralButton("Copy URL") { _, _ -> copyToClipboard(entry.url) }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun openPreview(url: String) {
        val intent = android.content.Intent(this, PreviewActivity::class.java)
        intent.putExtra(PreviewActivity.EXTRA_URL, url)
        startActivity(intent)
    }

    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("url", text))
        Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
    }

    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
