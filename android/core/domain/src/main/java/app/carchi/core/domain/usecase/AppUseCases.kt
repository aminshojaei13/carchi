package app.carchi.core.domain.usecase

import app.carchi.core.domain.model.AppState
import app.carchi.core.domain.model.Car
import app.carchi.core.domain.model.Catalog
import app.carchi.core.domain.model.Event
import app.carchi.core.domain.model.IntervalOverride
import app.carchi.core.domain.model.ReminderPrefs
import app.carchi.core.domain.model.Service
import app.carchi.core.domain.model.alignCatalog
import app.carchi.core.domain.model.newEventId
import app.carchi.core.domain.repository.CarRepository
import app.carchi.core.domain.repository.CatalogRepository
import app.carchi.core.domain.repository.ReminderRepository

class GetInitialStateUseCase(
    private val carRepository: CarRepository,
    private val catalogRepository: CatalogRepository,
) {
    operator fun invoke(): Pair<AppState, Boolean> {
        val catalog = catalogRepository.getCatalog()
        val loaded = carRepository.loadAppState()
        val aligned = alignCatalog(loaded, catalog)
        if (aligned != loaded || carRepository.wasMigrated()) {
            carRepository.saveAppState(aligned)
        }
        return Pair(aligned, carRepository.isReadOnly())
    }
}

class SaveCarUseCase(
    private val carRepository: CarRepository,
    private val catalogRepository: CatalogRepository,
) {
    operator fun invoke(chosenCar: Car): AppState? {
        val catalog = catalogRepository.getCatalog()
        val now = System.currentTimeMillis()
        val newState = AppState(
            car = chosenCar,
            services = catalog.parts.associate { it.id to Service(chosenCar.km, now) },
            events = emptyList(),
            catalogVersion = catalog.version,
        )
        return if (carRepository.saveAppState(newState)) newState else null
    }
}

class UpdateKmUseCase(
    private val carRepository: CarRepository,
) {
    operator fun invoke(currentState: AppState, newKm: Int): AppState? {
        val car = currentState.car ?: return null
        val next = currentState.copy(car = car.copy(km = newKm))
        return if (carRepository.saveAppState(next)) next else null
    }
}

class MarkPartDoneUseCase(
    private val carRepository: CarRepository,
) {
    operator fun invoke(currentState: AppState, partId: String, km: Int, cost: Int): AppState? {
        val car = currentState.car ?: return null
        val now = System.currentTimeMillis()
        val next = currentState.copy(
            car = car.copy(km = maxOf(car.km, km)),
            services = currentState.services + (partId to Service(km, now)),
            events = currentState.events + Event(
                partId = partId,
                km = km,
                date = now,
                cost = cost,
                type = "done",
                id = newEventId(),
            ),
        )
        return if (carRepository.saveAppState(next)) next else null
    }
}

data class ManualRecordDraft(
    val partId: String?,
    val title: String?,
    val km: Int,
    val date: Long,
    val cost: Int,
    val note: String?,
    val markAsLast: Boolean,
)

class AddRecordUseCase(
    private val carRepository: CarRepository,
) {
    operator fun invoke(currentState: AppState, draft: ManualRecordDraft): AppState? {
        val car = currentState.car ?: return null
        var services = currentState.services
        val pid = draft.partId
        if (draft.markAsLast && pid != null) {
            val existing = services[pid]
            if (existing == null || draft.date >= existing.date) {
                services = services + (pid to Service(draft.km, draft.date))
            }
        }
        val next = currentState.copy(
            car = car.copy(km = maxOf(car.km, draft.km)),
            services = services,
            events = currentState.events + Event(
                partId = pid,
                km = draft.km,
                date = draft.date,
                cost = draft.cost,
                type = "manual",
                id = newEventId(),
                title = draft.title,
                note = draft.note,
            ),
        )
        return if (carRepository.saveAppState(next)) next else null
    }
}

class FixPartUseCase(
    private val carRepository: CarRepository,
) {
    operator fun invoke(currentState: AppState, partId: String, km: Int): AppState? {
        val now = System.currentTimeMillis()
        val next = currentState.copy(
            services = currentState.services + (partId to Service(km, now)),
            events = currentState.events + Event(
                partId = partId,
                km = km,
                date = now,
                type = "fix",
                id = newEventId(),
            ),
        )
        return if (carRepository.saveAppState(next)) next else null
    }
}

class UpdateIntervalUseCase(
    private val carRepository: CarRepository,
) {
    fun saveOverride(currentState: AppState, partId: String, km: Int, months: Int): AppState? {
        val car = currentState.car ?: return null
        val key = Catalog.key(car.modelId, partId)
        val next = currentState.copy(
            overrides = currentState.overrides + (
                key to IntervalOverride(
                    km = km,
                    months = months,
                    updatedAt = System.currentTimeMillis(),
                )
                ),
        )
        return if (carRepository.saveAppState(next)) next else null
    }

    fun resetOverride(currentState: AppState, partId: String): AppState? {
        val car = currentState.car ?: return null
        val key = Catalog.key(car.modelId, partId)
        val next = currentState.copy(overrides = currentState.overrides - key)
        return if (carRepository.saveAppState(next)) next else null
    }
}

class UpdateRemindersUseCase(
    private val carRepository: CarRepository,
    private val reminderRepository: ReminderRepository,
) {
    operator fun invoke(currentState: AppState, nextPrefs: ReminderPrefs): AppState? {
        val scheduleChanged = nextPrefs.enabled != currentState.reminders.enabled ||
            nextPrefs.hour != currentState.reminders.hour ||
            nextPrefs.minute != currentState.reminders.minute
        val nextState = currentState.copy(
            reminders = nextPrefs,
            lastNotified = if (scheduleChanged) emptyMap() else currentState.lastNotified,
        )
        val ok = carRepository.saveAppState(nextState)
        if (ok) {
            reminderRepository.scheduleReminders(nextPrefs, update = true)
        }
        return if (ok) nextState else null
    }
}

class ResetDataUseCase(
    private val carRepository: CarRepository,
    private val reminderRepository: ReminderRepository,
) {
    operator fun invoke(): AppState {
        carRepository.clearData()
        val emptyState = AppState()
        carRepository.saveAppState(emptyState)
        reminderRepository.scheduleReminders(ReminderPrefs(), update = true)
        return emptyState
    }
}
