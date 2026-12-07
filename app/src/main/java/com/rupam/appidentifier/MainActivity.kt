package com.rupam.appidentifier

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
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

    private fun scanApps(): List<AppInfo> {
        val pm = packageManager

        return pm.getInstalledApplications(0).map { app ->

            val name = pm.getApplicationLabel(app).toString()

            val version = try {
                pm.getPackageInfo(app.packageName, 0).versionName
                    ?: "Unknown"
            } catch (e: Exception) {
                "Unknown"
            }

            AppInfo(
                name = name,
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
                AppIdentifierScreen(
                    onScan = {
                        withContext(Dispatchers.IO) {
                            scanApps()
                        }
                    }
                )
            }
        }
    }
}

private val Sky = Color(0xFFB8E7FF)
private val DeepSky = Color(0xFF64BDF4)
private val GlassWhite = Color(0x99FFFFFF)
private val DarkBlue = Color(0xFF123B60)

@Composable
fun AppIdentifierScreen(
    onScan: suspend () -> List<AppInfo>
) {
    var apps by remember { mutableStateOf(emptyList<AppInfo>()) }
    var scanning by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    var showList by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selectedApp by remember { mutableStateOf<AppInfo?>(null) }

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
                val scanJob = async(Dispatchers.IO) {
                    onScan()
                }

                val ringJob = launch {
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = 5000,
                            easing = LinearEasing
                        )
                    )
                }

                val beepJob = launch {
                    repeat(5) {
                        delay(950)
                        tone.startTone(
                            ToneGenerator.TONE_PROP_BEEP,
                            120
                        )
                    }
                }

                ringJob.join()
                apps = scanJob.await()
                beepJob.cancel()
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

    Box(modifier = Modifier.fillMaxSize()) {

        OceanBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(Modifier.height(32.dp))

            Text(
                text = "APP IDENTIFIER",
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                color = DarkBlue
            )

            Text(
                text = "SMART APPLICATION SCANNER",
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                color = DarkBlue.copy(alpha = 0.7f)
            )

            Spacer(Modifier.height(24.dp))

            if (!showList) {

                GlassPanel(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(18.dp)
                    ) {

                        Text(
                            text = if (scanning)
                                "SCANNING YOUR DEVICE"
                            else if (completed)
                                "SCAN COMPLETED"
                            else
                                "READY TO SCAN",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkBlue
                        )

                        Spacer(Modifier.height(22.dp))

                        ScannerRing(
                            progress = if (scanning) progress.value else 0f,
                            active = scanning
                        )

                        Spacer(Modifier.height(20.dp))

                        Text(
                            text = if (scanning)
                                "SCANNING..."
                            else if (completed)
                                "SCAN SUCCESSFUL"
                            else
                                "YOUR DEVICE IS READY",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkBlue
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = if (scanning)
                                "Please wait while we scan your apps"
                            else
                                "Tap below to identify installed apps",
                            fontSize = 12.sp,
                            color = DarkBlue.copy(alpha = 0.7f)
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                GlassButton(
                    text = if (scanning) "SCANNING..." else "SCAN",
                    enabled = !scanning,
                    onClick = {
                        completed = false
                        scanning = true
                    }
                )

                if (completed) {

                    Spacer(Modifier.height(22.dp))

                    GlassPanel(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "TOTAL INSTALLED APPS",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkBlue
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                text = "${apps.size}",
                                fontSize = 42.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF087CC4)
                            )

                            Spacer(Modifier.height(12.dp))

                            GlassButton(
                                text = "VIEW ALL APPS",
                                onClick = {
                                    showList = true
                                }
                            )
                        }
                    }
                }

            } else {

                GlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    ) {

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "INSTALLED APPS",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DarkBlue
                            )

                            Text(
                                text = "${apps.size} APPS",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkBlue
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Search apps") }
                        )

                        Spacer(Modifier.height(10.dp))

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            items(
                                items = filteredApps,
                                key = { it.packageName }
                            ) { app ->

                                GlassPanel(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedApp = app
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(
                                            horizontal = 12.dp,
                                            vertical = 9.dp
                                        )
                                    ) {
                                        Text(
                                            text = app.name,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DarkBlue
                                        )

                                        Text(
                                            text = if (app.isSystem)
                                                "SYSTEM APP"
                                            else
                                                "USER APP",
                                            fontSize = 9.sp,
                                            color = DeepSky,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        GlassButton(
                            text = "BACK",
                            onClick = {
                                showList = false
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "DEVELOPED BY RUPAM DAS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
                color = DarkBlue.copy(alpha = 0.8f)
            )

            Spacer(Modifier.height(12.dp))
        }
    }

    selectedApp?.let { app ->
        AlertDialog(
            onDismissRequest = {
                selectedApp = null
            },
            title = {
                Text(
                    app.name,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text("Package: ${app.packageName}")
                    Spacer(Modifier.height(8.dp))
                    Text("Version: ${app.version}")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (app.isSystem) "System App"
                        else "User App"
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedApp = null
                    }
                ) {
                    Text("CLOSE")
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
    Canvas(
        modifier = Modifier.size(235.dp)
    ) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = size.minDimension / 2 - 18.dp.toPx()
        val stroke = 19.dp.toPx()

        val circlePath = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    center.x - radius,
                    center.y - radius,
                    center.x + radius,
                    center.y + radius
                )
            )
        }

        drawCircle(
            color = Color.White.copy(alpha = 0.25f),
            radius = radius,
            center = center
        )

        clipPath(circlePath) {
            val waveLevel = if (active) {
                0.82f - progress * 0.62f
            } else {
                0.80f
            }

            val phase = progress * 2f * PI.toFloat()

            val wave = Path().apply {
                val baseY = size.height * waveLevel
                moveTo(0f, baseY)

                for (i in 0..60) {
                    val x = size.width * i / 60f
                    val y = baseY +
                        sin((i / 60f * 2f * PI).toFloat() + phase) *
                        8.dp.toPx()

                    lineTo(x, y)
                }

                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }

            drawPath(
                path = wave,
                brush = Brush.verticalGradient(
                    listOf(
                        Color(0xFF9DEBFF),
                        Color(0xFF45B9F0),
                        Color(0xFF188ED5)
                    )
                )
            )
        }

        drawArc(
            color = Color.White.copy(alpha = 0.65f),
            startAngle = 120f,
            sweepAngle = 300f,
            useCenter = false,
            style = Stroke(
                width = stroke,
                cap = StrokeCap.Round
            ),
            topLeft = Offset(
                center.x - radius,
                center.y - radius
            ),
            size = androidx.compose.ui.geometry.Size(
                radius * 2,
                radius * 2
            )
        )

        drawArc(
            brush = Brush.sweepGradient(
                listOf(
                    Color(0xFFB8F3FF),
                    Color(0xFF38A9EE),
                    Color(0xFF8BEAFF),
                    Color(0xFFB8F3FF)
                )
            ),
            startAngle = 120f,
            sweepAngle = 300f * progress,
            useCenter = false,
            style = Stroke(
                width = stroke,
                cap = StrokeCap.Round
            ),
            topLeft = Offset(
                center.x - radius,
                center.y - radius
            ),
            size = androidx.compose.ui.geometry.Size(
                radius * 2,
                radius * 2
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
            animation = tween(
                durationMillis = 9000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFEAF8FF),
                        Color(0xFFD4F0FF),
                        Color(0xFFB8E7FF)
                    )
                )
            )
    ) {

        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {

            val width = size.width
            val height = size.height

            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color.White.copy(alpha = 0.75f),
                        Color.Transparent
                    )
                ),
                radius = width * 0.55f,
                center = Offset(width * 0.05f, height * 0.30f)
            )

            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color(0xFF75D6FF).copy(alpha = 0.30f),
                        Color.Transparent
                    )
                ),
                radius = width * 0.65f,
                center = Offset(width * 0.98f, height * 0.50f)
            )

            for (layer in 0..2) {

                val baseY = height * (0.82f + layer * 0.055f)
                val amplitude = height * (0.018f + layer * 0.006f)

                val path = Path().apply {
                    moveTo(0f, baseY)

                    for (i in 0..100) {
                        val x = width * i / 100f

                        val y = baseY +
                            sin(
                                (i / 100f * 2f * PI).toFloat() +
                                    phase + layer * 1.4f
                            ) * amplitude

                        lineTo(x, y)
                    }

                    lineTo(width, height)
                    lineTo(0f, height)
                    close()
                }

                drawPath(
                    path = path,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xFF75D8F7).copy(alpha = 0.30f),
                            Color(0xFF269FD9).copy(alpha = 0.65f)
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
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color.White,
                    Color(0xFF8DDCFF).copy(alpha = 0.5f)
                )
            ),
            shape = RoundedCornerShape(25.dp)
        ),
        shape = RoundedCornerShape(25.dp),
        colors = CardDefaults.cardColors(
            containerColor = GlassWhite
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 5.dp
        )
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
            .height(58.dp)
            .border(
                1.dp,
                Color.White.copy(alpha = 0.9f),
                RoundedCornerShape(22.dp)
            ),
        shape = RoundedCornerShape(22.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF79C9F2),
            contentColor = DarkBlue,
            disabledContainerColor = Color(0xFFB5DDF0)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 5.dp
        )
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp
        )
    }
}
