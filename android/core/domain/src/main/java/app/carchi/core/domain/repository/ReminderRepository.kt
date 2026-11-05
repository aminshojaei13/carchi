package app.carchi.core.domain.repository

import app.carchi.core.domain.model.ReminderPrefs

interface ReminderRepository {
    fun scheduleReminders(prefs: ReminderPrefs, update: Boolean = false)
    fun sendTestNotification()
    fun isChannelBlocked(): Boolean
    fun openChannelSettings()
}
