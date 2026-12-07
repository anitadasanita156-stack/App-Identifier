package com.rupam.appidentifier

import android.content.pm.ApplicationInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import kotlin.math.PI
import kotlin.math.sin

data class AppInfo(
    val name: String,
    val packageName: String,
    val version: String,
    val isSystem: Boolean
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

    private fun loadApps(): List<AppInfo> {
        val pm = packageManager

        return pm.getInstalledApplications(0).map { app ->
            val version = try {
                pm.getPackageInfo(app.packageName, 0).versionName
                    ?: "UNKNOWN"
            } catch (e: Exception) {
                "UNKNOWN"
            }

            AppInfo(
                name = pm.getApplicationLabel(app).toString(),
                packageName = app.packageName,
                version = version,
                isSystem = app.flags and ApplicationInfo.FLAG_SYSTEM != 0
            )
        }.sortedBy { it.name.lowercase() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
    var showList by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<AppInfo?>(null) }

    val progress = remember { Animatable(0f) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val tone = remember {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    }

    DisposableEffect(Unit) {
        val player = MediaPlayer.create(context, R.raw.ocean_waves)

        player?.apply {
            isLooping = true
            setVolume(0.25f, 0.25f)
            start()
        }

        onDispose {
            player?.release()
            tone.release()
        }
    }

    LaunchedEffect(scanning) {
        if (scanning) {
            progress.snapTo(0f)

            coroutineScope {
                val scanTask = async { onScan() }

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

    val filtered = remember(apps, search) {
        apps.filter {
            it.name.contains(search, true) ||
                it.packageName.contains(search, true)
        }
    }

    Box(Modifier.fillMaxSize()) {

        OceanBackground(palette)

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // TOP BAR
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Text(
                    "APP IDENTIFIER",
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Black,
                    color = palette.dark,
                    letterSpacing = 1.sp
                )

                Box {
                    Text(
                        "⋮",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Black,
                        color = palette.dark,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { menuOpen = true }
                            .padding(horizontal = 12.dp)
                    )

                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        modifier = Modifier.background(
                            Color.White.copy(alpha = 0.96f)
                        )
                    ) {
                        Text(
                            "CHOOSE COLOR",
                            modifier = Modifier.padding(14.dp),
                            fontWeight = FontWeight.Black,
                            color = palette.dark
                        )

                        palettes.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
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
                                            fontWeight = FontWeight.Black,
                                            fontSize = 16.sp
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

            if (!showList) {

                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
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

                        Spacer(Modifier.height(20.dp))

                        Text(
                            when {
                                scanning -> "SCANNING..."
                                completed -> "SCAN COMPLETE"
                                else -> "READY TO SCAN"
                            },
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Black,
                            color = palette.dark,
                            letterSpacing = 1.2.sp
                        )
                    }
                }

                PremiumButton(
                    if (scanning) "SCANNING..." else "SCAN",
                    palette,
                    !scanning
                ) {
                    completed = false
                    scanning = true
                }

                if (completed) {
                    Spacer(Modifier.height(15.dp))

                    GlassPanel(palette) {
                        Column(
                            Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "INSTALLED APPS",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black,
                                color = palette.dark
                            )

                            Text(
                                "${apps.size}",
                                fontSize = 43.sp,
                                fontWeight = FontWeight.Black,
                                color = palette.primary
                            )

                            PremiumButton(
                                "VIEW ALL APPS",
                                palette
                            ) {
                                showList = true
                            }
                        }
                    }
                }

            } else {

                Spacer(Modifier.height(15.dp))

                GlassPanel(
                    palette,
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    ) {

                        Text(
                            "ALL APPS  •  ${apps.size}",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black,
                            color = palette.dark
                        )

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = {
                                Text(
                                    "SEARCH APPS",
                                    fontWeight = FontWeight.Black
                                )
                            }
                        )

                        Spacer(Modifier.height(10.dp))

                        LazyColumn(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                filtered,
                                key = { it.packageName }
                            ) { app ->

                                GlassPanel(palette) {
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable { selected = app }
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            app.name.uppercase(),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Black,
                                            color = palette.dark
                                        )

                                        Text(
                                            if (app.isSystem) "SYSTEM APP"
                                            else "USER APP",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black,
                                            color = palette.primary
                                        )
                                    }
                                }
                            }
                        }

                        PremiumButton(
                            "BACK",
                            palette
                        ) {
                            showList = false
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                "DEVELOPED BY RUPAM DAS",
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.3.sp,
                color = palette.dark
            )

            Spacer(Modifier.height(10.dp))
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
                Column {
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

@Composable
fun ScannerRing(
    progress: Float,
    active: Boolean,
    palette: AppPalette
) {
    val transition = rememberInfiniteTransition(label = "ring")

    val shine by transition.animateFloat(
        0.65f,
        1f,
        infiniteRepeatable(
            tween(1100, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "shine"
    )

    val breathe by transition.animateFloat(
        0.96f,
        1.04f,
        infiniteRepeatable(
            tween(1800, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "breathe"
    )

    Canvas(Modifier.size(320.dp)) {

        val center = androidx.compose.ui.geometry.Offset(
            size.width / 2,
            size.height / 2
        )

        val radius = size.minDimension / 2 - 32.dp.toPx()
        val stroke = 30.dp.toPx()

        val topLeft = androidx.compose.ui.geometry.Offset(
            center.x - radius,
            center.y - radius
        )

        val ringSize = androidx.compose.ui.geometry.Size(
            radius * 2,
            radius * 2
        )

        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    palette.glow.copy(alpha = 0.32f),
                    Color.Transparent
                ),
                center,
                radius + 38.dp.toPx()
            ),
            radius = radius + 38.dp.toPx(),
            center = center
        )

        // OUTER GLASS RIM
        drawArc(
            Color.White.copy(alpha = 0.95f),
            95f,
            350f,
            false,
            topLeft,
            ringSize,
            style = Stroke(
                stroke + 13.dp.toPx(),
                cap = StrokeCap.Round
            )
        )

        // GLASS TRACK
        drawArc(
            palette.secondary.copy(alpha = 0.38f),
            95f,
            350f,
            false,
            topLeft,
            ringSize,
            style = Stroke(
                stroke,
                cap = StrokeCap.Round
            )
        )

        // SCAN PROGRESS
        if (progress > 0f) {
            drawArc(
                Brush.sweepGradient(
                    listOf(
                        Color.White,
                        palette.secondary,
                        palette.primary,
                        palette.glow
                    ),
                    center
                ),
                95f,
                350f * progress,
                false,
                topLeft,
                ringSize,
                style = Stroke(
                    stroke,
                    cap = StrokeCap.Round
                )
            )
        }

        // GLASS HIGHLIGHT
        drawArc(
            Color.White.copy(
                alpha = if (active) shine else 0.8f
            ),
            95f + 350f * progress,
            11f,
            false,
            topLeft,
            ringSize,
            style = Stroke(
                5.dp.toPx(),
                cap = StrokeCap.Round
            )
        )

        // INNER GLASS REFLECTION
        drawArc(
            palette.light.copy(alpha = 0.5f),
            100f,
            340f,
            false,
            androidx.compose.ui.geometry.Offset(
                center.x - radius + 5.dp.toPx(),
                center.y - radius + 5.dp.toPx()
            ),
            androidx.compose.ui.geometry.Size(
                radius * 2 - 10.dp.toPx(),
                radius * 2 - 10.dp.toPx()
            ),
            style = Stroke(2.dp.toPx())
        )
    }
}

@Composable
fun OceanBackground(palette: AppPalette) {

    val transition = rememberInfiniteTransition(label = "ocean")

    val phase by transition.animateFloat(
        0f,
        (2f * PI).toFloat(),
        infiniteRepeatable(
            tween(8000, easing = LinearEasing)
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

            drawCircle(
                Brush.radialGradient(
                    listOf(
                        Color.White.copy(alpha = 0.8f),
                        Color.Transparent
                    ),
                    androidx.compose.ui.geometry.Offset(0f, h * 0.4f),
                    w * 0.65f
                ),
                radius = w * 0.65f,
                center = androidx.compose.ui.geometry.Offset(0f, h * 0.4f)
            )

            drawCircle(
                Brush.radialGradient(
                    listOf(
                        palette.glow.copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    androidx.compose.ui.geometry.Offset(w, h * 0.5f),
                    w * 0.6f
                ),
                radius = w * 0.6f,
                center = androidx.compose.ui.geometry.Offset(w, h * 0.5f)
            )

            for (layer in 0..2) {

                val base = h * (0.85f + layer * 0.05f)
                val amplitude = h * (0.02f + layer * 0.006f)

                val path = Path().apply {
                    moveTo(0f, base)

                    for (i in 0..120) {
                        val x = w * i / 120f
                        val y = base +
                            sin(
                                i / 120f * 2f * PI +
                                    phase + layer * 1.5f
                            ) * amplitude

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
                            palette.secondary.copy(alpha = 0.38f),
                            palette.primary.copy(alpha = 0.82f)
                        )
                    )
                )
            }
        }
    }
}

@Composable
fun GlassPanel(
    palette: AppPalette,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.border(
            1.5.dp,
            Brush.linearGradient(
                listOf(
                    Color.White,
                    palette.secondary.copy(alpha = 0.7f),
                    Color.White
                )
            ),
            RoundedCornerShape(24.dp)
        ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.70f)
        ),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Column(content = content)
    }
}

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
            .height(60.dp)
            .border(
                1.5.dp,
                Color.White,
                RoundedCornerShape(22.dp)
            ),
        shape = RoundedCornerShape(22.dp),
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
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.2.sp
        )
    }
}
