package com.example.timiniprintservice.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PrinterPreferences(
    val selectedPrinterAddress: String? = null,
    val selectedPrinterName: String? = null,
    val selectedModelKey: String? = null,
    val selectedProfileKey: String? = null,
    val darkness: Int = 2,
    val contrast: Int = 0,
    val invertColors: Boolean = false,
    val ditherMode: String = "ATKINSON",
    val postPrintFeedLines: Int = 3,
    val firmwareTextMode: Boolean = false,
    val rotate90: Boolean = false,
    val autoRotatePhotos: Boolean = true,
    val trimSideMargins: Boolean = true,
    val trimVerticalMargins: Boolean = true,
    val studioInputMode: String = "IMAGE",
    val studioNoteText: String = "rudietaPRINT Note\n• Item 1\n• Item 2\n• Done!",
    val historyRetentionHours: Int = 168, // Default: 7 days (0 = Never, 1, 24, 168, 720)
    val appLanguage: String = "en",
    val themeMode: String = "SYSTEM"
)

interface DataRepository {
    val preferences: StateFlow<PrinterPreferences>
    fun saveSelectedPrinter(name: String, address: String, modelKey: String, profileKey: String)
    fun setDarkness(darkness: Int)
    fun setContrast(contrast: Int)
    fun setInvertColors(enabled: Boolean)
    fun setDitherMode(mode: String)
    fun setPostPrintFeedLines(lines: Int)
    fun setFirmwareTextMode(enabled: Boolean)
    fun setRotate90(enabled: Boolean)
    fun setAutoRotatePhotos(enabled: Boolean)
    fun setTrimSideMargins(enabled: Boolean)
    fun setTrimVerticalMargins(enabled: Boolean)
    fun setStudioInputMode(mode: String)
    fun setStudioNoteText(text: String)
    fun setHistoryRetentionHours(hours: Int)
    fun setLanguage(lang: String)
    fun setThemeMode(mode: String)
}

class AppDataRepository(context: Context) : DataRepository {
    private val prefs: SharedPreferences = context.getSharedPreferences("rudieta_prefs", Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(loadPreferences())
    override val preferences: StateFlow<PrinterPreferences> = _preferences.asStateFlow()

    private fun loadPreferences(): PrinterPreferences {
        if (!prefs.getBoolean("dither_migrated_v2", false)) {
            prefs.edit().putString("dither_mode", "ATKINSON").putBoolean("dither_migrated_v2", true).apply()
        }

        return PrinterPreferences(
            selectedPrinterAddress = prefs.getString("printer_address", null),
            selectedPrinterName = prefs.getString("printer_name", null),
            selectedModelKey = prefs.getString("model_key", null),
            selectedProfileKey = prefs.getString("profile_key", null),
            darkness = prefs.getInt("darkness", 2),
            contrast = prefs.getInt("contrast", 0),
            invertColors = prefs.getBoolean("invert_colors", false),
            ditherMode = prefs.getString("dither_mode", "ATKINSON") ?: "ATKINSON",
            postPrintFeedLines = prefs.getInt("feed_lines", 3),
            firmwareTextMode = prefs.getBoolean("firmware_text_mode", false),
            rotate90 = prefs.getBoolean("rotate_90", false),
            autoRotatePhotos = prefs.getBoolean("auto_rotate_photos", true),
            trimSideMargins = prefs.getBoolean("trim_side_margins", true),
            trimVerticalMargins = prefs.getBoolean("trim_vertical_margins", true),
            studioInputMode = prefs.getString("studio_input_mode", "IMAGE") ?: "IMAGE",
            studioNoteText = prefs.getString("studio_note_text", "rudietaPRINT Note\n• Item 1\n• Item 2\n• Done!") ?: "rudietaPRINT Note\n• Item 1\n• Item 2\n• Done!",
            historyRetentionHours = prefs.getInt("history_retention_hours", 168),
            appLanguage = prefs.getString("app_language", "en") ?: "en",
            themeMode = prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM"
        )
    }

    override fun saveSelectedPrinter(name: String, address: String, modelKey: String, profileKey: String) {
        prefs.edit()
            .putString("printer_name", name)
            .putString("printer_address", address)
            .putString("model_key", modelKey)
            .putString("profile_key", profileKey)
            .apply()
        _preferences.value = loadPreferences()
    }

    override fun setDarkness(darkness: Int) {
        prefs.edit().putInt("darkness", darkness).apply()
        _preferences.value = loadPreferences()
    }

    override fun setContrast(contrast: Int) {
        prefs.edit().putInt("contrast", contrast).apply()
        _preferences.value = loadPreferences()
    }

    override fun setInvertColors(enabled: Boolean) {
        prefs.edit().putBoolean("invert_colors", enabled).apply()
        _preferences.value = loadPreferences()
    }

    override fun setDitherMode(mode: String) {
        prefs.edit().putString("dither_mode", mode).apply()
        _preferences.value = loadPreferences()
    }

    override fun setPostPrintFeedLines(lines: Int) {
        prefs.edit().putInt("feed_lines", lines).apply()
        _preferences.value = loadPreferences()
    }

    override fun setFirmwareTextMode(enabled: Boolean) {
        prefs.edit().putBoolean("firmware_text_mode", enabled).apply()
        _preferences.value = loadPreferences()
    }

    override fun setRotate90(enabled: Boolean) {
        prefs.edit().putBoolean("rotate_90", enabled).apply()
        _preferences.value = loadPreferences()
    }

    override fun setAutoRotatePhotos(enabled: Boolean) {
        prefs.edit().putBoolean("auto_rotate_photos", enabled).apply()
        _preferences.value = loadPreferences()
    }

    override fun setTrimSideMargins(enabled: Boolean) {
        prefs.edit().putBoolean("trim_side_margins", enabled).apply()
        _preferences.value = loadPreferences()
    }

    override fun setTrimVerticalMargins(enabled: Boolean) {
        prefs.edit().putBoolean("trim_vertical_margins", enabled).apply()
        _preferences.value = loadPreferences()
    }

    override fun setStudioInputMode(mode: String) {
        prefs.edit().putString("studio_input_mode", mode).apply()
        _preferences.value = loadPreferences()
    }

    override fun setStudioNoteText(text: String) {
        prefs.edit().putString("studio_note_text", text).apply()
        _preferences.value = loadPreferences()
    }

    override fun setHistoryRetentionHours(hours: Int) {
        prefs.edit().putInt("history_retention_hours", hours).apply()
        _preferences.value = loadPreferences()
    }

    override fun setLanguage(lang: String) {
        prefs.edit().putString("app_language", lang).apply()
        _preferences.value = loadPreferences()
    }

    override fun setThemeMode(mode: String) {
        prefs.edit().putString("theme_mode", mode).apply()
        _preferences.value = loadPreferences()
    }

    companion object {
        @Volatile
        private var instance: AppDataRepository? = null

        fun getInstance(context: Context): AppDataRepository {
            return instance ?: synchronized(this) {
                instance ?: AppDataRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
