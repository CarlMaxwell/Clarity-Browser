package com.clarity.browser.model

import java.util.UUID

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val title: String = url,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val isPrivate: Boolean = false
)