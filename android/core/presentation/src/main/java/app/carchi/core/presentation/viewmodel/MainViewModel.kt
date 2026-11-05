package app.carchi.core.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.carchi.core.domain.model.CURRENT_SCHEMA
import app.carchi.core.domain.model.alignCatalog
import app.carchi.core.domain.repository.CarRepository
import app.carchi.core.domain.repository.CatalogRepository
import app.carchi.core.domain.repository.ReminderRepository
import app.carchi.core.domain.usecase.AddRecordUseCase
import app.carchi.core.domain.usecase.FixPartUseCase
import app.carchi.core.domain.usecase.GetInitialStateUseCase
import app.carchi.core.domain.usecase.MarkPartDoneUseCase
import app.carchi.core.domain.usecase.ResetDataUseCase
import app.carchi.core.domain.usecase.SaveCarUseCase
import app.carchi.core.domain.usecase.UpdateIntervalUseCase
import app.carchi.core.domain.usecase.UpdateKmUseCase
import app.carchi.core.domain.usecase.UpdateRemindersUseCase
import app.carchi.core.presentation.mvi.MainUiAction
import app.carchi.core.presentation.mvi.MainUiEffect
import app.carchi.core.presentation.mvi.MainUiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(
    private val getInitialStateUseCase: GetInitialStateUseCase,
    private val saveCarUseCase: SaveCarUseCase,
    private val updateKmUseCase: UpdateKmUseCase,
    private val markPartDoneUseCase: MarkPartDoneUseCase,
    private val addRecordUseCase: AddRecordUseCase,
    private val fixPartUseCase: FixPartUseCase,
    private val updateIntervalUseCase: UpdateIntervalUseCase,
    private val updateRemindersUseCase: UpdateRemindersUseCase,
    private val resetDataUseCase: ResetDataUseCase,
    private val carRepository: CarRepository,
    private val catalogRepository: CatalogRepository,
    private val reminderRepository: ReminderRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _effectChannel = Channel<MainUiEffect>(Channel.BUFFERED)
    val effect = _effectChannel.receiveAsFlow()

    init {
        loadData()
    }

    private fun loadData() {
        val catalog = catalogRepository.getCatalog()
        val (state, readOnly) = getInitialStateUseCase()
        _uiState.update {
            it.copy(
                appState = state,
                catalog = catalog,
                isReadOnly = readOnly,
            )
        }
    }

    fun onAction(action: MainUiAction) {
        when (action) {
            is MainUiAction.SelectTab -> {
                _uiState.update { it.copy(selectedTab = action.tab) }
            }

            is MainUiAction.OpenSheet -> {
                _uiState.update { it.copy(activeSheet = action.sheet) }
            }

            MainUiAction.DismissSheet -> {
                _uiState.update { it.copy(activeSheet = null) }
            }

            is MainUiAction.SaveCar -> {
                val newState = saveCarUseCase(action.chosenCar)
                if (newState != null) {
                    _uiState.update { it.copy(appState = newState) }
                } else {
                    emitEffect(MainUiEffect.ShowToast("ذخیره نشد"))
                }
            }

            is MainUiAction.SaveKm -> {
                val currentState = _uiState.value.appState
                val nextState = updateKmUseCase(currentState, action.newKm)
                if (nextState != null) {
                    _uiState.update { it.copy(appState = nextState, activeSheet = null) }
                } else {
                    emitEffect(MainUiEffect.ShowToast("ذخیره نشد"))
                }
            }

            is MainUiAction.SaveDone -> {
                val currentState = _uiState.value.appState
                val nextState = markPartDoneUseCase(currentState, action.partId, action.km, action.cost)
                if (nextState != null) {
                    _uiState.update {
                        it.copy(appState = nextState, activeSheet = null, selectedTab = 0)
                    }
                } else {
                    emitEffect(MainUiEffect.ShowToast("ذخیره نشد"))
                }
            }

            is MainUiAction.SaveAddRecord -> {
                val currentState = _uiState.value.appState
                val nextState = addRecordUseCase(currentState, action.draft)
                if (nextState != null) {
                    _uiState.update {
                        it.copy(appState = nextState, activeSheet = null, selectedTab = 1)
                    }
                } else {
                    emitEffect(MainUiEffect.ShowToast("ذخیره نشد"))
                }
            }

            is MainUiAction.SaveFix -> {
                val currentState = _uiState.value.appState
                val nextState = fixPartUseCase(currentState, action.partId, action.km)
                if (nextState != null) {
                    _uiState.update { it.copy(appState = nextState, activeSheet = null) }
                } else {
                    emitEffect(MainUiEffect.ShowToast("ذخیره نشد"))
                }
            }

            is MainUiAction.SaveInterval -> {
                val currentState = _uiState.value.appState
                val nextState = updateIntervalUseCase.saveOverride(
                    currentState, action.partId, action.km, action.months,
                )
                if (nextState != null) {
                    _uiState.update { it.copy(appState = nextState, activeSheet = null) }
                } else {
                    emitEffect(MainUiEffect.ShowToast("ذخیره نشد"))
                }
            }

            is MainUiAction.ResetInterval -> {
                val currentState = _uiState.value.appState
                val nextState = updateIntervalUseCase.resetOverride(currentState, action.partId)
                if (nextState != null) {
                    _uiState.update { it.copy(appState = nextState, activeSheet = null) }
                } else {
                    emitEffect(MainUiEffect.ShowToast("ذخیره نشد"))
                }
            }

            is MainUiAction.UpdateReminders -> {
                val currentState = _uiState.value.appState
                val nextState = updateRemindersUseCase(currentState, action.prefs)
                if (nextState != null) {
                    _uiState.update { it.copy(appState = nextState) }
                } else {
                    emitEffect(MainUiEffect.ShowToast("ذخیره نشد"))
                }
            }

            MainUiAction.SendTestNotification -> {
                reminderRepository.sendTestNotification()
            }

            MainUiAction.RequestExport -> {
                emitEffect(MainUiEffect.LaunchExportPicker)
            }

            is MainUiAction.ProcessExport -> {
                val state = _uiState.value.appState
                val text = carRepository.encodeState(state)
                val ok = runCatching {
                    action.outputStream.use { out ->
                        out.write(text.toByteArray(Charsets.UTF_8))
                    }
                }.isSuccess
                emitEffect(
                    MainUiEffect.ShowToast(
                        if (ok) "پشتیبان ذخیره شد" else "ذخیره نشد",
                    ),
                )
            }

            MainUiAction.RequestImport -> {
                emitEffect(MainUiEffect.LaunchImportPicker)
            }

            is MainUiAction.ProcessImport -> {
                val decoded = carRepository.decodeState(action.jsonText)
                val catalog = _uiState.value.catalog
                val imported = decoded
                    ?.takeIf { it.schema <= CURRENT_SCHEMA }
                    ?.let { alignCatalog(carRepository.normalizeState(it), catalog) }
                    ?.copy(lastNotified = emptyMap())

                when {
                    imported?.car == null -> {
                        emitEffect(
                            MainUiEffect.ShowToast(
                                "فایل معتبر یا متعلق به این نسخه نیست",
                                isLong = true,
                            ),
                        )
                    }

                    _uiState.value.isReadOnly -> {
                        emitEffect(MainUiEffect.ShowToast("ذخیره‌سازی قفل است"))
                    }

                    else -> {
                        _uiState.update { it.copy(pendingImport = imported) }
                    }
                }
            }

            MainUiAction.ConfirmImport -> {
                val incoming = _uiState.value.pendingImport
                if (incoming != null) {
                    if (carRepository.saveAppState(incoming)) {
                        reminderRepository.scheduleReminders(incoming.reminders, update = true)
                        _uiState.update {
                            it.copy(
                                appState = incoming,
                                pendingImport = null,
                                selectedTab = 0,
                            )
                        }
                        emitEffect(MainUiEffect.ShowToast("بازیابی شد"))
                    } else {
                        emitEffect(MainUiEffect.ShowToast("ذخیره نشد"))
                    }
                }
            }

            MainUiAction.DismissImport -> {
                _uiState.update { it.copy(pendingImport = null) }
            }

            MainUiAction.ResetDataConfirmed -> {
                val fresh = resetDataUseCase()
                _uiState.update {
                    it.copy(
                        appState = fresh,
                        selectedTab = 0,
                        activeSheet = null,
                    )
                }
            }

            MainUiAction.RecoveryStartFresh -> {
                carRepository.clearData()
                val fresh = carRepository.loadAppState()
                _uiState.update {
                    it.copy(
                        appState = fresh,
                        isReadOnly = false,
                    )
                }
            }
        }
    }

    private fun emitEffect(effect: MainUiEffect) {
        viewModelScope.launch {
            _effectChannel.send(effect)
        }
    }
}

class MainViewModelFactory(
    private val carRepository: CarRepository,
    private val catalogRepository: CatalogRepository,
    private val reminderRepository: ReminderRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val getInitialStateUseCase = GetInitialStateUseCase(carRepository, catalogRepository)
        val saveCarUseCase = SaveCarUseCase(carRepository, catalogRepository)
        val updateKmUseCase = UpdateKmUseCase(carRepository)
        val markPartDoneUseCase = MarkPartDoneUseCase(carRepository)
        val addRecordUseCase = AddRecordUseCase(carRepository)
        val fixPartUseCase = FixPartUseCase(carRepository)
        val updateIntervalUseCase = UpdateIntervalUseCase(carRepository)
        val updateRemindersUseCase = UpdateRemindersUseCase(carRepository, reminderRepository)
        val resetDataUseCase = ResetDataUseCase(carRepository, reminderRepository)

        return MainViewModel(
            getInitialStateUseCase = getInitialStateUseCase,
            saveCarUseCase = saveCarUseCase,
            updateKmUseCase = updateKmUseCase,
            markPartDoneUseCase = markPartDoneUseCase,
            addRecordUseCase = addRecordUseCase,
            fixPartUseCase = fixPartUseCase,
            updateIntervalUseCase = updateIntervalUseCase,
            updateRemindersUseCase = updateRemindersUseCase,
            resetDataUseCase = resetDataUseCase,
            carRepository = carRepository,
            catalogRepository = catalogRepository,
            reminderRepository = reminderRepository,
        ) as T
    }
}
