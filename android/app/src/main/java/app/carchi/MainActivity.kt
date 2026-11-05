package app.carchi

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import app.carchi.core.data.repository.CarRepositoryImpl
import app.carchi.core.data.repository.CatalogRepositoryImpl
import app.carchi.core.data.repository.ReminderRepositoryImpl
import app.carchi.core.data.worker.ReminderWorker
import app.carchi.core.data.worker.scheduleReminders
import app.carchi.core.presentation.screens.MainScreen
import app.carchi.core.presentation.viewmodel.MainViewModel
import app.carchi.core.presentation.viewmodel.MainViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        val carRepository = CarRepositoryImpl(applicationContext)
        val catalogRepository = CatalogRepositoryImpl(applicationContext)
        val reminderRepository = ReminderRepositoryImpl(applicationContext)

        val factory = MainViewModelFactory(
            carRepository = carRepository,
            catalogRepository = catalogRepository,
            reminderRepository = reminderRepository,
        )

        val viewModel by viewModels<MainViewModel> { factory }

        val appState = carRepository.loadAppState()
        scheduleReminders(applicationContext, appState.reminders)

        if (intent?.getBooleanExtra("run_reminder_now", false) == true) {
            WorkManager.getInstance(applicationContext)
                .enqueue(OneTimeWorkRequestBuilder<ReminderWorker>().build())
        }

        setContent {
            MainScreen(viewModel = viewModel)
        }
    }
}
