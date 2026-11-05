package app.carchi.core.data.repository

import android.content.Context
import app.carchi.core.data.worker.isChannelBlocked
import app.carchi.core.data.worker.openChannelSettings
import app.carchi.core.data.worker.scheduleReminders
import app.carchi.core.data.worker.sendTestNotification
import app.carchi.core.domain.model.ReminderPrefs
import app.carchi.core.domain.repository.ReminderRepository

class ReminderRepositoryImpl(private val context: Context) : ReminderRepository {
    override fun scheduleReminders(prefs: ReminderPrefs, update: Boolean) {
        scheduleReminders(context, prefs, update)
    }

    override fun sendTestNotification() {
        sendTestNotification(context)
    }

    override fun isChannelBlocked(): Boolean = isChannelBlocked(context)

    override fun openChannelSettings() {
        openChannelSettings(context)
    }
}
