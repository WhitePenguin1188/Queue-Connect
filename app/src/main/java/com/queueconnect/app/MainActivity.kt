package com.queueconnect.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

private val ComponentActivity.dataStore by preferencesDataStore(name = "queueconnect_settings")
private val PixelPrimary = Color(0xFF4F5F90)

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    private var ttsReady by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        tts = TextToSpeech(this) { status -> ttsReady = status == TextToSpeech.SUCCESS }
        setContent { QueueConnectApp(
            load = { key, fallback -> dataStore.data.first()[stringPreferencesKey(key)] ?: fallback },
            save = { key, value -> dataStore.edit { it[stringPreferencesKey(key)] = value } },
            speak = { text, lang -> speakText(text, lang) }
        ) }
    }

    private fun speakText(text: String, lang: String) {
        val locale = when (lang) {
            "Hindi" -> Locale("hi", "IN")
            "Telugu" -> Locale("te", "IN")
            else -> Locale("en", "IN")
        }
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.getDefault())
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "queueconnect-preview")
    }

    override fun onDestroy() { tts?.stop(); tts?.shutdown(); super.onDestroy() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueConnectApp(
    load: suspend (String, String) -> String,
    save: suspend (String, String) -> Unit,
    speak: (String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) }
    var customer by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("Hindi") }
    var smsHindi by remember { mutableStateOf("नमस्ते {name}, आपकी बारी अगली है। कृपया तैयार रहें।") }
    var smsTelugu by remember { mutableStateOf("నమస్కారం {name}, మీ వంతు తదుపరి. దయచేసి సిద్ధంగా ఉండండి.") }
    var smsEnglish by remember { mutableStateOf("Hello {name}, you are next in line. Please be ready.") }
    var waHindi by remember { mutableStateOf("नमस्ते {name}! आपकी बारी अगली है। कृपया रिसेप्शन के पास आएं।") }
    var waTelugu by remember { mutableStateOf("నమస్కారం {name}! మీ వంతు తదుపరి. దయచేసి రిసెప్షన్ వద్దకు రండి.") }
    var waEnglish by remember { mutableStateOf("Hello {name}! You are next in line. Please come to reception.") }
    var hindi by remember { mutableStateOf("नमस्ते! आपकी बारी अगली है। कृपया काउंटर पर आएं।") }
    var telugu by remember { mutableStateOf("నమస్కారం! మీ వంతు తదుపరి. దయచేసి కౌంటర్ వద్దకు రండి.") }
    var english by remember { mutableStateOf("Hello! You are next in line. Please come to the reception counter.") }
    var business by remember { mutableStateOf("Reception") }
    var voiceText by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("Ready") }
    var queue by remember { mutableStateOf(listOf<String>()) }

    LaunchedEffect(Unit) {
        smsHindi = load("smsHindi", smsHindi); smsTelugu = load("smsTelugu", smsTelugu); smsEnglish = load("smsEnglish", smsEnglish)
        waHindi = load("waHindi", waHindi); waTelugu = load("waTelugu", waTelugu); waEnglish = load("waEnglish", waEnglish)
        hindi = load("hindi", hindi); telugu = load("telugu", telugu); english = load("english", english)
        business = load("business", business)
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) notice = "Microphone permission was not granted"
    }
    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) voiceText = spoken
    }
    fun startDictation() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO); return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(context)) { notice = "Speech recognition is unavailable on this device"; return }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, when(language) { "Hindi" -> "hi-IN"; "Telugu" -> "te-IN"; else -> "en-IN" })
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your message")
        }
        try { speechLauncher.launch(intent) } catch (_: Exception) { notice = "Could not start speech recognition" }
    }
    fun script(lang: String) = when(lang) { "Hindi" -> hindi; "Telugu" -> telugu; else -> english }
    fun render(template: String) = template.replace("{name}", customer.ifBlank { "Customer" })
    fun saveAll() { scope.launch { save("smsHindi", smsHindi); save("smsTelugu", smsTelugu); save("smsEnglish", smsEnglish)
        save("waHindi", waHindi); save("waTelugu", waTelugu); save("waEnglish", waEnglish); save("hindi", hindi); save("telugu", telugu); save("english", english); save("business", business); notice = "Settings saved on this device" } }

    val isDarkTheme = androidx.compose.foundation.isSystemInDarkTheme()
    val pixelColors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isDarkTheme -> dynamicDarkColorScheme(context)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> dynamicLightColorScheme(context)
        isDarkTheme -> darkColorScheme(
            primary = Color(0xFFB8C5FA),
            onPrimary = Color(0xFF1F2E5E),
            primaryContainer = Color(0xFF374672),
            onPrimaryContainer = Color(0xFFDCE1FF),
            secondary = Color(0xFFC2C4DC),
            surface = Color(0xFF121319),
            surfaceVariant = Color(0xFF45464F),
            onSurface = Color(0xFFE3E2EA),
            onSurfaceVariant = Color(0xFFC5C5D0)
        )
        else -> lightColorScheme(
            primary = PixelPrimary,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFDDE2FF),
            onPrimaryContainer = Color(0xFF101B3C),
            secondary = Color(0xFF5B5D72),
            background = Color(0xFFF8F7FC),
            surface = Color(0xFFF8F7FC),
            surfaceVariant = Color(0xFFE4E1EC),
            onSurface = Color(0xFF1B1B21),
            onSurfaceVariant = Color(0xFF45464F)
        )
    }

    MaterialTheme(colorScheme = pixelColors) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("QueueConnect", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Text(business, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    actions = {
                        IconButton(onClick = { tab = 3 }) {
                            Icon(Icons.Default.SupportAgent, contentDescription = "Reception settings", tint = MaterialTheme.colorScheme.primary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
                    listOf("Home", "Messages", "Calls", "Settings").forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(when(index) { 0 -> Icons.Default.Home; 1 -> Icons.Default.Message; 2 -> Icons.Default.Call; else -> Icons.Default.Settings }, contentDescription = label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                when(tab) {
                    0 -> {
                        Text("Reception dashboard", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        Text("Send a turn notification or prepare a call.", color = Color.Gray)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatCard("Queue", queue.size.toString(), Modifier.weight(1f))
                            StatCard("Languages", "3", Modifier.weight(1f))
                        }
                        Card(
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Customer details", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            TextField(customer, { customer = it }, label = { Text("Customer name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            TextField(phone, { phone = it }, label = { Text("Phone number with country code") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Text("Preferred language", fontWeight = FontWeight.Medium)
                            LanguagePicker(language) { language = it }
                            Text("Message preview", fontWeight = FontWeight.Bold)
                            Text(render(if(language == "Hindi") smsHindi else if(language == "Telugu") smsTelugu else smsEnglish), color = MaterialTheme.colorScheme.onSurface)
                            Button(onClick = {
                                if(phone.isBlank()) { notice = "Enter a phone number first" } else {
                                    val body = render(if(language == "Hindi") smsHindi else if(language == "Telugu") smsTelugu else smsEnglish)
                                    val uri = Uri.parse("smsto:${Uri.encode(phone)}")
                                    context.startActivity(Intent(Intent.ACTION_SENDTO, uri).putExtra("sms_body", body))
                                    notice = "SMS composer opened — review and tap Send"
                                }
                            }, modifier = Modifier.fillMaxWidth(), enabled = phone.isNotBlank()) { Icon(Icons.Default.Sms, null); Spacer(Modifier.width(8.dp)); Text("Open SMS composer") }
                            FilledTonalButton(onClick = {
                                if(phone.isBlank()) { notice = "Enter a phone number first" } else {
                                    val body = render(if(language == "Hindi") waHindi else if(language == "Telugu") waTelugu else waEnglish)
                                    val digits = phone.filter { it.isDigit() }
                                    val url = "https://wa.me/$digits?text=${Uri.encode(body)}"
                                    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) ; notice = "WhatsApp opened — review and tap Send" } catch (_: Exception) { notice = "WhatsApp could not be opened" }
                                }
                            }, modifier = Modifier.fillMaxWidth(), enabled = phone.isNotBlank()) { Icon(Icons.Default.Chat, null); Spacer(Modifier.width(8.dp)); Text("Open WhatsApp") }
                        } }
                        Card(
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Queue list", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            FilledTonalButton(onClick = { if(customer.isNotBlank()) { queue = queue + customer; notice = "$customer added to queue"; customer = "" } else notice = "Enter a customer name" }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.PersonAdd, null); Spacer(Modifier.width(8.dp)); Text("Add customer to queue") }
                            if(queue.isEmpty()) Text("No customers waiting", color = Color.Gray) else queue.forEachIndexed { i, name -> ListItem(headlineContent = { Text("${i+1}. $name") }, trailingContent = { TextButton(onClick = { queue = queue - name }) { Text("Done") } }) }
                        } }
                    }
                    1 -> {
                        Text("Message templates", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        Text("Edit separate SMS and WhatsApp messages for all three languages. Use {name} to insert the customer's name. Changes are saved locally.", color = Color.Gray)
                        Text("SMS", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        TemplateEditor("Hindi SMS", smsHindi, { smsHindi = it }, ::startDictation)
                        TemplateEditor("Telugu SMS", smsTelugu, { smsTelugu = it }, ::startDictation)
                        TemplateEditor("English SMS", smsEnglish, { smsEnglish = it }, ::startDictation)
                        Text("WhatsApp", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        TemplateEditor("Hindi WhatsApp", waHindi, { waHindi = it }, ::startDictation)
                        TemplateEditor("Telugu WhatsApp", waTelugu, { waTelugu = it }, ::startDictation)
                        TemplateEditor("English WhatsApp", waEnglish, { waEnglish = it }, ::startDictation)
                        Button(onClick = ::saveAll, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Save, null); Spacer(Modifier.width(8.dp)); Text("Save templates") }
                    }
                    2 -> {
                        Text("Voice call scripts", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        Text("Preview speech in the selected language. This is an on-device announcement, not audio injected into a phone call.", color = Color.Gray)
                        ScriptEditor("Option 1 · Hindi", hindi, { hindi = it }, ::startDictation) { speak(hindi, "Hindi") }
                        ScriptEditor("Option 2 · Telugu", telugu, { telugu = it }, ::startDictation) { speak(telugu, "Telugu") }
                        ScriptEditor("Option 3 · English", english, { english = it }, ::startDictation) { speak(english, "English") }
                        Button(onClick = ::saveAll, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Save, null); Spacer(Modifier.width(8.dp)); Text("Save call scripts") }
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F0FE))) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Start customer call", fontWeight = FontWeight.Bold)
                            Text("The phone dialer opens with the number. The receptionist must place the call and speak; keypad-based IVR requires a telephony provider.", fontSize = 13.sp)
                            Button(onClick = { if(phone.isBlank()) notice = "Enter a phone number on Home first" else { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}"))); notice = "Dialer opened" } }, enabled = phone.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Call, null); Spacer(Modifier.width(8.dp)); Text("Open phone dialer") }
                        } }
                    }
                    else -> {
                        Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        TextField(business, { business = it }, label = { Text("Reception / business name") }, modifier = Modifier.fillMaxWidth())
                        Text("Voice input language follows the language selected on Home.", color = Color.Gray)
                        Button(onClick = ::saveAll, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Save, null); Spacer(Modifier.width(8.dp)); Text("Save settings") }
                        Text("Data storage: local app preferences. No cloud account is used.", color = Color.Gray)
                        Text("Privacy: microphone is requested only when you tap the microphone button. Android speech recognition may use the device's configured recognition service.", fontSize = 12.sp, color = Color.Gray)
                    }
                }
                if(notice != "Ready") AssistChip(onClick = { notice = "Ready" }, label = { Text(notice) }, leadingIcon = { Icon(Icons.Default.Info, null) })
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) { Card(
    modifier = modifier,
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
) {
    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
} }

@Composable private fun LanguagePicker(value: String, onChange: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { listOf("Hindi", "Telugu", "English").forEach { lang -> FilterChip(selected = value == lang, onClick = { onChange(lang) }, label = { Text(lang) }) } }
}

@Composable private fun TemplateEditor(title: String, value: String, onChange: (String) -> Unit, dictation: () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Text(title, fontWeight = FontWeight.Bold); TextField(value, onChange, modifier = Modifier.fillMaxWidth(), minLines = 3); FilledTonalButton(onClick = dictation) { Icon(Icons.Default.Mic, null); Spacer(Modifier.width(6.dp)); Text("Dictate") } } }
}

@Composable private fun ScriptEditor(title: String, value: String, onChange: (String) -> Unit, dictation: () -> Unit, preview: () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Text(title, fontWeight = FontWeight.Bold); TextField(value, onChange, modifier = Modifier.fillMaxWidth(), minLines = 3); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { FilledTonalButton(onClick = dictation) { Icon(Icons.Default.Mic, null); Text("Dictate") }; Button(onClick = preview) { Icon(Icons.Default.VolumeUp, null); Text("Preview voice") } } } }
}
