package com.example.timiniprintservice.ui.main

import com.example.timiniprintservice.data.DataRepository
import com.example.timiniprintservice.data.PrinterPreferences
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class MainScreenViewModelTest {
    @Test
    fun uiState_initiallyLoaded() = runTest {
        val viewModel = MainScreenViewModel(FakeDataRepository())
        val state = viewModel.uiState.first()
        assertTrue(state is MainScreenUiState.Success)
        val success = state as MainScreenUiState.Success
        assertEquals(3, success.preferences.darkness)
    }
}

private class FakeDataRepository : DataRepository {
    private val _prefs = MutableStateFlow(PrinterPreferences(darkness = 3))
    override val preferences: StateFlow<PrinterPreferences> = _prefs.asStateFlow()

    override fun saveSelectedPrinter(name: String, address: String, modelKey: String, profileKey: String) {}
    override fun setDarkness(darkness: Int) {}
    override fun setContrast(contrast: Int) {}
    override fun setInvertColors(enabled: Boolean) {}
    override fun setDitherMode(mode: String) {}
    override fun setPostPrintFeedLines(lines: Int) {}
    override fun setFirmwareTextMode(enabled: Boolean) {}
    override fun setRotate90(enabled: Boolean) {}
    override fun setAutoRotatePhotos(enabled: Boolean) {}
    override fun setTrimSideMargins(enabled: Boolean) {}
    override fun setTrimVerticalMargins(enabled: Boolean) {}
    override fun setStudioInputMode(mode: String) {}
    override fun setStudioNoteText(text: String) {}
    override fun setHistoryRetentionHours(hours: Int) {}
    override fun setLanguage(lang: String) {}
    override fun setThemeMode(mode: String) {}
}

