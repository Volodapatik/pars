package com.example.netinspector

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.webkit.WebView
import android.widget.EditText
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

    // Скільки останніх запитів тримати в пам'яті. Старі автоматично видаляються.
    private val maxLogEntries = 500

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)
        recyclerView = findViewById(R.id.logRecyclerView)
        urlInput = findViewById(R.id.urlInput)
        filterInput = findViewById(R.id.filterInput)
        countText = findViewById(R.id.countText)

        adapter = LogAdapter(
            onItemClick = { entry -> showEntryDetails(entry) },
            maxEntries = maxLogEntries
        )
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true

        webView.webViewClient = InspectorWebViewClient { entry ->
            runOnUiThread {
                adapter.addEntry(entry)
                updateCount()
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
