package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.model.ChatMessage
import com.example.data.model.Curriculum
import com.example.data.model.LanguageOption
import com.example.data.model.SUPPORTED_ASSISTANT_LANGUAGES
import com.example.data.model.SUPPORTED_VOICE_TYPES
import com.example.data.model.StudyMode
import com.example.data.model.Subject
import com.example.ui.components.PdfAttachBottomSheet
import com.example.ui.components.PhotoAttachBottomSheet
import com.example.ui.components.RichTutorResponse
import com.example.ui.components.VoiceDictationBottomSheet
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.ErrorRed
import com.example.util.PdfScannerUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TutorScreen(
    messages: List<ChatMessage>,
    currentMode: StudyMode,
    subjects: List<Subject>,
    selectedSubject: Subject?,
    curriculum: Curriculum = Curriculum.NEPAL_SEE,
    isGenerating: Boolean,
    isSpeaking: Boolean,
    selectedLanguage: String = "English",
    selectedVoiceType: String = "Natural Warm",
    voicePitch: Float = 1.0f,
    voiceSpeed: Float = 1.0f,
    onModeSelected: (StudyMode) -> Unit,
    onSubjectSelected: (Subject?) -> Unit,
    onLanguageSelected: (String) -> Unit = {},
    onVoiceSettingsChanged: (voiceType: String, pitch: Float, speed: Float) -> Unit = { _, _, _ -> },
    onPreviewVoice: () -> Unit = {},
    onClearChat: () -> Unit = {},
    onSendMessage: (text: String, imageUri: String?) -> Unit,
    onRetryLastMessage: () -> Unit = {},
    onToggleSpeech: (String) -> Unit,
    onToggleRaw: (String) -> Unit = {},
    onSimplifyClick: (String) -> Unit = {},
    onQuizClick: (String) -> Unit = {},
    onSaveToNotes: (ChatMessage) -> Unit = {},
    onToast: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var textInput by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var attachmentLabel by remember { mutableStateOf<String?>(null) }
    var isListeningVoice by remember { mutableStateOf(false) }

    var showLanguageSheet by remember { mutableStateOf(false) }
    var showVoiceSheet by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showPhotoAttachSheet by remember { mutableStateOf(false) }
    var showPdfAttachSheet by remember { mutableStateOf(false) }
    var showVoiceDictationSheet by remember { mutableStateOf(false) }

    // Collapsible settings state: open on new chat, auto-collapse on first submitted question,
    // manually toggleable via "Chat Settings", and never jittering while typing or streaming.
    val hasSubmittedQuestion = remember(messages) { messages.any { it.isUser } }
    var settingsExpanded by remember { mutableStateOf(!hasSubmittedQuestion) }
    LaunchedEffect(hasSubmittedQuestion) {
        settingsExpanded = !hasSubmittedQuestion
    }

    val listState = rememberLazyListState()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val currentLangOption = SUPPORTED_ASSISTANT_LANGUAGES.find {
        it.displayName.equals(selectedLanguage, ignoreCase = true)
    } ?: LanguageOption("en", "English", "English", "🇺🇸", "en-US")

    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isListeningVoice = false
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = matches?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                textInput = if (textInput.isBlank()) spokenText else "$textInput $spokenText"
                onToast("Voice transcribed! 🎙️")
            }
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchVoiceRecognizer(context, currentLangOption, speechRecognizerLauncher, onListening = { isListeningVoice = true }, onToast = onToast)
        } else {
            onToast("Microphone permission required for voice typing")
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val cacheUri = PdfScannerUtil.saveBitmapToCache(context, bitmap, "camera_snap")
            selectedImageUri = cacheUri
            attachmentLabel = "Textbook Photo Captured (Camera) 📷"
            onToast("Photo captured with camera! 📷")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            cameraLauncher.launch(null)
        } else {
            onToast("Camera permission required to capture textbook photo")
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            attachmentLabel = "Homework / Diagram Photo 📷"
            onToast("Image attached! 📷")
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val result = PdfScannerUtil.processPdfUri(context, uri)
            selectedImageUri = result.cacheFileUri
            attachmentLabel = "PDF Document: ${result.fileName} (${result.pageCount} Pages) 📄"
            if (textInput.isBlank()) {
                textInput = "Please analyze this scanned PDF document (${result.fileName}) and explain the key formulas and concepts."
            }
            onToast("Scanned PDF attached (${result.pageCount} pages) 📄")
        }
    }

    BackHandler(enabled = textInput.isNotEmpty() || selectedImageUri != null) {
        textInput = ""
        selectedImageUri = null
        attachmentLabel = null
        focusManager.clearFocus()
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .testTag("tutor_screen")
    ) {
        // Compact Persistent Header: "Chat Settings" toggle + New Chat
        Surface(
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (settingsExpanded) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            .clickable { settingsExpanded = !settingsExpanded }
                            .testTag("chat_settings_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Chat Settings",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Chat Settings",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!settingsExpanded) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "• ${currentLangOption.flagEmoji} ${currentMode.title}${selectedSubject?.let { " • ${it.name}" } ?: ""}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (settingsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (settingsExpanded) "Collapse Chat Settings" else "Expand Chat Settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    TextButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "New Chat",
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Chat", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Collapsible Settings Panel (Language, Voice, Learning Mode, Subject Filters)
                AnimatedVisibility(visible = settingsExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .testTag("tutor_settings_panel")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clickable { showLanguageSheet = true }
                                    .testTag("assistant_language_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = currentLangOption.flagEmoji, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = currentLangOption.displayName,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.Language,
                                        contentDescription = "Change Language",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clickable { showVoiceSheet = true }
                                    .testTag("assistant_voice_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RecordVoiceOver,
                                        contentDescription = "Voice Settings",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "$selectedVoiceType • ${"%.1f".format(voiceSpeed)}x",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Study Mode Selector Chips
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(StudyMode.entries) { mode ->
                                val isSelected = mode == currentMode
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onModeSelected(mode) },
                                    label = {
                                        Text(
                                            text = "${mode.icon} ${mode.title}",
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("mode_chip_${mode.name.lowercase()}")
                                )
                            }
                        }

                        // Subject Filter Chips
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedSubject == null,
                                    onClick = { onSubjectSelected(null) },
                                    label = { Text("All Subjects", fontSize = 11.sp) }
                                )
                            }
                            items(subjects) { sub ->
                                val isSelected = sub.id == selectedSubject?.id
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onSubjectSelected(sub) },
                                    label = { Text(sub.name, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Voice Listening Indicator Banner
        AnimatedVisibility(visible = isListeningVoice) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Voice Listening",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Listening... Speak in ${currentLangOption.displayName} to voice-type",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Chat Conversation List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!hasSubmittedQuestion) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Zynthorax Tutor",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "How can I help you learn today?",
                            fontFamily = EditorialSerifFamily,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${curriculum.displayName}${selectedSubject?.let { " • ${it.name}" } ?: ""} • ${currentMode.title}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatMessageItem(
                    message = msg,
                    isSpeaking = isSpeaking,
                    onSpeakClick = { onToggleSpeech(msg.text) },
                    onToggleRaw = { onToggleRaw(msg.id) },
                    onSimplifyClick = { onSimplifyClick(msg.text) },
                    onQuizClick = { onQuizClick(msg.text) },
                    onSaveToNotes = { onSaveToNotes(msg) },
                    onRetryClick = onRetryLastMessage,
                    onToast = onToast
                )
            }

            if (isGenerating && messages.lastOrNull()?.text.isNullOrBlank()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Zynthorax AI Tutor is formulating an explanation in ${currentLangOption.displayName}...",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Quick Curriculum-Aware Suggestion Prompts (visible prior to first submitted question)
        AnimatedVisibility(visible = !hasSubmittedQuestion) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val suggestions = if (curriculum == Curriculum.NEPAL_SEE) {
                    when (selectedLanguage.lowercase()) {
                        "nepali" -> listOf(
                            "सेट र भेन चित्र (Venn Diagram) को प्रश्न कसरी हल गर्ने?",
                            "न्युटनको गुरुत्वाकर्षण नियम सरल भाषामा बुझाउनुहोस्",
                            "नेपाली व्याकरणमा पदवर्ग पहिचान गर्ने सजिलो तरिका",
                            "QBASIC र C Programming को मुख्य फरक र अभ्यास प्रश्न"
                        )
                        "hindi" -> listOf(
                            "द्विघात समीकरण का हल चरण-दर-चरण",
                            "न्यूटन का गुरुत्वाकर्षण नियम समझाइए",
                            "अम्ल, क्षार और लवण की मुख्य अभिक्रियाएँ",
                            "SEE बोर्ड परीक्षा के लिए महत्वपूर्ण सूत्र"
                        )
                        else -> listOf(
                            "Solve a 3-set Venn diagram survey problem step-by-step",
                            "Explain Newton's Law of Gravitation simply",
                            "Compound interest vs depreciation formulas for SEE",
                            "Give me 2 SEE Group C practice questions"
                        )
                    }
                } else {
                    when (selectedLanguage.lowercase()) {
                        "spanish" -> listOf(
                            "Explicar la regla de la cadena paso a paso",
                            "Segunda Ley de Newton con analogías simples",
                            "Tendencias en la tabla periódica",
                            "Puntos clave para el examen"
                        )
                        "french" -> listOf(
                            "Dérivation pas à pas",
                            "Deuxième loi de Newton expliquée simplement",
                            "Tableau périodique et électronégativité",
                            "Méthodologie d'examen"
                        )
                        else -> listOf(
                            "Solve derivative step-by-step",
                            "Explain Newton's 2nd Law simply",
                            "Periodic table electronegativity trend",
                            "Give me revision practice questions"
                        )
                    }
                }
                items(suggestions) { prompt ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                            .clickable {
                                textInput = prompt
                            }
                    ) {
                        Text(
                            text = prompt,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Floating Rounded Claude-Style Composer Card (accessible above IME & bottom nav)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Surface(
                tonalElevation = 1.dp,
                shadowElevation = 1.dp,
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                if (selectedImageUri != null) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .testTag("attached_image_preview_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = selectedImageUri,
                                contentDescription = "Attached Image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = attachmentLabel ?: "Document / Diagram Attached",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "AI will analyze this visual content in $selectedLanguage",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                )
                            }
                            IconButton(
                                onClick = {
                                    selectedImageUri = null
                                    attachmentLabel = null
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("remove_attached_image_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove attached document",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                TextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = {
                        Text(
                            text = if (selectedImageUri != null) "Ask about this page or problem..."
                            else "Ask Zynthorax anything in $selectedLanguage...",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (textInput.isNotEmpty()) {
                            IconButton(onClick = { textInput = "" }) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear input")
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if ((textInput.isNotBlank() || selectedImageUri != null) && !isGenerating) {
                            onSendMessage(textInput, selectedImageUri?.toString())
                            textInput = ""
                            selectedImageUri = null
                            attachmentLabel = null
                            focusManager.clearFocus()
                        }
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tutor_input_field"),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    maxLines = 4
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = { showPhotoAttachSheet = true },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("tutor_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Take photo with camera",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("tutor_attach_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = "Pick photo from gallery",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = { showPdfAttachSheet = true },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("tutor_import_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = "Import PDF document",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = { showVoiceDictationSheet = true },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isListeningVoice) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .testTag("tutor_mic_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice to Type",
                                tint = if (isListeningVoice) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = currentMode.title,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        val canSend = (textInput.isNotBlank() || selectedImageUri != null) && !isGenerating
                        IconButton(
                            onClick = {
                                if (canSend) {
                                    onSendMessage(textInput, selectedImageUri?.toString())
                                    textInput = ""
                                    selectedImageUri = null
                                    attachmentLabel = null
                                    focusManager.clearFocus()
                                }
                            },
                            enabled = canSend,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (canSend) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .testTag("tutor_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = "Send Message",
                                tint = if (canSend) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            }
        }
    }

    if (showLanguageSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showLanguageSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Assistant Response Language",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Zynthorax AI Tutor will answer, transcribe voice-to-type, and speak in this language.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                HorizontalDivider()

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .padding(vertical = 8.dp)
                ) {
                    items(SUPPORTED_ASSISTANT_LANGUAGES) { lang ->
                        val isSelected = lang.displayName.equals(selectedLanguage, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    onLanguageSelected(lang.displayName)
                                    showLanguageSheet = false
                                }
                                .testTag("lang_option_${lang.code}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = lang.flagEmoji, fontSize = 22.sp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lang.displayName,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = lang.nativeName,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Text(
                                        text = "Active",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.heightIn(min = 16.dp))
            }
        }
    }

    if (showVoiceSheet) {
        var tempVoiceType by remember { mutableStateOf(selectedVoiceType) }
        var tempPitch by remember { mutableFloatStateOf(voicePitch) }
        var tempSpeed by remember { mutableFloatStateOf(voiceSpeed) }

        val voiceSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showVoiceSheet = false },
            sheetState = voiceSheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Voice & Speech Settings",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Configure voice persona, pitch, and reading rate for audio explanations.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                HorizontalDivider()
                Spacer(modifier = Modifier.heightIn(min = 12.dp))

                Text(
                    text = "Voice Persona / Type",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.heightIn(min = 6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SUPPORTED_VOICE_TYPES.take(2).forEach { vType ->
                        val isSel = vType == tempVoiceType
                        FilterChip(
                            selected = isSel,
                            onClick = { tempVoiceType = vType },
                            label = { Text(vType, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SUPPORTED_VOICE_TYPES.drop(2).forEach { vType ->
                        val isSel = vType == tempVoiceType
                        FilterChip(
                            selected = isSel,
                            onClick = { tempVoiceType = vType },
                            label = { Text(vType, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.heightIn(min = 12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Speaking Speed", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(text = "${"%.2f".format(tempSpeed)}x", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = tempSpeed,
                    onValueChange = { tempSpeed = it },
                    valueRange = 0.75f..1.5f,
                    steps = 5,
                    modifier = Modifier.fillMaxWidth().testTag("voice_speed_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Voice Pitch / Tone", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(text = "${"%.2f".format(tempPitch)}x", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = tempPitch,
                    onValueChange = { tempPitch = it },
                    valueRange = 0.8f..1.3f,
                    steps = 4,
                    modifier = Modifier.fillMaxWidth().testTag("voice_pitch_slider")
                )

                Spacer(modifier = Modifier.heightIn(min = 10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onVoiceSettingsChanged(tempVoiceType, tempPitch, tempSpeed)
                            onPreviewVoice()
                        },
                        modifier = Modifier.weight(1f).testTag("preview_voice_button")
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Test Voice", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Test Voice", fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            onVoiceSettingsChanged(tempVoiceType, tempPitch, tempSpeed)
                            showVoiceSheet = false
                            onToast("Voice settings updated ✨")
                        },
                        modifier = Modifier.weight(1f).testTag("save_voice_button")
                    ) {
                        Text("Save Settings", fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.heightIn(min = 20.dp))
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Start New Chat?") },
            text = { Text("This clears the current conversation and restores your Chat Settings at the top.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearChat()
                        showClearDialog = false
                    }
                ) {
                    Text("New Chat")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showPhotoAttachSheet) {
        PhotoAttachBottomSheet(
            onDismiss = { showPhotoAttachSheet = false },
            onPhotoSelected = { uri, label ->
                selectedImageUri = uri
                attachmentLabel = label
                onToast("Study photo attached! 📷")
            },
            onTakePhotoClicked = {
                val hasPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) {
                    cameraLauncher.launch(null)
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onGalleryPickClicked = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        )
    }

    if (showPdfAttachSheet) {
        PdfAttachBottomSheet(
            onDismiss = { showPdfAttachSheet = false },
            onPdfSelected = { uri, fileName, pageCount ->
                selectedImageUri = uri
                attachmentLabel = "PDF Document: $fileName ($pageCount Pages) 📄"
                if (textInput.isBlank()) {
                    textInput = "Please analyze this scanned PDF document ($fileName) and explain the key formulas and concepts."
                }
                onToast("Scanned PDF attached ($pageCount pages) 📄")
            },
            onPickPdfFromDevice = {
                pdfPickerLauncher.launch(arrayOf("application/pdf"))
            }
        )
    }

    if (showVoiceDictationSheet) {
        VoiceDictationBottomSheet(
            selectedLanguage = selectedLanguage,
            onLanguageSelected = { onLanguageSelected(it) },
            onTextConfirmed = { spoken ->
                textInput = if (textInput.isBlank()) spoken else "$textInput $spoken"
            },
            onDismiss = { showVoiceDictationSheet = false },
            onToast = onToast
        )
    }
}

private fun launchVoiceRecognizer(
    context: android.content.Context,
    langOption: LanguageOption,
    launcher: androidx.activity.result.ActivityResultLauncher<Intent>,
    onListening: () -> Unit,
    onToast: (String) -> Unit
) {
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, langOption.localeTag)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Listening... Speak your question in ${langOption.displayName}")
    }
    try {
        onListening()
        launcher.launch(intent)
    } catch (_: Exception) {
        onToast("Voice recognition service not found on this device. You can type directly.")
    }
}

@Composable
fun ChatMessageItem(
    message: ChatMessage,
    isSpeaking: Boolean,
    onSpeakClick: () -> Unit,
    onToggleRaw: () -> Unit = {},
    onSimplifyClick: () -> Unit = {},
    onQuizClick: () -> Unit = {},
    onSaveToNotes: () -> Unit = {},
    onRetryClick: () -> Unit = {},
    onToast: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isUser = message.isUser

    when {
        isUser -> {
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                        if (!message.imageUri.isNullOrBlank()) {
                            AsyncImage(
                                model = message.imageUri,
                                contentDescription = "Uploaded homework problem / diagram / PDF page",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                    .padding(bottom = 8.dp)
                            )
                        }

                        Text(
                            text = message.text,
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        message.isError -> {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ErrorRed.copy(alpha = 0.08f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = modifier
                    .fillMaxWidth()
                    .border(1.dp, ErrorRed.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "AI Response Unavailable",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = ErrorRed
                    )
                    Text(
                        text = message.text,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Button(
                        onClick = onRetryClick,
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("tutor_retry_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Retry", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        else -> {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Zynthorax AI Tutor",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Zynthorax",
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                RichTutorResponse(
                    message = message,
                    isSpeaking = isSpeaking,
                    onSpeakClick = onSpeakClick,
                    onToggleRaw = onToggleRaw,
                    onSimplifyClick = onSimplifyClick,
                    onQuizClick = onQuizClick,
                    onSaveToNotes = onSaveToNotes,
                    onToast = onToast
                )
            }
        }
    }
}
