package com.singerremote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val discovery = TvDiscovery(this)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    RemoteHome(discovery)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RemoteHome(discovery: TvDiscovery) {
    var tab by remember { mutableIntStateOf(0) }
    var devices by remember { mutableStateOf(listOf<TvEndpoint>()) }
    var status by remember { mutableStateOf("TV খুঁজতে Scan চাপুন") }
    var selected by remember { mutableStateOf<TvEndpoint?>(null) }
    var packageName by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        discovery.onDevices = { found ->
            devices = found
            if (found.isNotEmpty()) status = "${found.size}টি TV পাওয়া গেছে"
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Singer Remote") }, actions = {
                IconButton(onClick = {
                    status = "নেটওয়ার্কে Android TV খোঁজা হচ্ছে…"
                    discovery.scan()
                }) { Icon(Icons.Default.Refresh, contentDescription = "Scan") }
            })
        },
        bottomBar = {
            NavigationBar {
                val labels = listOf("Remote", "Mouse", "Keyboard", "Apps")
                val icons = listOf(Icons.Default.Gamepad, Icons.Default.Mouse, Icons.Default.Keyboard, Icons.Default.Apps)
                labels.forEachIndexed { i, label ->
                    NavigationBarItem(selected = tab == i, onClick = { tab = i },
                        icon = { Icon(icons[i], contentDescription = label) }, label = { Text(label) })
                }
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(status, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { discovery.scan() }) { Text("TV খুঁজুন") }
                selected?.let { Text("Selected: ${it.name}", modifier = Modifier.align(Alignment.CenterVertically)) }
            }
            if (devices.isNotEmpty()) {
                Text("পাওয়া TV", style = MaterialTheme.typography.titleMedium)
                LazyColumn(Modifier.heightIn(max = 150.dp)) {
                    items(devices) { d ->
                        ListItem(headlineContent = { Text(d.name) },
                            supportingContent = { Text("${d.host}:${d.port}") },
                            trailingContent = { TextButton(onClick = {
                                selected = d
                                status = "TV পাওয়া গেছে। পরের ধাপে pairing হবে।"
                            }) { Text("Select") } })
                    }
                }
            }
            HorizontalDivider()
            when (tab) {
                0 -> Dpad(onKey = { key -> status = "Remote command প্রস্তুত: $key (pairing protocol এখনো যুক্ত হয়নি)" })
                1 -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Touchpad", style = MaterialTheme.typography.titleLarge)
                    Surface(Modifier.fillMaxWidth().weight(1f), shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceVariant) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Mouse surface\nপরবর্তী ধাপে pointer events যুক্ত হবে", textAlign = TextAlign.Center)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Button(onClick = { status = "Left click (protocol pending)" }) { Text("Left Click") }
                        OutlinedButton(onClick = { status = "Right click (protocol pending)" }) { Text("Right Click") }
                    }
                }
                2 -> {
                    var input by remember { mutableStateOf("") }
                    OutlinedTextField(value = input, onValueChange = { input = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("TV-তে পাঠানোর লেখা") })
                    Button(onClick = { status = "Keyboard send pending: $input" }, enabled = input.isNotBlank()) { Text("TV-তে পাঠান") }
                    Text("Android TV Remote v2 keyboard channel যুক্ত হলে এখানে লেখা পাঠানো যাবে।")
                }
                3 -> {
                    OutlinedTextField(value = packageName, onValueChange = { packageName = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("TV App package name") },
                        placeholder = { Text("যেমন: com.google.android.youtube.tv") })
                    Button(onClick = { status = "Launch request pending: $packageName" },
                        enabled = packageName.isNotBlank()) { Text("TV-তে App চালু করুন") }
                    Text("TV-এর installed apps তালিকা ও launch command pairing-এর পর যুক্ত হবে।")
                }
            }
            Text("Connection: ${selected?.let { "TV selected" } ?: "Not connected"}", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun Dpad(onKey: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Navigation", style = MaterialTheme.typography.titleLarge)
        IconButton(onClick = { onKey("UP") }) { Icon(Icons.Default.KeyboardArrowUp, "Up", Modifier.size(48.dp)) }
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onKey("LEFT") }) { Icon(Icons.Default.KeyboardArrowLeft, "Left", Modifier.size(48.dp)) }
            FilledTonalButton(onClick = { onKey("CENTER") }, modifier = Modifier.size(88.dp)) { Text("OK") }
            IconButton(onClick = { onKey("RIGHT") }) { Icon(Icons.Default.KeyboardArrowRight, "Right", Modifier.size(48.dp)) }
        }
        IconButton(onClick = { onKey("DOWN") }) { Icon(Icons.Default.KeyboardArrowDown, "Down", Modifier.size(48.dp)) }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            OutlinedButton(onClick = { onKey("BACK") }) { Text("Back") }
            OutlinedButton(onClick = { onKey("HOME") }) { Text("Home") }
            OutlinedButton(onClick = { onKey("MENU") }) { Text("Menu") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Button(onClick = { onKey("VOLUME_DOWN") }) { Text("Vol −") }
            Button(onClick = { onKey("VOLUME_UP") }) { Text("Vol +") }
        }
    }
}
