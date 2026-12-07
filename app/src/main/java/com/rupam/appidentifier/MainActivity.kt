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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
                name = name,
                packageName = app.packageName,
                version = version,
                isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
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

    var search by remember { mutableStateOf("") }

    val filteredApps = apps.filter {
        it.name.contains(search, ignoreCase = true) ||
        it.packageName.contains(search, ignoreCase = true)
    }

    Surface(modifier = Modifier.fillMaxSize()) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {

            Text(
                text = "App-Identifier",
                fontSize = 28.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text("Android Installed Apps Scanner")

            Spacer(modifier = Modifier.height(16.dp))

            Text("Total Apps: ${apps.size}")

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search Apps") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                items(filteredApps) { app ->

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Column(
                            modifier = Modifier.padding(14.dp)
                        ) {

                            Text(
                                text = app.name,
                                fontSize = 18.sp
                            )

                            Text("Package: ${app.packageName}")

                            Text("Version: ${app.version}")

                            Text(
                                if (app.isSystem)
                                    "System App"
                                else
                                    "User App"
                            )
                        }
                    }
                }
            }
        }
    }
}
