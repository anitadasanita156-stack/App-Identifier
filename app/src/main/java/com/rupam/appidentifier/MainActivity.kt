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

class MainActivity : ComponentActivity() {

    private fun loadApps(): List<AppInfo> {
        val pm = packageManager

        return pm.getInstalledApplications(0).map { app ->
            val version = try {
                pm.getPackageInfo(app.packageName, 0).versionName
                    ?: "Unknown"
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

private val DeepBlue = Color(0xFF07517F)
private val OceanBlue = Color(0xFF168DCA)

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

    val context = androidx.compose.ui.platform.LocalContext.current

    val tone = remember {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    }

    DisposableEffect(Unit) {
        val player = MediaPlayer.create(context, R.raw.ocean_waves)

        player?.apply {
            isLooping = true
            setVolume(0.28f, 0.28f)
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
                val scanTask = async {
                    onScan()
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

                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 5000,
                        easing = LinearEasing
                    )
                )

                apps = scanTask.await()
                soundTask.cancel()
            }

            scanning = false
            completed = true
        }
    }

    val filteredApps = remember(apps, search) {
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

            Spacer(Modifier.height(28.dp))

            Text(
                "APP IDENTIFIER",
                fontSize = 31.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp,
                color = DeepBlue
            )

            Text(
                "SMART APPLICATION SCANNER",
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp,
                color = DeepBlue
            )

            if (!showList) {

                // No card or box behind the scanner.
                // Ring is centered in the available screen area.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        ScannerRing(
                            progress = progress.value,
                            active = scanning
                        )

                        Spacer(Modifier.height(24.dp))

                        Text(
                            when {
                                scanning -> "SCANNING..."
                                completed -> "SCAN COMPLETED"
                                else -> "READY TO SCAN"
                            },
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp,
                            color = DeepBlue
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            when {
                                scanning ->
                                    "ANALYZING INSTALLED APPLICATIONS"
                                completed ->
                                    "YOUR DEVICE SCAN IS COMPLETE"
                                else ->
                                    "TAP BELOW TO START SCANNING"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepBlue
                        )
                    }
                }

                GlassButton(
                    text = if (scanning) "SCANNING..." else "START SCAN",
                    enabled = !scanning
                ) {
                    completed = false
                    scanning = true
                }

                if (completed) {
                    Spacer(Modifier.height(15.dp))

                    GlassPanel(Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "TOTAL INSTALLED APPS",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Black,
                                color = DeepBlue
                            )

                            Text(
                                "${apps.size}",
                                fontSize = 48.sp,
                                fontWeight = FontWeight.Black,
                                color = OceanBlue
                            )

                            GlassButton("VIEW ALL APPS") {
                                showList = true
                            }
                        }
                    }
                }

            } else {

                Spacer(Modifier.height(18.dp))

                GlassPanel(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    ) {

                        Text(
                            "INSTALLED APPLICATIONS",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = DeepBlue
                        )

                        Text(
                            "${apps.size} APPLICATIONS FOUND",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = OceanBlue
                        )

                        Spacer(Modifier.height(12.dp))

                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = {
                                Text(
                                    "SEARCH APPLICATIONS",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )

                        Spacer(Modifier.height(10.dp))

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            items(
                                filteredApps,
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
                                        Modifier.padding(14.dp)
                                    ) {

                                        Text(
                                            app.name,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Black,
                                            color = DeepBlue
                                        )

                                        Text(
                                            if (app.isSystem)
                                                "SYSTEM APPLICATION"
                                            else
                                                "USER APPLICATION",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = OceanBlue
                                        )
                                    }
                                }
                            }
                        }

                        GlassButton("BACK TO SCANNER") {
                            showList = false
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                "DEVELOPED BY RUPAM DAS",
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp,
                color = DeepBlue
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
                    fontSize = 22.sp,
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
    active: Boolean
) {
    val transition = rememberInfiniteTransition(label = "glass")

    val shine by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shine"
    )

    val breathe by transition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(
            tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    Canvas(
        Modifier.size(310.dp)
    ) {

        val center = androidx.compose.ui.geometry.Offset(
            size.width / 2,
            size.height / 2
        )

        val radius = size.minDimension / 2 - 30.dp.toPx()
        val stroke = 30.dp.toPx()

        val ringTopLeft = androidx.compose.ui.geometry.Offset(
            center.x - radius,
            center.y - radius
        )

        val ringSize = androidx.compose.ui.geometry.Size(
            radius * 2,
            radius * 2
        )

        // Outer soft glass glow
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    Color(0xFF8CE7FF).copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = center,
                radius = radius + 35.dp.toPx()
            ),
            radius = radius + 35.dp.toPx(),
            center = center
        )

        // Outer glass rim
        drawArc(
            color = Color.White.copy(alpha = 0.85f),
            startAngle = 95f,
            sweepAngle = 350f,
            useCenter = false,
            topLeft = ringTopLeft,
            size = ringSize,
            style = Stroke(
                width = stroke + 12.dp.toPx(),
                cap = StrokeCap.Round
            )
        )

        // Ring base
        drawArc(
            color = Color(0xFF80CDEB).copy(alpha = 0.30f),
            startAngle = 95f,
            sweepAngle = 350f,
            useCenter = false,
            topLeft = ringTopLeft,
            size = ringSize,
            style = Stroke(
                width = stroke,
                cap = StrokeCap.Round
            )
        )

        // Main scan progress
        if (progress > 0f) {
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(
                        Color(0xFFBDF8FF),
                        Color(0xFF41C6FF),
                        Color(0xFF0079BD),
                        Color(0xFF9BEFFF)
                    ),
                    center = center
                ),
                startAngle = 95f,
                sweepAngle = 350f * progress,
                useCenter = false,
                topLeft = ringTopLeft,
                size = ringSize,
                style = Stroke(
                    width = stroke,
                    cap = StrokeCap.Round
                )
            )
        }

        // Moving glossy highlight
        drawArc(
            color = Color.White.copy(
                alpha = if (active) shine else 0.75f
            ),
            startAngle = 95f + (350f * progress),
            sweepAngle = 10f,
            useCenter = false,
            topLeft = ringTopLeft,
            size = ringSize,
            style = Stroke(
                width = 5.dp.toPx(),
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
            tween(7500, easing = LinearEasing)
        ),
        label = "wave"
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFF2FCFF),
                        Color(0xFFDDF6FF),
                        Color(0xFFB8EAFF)
                    )
                )
    ) {

        Canvas(Modifier.fillMaxSize()) {

            val w = size.width
            val h = size.height

            // Left glass glow
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color.White.copy(alpha = 0.95f),
                        Color.Transparent
                    )
                ),
                radius = w * 0.65f,
                center = androidx.compose.ui.geometry.Offset(
                    0f,
                    h * 0.38f
                )
            )

            // Right glass glow
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color(0xFF63CFFF).copy(alpha = 0.35f),
                        Color.Transparent
                    )
                ),
                radius = w * 0.60f,
                center = androidx.compose.ui.geometry.Offset(
                    w,
                    h * 0.45f
                )
            )

            // Three animated ocean wave layers
            for (layer in 0..2) {

                val base = h * (0.85f + layer * 0.05f)
                val amplitude = h * (0.018f + layer * 0.006f)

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
                            Color(0xFF8CE6FF).copy(alpha = 0.40f),
                            Color(0xFF168DCA).copy(alpha = 0.78f)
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
            1.5.dp,
            Brush.linearGradient(
                listOf(
                    Color.White,
                    Color(0xFF85DBFF),
                    Color.White
                )
            ),
            RoundedCornerShape(25.dp)
        ),
        shape = RoundedCornerShape(25.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xAFFFFFFF)
        ),
        elevation = CardDefaults.cardElevation(9.dp)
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
            .height(64.dp)
            .border(
                2.dp,
                Color.White,
                RoundedCornerShape(23.dp)
            ),
        shape = RoundedCornerShape(23.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF8AD8FA),
            contentColor = DeepBlue,
            disabledContainerColor = Color(0xFFBBDDEB)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 10.dp,
            pressedElevation = 2.dp
        )
    ) {
        Text(
            text,
            fontSize = 19.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.2.sp
        )
    }
}
