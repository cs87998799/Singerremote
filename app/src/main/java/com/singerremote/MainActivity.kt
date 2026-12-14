package com.singerremote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF0B1020)
private val Panel = Color(0xFF151D32)
private val Accent = Color(0xFF7C9CFF)
private val Muted = Color(0xFF9AA8C4)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val discovery = TvDiscovery(this)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Accent,
                    secondary = Color(0xFF54D6C7),
                    background = Ink,
                    surface = Panel,
                    onPrimary = Ink,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                Surface(Modifier.fillMaxSize(), color = Ink) { RemoteHome(discovery) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RemoteHome(discovery: TvDiscovery) {
    var tab by remember { mutableIntStateOf(0) }
    var devices by remember { mutableStateOf(listOf<TvEndpoint>()) }
    var status by remember { mutableStateOf("আপনার TV খুঁজতে Scan করুন") }
    var selected by remember { mutableStateOf<TvEndpoint?>(null) }
    var packageName by remember { mutableStateOf("") }
    var input by remember { mutableStateOf("") }
    var scanning by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        discovery.onDevices = { found ->
            devices = found
            scanning = false
            status = if (found.isEmpty()) "কোনো TV পাওয়া যায়নি" else "${found.size}টি Android TV পাওয়া গেছে"
        }
    }

    Scaffold(
        containerColor = Ink,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("SINGER REMOTE", fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp, fontSize = 17.sp)
                        Text("SMART TV CONTROL CENTER", color = Muted, fontSize = 9.sp, letterSpacing = 1.8.sp)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        scanning = true
                        status = "নেটওয়ার্কে TV খোঁজা হচ্ছে…"
                        discovery.scan()
                    }) { Icon(Icons.Default.Refresh, contentDescription = "Scan TV", tint = Accent) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Ink, titleContentColor = Color.White)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Panel, contentColor = Color.White) {
                val labels = listOf("Remote", "Mouse", "Keyboard", "Apps")
                val icons = listOf(Icons.Default.Gamepad, Icons.Default.Mouse, Icons.Default.Keyboard, Icons.Default.Apps)
                labels.forEachIndexed { i, label ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(icons[i], contentDescription = label) },
                        label = { Text(label, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Accent,
                            selectedTextColor = Accent,
                            indicatorColor = Color(0xFF26365D),
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted
                        )
                    )
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ConnectionCard(
                selected = selected,
                status = if (scanning) "Scanning…" else status,
                scanning = scanning,
                onScan = {
                    scanning = true
                    status = "নেটওয়ার্কে TV খোঁজা হচ্ছে…"
                    discovery.scan()
                }
            )

            if (devices.isNotEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("AVAILABLE DEVICES", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                        devices.forEach { device ->
                            ListItem(
                                leadingContent = { Icon(Icons.Default.Tv, contentDescription = null, tint = Accent) },
                                headlineContent = { Text(device.name, fontWeight = FontWeight.SemiBold) },
                                supportingContent = { Text("${device.host}:${device.port}", color = Muted) },
                                trailingContent = {
                                    TextButton(onClick = {
                                        selected = device
                                        status = "TV নির্বাচন করা হয়েছে — pairing প্রয়োজন"
                                    }) { Text(if (selected == device) "Selected" else "Select") }
                                },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                            )
                        }
                    }
                }
            }

            when (tab) {
                0 -> RemotePanel { key -> status = "কমান্ড প্রস্তুত: $key — pairing এখনো যুক্ত হয়নি" }
                1 -> MousePanel { action -> status = "$action — mouse protocol এখনো যুক্ত হয়নি" }
                2 -> KeyboardPanel(input, { input = it }, {
                    status = "Text send প্রস্তুত — keyboard channel এখনো যুক্ত হয়নি"
                })
                3 -> AppsPanel(packageName, { packageName = it }, {
                    status = "App launch প্রস্তুত — TV control protocol এখনো যুক্ত হয়নি"
                })
            }
            Text(
                "প্রথমে TV ও ফোন একই Wi‑Fi নেটওয়ার্কে রাখুন। Pairing সম্পন্ন না হওয়া পর্যন্ত control buttons demo mode-এ থাকবে।",
                color = Muted, fontSize = 11.sp, lineHeight = 16.sp,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun ConnectionCard(selected: TvEndpoint?, status: String, scanning: Boolean, onScan: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Row(
            Modifier.background(Brush.linearGradient(listOf(Color(0xFF263B70), Color(0xFF17243F), Color(0xFF182B38))))
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(Modifier.size(54.dp).background(Color(0x337C9CFF), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Tv, contentDescription = null, tint = Color.White, modifier = Modifier.size(29.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (selected == null) "Your TV" else selected.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
                Text(if (selected == null) status else "${selected.host}  •  Pairing required", color = Color(0xFFD0DAF2), fontSize = 11.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(7.dp).background(if (selected == null) Color(0xFFFFC56B) else Color(0xFF54D6C7), CircleShape))
                    Text(if (selected == null) "NOT CONNECTED" else "DEVICE SELECTED", color = Color(0xFFD0DAF2), fontSize = 9.sp, letterSpacing = 1.sp)
                }
            }
            FilledTonalButton(onClick = onScan, enabled = !scanning, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                if (scanning) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("Scan", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, fontSize = 11.sp, color = Muted)
    }
}

@Composable
private fun RemotePanel(onKey: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle("Remote Control", "Navigate your Android TV")
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("DIRECTION PAD", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                DpadButton(Icons.Default.KeyboardArrowUp, "Up") { onKey("UP") }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    DpadButton(Icons.Default.KeyboardArrowLeft, "Left") { onKey("LEFT") }
                    FilledTonalButton(onClick = { onKey("OK") }, modifier = Modifier.size(76.dp), shape = CircleShape) {
                        Text("OK", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    }
                    DpadButton(Icons.Default.KeyboardArrowRight, "Right") { onKey("RIGHT") }
                }
                DpadButton(Icons.Default.KeyboardArrowDown, "Down") { onKey("DOWN") }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    UtilityButton(Icons.Default.ArrowBack, "Back") { onKey("BACK") }
                    UtilityButton(Icons.Default.Home, "Home") { onKey("HOME") }
                    UtilityButton(Icons.Default.Menu, "Menu") { onKey("MENU") }
                    UtilityButton(Icons.Default.PowerSettingsNew, "Power") { onKey("POWER") }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionTile("Volume Down", Icons.Default.VolumeDown, Modifier.weight(1f)) { onKey("VOLUME_DOWN") }
            ActionTile("Mute", Icons.Default.VolumeMute, Modifier.weight(1f)) { onKey("MUTE") }
            ActionTile("Volume Up", Icons.Default.VolumeUp, Modifier.weight(1f)) { onKey("VOLUME_UP") }
        }
    }
}

@Composable
private fun DpadButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(52.dp), shape = RoundedCornerShape(17.dp)) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(30.dp))
    }
}

@Composable
private fun UtilityButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(46.dp)) { Icon(icon, contentDescription = label) }
        Text(label, color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun ActionTile(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier = modifier.clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(17.dp)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(icon, contentDescription = null, tint = Accent)
            Text(title, fontSize = 10.sp, color = Color.White, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun MousePanel(onAction: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle("Air Mouse", "Touchpad-style control surface")
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp)) {
            Box(
                Modifier.fillMaxWidth().height(245.dp).clickable { onAction("Touch surface tapped") }
                    .background(Brush.linearGradient(listOf(Color(0xFF1D2C4C), Color(0xFF182235)))),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.TouchApp, contentDescription = null, tint = Accent, modifier = Modifier.size(38.dp))
                    Text("TOUCHPAD AREA", fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Text("Swipe and tap support will activate after
mouse transport is implemented", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { onAction("Left click") }, modifier = Modifier.weight(1f)) { Text("Left Click") }
            OutlinedButton(onClick = { onAction("Right click") }, modifier = Modifier.weight(1f)) { Text("Right Click") }
        }
        Text("Note: Android TV Remote protocol does not guarantee pointer control. A permission-based TV helper may be needed.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun KeyboardPanel(value: String, onValue: (String) -> Unit, onSend: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle("Smart Keyboard", "Type on your phone, send to TV")
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.Keyboard, tint = Accent, contentDescription = null, modifier = Modifier.size(30.dp))
                OutlinedTextField(
                    value = value, onValueChange = onValue, modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search or enter text") },
                    placeholder = { Text("যেমন: YouTube search…") },
                    minLines = 3, shape = RoundedCornerShape(16.dp)
                )
                Button(onClick = onSend, enabled = value.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Send, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Send to TV")
                }
            }
        }
        Text("Text transmission will work after secure TV pairing is added.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun AppsPanel(packageName: String, onPackage: (String) -> Unit, onLaunch: () -> Unit) {
    val shortcuts = listOf("YouTube" to "com.google.android.youtube.tv", "Netflix" to "com.netflix.ninja", "Prime Video" to "com.amazon.amazonvideo.livingroom")
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle("Apps Center", "Quick access to your TV apps")
        shortcuts.forEach { (name, pkg) ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onPackage(pkg) },
                colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)
            ) {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(42.dp).background(Color(0x337C9CFF), RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Accent)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(name, fontWeight = FontWeight.SemiBold)
                        Text("Tap to fill package name", color = Muted, fontSize = 10.sp)
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Muted)
                }
            }
        }
        OutlinedTextField(
            value = packageName, onValueChange = onPackage, modifier = Modifier.fillMaxWidth(),
            label = { Text("App package name") }, placeholder = { Text("com.example.tvapp") },
            shape = RoundedCornerShape(16.dp)
        )
        Button(onClick = onLaunch, enabled = packageName.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Launch, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Open App on TV")
        }
        Text("Installed-app discovery and launch need the secure control session.", color = Muted, fontSize = 11.sp)
    }
}
