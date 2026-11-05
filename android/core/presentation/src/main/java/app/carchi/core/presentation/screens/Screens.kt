@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.carchi.core.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.carchi.core.domain.model.AppState
import app.carchi.core.domain.model.CUSTOM_MODEL_ID
import app.carchi.core.domain.model.Car
import app.carchi.core.domain.model.Catalog
import app.carchi.core.domain.model.Level
import app.carchi.core.domain.model.displayName
import app.carchi.core.domain.model.displayTitle
import app.carchi.core.domain.model.rowsFor
import app.carchi.core.presentation.mvi.MainUiAction
import app.carchi.core.presentation.mvi.MainUiState
import app.carchi.core.presentation.mvi.Sheet
import app.carchi.core.ui.components.ActionTile
import app.carchi.core.ui.components.CIcon
import app.carchi.core.ui.components.CarchiBottomBar
import app.carchi.core.ui.components.CarchiCard
import app.carchi.core.ui.components.CarchiChip
import app.carchi.core.ui.components.CarchiFab
import app.carchi.core.ui.components.CarchiIcon
import app.carchi.core.ui.components.HealthRing
import app.carchi.core.ui.components.InfoRow
import app.carchi.core.ui.components.NumberField
import app.carchi.core.ui.components.PickerField
import app.carchi.core.ui.components.PrimaryButton
import app.carchi.core.ui.components.ScreenColumn
import app.carchi.core.ui.components.SearchField
import app.carchi.core.ui.components.SectionCard
import app.carchi.core.ui.components.SpacerH
import app.carchi.core.ui.components.Tag
import app.carchi.core.ui.jalali.fa
import app.carchi.core.ui.jalali.faYear
import app.carchi.core.ui.jalali.jalali
import app.carchi.core.ui.jalali.parseNumber
import app.carchi.core.ui.theme.Brand
import app.carchi.core.ui.theme.BrandDark
import app.carchi.core.ui.theme.BrandSoft
import app.carchi.core.ui.theme.Ink
import app.carchi.core.ui.theme.Line
import app.carchi.core.ui.theme.Muted
import app.carchi.core.ui.theme.OverColor
import app.carchi.core.ui.theme.color
import app.carchi.core.ui.util.openManual
import app.carchi.core.ui.util.remainingText
import app.carchi.core.ui.util.searchKey
import app.carchi.core.domain.model.Row as DomainRow

@Composable
fun DashboardScreen(
    state: MainUiState,
    onAction: (MainUiAction) -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        when (state.selectedTab) {
            0 -> StatusTab(
                state = state.appState,
                catalog = state.catalog,
                onKmSheet = { onAction(MainUiAction.OpenSheet(Sheet.Km)) },
                onPartSheet = { onAction(MainUiAction.OpenSheet(Sheet.Part(it))) },
                onAddRecord = { onAction(MainUiAction.OpenSheet(Sheet.AddRecord())) },
            )

            1 -> HistoryTab(
                state = state.appState,
                catalog = state.catalog,
                onAddRecord = { onAction(MainUiAction.OpenSheet(Sheet.AddRecord())) },
            )

            2 -> SettingsTab(
                state = state.appState,
                catalog = state.catalog,
                readOnly = state.isReadOnly,
                onOpenReminders = { onAction(MainUiAction.OpenSheet(Sheet.Reminder)) },
                onExport = { onAction(MainUiAction.RequestExport) },
                onImport = { onAction(MainUiAction.RequestImport) },
                onReset = { confirmReset = true },
            )
        }

        if (state.selectedTab == 0) {
            CarchiFab(
                onClick = { onAction(MainUiAction.OpenSheet(Sheet.AddRecord())) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 80.dp),
            )
        }

        CarchiBottomBar(
            selected = state.selectedTab,
            onSelect = { onAction(MainUiAction.SelectTab(it)) },
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        if (confirmReset) {
            AlertDialog(
                onDismissRequest = { confirmReset = false },
                title = { Text("پاک‌سازی کامل داده‌ها؟") },
                text = {
                    Text(
                        "تمام اطلاعات خودرو و تاریخچه پاک شده و فایل آرشیو می‌شود.",
                        fontSize = 13.sp
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmReset = false
                            onAction(MainUiAction.ResetDataConfirmed)
                        },
                    ) { Text("پاک‌سازی", color = OverColor) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmReset = false }) { Text("لغو") }
                },
            )
        }
    }
}

@Composable
fun StatusTab(
    state: AppState,
    catalog: Catalog,
    onKmSheet: () -> Unit,
    onPartSheet: (String) -> Unit,
    onAddRecord: () -> Unit,
) {
    val car = state.car ?: return
    val model = catalog.model(car.modelId)
    val rows = remember(state, catalog) { rowsFor(state, catalog) }

    var search by remember { mutableStateOf("") }
    var levelFilter by remember { mutableStateOf<Level?>(null) }

    val key = remember(search) { searchKey(search) }
    val filtered = remember(rows, key, levelFilter) {
        rows.filter { row ->
            (levelFilter == null || row.level == levelFilter) &&
                    (key.isBlank() || searchKey(row.part.name).contains(key))
        }
    }

    val okCount = rows.count { it.level == Level.OK }
    val nearCount = rows.count { it.level == Level.NEAR }
    val overCount = rows.count { it.level == Level.OVER }

    ScreenColumn {
        CarchiCard(color = BrandSoft, border = false) {
            Column(Modifier.padding(18.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            car.displayName(model),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandDark,
                        )
                        SpacerH(2)
                        Text(
                            "مدل ${car.year.faYear()} · شروع از ${jalali(car.startedAt).fa()}",
                            fontSize = 12.sp,
                            color = Muted,
                        )
                    }
                    HealthRing(ok = okCount, total = rows.size)
                }

                SpacerH(14)

                Surface(
                    onClick = onKmSheet,
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Line),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CarchiIcon(CIcon.Gauge, Modifier.size(18.dp), color = Brand)
                            Spacer(Modifier.width(8.dp))
                            Text("کارکرد فعلی:", fontSize = 12.5.sp, color = Muted)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "${car.km.fa()} کیلومتر",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Ink
                            )
                        }
                        CarchiIcon(CIcon.Chevron, Modifier.size(16.dp), color = Muted)
                    }
                }
            }
        }

        SpacerH(14)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CarchiChip(
                text = "همه (${rows.size.fa()})",
                selected = levelFilter == null,
                onClick = { levelFilter = null },
                modifier = Modifier.weight(1f),
            )
            CarchiChip(
                text = "گذشته (${overCount.fa()})",
                selected = levelFilter == Level.OVER,
                onClick = { levelFilter = if (levelFilter == Level.OVER) null else Level.OVER },
                modifier = Modifier.weight(1f),
            )
            CarchiChip(
                text = "نزدیک (${nearCount.fa()})",
                selected = levelFilter == Level.NEAR,
                onClick = { levelFilter = if (levelFilter == Level.NEAR) null else Level.NEAR },
                modifier = Modifier.weight(1f),
            )
        }

        SpacerH(10)

        SearchField(
            value = search,
            onValueChange = { search = it },
            label = "جست‌وجوی قطعه...",
            placeholder = "مثلاً روغن، لنت، شمع",
        )

        SpacerH(12)

        filtered.forEach { row ->
            PartRowCard(row = row, onClick = { onPartSheet(row.part.id) })
            SpacerH(8)
        }

        if (filtered.isEmpty()) {
            SpacerH(20)
            Text(
                "قطعه‌ای یافت نشد.",
                fontSize = 13.sp,
                color = Muted,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }

        SpacerH(70)
    }
}

@Composable
fun PartRowCard(row: DomainRow, onClick: () -> Unit) {
    val part = row.part
    CarchiCard(onClick = onClick) {
        Row(
            Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(part.name, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Ink)
                    if (part.safety) {
                        Spacer(Modifier.width(6.dp))
                        Tag("ایمنی", fg = OverColor, bg = OverColor.copy(alpha = 0.1f))
                    }
                }
                SpacerH(4)
                Text(
                    row.remainingText(),
                    fontSize = 12.sp,
                    color = row.level.color(),
                    fontWeight = FontWeight.Medium,
                )
            }
            CarchiIcon(CIcon.Chevron, Modifier.size(16.dp), color = Muted)
        }
    }
}

@Composable
fun HistoryTab(
    state: AppState,
    catalog: Catalog,
    onAddRecord: () -> Unit,
) {
    val events = remember(state) { state.events.sortedByDescending { it.date } }

    ScreenColumn {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("تاریخچه سرویس‌ها", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
            ActionTile(
                "ثبت رکورد جدید",
                Modifier.width(130.dp),
                tone = Brand,
                onClick = onAddRecord
            )
        }

        SpacerH(14)

        if (events.isEmpty()) {
            SpacerH(40)
            Text(
                "هنوز هیچ رکوردی ثبت نشده است.",
                fontSize = 13.5.sp,
                color = Muted,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        } else {
            events.forEach { event ->
                CarchiCard {
                    Column(Modifier.padding(14.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                event.displayTitle(catalog),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Ink,
                            )
                            Text(
                                "${event.km.fa()} کیلومتر",
                                fontSize = 12.5.sp,
                                color = Muted,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        SpacerH(4)
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(jalali(event.date).fa(), fontSize = 11.5.sp, color = Muted)
                            if (event.cost > 0) {
                                Text(
                                    "${event.cost.fa()} تومان",
                                    fontSize = 12.sp,
                                    color = BrandDark,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        event.note?.let {
                            SpacerH(4)
                            Text("یادداشت: $it", fontSize = 11.5.sp, color = Muted)
                        }
                    }
                }
                SpacerH(8)
            }
        }

        SpacerH(70)
    }
}

@Composable
fun SettingsTab(
    state: AppState,
    catalog: Catalog,
    readOnly: Boolean,
    onOpenReminders: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onReset: () -> Unit,
) {
    val car = state.car
    val model = catalog.model(car?.modelId)
    val context = LocalContext.current

    ScreenColumn {
        Text("تنظیمات و پشتیبان", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)

        SpacerH(14)

        car?.let { c ->
            SectionCard("اطلاعات خودرو") {
                InfoRow("مدل", c.displayName(model))
                InfoRow("سال ساخت", c.year.faYear())
                InfoRow("کارکرد فعلی", "${c.km.fa()} کیلومتر")
                model?.manualUrl?.let { url ->
                    SpacerH(6)
                    Text(
                        model.manualTitle ?: "دفترچه راهنمای رسمی (PDF)",
                        fontSize = 12.sp,
                        color = Brand,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { openManual(context, url) },
                    )
                }
            }
            SpacerH(12)
        }

        SectionCard("یادآوری سرویس") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onOpenReminders() }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        "تنظیمات یادآور روزانه",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    SpacerH(2)
                    Text(
                        if (state.reminders.enabled) "فعال — ساعت ${state.reminders.hour.fa()}" else "غیرفعال",
                        fontSize = 11.5.sp,
                        color = Muted,
                    )
                }
                CarchiIcon(CIcon.Chevron, Modifier.size(16.dp), color = Muted)
            }
        }

        SpacerH(12)

        SectionCard("پشتیبان‌گیری و بازیابی داده‌ها") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionTile(
                    "ذخیره فایل پشتیبان",
                    Modifier.weight(1f),
                    tone = Brand,
                    onClick = onExport
                )
                ActionTile(
                    "بازیابی از فایل",
                    Modifier.weight(1f),
                    tone = Ink,
                    enabled = !readOnly,
                    onClick = onImport
                )
            }
        }

        SpacerH(12)

        SectionCard("درباره اپلیکیشن کارچی") {
            InfoRow("نسخه کاتالوگ", "نسخه ${catalog.version.fa()}")
            InfoRow("تعداد مدل‌ها", "${catalog.models.size.fa()} مدل")
            InfoRow("تعداد قطعات", "${catalog.parts.size.fa()} قطعه")
        }

        SpacerH(18)

        ActionTile("پاک‌سازی کامل داده‌ها و شروع مجدد", tone = OverColor, onClick = onReset)

        SpacerH(70)
    }
}

@Composable
fun OnboardingScreen(
    catalog: Catalog,
    onComplete: (Car) -> Unit,
) {
    var selectedBrand by remember { mutableStateOf<String?>(null) }
    var selectedModelId by remember { mutableStateOf<String?>(null) }
    var customBrand by remember { mutableStateOf("") }
    var customModel by remember { mutableStateOf("") }

    val currentYear = remember { jalali(System.currentTimeMillis()).year }
    var yearText by remember { mutableStateOf((currentYear - 2).toString()) }
    var kmText by remember { mutableStateOf("") }

    var errorText by remember { mutableStateOf<String?>(null) }

    val brands =
        remember(catalog) { catalog.models.map { it.brand }.distinct() + "سایر (خودروی دستی)" }
    val modelsOfBrand = remember(catalog, selectedBrand) {
        if (selectedBrand == null || selectedBrand == "سایر (خودروی دستی)") emptyList()
        else catalog.models.filter { it.brand == selectedBrand }
    }

    ScreenColumn {
        Text("خوش آمدی به کارچی!", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
        SpacerH(4)
        Text("برای شروع، اطلاعات خودروی خود را انتخاب کن.", fontSize = 13.sp, color = Muted)

        SpacerH(20)

        PickerField(
            label = "برند خودرو",
            value = selectedBrand,
            options = brands,
            onSelect = {
                selectedBrand = it
                selectedModelId = null
                customBrand = ""
                customModel = ""
            },
        )

        if (selectedBrand != null && selectedBrand != "سایر (خودروی دستی)") {
            SpacerH(10)
            PickerField(
                label = "مدل خودرو",
                value = modelsOfBrand.firstOrNull { it.id == selectedModelId }?.name,
                options = modelsOfBrand.map { it.name },
                onSelect = { name ->
                    selectedModelId = modelsOfBrand.firstOrNull { it.name == name }?.id
                },
            )
        } else if (selectedBrand == "سایر (خودروی دستی)") {
            SpacerH(10)
            SearchField(
                value = customBrand,
                onValueChange = { customBrand = it },
                label = "نام برند (مثلاً تویوتا)"
            )
            SpacerH(10)
            SearchField(
                value = customModel,
                onValueChange = { customModel = it },
                label = "نام مدل (مثلاً راوفور)"
            )
        }

        SpacerH(10)
        NumberField(
            value = yearText,
            onValueChange = { yearText = it },
            label = "سال ساخت (شمسی)",
            maxLength = 4
        )

        SpacerH(10)
        NumberField(
            value = kmText,
            onValueChange = { kmText = it },
            label = "کیلومتر فعلی خودرو",
            placeholder = "مثلاً ۱۲۰۰۰۰",
            maxLength = 7
        )

        errorText?.let {
            SpacerH(6)
            Text(it, fontSize = 11.5.sp, color = OverColor)
        }

        SpacerH(24)

        PrimaryButton(
            text = "شروع کار با کارچی",
            onClick = {
                val year = parseNumber(yearText)
                val km = parseNumber(kmText)
                val isCustom = selectedBrand == "سایر (خودروی دستی)"
                val modelId = if (isCustom) CUSTOM_MODEL_ID else selectedModelId

                when {
                    selectedBrand == null -> errorText = "لطفاً برند خودرو را انتخاب کن."
                    !isCustom && modelId == null -> errorText = "لطفاً مدل خودرو را انتخاب کن."
                    isCustom && (customBrand.isBlank() || customModel.isBlank()) -> errorText =
                        "برند و مدل خودرو را وارد کن."

                    year == null || year !in 1350..currentYear -> errorText = "سال ساخت معتبر نیست."
                    km == null || km < 0 -> errorText = "کیلومتر فعلی معتبر نیست."
                    else -> onComplete(
                        Car(
                            modelId = modelId!!,
                            year = year,
                            km = km,
                            startedAt = System.currentTimeMillis(),
                            customBrand = customBrand,
                            customModel = customModel,
                        ),
                    )
                }
            },
        )
    }
}

@Composable
fun RecoveryScreen(onStartFresh: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("فایل داده‌ها خوانده نشد", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
        SpacerH(10)
        Text(
            "فایل قبلی خراب بوده و کنار گذاشته شده است. برای جلوگیری از بازنویسی، ذخیره‌سازی موقتاً خاموش است.",
            fontSize = 14.sp,
            color = Muted,
        )
        SpacerH(18)
        Button(
            onClick = onStartFresh,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text("شروع تازه", fontSize = 16.sp)
        }
    }
}
