package com.example.timiniprintservice.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class PrintHistoryEntry(
    val id: String,
    val timestamp: Long,
    val title: String,
    val printerName: String,
    val pageCount: Int,
    val isCopy: Boolean = false,
    val copyNumber: Int = 0,
    val status: String = "SUCCESS",
    val thumbnailFileName: String? = null,
    val pagesDirName: String? = null
)

class PrintHistoryRepository private constructor(private val context: Context) {

    private val TAG = "PrintHistoryRepo"
    private val scope = CoroutineScope(Dispatchers.IO)
    private val historyDir = File(context.filesDir, "print_history").apply { mkdirs() }
    private val historyFile = File(historyDir, "history_index.json")

    private val _history = MutableStateFlow<List<PrintHistoryEntry>>(emptyList())
    val history: StateFlow<List<PrintHistoryEntry>> = _history.asStateFlow()

    init {
        loadHistory()
    }

    private fun loadHistory() {
        scope.launch {
            val list = mutableListOf<PrintHistoryEntry>()
            if (historyFile.exists()) {
                try {
                    val text = historyFile.readText()
                    val array = JSONArray(text)
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        list.add(
                            PrintHistoryEntry(
                                id = obj.getString("id"),
                                timestamp = obj.getLong("timestamp"),
                                title = obj.getString("title"),
                                printerName = obj.getString("printerName"),
                                pageCount = obj.getInt("pageCount"),
                                isCopy = obj.optBoolean("isCopy", false),
                                copyNumber = obj.optInt("copyNumber", 0),
                                status = obj.optString("status", "SUCCESS"),
                                thumbnailFileName = obj.optString("thumbnailFileName").takeIf { it.isNotEmpty() },
                                pagesDirName = obj.optString("pagesDirName").takeIf { it.isNotEmpty() }
                            )
                        )
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to parse history index", e)
                }
            }
            _history.value = list.sortedByDescending { it.timestamp }
        }
    }

    private fun saveIndex() {
        try {
            val array = JSONArray()
            for (entry in _history.value) {
                val obj = JSONObject().apply {
                    put("id", entry.id)
                    put("timestamp", entry.timestamp)
                    put("title", entry.title)
                    put("printerName", entry.printerName)
                    put("pageCount", entry.pageCount)
                    put("isCopy", entry.isCopy)
                    put("copyNumber", entry.copyNumber)
                    put("status", entry.status)
                    put("thumbnailFileName", entry.thumbnailFileName ?: "")
                    put("pagesDirName", entry.pagesDirName ?: "")
                }
                array.put(obj)
            }
            historyFile.writeText(array.toString(2))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write history index", e)
        }
    }

    /**
     * Record a new print job into history, saving thumbnails and pages for reprints.
     */
    fun saveJob(
        title: String,
        printerName: String,
        pages: List<Bitmap>,
        isCopy: Boolean = false,
        copyNumber: Int = 0,
        status: String = "SUCCESS"
    ): PrintHistoryEntry {
        val id = UUID.randomUUID().toString()
        val timestamp = System.currentTimeMillis()
        var thumbFileName: String? = null
        var pagesDirName: String? = null

        try {
            if (pages.isNotEmpty()) {
                val jobPagesDir = File(historyDir, "job_$id").apply { mkdirs() }
                pagesDirName = jobPagesDir.name

                // Save thumbnail of first page
                val thumbFile = File(jobPagesDir, "thumb.jpg")
                val firstBmp = pages.first()
                val thumbScale = 160f / firstBmp.width.coerceAtLeast(1)
                val thumbHeight = (firstBmp.height * thumbScale).toInt().coerceAtLeast(40)
                val thumbBmp = Bitmap.createScaledBitmap(firstBmp, 160, thumbHeight, true)
                FileOutputStream(thumbFile).use { fos ->
                    thumbBmp.compress(Bitmap.CompressFormat.JPEG, 70, fos)
                }
                thumbFileName = thumbFile.name

                // Save each page for re-printing
                for ((idx, page) in pages.withIndex()) {
                    val pageFile = File(jobPagesDir, "page_$idx.png")
                    FileOutputStream(pageFile).use { fos ->
                        page.compress(Bitmap.CompressFormat.PNG, 100, fos)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error saving history files for job $id", e)
        }

        val entry = PrintHistoryEntry(
            id = id,
            timestamp = timestamp,
            title = title,
            printerName = printerName,
            pageCount = pages.size,
            isCopy = isCopy,
            copyNumber = copyNumber,
            status = status,
            thumbnailFileName = thumbFileName,
            pagesDirName = pagesDirName
        )

        val updated = (_history.value + entry).sortedByDescending { it.timestamp }
        _history.value = updated
        scope.launch { saveIndex() }
        return entry
    }

    /**
     * Load cached bitmaps for a historical job so they can be re-printed.
     */
    fun loadPageBitmaps(entry: PrintHistoryEntry): List<Bitmap> {
        val dirName = entry.pagesDirName ?: return emptyList()
        val jobDir = File(historyDir, dirName)
        if (!jobDir.exists()) return emptyList()

        val list = mutableListOf<Bitmap>()
        for (i in 0 until entry.pageCount) {
            val file = File(jobDir, "page_$i.png")
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)?.let { list.add(it) }
            }
        }
        return list
    }

    /**
     * Load thumbnail bitmap for UI display.
     */
    fun loadThumbnail(entry: PrintHistoryEntry): Bitmap? {
        val dirName = entry.pagesDirName ?: return null
        val thumbName = entry.thumbnailFileName ?: return null
        val file = File(File(historyDir, dirName), thumbName)
        return if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
    }

    /**
     * Delete a single history entry and its cached files.
     */
    fun deleteEntry(id: String) {
        val entry = _history.value.find { it.id == id }
        if (entry?.pagesDirName != null) {
            try {
                File(historyDir, entry.pagesDirName).deleteRecursively()
            } catch (ignored: Exception) {}
        }
        _history.value = _history.value.filter { it.id != id }
        scope.launch { saveIndex() }
    }

    /**
     * Clear all history records and files.
     */
    fun clearAll() {
        try {
            historyDir.listFiles()?.forEach { it.deleteRecursively() }
        } catch (ignored: Exception) {}
        _history.value = emptyList()
        scope.launch { saveIndex() }
    }

    /**
     * Automatically prunes records older than retentionHours.
     * retentionHours = 0 means "Never auto-remove".
     */
    fun pruneExpired(retentionHours: Int) {
        if (retentionHours <= 0) return
        val cutoff = System.currentTimeMillis() - (retentionHours.toLong() * 3600L * 1000L)
        val expired = _history.value.filter { it.timestamp < cutoff }
        if (expired.isNotEmpty()) {
            for (item in expired) {
                if (item.pagesDirName != null) {
                    try {
                        File(historyDir, item.pagesDirName).deleteRecursively()
                    } catch (ignored: Exception) {}
                }
            }
            _history.value = _history.value.filter { it.timestamp >= cutoff }
            scope.launch { saveIndex() }
            Log.i(TAG, "Pruned ${expired.size} expired print history record(s)")
        }
    }

    companion object {
        @Volatile
        private var instance: PrintHistoryRepository? = null

        fun getInstance(context: Context): PrintHistoryRepository {
            return instance ?: synchronized(this) {
                instance ?: PrintHistoryRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
