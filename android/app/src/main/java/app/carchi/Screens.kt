package app.carchi

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val WhiteSoft = Color.White.copy(alpha = 0.84f)
private val Glass = Color.White.copy(alpha = 0.16f)
private val GlassBorder = Color.White.copy(alpha = 0.26f)

/* ---------------- آنبوردینگ ---------------- */

@Composable
fun OnboardingScreen(catalog: Catalog, onDone: (Car) -> Unit) {
    val brands = remember(catalog) { catalog.models.map { it.brand }.distinct() }
    var brand by remember { mutableStateOf<String?>(null) }
    var modelId by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var custom by remember { mutableStateOf(false) }
    var customBrand by remember { mutableStateOf("") }
    var customModel by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }
    var km by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val models = catalog.models.filter { it.brand == brand }
    val selected = catalog.model(modelId.orEmpty())
    val results = remember(catalog, query) {
        val q = searchKey(query)
        if (q.isBlank()) {
            emptyList()
        } else {
            catalog.models
                .filter { searchKey("${it.brand} ${it.name}").contains(q) }
                .take(6)
        }
    }

    ScreenColumn {
        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.app_logo),
                contentDescription = null,
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(18.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Carchi", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("گاراژ شخصی تو", fontSize = 10.sp, color = Muted)
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("ماشینت را ثبت کن", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(6.dp))
        Text(
            "دو مرحله؛ کمتر از یک دقیقه. مدل را انتخاب کن یا اگر در فهرست نبود، خودت بنویس.",
            fontSize = 11.5.sp,
            color = Muted,
            lineHeight = 19.sp,
        )

        Spacer(Modifier.height(15.dp))
        StepIndicator()
        Spacer(Modifier.height(14.dp))

        SearchField(
            value = query,
            onValueChange = { query = it; error = null },
            label = "جست‌وجوی خودرو",
            placeholder = "مثلاً تارا، ۲۰۶ یا هایما",
        )

        if (query.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            CarchiCard {
                if (results.isEmpty()) {
                    Text(
                        "مدلی با این نام پیدا نشد. می‌توانی خودروی من در فهرست نیست را بزنی.",
                        fontSize = 11.sp,
                        color = Muted,
                        modifier = Modifier.padding(14.dp),
                    )
                } else {
                    results.forEachIndexed { index, model ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    brand = model.brand
                                    modelId = model.id
                                    custom = false
                                    query = ""
                                    error = null
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(model.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Ink)
                                Text(model.brand, fontSize = 10.sp, color = Muted)
                            }
                            if (model.officialParts.isNotEmpty()) {
                                Tag("رسمی", fg = Color(0xFF087443), bg = Color(0xFFE9F9F0))
                            }
                        }
                        if (index != results.lastIndex) HorizontalDivider(color = Line)
                    }
                }
            }
        }

        if (!custom && selected != null) {
            Spacer(Modifier.height(10.dp))
            SelectedCarCard(selected)
        }

        Spacer(Modifier.height(10.dp))
        OutlineTile(
            text = if (custom) "بازگشت به انتخاب از فهرست" else "خودروی من در فهرست نیست",
            active = custom,
            icon = if (custom) CIcon.Close else CIcon.Plus,
        ) {
            custom = !custom
            error = null
        }

        if (custom) {
            Spacer(Modifier.height(10.dp))
            SearchField(
                value = customBrand,
                onValueChange = { customBrand = it; error = null },
                label = "برند خودرو",
                placeholder = "مثلاً تویوتا",
            )
            Spacer(Modifier.height(10.dp))
            SearchField(
                value = customModel,
                onValueChange = { customModel = it; error = null },
                label = "مدل خودرو",
                placeholder = "مثلاً راوفور ۲۰۱۹",
            )
        } else {
            Spacer(Modifier.height(10.dp))
            PickerField(
                label = "برند",
                value = brand,
                options = brands,
                onSelect = { brand = it; modelId = null; error = null },
            )
            Spacer(Modifier.height(10.dp))
            PickerField(
                label = "مدل",
                value = models.firstOrNull { it.id == modelId }?.name,
                options = models.map { it.name },
                enabled = brand != null,
                onSelect = { label -> modelId = models.firstOrNull { it.name == label }?.id; error = null },
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberField(
                value = year,
                onValueChange = { year = it; error = null },
                label = "سال ساخت",
                placeholder = "۱۳۹۸",
                maxLength = 4,
                modifier = Modifier.weight(1f),
            )
            NumberField(
                value = km,
                onValueChange = { km = it; error = null },
                label = "کیلومتر فعلی",
                placeholder = "۸۰٬۰۰۰",
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(10.dp))
        SourceNote()

        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = OverColor, fontSize = 12.sp)
        }

        Spacer(Modifier.height(12.dp))
        OnboardingBenefits()

        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            text = "شروع",
            onClick = {
                val y = parseNumber(year)
                val k = parseNumber(km)
                when {
                    custom && customBrand.isBlank() -> error = "نام برند را بنویس"
                    custom && customModel.isBlank() -> error = "نام مدل را بنویس"
                    !custom && modelId == null -> error = "مدل را انتخاب کن"
                    y == null || y < 1300 || y > 1420 -> error = "سال ساخت را درست وارد کن"
                    k == null || k < 0 -> error = "کیلومتر را درست وارد کن"
                    else -> onDone(
                        Car(
                            modelId = if (custom) CUSTOM_MODEL_ID else modelId!!,
                            year = y,
                            km = k,
                            startedAt = System.currentTimeMillis(),
                            customBrand = if (custom) customBrand.trim() else "",
                            customModel = if (custom) customModel.trim() else "",
                        ),
                    )
                }
            },
        )

        Spacer(Modifier.height(14.dp))
        Text(
            "Carchi · نسخه ۰.۵ · داده‌های منبع‌دار",
            fontSize = 9.sp,
            color = Color(0xFF98A2B3),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun StepIndicator() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(24.dp).background(Brand, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("۱", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.width(34.dp).height(1.dp).background(Color(0xFFDDE3EE)))
        Box(
            Modifier.size(24.dp).background(Color.White, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("۲", color = Color(0xFF98A2B3), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(8.dp))
        Text("انتخاب خودرو", fontSize = 8.5.sp, color = Color(0xFF98A2B3))
    }
}

@Composable
private fun SelectedCarCard(model: ModelSpec) {
    Surface(
        color = Color(0xFFF7F9FF),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, Color(0xFFCFDCFF)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(9.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.car_hero),
                contentDescription = null,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(model.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(model.brand, fontSize = 9.5.sp, color = Muted)
            }
            Box(
                Modifier.size(24.dp).background(Brand, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                CarchiIcon(CIcon.Check, Modifier.size(14.dp), color = Color.White, strokeWidth = 2.5f)
            }
        }
    }
}

@Composable
private fun OutlineTile(text: String, active: Boolean, icon: CIcon, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.White,
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.5.dp, if (active) Brand else Color(0xFFC9D2E3)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(24.dp).background(BrandSoft, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                CarchiIcon(icon, Modifier.size(13.dp), color = Brand, strokeWidth = 2.3f)
            }
            Spacer(Modifier.width(8.dp))
            Text(text, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = Color(0xFF475467))
        }
    }
}

@Composable
private fun SourceNote() {
    Surface(
        color = Color(0xFFF0F4FF),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFFDCE6FF)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(9.dp), verticalAlignment = Alignment.Top) {
            CarchiIcon(CIcon.Shield, Modifier.size(14.dp), color = Color(0xFF3B5BDB), strokeWidth = 2f)
            Spacer(Modifier.width(7.dp))
            Text(
                "بازه‌های دارای تگ «رسمی» از دفترچه سازنده آمده‌اند؛ بقیه تخمینی‌اند و قبل از تصمیم با مکانیک چک می‌شوند.",
                fontSize = 8.5.sp,
                color = Color(0xFF3B5BDB),
                lineHeight = 15.sp,
            )
        }
    }
}

@Composable
private fun OnboardingBenefits() {
    val items = listOf(
        Triple(CIcon.Check, "بازه رسمی", "با منبع"),
        Triple(CIcon.History, "تاریخچه", "همه سرویس‌ها"),
        Triple(CIcon.Bell, "یادآوری", "قابل تنظیم"),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        items.forEach { (icon, title, sub) ->
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Line),
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.size(22.dp).background(BrandSoft, RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        CarchiIcon(icon, Modifier.size(13.dp), color = Brand, strokeWidth = 2.2f)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(title, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text(sub, fontSize = 7.sp, color = Muted)
                }
            }
        }
    }
}

/* ---------------- داشبورد ---------------- */

@Composable
fun DashboardScreen(
    state: AppState,
    catalog: Catalog,
    tab: Int,
    readOnly: Boolean,
    onTab: (Int) -> Unit,
    onSheet: (Sheet) -> Unit,
    onAddRecord: () -> Unit,
    onOpenReminders: () -> Unit,
    onExport: (Uri) -> Unit,
    onImport: (Uri) -> Unit,
    onReset: () -> Unit,
) {
    val car = state.car ?: return
    val model = catalog.model(car.modelId)
    val rows = rowsFor(state, catalog)
    val scrollState = rememberScrollState()

    LaunchedEffect(tab) { scrollState.scrollTo(0) }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 18.dp),
        ) {
            when (tab) {
                0 -> StatusTab(
                    state = state,
                    car = car,
                    model = model,
                    rows = rows,
                    readOnly = readOnly,
                    onKm = { onSheet(Sheet.Km) },
                    onPart = { onSheet(Sheet.Part(it)) },
                    onOpenReminders = onOpenReminders,
                )
                1 -> HistorySection(state, catalog)
                else -> SettingsScreen(
                    state = state,
                    catalog = catalog,
                    readOnly = readOnly,
                    onOpenReminders = onOpenReminders,
                    onExport = onExport,
                    onImport = onImport,
                    onReset = onReset,
                )
            }
            Spacer(Modifier.height(210.dp))
        }

        CarchiFab(
            onClick = onAddRecord,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 84.dp),
        )
        CarchiBottomBar(
            selected = tab,
            onSelect = onTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun StatusTab(
    state: AppState,
    car: Car,
    model: ModelSpec?,
    rows: List<Row>,
    readOnly: Boolean,
    onKm: () -> Unit,
    onPart: (String) -> Unit,
    onOpenReminders: () -> Unit,
) {
    Spacer(Modifier.height(6.dp))
    HomeHeader(
        car = car,
        onOpenReminders = onOpenReminders,
    )

    if (readOnly) {
        Spacer(Modifier.height(8.dp))
        NoticeCard(
            title = "ذخیره‌سازی قفل است",
            text = "تغییرات ذخیره نمی‌شوند. در تنظیمات توضیح داده شده.",
            tone = OverColor,
        )
    }

    Spacer(Modifier.height(12.dp))
    CarHero(car = car, model = model, rows = rows, onKm = onKm)

    Spacer(Modifier.height(11.dp))
    HealthCard(rows)

    val alert = rows.firstOrNull { it.level != Level.OK } ?: rows.firstOrNull()
    if (alert != null) {
        Spacer(Modifier.height(10.dp))
        NextServiceCard(alert) { onPart(alert.part.id) }
    }

    if (!state.reminders.enabled) {
        Spacer(Modifier.height(10.dp))
        Surface(
            color = AmberSoft,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFFFBE3AE)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("یادآوری خاموش است", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = AmberInk)
                    Text("ساعت و قطعه‌ها را خودت انتخاب می‌کنی.", fontSize = 9.5.sp, color = AmberInk)
                }
                TextButton(onClick = onOpenReminders) {
                    Text("تنظیم", fontSize = 11.sp, color = Brand, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("قطعات خودرو", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
        Text("${rows.size.fa()} قطعه", fontSize = 9.5.sp, color = Brand, fontWeight = FontWeight.Medium)
    }
    Spacer(Modifier.height(7.dp))

    CarchiCard {
        if (rows.isEmpty()) {
            Text(
                "قطعه‌ای برای این خودرو ثبت نشده.",
                fontSize = 11.sp,
                color = Muted,
                modifier = Modifier.padding(20.dp).fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        } else {
            rows.forEachIndexed { index, row ->
                PartRow(row) { onPart(row.part.id) }
                if (index != rows.lastIndex) {
                    HorizontalDivider(color = Color(0xFFEDF0F5), modifier = Modifier.padding(horizontal = 12.dp))
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    Text(
        "تگ «رسمی» یعنی بازه از دفترچه سازنده آمده و شماره صفحه و متن منبع داخل همان قطعه است.\n" +
            "بازه‌های بدون تگ، تخمینی‌اند. برای قطعات ایمنی (ترمز، تسمه، لاستیک) با مکانیک چک کن.",
        fontSize = 9.sp,
        color = Color(0xFF98A2B3),
        textAlign = TextAlign.Center,
        lineHeight = 16.sp,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun HomeHeader(car: Car, onOpenReminders: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(R.drawable.app_logo),
            contentDescription = null,
            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("سلام", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(
                if (car.isCustom) "خودروی دستی تو ثبت شده" else "ماشینت امروز حالش خوبه",
                fontSize = 10.sp,
                color = Muted,
            )
        }
        Surface(
            onClick = onOpenReminders,
            color = Color.White,
            shape = RoundedCornerShape(13.dp),
            border = BorderStroke(1.dp, Line),
            modifier = Modifier.size(38.dp),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CarchiIcon(CIcon.Bell, Modifier.size(18.dp), color = Color(0xFF475467), strokeWidth = 1.9f)
            }
        }
    }
}

@Composable
private fun CarHero(car: Car, model: ModelSpec?, rows: List<Row>, onKm: () -> Unit) {
    val over = rows.count { it.level == Level.OVER }
    val near = rows.count { it.level == Level.NEAR }
    val statusText = when {
        over > 0 -> "نیاز به رسیدگی"
        near > 0 -> "نزدیک موعد"
        else -> "سالم"
    }
    val statusTone = when {
        over > 0 -> OverColor
        near > 0 -> NearColor
        else -> OkColor
    }
    val brand = model?.brand ?: car.customBrand.ifBlank { "خودروی من" }
    val name = model?.name ?: car.customModel.ifBlank { car.displayName(null) }

    Box(
        Modifier
            .fillMaxWidth()
            .height(206.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFF101828)),
    ) {
        Image(
            painter = painterResource(R.drawable.car_hero),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center,
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0x08090F1C),
                    0.45f to Color(0x4D090F1C),
                    1f to Color(0xEE090F1C),
                ),
            ),
        )

        Row(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassPill("$brand · ${car.year.faYear()}")
            GlassPill(statusText, tone = statusTone)
        }

        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column {
                Text(name, fontSize = 12.sp, color = WhiteSoft)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        car.km.fa(),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("کیلومتر", fontSize = 10.sp, color = WhiteSoft, modifier = Modifier.padding(bottom = 4.dp))
                }
            }
            Surface(
                onClick = onKm,
                color = Glass,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GlassBorder),
            ) {
                Text(
                    "ثبت کیلومتر",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun GlassPill(text: String, tone: Color? = null) {
    Surface(
        color = tone?.copy(alpha = 0.9f) ?: Glass,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, GlassBorder),
    ) {
        Text(
            text,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun HealthCard(rows: List<Row>) {
    val ok = rows.count { it.level == Level.OK }
    val near = rows.count { it.level == Level.NEAR }
    val over = rows.count { it.level == Level.OVER }
    val fraction = if (rows.isEmpty()) 0f else ok.toFloat() / rows.size
    val label = when {
        fraction >= 0.7f -> "عالی" to Color(0xFF087443)
        fraction >= 0.4f -> "مراقب" to AmberInk
        else -> "رسیدگی" to OverColor
    }
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            HealthRing(ok = ok, total = rows.size)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text("وضعیت خودرو", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    "${ok.fa()} قطعه سالم · ${(near + over).fa()} مورد نیاز به توجه",
                    fontSize = 9.5.sp,
                    color = Muted,
                )
            }
            Tag(label.first, fg = label.second, bg = label.second.copy(alpha = 0.10f))
        }
    }
}

@Composable
private fun NextServiceCard(row: Row, onClick: () -> Unit) {
    val (bg, border, fg) = when (row.level) {
        Level.OVER -> Triple(OverColor.copy(alpha = 0.07f), OverColor.copy(alpha = 0.18f), OverColor)
        Level.NEAR -> Triple(AmberSoft, Color(0xFFFBE3AE), AmberInk)
        Level.OK -> Triple(OkColor.copy(alpha = 0.07f), OkColor.copy(alpha = 0.18f), Color(0xFF087443))
    }
    val title = when (row.level) {
        Level.OVER -> "از موعد گذشته"
        Level.NEAR -> "اقدام بعدی"
        Level.OK -> "سرویس بعدی"
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(34.dp).background(fg.copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center,
            ) {
                CarchiIcon(CIcon.Gauge, Modifier.size(18.dp), color = fg, strokeWidth = 2f)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(row.part.name, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(row.remainingText(), fontSize = 9.5.sp, color = fg)
            }
            Surface(
                onClick = onClick,
                color = Color.White,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, border),
            ) {
                Text(
                    title,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
fun NoticeCard(title: String, text: String, tone: Color) {
    Surface(
        color = tone.copy(alpha = 0.06f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tone)
            Text(text, fontSize = 10.5.sp, color = Muted)
        }
    }
}

@Composable
private fun PartRow(row: Row, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Dot(row.level.color())
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(row.part.name, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Ink)
                if (row.part.safety) {
                    Spacer(Modifier.width(5.dp))
                    Tag("ایمنی", fg = AmberInk, bg = AmberSoft)
                }
                Spacer(Modifier.width(5.dp))
                when {
                    row.overridden -> Tag("شخصی", fg = Brand, bg = BrandSoft)
                    row.part.confidence == "official" -> Tag("رسمی", fg = Color(0xFF087443), bg = Color(0xFFE9F9F0))
                    else -> Tag("تخمینی", fg = AmberInk, bg = AmberSoft)
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                intervalText(row.part.km, row.part.months),
                fontSize = 8.8.sp,
                color = Muted,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            val remText = row.remKm?.let { "${kotlin.math.abs(it).fa()} کیلومتر" }
                ?: row.remDays?.let { "${kotlin.math.abs(it).fa()} روز" }
                ?: "بدون محدودیت"
            Text(
                remText,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = row.level.color(),
                textAlign = TextAlign.End,
                maxLines = 1,
            )
            Text(
                if (row.level == Level.OVER) "گذشته" else "مانده",
                fontSize = 7.5.sp,
                color = Muted,
            )
        }
        Spacer(Modifier.width(6.dp))
        CarchiIcon(CIcon.Chevron, Modifier.size(15.dp), color = Color(0xFFB8C0CC), strokeWidth = 1.8f)
    }
}

/* ---------------- تاریخچه ---------------- */

@Composable
fun HistorySection(state: AppState, catalog: Catalog) {
    var filter by remember { mutableIntStateOf(0) }
    val today = remember { todayJalali() }
    val sorted = state.events.sortedByDescending { it.date }
    val events = when (filter) {
        1 -> sorted.filter { it.type == "manual" || it.partId == null }
        2 -> sorted.filter { it.partId != null }
        3 -> sorted.filter { jalali(it.date).year == today.year }
        else -> sorted
    }
    val totalCost = events.sumOf { it.cost }
    val earliest = events.minOfOrNull { it.date }
    val officialIds = catalog.model(state.car?.modelId)?.officialParts
        ?.map { it.partId }?.toSet().orEmpty()

    Spacer(Modifier.height(8.dp))
    Column {
        Text("تاریخچه سرویس", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text("همه چیز، مرتب بر اساس تاریخ", fontSize = 10.sp, color = Muted)
    }

    Spacer(Modifier.height(12.dp))
    CostSummary(total = totalCost, count = events.size, earliest = earliest)

    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("همه", "دستی", "قطعات", "امسال").forEachIndexed { index, label ->
            CarchiChip(label, selected = filter == index, onClick = { filter = index })
        }
    }

    if (events.isEmpty()) {
        Spacer(Modifier.height(12.dp))
        CarchiCard {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(50.dp).background(BrandSoft, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    CarchiIcon(CIcon.Car, Modifier.size(26.dp), color = Brand, strokeWidth = 1.9f)
                }
                Spacer(Modifier.height(10.dp))
                Text("هنوز چیزی ثبت نشده", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(3.dp))
                Text(
                    if (filter == 0) "با دکمه ثبت سرویس، اولین رکورد را اضافه کن." else "برای این فیلتر رکوردی نیست.",
                    fontSize = 10.sp,
                    color = Muted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    } else {
        val groups = events
            .groupBy { val d = jalali(it.date); d.year to d.month }
            .toList()
            .sortedWith(compareByDescending<Pair<Pair<Int, Int>, List<Event>>> { it.first.first }
                .thenByDescending { it.first.second })

        groups.forEach { (key, groupEvents) ->
            Text(
                "${JALALI_MONTHS[key.second - 1]} ${key.first.faYear()}",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF98A2B3),
                modifier = Modifier.padding(top = 13.dp, bottom = 3.dp, start = 2.dp),
            )
            groupEvents.sortedByDescending { it.date }.forEach { event ->
                Spacer(Modifier.height(6.dp))
                EventCard(event, catalog, officialIds)
            }
        }
    }
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun CostSummary(total: Int, count: Int, earliest: Long?) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    listOf(BrandDark, Brand, Color(0xFF4D78FF)),
                ),
            )
            .drawBehind {
                drawCircle(
                    color = Color.White.copy(alpha = 0.09f),
                    radius = 85.dp.toPx(),
                    center = Offset(35.dp.toPx(), 5.dp.toPx()),
                )
            },
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Text("مجموع هزینه ثبت‌شده", fontSize = 9.5.sp, color = WhiteSoft)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    total.fa(),
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Spacer(Modifier.width(5.dp))
                Text("تومان", fontSize = 10.sp, color = WhiteSoft, modifier = Modifier.padding(bottom = 4.dp))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Text(
                    buildString {
                        append("${count.fa()} رکورد")
                        earliest?.let { append(" · از ${jalali(it).fa()}") }
                    },
                    fontSize = 8.5.sp,
                    color = WhiteSoft,
                    modifier = Modifier.weight(1f),
                )
                MiniBars()
            }
        }
    }
}

@Composable
private fun MiniBars() {
    val heights = listOf(9, 13, 11, 17, 14, 20, 24)
    val active = setOf(2, 4, 5)
    Row(
        Modifier.height(24.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        heights.forEachIndexed { index, h ->
            Box(
                Modifier
                    .width(5.dp)
                    .height(h.dp)
                    .background(
                        if (index in active) Color.White else Color.White.copy(alpha = 0.38f),
                        RoundedCornerShape(3.dp),
                    ),
            )
        }
    }
}

@Composable
private fun EventCard(event: Event, catalog: Catalog, officialIds: Set<String>) {
    val isManual = event.type == "manual" || event.partId == null
    val isFix = event.type == "fix"
    val official = !isManual && !isFix && event.partId in officialIds
    val icon = when {
        isManual -> CIcon.Note
        isFix -> CIcon.Gauge
        official -> CIcon.Shield
        else -> CIcon.Car
    }
    val fg = when {
        isManual -> AmberInk
        isFix -> Muted
        official -> Color(0xFF087443)
        else -> Brand
    }
    val bg = when {
        isManual -> AmberSoft
        isFix -> Soft
        official -> Color(0xFFE9F9F0)
        else -> BrandSoft
    }

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(17.dp),
        border = BorderStroke(1.dp, Line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 11.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, fg = fg, bg = bg, size = 36.dp)
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        event.displayTitle(catalog),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(5.dp))
                    when {
                        isManual -> Tag("دستی", fg = Brand, bg = BrandSoft)
                        isFix -> Tag("اصلاح", fg = Muted, bg = Soft)
                        official -> Tag("رسمی", fg = Color(0xFF087443), bg = Color(0xFFE9F9F0))
                        else -> Tag("تخمینی", fg = AmberInk, bg = AmberSoft)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    "${jalali(event.date).fa()} · ${event.km.fa()} کیلومتر",
                    fontSize = 8.5.sp,
                    color = Muted,
                )
                event.note?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        it,
                        fontSize = 8.sp,
                        color = Color(0xFF98A2B3),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (event.cost > 0) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(event.cost.fa(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("تومان", fontSize = 7.5.sp, color = Muted)
                }
            }
        }
    }
}

/* ---------------- تنظیمات ---------------- */

@Composable
fun SettingsScreen(
    state: AppState,
    catalog: Catalog,
    readOnly: Boolean,
    onOpenReminders: () -> Unit,
    onExport: (Uri) -> Unit,
    onImport: (Uri) -> Unit,
    onReset: () -> Unit,
) {
    val ctx = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(onExport) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(onImport) }

    val prefs = state.reminders
    val car = state.car
    val model = catalog.model(car?.modelId)

    Spacer(Modifier.height(8.dp))
    Column {
        Text("تنظیمات", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text("خودرو، یادآوری و پشتیبان‌گیری", fontSize = 10.sp, color = Muted)
    }
    Spacer(Modifier.height(12.dp))

    if (readOnly) {
        NoticeCard(
            title = "ذخیره‌سازی قفل است",
            text = "فایل داده‌ها قابل خواندن نبود؛ برای جلوگیری از پاک شدن چیزی نوشته نمی‌شود.",
            tone = OverColor,
        )
        Spacer(Modifier.height(10.dp))
    }

    CarchiCard {
        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.car_hero),
                contentDescription = null,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    car?.displayName(model) ?: "خودروی من",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                )
                Text(
                    car?.let { "${it.year.faYear()} · ${it.km.fa()} کیلومتر" }.orEmpty(),
                    fontSize = 9.5.sp,
                    color = Muted,
                )
            }
            Tag(
                if (car?.isCustom == true) "دستی" else "کاتالوگ",
                fg = if (car?.isCustom == true) Brand else Color(0xFF087443),
                bg = if (car?.isCustom == true) BrandSoft else Color(0xFFE9F9F0),
            )
        }
        HorizontalDivider(color = Line)

        Column(Modifier.padding(13.dp)) {
            if (car == null) {
                Text("اطلاعات خودرو در دسترس نیست.", fontSize = 11.sp, color = Muted)
            } else if (model == null) {
                Text(
                    "این خودرو در کاتالوگ نیست؛ بازه‌های تعویض تخمینی‌اند و تسمه تایم نمایش داده نمی‌شود.",
                    fontSize = 10.5.sp,
                    color = Muted,
                    lineHeight = 18.sp,
                )
            } else {
                val specs = model.specs
                if (specs == null) {
                    Text(
                        "مشخصات فنی برای این مدل ثبت نشده است؛ بازه‌های تعویض تخمینی‌اند.",
                        fontSize = 10.5.sp,
                        color = Muted,
                    )
                } else {
                    specs.engineCc?.let { InfoRow("حجم موتور", "${it.fa()} سی‌سی") }
                    specs.powerHp?.let { InfoRow("قدرت", "${it.fa()} اسب بخار") }
                    specs.torqueNm?.let { InfoRow("گشتاور", "${it.fa()} نیوتون‌متر") }
                    specs.transmission?.let { InfoRow("گیربکس", it) }
                    specs.fuel?.let { InfoRow("سوخت", it) }
                    specs.body?.let { InfoRow("بدنه", it) }
                    specs.weightKg?.let { InfoRow("وزن", "${it.fa()} کیلوگرم") }
                    model.specsNote?.let {
                        Spacer(Modifier.height(4.dp))
                        Text(it, fontSize = 9.sp, color = Muted, lineHeight = 15.sp)
                    }
                }

                Spacer(Modifier.height(9.dp))
                val officialCount = model.officialParts.size
                Text(
                    if (officialCount > 0) {
                        "بازه رسمی برای ${officialCount.fa()} قطعه از دفترچه سازنده ثبت شده است."
                    } else {
                        "برای این مدل بازه رسمی ثبت نشده؛ همه بازه‌ها تخمینی‌اند."
                    },
                    fontSize = 10.sp,
                    color = Muted,
                )
                model.manualTitle?.let {
                    Spacer(Modifier.height(5.dp))
                    Text("منبع: $it", fontSize = 9.sp, color = Muted)
                }
                model.manualUrl?.let { url ->
                    Spacer(Modifier.height(8.dp))
                    ActionTile("باز کردن PDF دفترچه") { openManual(ctx, url) }
                }
            }
        }
    }

    Spacer(Modifier.height(10.dp))

    SectionCard("یادآوری") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(CIcon.Bell, size = 36.dp)
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (prefs.enabled) "روشن" else "خاموش",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                )
                Text(
                    if (prefs.enabled) {
                        "ساعت ${timeText(prefs.hour, prefs.minute)} · " +
                            if (prefs.onlyOverdue) "فقط گذشته" else "نزدیک موعد"
                    } else {
                        "هیچ اعلانی نمی‌فرستیم"
                    },
                    fontSize = 9.5.sp,
                    color = Muted,
                )
            }
            Tag(
                if (prefs.enabled) "فعال" else "غیرفعال",
                fg = if (prefs.enabled) Color(0xFF087443) else Muted,
                bg = if (prefs.enabled) Color(0xFFE9F9F0) else Soft,
            )
        }
        Spacer(Modifier.height(10.dp))
        ActionTile("تنظیم ساعت، قطعه‌ها و حالت اعلان", onClick = onOpenReminders)
    }

    Spacer(Modifier.height(10.dp))

    SectionCard("پشتیبان‌گیری") {
        Text(
            "خودرو، سرویس‌ها، بازه‌های شخصی و تاریخچه در یک فایل.",
            fontSize = 10.5.sp,
            color = Muted,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionTile("ذخیره فایل", Modifier.weight(1f)) { exportLauncher.launch("carchi-backup.json") }
            ActionTile("بازیابی", Modifier.weight(1f)) {
                importLauncher.launch(arrayOf("application/json", "text/plain"))
            }
        }
    }

    Spacer(Modifier.height(10.dp))

    SectionCard("درباره") {
        InfoRow("کاتالوگ", "نسخه ${catalog.version.fa()}")
        InfoRow("مدل‌ها", catalog.models.size.fa())
        InfoRow("قطعات", catalog.parts.size.fa())
        val official = model?.officialParts?.size ?: 0
        InfoRow("بازه رسمی این خودرو", "${official.fa()} قطعه")
        InfoRow("نسخه اپ", "۰.۵.۰")

        Spacer(Modifier.height(12.dp))
        Text(
            "عکس خودرو: Unsplash License — photo-1550355291-bbee04a92027\n" +
                "فونت: Vazirmatn (SIL Open Font License)",
            fontSize = 8.5.sp,
            color = Color(0xFF98A2B3),
            lineHeight = 15.sp,
        )

        Spacer(Modifier.height(10.dp))
        TextButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
            Text("حذف خودرو و شروع دوباره", fontSize = 11.sp, color = OverColor)
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("حذف خودرو؟") },
            text = { Text("تاریخچه و هزینه‌ها آرشیو می‌شوند و صفحه از نو شروع می‌شود.", fontSize = 12.sp) },
            confirmButton = {
                TextButton(onClick = { confirmReset = false; onReset() }) {
                    Text("حذف", color = OverColor)
                }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("لغو") } },
        )
    }
    Spacer(Modifier.height(4.dp))
}

/* ---------------- پیش‌نمایش‌ها ---------------- */

@Preview(showBackground = true, backgroundColor = 0xFFF6F7FB, locale = "fa", widthDp = 400, heightDp = 900)
@Composable
private fun PreviewOnboarding() {
    PreviewShell { OnboardingScreen(previewCatalog) {} }
}

@Preview(showBackground = true, backgroundColor = 0xFFF6F7FB, locale = "fa", widthDp = 400, heightDp = 900)
@Composable
private fun PreviewDashboardStatus() {
    PreviewShell {
        DashboardScreen(
            state = previewState,
            catalog = previewCatalog,
            tab = 0,
            readOnly = false,
            onTab = {},
            onSheet = {},
            onAddRecord = {},
            onOpenReminders = {},
            onExport = {},
            onImport = {},
            onReset = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF6F7FB, locale = "fa", widthDp = 400, heightDp = 900)
@Composable
private fun PreviewDashboardHistory() {
    PreviewShell {
        DashboardScreen(
            state = previewState,
            catalog = previewCatalog,
            tab = 1,
            readOnly = false,
            onTab = {},
            onSheet = {},
            onAddRecord = {},
            onOpenReminders = {},
            onExport = {},
            onImport = {},
            onReset = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF6F7FB, locale = "fa", widthDp = 400, heightDp = 900)
@Composable
private fun PreviewDashboardSettings() {
    PreviewShell {
        DashboardScreen(
            state = previewState,
            catalog = previewCatalog,
            tab = 2,
            readOnly = false,
            onTab = {},
            onSheet = {},
            onAddRecord = {},
            onOpenReminders = {},
            onExport = {},
            onImport = {},
            onReset = {},
        )
    }
}
