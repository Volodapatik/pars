package com.example.netinspector

data class NetworkLogEntry(
    val url: String,
    val method: String,
    val headers: Map<String, String>,
    val timestamp: Long = System.currentTimeMillis()
)
