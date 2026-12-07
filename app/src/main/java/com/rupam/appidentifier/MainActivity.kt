package com.rupam.appidentifier

import android.os.Bundle
import android.content.pm.PackageManager
import android.content.pm.ApplicationInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

        val pm = packageManager

        val apps = pm.getInstalledApplications(
            PackageManager.GET_META_DATA
        ).map { app ->

            val name = pm.getApplicationLabel(app).toString()

            val version = try {
                pm.getPackageInfo(app.packageName, 0).versionName ?: "Unknown"
            } catch (e: Exception) {
                "Unknown"
            }

            AppInfo(
                name,
                app.packageName,
                version,
                (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            )
        }.sortedBy { it.name.lowercase() }

        setContent {
            MaterialTheme {
                AppIdentifierScreen(apps)
            }
        }
    }
}

@Composable
fun AppIdentifierScreen(apps: List<AppInfo>) {

    var scanning by remember { mutableStateOf(false) }
    var scanned by remember { mutableStateOf(false) }
    var showApps by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize()) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(modifier = Modifier.height(35.dp))

            Text(
                "APP IDENTIFIER",
                fontSize = 28.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text("Android App Scanner")

            Spacer(modifier = Modifier.height(55.dp))

            if (scanning) {

                CircularProgressIndicator()

                Spacer(modifier = Modifier.height(20.dp))

                Text("Scanning Installed Apps...")

            } else if (scanned && !showApps) {

                Text(
                    "SCAN COMPLETED!",
                    fontSize = 23.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    "Total Apps Found",
                    fontSize = 18.sp
                )

                Text(
                    "${apps.size}",
                    fontSize = 48.sp
                )

                Spacer(modifier = Modifier.height(25.dp))

                Button(onClick = { showApps = true }) {
                    Text("VIEW ALL APPS")
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(onClick = {
                    scanned = false
                }) {
                    Text("SCAN AGAIN")
                }

            } else if (showApps) {

                Text("INSTALLED APPS: ${apps.size}", fontSize = 22.sp)

                Spacer(modifier = Modifier.height(15.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(apps) { app ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(app.name, fontSize = 18.sp)
                                Text("Package: ${app.packageName}")
                                Text("Version: ${app.version}")
                                Text(
                                    if (app.isSystem) "System App"
                                    else "User App"
                                )
                            }
                        }
                    }
                }

                Button(onClick = { showApps = false }) {
                    Text("BACK")
                }

            } else {

                Text(
                    "Ready to Scan",
                    fontSize = 22.sp
                )

                Spacer(modifier = Modifier.height(25.dp))

                Button(
                    onClick = {
                        scanning = true
                    }
                ) {
                    Text(
                        "SCAN APPS",
                        fontSize = 20.sp
                    )
                }

                LaunchedEffect(scanning) {
                    if (scanning) {
                        delay(2500)
                        scanning = false
                        scanned = true
                    }
                }
            }
        }
    }
}
