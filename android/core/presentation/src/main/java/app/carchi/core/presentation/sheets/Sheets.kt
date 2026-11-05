package app.carchi.core.presentation.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.carchi.core.domain.model.IntervalOverride
import app.carchi.core.domain.model.OfficialInterval
import app.carchi.core.domain.model.Part
import app.carchi.core.domain.model.ReminderPrefs
import app.carchi.core.domain.usecase.ManualRecordDraft
import app.carchi.core.ui.components.ActionTile
import app.carchi.core.ui.components.CarchiCard
import app.carchi.core.ui.components.InfoRow
import app.carchi.core.ui.components.NumberField
import app.carchi.core.ui.components.PickerField
import app.carchi.core.ui.components.PrimaryButton
import app.carchi.core.ui.components.SectionCard
import app.carchi.core.ui.components.SwitchRow
import app.carchi.core.ui.components.Tag
import app.carchi.core.ui.components.fieldColors
import app.carchi.core.ui.jalali.JALALI_MONTHS
import app.carchi.core.ui.jalali.daysInJalaliMonth
import app.carchi.core.ui.jalali.fa
import app.carchi.core.ui.jalali.faYear
import app.carchi.core.ui.jalali.jalali
import app.carchi.core.ui.jalali.jalaliToMillis
import app.carchi.core.ui.jalali.parseNumber
import app.carchi.core.ui.jalali.todayJalali
import app.carchi.core.ui.theme.Brand
import app.carchi.core.ui.theme.BrandSoft
import app.carchi.core.ui.theme.Ink
import app.carchi.core.ui.theme.Muted
import app.carchi.core.ui.theme.OkColor
import app.carchi.core.ui.theme.OverColor
import app.carchi.core.ui.theme.Soft
import app.carchi.core.ui.theme.color
import app.carchi.core.ui.util.intervalText
import app.carchi.core.ui.util.openManual
import app.carchi.core.ui.util.openNotificationSettings
import app.carchi.core.ui.util.remainingText
import app.carchi.core.ui.util.timeText
import app.carchi.core.domain.model.Row as DomainRow

@Composable
fun KmSheet(
    currentKm: Int,
    onSave: (Int) -> Unit,
) {
    var text by remember { mutableStateOf(currentKm.toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
    ) {
        Text(
            "روزآمدسازی کیلومتر کارکرد",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Ink
        )
        Spacer(Modifier.height(4.dp))
        Text("عدد کیلومترشمار روی داشبورد را وارد کن.", fontSize = 12.5.sp, color = Muted)
        Spacer(Modifier.height(16.dp))
        NumberField(
            value = text,
            onValueChange = {
                text = it
                errorText = null
            },
            label = "کیلومتر کارکرد فعلی",
            placeholder = "مثلاً ۱۲۵۰۰۰",
            maxLength = 7,
        )
        errorText?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, fontSize = 11.sp, color = OverColor)
        }
        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            text = "ثبت کیلومتر جدید",
            onClick = {
                val value = parseNumber(text)
                when {
                    value == null -> errorText = "عدد واردشده معتبر نیست."
                    value < currentKm -> errorText =
                        "کیلومتر جدید نباید از ${currentKm.fa()} کمتر باشد."

                    value > 2_000_000 -> errorText = "عدد کیلومتر خیلی بزرگ است."
                    else -> onSave(value)
                }
            },
        )
    }
}

@Composable
fun PartSheet(
    row: DomainRow?,
    override: IntervalOverride?,
    official: OfficialInterval?,
    manualUrl: String?,
    manualTitle: String?,
    onDone: () -> Unit,
    onAddRecord: () -> Unit,
    onFix: () -> Unit,
    onInterval: () -> Unit,
) {
    val context = LocalContext.current
    if (row == null) return
    val part = row.part

    Column(
        Modifier
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(part.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                if (part.safety) {
                    Spacer(Modifier.height(2.dp))
                    Text("قطعه ایمنی حساس", fontSize = 11.5.sp, color = OverColor)
                }
            }
            Tag(
                text = when (part.confidence) {
                    "official" -> "رسمی سازنده"
                    "custom" -> "تنظیم شخصی"
                    else -> "تخمینی عمومی"
                },
                fg = when (part.confidence) {
                    "official" -> OkColor
                    "custom" -> Brand
                    else -> Muted
                },
                bg = when (part.confidence) {
                    "official" -> OkColor.copy(alpha = 0.12f)
                    "custom" -> BrandSoft
                    else -> Soft
                },
            )
        }

        Spacer(Modifier.height(12.dp))

        CarchiCard(color = row.level.color().copy(alpha = 0.08f), border = false) {
            Column(Modifier.padding(14.dp)) {
                Text(
                    text = row.remainingText(),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = row.level.color(),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "آخرین سرویس: ${row.baseKm.fa()} کیلومتر (${jalali(row.baseMs).fa()})",
                    fontSize = 12.sp,
                    color = Ink,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        SectionCard("بازه تعویض") {
            InfoRow("بازه فعلی", intervalText(part.km, part.months))
            part.hint?.let { InfoRow("توضیح قطعه", it) }
            if (override != null) {
                InfoRow("وضعیت بازه", "توسط کاربر تغییر یافته است")
            } else if (official != null) {
                InfoRow("منبع بازه", official.source ?: "دفترچه رسمی سازنده")
            }
        }

        if (official != null) {
            Spacer(Modifier.height(10.dp))
            SectionCard("متن دفترچه رسمی") {
                official.quote?.let {
                    Text("«$it»", fontSize = 12.sp, color = Ink, fontWeight = FontWeight.Medium)
                }
                official.page?.let {
                    Spacer(Modifier.height(4.dp))
                    Text("صفحه $it دفترچه", fontSize = 11.sp, color = Muted)
                }
                if (manualUrl != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        manualTitle ?: "مشاهده دفترچه راهنما (PDF)",
                        fontSize = 12.sp,
                        color = Brand,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { openManual(context, manualUrl) },
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        PrimaryButton("همین الان تعویض کردم", onClick = onDone)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionTile(
                "ثبت با تاریخ/هزینه دلخواه",
                Modifier.weight(1f),
                tone = Ink,
                onClick = onAddRecord
            )
            ActionTile("اصلاح کیلومتر شروع", Modifier.weight(1f), tone = Muted, onClick = onFix)
        }
        Spacer(Modifier.height(8.dp))
        ActionTile("تغییر بازه تعویض این قطعه", tone = Brand, onClick = onInterval)
    }
}

@Composable
fun DoneSheet(
    currentKm: Int,
    onSave: (km: Int, cost: Int) -> Unit,
) {
    var kmText by remember { mutableStateOf(currentKm.toString()) }
    var costText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
    ) {
        Text("ثبت تعویض قطعه", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text(
            "این قطعه امروز تعویض شد؛ کیلومتر و هزینه را چک کن.",
            fontSize = 12.5.sp,
            color = Muted
        )
        Spacer(Modifier.height(16.dp))
        NumberField(
            value = kmText,
            onValueChange = {
                kmText = it
                errorText = null
            },
            label = "کیلومتر فعلی خودرو",
            placeholder = "مثلاً ۱۲۵۰۰۰",
            maxLength = 7,
        )
        Spacer(Modifier.height(10.dp))
        NumberField(
            value = costText,
            onValueChange = { costText = it },
            label = "هزینه (تومان - اختیاری)",
            placeholder = "مثلاً ۴۵۰۰۰۰",
            maxLength = 10,
        )
        errorText?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, fontSize = 11.sp, color = OverColor)
        }
        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            text = "ثبت تعویض",
            onClick = {
                val km = parseNumber(kmText)
                val cost = parseNumber(costText) ?: 0
                when {
                    km == null -> errorText = "عدد کیلومتر معتبر نیست."
                    km < currentKm -> errorText = "کیلومتر تعویض نباید از کیلومتر فعلی کمتر باشد."
                    else -> onSave(km, cost)
                }
            },
        )
    }
}

@Composable
fun AddRecordSheet(
    parts: List<Part>,
    initialPartId: String?,
    currentKm: Int,
    onSave: (ManualRecordDraft) -> Unit,
) {
    var selectedPartId by remember { mutableStateOf(initialPartId) }
    var title by remember { mutableStateOf("") }
    var kmText by remember { mutableStateOf(currentKm.toString()) }
    var costText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var markAsLast by remember { mutableStateOf(true) }

    val today = remember { todayJalali() }
    var year by remember { mutableIntStateOf(today.year) }
    var month by remember { mutableIntStateOf(today.month) }
    var day by remember { mutableIntStateOf(today.day) }

    var errorText by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Text("ثبت رکورد دستی سرویس", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text("ثبت تعویض گذشته یا سرویس آزاد مثل تنظیم موتور.", fontSize = 12.5.sp, color = Muted)
        Spacer(Modifier.height(16.dp))

        PickerField(
            label = "قطعه (اختیاری)",
            value = parts.firstOrNull { it.id == selectedPartId }?.name ?: "سرویس یا تعمیر آزاد",
            options = listOf("سرویس یا تعمیر آزاد") + parts.map { it.name },
            onSelect = { option ->
                selectedPartId = parts.firstOrNull { it.name == option }?.id
            },
        )

        if (selectedPartId == null) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("عنوان سرویس (مثلاً بالانس چرخ‌ها)", fontSize = 12.sp) },
                colors = fieldColors(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp),
            )
        }

        Spacer(Modifier.height(10.dp))
        NumberField(
            value = kmText,
            onValueChange = {
                kmText = it
                errorText = null
            },
            label = "کیلومتر زمان انجام",
            maxLength = 7,
        )

        Spacer(Modifier.height(12.dp))
        Text("تاریخ انجام (شمسی)", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Muted)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val maxDays = daysInJalaliMonth(year, month)
            PickerField(
                label = "روز",
                value = day.fa(),
                options = (1..maxDays).map { it.fa() },
                modifier = Modifier.weight(1f),
                onSelect = { day = parseNumber(it) ?: day },
            )
            PickerField(
                label = "ماه",
                value = JALALI_MONTHS[month - 1],
                options = JALALI_MONTHS.toList(),
                modifier = Modifier.weight(1.5f),
                onSelect = { name ->
                    val idx = JALALI_MONTHS.indexOf(name)
                    if (idx >= 0) {
                        month = idx + 1
                        day = day.coerceAtMost(daysInJalaliMonth(year, month))
                    }
                },
            )
            PickerField(
                label = "سال",
                value = year.faYear(),
                options = ((today.year - 15)..today.year).map { it.faYear() },
                modifier = Modifier.weight(1.2f),
                onSelect = { year = parseNumber(it) ?: year },
            )
        }

        Spacer(Modifier.height(10.dp))
        NumberField(
            value = costText,
            onValueChange = { costText = it },
            label = "هزینه به تومان (اختیاری)",
            maxLength = 10,
        )

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("یادداشت / نام تعمیرگاه (اختیاری)", fontSize = 12.sp) },
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp),
        )

        if (selectedPartId != null) {
            Spacer(Modifier.height(8.dp))
            SwitchRow(
                title = "مبنای محاسبه بعدی شود",
                subtitle = "این تاریخ و کیلومتر آخرین تعویض قطعه قرار گیرد",
                checked = markAsLast,
                onCheckedChange = { markAsLast = it },
            )
        }

        errorText?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, fontSize = 11.sp, color = OverColor)
        }

        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            text = "ثبت رکورد",
            onClick = {
                val km = parseNumber(kmText)
                val millis = jalaliToMillis(year, month, day)
                when {
                    km == null -> errorText = "عدد کیلومتر معتبر نیست."
                    millis == null -> errorText = "تاریخ شمسی معتبر نیست."
                    selectedPartId == null && title.isBlank() -> errorText =
                        "لطفاً عنوان سرویس را وارد کن."

                    else -> onSave(
                        ManualRecordDraft(
                            partId = selectedPartId,
                            title = title.takeIf { it.isNotBlank() },
                            km = km,
                            date = millis,
                            cost = parseNumber(costText) ?: 0,
                            note = note.takeIf { it.isNotBlank() },
                            markAsLast = markAsLast,
                        ),
                    )
                }
            },
        )
    }
}

@Composable
fun FixSheet(
    baseKm: Int,
    maxKm: Int,
    onSave: (Int) -> Unit,
) {
    var kmText by remember { mutableStateOf(baseKm.toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
    ) {
        Text("اصلاح کیلومتر شروع", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text(
            "اگر می‌دانی این قطعه قبلاً در چه کیلومتری تعویض شده، آن را تنظیم کن.",
            fontSize = 12.5.sp,
            color = Muted,
        )
        Spacer(Modifier.height(16.dp))
        NumberField(
            value = kmText,
            onValueChange = {
                kmText = it
                errorText = null
            },
            label = "کیلومتر آخرین تعویض این قطعه",
            maxLength = 7,
        )
        errorText?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, fontSize = 11.sp, color = OverColor)
        }
        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            text = "ذخیره تغییرات",
            onClick = {
                val km = parseNumber(kmText)
                when {
                    km == null -> errorText = "عدد کیلومتر معتبر نیست."
                    km > maxKm -> errorText =
                        "کیلومتر تعویض قبلی نباید از کیلومتر فعلی خودرو (${maxKm.fa()}) بیشتر باشد."

                    else -> onSave(km)
                }
            },
        )
    }
}

@Composable
fun IntervalSheet(
    part: Part,
    override: IntervalOverride?,
    onSave: (km: Int, months: Int) -> Unit,
    onReset: () -> Unit,
) {
    val initialKm = override?.km ?: part.km
    val initialMonths = override?.months ?: part.months

    var kmText by remember { mutableStateOf(if (initialKm > 0) initialKm.toString() else "") }
    var monthsText by remember { mutableStateOf(if (initialMonths > 0) initialMonths.toString() else "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
    ) {
        Text("تنظیم بازه شخصی تعویض", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text(
            "بازه پیشنهادی کارچی برای ${part.name} را مطابق تجربه شخصی تغییر بده.",
            fontSize = 12.5.sp,
            color = Muted
        )
        Spacer(Modifier.height(16.dp))

        NumberField(
            value = kmText,
            onValueChange = { kmText = it },
            label = "بازه کیلومتری (۰ = بدون محدودیت)",
            placeholder = "مثلاً ۸۰۰۰",
            maxLength = 6,
        )
        Spacer(Modifier.height(10.dp))
        NumberField(
            value = monthsText,
            onValueChange = { monthsText = it },
            label = "بازه زمانی به ماه (۰ = بدون محدودیت)",
            placeholder = "مثلاً ۶",
            maxLength = 3,
        )

        errorText?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, fontSize = 11.sp, color = OverColor)
        }

        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            text = "ذخیره بازه جدید",
            onClick = {
                val km = parseNumber(kmText) ?: 0
                val months = parseNumber(monthsText) ?: 0
                if (km == 0 && months == 0) {
                    errorText = "حداقل یکی از بازه‌های کیلومتری یا زمانی باید بیشتر از صفر باشد."
                } else {
                    onSave(km, months)
                }
            },
        )

        if (override != null) {
            Spacer(Modifier.height(8.dp))
            ActionTile("بازگشت به بازه پیش‌فرض", tone = OverColor, onClick = onReset)
        }
    }
}

@Composable
fun ReminderSheet(
    prefs: ReminderPrefs,
    parts: List<Part>,
    onChange: (ReminderPrefs) -> Unit,
    onTest: () -> Unit,
) {
    val context = LocalContext.current

    Column(
        Modifier
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Text("تنظیمات یادآوری روزانه", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text(
            "ارسال یک اعلان خلاصه در صورت نزدیک شدن قطعات به موعد تعویض.",
            fontSize = 12.5.sp,
            color = Muted
        )
        Spacer(Modifier.height(16.dp))

        SwitchRow(
            title = "فعال‌سازی یادآورها",
            checked = prefs.enabled,
            onCheckedChange = { onChange(prefs.copy(enabled = it)) },
        )

        if (prefs.enabled) {
            Spacer(Modifier.height(12.dp))
            Text(
                "زمان ارسال اعلان روزانه",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Muted
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PickerField(
                    label = "ساعت",
                    value = timeText(prefs.hour, prefs.minute),
                    options = (6..22).map { timeText(it, 0) },
                    modifier = Modifier.weight(1f),
                    onSelect = { selected ->
                        val h = parseNumber(selected.split(":")[0]) ?: prefs.hour
                        onChange(prefs.copy(hour = h, minute = 0))
                    },
                )
            }

            Spacer(Modifier.height(12.dp))
            SwitchRow(
                title = "فقط قطعات گذشته از موعد",
                subtitle = "قطعات نزدیک موعد اطلاع‌رسانی نشوند",
                checked = prefs.onlyOverdue,
                onCheckedChange = { onChange(prefs.copy(onlyOverdue = it)) },
            )

            Spacer(Modifier.height(14.dp))
            SectionCard("بی‌صدا کردن قطعات خاص") {
                parts.forEach { part ->
                    val muted = part.id in prefs.mutedParts
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                val nextMuted =
                                    if (muted) prefs.mutedParts - part.id else prefs.mutedParts + part.id
                                onChange(prefs.copy(mutedParts = nextMuted))
                            }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(part.name, fontSize = 13.sp, color = Ink)
                        Text(
                            if (muted) "بی‌صدا" else "فعال",
                            fontSize = 11.5.sp,
                            color = if (muted) Muted else Brand,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionTile(
                    "ارسال اعلان آزمایشی",
                    Modifier.weight(1f),
                    tone = Brand,
                    onClick = onTest
                )
                ActionTile(
                    "تنظیمات سیستم",
                    Modifier.weight(1f),
                    tone = Muted,
                    onClick = { openNotificationSettings(context) },
                )
            }
        }
    }
}
