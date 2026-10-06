package com.example.timiniprintservice.ui.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.timiniprintservice.SharedContent
import com.example.timiniprintservice.SharedContentHolder
import com.example.timiniprintservice.data.AppDataRepository
import com.example.timiniprintservice.rendering.DocumentRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class StudioInputMode {
    IMAGE,
    PDF,
    TEXT
}

object StudioStateManager {
    private const val TAG = "StudioStateManager"
    private const val PHOTO_CACHE_FILENAME = "studio_photo_cache.png"
    private const val PDF_CACHE_FILENAME = "studio_pdf_cache.pdf"

    private val scope = CoroutineScope(Dispatchers.IO)

    @Volatile
    private var isInitialized = false

    private val _inputMode = MutableStateFlow(StudioInputMode.IMAGE)
    val inputMode: StateFlow<StudioInputMode> = _inputMode.asStateFlow()

    private val _photoBitmaps = MutableStateFlow<List<Bitmap>>(emptyList())
    val photoBitmaps: StateFlow<List<Bitmap>> = _photoBitmaps.asStateFlow()

    private val _pdfBitmaps = MutableStateFlow<List<Bitmap>>(emptyList())
    val pdfBitmaps: StateFlow<List<Bitmap>> = _pdfBitmaps.asStateFlow()

    private val _noteText = MutableStateFlow("rudietaPRINT Note\n• Item 1\n• Item 2\n• Done!")
    val noteText: StateFlow<String> = _noteText.asStateFlow()

    private val _noteBitmaps = MutableStateFlow<List<Bitmap>>(emptyList())
    val noteBitmaps: StateFlow<List<Bitmap>> = _noteBitmaps.asStateFlow()

    private val _currentBitmapIndex = MutableStateFlow(0)
    val currentBitmapIndex: StateFlow<Int> = _currentBitmapIndex.asStateFlow()

    private val _isPrinting = MutableStateFlow(false)
    val isPrinting: StateFlow<Boolean> = _isPrinting.asStateFlow()

    private val _printStatusMessage = MutableStateFlow<String?>(null)
    val printStatusMessage: StateFlow<String?> = _printStatusMessage.asStateFlow()

    private val _printSuccess = MutableStateFlow<Boolean?>(null)
    val printSuccess: StateFlow<Boolean?> = _printSuccess.asStateFlow()

    fun getActiveBitmaps(): List<Bitmap> {
        return when (_inputMode.value) {
            StudioInputMode.IMAGE -> _photoBitmaps.value
            StudioInputMode.PDF -> _pdfBitmaps.value
            StudioInputMode.TEXT -> _noteBitmaps.value
        }
    }

    fun initIfNeeded(context: Context, repo: AppDataRepository) {
        if (isInitialized) return
        synchronized(this) {
            if (isInitialized) return
            isInitialized = true
        }

        val prefs = repo.preferences.value
        val initialMode = try {
            StudioInputMode.valueOf(prefs.studioInputMode)
        } catch (e: Exception) {
            StudioInputMode.IMAGE
        }
        _inputMode.value = initialMode

        val initialNoteText = prefs.studioNoteText.takeIf { it.isNotBlank() }
            ?: "rudietaPRINT Note\n• Item 1\n• Item 2\n• Done!"
        _noteText.value = initialNoteText

        scope.launch {
            // Render initial note bitmap
            try {
                val noteBmp = DocumentRenderer.renderText(initialNoteText)
                _noteBitmaps.value = listOf(noteBmp)
            } catch (e: Exception) {
                Log.w(TAG, "Error rendering initial note: ${e.message}")
            }

            // Restore cached photo if present
            try {
                val photoFile = File(context.filesDir, PHOTO_CACHE_FILENAME)
                if (photoFile.exists() && photoFile.length() > 0) {
                    val bmp = BitmapFactory.decodeFile(photoFile.absolutePath)
                    if (bmp != null) {
                        _photoBitmaps.value = listOf(bmp)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error restoring cached photo: ${e.message}")
            }

            // Restore cached PDF if present
            try {
                val pdfFile = File(context.filesDir, PDF_CACHE_FILENAME)
                if (pdfFile.exists() && pdfFile.length() > 0) {
                    val pages = DocumentRenderer.renderPdf(context, Uri.fromFile(pdfFile))
                    if (pages.isNotEmpty()) {
                        _pdfBitmaps.value = pages
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error restoring cached PDF: ${e.message}")
            }
        }
    }

    fun setInputMode(mode: StudioInputMode, repo: AppDataRepository) {
        _inputMode.value = mode
        _currentBitmapIndex.value = 0
        repo.setStudioInputMode(mode.name)
    }

    fun setCurrentBitmapIndex(index: Int) {
        _currentBitmapIndex.value = index
    }

    fun setPrintingState(isPrinting: Boolean, message: String?, success: Boolean?) {
        _isPrinting.value = isPrinting
        _printStatusMessage.value = message
        _printSuccess.value = success
    }

    fun updateNoteText(context: Context, text: String, repo: AppDataRepository) {
        _noteText.value = text
        repo.setStudioNoteText(text)
        scope.launch {
            try {
                if (text.isNotBlank()) {
                    val bmp = DocumentRenderer.renderText(text)
                    _noteBitmaps.value = listOf(bmp)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error rendering note: ${e.message}")
            }
        }
    }

    fun loadPhotoUri(context: Context, uri: Uri) {
        scope.launch {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val photoFile = File(context.filesDir, PHOTO_CACHE_FILENAME)
                    FileOutputStream(photoFile).use { fos ->
                        stream.copyTo(fos)
                    }
                    val bmp = BitmapFactory.decodeFile(photoFile.absolutePath)
                    if (bmp != null) {
                        _photoBitmaps.value = listOf(bmp)
                        _currentBitmapIndex.value = 0
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading photo from URI: ${e.message}", e)
            }
        }
    }

    fun loadMultiplePhotoUris(context: Context, uris: List<Uri>) {
        scope.launch {
            try {
                val list = mutableListOf<Bitmap>()
                for ((idx, uri) in uris.withIndex()) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val bmp = BitmapFactory.decodeStream(stream)
                        if (bmp != null) {
                            list.add(bmp)
                            if (idx == 0) {
                                // Cache first image for session restoration
                                val photoFile = File(context.filesDir, PHOTO_CACHE_FILENAME)
                                FileOutputStream(photoFile).use { fos ->
                                    bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
                                }
                            }
                        }
                    }
                }
                if (list.isNotEmpty()) {
                    _photoBitmaps.value = list
                    _currentBitmapIndex.value = 0
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading multiple photos: ${e.message}", e)
            }
        }
    }

    fun loadPdfUri(context: Context, uri: Uri) {
        scope.launch {
            try {
                val pdfFile = File(context.filesDir, PDF_CACHE_FILENAME)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(pdfFile).use { output ->
                        input.copyTo(output)
                    }
                }
                val pages = DocumentRenderer.renderPdf(context, Uri.fromFile(pdfFile))
                if (pages.isNotEmpty()) {
                    _pdfBitmaps.value = pages
                    _currentBitmapIndex.value = 0
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading PDF from URI: ${e.message}", e)
            }
        }
    }

    fun handleSharedContent(context: Context, content: SharedContent, repo: AppDataRepository) {
        when (content) {
            is SharedContent.ImageContent -> {
                setInputMode(StudioInputMode.IMAGE, repo)
                loadPhotoUri(context, content.uri)
                SharedContentHolder.clear()
            }
            is SharedContent.MultipleImagesContent -> {
                setInputMode(StudioInputMode.IMAGE, repo)
                loadMultiplePhotoUris(context, content.uris)
                SharedContentHolder.clear()
            }
            is SharedContent.PdfContent -> {
                setInputMode(StudioInputMode.PDF, repo)
                loadPdfUri(context, content.uri)
                SharedContentHolder.clear()
            }
            is SharedContent.TextContent -> {
                setInputMode(StudioInputMode.TEXT, repo)
                updateNoteText(context, content.text, repo)
                SharedContentHolder.clear()
            }
            SharedContent.None -> {}
        }
    }
}
