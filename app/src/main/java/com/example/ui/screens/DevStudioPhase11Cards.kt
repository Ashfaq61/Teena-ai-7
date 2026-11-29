package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.RouterDecision
import com.example.ai.RoutingCostStrategy
import com.example.system.DevStudioConversationTurn
import com.example.system.DevStudioTerminalEntry
import com.example.ui.theme.NeuralCyan
import com.example.ui.theme.NeuralMint
import com.example.ui.theme.NeuralViolet
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.viewmodel.DevStudioBuildStage
import com.example.ui.viewmodel.DevStudioProjectType
import java.util.Locale
import kotlin.math.abs

@Composable
fun DevStudioAiCopilotCard(
    selectedFilePath: String,
    targetFileFallback: String,
    activeGeminiModel: String,
    routingStrategy: RoutingCostStrategy,
    dynamicRoutingEnabled: Boolean,
    routerDecision: RouterDecision?,
    aiReply: String,
    aiError: String?,
    isBusy: Boolean,
    hasLastPrompt: Boolean,
    emergencyStopped: Boolean,
    onCycleStrategy: () -> Unit,
    onGenerateCode: (prompt: String, targetFileName: String) -> Unit,
    onRetry: () -> Unit,
    onApplyCodeToFile: (targetFileName: String) -> Unit,
    projectType: DevStudioProjectType = DevStudioProjectType.ANDROID_APP,
    autoPreviewOnBuild: Boolean = true,
    playgroundSystemPrompt: String = "",
    playgroundTemperature: Float = 0.7f,
    buildStage: DevStudioBuildStage = DevStudioBuildStage.IDLE,
    livePlanBullets: List<String> = emptyList(),
    streamingCharCount: Int = 0,
    attachedBitmap: Bitmap? = null,
    attachedImageLabel: String = "",
    attachedFileName: String = "",
    conversation: List<DevStudioConversationTurn> = emptyList(),
    onToggleAutoPreview: () -> Unit = {},
    onUpdatePlaygroundSystemPrompt: (String) -> Unit = {},
    onSetPlaygroundTemperature: (Float) -> Unit = {},
    onAttachBitmap: (Bitmap?, String) -> Unit = { _, _ -> },
    onAttachUri: (Uri, String) -> Unit = { _, _ -> },
    onClearAttachment: () -> Unit = {},
    onClearConversation: () -> Unit = {},
    onOpenPreview: () -> Unit = {}
) {
    var aiPrompt by remember { mutableStateOf("") }
    var showSystemPrompt by remember { mutableStateOf(false) }
    var attachMenuExpanded by remember { mutableStateOf(false) }
    var showSketchDialog by remember { mutableStateOf(false) }
    var localNotice by remember { mutableStateOf<String?>(null) }
    val clipboardManager = LocalClipboardManager.current
    val activeTarget = selectedFilePath.ifBlank { targetFileFallback.ifBlank { "app.py" } }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAttachUri(uri, "Photo")
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onAttachUri(uri, "File")
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) onAttachBitmap(bmp, "Camera snapshot")
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                aiPrompt = if (aiPrompt.isBlank()) spoken else "${aiPrompt.trim()} $spoken"
            }
        }
    }

    if (showSketchDialog) {
        DevStudioQuickSketchDialog(
            onDismiss = { showSketchDialog = false },
            onAttachSketch = { bmp ->
                showSketchDialog = false
                onAttachBitmap(bmp, "UI Sketch")
            }
        )
    }

    val quickPrompts = remember(projectType) {
        when (projectType) {
            DevStudioProjectType.WEB_APP -> listOf(
                "Todo app" to "Build a mobile-first dark Todo app with priority tags, filter chips, and localStorage persistence.",
                "Calculator" to "Build a dark neon scientific & EMI calculator web app with history tape.",
                "Quiz game" to "Build an interactive Hinglish coding Quiz game with timer, score streak, and confetti.",
                "Weather UI" to "Build a sleek dark Weather UI card with 5-day forecast, humidity, and city switcher.",
                "Notes with voice" to "Build a Notes app with Web Speech voice dictation button and search filter."
            )
            DevStudioProjectType.ANDROID_APP -> listOf(
                "Habit Counter" to "Build a Material 3 Compose habit counter with streaks and dark theme",
                "Fix & Polish" to "Add clean state & error handling to $activeTarget",
                "Unit Tests" to "Write Robolectric unit tests for this module"
            )
            DevStudioProjectType.PLAYGROUND -> listOf(
                "Explain StateFlow" to "Explain Kotlin StateFlow in simple Hinglish",
                "Review Code" to "Review my code for bugs & memory leaks",
                "JSON Schema" to "Generate a clean JSON schema and Kotlin @Serializable data class"
            )
        }
    }

    NeuralCard(
        borderColor = NeuralViolet.copy(alpha = 0.65f),
        modifier = Modifier.testTag("dev_studio_ai_card")
    ) {
        SectionHeader(
            title = when (projectType) {
                DevStudioProjectType.WEB_APP -> "AI App Builder"
                DevStudioProjectType.ANDROID_APP -> "AI Compose & Code Builder"
                DevStudioProjectType.PLAYGROUND -> "Gemini Playground"
            },
            subtitle = "Shared Gemini ($activeGeminiModel) • Target: $activeTarget",
            trailing = {
                AssistChip(
                    onClick = onCycleStrategy,
                    label = {
                        Text(
                            if (dynamicRoutingEnabled) routingStrategy.name.replace("_", " ")
                            else "MANUAL",
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    modifier = Modifier.testTag("dev_studio_router_pill")
                )
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (projectType == DevStudioProjectType.WEB_APP) {
                FilterChip(
                    selected = autoPreviewOnBuild,
                    onClick = onToggleAutoPreview,
                    label = { Text("Auto-Preview", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("dev_studio_auto_preview_chip")
                )
            }
            if (projectType == DevStudioProjectType.PLAYGROUND) {
                FilterChip(
                    selected = showSystemPrompt || playgroundSystemPrompt.isNotBlank(),
                    onClick = { showSystemPrompt = !showSystemPrompt },
                    label = { Text("System Prompt", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("dev_studio_sys_prompt_chip")
                )
                listOf(
                    0.2f to "Precise 0.2",
                    0.7f to "Balanced 0.7",
                    1.2f to "Creative 1.2"
                ).forEach { (tempVal, label) ->
                    FilterChip(
                        selected = abs(playgroundTemperature - tempVal) < 0.05f,
                        onClick = { onSetPlaygroundTemperature(tempVal) },
                        label = { Text(label, maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("dev_studio_temp_chip_${label.substringBefore(' ').lowercase()}")
                    )
                }
            }
            if (conversation.isNotEmpty()) {
                AssistChip(
                    onClick = onClearConversation,
                    leadingIcon = { Icon(Icons.Default.ClearAll, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text("Clear (${conversation.size})", maxLines = 1, softWrap = false) }
                )
            }
        }

        if (projectType == DevStudioProjectType.PLAYGROUND && showSystemPrompt) {
            OutlinedTextField(
                value = playgroundSystemPrompt,
                onValueChange = onUpdatePlaygroundSystemPrompt,
                label = { Text("Optional System Instructions") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dev_studio_playground_sys_prompt")
            )
        }

        if (routerDecision != null) {
            val selectedProfile = routerDecision.costProfiles[routerDecision.selectedProvider]
            val costText = when {
                selectedProfile == null -> activeGeminiModel
                selectedProfile.isFreeTier -> "FREE ($0.00)"
                else -> "~$${"%.5f".format(Locale.US, selectedProfile.estimatedCostUsd)}"
            }
            Text(
                text = "Routed: ${routerDecision.selectedProvider.displayName} ($activeGeminiModel) • ${routerDecision.evaluation.complexityTier.name} • $costText",
                style = MaterialTheme.typography.labelMedium,
                color = NeuralCyan,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("dev_studio_ai_decision_text")
            )
        } else {
            Text(
                text = when (projectType) {
                    DevStudioProjectType.WEB_APP -> "Describe your web app ($activeGeminiModel) — Plan -> Build -> Live preview runs automatically."
                    DevStudioProjectType.ANDROID_APP -> "Gemini ready ($activeGeminiModel). Describe features or fixes for $activeTarget."
                    DevStudioProjectType.PLAYGROUND -> "Playground ready ($activeGeminiModel • temp ${"%.1f".format(Locale.US, playgroundTemperature)})."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("dev_studio_ai_decision_text")
            )
        }

        DevStudioBuildPipelineBanner(
            buildStage = buildStage,
            livePlanBullets = livePlanBullets,
            streamingCharCount = streamingCharCount,
            isBusy = isBusy
        )

        if (conversation.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(10.dp))
                    .padding(10.dp)
                    .testTag("dev_studio_chat_turns_card"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                conversation.takeLast(6).forEach { turn ->
                    val isUser = turn.role == "user"
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = when {
                                isUser -> "You"
                                turn.isError -> "Gemini Error"
                                turn.versionNumber != null -> "Teena (${turn.modelUsed}) • v${turn.versionNumber}"
                                else -> "Teena (${turn.modelUsed.ifBlank { activeGeminiModel }})"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isUser -> NeuralCyan
                                turn.isError -> StatusCrimson
                                else -> NeuralMint
                            }
                        )
                        if (!isUser && turn.planBullets.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                turn.planBullets.forEach { bullet ->
                                    Text(
                                        text = "• $bullet",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeuralCyan
                                    )
                                }
                            }
                        }
                        Text(
                            text = turn.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (turn.isError) StatusCrimson else MaterialTheme.colorScheme.onSurface
                        )
                        if (projectType == DevStudioProjectType.WEB_APP && turn.versionNumber != null) {
                            AssistChip(
                                onClick = onOpenPreview,
                                leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp), tint = NeuralCyan) },
                                label = { Text("Open Live Preview (v${turn.versionNumber})", maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag("dev_studio_jump_preview_chip")
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { (chipLabel, chipPrompt) ->
                AssistChip(
                    onClick = { aiPrompt = chipPrompt },
                    label = { Text(chipLabel, maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("dev_studio_example_chip_${chipLabel.lowercase().replace(Regex("[^a-z0-9]+"), "_")}")
                )
            }
        }

        DevStudioAttachmentStrip(
            attachedBitmap = attachedBitmap,
            attachedImageLabel = attachedImageLabel,
            attachedFileName = attachedFileName,
            onClear = onClearAttachment
        )

        if (!localNotice.isNullOrBlank()) {
            Text(
                text = localNotice.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = StatusAmber
            )
        }

        if (attachMenuExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("dev_studio_attach_options_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = {
                        attachMenuExpanded = false
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeuralCyan) },
                    label = { Text("Photo", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("dev_studio_attach_photo_item")
                )
                AssistChip(
                    onClick = {
                        attachMenuExpanded = false
                        filePicker.launch(arrayOf("text/*", "application/json", "application/pdf"))
                    },
                    leadingIcon = { Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeuralMint) },
                    label = { Text("File", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("dev_studio_attach_file_item")
                )
                AssistChip(
                    onClick = {
                        attachMenuExpanded = false
                        runCatching { cameraLauncher.launch(null) }
                            .onFailure { localNotice = "Camera launch unavailable on this device." }
                    },
                    leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = StatusAmber) },
                    label = { Text("Camera", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("dev_studio_attach_camera_item")
                )
                AssistChip(
                    onClick = {
                        attachMenuExpanded = false
                        showSketchDialog = true
                    },
                    leadingIcon = { Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeuralViolet) },
                    label = { Text("Sketch", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("dev_studio_attach_sketch_item")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { attachMenuExpanded = !attachMenuExpanded },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dev_studio_ai_attach_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Attach photo, file, camera, or sketch", tint = NeuralCyan)
            }

            OutlinedTextField(
                value = aiPrompt,
                onValueChange = { aiPrompt = it },
                label = {
                    Text(
                        when (projectType) {
                            DevStudioProjectType.WEB_APP -> "App likhein ya badlein (e.g. Dark BMI calculator)..."
                            DevStudioProjectType.ANDROID_APP -> "Ask Gemini for $activeTarget..."
                            DevStudioProjectType.PLAYGROUND -> "Prompt Gemini..."
                        }
                    )
                },
                maxLines = 4,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dev_studio_ai_prompt_input")
            )

            IconButton(
                onClick = {
                    localNotice = null
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Apna app ya prompt bolein...")
                    }
                    runCatching { speechLauncher.launch(intent) }
                        .onFailure { localNotice = "Voice dictation service is device par available nahi hai." }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dev_studio_ai_mic_btn")
            ) {
                Icon(Icons.Default.Mic, contentDescription = "Voice prompt", tint = NeuralMint)
            }
        }

        val hasPromptOrAttachment = aiPrompt.isNotBlank() || attachedBitmap != null || attachedFileName.isNotBlank()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    val toSend = aiPrompt
                    aiPrompt = ""
                    localNotice = null
                    onGenerateCode(toSend, activeTarget)
                },
                enabled = hasPromptOrAttachment && !isBusy && !emergencyStopped,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("dev_studio_ai_run_btn")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.size(6.dp))
                Text(
                    text = when {
                        isBusy -> "Building..."
                        projectType == DevStudioProjectType.WEB_APP -> "Build"
                        else -> "Ask"
                    },
                    maxLines = 1
                )
            }

            FilledTonalButton(
                onClick = { onApplyCodeToFile(activeTarget) },
                enabled = aiReply.isNotBlank() && !isBusy,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dev_studio_ai_apply_btn")
            ) {
                Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("Save to File", maxLines = 1)
            }

            if (aiReply.isNotBlank()) {
                IconButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(aiReply))
                        localNotice = "Reply copied to clipboard."
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dev_studio_ai_copy_btn")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy reply", tint = NeuralCyan)
                }
            }
        }

        if (!aiError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StatusCrimson.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dev_studio_ai_error")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = aiError,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusCrimson,
                        modifier = Modifier.testTag("dev_studio_ai_error_text")
                    )
                    if (hasLastPrompt && !emergencyStopped) {
                        OutlinedButton(
                            onClick = onRetry,
                            enabled = !isBusy,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dev_studio_ai_retry_btn")
                        ) {
                            Text("Retry", maxLines = 1)
                        }
                    }
                }
            }
        }

        if (aiReply.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dev_studio_ai_output")
            ) {
                Text(
                    text = aiReply.take(2400),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@Composable
fun DevStudioTerminalCard(
    isCommandRunning: Boolean,
    history: List<DevStudioTerminalEntry>,
    onRunCommand: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    var cmdInput by remember { mutableStateOf("") }

    NeuralCard(
        borderColor = NeuralCyan.copy(alpha = 0.6f),
        modifier = Modifier.testTag("dev_studio_terminal_card")
    ) {
        SectionHeader(
            title = "Sandbox Terminal (${history.size})",
            subtitle = "Runs sandbox built-ins & proot/ProcessBuilder commands inside workspace",
            trailing = {
                StatusPill(if (isCommandRunning) "RUNNING" else "READY")
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("help", "ls", "pwd", "env", "bridge ping").forEach { preset ->
                AssistChip(
                    onClick = { onRunCommand(preset) },
                    label = { Text(preset, maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("dev_studio_term_preset_${preset.replace(" ", "_")}")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = cmdInput,
                onValueChange = { cmdInput = it },
                label = { Text("Command (e.g. ls, cat hello_teena.py, env)") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dev_studio_terminal_input")
            )
            Button(
                onClick = {
                    val toRun = cmdInput
                    cmdInput = ""
                    onRunCommand(toRun)
                },
                enabled = cmdInput.isNotBlank() && !isCommandRunning,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dev_studio_terminal_run_btn")
            ) {
                Icon(
                    if (isCommandRunning) Icons.AutoMirrored.Filled.Send else Icons.Default.PlayArrow,
                    contentDescription = "Run Command",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.size(4.dp))
                Text("Run", maxLines = 1)
            }
        }

        if (history.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(10.dp))
                    .padding(10.dp)
                    .semantics(mergeDescendants = true) {}
                    .testTag("dev_studio_terminal_output"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                history.takeLast(8).forEach { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "$ ${entry.command}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            color = NeuralMint,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = entry.output,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = if (entry.exitCode == 0) MaterialTheme.colorScheme.onSurface else StatusAmber
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onClearHistory,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dev_studio_terminal_clear_btn")
            ) {
                Icon(Icons.Default.ClearAll, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("Clear Terminal")
            }
        }
    }
}
