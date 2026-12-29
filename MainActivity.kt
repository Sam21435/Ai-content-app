package com.sami.aicontentstudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sami.aicontentstudio.data.ChatMessage
import com.sami.aicontentstudio.ui.ChatViewModel

private val Black = Color(0xFF101010)
private val Panel = Color(0xFF1C1C1C)
private val Gold = Color(0xFFD6AE55)
private val White = Color(0xFFF5F2EA)
private val Muted = Color(0xFFAAA49A)

class MainActivity : ComponentActivity() {
    private val vm: ChatViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Gold, background = Black, surface = Panel,
                    onPrimary = Black, onBackground = White, onSurface = White
                )
            ) {
                StudioApp(vm)
            }
        }
    }
}

@Composable
private fun StudioApp(vm: ChatViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf("chat") }
    var settings by remember { mutableStateOf(false) }
    var language by remember { mutableStateOf("am") }

    Surface(Modifier.fillMaxSize(), color = Black) {
        Column {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("SAMI AI", color = Gold, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("CONTENT STUDIO", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
                }
                TextButton(onClick = { language = if (language == "am") "en" else "am" }) {
                    Text(if (language == "am") "አማ / EN" else "EN / አማ", color = Gold)
                }
                IconButton(onClick = { settings = true }) {
                    Icon(Icons.Default.Settings, "Settings", tint = Gold)
                }
            }

            if (settings) {
                SettingsScreen(
                    hasKey = state.hasApiKey,
                    language = language,
                    onSave = { vm.saveApiKey(it) },
                    onDelete = { vm.deleteApiKey() },
                    onClearHistory = { vm.clearHistory() },
                    onBack = { settings = false }
                )
            } else {
                when (tab) {
                    "chat" -> ChatScreen(state, language, onSend = { vm.send(it, language) }, onDismissError = vm::clearError)
                    else -> ComingSoonScreen(tab, language)
                }
            }

            Spacer(Modifier.weight(1f))
            NavigationBar(containerColor = Panel, contentColor = White) {
                val entries = listOf(
                    Triple("chat", "Chat", Icons.Default.Chat),
                    Triple("script", "Script", Icons.Default.EditNote),
                    Triple("images", "Images", Icons.Default.Image),
                    Triple("video", "Video", Icons.Default.Movie)
                )
                entries.forEach { (id, label, icon) ->
                    NavigationBarItem(
                        selected = tab == id && !settings,
                        onClick = { tab = id; settings = false },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(if (language == "am") when(id) {
                            "chat" -> "ውይይት"; "script" -> "ስክሪፕት"; "images" -> "ምስሎች"; else -> "ቪዲዮ"
                        } else label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Gold, selectedTextColor = Gold,
                            indicatorColor = Color(0xFF3A3020), unselectedIconColor = Muted,
                            unselectedTextColor = Muted
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatScreen(
    state: com.sami.aicontentstudio.ui.ChatUiState,
    language: String,
    onSend: (String) -> Unit,
    onDismissError: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Text(
            if (language == "am") "እንዴት ልርዳዎት?" else "How can I help you?",
            color = White, fontSize = 23.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
        )

        if (!state.hasApiKey) {
            Text(
                if (language == "am") "በመጀመሪያ Settings ውስጥ Gemini API Key ያስገቡ።" else "Add your Gemini API key in Settings to start chatting.",
                color = Gold, modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        state.error?.let {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF492626))) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(it, Modifier.weight(1f), color = White, fontSize = 13.sp)
                    TextButton(onClick = onDismissError) { Text("OK", color = Gold) }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            reverseLayout = false,
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.messages) { message -> MessageBubble(message) }
            if (state.isLoading && state.streamingText.isNotEmpty()) {
                item { MessageBubble(ChatMessage("assistant", state.streamingText)) }
            } else if (state.isLoading) {
                item { Text(if (language == "am") "AI እየመለሰ ነው..." else "AI is thinking...", color = Gold) }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(vertical = 10.dp)
                .background(Panel, RoundedCornerShape(24.dp)).padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                textStyle = androidx.compose.ui.text.TextStyle(color = White, fontSize = 15.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Gold),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    onSend(input); input = ""
                }),
                decorationBox = { inner ->
                    if (input.isEmpty()) Text(
                        if (language == "am") "መልዕክት ይጻፉ..." else "Write a message...",
                        color = Muted
                    )
                    inner()
                }
            )
            IconButton(
                onClick = { onSend(input); input = "" },
                enabled = input.isNotBlank() && !state.isLoading
            ) {
                Icon(Icons.Default.Send, "Send", tint = Gold)
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val isUser = message.role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
        Card(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = if (isUser) Color(0xFF3A3020) else Panel)
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(if (isUser) "YOU" else "SAMI AI", color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(message.text, color = White, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    hasKey: Boolean,
    language: String,
    onSave: (String) -> Unit,
    onDelete: () -> Unit,
    onClearHistory: () -> Unit,
    onBack: () -> Unit
) {
    var key by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = Gold) }
            Text(if (language == "am") "ቅንብሮች" else "Settings", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(20.dp))
        Text("GOOGLE GEMINI API KEY", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = key,
            onValueChange = { key = it; saved = false },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Paste API key") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Gold, focusedLabelColor = Gold,
                unfocusedBorderColor = Muted, focusedTextColor = White, unfocusedTextColor = White
            )
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { onSave(key); key = ""; saved = true },
            enabled = key.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Black)
        ) { Text(if (language == "am") "ቁልፉን አስቀምጥ" else "Save API Key") }
        if (saved) Text(if (language == "am") "ተቀምጧል።" else "API key saved securely on this device.", color = Gold)
        Text(
            if (hasKey) "Status: API key saved" else "Status: No API key saved",
            color = if (hasKey) Gold else Muted,
            modifier = Modifier.padding(top = 8.dp)
        )
        TextButton(onClick = onDelete) { Text(if (language == "am") "API Key አጥፋ" else "Delete API Key", color = Color(0xFFFF8A80)) }
        HorizontalDivider(color = Color.DarkGray, modifier = Modifier.padding(vertical = 18.dp))
        Text(if (language == "am") "የውይይት ታሪክ" else "Chat history", color = White, fontWeight = FontWeight.Bold)
        TextButton(onClick = onClearHistory) {
            Text(if (language == "am") "ሁሉንም የውይይት ታሪክ አጥፋ" else "Clear all chat history", color = Color(0xFFFF8A80))
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Privacy note: Your chat history stays in the app's local SQLite database. Requests are sent to Google Gemini when you chat. A key stored in Android Keystore is protected at rest, but a key used by a client app is not perfectly secret.",
            color = Muted, fontSize = 12.sp
        )
    }
}

@Composable
private fun ComingSoonScreen(tab: String, language: String) {
    val label = when (tab) {
        "script" -> if (language == "am") "ስክሪፕት መጻፊያ" else "Script Writer"
        "images" -> if (language == "am") "ምስል ማመንጫ" else "Image Generator"
        else -> if (language == "am") "ቪዲዮ ፈጣሪ" else "Video Creator"
    }
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = Gold, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            if (language == "am") "ይህ ክፍል በሚቀጥለው የግንባታ ደረጃ ይጨመራል።" else "This module will be added in the next development step.",
            color = Muted
        )
    }
}
