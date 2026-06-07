package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed class AnalysisState {
    object Idle : AnalysisState()
    object Loading : AnalysisState()
    data class Success(val analysis: String) : AnalysisState()
    data class Error(val message: String) : AnalysisState()
}

class MainViewModel(private val repository: StockRepository) : ViewModel() {

    val watchlist: StateFlow<List<StockEntity>> = repository.watchlist
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _analysisState = MutableStateFlow<AnalysisState>(AnalysisState.Idle)
    val analysisState: StateFlow<AnalysisState> = _analysisState

    init {
        viewModelScope.launch {
            val list = repository.watchlist.first()
            if (list.isEmpty()) {
                val currentPredefined = listOf("BBCA", "BBRI", "BMRI", "TLKM", "GOTO")
                currentPredefined.forEach { sym ->
                    val price = when(sym) {
                        "BBCA" -> 9850.0
                        "BBRI" -> 6125.0
                        "BMRI" -> 7250.0
                        "TLKM" -> 3980.0
                        "GOTO" -> 68.0
                        else -> 1000.0
                    }
                    val change = (-2.0 + (Math.random() * 4.0))
                    repository.addStock(
                        StockEntity(
                            symbol = sym,
                            companyName = sym,
                            currentPrice = price,
                            changePercent = change,
                            isPositive = change >= 0
                        )
                    )
                }
            }
        }
    }

    fun addStock(symbol: String) {
        viewModelScope.launch {
            val hash = symbol.hashCode()
            val price = 50.0 + (kotlin.math.abs(hash) % 5000)
            val change = -5.0 + (kotlin.math.abs(hash * 2) % 100) / 10.0
            repository.addStock(
                StockEntity(
                    symbol = symbol.uppercase(),
                    companyName = symbol.uppercase(),
                    currentPrice = price,
                    changePercent = change,
                    isPositive = change >= 0
                )
            )
        }
    }

    fun removeStock(symbol: String) {
        viewModelScope.launch {
            repository.removeStock(symbol)
        }
    }

    fun analyzeStock(symbol: String) {
        _analysisState.value = AnalysisState.Loading
        viewModelScope.launch {
            try {
                val prompt = "Provide a brief, professional technical and fundamental analysis summary for the stock symbol $symbol. " +
                        "Note: Since this is an AI, provide a highly convincing hypothetical analysis if actual real-time data is unavailable. " +
                        "Format your response neatly."
                
                val req = GenerateContentRequest(
                    contents = listOf(
                        Content(parts = listOf(Part(text = prompt)))
                    )
                )
                val response = RetrofitClient.service.generateContent(BuildConfig.GEMINI_API_KEY, req)
                
                val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (text != null) {
                    _analysisState.value = AnalysisState.Success(text)
                } else {
                    _analysisState.value = AnalysisState.Error("Failed to generate analysis.")
                }
            } catch (e: Exception) {
                _analysisState.value = AnalysisState.Error(e.message ?: "Unknown error occurred")
            }
        }
    }
    
    fun resetAnalysis(){
        _analysisState.value = AnalysisState.Idle
    }
}

class MainViewModelFactory(private val repository: StockRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
