package com.example.netinspector

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.webkit.WebView
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var recyclerView: RecyclerView
    private lateinit var urlInput: EditText
    private lateinit var adapter: LogAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)
        recyclerView = findViewById(R.id.logRecyclerView)
        urlInput = findViewById(R.id.urlInput)

        adapter = LogAdapter(onItemClick = { entry -> showEntryDetails(entry) })
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true

        webView.webViewClient = InspectorWebViewClient { entry ->
            runOnUiThread { adapter.addEntry(entry) }
        }

        findViewById<android.widget.Button>(R.id.goButton).setOnClickListener {
            val url = urlInput.text.toString().trim()
            if (url.isNotEmpty()) {
                adapter.clear()
                val finalUrl = if (!url.startsWith("http")) "https://$url" else url
                webView.loadUrl(finalUrl)
            }
        }
    }

    private fun showEntryDetails(entry: NetworkLogEntry) {
        val headersText = entry.headers.entries.joinToString("\n") { "${it.key}: ${it.value}" }
        val message = "Method: ${entry.method}\n\nURL:\n${entry.url}\n\nHeaders:\n$headersText"

        AlertDialog.Builder(this)
            .setTitle("Request details")
            .setMessage(message)
            .setPositiveButton("Copy URL") { _, _ -> copyToClipboard(entry.url) }
            .setNegativeButton("Close", null)
            .show()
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
