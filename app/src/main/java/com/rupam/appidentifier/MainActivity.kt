package com.rupam.appidentifier

import android.os.Bundle
import android.content.pm.PackageManager
import android.content.pm.ApplicationInfo
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

data class AppInfo(
    val name: String,
    val packageName: String,
    val version: String,
    val isSystem: Boolean
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                AppIdentifierScreen {
                    val pm = packageManager

                    pm.getInstalledApplications(
                        PackageManager.GET_META_DATA
                    ).map { app ->

                        val version = try {
                            pm.getPackageInfo(app.packageName, 0)
                                .versionName ?: "Unknown"
                        } catch (e: Exception) {
                            "Unknown"
                        }

                        AppInfo(
                            name = pm.getApplicationLabel(app).toString(),
                            packageName = app.packageName,
                            version = version,
                            isSystem = (app.flags and
                                ApplicationInfo.FLAG_SYSTEM) != 0
                        )
                    }.sortedBy { it.name.lowercase() }
                }
            }
        }
    }
}

@Composable
fun AppIdentifierScreen(scanApps: () -> List<AppInfo>) {

    var apps by remember { mutableStateOf(emptyList<AppInfo>()) }
    var scanning by remember { mutableStateOf(false) }
    var scanned by remember { mutableStateOf(false) }
    var showApps by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    val context = androidx.compose.ui.platform.LocalContext.current

    val tone = remember {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    }

    DisposableEffect(Unit) {
        onDispose {
            tone.release()
        }
    }

    val background = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF101A40),
            Color(0xFF25205B),
            Color(0xFF090D20)
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Spacer(modifier = Modifier.height(35.dp))

        Text(
            "APP IDENTIFIER",
            fontSize = 29.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )

        Text(
            "SMART ANDROID SCANNER",
            fontSize = 12.sp,
            color = Color(0xFF80DEEA)
        )

        Spacer(modifier = Modifier.height(55.dp))

        if (showApps) {

            Text(
                "INSTALLED APPLICATIONS",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(15.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(apps) { app ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0x553F8CBB)
                        ),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(15.dp)
                        ) {
                            Text(
                                app.name,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                app.packageName,
                                color = Color.LightGray,
                                fontSize = 12.sp
                            )
                            Text(
                                "Version: ${app.version}",
                                color = Color.White
                            )
                            Text(
                                if (app.isSystem) "System App" else "User App",
                                color = Color(0xFF80DEEA)
                            )
                        }
                    }
                }
            }

            GlassButton(
                text = "BACK TO SCANNER",
                onClick = { showApps = false }
            )

        } else {

            Spacer(modifier = Modifier.weight(1f))

            if (scanning) {

                Text(
                    "SCANNING...",
                    color = Color(0xFF80DEEA),
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(25.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(20.dp)),
                    color = Color(0xFF00E5FF),
                    trackColor = Color(0x554C5A8A)
                )

                Spacer(modifier = Modifier.height(15.dp))

                Text(
                    "${(progress * 100).toInt()}%",
                    color = Color.White,
                    fontSize = 20.sp
                )

                LaunchedEffect(Unit) {
                    apps = scanApps()
                    progress = 0f

                    for (i in 1..50) {
                        delay(100)
                        progress = i / 50f

                        if (i % 8 == 0) {
                            tone.startTone(
                                ToneGenerator.TONE_PROP_BEEP,
                                100
                            )
                        }
                    }

                    tone.startTone(
                        ToneGenerator.TONE_PROP_ACK,
                        250
                    )

                    scanning = false
                    scanned = true
                }

            } else if (scanned) {

                Text(
                    "SCAN COMPLETED!",
                    color = Color(0xFF69F0AE),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(25.dp))

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0x5545BFFF)
                    ),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = 45.dp,
                            vertical = 30.dp
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "TOTAL APPS FOUND",
                            color = Color.White,
                            fontSize = 16.sp
                        )

                        Text(
                            "${apps.size}",
                            color = Color(0xFF80DEEA),
                            fontSize = 60.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(30.dp))

                GlassButton(
                    text = "VIEW ALL APPS",
                    onClick = { showApps = true }
                )

                Spacer(modifier = Modifier.height(12.dp))

                GlassButton(
                    text = "SCAN AGAIN",
                    onClick = {
                        scanned = false
                        progress = 0f
                    }
                )

            } else {

                Text(
                    "READY TO SCAN",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(35.dp))

                GlassButton(
                    text = "✦  SCAN  ✦",
                    onClick = {
                        scanning = true
                    }
                )
            }

            Spacer(modifier = Modifier.weight(1f))
        }

        Text(
            "POWERED BY APP IDENTIFIER",
            color = Color(0xFF9FA8DA),
            fontSize = 11.sp
        )
    }
}

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(65.dp),
        shape = RoundedCornerShape(25.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xAA3986B8)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 10.dp,
            pressedElevation = 2.dp
        )
    ) {
        Text(
            text = text,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}
