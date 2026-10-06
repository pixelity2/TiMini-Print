package com.example.timiniprintservice

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface SharedContent {
    data object None : SharedContent
    data class ImageContent(val uri: Uri) : SharedContent
    data class MultipleImagesContent(val uris: List<Uri>) : SharedContent
    data class PdfContent(val uri: Uri) : SharedContent
    data class TextContent(val text: String) : SharedContent
}

object SharedContentHolder {
    private val _content = MutableStateFlow<SharedContent>(SharedContent.None)
    val content: StateFlow<SharedContent> = _content.asStateFlow()

    fun setContent(newContent: SharedContent) {
        _content.value = newContent
    }

    fun clear() {
        _content.value = SharedContent.None
    }
}
