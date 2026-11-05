package app.carchi.core.domain.repository

import app.carchi.core.domain.model.AppState

interface CarRepository {
    fun loadAppState(): AppState
    fun saveAppState(state: AppState): Boolean
    fun encodeState(state: AppState): String
    fun decodeState(text: String): AppState?
    fun normalizeState(state: AppState): AppState
    fun clearData()
    fun isReadOnly(): Boolean
    fun wasMigrated(): Boolean
    fun markNotified(key: String, at: Long)
}
