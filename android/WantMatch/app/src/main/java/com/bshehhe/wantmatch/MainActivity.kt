package com.bshehhe.wantmatch

import android.os.Bundle
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bshehhe.wantmatch.data.*
import com.bshehhe.wantmatch.ui.theme.WantMatchTheme
import java.text.DateFormat
import java.util.Date
import kotlin.math.ceil
import kotlin.math.log2

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = WantMatchRepository(getSharedPreferences("wantmatch", MODE_PRIVATE))
        setContent { WantMatchApp(repository) }
    }
}

@Composable
private fun WantMatchApp(repository: WantMatchRepository) {
    val initial = remember { repository.load() }
    val products = remember { mutableStateListOf<Product>().apply { addAll(initial.products) } }
    val history = remember { mutableStateListOf<MatchRecord>().apply { addAll(initial.history) } }
    var theme by remember { mutableStateOf(initial.theme) }
    var tournament by remember { mutableStateOf(initial.tournament) }
    var page by remember { mutableStateOf("home") }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var deleteTarget by remember { mutableStateOf<Product?>(null) }
    var pendingImport by remember { mutableStateOf<List<ImportedProduct>?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    ?: throw IllegalArgumentException("Не вдалося прочитати файл.")
                pendingImport = ProductJsonImporter.parse(json)
            } catch (e: Exception) {
                importError = e.message ?: "Не вдалося імпортувати JSON."
            }
        }
    }

    fun persist() = repository.save(AppData(products.toList(), history.toList(), theme, tournament))

    fun startOrResumeTournament() {
        val active = tournament
        if (active == null || active.isComplete || active.participants.any { id -> products.none { it.id == id } }) {
            tournament = null
        }
        page = "tournament"
        persist()
    }

    fun chooseTournamentWinner(winnerId: Long) {
        val current = tournament ?: return
        val match = current.rounds.getOrNull(current.currentRound)?.getOrNull(current.currentMatch) ?: return
        val loserId = if (winnerId == match.aId) match.bId else match.aId
        val winnerIndex = products.indexOfFirst { it.id == winnerId }
        val loserIndex = loserId?.let { id -> products.indexOfFirst { it.id == id } } ?: -1
        if (winnerIndex < 0 || loserIndex < 0) return
        val winnerName = products[winnerIndex].name
        val loserName = products[loserIndex].name
        products[winnerIndex] = products[winnerIndex].copy(wins = products[winnerIndex].wins + 1)
        products[loserIndex] = products[loserIndex].copy(losses = products[loserIndex].losses + 1)
        val timestamp = System.currentTimeMillis()
        val recordId = maxOf(timestamp, (history.maxOfOrNull { it.id } ?: 0L) + 1L)
        history.add(MatchRecord(recordId, winnerId, loserId!!, winnerName, loserName, timestamp))
        tournament = TournamentEngine.choose(current, winnerId)
        persist()
    }

    fun undoTournamentChoice() {
        val current = tournament ?: return
        val decision = current.decisions.lastOrNull() ?: return
        val match = current.rounds.getOrNull(decision.roundIndex)?.getOrNull(decision.matchIndex) ?: return
        val loserId = if (decision.winnerId == match.aId) match.bId else match.aId
        val wi = products.indexOfFirst { it.id == decision.winnerId }
        val li = loserId?.let { id -> products.indexOfFirst { it.id == id } } ?: -1
        if (wi >= 0) products[wi] = products[wi].copy(wins = (products[wi].wins - 1).coerceAtLeast(0))
        if (li >= 0) products[li] = products[li].copy(losses = (products[li].losses - 1).coerceAtLeast(0))
        val last = history.lastOrNull()
        if (last != null && last.winnerId == decision.winnerId && last.loserId == loserId) history.removeAt(history.lastIndex)
        tournament = TournamentEngine.undo(current)
        persist()
    }

    fun saveProduct(name: String, price: String, note: String) {
        val id = editingId
        if (id == null) {
            val productId = maxOf(System.currentTimeMillis(), (products.maxOfOrNull { it.id } ?: 0L) + 1L)
            products.add(Product(productId, name.trim(), price.trim(), note.trim()))
        }
        else {
            val index = products.indexOfFirst { it.id == id }
            if (index >= 0) products[index] = products[index].copy(name = name.trim(), price = price.trim(), note = note.trim())
        }
        editingId = null
        persist()
        page = "home"
    }

    WantMatchTheme(darkTheme = when (theme) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
    }) {
        Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (page) {
                    "form" -> {
                        val current = products.firstOrNull { it.id == editingId }
                        ProductForm(current, onBack = { page = "home" }, onSave = ::saveProduct)
                    }
                    "tournament" -> TournamentPage(
                        state = tournament,
                        products = products,
                        onBack = { page = "home" },
                        onChoose = ::chooseTournamentWinner,
                        onUndo = ::undoTournamentChoice,
                        onNew = { mode, rounds ->
                            tournament = TournamentEngine.create(
                                productIds = products.map { it.id },
                                mode = mode,
                                customRounds = rounds
                            )
                            persist()
                        }
                    )
                    "ranking" -> RankingPage(products, onBack = { page = "home" })
                    "history" -> HistoryPage(history, onBack = { page = "home" }, onUndo = {
                        val last = history.lastOrNull()
                        val decision = tournament?.decisions?.lastOrNull()
                        val lastTournamentMatch = decision?.let { d ->
                            tournament?.rounds?.getOrNull(d.roundIndex)?.getOrNull(d.matchIndex)
                        }
                        val tournamentLoser = lastTournamentMatch?.let { match ->
                            if (decision?.winnerId == match.aId) match.bId else match.aId
                        }
                        if (last != null && decision != null && last.winnerId == decision.winnerId && last.loserId == tournamentLoser) {
                            undoTournamentChoice()
                        } else if (last != null) {
                            val wi = products.indexOfFirst { it.id == last.winnerId }
                            val li = products.indexOfFirst { it.id == last.loserId }
                            if (wi >= 0) products[wi] = products[wi].copy(wins = (products[wi].wins - 1).coerceAtLeast(0))
                            if (li >= 0) products[li] = products[li].copy(losses = (products[li].losses - 1).coerceAtLeast(0))
                            history.removeAt(history.lastIndex)
                            persist()
                        }
                    })
                    "settings" -> SettingsPage(theme, onTheme = { theme = it; persist() }, onBack = { page = "home" })
                    else -> HomePage(
                        products = products,
                        activeTournament = tournament?.takeUnless { it.isComplete },
                        onAdd = { editingId = null; page = "form" },
                        onTournament = ::startOrResumeTournament,
                        onRanking = { page = "ranking" },
                        onHistory = { page = "history" },
                        onSettings = { page = "settings" },
                        onEdit = { editingId = it.id; page = "form" },
                        onDelete = { deleteTarget = it },
                        onImport = { importLauncher.launch(arrayOf("*/*")) }
                    )
                }
            }
        }
    }

    val imported = pendingImport
    if (imported != null) {
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Імпорт товарів") },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState())
                        .heightIn(max = 300.dp)
                ) {
                    Text("Буде додано товарів: ${imported.size}")
                    Spacer(Modifier.height(10.dp))
                    imported.take(15).forEachIndexed { index, product ->
                        Text(
                            "${index + 1}. ${product.name}" +
                                if (product.price.isNotBlank()) " · ${product.price} грн" else ""
                        )
                        if (product.note.isNotBlank()) {
                            Text(
                                product.note,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    if (imported.size > 15) {
                        Text("…і ще ${imported.size - 15} товарів")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val maxExistingId = products.maxOfOrNull { it.id } ?: 0L
                    require(maxExistingId <= Long.MAX_VALUE - imported.size - 1) {
                        "Не вдалося створити унікальні ID товарів."
                    }

                    var nextId = maxOf(System.currentTimeMillis(), maxExistingId + 1L)

                    val newProducts = imported.map { item ->
                        Product(
                            id = nextId++,
                            name = item.name,
                            price = item.price,
                            note = item.note
                        )
                    }
                    products.addAll(newProducts)
                    pendingImport = null
                    persist()
                }) { Text("Імпортувати") }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) {
                    Text("Скасувати")
                }
            }
        )
    }

    val error = importError
    if (error != null) {
        AlertDialog(
            onDismissRequest = { importError = null },
            title = { Text("Помилка імпорту") },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = { importError = null }) {
                    Text("Зрозуміло")
                }
            }
        )
    }

    val target = deleteTarget
    if (target != null) {
        val cancelsTournament = tournament?.let { !it.isComplete && target.id in it.participants } == true
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Видалити товар?") },
            text = { Text(if (cancelsTournament) "«${target.name}» буде видалено. Поточний турнір також буде скасовано." else "«${target.name}» буде видалено. Записи історії збережуть назву товару.") },
            confirmButton = {
                TextButton(onClick = {
                    products.removeAll { it.id == target.id }
                    if (cancelsTournament) tournament = null
                    deleteTarget = null
                    persist()
                }) { Text("Видалити", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Скасувати") } }
        )
    }
}

@Composable
private fun HomePage(
    products: List<Product>, activeTournament: TournamentState?, onAdd: () -> Unit,
    onTournament: () -> Unit, onRanking: () -> Unit, onHistory: () -> Unit,
    onSettings: () -> Unit, onEdit: (Product) -> Unit, onDelete: (Product) -> Unit,
    onImport: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("WantMatch", fontSize = 30.sp, fontWeight = FontWeight.Black)
                Text("Вибирай розумніше.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Налаштування") }
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("ТОВАРІВ", products.size.toString(), Modifier.weight(1f))
            StatCard("ПЕРЕМОГ", products.sumOf { it.wins }.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().height(54.dp)) {
            Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("Додати покупку")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onTournament, enabled = products.size >= 2,
            modifier = Modifier.fillMaxWidth().height(54.dp)) {
            Icon(Icons.Default.EmojiEvents, null); Spacer(Modifier.width(8.dp))
            Text(if (activeTournament != null) "Продовжити турнір" else "Почати турнір")
        }
        if (activeTournament != null) {
            Text("Турнір не завершено · раунд ${activeTournament.currentRound + 1}",
                color = MaterialTheme.colorScheme.primary, fontSize = 12.sp,
                modifier = Modifier.padding(top = 5.dp))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onImport,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("Імпортувати товари з JSON")
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Мої покупки", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = onRanking) { Text("Рейтинг") }
            IconButton(onClick = onHistory) { Icon(Icons.Default.History, "Історія") }
        }
        if (products.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Тут поки порожньо. Додай першу покупку.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items(products.sortedWith(compareByDescending<Product> { it.score }.thenBy { it.name }), key = { it.id }) { p ->
                Card(shape = RoundedCornerShape(17.dp)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(buildString {
                                if (p.price.isNotBlank()) append("${p.price} грн")
                                if (p.note.isNotBlank()) { if (isNotEmpty()) append(" · "); append(p.note) }
                                if (isEmpty()) append("Без опису")
                            }, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 2)
                            Text("Перемог: ${p.wins} · Поразок: ${p.losses}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        }
                        IconButton(onClick = { onEdit(p) }) { Icon(Icons.Default.Edit, "Редагувати") }
                        IconButton(onClick = { onDelete(p) }) { Icon(Icons.Default.Delete, "Видалити", tint = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier) {
    Card(modifier) { Column(Modifier.padding(15.dp)) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 23.sp, fontWeight = FontWeight.Bold)
    } }
}

@Composable
private fun ProductForm(product: Product?, onBack: () -> Unit, onSave: (String, String, String) -> Unit) {
    var name by remember(product?.id) { mutableStateOf(product?.name.orEmpty()) }
    var price by remember(product?.id) { mutableStateOf(product?.price.orEmpty()) }
    var note by remember(product?.id) { mutableStateOf(product?.note.orEmpty()) }
    var error by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        BackButton(onBack)
        Spacer(Modifier.height(14.dp))
        Text(if (product == null) "Нова покупка" else "Редагувати покупку", fontSize = 28.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(name, { name = it; error = "" }, modifier = Modifier.fillMaxWidth(), label = { Text("Назва товару *") }, singleLine = true)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(price, { price = it; error = "" }, modifier = Modifier.fillMaxWidth(), label = { Text("Ціна (грн)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(note, { note = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Опис / примітка") }, minLines = 3)
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.weight(1f))
        Button(onClick = {
            val normalized = price.trim().replace(',', '.')
            val validPrice = normalized.isBlank() || normalized.toDoubleOrNull()?.let { it >= 0.0 } == true
            when {
                name.isBlank() -> error = "Вкажи назву товару."
                name.trim().length > 80 -> error = "Назва має бути не довшою за 80 символів."
                !validPrice -> error = "Ціна має бути невід’ємним числом."
                note.length > 500 -> error = "Примітка має бути не довшою за 500 символів."
                else -> onSave(name, normalized, note)
            }
        }, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Зберегти") }
    }
}

@Composable
private fun TournamentPage(
    state: TournamentState?, products: List<Product>, onBack: () -> Unit,
    onChoose: (Long) -> Unit, onUndo: () -> Unit,
    onNew: (TournamentMode, Int?) -> Unit
) {
    val productMap = products.associateBy { it.id }
    val currentMatch = state?.let {
        if (it.isComplete) null
        else it.rounds.getOrNull(it.currentRound)?.getOrNull(it.currentMatch)
    }
    val maximumRounds = ceil(log2(products.size.coerceAtLeast(2).toDouble())).toInt().coerceAtLeast(1)
    var selectedMode by remember { mutableStateOf(TournamentMode.CLASSIC) }
    var selectedRounds by remember { mutableStateOf(1) }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            BackButton(onBack)
            Text("Турнірна сітка", fontSize = 29.sp, fontWeight = FontWeight.Black)
        }

        if (state == null || state.isComplete) {
            if (state?.isComplete == true) {
                val finalists = state.finalistIds.mapNotNull(productMap::get)
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                Icons.Default.EmojiEvents, null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            if (state.championId != null) {
                                val champion = productMap[state.championId]
                                Text("ЧЕМПІОН ТУРНІРУ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    champion?.name ?: "Товар видалено",
                                    fontSize = 25.sp,
                                    fontWeight = FontWeight.Black
                                )
                                champion?.price?.takeIf { it.isNotBlank() }?.let {
                                    Text("$it грн")
                                }
                            } else {
                                Text("ФІНАЛІСТИ ТУРНІРУ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                finalists.forEach {
                                    Text(it.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text("Учасників: ${state.participants.size}")
                            Text(
                                when (state.mode) {
                                    TournamentMode.CLASSIC -> "Класичний режим"
                                    TournamentMode.QUICK -> "Швидкий режим · 1 раунд"
                                    TournamentMode.CUSTOM -> "Кастомний режим · ${state.maxRounds} раундів"
                                }
                            )
                        }
                    }
                }
            } else {
                item {
                    Text(
                        "Обери формат змагання для своїх товарів.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Text("РЕЖИМ ТУРНІРУ", fontWeight = FontWeight.Black, fontSize = 15.sp)
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(
                        TournamentMode.CLASSIC to ("Класичний" to "Повна сітка до одного чемпіона."),
                        TournamentMode.QUICK to ("Швидкий" to "Один раунд. Переможці пар стають фіналістами."),
                        TournamentMode.CUSTOM to ("Кастомний" to "Самостійно обери кількість раундів.")
                    ).forEach { (mode, details) ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedMode = mode
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selectedMode == mode)
                                    MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text(details.first, fontWeight = FontWeight.Bold)
                                Text(
                                    details.second,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (selectedMode == TournamentMode.CUSTOM) {
                item {
                    Text("КІЛЬКІСТЬ РАУНДІВ", fontWeight = FontWeight.Bold)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedButton(
                            onClick = { selectedRounds = (selectedRounds - 1).coerceAtLeast(1) },
                            enabled = selectedRounds > 1
                        ) { Text("−") }

                        Text(
                            "$selectedRounds із $maximumRounds",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedButton(
                            onClick = {
                                selectedRounds = (selectedRounds + 1).coerceAtMost(maximumRounds)
                            },
                            enabled = selectedRounds < maximumRounds
                        ) { Text("+") }
                    }
                    Text(
                        "Після останнього раунду всі переможці пар стануть фіналістами.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        onNew(
                            selectedMode,
                            if (selectedMode == TournamentMode.CUSTOM) selectedRounds else null
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    enabled = products.size >= 2
                ) {
                    Text(if (state == null) "Почати турнір" else "Новий турнір")
                }
                if (products.size < 2) {
                    Text("Додай щонайменше два товари.", color = MaterialTheme.colorScheme.error)
                }
            }
        } else {
            val roundMatches = state.rounds.getOrNull(state.currentRound).orEmpty()
            val totalRounds = state.maxRounds ?: maximumRounds
            val roundTitle = when (roundMatches.size) {
                1 -> "Фінал"
                2 -> "Півфінал"
                4 -> "Чвертьфінал"
                else -> "Раунд ${state.currentRound + 1}"
            }

            item {
                Text(
                    "$roundTitle · раунд ${state.currentRound + 1} із $totalRounds",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Матч ${state.currentMatch + 1} із ${roundMatches.size} · обери переможця",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = (
                        state.decisions.size.toFloat() /
                            (state.participants.size - 1).coerceAtLeast(1)
                        ).coerceIn(0f, 1f),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                Text(
                    when (state.mode) {
                        TournamentMode.CLASSIC -> "Класичний режим"
                        TournamentMode.QUICK -> "Швидкий режим"
                        TournamentMode.CUSTOM -> "Кастомний режим · ${state.maxRounds} раундів"
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val a = currentMatch?.aId?.let(productMap::get)
            val b = currentMatch?.bId?.let(productMap::get)

            if (a != null && b != null) {
                item { TournamentChoiceCard(a, "A") { onChoose(a.id) } }
                item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("VS", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Black)
                    }
                }
                item { TournamentChoiceCard(b, "B") { onChoose(b.id) } }
            } else {
                item {
                    Text(
                        "Не вдалося знайти товари цього матчу. Перевір список товарів.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            item {
                OutlinedButton(
                    onClick = onUndo,
                    enabled = state.decisions.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Скасувати попередній вибір")
                }
            }
        }

        if (state != null) {
            item {
                Text(
                    "ТУРНІРНА СІТКА",
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            items(state.rounds.size) { roundIndex ->
                val round = state.rounds[roundIndex]
                val title = when (round.size) {
                    1 -> "Фінал"
                    2 -> "Півфінал"
                    4 -> "Чвертьфінал"
                    else -> "Раунд ${roundIndex + 1}"
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    round.forEachIndexed { matchIndex, match ->
                        val first = productMap[match.aId]?.name ?: "Видалений товар"
                        val second = match.bId?.let {
                            productMap[it]?.name ?: "Видалений товар"
                        } ?: "Вільний прохід"
                        val winner = match.winnerId?.let {
                            productMap[it]?.name ?: "Видалений товар"
                        }
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(Modifier.fillMaxWidth().padding(11.dp)) {
                                Text("${matchIndex + 1}. $first  ×  $second", fontSize = 13.sp)
                                Text(
                                    winner?.let { "Переможець: $it" } ?: "Очікує матчу",
                                    fontSize = 12.sp,
                                    color = if (winner != null)
                                        MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (winner != null)
                                        FontWeight.SemiBold
                                    else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun TournamentChoiceCard(product: Product, tag: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 155.dp), shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(19.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(Modifier.size(34.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                Text(tag, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            Text(product.name, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            if (product.price.isNotBlank()) Text("${product.price} грн", color = MaterialTheme.colorScheme.primary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (product.note.isNotBlank()) Text(product.note, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ThumbUp, null, tint = MaterialTheme.colorScheme.primary)
                Text("  Обрати переможцем", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit) {
    TextButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null); Text(" Назад") }
}

@Composable
private fun RankingPage(products: List<Product>, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        BackButton(onBack)
        Text("Твій рейтинг", fontSize = 29.sp, fontWeight = FontWeight.Black)
        Text("Результати турнірів, а не оцінка якості товару.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(products.sortedWith(compareByDescending<Product> { it.score }.thenBy { it.name }), key = { it.id }) { p ->
                Card { Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p.name, fontWeight = FontWeight.Bold)
                        Text("Перемог: ${p.wins} · Поразок: ${p.losses}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                    Text("${p.score}", color = MaterialTheme.colorScheme.primary, fontSize = 21.sp, fontWeight = FontWeight.Black)
                } }
            }
        }
    }
}

@Composable
private fun HistoryPage(history: List<MatchRecord>, onBack: () -> Unit, onUndo: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        BackButton(onBack)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Історія виборів", fontSize = 27.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
            TextButton(onClick = onUndo, enabled = history.isNotEmpty()) { Text("Скасувати останній") }
        }
        if (history.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Історія поки порожня.") }
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(history.asReversed(), key = { it.id }) { record ->
                Card { Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text("Переможець: ${record.winnerName}", fontWeight = FontWeight.SemiBold)
                    Text("Інший варіант: ${record.loserName}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(record.timestamp)),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                } }
            }
        }
    }
}

@Composable
private fun SettingsPage(theme: ThemeMode, onTheme: (ThemeMode) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        BackButton(onBack)
        Text("Налаштування", fontSize = 29.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(20.dp))
        Text("Тема оформлення", fontWeight = FontWeight.Bold)
        ThemeMode.values().forEach { mode ->
            Row(Modifier.fillMaxWidth().clickable { onTheme(mode) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = theme == mode, onClick = { onTheme(mode) })
                Spacer(Modifier.width(8.dp))
                Text(when (mode) { ThemeMode.SYSTEM -> "Як у системі"; ThemeMode.LIGHT -> "Світла"; ThemeMode.DARK -> "Темна" })
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Дані зберігаються локально на цьому пристрої.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
