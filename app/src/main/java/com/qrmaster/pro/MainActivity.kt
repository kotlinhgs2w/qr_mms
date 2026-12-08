package com.qrmaster.pro

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qrmaster.pro.database.QrDatabase
import com.qrmaster.pro.database.QrEntry
import com.qrmaster.pro.generator.QrGenerator
import com.qrmaster.pro.scanner.CameraScanner
import kotlinx.coroutines.launch

private val Night = Color(0xFF10141B)
private val Panel = Color(0xFF202936)
private val Mint = Color(0xFFB8E8D5)
private val Lavender = Color(0xFFD8CCF2)
private val Silver = Color(0xFFF0F1F4)
private val Muted = Color(0xFFB7C0CC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Mint, secondary = Lavender, background = Night, surface = Panel,
                onPrimary = Night, onBackground = Silver, onSurface = Silver
            )) { QrMasterApp() }
        }
    }
}

private enum class Page { HOME, CREATE, SCAN, HISTORY, FAVORITES, SETTINGS }

@Composable
private fun QrMasterApp() {
    val context = LocalContext.current
    val dao = remember { QrDatabase.get(context).dao() }
    val scope = rememberCoroutineScope()
    val settings = remember(context) { AppSettings(context) }
    val saveHistory by settings.saveHistory.collectAsStateWithLifecycle(true)
    val entries by dao.observeAll().collectAsStateWithLifecycle(emptyList())
    val favorites by dao.observeFavorites().collectAsStateWithLifecycle(emptyList())
    var page by remember { mutableStateOf(Page.HOME) }
    var selected by remember { mutableStateOf<String?>(null) }

    Surface(Modifier.fillMaxSize(), color = Night) {
        when {
            selected != null -> ResultPage(
                payload = selected!!,
                onBack = { selected = null },
                onFavorite = {
                    scope.launch {
                        dao.insert(QrEntry(payload = selected!!, kind = QrGenerator.classify(selected!!), scanned = true, favorite = true))
                    }
                    Toast.makeText(context, "Добавлено в избранное", Toast.LENGTH_SHORT).show()
                }
            )
            page == Page.SCAN -> CameraScanner(
                onBack = { page = Page.HOME },
                onResult = { value ->
                    if (saveHistory) scope.launch { dao.insert(QrEntry(payload = value, kind = QrGenerator.classify(value), scanned = true)) }
                    selected = value
                    page = Page.HOME
                }
            )
            page == Page.CREATE -> CreatePage(
                onBack = { page = Page.HOME },
                onCreate = { value ->
                    if (saveHistory) scope.launch { dao.insert(QrEntry(payload = value, kind = QrGenerator.classify(value))) }
                    selected = value
                    page = Page.HOME
                }
            )
            page == Page.HISTORY || page == Page.FAVORITES -> EntriesPage(
                title = if (page == Page.HISTORY) "История" else "Избранное",
                entries = if (page == Page.HISTORY) entries else favorites,
                onBack = { page = Page.HOME },
                onOpen = { selected = it.payload },
                onFavorite = { item -> scope.launch { dao.setFavorite(item.id, !item.favorite) } },
                onDelete = { item -> scope.launch { dao.delete(item.id) } }
            )
            page == Page.SETTINGS -> SettingsPage(
                saveHistory = saveHistory,
                onSaveHistoryChange = { enabled -> scope.launch { settings.setSaveHistory(enabled) } },
                onBack = { page = Page.HOME },
                onClearHistory = { scope.launch { dao.clear() } }
            )
            else -> HomePage(
                entries = entries.take(4),
                onScan = { page = Page.SCAN },
                onCreate = { page = Page.CREATE },
                onHistory = { page = Page.HISTORY },
                onFavorites = { page = Page.FAVORITES },
                onSettings = { page = Page.SETTINGS },
                onOpen = { selected = it.payload }
            )
        }
    }
}

@Composable
private fun SettingsPage(
    saveHistory: Boolean,
    onSaveHistoryChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onClearHistory: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onClick = onBack) { Text("← Назад") }
        Text("Настройки", color = Silver, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("QR MASTER PRO • Liquid Glass", color = Mint)
        GlassCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Сохранять историю", color = Silver, fontWeight = FontWeight.SemiBold)
                    Text("Хранить отсканированные и созданные QR-коды на устройстве.", color = Muted, fontSize = 12.sp)
                }
                Switch(checked = saveHistory, onCheckedChange = onSaveHistoryChange)
            }
        }
        Text("Ссылки и внешние приложения открываются только после нажатия кнопки подтверждения.", color = Muted)
        OutlinedButton(onClick = onClearHistory, modifier = Modifier.fillMaxWidth()) { Text("Очистить историю") }
    }
}

@Composable
private fun ResultPage(payload: String, onBack: () -> Unit, onFavorite: () -> Unit) {
    val context = LocalContext.current
    val kind = remember(payload) { QrGenerator.classify(payload) }
    val wifiSsid = remember(payload) { wifiField(payload, "S") }
    val wifiPassword = remember(payload) { wifiField(payload, "P") }
    val actionLabel = when (kind) {
        "Website" -> "Перейти на сайт"
        "Phone" -> "Открыть набор номера"
        "Email" -> "Написать письмо"
        "SMS" -> "Открыть сообщения"
        "Location" -> "Открыть карту"
        else -> null
    }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Назад", color = Mint) }
        Text("QR-код распознан", color = Silver, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        GlassCard {
            Text(kind.uppercase(), color = Mint, fontSize = 12.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            if (kind == "Wi-Fi") {
                Text("Сеть: ${wifiSsid ?: "не указана"}", color = Silver, fontSize = 17.sp)
                Text("Пароль: ${wifiPassword ?: "не указан или сеть открытая"}", color = Silver)
                Text("Скопируйте пароль, чтобы подключиться в настройках Wi-Fi устройства.", color = Muted, fontSize = 12.sp)
            } else {
                Text(payload, color = Silver, fontSize = 15.sp)
            }
        }
        if (kind == "Website") {
            Text("Ссылка не откроется сама. Проверьте адрес и нажмите кнопку, если доверяете сайту.", color = Muted, fontSize = 13.sp)
        }
        if (actionLabel != null) {
            Button(
                onClick = {
                    val intent = when (kind) {
                        "Website" -> Intent(Intent.ACTION_VIEW, Uri.parse(payload))
                        "Phone" -> Intent(Intent.ACTION_DIAL, Uri.parse(payload))
                        "Email" -> Intent(Intent.ACTION_SENDTO, Uri.parse(payload))
                        "SMS" -> Intent(Intent.ACTION_SENDTO, Uri.parse(payload))
                        "Location" -> Intent(Intent.ACTION_VIEW, Uri.parse(payload))
                        else -> null
                    }
                    try {
                        if (intent != null) context.startActivity(intent)
                    } catch (_: Exception) {
                        Toast.makeText(context, "Не удалось открыть приложение для этого содержимого", Toast.LENGTH_LONG).show()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) { Text(actionLabel) }
        }
        OutlinedButton(
            onClick = {
                val valueToCopy = if (kind == "Wi-Fi") wifiPassword ?: payload else payload
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("QR", valueToCopy))
                Toast.makeText(context, "Скопировано", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text(if (kind == "Wi-Fi" && wifiPassword != null) "Скопировать пароль Wi-Fi" else "Скопировать содержимое") }
        OutlinedButton(onClick = onFavorite, modifier = Modifier.fillMaxWidth()) { Text("☆  В избранное") }
    }
}

private fun wifiField(payload: String, key: String): String? =
    Regex("(?:^|;)$key:([^;]*)").find(payload)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }

@Composable
private fun GlassCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(24.dp))
            .border(1.dp, Lavender.copy(alpha = .18f), RoundedCornerShape(24.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
private fun HomePage(
    entries: List<QrEntry>, onScan: () -> Unit, onCreate: () -> Unit,
    onHistory: () -> Unit, onFavorites: () -> Unit, onSettings: () -> Unit, onOpen: (QrEntry) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("QR MASTER", color = Silver, letterSpacing = 3.sp, fontSize = 12.sp)
                Text("PRO", color = Mint, fontSize = 29.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
            }
            TextButton(onClick = onSettings) { Text("⚙", color = Lavender) }
        }
        Text("Всё нужное.\nВ одном коде.", color = Silver, fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
        GlassCard {
            Button(onClick = onScan, modifier = Modifier.fillMaxWidth().height(60.dp)) { Text("▦  СКАНИРОВАТЬ QR") }
            OutlinedButton(onClick = onCreate, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("+  СОЗДАТЬ QR") }
        }
        Text("ПОСЛЕДНИЕ QR", color = Mint, letterSpacing = 2.sp, fontSize = 11.sp)
        if (entries.isEmpty()) Text("Здесь появятся последние сканирования и созданные коды.", color = Muted)
        entries.forEach { item ->
            GlassCard {
                Column(Modifier.fillMaxWidth().clickable { onOpen(item) }) {
                    Text(item.kind, color = Mint, fontWeight = FontWeight.Bold)
                    Text(item.payload, color = Silver, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onHistory) { Text("История") }
            TextButton(onClick = onFavorites) { Text("Избранное") }
            TextButton(onClick = onSettings) { Text("Настройки") }
        }
    }
}

@Composable
private fun CreatePage(onBack: () -> Unit, onCreate: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    var wifiPassword by remember { mutableStateOf("") }
    var openWifi by remember { mutableStateOf(false) }
    var type by remember { mutableStateOf("Text") }
    var error by remember { mutableStateOf<String?>(null) }
    val types = listOf("Text", "Website", "Wi-Fi", "Email", "Phone", "SMS")
    Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("← Назад") }
        Text("Создать QR", color = Silver, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        types.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { item -> FilterChip(selected = type == item, onClick = { type = item; error = null }, label = { Text(item) }) }
            }
        }
        if (type == "Wi-Fi") {
            OutlinedTextField(text, { text = it; error = null }, modifier = Modifier.fillMaxWidth(), label = { Text("Название сети (SSID)") }, singleLine = true)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Открытая сеть", color = Silver)
                    Text("Без пароля и шифрования", color = Muted, fontSize = 12.sp)
                }
                Switch(checked = openWifi, onCheckedChange = { openWifi = it })
            }
            if (!openWifi) OutlinedTextField(
                wifiPassword, { wifiPassword = it; error = null },
                modifier = Modifier.fillMaxWidth(), label = { Text("Пароль Wi-Fi") }, singleLine = true
            )
            Spacer(Modifier.weight(1f))
        } else {
            OutlinedTextField(
                text, { text = it; error = null },
                modifier = Modifier.fillMaxWidth().weight(1f),
                label = { Text(when (type) {
                    "Website" -> "Адрес сайта"
                    "Email" -> "Электронная почта"
                    "Phone" -> "Номер телефона"
                    "SMS" -> "Номер или текст SMS"
                    else -> "Текст для QR-кода"
                }) },
                minLines = 4
            )
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = {
            val value = text.trim()
            try {
                require(value.isNotEmpty()) { if (type == "Wi-Fi") "Укажите название Wi-Fi сети" else "Заполните поле" }
                val payload = when (type) {
                    "Website" -> if (value.startsWith("http://") || value.startsWith("https://")) value else "https://$value"
                    "Email" -> if (value.startsWith("mailto:")) value else "mailto:$value"
                    "Phone" -> if (value.startsWith("tel:")) value else "tel:$value"
                    "SMS" -> if (value.startsWith("sms:")) value else "sms:$value"
                    "Wi-Fi" -> {
                        if (!openWifi) require(wifiPassword.isNotBlank()) { "Введите пароль или включите режим открытой сети" }
                        val security = if (openWifi) "nopass" else "WPA"
                        "WIFI:T:$security;S:${escapeWifi(value)};P:${if (openWifi) "" else escapeWifi(wifiPassword)};;"
                    }
                    else -> value
                }
                onCreate(payload)
            } catch (e: Exception) { error = e.message ?: "Проверьте данные" }
        }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("СОЗДАТЬ QR") }
    }
}

private fun escapeWifi(value: String): String = value
    .replace("\\", "\\\\")
    .replace(";", "\\;")
    .replace(",", "\\,")
    .replace(":", "\\:")
@Composable
private fun EntriesPage(
    title: String, entries: List<QrEntry>, onBack: () -> Unit,
    onOpen: (QrEntry) -> Unit, onFavorite: (QrEntry) -> Unit, onDelete: (QrEntry) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = entries.filter { it.payload.contains(search, true) || it.kind.contains(search, true) }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        TextButton(onClick = onBack) { Text("← Назад") }
        Text(title, color = Silver, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), label = { Text("Поиск") }, singleLine = true)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
            items(filtered, key = { it.id }) { item ->
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable { onOpen(item) }) {
                            Text(item.kind, color = Mint, fontWeight = FontWeight.Bold)
                            Text(item.payload, color = Silver, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(item.createdAt)), color = Muted, fontSize = 11.sp)
                        }
                        Column {
                            TextButton(onClick = { onFavorite(item) }) { Text(if (item.favorite) "★" else "☆") }
                            TextButton(onClick = { onDelete(item) }) { Text("Удалить") }
                        }
                    }
                }
            }
        }
    }
}
