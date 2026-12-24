package com.ascension.ai.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ascension.ai.data.*
import kotlinx.coroutines.launch

private val Ink = Color(0xFF10121B)
private val Panel = Color(0xFF1A1E2B)
private val Cyan = Color(0xFF55D6E8)
private val Violet = Color(0xFF9A83FF)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AscensionApp() {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Cyan,
            secondary = Violet,
            background = Ink,
            surface = Panel,
            onPrimary = Ink,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) { AscensionAppContent() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AscensionAppContent() {
    val context = LocalContext.current
    val settingsStore = remember { ApiSettingsStore(context) }
    val conversationStore = remember { ConversationStore(context) }
    val client = remember { OpenAiCompatibleClient() }
    val scope = rememberCoroutineScope()
    var config by remember { mutableStateOf(settingsStore.load()) }
    var sessions by remember { mutableStateOf(conversationStore.load()) }
    var selectedId by remember { mutableStateOf(sessions.firstOrNull()?.id) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var settingsOpen by remember { mutableStateOf(false) }
    var drawerOpen by remember { mutableStateOf(false) }
    val drawerState = rememberDrawerState(if (drawerOpen) DrawerValue.Open else DrawerValue.Closed)
    val selected = sessions.firstOrNull { it.id == selectedId }

    LaunchedEffect(sessions) { conversationStore.save(sessions) }
    LaunchedEffect(drawerOpen) { if (drawerOpen) drawerState.open() else drawerState.close() }

    fun newConversation() {
        val session = ChatSession()
        sessions = listOf(session) + sessions
        selectedId = session.id
        input = ""
        error = null
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = Panel, modifier = Modifier.width(310.dp)) {
                Spacer(Modifier.height(22.dp))
                Text("ASCENSION AI", color = Cyan, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.padding(horizontal = 20.dp))
                Text("SUPREME INTELLIGENCE", color = Color.LightGray, fontSize = 10.sp, modifier = Modifier.padding(start = 20.dp, bottom = 18.dp))
                NavigationDrawerItem(
                    label = { Text("Nova conversa") }, selected = false,
                    icon = { Icon(Icons.Default.Add, null) }, onClick = { newConversation(); drawerOpen = false }
                )
                HorizontalDivider(color = Color.DarkGray, modifier = Modifier.padding(vertical = 8.dp))
                Text("HISTÓRICO", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                sessions.forEach { session ->
                    NavigationDrawerItem(
                        label = { Text(session.title, maxLines = 1) },
                        selected = session.id == selectedId,
                        onClick = { selectedId = session.id; drawerOpen = false },
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text("Provedor: ${config.model}", color = Color.LightGray, fontSize = 11.sp, modifier = Modifier.padding(18.dp))
            }
        }
    ) {
        Scaffold(
            containerColor = Ink,
            topBar = {
                TopAppBar(
                    title = { Column { Text("Ascension AI", fontWeight = FontWeight.SemiBold); Text("SUPREME INTELLIGENCE", fontSize = 9.sp, color = Cyan, letterSpacing = 1.5.sp) } },
                    navigationIcon = { IconButton(onClick = { drawerOpen = true }) { Icon(Icons.Default.Menu, "Menu") } },
                    actions = {
                        IconButton(onClick = { settingsOpen = true }) { Icon(Icons.Default.Settings, "Configurações") }
                        IconButton(onClick = { newConversation() }) { Icon(Icons.Default.Add, "Nova conversa") }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Ink, titleContentColor = Color.White, navigationIconContentColor = Color.White, actionIconContentColor = Color.White)
                )
            },
            bottomBar = {
                Column(Modifier.background(Ink).navigationBarsPadding()) {
                    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                        OutlinedTextField(
                            value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f),
                            placeholder = { Text("Pergunte qualquer coisa...") }, maxLines = 5,
                            shape = RoundedCornerShape(24.dp), colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                                focusedBorderColor = Cyan, unfocusedBorderColor = Color.DarkGray,
                                focusedContainerColor = Panel, unfocusedContainerColor = Panel,
                                focusedPlaceholderColor = Color.Gray, unfocusedPlaceholderColor = Color.Gray
                            )
                        )
                        Spacer(Modifier.width(8.dp))
                        FilledIconButton(
                            onClick = {
                                val prompt = input.trim()
                                if (prompt.isNotEmpty() && !busy) {
                                    if (selected == null) newConversation()
                                    val targetId = selectedId ?: sessions.first().id
                                    val current = sessions.first { it.id == targetId }
                                    val updated = current.copy(
                                        title = if (current.messages.isEmpty()) prompt.take(36) else current.title,
                                        messages = current.messages + ChatMessage("user", prompt),
                                        updatedAt = System.currentTimeMillis()
                                    )
                                    sessions = listOf(updated) + sessions.filterNot { it.id == targetId }
                                    input = ""
                                    busy = true
                                    error = null
                                    scope.launch {
                                        try {
                                            val answer = client.reply(config, updated.messages)
                                            val latest = sessions.firstOrNull { it.id == targetId } ?: updated
                                            val finished = latest.copy(messages = latest.messages + ChatMessage("assistant", answer), updatedAt = System.currentTimeMillis())
                                            sessions = listOf(finished) + sessions.filterNot { it.id == targetId }
                                        } catch (e: Exception) {
                                            error = e.message ?: "Falha desconhecida ao consultar o provedor."
                                        } finally { busy = false }
                                    }
                                }
                            }, enabled = input.isNotBlank() && !busy,
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Cyan, contentColor = Ink),
                            modifier = Modifier.size(52.dp)
                        ) { Icon(Icons.Default.Send, "Enviar") }
                    }
                    Text("A IA pode cometer erros. Verifique informações importantes.", color = Color.Gray, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp))
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (selected == null || selected.messages.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
                            Box(Modifier.size(72.dp).background(Panel, CircleShape), contentAlignment = Alignment.Center) {
                                Text("A", color = Cyan, fontSize = 38.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(18.dp))
                            Text("Como posso ajudar?", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            Text("Converse, programe, pesquise e desenvolva ideias com o Ascension AI.", color = Color.LightGray, fontSize = 13.sp)
                            Spacer(Modifier.height(18.dp))
                            Text("Configure um provedor de IA nas configurações para começar.", color = Cyan, fontSize = 12.sp)
                        }
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), contentPadding = PaddingValues(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(selected.messages) { message ->
                            val isUser = message.role == "user"
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
                                Surface(color = if (isUser) Color(0xFF263B4A) else Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth(if (isUser) 0.88f else 0.96f)) {
                                    Column(Modifier.padding(14.dp)) {
                                        Text(if (isUser) "VOCÊ" else "ASCENSION AI", color = if (isUser) Cyan else Violet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(6.dp))
                                        Text(message.content, color = Color.White, fontSize = 15.sp)
                                    }
                                }
                            }
                        }
                        if (busy) item { Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(18.dp), color = Cyan, strokeWidth = 2.dp); Spacer(Modifier.width(10.dp)); Text("Pensando...", color = Color.LightGray) } }
                        item { Spacer(Modifier.height(4.dp)) }
                    }
                }
                error?.let { message ->
                    Surface(color = Color(0xFF4A252A), modifier = Modifier.fillMaxWidth().padding(12.dp), shape = RoundedCornerShape(12.dp)) {
                        Text(message, color = Color.White, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
                    }
                }
            }
        }
    }

    if (settingsOpen) SettingsDialog(config, onDismiss = { settingsOpen = false }, onSave = {
        config = it
        settingsStore.save(it)
        settingsOpen = false
    })
}

@Composable
private fun SettingsDialog(config: ApiConfig, onDismiss: () -> Unit, onSave: (ApiConfig) -> Unit) {
    var baseUrl by remember { mutableStateOf(config.baseUrl) }
    var model by remember { mutableStateOf(config.model) }
    var apiKey by remember { mutableStateOf(config.apiKey) }
    var systemPrompt by remember { mutableStateOf(config.systemPrompt) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configurar inteligência artificial") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Compatível com APIs no formato OpenAI Chat Completions.", fontSize = 12.sp, color = Color.Gray)
                OutlinedTextField(baseUrl, { baseUrl = it }, label = { Text("URL base HTTPS") }, singleLine = true)
                OutlinedTextField(model, { model = it }, label = { Text("Modelo") }, singleLine = true)
                OutlinedTextField(apiKey, { apiKey = it }, label = { Text("Chave de API") }, singleLine = true)
                OutlinedTextField(systemPrompt, { systemPrompt = it }, label = { Text("Instrução do assistente") }, minLines = 2, maxLines = 4)
                Text("A chave é criptografada localmente com Android Keystore. Em um dispositivo com root, nenhum segredo armazenado no cliente é totalmente protegido. Para produção, prefira um backend próprio.", fontSize = 10.sp, color = Color.Gray)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(ApiConfig(baseUrl, model, apiKey, systemPrompt)) }) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
