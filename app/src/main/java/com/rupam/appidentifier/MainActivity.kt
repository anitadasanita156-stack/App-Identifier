package com.rupam.appidentifier

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class InstalledApp(
    val name: String,
    val packageName: String,
    val version: String,
    val isSystem: Boolean,
    val icon: Bitmap?
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                AppIdentifierScreen()
            }
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        val bitmap = Bitmap.createBitmap(
            drawable.intrinsicWidth.coerceAtLeast(1),
            drawable.intrinsicHeight.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(bitmap)
        drawable.setBounds(
            0, 0,
            canvas.width,
            canvas.height
        )
        drawable.draw(canvas)

        return bitmap
    }

    private suspend fun scanApps(): List<InstalledApp> {
        return withContext(Dispatchers.IO) {

            val pm = packageManager

            pm.getInstalledApplications(
                PackageManager.GET_META_DATA
            ).mapNotNull { app ->

                try {
                    val name = pm.getApplicationLabel(app).toString()

                    val version = pm.getPackageInfo(
                        app.packageName,
                        0
                    ).versionName ?: "Unknown"

                    val icon = try {
                        drawableToBitmap(
                            pm.getApplicationIcon(app)
                        )
                    } catch (e: Exception) {
                        null
                    }

                    val isSystem =
                        (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                        (app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

                    InstalledApp(
                        name = name,
                        packageName = app.packageName,
                        version = version,
                        isSystem = isSystem,
                        icon = icon
                    )

                } catch (e: Exception) {
                    null
                }
            }.distinctBy { it.packageName }
                .sortedBy { it.name.lowercase() }
        }
    }

    @Composable
    fun AppIdentifierScreen() {

        var apps by remember {
            mutableStateOf<List<InstalledApp>>(emptyList())
        }

        var search by remember {
            mutableStateOf("")
        }

        var filter by remember {
            mutableStateOf("All Apps")
        }

        var loading by remember {
            mutableStateOf(false)
        }

        var scanned by remember {
            mutableStateOf(false)
        }

        var error by remember {
            mutableStateOf<String?>(null)
        }

        val scope = rememberCoroutineScope()

        val filteredApps = apps.filter { app ->

            val matchesSearch =
                app.name.contains(search, true) ||
                app.packageName.contains(search, true)

            val matchesFilter = when (filter) {
                "System Apps" -> app.isSystem
                "User Apps" -> !app.isSystem
                else -> true
            }

            matchesSearch && matchesFilter
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("App Identifier")
                            Text(
                                "Installed Apps Scanner",
                                fontSize = 12.sp
                            )
                        }
                    }
                )
            }
        ) { padding ->

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
            ) {

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Text(
                            "TOTAL APPS FOUND",
                            fontSize = 14.sp
                        )

                        Text(
                            apps.size.toString(),
                            fontSize = 36.sp
                        )

                        Text(
                            "System: ${apps.count { it.isSystem }}  |  User: ${apps.count { !it.isSystem }}"
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        scope.launch {
                            loading = true
                            error = null

                            try {
                                apps = scanApps()
                                scanned = true
                            } catch (e: Exception) {
                                error = e.message ?: "Scanning failed"
                            }

                            loading = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(55.dp),
                    enabled = !loading
                ) {
                    Text(
                        if (loading) "SCANNING APPS..."
                        else "IDENTIFY APPS"
                    )
                }

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text("Search applications")
                    },
                    singleLine = true
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "All Apps",
                        "System Apps",
                        "User Apps"
                    ).forEach { option ->

                        FilterChip(
                            selected = filter == option,
                            onClick = { filter = option },
                            label = { Text(option) }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    "Showing ${filteredApps.size} applications",
                    fontSize = 14.sp
                )

                if (loading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                error?.let {
                    Text(
                        "Error: $it",
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (!loading && scanned && filteredApps.isEmpty()) {
                    Text("No applications found.")
                }

                if (!scanned && !loading) {
                    Text("Tap IDENTIFY APPS to scan your device.")
                }

                LazyColumn(
                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = filteredApps,
                        key = { it.packageName }
                    ) { app ->

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment =
                                    Alignment.CenterVertically
                            ) {

                                if (app.icon != null) {
                                    Image(
                                        bitmap = app.icon.asImageBitmap(),
                                        contentDescription = app.name,
                                        modifier = Modifier.size(45.dp)
                                    )
                                }

                                Spacer(Modifier.width(12.dp))

                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        app.name,
                                        fontSize = 16.sp
                                    )

                                    Text(
                                        app.packageName,
                                        fontSize = 11.sp
                                    )

                                    Text(
                                        "Version: ${app.version}",
                                        fontSize = 12.sp
                                    )

                                    Text(
                                        if (app.isSystem)
                                            "System App"
                                        else
                                            "User Installed App",
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
