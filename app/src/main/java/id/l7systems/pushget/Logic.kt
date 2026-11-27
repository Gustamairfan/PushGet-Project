package id.l7systems.pushget

import android.content.SharedPreferences
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

// ---------------------------------------------------------------- Server

data class Server(val code: String, val label: String)

val DEFAULT_SERVERS = listOf(
    Server("hpi", "HPI"), Server("hpitest3", "HPItest3"), Server("clms2", "CLMS 2"),
    Server("clms", "CLMS"), Server("ron88", "Ron 88"), Server("testapp", "Test App"),
    Server("aqina", "Aqina"), Server("standard", "Standard"), Server("sam", "SAM"),
    Server("agungputra", "Agung Putra"), Server("sjm", "SJM"), Server("sjm2", "SJM 2"),
    Server("prb", "Prambanan"), Server("dkt2", "DKT2"), Server("niro", "Niro"),
    Server("everseiko2", "Everseiko2"), Server("fiberstar", "Fiberstar"),
    Server("internal", "Internal"), Server("gil", "GIL"), Server("fabindo", "Fabindo"),
    Server("aha", "Aha"), Server("demo", "Demo"), Server("sgi", "SGI Live"),
    Server("pit", "PIT"), Server("sharp", "Sharp"), Server("inaco", "Inaco"),
    Server("inacotest", "Inaco Test"), Server("zeelandia", "Zeelandia"),
    Server("superfood", "Superfood"), Server("cas", "CAS"), Server("pas", "PAS"),
    Server("mtp", "MTP"), Server("erico", "Erico"), Server("csu", "CSU"),
    Server("roman", "Roman"), Server("romantest", "Roman-Test"),
    Server("trigunung", "Trigunung"), Server("metta", "METTA"),
    Server("greenfields", "Greenfields")
)

fun sdxletHost(code: String) = "sdxlet-$code.vendis.biz"
fun apiHost(code: String) = "api-$code.vendis.biz"

/** "serverbaru.vendis.biz" -> "serverbaru". Null kalau formatnya tidak valid. */
fun parseServerCode(input: String): String? {
    var s = input.trim().lowercase(Locale.US)
    s = s.removePrefix("https://").removePrefix("http://").trimEnd('/')
    s = s.removeSuffix(".vendis.biz").removePrefix("sdxlet-")
    return if (Regex("^[a-z0-9][a-z0-9_-]*$").matches(s)) s else null
}

fun loadCustomServers(p: SharedPreferences): List<Server> =
    (p.getString("custom_servers", "") ?: "").lines().mapNotNull {
        val c = it.trim()
        if (c.isEmpty()) null else Server(c, c.uppercase(Locale.US))
    }

fun saveCustomServers(p: SharedPreferences, list: List<Server>) {
    p.edit().putString("custom_servers", list.joinToString("\n") { it.code }).apply()
}

// ---------------------------------------------------------------- Login app

const val APP_USER = "l7systems"
// SHA-256 dari password aplikasi (bukan teks asli)
const val APP_PASS_SHA256 = "ce0911021bc31f688900baf4b9a225633015b6ed7263533c0156902a031fcaaa"

fun hashHex(algo: String, s: String): String =
    MessageDigest.getInstance(algo).digest(s.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

fun md5(s: String) = hashHex("MD5", s)
fun sha256(s: String) = hashHex("SHA-256", s)

fun checkAppLogin(user: String, pass: String) =
    user.trim().lowercase(Locale.US) == APP_USER && sha256(pass) == APP_PASS_SHA256

// ---------------------------------------------------------------- Network

data class HttpResult(val code: Int, val body: String)

object Net {
    private fun read(c: HttpURLConnection): HttpResult {
        val code = c.responseCode
        val st = if (code >= 400) c.errorStream else c.inputStream
        val text = st?.bufferedReader()?.use { it.readText() } ?: ""
        return HttpResult(code, text)
    }

    fun get(url: String, timeoutMs: Int = 20000): HttpResult {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = timeoutMs
            c.readTimeout = timeoutMs
            c.requestMethod = "GET"
            return read(c)
        } finally {
            c.disconnect()
        }
    }

    fun postForm(url: String, fields: Map<String, String>, timeoutMs: Int = 20000): HttpResult {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = timeoutMs
            c.readTimeout = timeoutMs
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            val body = fields.entries.joinToString("&") {
                URLEncoder.encode(it.key, "UTF-8") + "=" + URLEncoder.encode(it.value, "UTF-8")
            }
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            return read(c)
        } finally {
            c.disconnect()
        }
    }

    fun serverReachable(code: String): Boolean = try {
        get("https://${sdxletHost(code)}/94/VendisServlet", 8000).code in 200..499
    } catch (e: Exception) {
        false
    }
}

private fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

private const val DEVICE_ID = "9ff7085ff92ee05a"
private const val APP_VERSION = "94_v2.2.182.1"

fun buildLoginUrl(code: String, userId: String, password: String): String {
    val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
    val tc = "${System.currentTimeMillis()}-${Random.nextInt(100000000, 999999999)}"
    val pw = md5(if (password.isEmpty()) "123" else password)
    val params = listOf(
        "password" to pw, "sts" to now, "c" to "login", "av" to APP_VERSION,
        "tz" to "+7", "deviceId" to DEVICE_ID, "objectId" to userId, "ts" to now, "tc" to tc
    )
    return "https://${sdxletHost(code)}/94/VendisServlet?" +
        params.joinToString("&") { "${it.first}=${enc(it.second)}" }
}

/** Format respons login belum diketahui pasti, jadi parser dibuat longgar. */
fun extractOid(body: String): String? {
    val byKey = Regex("""["']?\boid\b["']?\s*[:=,]?\s*["']?(\d{6,})""", RegexOption.IGNORE_CASE)
        .find(body)?.groupValues?.get(1)
    if (byKey != null) return byKey
    return Regex("""\b\d{12}\b""").find(body)?.value
}

fun buildUnlockUrl(code: String, oid: String, n: Int) =
    "http://${apiHost(code)}:38888/api/v1/xs/internal/generate/unlockcode/$oid/$n"

fun extractUnlockCode(body: String): String? =
    Regex("""\b\d{1,3}-\d{6,}\b""").find(body)?.value

// ---------------------------------------------------------------- Commands

class Field(
    val key: String,
    val label: String,
    val default: String = "",
    val choices: List<String> = emptyList()
)

class Command(
    val label: String,
    val fields: List<Field> = emptyList(),
    val danger: Boolean = false,
    val build: (Map<String, String>) -> String
)

private fun q(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
private fun vds(vararg t: String) = "VDS [" + t.joinToString(" ") + "]"
private fun simple(label: String, name: String, danger: Boolean = false) =
    Command(label, emptyList(), danger) { vds(q(name)) }

val COMMANDS = listOf(
    simple("Reset Attendance", "reset-attendance", true),
    Command("Get Transport History", listOf(Field("email", "Email", "irfangustama@gmail.com"))) {
        vds(q("get-transport-history-email"), q(it["email"].orEmpty()))
    },
    Command(
        "Update-state-transmission-history",
        listOf(
            Field("type", "Status", "DONE", listOf("DONE", "QUEUE", "SENDING", "RETRYING")),
            Field("tc", "TC (ID transmisi)")
        )
    ) {
        vds(q("update-state-transmission-history"), q(it["type"].orEmpty()), q(it["tc"].orEmpty()))
    },
    simple("Refresh transport history", "refresh-transport-history"),
    simple("Refresh transmission history", "refresh-transmission-history"),
    simple("Get Material Data", "get-material-data"),
    simple("Pull Current Location", "send-current-location"),
    simple("Test Notification", "test-notif"),
    Command(
        "Run Query",
        listOf(
            Field("email", "Email", "almadoni@gmail.com"),
            Field("query", "Query SQL", "select * from payment")
        ),
        true
    ) {
        vds(q("run-query"), q(it["email"].orEmpty()), q(it["query"].orEmpty()))
    },
    Command("Test Message", listOf(Field("text", "Pesan", "ini ada masuk gak??"))) {
        vds(q("message"), q(it["text"].orEmpty()))
    },
    simple("Clear Lock HH", "clear-lock-condition"),
    simple("Push upgrade", "upgrade"),
    simple("Push Logout", "logout", true),
    simple("Push Refresh Product", "refresh-products"),
    simple("Fetch News", "fetch-news"),
    simple("Pull Assets Good", "get-assets"),
    Command("Get Spy Front Camera", listOf(Field("email", "Email", "irfangustama@gmail.com"))) {
        vds(q("get-spy-foto"), q(it["email"].orEmpty()))
    },
    simple("Pull Transmission History", "get-transmission-history"),
    simple("Check Free Storage and Ram", "check-free-storage-ram"),
    simple("Device Info", "device-info"),
    simple("Not Done Transport Comments", "not-done-transport-commands"),
    simple("Clear Data", "clear-data", true),
    Command("Allow edit outlet = false") { vds(q("enable-feature"), q("ALLOW_EDIT_OUTLET"), "false") },
    Command("ENABLE_MATERIAL = false") { vds(q("enable-feature"), q("ENABLE_MATERIAL"), q("false")) },
    Command("KEEP_SURVEY_DATA = false (form cuma sekali isi)") {
        vds(q("enable-feature"), q("KEEP_SURVEY_DATA"), "false")
    }
)
