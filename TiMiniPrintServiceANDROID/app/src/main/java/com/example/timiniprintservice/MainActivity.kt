package com.example.timiniprintservice

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.timiniprintservice.theme.TiMiniPrintServiceTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)

        enableEdgeToEdge()
        setContent {
            TiMiniPrintServiceTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainNavigation()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        val type = intent.type ?: ""

        when (action) {
            Intent.ACTION_SEND -> {
                if (type.startsWith("image/")) {
                    val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
                    }
                    if (streamUri != null) {
                        SharedContentHolder.setContent(SharedContent.ImageContent(streamUri))
                    }
                } else if (type == "application/pdf" || type.contains("pdf")) {
                    val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
                    }
                    if (streamUri != null) {
                        SharedContentHolder.setContent(SharedContent.PdfContent(streamUri))
                    }
                } else if (type.startsWith("text/")) {
                    val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (!text.isNullOrEmpty()) {
                        SharedContentHolder.setContent(SharedContent.TextContent(text))
                    }
                }
            }

            Intent.ACTION_SEND_MULTIPLE -> {
                if (type.startsWith("image/")) {
                    val streamUris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                    }
                    if (!streamUris.isNullOrEmpty()) {
                        SharedContentHolder.setContent(SharedContent.MultipleImagesContent(streamUris))
                    }
                }
            }

            Intent.ACTION_VIEW -> {
                val dataUri = intent.data
                if (dataUri != null) {
                    if (type.startsWith("image/") || dataUri.toString().endsWith(".png", true) || dataUri.toString().endsWith(".jpg", true)) {
                        SharedContentHolder.setContent(SharedContent.ImageContent(dataUri))
                    } else if (type.contains("pdf") || dataUri.toString().endsWith(".pdf", true)) {
                        SharedContentHolder.setContent(SharedContent.PdfContent(dataUri))
                    }
                }
            }
        }
    }
}
