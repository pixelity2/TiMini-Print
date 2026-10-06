package com.example.timiniprintservice.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timiniprintservice.data.DataRepository
import com.example.timiniprintservice.data.PrinterPreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class MainScreenViewModel(dataRepository: DataRepository) : ViewModel() {
    val uiState: StateFlow<MainScreenUiState> =
        dataRepository.preferences
            .map<PrinterPreferences, MainScreenUiState> { MainScreenUiState.Success(it) }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                MainScreenUiState.Success(dataRepository.preferences.value)
            )
}

sealed interface MainScreenUiState {
    data class Success(val preferences: PrinterPreferences) : MainScreenUiState
    data class Error(val throwable: Throwable) : MainScreenUiState
}
