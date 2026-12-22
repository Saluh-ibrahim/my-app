package com.fatatla3bet.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private val Black = Color(0xFF090A0B)
private val Panel = Color(0xFF17191C)
private val White = Color(0xFFF4F5F6)
private val Silver = Color(0xFFBFC5CA)
private val Green = Color(0xFF3AA879)
private val Red = Color(0xFFD45C62)

private val games = listOf(
    "تركس", "طرنيب", "كونكان", "بلوت", "هاند",
    "هاند سعودي", "تركس شراكة", "استعمار (سبعة الكبة)", "ليخة", "400"
)

data class Player(val id: Long, val name: String)
data class Round(val scores: Map<Long, Int>)
data class Session(
    val id: Long,
    val game: String,
    val players: List<Player>,
    val rounds: List<Round>,
    val finished: Boolean = false
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FatatApp() }
    }
}

@Composable
private fun FatatApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("fatat_data", 0) }
    var players by remember { mutableStateOf(loadPlayers(prefs)) }
    var sessions by remember { mutableStateOf(loadSessions(prefs)) }
    var page by remember { mutableStateOf("home") }
    var selectedGame by remember { mutableStateOf("") }
    var currentSessionId by remember { mutableLongStateOf(-1L) }
    var newPlayer by remember { mutableStateOf("") }
    var names by remember { mutableStateOf(List(4) { "" }) }
    var scoreInputs by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }
    var message by remember { mutableStateOf("") }

    fun persist() {
        prefs.edit()
            .putString("players", JSONArray().apply { players.forEach { put(JSONObject().put("id", it.id).put("name", it.name)) } }.toString())
            .putString("sessions", encodeSessions(sessions))
            .apply()
    }

    val current = sessions.find { it.id == currentSessionId }
    val totals = current?.players?.associate { p ->
        p.id to (current.rounds.sumOf { it.scores[p.id] ?: 0 })
    } ?: emptyMap()

    MaterialTheme(colorScheme = darkColorScheme(
        background = Black, surface = Panel, primary = White,
        secondary = Green, error = Red, onBackground = White,
        onSurface = White, onPrimary = Black
    )) {
        Surface(Modifier.fillMaxSize(), color = Black) {
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("♠  فتت لعبت", fontSize = 23.sp, fontWeight = FontWeight.Black, color = White)
                        Text("دفتر ألعابك الذكي", fontSize = 11.sp, color = Silver)
                    }
                    Text("● حفظ محلي", color = Green, fontSize = 11.sp)
                }
                HorizontalDivider(color = Color(0xFF303438))
                when (page) {
                    "home" -> {
                        Spacer(Modifier.height(24.dp))
                        Text("فتت لعبت؟", fontSize = 32.sp, fontWeight = FontWeight.Black)
                        Text("خلّي الحساب علينا.", fontSize = 24.sp, color = Silver, fontWeight = FontWeight.Bold)
                        Text("سجّل الجولات وتابع نتائج جلساتك.", color = Silver, fontSize = 13.sp)
                        Spacer(Modifier.height(22.dp))
                        Button(onClick = { page = "games" }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text("ابدأ جلسة جديدة")
                        }
                        Spacer(Modifier.height(22.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SummaryTile("اللاعبون", players.size.toString(), Modifier.weight(1f))
                            SummaryTile("الجلسات", sessions.size.toString(), Modifier.weight(1f))
                            SummaryTile("الجولات", sessions.sumOf { it.rounds.size }.toString(), Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(24.dp))
                        Text("الألعاب", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(games) { game ->
                                GameRow(game) { selectedGame = game; names = List(4) { "" }; page = "setup" }
                            }
                        }
                    }
                    "games" -> {
                        PageHeader("اختار اللعبة") { page = "home" }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(games) { game -> GameRow(game) { selectedGame = game; names = List(4) { "" }; page = "setup" } }
                        }
                    }
                    "setup" -> {
                        PageHeader("جلسة $selectedGame") { page = "games" }
                        Text("أدخل أسماء اللاعبين", color = Silver)
                        Spacer(Modifier.height(10.dp))
                        names.forEachIndexed { index, value ->
                            OutlinedTextField(
                                value = value,
                                onValueChange = { v -> names = names.toMutableList().also { it[index] = v } },
                                label = { Text("اللاعب ${index + 1}") },
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                singleLine = true
                            )
                        }
                        Button(onClick = {
                            val clean = names.map { it.trim() }.filter { it.isNotEmpty() }
                            if (clean.size < 2 || clean.distinctBy { it.lowercase() }.size != clean.size) {
                                message = "أدخل اسمَي لاعبين على الأقل دون تكرار"
                            } else {
                                val ps = clean.map { Player(System.nanoTime() + it.hashCode(), it) }
                                val s = Session(System.currentTimeMillis(), selectedGame, ps, emptyList())
                                sessions = listOf(s) + sessions
                                currentSessionId = s.id
                                scoreInputs = emptyMap()
                                persist()
                                page = "score"
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("ابدأ التسجيل") }
                        if (message.isNotEmpty()) Text(message, color = Red)
                    }
                    "score" -> {
                        if (current == null) {
                            page = "home"
                        } else {
                            PageHeader(current.game) { page = "home" }
                            Text("الجولة ${current.rounds.size + 1}", color = Silver)
                            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(current.players) { p ->
                                    OutlinedTextField(
                                        value = scoreInputs[p.id] ?: "",
                                        onValueChange = { scoreInputs = scoreInputs + (p.id to it) },
                                        label = { Text(p.name) },
                                        placeholder = { Text("النقاط") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                }
                                item {
                                    Button(onClick = {
                                        val parsed = current.players.mapNotNull { p ->
                                            scoreInputs[p.id]?.toIntOrNull()?.let { p.id to it }
                                        }.toMap()
                                        if (parsed.size != current.players.size) {
                                            message = "أدخل نتيجة رقمية لكل لاعب"
                                        } else {
                                            val updated = current.copy(rounds = current.rounds + Round(parsed))
                                            sessions = sessions.map { if (it.id == current.id) updated else it }
                                            scoreInputs = emptyMap()
                                            message = "تم حفظ الجولة"
                                            persist()
                                        }
                                    }, modifier = Modifier.fillMaxWidth()) { Text("حفظ الجولة") }
                                }
                                item { Text("الترتيب الحالي", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                                items(current.players.sortedByDescending { totals[it.id] ?: 0 }) { p ->
                                    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(10.dp)).padding(13.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(p.name); Text((totals[p.id] ?: 0).toString(), color = Green, fontWeight = FontWeight.Bold)
                                    }
                                }
                                item {
                                    OutlinedButton(onClick = {
                                        if (current.rounds.isNotEmpty()) {
                                            sessions = sessions.map { if (it.id == current.id) it.copy(rounds = it.rounds.dropLast(1)) else it }
                                            persist()
                                        }
                                    }, modifier = Modifier.fillMaxWidth()) { Text("تراجع عن آخر جولة") }
                                    Button(onClick = {
                                        sessions = sessions.map { if (it.id == current.id) it.copy(finished = true) else it }
                                        persist()
                                        page = "history"
                                    }, modifier = Modifier.fillMaxWidth()) { Text("إنهاء الجلسة") }
                                }
                            }
                            if (message.isNotEmpty()) Text(message, color = Green, fontSize = 12.sp)
                        }
                    }
                    "players" -> {
                        PageHeader("اللاعبون") { page = "home" }
                        OutlinedTextField(newPlayer, { newPlayer = it }, label = { Text("اسم اللاعب") }, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            val n = newPlayer.trim()
                            if (n.isNotEmpty() && players.none { it.name.equals(n, true) }) {
                                players = players + Player(System.currentTimeMillis(), n); newPlayer = ""; persist()
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Text("إضافة لاعب") }
                        LazyColumn { items(players) { p ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(p.name, Modifier.weight(1f))
                                IconButton(onClick = { players = players.filterNot { it.id == p.id }; persist() }) { Icon(Icons.Default.Delete, null, tint = Red) }
                            }
                        } }
                    }
                    "history" -> {
                        PageHeader("سجل الجلسات") { page = "home" }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(sessions) { s ->
                                Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(s.game, fontWeight = FontWeight.Bold)
                                            Text("${s.players.size} لاعبين · ${s.rounds.size} جولة · ${if (s.finished) "مكتملة" else "جارية"}", color = Silver, fontSize = 11.sp)
                                        }
                                        TextButton(onClick = { currentSessionId = s.id; page = if (s.finished) "history" else "score" }) { Text("فتح") }
                                        IconButton(onClick = { sessions = sessions.filterNot { it.id == s.id }; persist() }) { Icon(Icons.Default.Delete, null, tint = Red) }
                                    }
                                }
                            }
                        }
                    }
                }
                if (page != "score") {
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        TextButton(onClick = { page = "home" }) { Text("الرئيسية") }
                        TextButton(onClick = { page = "players" }) { Icon(Icons.Default.Groups, null); Text("اللاعبون") }
                        TextButton(onClick = { page = "history" }) { Icon(Icons.Default.History, null); Text("السجل") }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(12.dp)) {
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(label, color = Silver, fontSize = 10.sp)
        }
    }
}

@Composable
private fun GameRow(game: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("♠", color = if (game.contains("بلوت") || game.contains("استعمار")) Red else Green, fontSize = 24.sp)
            Spacer(Modifier.width(14.dp))
            Text(game, Modifier.weight(1f), fontWeight = FontWeight.Bold)
            Text("اختيار", color = Silver, fontSize = 11.sp)
        }
    }
}

@Composable
private fun PageHeader(title: String, back: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = back) { Icon(Icons.Default.ArrowBack, null, tint = Silver) }
        Text(title, fontSize = 21.sp, fontWeight = FontWeight.Bold)
    }
}

private fun loadPlayers(prefs: android.content.SharedPreferences): List<Player> = try {
    val arr = JSONArray(prefs.getString("players", "[]"))
    (0 until arr.length()).map { i -> arr.getJSONObject(i).let { Player(it.getLong("id"), it.getString("name")) } }
} catch (_: Exception) { emptyList() }

private fun encodeSessions(sessions: List<Session>): String = JSONArray().apply {
    sessions.forEach { s ->
        put(JSONObject().apply {
            put("id", s.id); put("game", s.game); put("finished", s.finished)
            put("players", JSONArray().apply { s.players.forEach { put(JSONObject().put("id", it.id).put("name", it.name)) } })
            put("rounds", JSONArray().apply {
                s.rounds.forEach { r ->
                    put(JSONObject().apply { r.scores.forEach { (id, score) -> put(id.toString(), score) } })
                }
            })
        })
    }
}.toString()

private fun loadSessions(prefs: android.content.SharedPreferences): List<Session> = try {
    val arr = JSONArray(prefs.getString("sessions", "[]"))
    (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        val psArr = o.getJSONArray("players")
        val ps = (0 until psArr.length()).map { j -> psArr.getJSONObject(j).let { Player(it.getLong("id"), it.getString("name")) } }
        val rsArr = o.getJSONArray("rounds")
        val rs = (0 until rsArr.length()).map { j ->
            val ro = rsArr.getJSONObject(j)
            val map = mutableMapOf<Long, Int>()
            ps.forEach { p -> if (ro.has(p.id.toString())) map[p.id] = ro.getInt(p.id.toString()) }
            Round(map)
        }
        Session(o.getLong("id"), o.getString("game"), ps, rs, o.optBoolean("finished"))
    }
} catch (_: Exception) { emptyList() }
