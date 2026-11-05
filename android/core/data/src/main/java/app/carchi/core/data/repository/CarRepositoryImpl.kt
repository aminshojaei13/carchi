package app.carchi.core.data.repository

import android.content.Context
import app.carchi.core.data.store.Store
import app.carchi.core.domain.model.AppState
import app.carchi.core.domain.repository.CarRepository

class CarRepositoryImpl(context: Context) : CarRepository {
    private val store = Store(context)

    override fun loadAppState(): AppState = store.load()

    override fun saveAppState(state: AppState): Boolean = store.save(state)

    override fun encodeState(state: AppState): String = store.encode(state)

    override fun decodeState(text: String): AppState? = store.decode(text)

    override fun normalizeState(state: AppState): AppState = store.normalize(state)

    override fun clearData() = store.clear()

    override fun isReadOnly(): Boolean = store.readOnly

    override fun wasMigrated(): Boolean = store.migrated

    override fun markNotified(key: String, at: Long) = store.markNotified(key, at)
}
