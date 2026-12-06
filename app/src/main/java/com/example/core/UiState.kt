package com.example.core

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(
        val text: String,
        val mapSources: List<GroundedPlaceAttribution> = emptyList(),
        val modelLabel: String = "",
    ) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

data class GroundedPlaceAttribution(
    val title: String,
    val uri: String,
    val placeId: String = "",
)
