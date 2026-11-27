package id.l7systems.pushget

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

// ---------------------------------------------------------------- util

fun copyText(ctx: Context, label: String, text: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(ctx, "Tersalin", Toast.LENGTH_SHORT).show()
}

// ---------------------------------------------------------------- komponen kecil

@Composable
fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .background(C.Card, shape)
            .border(1.dp, C.Line, shape)
            .padding(16.dp)
    ) {
        Text(title, color = C.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
fun PrimaryButton(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = C.Blue,
            contentColor = Color.White,
            disabledContainerColor = C.Line,
            disabledContentColor = C.Muted
        )
    ) {
        Text(text, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, C.Cyan),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = C.Cyan)
    ) {
        Text(text, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
fun <T> Picker(
    label: String,
    value: String,
    items: List<T>,
    itemLabel: (T) -> String,
    onPick: (T) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, null, tint = C.Cyan) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = fieldColors()
        )
        Box(
            Modifier
                .matchParentSize()
                .clickable { open = true }
        )
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier = Modifier.background(C.Card)
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(itemLabel(item), color = C.Text) },
                    onClick = {
                        onPick(item)
                        open = false
                    }
                )
            }
        }
    }
}

@Composable
fun Input(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    password: Boolean = false,
    numeric: Boolean = false,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = singleLine,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = fieldColors(),
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text)
    )
}

@Composable
fun StatusLamp(online: Boolean, busy: Boolean) {
    val (color, text) = when {
        !online -> C.Red to "OFFLINE"
        busy -> C.Yellow to "SYNC"
        else -> C.Green to "ONLINE"
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(width = 40.dp, height = 28.dp)
                .background(color, RoundedCornerShape(8.dp))
                .border(2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
        )
        Spacer(Modifier.height(2.dp))
        Text(text, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------- root + login

@Composable
fun Root(prefs: SharedPreferences) {
    var logged by remember { mutableStateOf(prefs.getBoolean("logged", false)) }
    if (!logged) {
        LoginScreen {
            prefs.edit().putBoolean("logged", true).apply()
            logged = true
        }
    } else {
        MainScreen(prefs) {
            prefs.edit().putBoolean("logged", false).apply()
            logged = false
        }
    }
}

@Composable
fun LoginScreen(onOk: () -> Unit) {
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(C.Bg0, C.Bg)))
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(48.dp))
            Image(
                painterResource(R.drawable.logo_pushget), null,
                Modifier
                    .size(150.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.height(16.dp))
            Text("PushGet", color = C.Text, fontSize = 36.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text(
                "Alat tempur tim support Vendis",
                color = C.Cyan, fontSize = 13.sp, letterSpacing = 1.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(36.dp))
            Input("Username", user, { user = it; err = "" })
            Spacer(Modifier.height(12.dp))
            Input("Password", pass, { pass = it; err = "" }, password = true)
            if (err.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(err, color = C.Red, fontSize = 13.sp)
            }
            Spacer(Modifier.height(22.dp))
            PrimaryButton("MASUK") {
                if (checkAppLogin(user, pass)) onOk() else err = "Username atau password salah"
            }
        }
    }
}

// ---------------------------------------------------------------- layar utama

@Composable
fun MainScreen(prefs: SharedPreferences, onLogout: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var customServers by remember { mutableStateOf(loadCustomServers(prefs)) }
    val servers = DEFAULT_SERVERS + customServers.filter { c -> DEFAULT_SERVERS.none { it.code == c.code } }

    var server by remember { mutableStateOf<Server?>(null) }
    var userId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var oid by remember { mutableStateOf("") }
    var cmd by remember { mutableStateOf<Command?>(null) }
    val params = remember { mutableStateMapOf<String, String>() }

    var busy by remember { mutableStateOf(0) }
    var online by remember { mutableStateOf(true) }
    var logLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var unlock by remember { mutableStateOf<String?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var confirmCmd by remember { mutableStateOf<Command?>(null) }
    val lastN = remember { mutableMapOf<String, Int>() }

    DisposableEffect(Unit) {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        online = cm.activeNetwork?.let {
            cm.getNetworkCapabilities(it)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } == true
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { online = true }
            override fun onLost(network: Network) { online = false }
        }
        cm.registerDefaultNetworkCallback(cb)
        onDispose { cm.unregisterNetworkCallback(cb) }
    }

    fun log(s: String) {
        val t = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        logLines = (logLines + "[$t] $s").takeLast(80)
    }

    fun launchTask(work: suspend () -> Unit) {
        scope.launch {
            busy += 1
            try {
                work()
            } catch (e: Exception) {
                log("✖ Gagal: ${e.javaClass.simpleName} ${e.message ?: ""}")
            } finally {
                busy -= 1
            }
        }
    }

    fun doCek() {
        val s = server
        if (s == null) { log("✖ Pilih server dulu"); return }
        if (userId.isBlank()) { log("✖ User ID belum diisi"); return }
        launchTask {
            log("→ Cek login ${s.label} / ${userId.trim()}")
            val r = withContext(Dispatchers.IO) { Net.get(buildLoginUrl(s.code, userId.trim(), password)) }
            val o = extractOid(r.body)
            if (o != null) {
                oid = o
                log("✔ OID ditemukan: $o")
            } else {
                log("✖ OID tidak ditemukan (HTTP ${r.code})")
                log(r.body.take(600))
            }
        }
    }

    fun doSend(c: Command) {
        val s = server
        if (s == null) { log("✖ Pilih server dulu"); return }
        if (oid.isBlank()) { log("✖ User ID (OID) kosong. Tekan CEK dulu"); return }
        val msg = c.build(params.toMap())
        launchTask {
            log("→ ${c.label}")
            log(msg)
            val r = withContext(Dispatchers.IO) {
                Net.postForm(
                    "http://register2.i-perform.info:7891/gcmpost",
                    mapOf(
                        "servlet" to s.code,
                        "user_id" to oid.trim(),
                        "collapsible" to "0",
                        "message" to msg
                    )
                )
            }
            log("← HTTP ${r.code} ${r.body.take(400)}")
        }
    }

    fun doUnlock() {
        val s = server
        if (s == null) { log("✖ Pilih server dulu"); return }
        val o = oid.trim()
        if (o.isEmpty()) { log("✖ User ID (OID) kosong. Tekan CEK dulu"); return }
        var n = Random.nextInt(10, 100)
        while (n == lastN[o]) n = Random.nextInt(10, 100)
        lastN[o] = n
        launchTask {
            unlock = null
            log("→ Buat kode unlock ($o / $n)")
            val r = withContext(Dispatchers.IO) { Net.get(buildUnlockUrl(s.code, o, n)) }
            val code = extractUnlockCode(r.body)
            if (code != null) {
                unlock = code
                log("✔ Kode unlock: $code")
            } else {
                log("✖ Kode tidak terbaca (HTTP ${r.code})")
                log(r.body.take(600))
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(C.Bg0, C.Bg)))
    ) {
        // ---- header
        Row(
            Modifier
                .fillMaxWidth()
                .background(C.Bg0)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painterResource(R.drawable.logo_pushget), null,
                Modifier
                    .size(46.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("PushGet", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Text(
                    "Alat tempur tim support Vendis",
                    color = C.Muted, fontSize = 10.sp, maxLines = 1
                )
            }
            StatusLamp(online, busy > 0)
            Spacer(Modifier.width(14.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = { showAdd = true },
                    modifier = Modifier
                        .size(34.dp)
                        .border(2.dp, C.Cyan, CircleShape)
                ) {
                    Icon(Icons.Default.Add, "Tambah server", tint = C.Cyan)
                }
                Text("Tambah server", color = C.Muted, fontSize = 9.sp)
            }
        }

        // ---- isi
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "PUSH COMMENT HH",
                color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.Black,
                letterSpacing = 2.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
            )

            Panel("1 · LOGIN & CEK OID") {
                Picker("Server", server?.label ?: "", servers, { it.label }) { server = it }
                Spacer(Modifier.height(10.dp))
                Input("User ID", userId, { userId = it })
                Spacer(Modifier.height(10.dp))
                Input("Password (kosong = 123)", password, { password = it }, password = true)
                Spacer(Modifier.height(14.dp))
                PrimaryButton("CEK", enabled = busy == 0) { doCek() }
            }

            Panel("2 · KIRIM PERINTAH") {
                Input("User ID (OID)", oid, { oid = it })
                Spacer(Modifier.height(10.dp))
                Picker("Command", cmd?.label ?: "", COMMANDS, { it.label }) { c ->
                    cmd = c
                    params.clear()
                    c.fields.forEach { params[it.key] = it.default }
                }
                val c = cmd
                if (c != null) {
                    c.fields.forEach { f ->
                        Spacer(Modifier.height(10.dp))
                        if (f.choices.isNotEmpty()) {
                            Picker(f.label, params[f.key] ?: "", f.choices, { it }) { params[f.key] = it }
                        } else {
                            Input(f.label, params[f.key] ?: "", { params[f.key] = it })
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton("KIRIM PERINTAH", enabled = cmd != null && busy == 0) {
                    val cc = cmd
                    if (cc != null) {
                        if (cc.danger) confirmCmd = cc else doSend(cc)
                    }
                }
                Spacer(Modifier.height(10.dp))
                GhostButton("CREATE KODE UNLOCK") { doUnlock() }
            }

            Panel("3 · HASIL") {
                val code = unlock
                if (code != null) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(C.Field, RoundedCornerShape(12.dp))
                            .border(1.dp, C.Cyan, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("KODE UNLOCK", color = C.Muted, fontSize = 11.sp, letterSpacing = 2.sp)
                        SelectionContainer {
                            Text(
                                code, color = C.Cyan, fontSize = 30.sp,
                                fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        PrimaryButton("SALIN KODE") { copyText(ctx, "unlock", code) }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                SelectionContainer {
                    Text(
                        if (logLines.isEmpty()) "Belum ada aktivitas." else logLines.joinToString("\n"),
                        color = C.Silver, fontSize = 12.sp, fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(C.Field, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { copyText(ctx, "log", logLines.joinToString("\n")) }) {
                        Text("SALIN LOG", color = C.Cyan)
                    }
                    TextButton(onClick = { logLines = emptyList(); unlock = null }) {
                        Text("BERSIHKAN", color = C.Muted)
                    }
                }
            }

            TextButton(onClick = onLogout, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("KELUAR", color = C.Orange, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    // ---- dialog konfirmasi perintah berbahaya
    val cc = confirmCmd
    if (cc != null) {
        AlertDialog(
            onDismissRequest = { confirmCmd = null },
            containerColor = C.Card,
            title = { Text("Yakin kirim?", color = C.Text) },
            text = {
                Text(
                    "\"${cc.label}\" akan dijalankan di HH user $oid (${server?.label ?: "-"}).",
                    color = C.Silver
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmCmd = null; doSend(cc) }) {
                    Text("KIRIM", color = C.Orange, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmCmd = null }) { Text("BATAL", color = C.Muted) }
            }
        )
    }

    // ---- dialog tambah server
    if (showAdd) {
        AddServerDialog(
            existing = servers,
            runTask = { w -> launchTask(w) },
            onDismiss = { showAdd = false },
            onSave = { s ->
                customServers = customServers + s
                saveCustomServers(prefs, customServers)
                server = s
                showAdd = false
                log("✔ Server ditambahkan: ${s.label}")
            }
        )
    }
}

@Composable
fun AddServerDialog(
    existing: List<Server>,
    runTask: ((suspend () -> Unit)) -> Unit,
    onDismiss: () -> Unit,
    onSave: (Server) -> Unit
) {
    var input by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Contoh: serverbaru.vendis.biz") }
    var statusColor by remember { mutableStateOf(C.Muted) }
    var validCode by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Card,
        title = { Text("Tambah server", color = C.Text) },
        text = {
            Column {
                Input("Server", input, {
                    input = it
                    validCode = null
                    status = "Tekan VALIDASI dulu"
                    statusColor = C.Muted
                })
                Spacer(Modifier.height(8.dp))
                Text(status, color = statusColor, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Row {
                TextButton(
                    enabled = !checking && input.isNotBlank(),
                    onClick = {
                        val code = parseServerCode(input)
                        if (code == null) {
                            status = "Format salah. Pakai contoh: serverbaru.vendis.biz"
                            statusColor = C.Red
                        } else if (existing.any { it.code == code }) {
                            status = "Server sudah ada di daftar"
                            statusColor = C.Orange
                        } else {
                            checking = true
                            status = "Memeriksa..."
                            statusColor = C.Yellow
                            runTask {
                                val ok = try {
                                    withContext(Dispatchers.IO) { Net.serverReachable(code) }
                                } finally {
                                    checking = false
                                }
                                if (ok) {
                                    validCode = code
                                    status = "✔ Server valid dan bisa diakses"
                                    statusColor = C.Green
                                } else {
                                    status = "✖ Server tidak bisa diakses"
                                    statusColor = C.Red
                                }
                            }
                        }
                    }
                ) { Text("VALIDASI", color = C.Cyan, fontWeight = FontWeight.Bold) }
                TextButton(
                    enabled = validCode != null,
                    onClick = { validCode?.let { onSave(Server(it, it.uppercase(Locale.US))) } }
                ) { Text("SAVE", color = if (validCode != null) C.Green else C.Muted, fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("BATAL", color = C.Muted) }
        }
    )
}
