package com.rupam.appidentifier

import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.drawable.Drawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import kotlin.math.*

data class AppInfo(
    val name: String,
    val packageName: String,
    val version: String,
    val isSystem: Boolean,
    val icon: Bitmap
)

data class AppPalette(
    val name: String,
    val primary: Color,
    val secondary: Color,
    val glow: Color,
    val background: Color,
    val light: Color,
    val dark: Color
)

private val palettes = listOf(
    AppPalette(
        "RED",
        Color(0xFFE53950),
        Color(0xFFFF8290),
        Color(0xFFFFA1AA),
        Color(0xFFFFF0F1),
        Color(0xFFFFD9DD),
        Color(0xFF8F1830)
    ),
    AppPalette(
        "BLUE",
        Color(0xFF078BD0),
        Color(0xFF65D5FF),
        Color(0xFF9BEAFF),
        Color(0xFFEAF9FF),
        Color(0xFFBCEBFF),
        Color(0xFF07517F)
    ),
    AppPalette(
        "GREEN",
        Color(0xFF159B69),
        Color(0xFF69DCA8),
        Color(0xFF9AFFCE),
        Color(0xFFEFFFF6),
        Color(0xFFC4F5DC),
        Color(0xFF075D40)
    ),
    AppPalette(
        "YELLOW",
        Color(0xFFD39A08),
        Color(0xFFFFD45B),
        Color(0xFFFFE89A),
        Color(0xFFFFFAE9),
        Color(0xFFFFEDB4),
        Color(0xFF795400)
    )
)

class MainActivity : ComponentActivity() {

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        val width = drawable.intrinsicWidth.coerceAtLeast(1)
        val height = drawable.intrinsicHeight.coerceAtLeast(1)

        val bitmap = Bitmap.createBitmap(
            width.coerceAtMost(256),
            height.coerceAtMost(256),
            Bitmap.Config.ARGB_8888
        )

        val canvas = AndroidCanvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)

        return bitmap
    }

    private fun loadApps(): List<AppInfo> {
        val pm = packageManager

        return pm.getInstalledApplications(0).mapNotNull { app ->
            try {
                val packageInfo = pm.getPackageInfo(app.packageName, 0)

                val icon = drawableToBitmap(
                    pm.getApplicationIcon(app)
                )

                AppInfo(
                    name = pm.getApplicationLabel(app).toString(),
                    packageName = app.packageName,
                    version = packageInfo.versionName ?: "UNKNOWN",
                    isSystem = (
                        app.flags and ApplicationInfo.FLAG_SYSTEM
                    ) != 0,
                    icon = icon
                )
            } catch (_: Exception) {
                null
            }
        }.sortedBy { it.name.lowercase() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = android.graphics.Color.rgb(220, 245, 255)
        window.navigationBarColor = android.graphics.Color.rgb(220, 245, 255)

        setContent {
            MaterialTheme {
                AppIdentifierScreen {
                    withContext(Dispatchers.IO) {
                        loadApps()
                    }
                }
            }
        }
    }
}

@Composable
fun AppIdentifierScreen(
    onScan: suspend () -> List<AppInfo>
) {
    var palette by remember { mutableStateOf(palettes[1]) }
    var menuOpen by remember { mutableStateOf(false) }

    var apps by remember { mutableStateOf(emptyList<AppInfo>()) }
    var scanning by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }

    var screen by remember { mutableStateOf("HOME") }
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<AppInfo?>(null) }

    val progress = remember { Animatable(0f) }
    val tone = remember {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    }

    DisposableEffect(Unit) {
        onDispose {
            tone.release()
        }
    }

    LaunchedEffect(scanning) {
        if (scanning) {
            progress.snapTo(0f)

            coroutineScope {
                val scanTask = async {
                    onScan()
                }

                val beepTask = launch {
                    repeat(5) {
                        delay(950)
                        tone.startTone(
                            ToneGenerator.TONE_PROP_BEEP,
                            120
                        )
                    }
                }

                progress.animateTo(
                    1f,
                    tween(5000, easing = LinearEasing)
                )

                apps = scanTask.await()
                beepTask.cancel()
            }

            scanning = false
            completed = true
        }
    }

    val visibleApps = remember(apps, search, screen) {
        apps.filter { app ->
            val matches = app.name.contains(search, true) ||
                app.packageName.contains(search, true)

            when (screen) {
                "INSTALLED" -> matches && !app.isSystem
                "MOBILE" -> matches && app.isSystem
                else -> matches
            }
        }
    }

    Box(Modifier.fillMaxSize()) {

        OceanBackground(palette)

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp)
        ) {

            // HEADER

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "APP",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = palette.primary,
                        letterSpacing = 4.sp
                    )

                    Text(
                        "IDENTIFIER",
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Black,
                        color = palette.dark,
                        letterSpacing = 1.sp
                    )
                }

                Box {
                    GlassCircle(palette) {
                        Text(
                            "⋮",
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Black,
                            color = palette.dark
                        )
                    }

                    Box(
                        Modifier
                            .matchParentSize()
                            .clickable { menuOpen = true }
                    )

                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false }
                    ) {
                        Text(
                            "SELECT THEME",
                            Modifier.padding(14.dp),
                            fontWeight = FontWeight.Black
                        )

                        palettes.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment =
                                            Alignment.CenterVertically
                                    ) {
                                        Box(
                                            Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(option.primary)
                                        )

                                        Spacer(Modifier.width(12.dp))

                                        Text(
                                            option.name,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                },
                                onClick = {
                                    palette = option
                                    menuOpen = false
                                }
                            )
                        }
                    }
                }
            }

            // HOME SCREEN

            if (screen == "HOME") {

                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        ScannerRing(
                            progress = progress.value,
                            active = scanning,
                            palette = palette
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            when {
                                scanning -> "SCANNING..."
                                completed -> "SCAN COMPLETE"
                                else -> "SYSTEM READY"
                            },
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Black,
                            color = palette.dark,
                            letterSpacing = 1.5.sp
                        )

                        if (completed) {
                            Text(
                                "${apps.size} APPS DETECTED",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                color = palette.primary
                            )
                        }
                    }
                }

                PremiumButton(
                    "START SCANNING",
                    palette,
                    !scanning
                ) {
                    completed = false
                    scanning = true
                }

                if (completed) {
                    Spacer(Modifier.height(14.dp))

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        SmallMenuButton(
                            "APPS",
                            apps.size,
                            palette,
                            Modifier.weight(1f)
                        ) {
                            screen = "APPS"
                        }

                        SmallMenuButton(
                            "INSTALLED",
                            apps.count { !it.isSystem },
                            palette,
                            Modifier.weight(1f)
                        ) {
                            screen = "INSTALLED"
                        }

                        SmallMenuButton(
                            "MOBILE",
                            apps.count { it.isSystem },
                            palette,
                            Modifier.weight(1f)
                        ) {
                            screen = "MOBILE"
                        }
                    }
                }
            }

            // APP LIST SCREENS

            else {

                val title = when (screen) {
                    "INSTALLED" -> "INSTALLED APPS"
                    "MOBILE" -> "MOBILE APPS"
                    else -> "ALL APPS"
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = palette.dark
                    )

                    Text(
                        "${visibleApps.size}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = palette.primary
                    )
                }

                GlassPanel(palette, Modifier.fillMaxWidth()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "⌕",
                            fontSize = 25.sp,
                            color = palette.primary
                        )

                        Spacer(Modifier.width(10.dp))

                        BasicTextField(
                            value = search,
                            onValueChange = { search = it },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                color = palette.dark,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            decorationBox = { inner ->
                                Box {
                                    if (search.isEmpty()) {
                                        Text(
                                            "SEARCH APPLICATIONS",
                                            color = palette.dark.copy(
                                                alpha = 0.55f
                                            ),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    inner()
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                LazyColumn(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        visibleApps,
                        key = { it.packageName }
                    ) { app ->

                        AppCard(app, palette) {
                            selected = app
                        }
                    }
                }

                PremiumButton("BACK TO HOME", palette) {
                    search = ""
                    screen = "HOME"
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                "DEVELOPED BY RUPAM DAS",
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp,
                color = palette.dark
            )
        }
    }

    selected?.let { app ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = {
                Text(
                    app.name.uppercase(),
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(
                        bitmap = app.icon.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(60.dp)
                    )

                    Text(
                        "PACKAGE: ${app.packageName}",
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "VERSION: ${app.version}",
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        if (app.isSystem) "SYSTEM APP" else "USER APP",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selected = null }) {
                    Text(
                        "CLOSE",
                        fontWeight = FontWeight.Black
                    )
                }
            }
        )
    }
}

// SCANNER RING

@Composable
fun ScannerRing(
    progress: Float,
    active: Boolean,
    palette: AppPalette
) {
    val transition = rememberInfiniteTransition(label = "ring")

    val breathe by transition.animateFloat(
        0.98f,
        1.02f,
        infiniteRepeatable(
            tween(2200, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "breathe"
    )

    Canvas(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(12.dp)
            .graphicsLayer {
                scaleX = breathe
                scaleY = breathe
            }
    ) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = size.minDimension * 0.37f
        val stroke = 22.dp.toPx()

        val arcSize = Size(radius * 2, radius * 2)
        val topLeft = Offset(
            center.x - radius,
            center.y - radius
        )

        // OUTER GLOW

        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    palette.glow.copy(alpha = 0.45f),
                    palette.secondary.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center,
                radius * 1.75f
            ),
            radius = radius * 1.75f,
            center = center
        )

        // DARK OUTER RIM

        drawCircle(
            color = palette.dark.copy(alpha = 0.25f),
            radius = radius + stroke,
            center = center,
            style = Stroke(2.dp.toPx())
        )

        // TRACK

        drawArc(
            color = palette.dark.copy(alpha = 0.12f),
            startAngle = 125f,
            sweepAngle = 350f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(stroke, cap = StrokeCap.Round)
        )

        // PROGRESS GLOW

        if (progress > 0f) {
            drawArc(
                color = palette.primary.copy(alpha = 0.30f),
                startAngle = 125f,
                sweepAngle = 350f * progress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(
                    stroke * 1.8f,
                    cap = StrokeCap.Round
                )
            )

            // SOLID PROGRESS

            drawArc(
                brush = Brush.linearGradient(
                    listOf(
                        palette.secondary,
                        palette.primary,
                        palette.glow
                    )
                ),
                startAngle = 125f,
                sweepAngle = 350f * progress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(
                    stroke,
                    cap = StrokeCap.Round
                )
            )
        }

        // INNER RIM

        drawCircle(
            color = palette.dark.copy(alpha = 0.12f),
            radius = radius - stroke * 0.65f,
            center = center,
            style = Stroke(2.dp.toPx())
        )
    }
}

// OCEAN BACKGROUND

@Composable
fun OceanBackground(palette: AppPalette) {

    val transition = rememberInfiniteTransition(label = "waves")

    val phase by transition.animateFloat(
        0f,
        (2f * PI).toFloat(),
        infiniteRepeatable(
            tween(10000, easing = LinearEasing)
        ),
        label = "wave"
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.background,
                        palette.light,
                        palette.secondary.copy(alpha = 0.55f)
                    )
                )
            )
    ) {

        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // SIDE GLOW

            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color.Transparent
                    ),
                    Offset(0f, h * 0.35f),
                    w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(0f, h * 0.35f)
            )

            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        palette.glow.copy(alpha = 0.40f),
                        Color.Transparent
                    ),
                    Offset(w, h * 0.5f),
                    w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w, h * 0.5f)
            )

            // MULTIPLE WAVES

            for (layer in 0..3) {

                val base = h * (0.82f + layer * 0.045f)
                val amplitude = h * (0.018f + layer * 0.005f)

                val path = Path().apply {
                    moveTo(0f, base)

                    for (i in 0..150) {
                        val x = w * i / 150f

                        val wave1 = sin(
                            i / 150f * 2f * PI +
                                phase + layer * 1.2f
                        )

                        val wave2 = sin(
                            i / 150f * 4f * PI -
                                phase * 0.6f
                        ) * 0.25

                        val y = base +
                            (wave1 + wave2) * amplitude

                        lineTo(x, y.toFloat())
                    }

                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }

                drawPath(
                    path,
                    Brush.verticalGradient(
                        listOf(
                            palette.secondary.copy(
                                alpha = 0.18f + layer * 0.06f
                            ),
                            palette.primary.copy(
                                alpha = 0.45f + layer * 0.10f
                            )
                        ),
                        startY = base - amplitude,
                        endY = h
                    )
                )
            }
        }
    }
}

// GLASS PANEL

@Composable
fun GlassPanel(
    palette: AppPalette,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.border(
            1.dp,
            Brush.linearGradient(
                listOf(
                    Color.White,
                    palette.secondary.copy(alpha = 0.75f),
                    palette.primary.copy(alpha = 0.25f)
                )
            ),
            RoundedCornerShape(22.dp)
        ),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.63f)
        ),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Column(content = content)
    }
}

// APP CARD

@Composable
fun AppCard(
    app: AppInfo,
    palette: AppPalette,
    onClick: () -> Unit
) {
    GlassPanel(palette, Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Image(
                bitmap = app.icon.asImageBitmap(),
                contentDescription = app.name,
                modifier = Modifier
                    .size(49.dp)
                    .clip(RoundedCornerShape(13.dp))
            )

            Spacer(Modifier.width(13.dp))

            Column(Modifier.weight(1f)) {

                Text(
                    app.name.uppercase(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = palette.dark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    if (app.isSystem) "SYSTEM APP" else "INSTALLED APP",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = palette.primary
                )
            }

            Text(
                "›",
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                color = palette.primary
            )
        }
    }
}

// SMALL DASHBOARD BUTTON

@Composable
fun SmallMenuButton(
    title: String,
    count: Int,
    palette: AppPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        if (pressed) 0.95f else 1f,
        label = "buttonScale"
    )

    GlassPanel(
        palette,
        modifier
            .height(88.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable {
                pressed = true
                onClick()
                pressed = false
            }
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "$count",
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = palette.primary
            )

            Text(
                title,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = palette.dark
            )
        }
    }
}

// PREMIUM BUTTON

@Composable
fun PremiumButton(
    text: String,
    palette: AppPalette,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(59.dp)
            .border(
                1.5.dp,
                Color.White.copy(alpha = 0.90f),
                RoundedCornerShape(20.dp)
            ),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.secondary,
            contentColor = palette.dark,
            disabledContainerColor = palette.light
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 9.dp,
            pressedElevation = 2.dp
        )
    ) {
        Text(
            text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.2.sp
        )
    }
}

// GLASS CIRCLE

@Composable
fun GlassCircle(
    palette: AppPalette,
    content: @Composable () -> Unit
) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.55f))
            .border(
                1.dp,
                palette.secondary.copy(alpha = 0.8f),
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
