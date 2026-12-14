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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import kotlinx.coroutines.launch
import com.singerremote.atv.AtvCertificateStore
import com.singerremote.atv.AtvPairingSession
import com.singerremote.atv.AtvRemoteClient
import com.singerremote.atv.AtvKey


private val LightBg = Color(0xFFF1F2F7)
private val LightCard = Color(0xFFFAFAFC)
private val DarkBg = Color(0xFF050608)
private val DarkCard = Color(0xFF17181C)
private val Blue = Color(0xFF168BFF)
private val Grey = Color(0xFF858995)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val discovery = TvDiscovery(this)
        setContent { SingerRemoteTheme(discovery) }
    }
}

@Composable
private fun SingerRemoteTheme(discovery: TvDiscovery) {
    var dark by remember { mutableStateOf(false) }
    val bg = if (dark) DarkBg else LightBg
    val card = if (dark) DarkCard else LightCard
    val fg = if (dark) Color.White else Color(0xFF17191F)
    val muted = if (dark) Color(0xFFB4B7C0) else Color(0xFF686C76)
    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Blue, background = bg, surface = card) else lightColorScheme(primary = Blue, background = bg, surface = card)) {
        Surface(Modifier.fillMaxSize(), color = bg) {
            RemoteApp(discovery, dark, { dark = it }, bg, card, fg, muted)
        }
    }
}

@Composable
private fun RemoteApp(
    discovery: TvDiscovery, dark: Boolean, onDark: (Boolean) -> Unit,
    bg: Color, card: Color, fg: Color, muted: Color
) {
    var tab by remember { mutableIntStateOf(0) }
    var devices by remember { mutableStateOf(listOf<TvEndpoint>()) }
    var selected by remember { mutableStateOf<TvEndpoint?>(null) }
    var status by remember { mutableStateOf("Tap to find your TV") }
    var scanning by remember { mutableStateOf(false) }
    var mode by remember { mutableIntStateOf(0) }
    var numberMode by remember { mutableStateOf(false) }
    var keyboardText by remember { mutableStateOf("") }
    var appPackage by remember { mutableStateOf("") }
    val discoveryContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    var pairingSession by remember { mutableStateOf<AtvPairingSession?>(null) }
    var pin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var remoteClient by remember { mutableStateOf<AtvRemoteClient?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        discovery.onDevices = { found ->
            devices = found
            scanning = false
            status = if (found.isEmpty()) "No TV found. Check Wi-Fi." else "${found.size} TV device(s) found"
        }
    }
    val send: (String) -> Unit = { key ->
        val keyCodes = mapOf("UP" to AtvKey.DPAD_UP, "DOWN" to AtvKey.DPAD_DOWN, "LEFT" to AtvKey.DPAD_LEFT, "RIGHT" to AtvKey.DPAD_RIGHT, "OK" to AtvKey.DPAD_CENTER, "BACK" to AtvKey.BACK, "HOME" to AtvKey.HOME, "MENU" to AtvKey.MENU, "POWER" to AtvKey.POWER, "VOLUME_UP" to AtvKey.VOLUME_UP, "VOLUME_DOWN" to AtvKey.VOLUME_DOWN, "MUTE" to AtvKey.VOLUME_MUTE, "CHANNEL_UP" to AtvKey.CHANNEL_UP, "CHANNEL_DOWN" to AtvKey.CHANNEL_DOWN, "SOURCE" to AtvKey.TV_INPUT)
        val client = remoteClient
        if (client != null && client.isConnected && keyCodes.containsKey(key)) { client.sendKey(keyCodes.getValue(key)); status = "Sent " + key }
        else status = "Pair your TV first"
    }

    Scaffold(
        containerColor = bg,
        bottomBar = {
            NavigationBar(containerColor = card, tonalElevation = 4.dp) {
                val labels = listOf("Remote", "Apps", "Cast", "Settings")
                val icons = listOf(Icons.Default.SettingsRemote, Icons.Default.GridView, Icons.Default.Cast, Icons.Default.Settings)
                labels.forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = tab == index, onClick = { tab = index },
                        icon = { Icon(icons[index], contentDescription = label) },
                        label = { Text(label, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Blue, selectedTextColor = Blue, indicatorColor = Blue.copy(alpha = .12f), unselectedIconColor = muted, unselectedTextColor = muted)
                    )
                }
            }
        }
    ) { inset ->
        Column(
            Modifier.fillMaxSize().padding(inset).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Device header inspired by the supplied remote-control reference.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RoundIcon(Icons.Default.PowerSettingsNew, "Power", card, fg, Color(0xFFFF365D)) { send("POWER") }
                Surface(shape = RoundedCornerShape(30.dp), color = card, modifier = Modifier.weight(1f).height(52.dp)) {
                    Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Box(Modifier.size(8.dp).background(if (selected == null) Color(0xFFFFB547) else Color(0xFF34C979), CircleShape))
                        Spacer(Modifier.width(8.dp))
                        Text(selected?.name ?: "Singer Android TV", color = fg, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                }
                RoundIcon(Icons.Default.VolumeUp, "Volume", card, fg) { send("VOLUME_UP") }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (selected == null) status else "${selected!!.host} • Selected", color = muted, fontSize = 11.sp)
                TextButton(onClick = {
                    scanning = true
                    status = "Scanning local network…"
                    discovery.scan()
                }, enabled = !scanning) {
                    if (scanning) CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp)); Text("Find TV", fontSize = 11.sp)
                }
            }
            if (devices.isNotEmpty()) {
                Surface(color = card, shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("AVAILABLE DEVICES", color = muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        devices.forEach { d ->
                            ListItem(
                                headlineContent = { Text(d.name, color = fg) },
                                supportingContent = { Text("${d.host}:${d.port}", color = muted) },
                                leadingContent = { Icon(Icons.Default.Tv, null, tint = Blue) },
                                trailingContent = { TextButton(enabled = !busy, onClick = { selected = d; busy = true; scope.launch { val session = AtvPairingSession(d.host, AtvCertificateStore.identity(discoveryContext)); val result = session.start("SingerRemote"); busy = false; if (result.isSuccess) { pairingSession = session; pin = ""; showPin = true; status = "Enter TV pairing code" } else { status = result.exceptionOrNull()?.message ?: "Pairing start failed"; session.close() } } }) { Text("Pair") } },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                            )
                        }
                    }
                }
            }

            when (tab) {
                0 -> {
                    if (numberMode) NumberPad(card, fg, muted, send) else if (mode == 1) TouchSurface(card, fg, muted, send) else DpadScreen(card, fg, muted, send)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        listOf("D-pad", "Touch", "123").forEachIndexed { i, label ->
                            Surface(
                                color = if ((i == 2 && numberMode) || (i == mode && !numberMode)) Blue.copy(alpha = .16f) else card,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.clickable { if (i == 2) numberMode = !numberMode else { numberMode = false; mode = i } }
                            ) {
                                Text(label, color = if ((i == 2 && numberMode) || (i == mode && !numberMode)) Blue else fg, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp))
                            }
                        }
                    }
                    ControlCluster(card, fg, muted, send)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Shortcut("YouTube", "▶", card, fg, Modifier.weight(1f)) { send("OPEN_YOUTUBE") }
                        Shortcut("Netflix", "N", card, fg, Modifier.weight(1f)) { send("OPEN_NETFLIX") }
                        Shortcut("Prime Video", "prime", card, fg, Modifier.weight(1f)) { send("OPEN_PRIME_VIDEO") }
                    }
                }
                1 -> AppsScreen(card, fg, muted, appPackage, { appPackage = it }, send)
                2 -> SimpleInfo("Cast", "Discover casting devices on your Wi-Fi network.", Icons.Default.Cast, card, fg, muted)
                else -> {
                    Text("Settings", color = fg, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Surface(color = card, shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Dark appearance", color = fg, fontWeight = FontWeight.SemiBold)
                                    Text("Switch between light and dark remote themes", color = muted, fontSize = 11.sp)
                                }
                                Switch(checked = dark, onCheckedChange = onDark)
                            }
                            Divider(color = muted.copy(alpha = .2f))
                            Text("TV model: Singer Primax • Android TV 14", color = fg, fontSize = 13.sp)
                            Text("Connection: Local Wi-Fi discovery", color = muted, fontSize = 11.sp)
                            Text("Secure pairing and command transport are still under development.", color = muted, fontSize = 11.sp)
                        }
                    }
                }
            }
            Text(if (remoteClient?.isConnected == true) "Securely connected to TV" else "Pair once using the code shown on your TV.", color = muted, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
            if (showPin) {
                AlertDialog(
                    onDismissRequest = { pairingSession?.close(); pairingSession = null; showPin = false },
                    title = { Text("Pair with " + (selected?.name ?: "Android TV")) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Enter the 6-character code displayed on your TV.")
                            OutlinedTextField(value = pin, onValueChange = { value -> pin = value.uppercase().filter { it.isDigit() || it in 'A'..'F' }.take(6) }, label = { Text("TV pairing code") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii))
                            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                        }
                    },
                    confirmButton = {
                        TextButton(enabled = pin.length == 6 && !busy, onClick = {
                            val session = pairingSession ?: return@TextButton
                            busy = true
                            scope.launch {
                                val result = session.complete(pin)
                                if (result.isSuccess) {
                                    val target = selected
                                    if (target != null) {
                                        val client = AtvRemoteClient(target.host, AtvCertificateStore.identity(discoveryContext)) { reason -> status = reason }
                                        val connected = client.connect()
                                        remoteClient?.close()
                                        if (connected.isSuccess) { remoteClient = client; status = "Paired and connected" }
                                        else { client.close(); status = connected.exceptionOrNull()?.message ?: "Paired; remote connection failed" }
                                    }
                                } else status = result.exceptionOrNull()?.message ?: "Pairing failed"
                                busy = false; showPin = false; pairingSession = null
                            }
                        }) { Text("Confirm & Pair") }
                    },
                    dismissButton = { TextButton(onClick = { pairingSession?.close(); pairingSession = null; showPin = false }) { Text("Cancel") } }
                )
            }
        }
    }
}

@Composable
private fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, card: Color, fg: Color, tint: Color = fg, onClick: () -> Unit) {
    Surface(shape = CircleShape, color = card, modifier = Modifier.size(52.dp).clickable(onClick = onClick), shadowElevation = 2.dp) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = label, tint = tint) }
    }
}

@Composable
private fun DpadScreen(card: Color, fg: Color, muted: Color, send: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth().height(218.dp)) {
            // Outer directional ring
            Surface(
                color = fg.copy(alpha = .055f),
                shape = CircleShape,
                modifier = Modifier.size(210.dp).align(Alignment.Center),
                shadowElevation = 2.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Surface(color = card, shape = CircleShape, modifier = Modifier.size(74.dp), shadowElevation = 2.dp) {
                        Box(Modifier.clickable { send("OK") }, contentAlignment = Alignment.Center) {
                            Text("OK", color = fg, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    IconButton(onClick = { send("UP") }, modifier = Modifier.align(Alignment.TopCenter).padding(top = 7.dp)) {
                        Icon(Icons.Default.KeyboardArrowUp, null, tint = fg, modifier = Modifier.size(30.dp))
                    }
                    IconButton(onClick = { send("DOWN") }, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp)) {
                        Icon(Icons.Default.KeyboardArrowDown, null, tint = fg, modifier = Modifier.size(30.dp))
                    }
                    IconButton(onClick = { send("LEFT") }, modifier = Modifier.align(Alignment.CenterStart).padding(start = 7.dp)) {
                        Icon(Icons.Default.KeyboardArrowLeft, null, tint = fg, modifier = Modifier.size(30.dp))
                    }
                    IconButton(onClick = { send("RIGHT") }, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 7.dp)) {
                        Icon(Icons.Default.KeyboardArrowRight, null, tint = fg, modifier = Modifier.size(30.dp))
                    }
                }
            }
            SmallRemoteKey("SETUP", card, fg, Modifier.align(Alignment.TopStart)) { send("SETUP") }
            SmallRemoteKey("SOURCE", card, fg, Modifier.align(Alignment.TopEnd)) { send("SOURCE") }
            SmallRemoteKey("EXIT", card, fg, Modifier.align(Alignment.BottomStart)) { send("EXIT") }
            SmallRemoteKey("CH-LIST", card, fg, Modifier.align(Alignment.BottomEnd)) { send("CH_LIST") }
        }
    }
}

@Composable
private fun SmallRemoteKey(label: String, card: Color, fg: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(color = card, shape = CircleShape, modifier = modifier.size(50.dp).clickable(onClick = onClick), shadowElevation = 2.dp) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = fg, fontSize = 9.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun TouchSurface(card: Color, fg: Color, muted: Color, send: (String) -> Unit) {
    Surface(color = card, shape = RoundedCornerShape(25.dp), shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth().height(205.dp).clickable { send("TOUCH_TAP") }) {
        Box(Modifier.background(Brush.verticalGradient(listOf(card, card.copy(alpha = .88f)))), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.TouchApp, contentDescription = null, tint = muted, modifier = Modifier.size(30.dp))
                Text("TOUCHPAD", color = fg, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp, fontSize = 12.sp)
                Text("Swipe to move • Tap to select", color = muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun NumberPad(card: Color, fg: Color, muted: Color, send: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (1..4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (0..2).forEach { col ->
                    val n = if (row == 4) listOf(",", "0", "⌫")[col] else ((row - 1) * 3 + col + 1).toString()
                    Surface(color = card, shape = RoundedCornerShape(28.dp), modifier = Modifier.weight(1f).height(47.dp).clickable { send("KEY_$n") }, shadowElevation = 1.dp) {
                        Box(contentAlignment = Alignment.Center) { Text(n, color = fg, fontSize = 17.sp) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlCluster(card: Color, fg: Color, muted: Color, send: (String) -> Unit) {
    Surface(color = card, shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth(), shadowElevation = 2.dp) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 13.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                VerticalControl("＋", "VOL", "−", fg, muted, { send("VOLUME_UP") }, { send("VOLUME_DOWN") })
                RoundIcon(Icons.Default.Home, "Home", card, fg) { send("HOME") }
                RoundIcon(Icons.Default.PlayArrow, "Play/Pause", card, fg) { send("PLAY_PAUSE") }
                VerticalControl("⌃", "CH", "⌄", fg, muted, { send("CHANNEL_UP") }, { send("CHANNEL_DOWN") })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Surface(color = card, shape = RoundedCornerShape(30.dp), modifier = Modifier.width(130.dp).height(48.dp).clickable { send("BACK") }) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = fg) }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = { send("EXIT") }) { Text("EXIT", color = muted, fontSize = 10.sp) }
                TextButton(onClick = { send("SOURCE") }) { Text("SOURCE", color = muted, fontSize = 10.sp) }
                TextButton(onClick = { send("CH_LIST") }) { Text("CH-LIST", color = muted, fontSize = 10.sp) }
            }
        }
    }
}

@Composable
private fun VerticalControl(top: String, label: String, bottom: String, fg: Color, muted: Color, onTop: () -> Unit, onBottom: () -> Unit) {
    Surface(color = fg.copy(alpha = .045f), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.width(50.dp).height(105.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
            Text(top, color = fg, fontSize = 21.sp, modifier = Modifier.clickable { onTop() })
            Text(label, color = muted, fontSize = 9.sp)
            Text(bottom, color = fg, fontSize = 21.sp, modifier = Modifier.clickable { onBottom() })
        }
    }
}

@Composable
private fun Shortcut(name: String, mark: String, card: Color, fg: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(color = card, shape = RoundedCornerShape(24.dp), modifier = modifier.height(48.dp).clickable(onClick = onClick), shadowElevation = 1.dp) {
        Box(contentAlignment = Alignment.Center) {
            Text(if (name == "Netflix") "NETFLIX" else if (name == "YouTube") "▶ YouTube" else "prime video", color = if (name == "Netflix") Color.Red else if (name == "YouTube") Color(0xFFE62117) else Blue, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
    }
}

@Composable
private fun AppsScreen(card: Color, fg: Color, muted: Color, pkg: String, onPkg: (String) -> Unit, send: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Your TV Apps", color = fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        listOf("YouTube" to "com.google.android.youtube.tv", "Netflix" to "com.netflix.ninja", "Prime Video" to "com.amazon.amazonvideo.livingroom").forEach { (name, id) ->
            Surface(color = card, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().clickable { onPkg(id) }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Apps, null, tint = Blue)
                    Spacer(Modifier.width(12.dp)); Text(name, color = fg, modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ChevronRight, null, tint = muted)
                }
            }
        }
        OutlinedTextField(value = pkg, onValueChange = onPkg, modifier = Modifier.fillMaxWidth(), label = { Text("App package ID") })
        Button(onClick = { send("LAUNCH_$pkg") }, enabled = pkg.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Open on TV") }
    }
}

@Composable
private fun SimpleInfo(title: String, description: String, icon: androidx.compose.ui.graphics.vector.ImageVector, card: Color, fg: Color, muted: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(title, color = fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Surface(color = card, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, null, tint = Blue, modifier = Modifier.size(42.dp))
                Text(description, color = muted, textAlign = TextAlign.Center, fontSize = 12.sp)
                Text("Casting discovery is not implemented yet.", color = muted, fontSize = 10.sp)
            }
        }
    }
}
