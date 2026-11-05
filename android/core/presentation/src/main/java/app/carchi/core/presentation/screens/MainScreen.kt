@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.carchi.core.presentation.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import app.carchi.core.domain.model.Catalog
import app.carchi.core.domain.model.displayName
import app.carchi.core.domain.model.rowsFor
import app.carchi.core.presentation.mvi.MainUiAction
import app.carchi.core.presentation.mvi.MainUiEffect
import app.carchi.core.presentation.mvi.MainUiState
import app.carchi.core.presentation.mvi.Sheet
import app.carchi.core.presentation.sheets.AddRecordSheet
import app.carchi.core.presentation.sheets.DoneSheet
import app.carchi.core.presentation.sheets.FixSheet
import app.carchi.core.presentation.sheets.IntervalSheet
import app.carchi.core.presentation.sheets.KmSheet
import app.carchi.core.presentation.sheets.PartSheet
import app.carchi.core.presentation.sheets.ReminderSheet
import app.carchi.core.presentation.viewmodel.MainViewModel
import app.carchi.core.ui.jalali.fa
import app.carchi.core.ui.theme.Bg
import app.carchi.core.ui.theme.CarchiTheme

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        uri?.let { targetUri ->
            context.contentResolver.openOutputStream(targetUri)?.let { outputStream ->
                viewModel.onAction(MainUiAction.ProcessExport(outputStream))
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let { targetUri ->
            val jsonText = runCatching {
                context.contentResolver.openInputStream(targetUri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            jsonText?.let { viewModel.onAction(MainUiAction.ProcessImport(it)) }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is MainUiEffect.ShowToast -> {
                    Toast.makeText(
                        context,
                        effect.message,
                        if (effect.isLong) Toast.LENGTH_LONG else Toast.LENGTH_SHORT,
                    ).show()
                }

                MainUiEffect.LaunchExportPicker -> {
                    exportLauncher.launch("carchi-backup.json")
                }

                MainUiEffect.LaunchImportPicker -> {
                    importLauncher.launch(arrayOf("application/json", "*/*"))
                }
            }
        }
    }

    MainContent(
        state = uiState,
        onAction = viewModel::onAction,
    )
}

@Composable
fun MainContent(
    state: MainUiState,
    onAction: (MainUiAction) -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        CarchiTheme {
            Surface(Modifier.fillMaxSize(), color = Bg) {
                val car = state.appState.car
                if (car == null) {
                    if (state.isReadOnly) {
                        RecoveryScreen {
                            onAction(MainUiAction.RecoveryStartFresh)
                        }
                    } else {
                        OnboardingScreen(state.catalog) { chosen ->
                            onAction(MainUiAction.SaveCar(chosen))
                        }
                    }
                } else {
                    DashboardScreen(
                        state = state,
                        onAction = onAction,
                    )
                }

                val sheet = state.activeSheet
                if (sheet != null) {
                    ModalBottomSheet(
                        onDismissRequest = { onAction(MainUiAction.DismissSheet) },
                        containerColor = Color.White,
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    ) {
                        when (sheet) {
                            Sheet.Km -> KmSheet(
                                currentKm = car?.km ?: 0,
                                onSave = { value -> onAction(MainUiAction.SaveKm(value)) },
                            )

                            is Sheet.Part -> {
                                val model = state.catalog.model(car?.modelId)
                                PartSheet(
                                    row = rowsFor(state.appState, state.catalog).firstOrNull { it.part.id == sheet.id },
                                    override = car?.let {
                                        state.appState.overrides[Catalog.key(it.modelId, sheet.id)]
                                    },
                                    official = model?.official(sheet.id),
                                    manualUrl = model?.manualUrl,
                                    manualTitle = model?.manualTitle,
                                    onDone = { onAction(MainUiAction.OpenSheet(Sheet.Done(sheet.id))) },
                                    onAddRecord = { onAction(MainUiAction.OpenSheet(Sheet.AddRecord(sheet.id))) },
                                    onFix = { onAction(MainUiAction.OpenSheet(Sheet.Fix(sheet.id))) },
                                    onInterval = { onAction(MainUiAction.OpenSheet(Sheet.Interval(sheet.id))) },
                                )
                            }

                            is Sheet.Done -> DoneSheet(
                                currentKm = car?.km ?: 0,
                                onSave = { km, cost -> onAction(MainUiAction.SaveDone(sheet.id, km, cost)) },
                            )

                            is Sheet.AddRecord -> AddRecordSheet(
                                parts = rowsFor(state.appState, state.catalog).map { it.part },
                                initialPartId = sheet.partId,
                                currentKm = car?.km ?: 0,
                                onSave = { draft -> onAction(MainUiAction.SaveAddRecord(draft)) },
                            )

                            is Sheet.Fix -> FixSheet(
                                baseKm = state.appState.services[sheet.id]?.km ?: (car?.km ?: 0),
                                maxKm = car?.km ?: 0,
                                onSave = { km -> onAction(MainUiAction.SaveFix(sheet.id, km)) },
                            )

                            is Sheet.Interval -> {
                                val part = state.catalog.part(sheet.id)
                                if (part != null) {
                                    IntervalSheet(
                                        part = part,
                                        override = car?.let {
                                            state.appState.overrides[Catalog.key(it.modelId, sheet.id)]
                                        },
                                        onSave = { km, months -> onAction(MainUiAction.SaveInterval(sheet.id, km, months)) },
                                        onReset = { onAction(MainUiAction.ResetInterval(sheet.id)) },
                                    )
                                }
                            }

                            Sheet.Reminder -> ReminderSheet(
                                prefs = state.appState.reminders,
                                parts = state.catalog.parts,
                                onChange = { onAction(MainUiAction.UpdateReminders(it)) },
                                onTest = { onAction(MainUiAction.SendTestNotification) },
                            )
                        }
                    }
                }

                state.pendingImport?.let { incoming ->
                    val incomingCar = incoming.car
                    val name = incomingCar?.displayName(state.catalog.model(incomingCar.modelId)).orEmpty()
                    AlertDialog(
                        onDismissRequest = { onAction(MainUiAction.DismissImport) },
                        title = { Text("جایگزینی داده‌ها؟") },
                        text = {
                            Text(
                                "داده فعلی با «$name» و " +
                                    "${incoming.events.size.fa()} رکورد تاریخچه جایگزین می‌شود. " +
                                    "نسخه فعلی در بکاپ می‌ماند.",
                                fontSize = 13.sp,
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = { onAction(MainUiAction.ConfirmImport) }) {
                                Text("بازیابی")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { onAction(MainUiAction.DismissImport) }) {
                                Text("لغو")
                            }
                        },
                    )
                }
            }
        }
    }
}
