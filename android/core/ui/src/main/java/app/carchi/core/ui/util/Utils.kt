package app.carchi.core.ui.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import app.carchi.core.domain.model.Row
import app.carchi.core.ui.jalali.fa
import app.carchi.core.ui.jalali.persianDigits

/** کلید جست‌وجوی فارسی: ی/ك عربی، نیم‌فاصله و ارقام را یکدست می‌کند. */
fun searchKey(text: String): String {
    val normalized = buildString {
        for (ch in text) {
            when (ch) {
                'ي' -> append('ی')
                'ك' -> append('ک')
                '\u200c', '\u200f' -> append(' ')
                in '۰'..'۹' -> append('0' + (ch - '۰'))
                else -> append(ch)
            }
        }
    }
    return normalized.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
}

fun timeText(hour: Int, minute: Int): String =
    "${hour.fa()}:${minute.toString().padStart(2, '0').persianDigits()}"

fun hasNotificationPermission(context: Context): Boolean {
    return Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
}

fun openNotificationSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

fun openManual(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, url.toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }.onFailure {
        Toast.makeText(context, "مرورگر باز نشد", Toast.LENGTH_SHORT).show()
    }
}

fun Row.remainingText(): String {
    val rKm = remKm
    val rDays = remDays
    return when {
        rKm != null && rKm > 0 && rDays != null && rDays > 0 ->
            "${rKm.fa()} کیلومتر یا ${rDays.fa()} روز مانده"
        rKm != null && rKm <= 0 && (rDays == null || rDays > 0) ->
            "${(-rKm).fa()} کیلومتر گذشته"
        rDays != null && rDays <= 0 -> "${(-rDays).fa()} روز گذشته"
        rKm != null -> "${rKm.fa()} کیلومتر مانده"
        rDays != null -> "${rDays.fa()} روز مانده"
        else -> "بدون بازه"
    }
}

/** متن کوتاه برای اعلان. */
fun Row.shortText(): String {
    val rKm = remKm
    val rDays = remDays
    return when {
        rKm != null && rKm <= 0 -> "${(-rKm).fa()} کیلومتر گذشته"
        rDays != null && rDays <= 0 -> "${(-rDays).fa()} روز گذشته"
        rKm != null -> "${rKm.fa()} کیلومتر مانده"
        rDays != null -> "${rDays.fa()} روز مانده"
        else -> "بدون بازه"
    }
}

/** نمایش خوانا برای بازه؛ months = 0 یعنی بدون سقف زمانی. */
fun intervalText(km: Int, months: Int): String = when {
    km > 0 && months > 0 -> "${km.fa()} کیلومتر یا ${months.fa()} ماه"
    km > 0 -> "${km.fa()} کیلومتر (بدون محدودیت زمانی)"
    months > 0 -> "هر ${months.fa()} ماه"
    else -> "بدون بازه مشخص"
}
