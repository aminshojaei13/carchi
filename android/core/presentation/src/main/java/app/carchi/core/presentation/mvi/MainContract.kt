package app.carchi.core.presentation.mvi

import app.carchi.core.domain.model.AppState
import app.carchi.core.domain.model.Car
import app.carchi.core.domain.model.Catalog
import app.carchi.core.domain.model.ReminderPrefs
import app.carchi.core.domain.usecase.ManualRecordDraft

sealed interface Sheet {
    object Km : Sheet
    data class Part(val id: String) : Sheet
    data class Done(val id: String) : Sheet
    data class AddRecord(val partId: String? = null) : Sheet
    data class Fix(val id: String) : Sheet
    data class Interval(val id: String) : Sheet
    object Reminder : Sheet
}

data class MainUiState(
    val appState: AppState = AppState(),
    val catalog: Catalog = Catalog(1, emptyList(), emptyList()),
    val isReadOnly: Boolean = false,
    val selectedTab: Int = 0,
    val activeSheet: Sheet? = null,
    val pendingImport: AppState? = null,
    val isLoading: Boolean = false,
)

sealed interface MainUiAction {
    data class SelectTab(val tab: Int) : MainUiAction
    data class OpenSheet(val sheet: Sheet) : MainUiAction
    object DismissSheet : MainUiAction

    data class SaveCar(val chosenCar: Car) : MainUiAction
    data class SaveKm(val newKm: Int) : MainUiAction
    data class SaveDone(val partId: String, val km: Int, val cost: Int) : MainUiAction
    data class SaveAddRecord(val draft: ManualRecordDraft) : MainUiAction
    data class SaveFix(val partId: String, val km: Int) : MainUiAction
    data class SaveInterval(val partId: String, val km: Int, val months: Int) : MainUiAction
    data class ResetInterval(val partId: String) : MainUiAction

    data class UpdateReminders(val prefs: ReminderPrefs) : MainUiAction
    object SendTestNotification : MainUiAction

    object RequestExport : MainUiAction
    data class ProcessExport(val outputStream: java.io.OutputStream) : MainUiAction
    object RequestImport : MainUiAction
    data class ProcessImport(val jsonText: String) : MainUiAction
    object ConfirmImport : MainUiAction
    object DismissImport : MainUiAction

    object ResetDataConfirmed : MainUiAction
    object RecoveryStartFresh : MainUiAction
}

sealed interface MainUiEffect {
    data class ShowToast(val message: String, val isLong: Boolean = false) : MainUiEffect
    object LaunchExportPicker : MainUiEffect
    object LaunchImportPicker : MainUiEffect
}
