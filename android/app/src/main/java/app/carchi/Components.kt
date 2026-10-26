package app.carchi

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Brand,
    unfocusedBorderColor = Line,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    focusedLabelColor = Brand,
    unfocusedLabelColor = Muted,
    cursorColor = Brand,
)

/** اسکرول صفحه استاندارد؛ پدینگ نوار وضعیت و لبه‌ها در یک جا. */
@Composable
fun ScreenColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxSize()
            .statusBarsPadding()
            .clipToBounds()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 24.dp),
        content = content,
    )
}

@Composable
fun CarchiCard(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    onClick: (() -> Unit)? = null,
    border: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val stroke = if (border) BorderStroke(1.dp, Line) else null
    val colors = CardDefaults.cardColors(containerColor = color)
    if (onClick == null) {
        Card(colors = colors, shape = shape, border = stroke, modifier = modifier.fillMaxWidth()) {
            Column(content = content)
        }
    } else {
        Card(
            onClick = onClick,
            colors = colors,
            shape = shape,
            border = stroke,
            modifier = modifier.fillMaxWidth(),
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ActionTile(
    text: String,
    modifier: Modifier = Modifier,
    tone: Color = Brand,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = tone.copy(alpha = 0.09f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        Text(
            text,
            color = if (enabled) tone else Muted,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 13.dp).fillMaxWidth(),
        )
    }
}

@Composable
fun Tag(
    text: String,
    modifier: Modifier = Modifier,
    fg: Color = Muted,
    bg: Color = Soft,
) {
    Surface(color = bg, shape = RoundedCornerShape(6.dp), modifier = modifier) {
        Text(
            text,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun InfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier.padding(vertical = 3.dp)) {
        Text("$label: ", fontSize = 12.5.sp, color = Muted)
        Text(value, fontSize = 12.5.sp, color = Ink, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    CarchiCard(modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(9.dp))
            content()
        }
    }
}

@Composable
fun PickerField(
    label: String,
    value: String?,
    options: List<String>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        Surface(
            onClick = { if (enabled) expanded = true },
            enabled = enabled,
            color = Color.White,
            shape = RoundedCornerShape(15.dp),
            border = BorderStroke(1.dp, Line),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(label, fontSize = 10.5.sp, color = Muted)
                Spacer(Modifier.height(2.dp))
                Text(
                    value ?: "انتخاب کن",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (value != null) Ink else Muted,
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 320.dp),
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, fontSize = 14.sp) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    maxLength: Int = Int.MAX_VALUE,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            val filtered = input.filter { c -> c.isDigit() || c in "۰۱۲۳۴۵۶۷۸۹" }
            onValueChange(filtered.take(maxLength))
        },
        label = { Text(label, fontSize = 12.sp) },
        colors = fieldColors(),
        placeholder = placeholder?.let { { Text(it, fontSize = 13.sp) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
    )
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        colors = fieldColors(),
        placeholder = placeholder?.let { { Text(it, fontSize = 13.sp) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
    )
}

@Composable
fun Dot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(8.dp).background(color, CircleShape))
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (enabled) Ink else Muted)
            subtitle?.let { Text(it, fontSize = 10.5.sp, color = Muted) }
        }
        androidx.compose.material3.Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Brand,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFD0D5DD),
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
fun SpacerH(height: Int) = Spacer(Modifier.height(height.dp))

/* ---------------- آیکون‌ها ---------------- */

enum class CIcon { Home, History, Settings, Plus, Bell, Filter, Check, Chevron, Calendar, Gauge, Wallet, Note, Close, Shield, Car }

/** آیکون‌های خطی با Canvas؛ بدون وابستگی به کتابخانه آیکون. */
@Composable
fun CarchiIcon(
    icon: CIcon,
    modifier: Modifier = Modifier,
    color: Color = Ink,
    strokeWidth: Float = 1.8f,
) {
    Canvas(modifier) { drawCarchiIcon(icon, color, strokeWidth) }
}

private fun DrawScope.drawCarchiIcon(icon: CIcon, color: Color, strokeWidth: Float) {
    val u = size.minDimension / 24f
    val stroke = Stroke(width = strokeWidth * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun p(x: Float, y: Float) = Offset(x * u, y * u)
    fun path(block: Path.() -> Unit) = Path().apply(block)

    when (icon) {
        CIcon.Home -> drawPath(
            path {
                moveTo(3f * u, 10.5f * u)
                lineTo(12f * u, 3f * u)
                lineTo(21f * u, 10.5f * u)
                lineTo(21f * u, 21f * u)
                lineTo(3f * u, 21f * u)
                close()
            },
            color = color,
            style = stroke,
        )

        CIcon.History -> {
            drawCircle(color, radius = 9f * u, center = p(12f, 12f), style = stroke)
            drawLine(color, p(12f, 7f), p(12f, 12f), strokeWidth * u, StrokeCap.Round)
            drawLine(color, p(12f, 12f), p(15f, 14f), strokeWidth * u, StrokeCap.Round)
        }

        CIcon.Settings -> {
            listOf(7f, 12f, 17f).forEach { y ->
                drawLine(color, p(4f, y), p(20f, y), strokeWidth * u, StrokeCap.Round)
            }
            drawCircle(color, radius = 2.1f * u, center = p(8f, 7f), style = Stroke(width = 1.6f * u))
            drawCircle(color, radius = 2.1f * u, center = p(15f, 12f), style = Stroke(width = 1.6f * u))
            drawCircle(color, radius = 2.1f * u, center = p(10f, 17f), style = Stroke(width = 1.6f * u))
        }

        CIcon.Plus -> {
            drawLine(color, p(12f, 5f), p(12f, 19f), strokeWidth * u, StrokeCap.Round)
            drawLine(color, p(5f, 12f), p(19f, 12f), strokeWidth * u, StrokeCap.Round)
        }

        CIcon.Bell -> {
            drawPath(
                path {
                    moveTo(18f * u, 8f * u)
                    cubicTo(18f * u, 4.7f * u, 15.3f * u, 2f * u, 12f * u, 2f * u)
                    cubicTo(8.7f * u, 2f * u, 6f * u, 4.7f * u, 6f * u, 8f * u)
                    cubicTo(6f * u, 15f * u, 3f * u, 15f * u, 3f * u, 17f * u)
                    lineTo(21f * u, 17f * u)
                    cubicTo(21f * u, 15f * u, 18f * u, 15f * u, 18f * u, 8f * u)
                    close()
                },
                color = color,
                style = stroke,
            )
            drawLine(color, p(10f, 21f), p(14f, 21f), strokeWidth * u, StrokeCap.Round)
        }

        CIcon.Filter -> {
            drawLine(color, p(4f, 6f), p(20f, 6f), strokeWidth * u, StrokeCap.Round)
            drawLine(color, p(7f, 12f), p(17f, 12f), strokeWidth * u, StrokeCap.Round)
            drawLine(color, p(10f, 18f), p(14f, 18f), strokeWidth * u, StrokeCap.Round)
        }

        CIcon.Check -> drawPath(
            path {
                moveTo(5f * u, 13f * u)
                lineTo(9f * u, 17f * u)
                lineTo(19f * u, 7f * u)
            },
            color = color,
            style = stroke,
        )

        CIcon.Chevron -> drawPath(
            path {
                moveTo(15f * u, 18f * u)
                lineTo(9f * u, 12f * u)
                lineTo(15f * u, 6f * u)
            },
            color = color,
            style = stroke,
        )

        CIcon.Calendar -> {
            drawRoundRect(
                color = color,
                topLeft = p(3f, 5f),
                size = Size(18f * u, 16f * u),
                cornerRadius = CornerRadius(3f * u),
                style = stroke,
            )
            drawLine(color, p(8f, 3f), p(8f, 7f), strokeWidth * u, StrokeCap.Round)
            drawLine(color, p(16f, 3f), p(16f, 7f), strokeWidth * u, StrokeCap.Round)
            drawLine(color, p(3f, 11f), p(21f, 11f), strokeWidth * u)
        }

        CIcon.Gauge -> {
            drawArc(
                color = color,
                startAngle = 160f,
                sweepAngle = 220f,
                useCenter = false,
                topLeft = p(3f, 3f),
                size = Size(18f * u, 18f * u),
                style = stroke,
            )
            drawLine(color, p(12f, 13f), p(16f, 9f), strokeWidth * u, StrokeCap.Round)
        }

        CIcon.Wallet -> {
            drawRoundRect(
                color = color,
                topLeft = p(2f, 6f),
                size = Size(20f * u, 13f * u),
                cornerRadius = CornerRadius(3f * u),
                style = stroke,
            )
            drawCircle(color, radius = 2.2f * u, center = p(16.5f, 12.5f), style = Stroke(width = 1.5f * u))
        }

        CIcon.Note -> {
            drawLine(color, p(4f, 7f), p(20f, 7f), strokeWidth * u, StrokeCap.Round)
            drawLine(color, p(4f, 12f), p(20f, 12f), strokeWidth * u, StrokeCap.Round)
            drawLine(color, p(4f, 17f), p(14f, 17f), strokeWidth * u, StrokeCap.Round)
        }

        CIcon.Close -> {
            drawLine(color, p(6f, 6f), p(18f, 18f), strokeWidth * u, StrokeCap.Round)
            drawLine(color, p(18f, 6f), p(6f, 18f), strokeWidth * u, StrokeCap.Round)
        }

        CIcon.Shield -> drawPath(
            path {
                moveTo(12f * u, 3f * u)
                lineTo(20f * u, 6f * u)
                lineTo(20f * u, 11f * u)
                cubicTo(20f * u, 16f * u, 16.5f * u, 19f * u, 12f * u, 21f * u)
                cubicTo(7.5f * u, 19f * u, 4f * u, 16f * u, 4f * u, 11f * u)
                lineTo(4f * u, 6f * u)
                close()
            },
            color = color,
            style = stroke,
        )

        CIcon.Car -> {
            drawPath(
                path {
                    moveTo(4f * u, 16f * u)
                    lineTo(4f * u, 13f * u)
                    lineTo(6.5f * u, 8.5f * u)
                    lineTo(17.5f * u, 8.5f * u)
                    lineTo(20f * u, 13f * u)
                    lineTo(20f * u, 16f * u)
                },
                color = color,
                style = stroke,
            )
            drawLine(color, p(4f, 13f), p(20f, 13f), strokeWidth * u)
            drawCircle(color, radius = 2f * u, center = p(7.5f, 16f), style = Stroke(width = 1.5f * u))
            drawCircle(color, radius = 2f * u, center = p(16.5f, 16f), style = Stroke(width = 1.5f * u))
        }
    }
}

@Composable
fun IconTile(
    icon: CIcon,
    modifier: Modifier = Modifier,
    fg: Color = Brand,
    bg: Color = BrandSoft,
    size: Dp = 38.dp,
) {
    Box(
        modifier.size(size).background(bg, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        CarchiIcon(icon, Modifier.size(size * 0.46f), color = fg, strokeWidth = 2f)
    }
}

/* ---------------- حلقه سلامت ---------------- */

@Composable
fun HealthRing(ok: Int, total: Int, modifier: Modifier = Modifier) {
    val fraction = if (total == 0) 0f else ok.toFloat() / total
    val tone = when {
        fraction >= 0.7f -> OkColor
        fraction >= 0.4f -> NearColor
        else -> OverColor
    }
    Box(modifier.size(52.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val width = 5.dp.toPx()
            val inset = width / 2
            val arcSize = Size(size.width - width, size.height - width)
            drawArc(
                color = Color(0xFFEDF0F5),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = width, cap = StrokeCap.Round),
            )
            if (fraction > 0f) {
                drawArc(
                    color = tone,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = width, cap = StrokeCap.Round),
                )
            }
        }
        Text(
            "${ok.fa()}/${total.fa()}",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Ink,
        )
    }
}

/* ---------------- نوار پایین و FAB ---------------- */

@Composable
fun CarchiBottomBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = listOf(
        "وضعیت" to CIcon.Home,
        "تاریخچه" to CIcon.History,
        "تنظیمات" to CIcon.Settings,
    )
    Surface(
        color = Color.White,
        shadowElevation = 18.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .navigationBarsPadding()
                .height(66.dp)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, (label, icon) ->
                val active = selected == index
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelect(index) }
                        .padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CarchiIcon(
                        icon,
                        Modifier.size(21.dp),
                        color = if (active) Brand else Color(0xFF98A2B3),
                        strokeWidth = if (active) 2.1f else 1.8f,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        label,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) Brand else Color(0xFF98A2B3),
                    )
                }
            }
        }
    }
}

@Composable
fun CarchiFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        color = Brand,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 12.dp,
        modifier = modifier.height(48.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CarchiIcon(CIcon.Plus, Modifier.size(16.dp), color = Color.White, strokeWidth = 2.3f)
            Spacer(Modifier.width(7.dp))
            Text("ثبت سرویس", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun CarchiChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = if (selected) Ink else Color.White,
        shape = RoundedCornerShape(999.dp),
        border = if (selected) null else BorderStroke(1.dp, Line),
        modifier = modifier,
    ) {
        Text(
            text,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else Color(0xFF475467),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

/* ---------------- Previews ---------------- */

@Preview(showBackground = true, backgroundColor = 0xFFF6F7FB, locale = "fa")
@Composable
private fun PreviewTags() {
    PreviewShell {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Tag("تخمینی")
            Tag("رسمی", fg = OkColor, bg = OkColor.copy(alpha = 0.12f))
            Tag("دستی", fg = Brand, bg = BrandSoft)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF6F7FB, locale = "fa")
@Composable
private fun PreviewButtons() {
    PreviewShell {
        Column(Modifier.padding(16.dp)) {
            PrimaryButton("ذخیره", onClick = {})
            Spacer(Modifier.height(8.dp))
            ActionTile("بازگشت به پیش‌فرض", onClick = {})
            Spacer(Modifier.height(8.dp))
            ActionTile("حذف", onClick = {}, tone = OverColor)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF6F7FB, locale = "fa")
@Composable
private fun PreviewSectionCard() {
    PreviewShell {
        Column(Modifier.padding(16.dp)) {
            SectionCard("درباره") {
                InfoRow("کاتالوگ", "نسخه ۴")
                InfoRow("مدل‌ها", "۴۵۵")
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF6F7FB, locale = "fa")
@Composable
private fun PreviewBottomBar() {
    PreviewShell {
        Box(Modifier.fillMaxSize()) {
            CarchiBottomBar(selected = 0, onSelect = {}, modifier = Modifier.align(Alignment.BottomCenter))
            CarchiFab({}, Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 82.dp))
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF6F7FB, locale = "fa")
@Composable
private fun PreviewFields() {
    PreviewShell {
        Column(Modifier.padding(16.dp)) {
            PickerField("برند", "ایران خودرو", listOf("ایران خودرو", "سایپا"), onSelect = {})
            Spacer(Modifier.height(12.dp))
            NumberField("120000", {}, "کیلومتر فعلی", placeholder = "مثلاً ۱۲۰۰۰۰")
        }
    }
}
