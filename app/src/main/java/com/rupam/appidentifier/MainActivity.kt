package com.rupam.appidentifier

import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas as NativeCanvas
import android.graphics.drawable.Drawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import kotlin.math.*

data class AppData(
    val name: String,
    val packageName: String,
    val version: String,
    val system: Boolean,
    val icon: Bitmap
)

data class ThemeData(
    val name: String,
    val primary: Color,
    val secondary: Color,
    val glow: Color,
    val background: Color,
    val dark: Color
)

val themes = listOf(
    ThemeData("BLUE", Color(0xFF079CFF), Color(0xFF43D9FF),
        Color(0xFF76E8FF), Color(0xFF06172F), Color(0xFFBCEFFF)),
    ThemeData("RED", Color(0xFFFF365D), Color(0xFFFF8194),
        Color(0xFFFFA0B0), Color(0xFF260B19), Color(0xFFFFD5DE)),
    ThemeData("GREEN", Color(0xFF00C88A), Color(0xFF53F0B5),
        Color(0xFF8AFFD0), Color(0xFF061F1A), Color(0xFFB8FFE2)),
    ThemeData("YELLOW", Color(0xFFFFB900), Color(0xFFFFDE65),
        Color(0xFFFFEF9B), Color(0xFF211B08), Color(0xFFFFF0B8))
)

class MainActivity : ComponentActivity() {

    private fun drawableBitmap(drawable: Drawable): Bitmap {
        val w = drawable.intrinsicWidth.coerceIn(1, 256)
        val h = drawable.intrinsicHeight.coerceIn(1, 256)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = NativeCanvas(bitmap)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        return bitmap
    }

    private fun getApps(): List<AppData> {
        val pm = packageManager

        return pm.getInstalledApplications(0).mapNotNull { info ->
            try {
                val packageInfo = pm.getPackageInfo(info.packageName, 0)

                AppData(
                    name = pm.getApplicationLabel(info).toString(),
                    packageName = info.packageName,
                    version = packageInfo.versionName ?: "UNKNOWN",
                    system = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    icon = drawableBitmap(pm.getApplicationIcon(info))
                )
            } catch (_: Exception) {
                null
            }
        }.sortedBy { it.name.lowercase() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = android.graphics.Color.rgb(5, 20, 43)
        window.navigationBarColor = android.graphics.Color.rgb(5, 20, 43)

        setContent {
            MaterialTheme {
                IdentifierApp {
                    withContext(Dispatchers.IO) {
                        getApps()
                    }
                }
            }
        }
    }
}

@Composable
fun IdentifierApp(loadApps: suspend () -> List<AppData>) {

    var theme by remember { mutableStateOf(themes[0]) }
    var menu by remember { mutableStateOf(false) }

    var apps by remember { mutableStateOf(emptyList<AppData>()) }
    var scanning by remember { mutableStateOf(false) }

    // HOME -> SCANNING -> RESULTS -> APP LIST
    var page by remember { mutableStateOf("HOME") }

    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<AppData?>(null) }

    val progress = remember { Animatable(0f) }
    val tone = remember {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    }

    DisposableEffect(Unit) {
        onDispose { tone.release() }
    }

    // SCAN PROCESS

    LaunchedEffect(scanning) {
        if (scanning) {
            progress.snapTo(0f)

            coroutineScope {
                val appTask = async {
                    loadApps()
                }

                val beepTask = launch {
                    repeat(5) {
                        delay(950)
                        tone.startTone(
                            ToneGenerator.TONE_PROP_BEEP,
                            130
                        )
                    }
                }

                progress.animateTo(
                    1f,
                    tween(5000, easing = LinearEasing)
                )

                apps = appTask.await()
                beepTask.cancel()
            }

            scanning = false

            // IMPORTANT: OPEN NEW RESULTS PAGE
            page = "RESULTS"
        }
    }

    val visibleApps = apps.filter { app ->

        val matches =
            app.name.contains(query, true) ||
            app.packageName.contains(query, true)

        matches && when (page) {
            "DOWNLOADED" -> !app.system
            "MOBILE" -> app.system
            else -> true
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(theme.background)
    ) {

        FuturisticBackground(theme)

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
                        "SYSTEM CONTROL",
                        color = theme.secondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 3.sp
                    )

                    Text(
                        "APP IDENTIFIER",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Box {

                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, theme.glow, CircleShape)
                            .clickable { menu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "⋮",
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    DropdownMenu(
                        expanded = menu,
                        onDismissRequest = { menu = false }
                    ) {
                        themes.forEach {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        it.name,
                                        fontWeight = FontWeight.Black
                                    )
                                },
                                onClick = {
                                    theme = it
                                    menu = false
                                }
                            )
                        }
                    }
                }
            }

            // HOME / SCANNER PAGE

            if (page == "HOME" || page == "SCANNING") {

                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        HologramScanner(
                            progress.value,
                            scanning,
                            theme
                        )

                        Spacer(Modifier.height(20.dp))

                        Text(
                            if (scanning) "SCANNING SYSTEM..."
                            else "SYSTEM READY",
                            color = theme.glow,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp
                        )

                        Text(
                            "READY TO ANALYZE DEVICE",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )

                        if (scanning) {
                            Spacer(Modifier.height(12.dp))

                            Text(
                                "${(progress.value * 100).toInt()}%",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                FuturisticButton(
                    if (scanning) "SCANNING..." else "START SCANNING",
                    theme,
                    !scanning
                ) {
                    if (!scanning) {
                        page = "SCANNING"
                        scanning = true
                    }
                }
            }

            // NEW RESULTS PAGE
            // SCANNER RING IS NOT COMPOSED ON THIS PAGE

            else if (page == "RESULTS") {

                Spacer(Modifier.height(12.dp))

                GlassPanel(theme) {

                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Text(
                            "SCAN COMPLETED",
                            color = theme.glow,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "${apps.size}",
                            color = Color.White,
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Black
                        )

                        Text(
                            "APPLICATIONS DETECTED",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                Text(
                    "APPLICATION MANAGER",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp
                )

                Spacer(Modifier.height(16.dp))

                // THREE MAIN BUTTONS

                ResultButton(
                    "APPS",
                    "ALL APPLICATIONS",
                    apps.size,
                    theme
                ) {
                    query = ""
                    page = "APPS"
                }

                Spacer(Modifier.height(13.dp))

                ResultButton(
                    "DOWNLOADED APPS",
                    "USER INSTALLED APPLICATIONS",
                    apps.count { !it.system },
                    theme
                ) {
                    query = ""
                    page = "DOWNLOADED"
                }

                Spacer(Modifier.height(13.dp))

                ResultButton(
                    "MOBILE APPS",
                    "PRE-INSTALLED SYSTEM APPLICATIONS",
                    apps.count { it.system },
                    theme
                ) {
                    query = ""
                    page = "MOBILE"
                }

                Spacer(Modifier.weight(1f))

                FuturisticButton(
                    "SCAN AGAIN",
                    theme
                ) {
                    page = "HOME"
                }
            }

            // APP LIST PAGE

            else {

                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        when (page) {
                            "DOWNLOADED" -> "DOWNLOADED APPS"
                            "MOBILE" -> "MOBILE APPS"
                            else -> "ALL APPS"
                        },
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )

                    Text(
                        "${visibleApps.size}",
                        color = theme.glow,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                // SEARCH

                GlassPanel(theme) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Text(
                            "⌕",
                            color = theme.glow,
                            fontSize = 25.sp
                        )

                        Spacer(Modifier.width(10.dp))

                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            ),
                            decorationBox = { inner ->
                                Box {
                                    if (query.isEmpty()) {
                                        Text(
                                            "SEARCH APPLICATIONS",
                                            color = Color.White.copy(alpha = 0.45f),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                    inner()
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // APP ICON + NAME LIST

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

                        AppItem(app, theme) {
                            selected = app
                        }
                    }
                }

                FuturisticButton(
                    "BACK TO RESULTS",
                    theme
                ) {
                    query = ""
                    page = "RESULTS"
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                "DEVELOPED BY RUPAM DAS",
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center
            )
        }
    }

    // APP DETAILS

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
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Image(
                        app.icon.asImageBitmap(),
                        null,
                        Modifier.size(65.dp)
                    )

                    Text("PACKAGE: ${app.packageName}")
                    Text("VERSION: ${app.version}")

                    Text(
                        if (app.system) "SYSTEM APP"
                        else "DOWNLOADED APP"
                    )
                }
            },

            confirmButton = {
                TextButton(onClick = { selected = null }) {
                    Text("CLOSE", fontWeight = FontWeight.Black)
                }
            }
        )
    }
}

// THREE RESULTS BUTTONS

@Composable
fun ResultButton(
    title: String,
    subtitle: String,
    count: Int,
    theme: ThemeData,
    onClick: () -> Unit
) {

    Row(
        Modifier
            .fillMaxWidth()
            .height(88.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        theme.primary.copy(alpha = 0.38f),
                        Color.White.copy(alpha = 0.09f),
                        theme.secondary.copy(alpha = 0.16f)
                    )
                )
            )
            .border(
                1.dp,
                theme.glow.copy(alpha = 0.65f),
                RoundedCornerShape(20.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(theme.primary.copy(alpha = 0.35f))
                .border(1.dp, theme.glow, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "✦",
                color = Color.White,
                fontSize = 23.sp
            )
        }

        Spacer(Modifier.width(13.dp))

        Column(Modifier.weight(1f)) {

            Text(
                title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )

            Text(
                subtitle,
                color = theme.glow,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            "$count  ›",
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Black
        )
    }
}

// HOLOGRAM SCANNER

@Composable
fun HologramScanner(
    progress: Float,
    scanning: Boolean,
    theme: ThemeData
) {

    val infinite = rememberInfiniteTransition(label = "scanner")

    val rotation by infinite.animateFloat(
        0f,
        360f,
        infiniteRepeatable(
            tween(9000, easing = LinearEasing)
        ),
        label = "rotation"
    )

    val pulse by infinite.animateFloat(
        0.96f,
        1.04f,
        infiniteRepeatable(
            tween(1800),
            RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val scanLine by infinite.animateFloat(
        -1f,
        1f,
        infiniteRepeatable(
            tween(2400, easing = LinearEasing)
        ),
        label = "scanLine"
    )

    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            },
        contentAlignment = Alignment.Center
    ) {

        ParticleField(theme, rotation)

        Canvas(Modifier.fillMaxSize()) {

            val center = Offset(size.width / 2, size.height / 2)
            val radius = size.minDimension * 0.34f

            drawCircle(
                Brush.radialGradient(
                    listOf(
                        theme.primary.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center,
                    radius * 2f
                ),
                radius * 2f,
                center
            )

            for (i in 0..2) {
                drawCircle(
                    color = theme.glow.copy(alpha = 0.18f),
                    radius = radius * (1.2f + i * 0.13f),
                    center = center,
                    style = Stroke(
                        1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(8.dp.toPx(), 9.dp.toPx()),
                            rotation + i * 30f
                        )
                    )
                )
            }

            drawCircle(
                color = Color.Black.copy(alpha = 0.32f),
                radius = radius + 13.dp.toPx(),
                center = center,
                style = Stroke(2.dp.toPx())
            )

            drawArc(
                color = Color.White.copy(alpha = 0.10f),
                startAngle = 125f,
                sweepAngle = 350f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(18.dp.toPx(), cap = StrokeCap.Round)
            )

            if (progress > 0f) {

                drawArc(
                    color = theme.primary.copy(alpha = 0.38f),
                    startAngle = 125f,
                    sweepAngle = progress * 350f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(31.dp.toPx(), cap = StrokeCap.Round)
                )

                drawArc(
                    color = theme.glow,
                    startAngle = 125f,
                    sweepAngle = progress * 350f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(18.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            val y = center.y + scanLine * radius * 0.75f

            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        theme.glow.copy(alpha = 0.8f),
                        Color.Transparent
                    )
                ),
                start = Offset(center.x - radius * 0.8f, y),
                end = Offset(center.x + radius * 0.8f, y),
                strokeWidth = 2.dp.toPx()
            )

            drawCircle(
                color = theme.glow.copy(alpha = 0.17f),
                radius = radius * 0.72f,
                center = center,
                style = Stroke(1.5.dp.toPx())
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {

            Text(
                if (scanning) "ANALYZING" else "SYSTEM",
                color = Color.White.copy(alpha = 0.70f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Black
            )

            Text(
                if (scanning) "SCAN" else "READY",
                color = Color.White,
                fontSize = 27.sp,
                fontWeight = FontWeight.Black
            )

            Text(
                "AI CORE",
                color = theme.glow,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

// PARTICLES

@Composable
fun ParticleField(theme: ThemeData, rotation: Float) {

    Canvas(Modifier.fillMaxSize()) {

        val w = size.width
        val h = size.height

        for (i in 0 until 75) {

            val angle = Math.toRadians(
                (i * 137.5 + rotation *
                    (if (i % 2 == 0) 1 else -1)).toDouble()
            )

            val distance =
                (0.12f + ((i * 37) % 100) / 135f) *
                    size.minDimension * 0.46f

            val x = w / 2 + cos(angle).toFloat() * distance
            val y = h / 2 + sin(angle).toFloat() * distance

            drawCircle(
                color = theme.glow.copy(
                    alpha = 0.28f + (i % 5) * 0.12f
                ),
                radius = (1.2f + (i % 4) * 0.65f).dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

// FUTURISTIC OCEAN BACKGROUND

@Composable
fun FuturisticBackground(theme: ThemeData) {

    val transition = rememberInfiniteTransition(label = "background")

    val phase by transition.animateFloat(
        0f,
        (2 * PI).toFloat(),
        infiniteRepeatable(
            tween(12000, easing = LinearEasing)
        ),
        label = "phase"
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        theme.background,
                        Color(0xFF092A4D),
                        Color(0xFF06162C)
                    )
                )
            )
    ) {

        Canvas(Modifier.fillMaxSize()) {

            val w = size.width
            val h = size.height

            drawCircle(
                Brush.radialGradient(
                    listOf(
                        theme.primary.copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    Offset(0f, h * 0.35f),
                    w * 0.65f
                ),
                w * 0.65f,
                Offset(0f, h * 0.35f)
            )

            drawCircle(
                Brush.radialGradient(
                    listOf(
                        theme.glow.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    Offset(w, h * 0.48f),
                    w * 0.65f
                ),
                w * 0.65f,
                Offset(w, h * 0.48f)
            )

            for (i in 0..65) {

                val x = i * 83f % w
                val y = i * 137f % h

                drawCircle(
                    theme.glow.copy(
                        alpha = 0.25f + (i % 4) * 0.12f
                    ),
                    (1 + i % 3).dp.toPx(),
                    Offset(x, y)
                )
            }

            for (layer in 0..4) {

                val base = h * (0.83f + layer * 0.035f)
                val amplitude = h * (0.014f + layer * 0.004f)

                val path = Path().apply {

                    moveTo(0f, base)

                    for (i in 0..140) {

                        val x = w * i / 140f

                        val wave1 = sin(
                            i / 140f * 2 * PI +
                                phase + layer * 1.1f
                        )

                        val wave2 = sin(
                            i / 140f * 4 * PI -
                                phase * 0.65f
                        ) * 0.3

                        lineTo(
                            x,
                            base + (
                                (wave1 + wave2) * amplitude
                            ).toFloat()
                        )
                    }

                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }

                drawPath(
                    path,
                    Brush.verticalGradient(
                        listOf(
                            theme.secondary.copy(alpha = 0.12f),
                            theme.primary.copy(alpha = 0.38f + layer * 0.06f)
                        ),
                        startY = base - amplitude,
                        endY = h
                    )
                )
            }

            for (i in 0..10) {

                val y = h * 0.12f + i * h * 0.055f

                drawLine(
                    theme.glow.copy(alpha = 0.035f),
                    Offset(0f, y),
                    Offset(w, y),
                    1.dp.toPx()
                )
            }
        }
    }
}

// GLASS PANEL

@Composable
fun GlassPanel(
    theme: ThemeData,
    content: @Composable ColumnScope.() -> Unit
) {

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.14f),
                        theme.primary.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.035f)
                    )
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        theme.glow.copy(alpha = 0.65f),
                        Color.White.copy(alpha = 0.18f),
                        theme.primary.copy(alpha = 0.30f)
                    )
                ),
                RoundedCornerShape(20.dp)
            ),
        content = content
    )
}

// APP ICON + NAME CARD

@Composable
fun AppItem(
    app: AppData,
    theme: ThemeData,
    onClick: () -> Unit
) {

    GlassPanel(theme) {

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
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
            )

            Spacer(Modifier.width(13.dp))

            Column(Modifier.weight(1f)) {

                Text(
                    app.name.uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    if (app.system) "SYSTEM APPLICATION"
                    else "DOWNLOADED APPLICATION",
                    color = theme.glow,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }

            Text(
                "›",
                color = theme.glow,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

// MAIN BUTTON

@Composable
fun FuturisticButton(
    label: String,
    theme: ThemeData,
    enabled: Boolean = true,
    onClick: () -> Unit
) {

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .border(
                1.dp,
                theme.glow.copy(alpha = 0.8f),
                RoundedCornerShape(17.dp)
            ),
        shape = RoundedCornerShape(17.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = theme.primary,
            contentColor = Color.White,
            disabledContainerColor = theme.primary.copy(alpha = 0.35f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 12.dp,
            pressedElevation = 2.dp
        )
    ) {

        Text(
            label,
            fontWeight = FontWeight.Black,
            fontSize = 15.sp,
            letterSpacing = 1.5.sp
        )
    }
}
