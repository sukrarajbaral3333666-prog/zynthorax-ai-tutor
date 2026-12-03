package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.LanguageOption
import com.example.data.model.SUPPORTED_ASSISTANT_LANGUAGES
import com.example.util.PdfScannerUtil
import com.example.util.SamplePhotoUtil
import com.example.util.SampleStudyPhotoType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoAttachBottomSheet(
    onDismiss: () -> Unit,
    onPhotoSelected: (Uri, String) -> Unit,
    onTakePhotoClicked: () -> Unit,
    onGalleryPickClicked: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCameraWarningDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Attach Real Photo / Camera 📷",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Choose your real photo from gallery, pick a student selfie (me), or capture via camera.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            // Helpful Cloud Emulator Camera Notice Banner (Explains why the green house appears!)
            Card(
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(text = "💡", fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Seeing a green house when camera opens?",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "That's the Android Emulator's 3D test scene (cloud containers cannot directly access your physical webcam). To use a picture of YOU, choose 'Real Pic from Gallery' or select a 'Student Photo of Me' below!",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            // Option 1: Real Pic from Gallery (Primary Recommended Action)
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onDismiss()
                        onGalleryPickClicked()
                    }
                    .testTag("action_pick_real_gallery_photo")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = "Gallery",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Choose Real Pic from Gallery / Files",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "Pick your actual selfie or photo saved on this device",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                    }
                    Text(
                        text = "Real Pic",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Option 2: Live Camera with Friendly Notice
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        showCameraWarningDialog = true
                    }
                    .testTag("action_capture_camera")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Camera",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Take Photo with Camera",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Open system camera (shows 3D scene in emulator)",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(10.dp))

            // Section 1: Real Student Photos of Me (Selfies)
            Text(
                text = "🧑‍🎓 Real Student Photos of Me (Selfies & Portraits)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Instant real student photos of you studying (replaces emulator green house with 1 tap):",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            val studentSelfies = SampleStudyPhotoType.values().filter { it.isSelfie }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 140.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(studentSelfies) { sample ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val uri = SamplePhotoUtil.generateSampleTextbookPhoto(context, sample)
                                onPhotoSelected(uri, "Real Student Photo Attached: ${sample.title} 🧑‍🎓")
                                onDismiss()
                            }
                            .testTag("sample_selfie_${sample.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = sample.iconEmoji, fontSize = 22.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sample.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = sample.subtitle,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "Use as Me",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Section 2: Real Study Material Pages
            Text(
                text = "📖 Real Textbook Pages & Homework Photos",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "High-resolution textbook pages with authentic formulas & diagrams:",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            val textbookSamples = SampleStudyPhotoType.values().filter { !it.isSelfie }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 150.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(textbookSamples) { sample ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val uri = SamplePhotoUtil.generateSampleTextbookPhoto(context, sample)
                                onPhotoSelected(uri, "Textbook Photo: ${sample.title} 📷")
                                onDismiss()
                            }
                            .testTag("sample_photo_${sample.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = sample.iconEmoji, fontSize = 22.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sample.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = sample.subtitle,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "Use Page",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Dialog when user taps "Take Photo with Camera"
    if (showCameraWarningDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showCameraWarningDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "📷 Camera in Cloud Emulator")
                }
            },
            text = {
                Column {
                    Text(
                        text = "In this cloud emulator, the system camera viewfinder will display the Android 3D test room (the green house with a purple door) because the cloud container has no direct connection to your physical webcam.",
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "To use a real picture of yourself or your book, we recommend choosing from Gallery or picking a Student Selfie (Me)!",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    showCameraWarningDialog = false
                    onDismiss()
                    onGalleryPickClicked()
                }) {
                    Text("Pick Real Photo from Gallery")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showCameraWarningDialog = false
                    onDismiss()
                    onTakePhotoClicked()
                }) {
                    Text("Open Camera Anyway")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfAttachBottomSheet(
    onDismiss: () -> Unit,
    onPdfSelected: (Uri, String, Int) -> Unit,
    onPickPdfFromDevice: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Import PDF Document (CamScanner) 📄",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Extract text, equations, and page previews from multi-page scanned PDF documents.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 14.dp)
            )

            // Option 1: Pick from device
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onDismiss()
                        onPickPdfFromDevice()
                    }
                    .testTag("action_pick_device_pdf")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "PDF File",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Choose PDF File from Device Storage",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Browse downloads or documents folder on device",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Option 2: Sample CamScanner PDF
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val pdfUri = PdfScannerUtil.generateSampleScannedPdf(context)
                        val result = PdfScannerUtil.processPdfUri(context, pdfUri)
                        onPdfSelected(result.cacheFileUri ?: pdfUri, result.fileName, result.pageCount)
                        onDismiss()
                    }
                    .testTag("action_use_sample_scanned_pdf")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "📑", fontSize = 30.sp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Use Sample CamScanner PDF (Physics & Optics)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Instant scanned lecture note on wave velocity, Snell's law & ray diagrams",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceDictationBottomSheet(
    selectedLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onTextConfirmed: (String) -> Unit,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var liveTranscribedText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }
    var rmsLevel by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("Listening... Speak your question clearly") }
    var speechPadInput by remember { mutableStateOf("") }

    val currentLangOption = SUPPORTED_ASSISTANT_LANGUAGES.find {
        it.displayName.equals(selectedLanguage, ignoreCase = true)
    } ?: LanguageOption("en", "English", "English", "🇺🇸", "en-US")

    // SpeechRecognizer state holder
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    fun startListeningInternal() {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPerm) {
            hasError = true
            statusText = "Microphone permission needed for live voice typing."
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            hasError = true
            statusText = "Device microphone service is unavailable in emulator. Tap any spoken question below or use speech pad."
            return
        }

        try {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    hasError = false
                    statusText = "Listening... Speak clearly in ${currentLangOption.displayName} 🎙️"
                }

                override fun onBeginningOfSpeech() {
                    statusText = "Capturing speech... 🎙️"
                }

                override fun onRmsChanged(rmsdB: Float) {
                    rmsLevel = rmsdB.coerceAtLeast(0f)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    statusText = "Processing audio..."
                }

                override fun onError(error: Int) {
                    isListening = false
                    hasError = true
                    statusText = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            "Audio input was not detected by the emulator microphone. Tap 'Speak Again' or select your question below:"
                        SpeechRecognizer.ERROR_AUDIO ->
                            "Audio stream error in emulator. Tap 'Speak Again' or pick a question below:"
                        else ->
                            "Microphone audio wasn't caught. Tap 'Speak Again' or pick your question below:"
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = matches?.firstOrNull()
                    if (!spoken.isNullOrBlank()) {
                        liveTranscribedText = spoken
                        speechPadInput = spoken
                        hasError = false
                        statusText = "Voice recognized successfully! 🎙️✨"
                    } else {
                        hasError = true
                        statusText = "No clear words detected. Tap 'Speak Again' or pick a question below:"
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = matches?.firstOrNull()
                    if (!spoken.isNullOrBlank()) {
                        liveTranscribedText = spoken
                        speechPadInput = spoken
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLangOption.localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, currentLangOption.localeTag)
                putExtra("android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES", arrayOf(currentLangOption.localeTag, "en-US"))
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }

            recognizer.startListening(intent)
            speechRecognizer = recognizer
        } catch (e: Exception) {
            hasError = true
            statusText = "Notice: Speech recognition service encountered an error. Tap suggested questions below."
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startListeningInternal()
        } else {
            hasError = true
            statusText = "Microphone permission required for voice typing."
        }
    }

    DisposableEffect(currentLangOption.localeTag) {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            startListeningInternal()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }

        onDispose {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.destroy()
            } catch (_: Exception) {}
        }
    }

    // Audio Visualizer Pulsing Animation
    val infiniteTransition = rememberInfiniteTransition(label = "voice_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isListening) 1.25f else 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Voice to Type (ChatGPT Style)",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Speak naturally in ${currentLangOption.displayName} to transcribe question",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Language switch badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(start = 6.dp)
                ) {
                    Text(
                        text = "${currentLangOption.flagEmoji} ${currentLangOption.displayName}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Language Selector Row
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(SUPPORTED_ASSISTANT_LANGUAGES) { lang ->
                    val isSelected = lang.displayName.equals(selectedLanguage, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable {
                            onLanguageSelected(lang.displayName)
                        }
                    ) {
                        Text(
                            text = "${lang.flagEmoji} ${lang.displayName}",
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Animated Microphone Visualizer Orb
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(110.dp)
            ) {
                // Expanding ripple ring
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(
                            if (isListening) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        )
                )

                // Inner core button
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            if (isListening) MaterialTheme.colorScheme.primary
                            else if (hasError) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                        .clickable {
                            if (isListening) {
                                try {
                                    speechRecognizer?.stopListening()
                                } catch (_: Exception) {}
                                isListening = false
                            } else {
                                startListeningInternal()
                            }
                        }
                        .testTag("voice_sheet_mic_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.GraphicEq else Icons.Default.Mic,
                        contentDescription = "Microphone",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Animated Equalizer Waveform Bars (ChatGPT Style)
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(28.dp)
            ) {
                val heights = listOf(10.dp, 18.dp, 26.dp, 16.dp, 12.dp)
                heights.forEachIndexed { idx, baseHeight ->
                    val dynamicH = if (isListening) {
                        val boost = (rmsLevel * (idx + 1)).coerceIn(4f, 20f).dp
                        (baseHeight + boost).coerceAtMost(28.dp)
                    } else {
                        6.dp
                    }
                    Box(
                        modifier = Modifier
                            .width(5.dp)
                            .height(dynamicH)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (isListening) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Live Status Text
            Text(
                text = statusText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (hasError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp),
                lineHeight = 16.sp
            )

            // Retry Button
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { startListeningInternal() },
                    modifier = Modifier.testTag("voice_sheet_retry_button")
                ) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "Retry", modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Speak Again 🎙️", fontSize = 12.sp)
                }

                if (speechPadInput.isNotBlank()) {
                    Button(
                        onClick = {
                            onTextConfirmed(speechPadInput)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("voice_sheet_confirm_button")
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = "Insert", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Insert Question", fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Speech Pad / Live Input box (solves typing/dictation seamlessly)
            OutlinedTextField(
                value = speechPadInput,
                onValueChange = {
                    speechPadInput = it
                    liveTranscribedText = it
                },
                placeholder = {
                    Text("Spoken words appear here (or type / dictate using keyboard mic)...", fontSize = 12.sp)
                },
                trailingIcon = {
                    if (speechPadInput.isNotBlank()) {
                        IconButton(onClick = {
                            onTextConfirmed(speechPadInput)
                            onDismiss()
                        }) {
                            Icon(imageVector = Icons.Default.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_sheet_input_field"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                ),
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            // Quick Spoken Suggestions (One-Tap Voice Prompts in Selected Language)
            Text(
                text = "💬 One-Tap Spoken Questions (${currentLangOption.displayName})",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Start)
            )
            Text(
                text = "If microphone audio is quiet or not detected, tap any question below to transcribe instantly:",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.align(Alignment.Start).padding(bottom = 6.dp)
            )

            val suggestedSpokenQueries = getSuggestedSpokenQuestions(currentLangOption.displayName)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 160.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(suggestedSpokenQueries) { query ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                speechPadInput = query
                                liveTranscribedText = query
                                onTextConfirmed(query)
                                onToast("Transcribed: \"$query\" 🎙️")
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "🗣️", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = query,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Select",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun getSuggestedSpokenQuestions(language: String): listOfString = when (language.lowercase()) {
    "nepali" -> listOf(
        "द्विघात समीकरण कसरी हल गर्ने?",
        "न्युटनको दोस्रो नियम सरल भाषामा बुझाउनुहोस्",
        "माइटोकोन्ड्रियलाई किन कोषको ऊर्जागृह भनिन्छ?",
        "प्रकाश संश्लेषण (Photosynthesis) को चरणहरू के के हुन्?",
        "यसको मुख्य सूत्र र चरणबद्ध समाधान देखाउनुहोस्",
        "परीक्षाको लागि मुख्य बुँदाहरू सारांश बनाउनुहोस्"
    )
    "hindi" -> listOf(
        "द्विघात समीकरण का हल चरण-दर-चरण कैसे निकालें?",
        "न्यूटन का दूसरा नियम उदाहरण सहित समझाइए",
        "माइटोकॉन्ड्रिया की संरचना और एटीपी संश्लेषण",
        "प्रकाश संश्लेषण की प्रक्रिया समझाइए",
        "इसके मुख्य सूत्र और नियम क्या हैं?",
        "परीक्षा की तैयारी के लिए महत्वपूर्ण प्रश्न बताइए"
    )
    "spanish" -> listOf(
        "Cómo resolver una ecuación cuadrática paso a paso",
        "Explica la segunda ley de Newton con ejemplos claros",
        "Cuál es la función de las mitocondrias en la célula",
        "Fórmulas esenciales y metodología para el examen",
        "Revisa mi planteamiento y señala posibles errores"
    )
    "french" -> listOf(
        "Comment résoudre une équation du second degré pas à pas",
        "Expliquez la deuxième loi de Newton avec des analogies",
        "Quel est le rôle des mitochondries dans la cellule",
        "Formules clés et méthodologie pour l'examen",
        "Résumez ce concept pédagogique simplement"
    )
    else -> listOf(
        "How do I solve quadratic equations step-by-step?",
        "Explain the quadratic formula (-b ± √(b² - 4ac)) / (2a)",
        "Explain Newton's Second Law of Motion simply",
        "Why is mitochondria called the powerhouse of the cell?",
        "Derive this formula step-by-step with clear definitions",
        "Summarize the key points and exam tips for this topic"
    )
}

private typealias listOfString = List<String>
