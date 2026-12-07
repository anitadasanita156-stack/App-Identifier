package com.rupam.appidentifier

import android.content.pm.ApplicationInfo
import android.media.AudioManager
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

data class AppInfo(
    val name: String,
    val packageName: String,
    val version: String,
    val isSystem: Boolean
)

class MainActivity : ComponentActivity() {

    private fun loadApps(): List<AppInfo> {
        val pm = packageManager

        return pm.getInstalledApplications(0).map { app ->
            val version = try {
                pm.getPackageInfo(app.packageName, 0).versionName ?: "Unknown"
            } catch (e: Exception) {
                "Unknown"
            }

            AppInfo(
                name = pm.getApplicationLabel(app).toString(),
                packageName = app.packageName,
                version = version,
                isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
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

private val DarkBlue = Color(0xFF16466D)

@Composable
fun AppIdentifierScreen(
    onScan: suspend () -> List<AppInfo>
) {
    var apps by remember { mutableStateOf(emptyList<AppInfo>()) }
    var scanning by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    var showList by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<AppInfo?>(null) }

    val progress = remember { Animatable(0f) }
    val tone = remember {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    }

    DisposableEffect(Unit) {
        onDispose { tone.release() }
    }

    LaunchedEffect(scanning) {
        if (scanning) {
            progress.snapTo(0f)

            coroutineScope {
                val scanTask = async {
                    onScan()
                }

                val ringTask = launch {
                    progress.animateTo(
                        1f,
                        animationSpec = tween(
                            durationMillis = 5000,
                            easing = LinearEasing
                        )
                    )
                }

                val soundTask = launch {
                    repeat(5) {
                        delay(950)
                        tone.startTone(
                            ToneGenerator.TONE_PROP_BEEP,
                            120
                        )
                    }
                }

                ringTask.join()
                apps = scanTask.await()
                soundTask.cancel()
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

        OceanBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(Modifier.height(30.dp))

            Text(
                "APP IDENTIFIER",
                fontSize = 29.sp,
                fontWeight = FontWeight.ExtraBold,
                color = DarkBlue
            )

            Text(
                "SMART APPLICATION SCANNER",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = DarkBlue.copy(alpha = 0.75f)
            )

            Spacer(Modifier.height(25.dp))

            if (!showList) {

                GlassPanel(Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Text(
                            when {
                                scanning -> "SCANNING DEVICE"
                                completed -> "SCAN COMPLETED"
                                else -> "READY TO SCAN"
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = DarkBlue
                        )

                        Spacer(Modifier.height(12.dp))

                        ScannerRing(
                            progress = progress.value,
                            active = scanning
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            when {
                                scanning -> "SCANNING..."
                                completed -> "SCAN SUCCESSFUL"
                                else -> "YOUR DEVICE IS READY"
                            },
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = DarkBlue
                        )

                        Spacer(Modifier.height(7.dp))

                        Text(
                            if (scanning)
                                "PLEASE WAIT WHILE WE SCAN YOUR APPS"
                            else
                                "TAP BELOW TO IDENTIFY INSTALLED APPS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkBlue.copy(alpha = 0.75f)
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                GlassButton(
                    text = if (scanning) "SCANNING..." else "SCAN",
                    enabled = !scanning
                ) {
                    completed = false
                    scanning = true
                }

                if (completed) {
                    Spacer(Modifier.height(16.dp))

                    GlassPanel(Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {

                            Text(
                                "TOTAL INSTALLED APPS",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DarkBlue
                            )

                            Text(
                                "${apps.size}",
                                fontSize = 50.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF087FC2)
                            )

                            GlassButton("VIEW ALL APPS") {
                                showList = true
                            }
                        }
                    }
                }

            } else {

                GlassPanel(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    ) {

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "INSTALLED APPS",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DarkBlue
                            )

                            Text(
                                "${apps.size} APPS",
                                fontWeight = FontWeight.ExtraBold,
                                color = DarkBlue
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = {
                                Text(
                                    "SEARCH APPS",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )

                        Spacer(Modifier.height(10.dp))

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                filtered,
                                key = { it.packageName }
                            ) { app ->

                                GlassPanel(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selected = app
                                        }
                                ) {
                                    Column(
                                        Modifier.padding(
                                            horizontal = 13.dp,
                                            vertical = 11.dp
                                        )
                                    ) {

                                        Text(
                                            app.name,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = DarkBlue
                                        )

                                        Text(
                                            if (app.isSystem)
                                                "SYSTEM APP"
                                            else
                                                "USER APP",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF168BC7)
                                        )
                                    }
                                }
                            }
                        }

                        GlassButton("BACK") {
                            showList = false
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                "DEVELOPED BY RUPAM DAS",
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp,
                color = DarkBlue
            )

            Spacer(Modifier.height(12.dp))
        }
    }

    selected?.let { app ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = {
                Text(
                    app.name,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column {
                    Text("PACKAGE: ${app.packageName}")
                    Text("VERSION: ${app.version}")
                    Text(
                        if (app.isSystem) "SYSTEM APP"
                        else "USER APP"
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selected = null }) {
                    Text(
                        "CLOSE",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        )
    }
}

@Composable
fun ScannerRing(
    progress: Float,
    active: Boolean
) {
    val pulse = rememberInfiniteTransition(label = "ringPulse")

    val glow by pulse.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Canvas(Modifier.size(275.dp)) {

        val radius = size.minDimension / 2 - 23.dp.toPx()
        val center = Offset(size.width / 2, size.height / 2)
        val stroke = 27.dp.toPx()

        val topLeft = Offset(
            center.x - radius,
            center.y - radius
        )

        val ringSize = Size(radius * 2, radius * 2)

        // Glass shadow behind the ring
        drawCircle(
            color = Color(0xFF55BDEB).copy(alpha = 0.12f),
            radius = radius + 15.dp.toPx(),
            center = center
        )

        // Empty transparent center: no water fill.
        // Glass ring track with a small bottom gap.
        drawArc(
            color = Color.White.copy(alpha = 0.95f),
            startAngle = 95f,
            sweepAngle = 350f,
            useCenter = false,
            topLeft = topLeft,
            size = ringSize,
            style = Stroke(
                width = stroke,
                cap = StrokeCap.Round
            )
        )

        // Subtle glass highlight around the track
        drawArc(
            color = Color(0xFF55BDEB).copy(alpha = 0.22f),
            startAngle = 95f,
            sweepAngle = 350f,
            useCenter = false,
            topLeft = topLeft,
            size = ringSize,
            style = Stroke(
                width = stroke + 9.dp.toPx(),
                cap = StrokeCap.Round
            )
        )

        // Main moving scan progress
        if (active || progress > 0f) {
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(
                        Color(0xFFB9F5FF),
                        Color(0xFF25A9E8),
                        Color(0xFF0078C5),
                        Color(0xFF83E5FF)
                    )
                ),
                startAngle = 95f,
                sweepAngle = 350f * progress,
                useCenter = false,
                topLeft = topLeft,
                size = ringSize,
                style = Stroke(
                    width = stroke,
                    cap = StrokeCap.Round
                )
            )
        }

        // Glossy light moving on the ring
        val shineAngle = 95f + (350f * progress)

        drawArc(
            color = Color.White.copy(
                alpha = if (active) glow else 0.35f
            ),
            startAngle = shineAngle,
            sweepAngle = 12f,
            useCenter = false,
            topLeft = topLeft,
            size = ringSize,
            style = Stroke(
                width = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
        )
    }
}

@Composable
fun OceanBackground() {

    val transition = rememberInfiniteTransition(label = "ocean")

    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            tween(8500, easing = LinearEasing)
        ),
        label = "wave"
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFEAF9FF),
                        Color(0xFFD7F2FF),
                        Color(0xFFB5E8FF)
                    )
                )
            )
    ) {

        Canvas(Modifier.fillMaxSize()) {

            val width = size.width
            val height = size.height

            // Left-side blue glow
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color.White.copy(alpha = 0.9f),
                        Color.Transparent
                    )
                ),
                radius = width * 0.58f,
                center = Offset(0f, height * 0.35f)
            )

            // Right-side blue glow
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color(0xFF65CFFF).copy(alpha = 0.38f),
                        Color.Transparent
                    )
                ),
                radius = width * 0.65f,
                center = Offset(width, height * 0.52f)
            )

            // Three moving ocean layers
            for (layer in 0..2) {

                val base = height * (0.83f + layer * 0.055f)
                val amplitude = height * (0.018f + layer * 0.006f)

                val path = Path().apply {
                    moveTo(0f, base)

                    for (i in 0..100) {
                        val x = width * i / 100f

                        val y = base +
                            sin(
                                i / 100f * 2f * PI +
                                    phase + layer * 1.4f
                            ) * amplitude

                        lineTo(x, y.toFloat())
                    }

                    lineTo(width, height)
                    lineTo(0f, height)
                    close()
                }

                drawPath(
                    path,
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF83E2FF).copy(alpha = 0.38f),
                            Color(0xFF168ED0).copy(alpha = 0.72f)
                        )
                    )
                )
            }
        }
    }
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.border(
            1.4.dp,
            Brush.linearGradient(
                listOf(
                    Color.White,
                    Color(0xFF8ADFFF).copy(alpha = 0.7f),
                    Color.White.copy(alpha = 0.65f)
                )
            ),
            RoundedCornerShape(25.dp)
        ),
        shape = RoundedCornerShape(25.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0x99FFFFFF)
        ),
        elevation = CardDefaults.cardElevation(7.dp)
    ) {
        Column(content = content)
    }
}

@Composable
fun GlassButton(
    text: String,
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
                Color.White,
                RoundedCornerShape(22.dp)
            ),
        shape = RoundedCornerShape(22.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF82D0F5),
            contentColor = DarkBlue,
            disabledContainerColor = Color(0xFFB7DDED)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 8.dp,
            pressedElevation = 2.dp
        )
    ) {
        Text(
            text,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.2.sp
        )
    }
}
