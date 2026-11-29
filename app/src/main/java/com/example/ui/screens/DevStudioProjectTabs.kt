package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ai.RouterDecision
import com.example.ai.RoutingCostStrategy
import com.example.ai.WebsiteForgeEngine
import com.example.data.local.BuildRecordEntity
import com.example.data.local.ErrorDoctorFixEntity
import com.example.data.local.TeenaSettings
import com.example.system.DevBuildMode
import com.example.system.DevBuildType
import com.example.system.DevStudioEngine
import com.example.system.DevStudioEngineState
import com.example.system.DevStudioPhase
import com.example.ui.theme.NeuralCyan
import com.example.ui.theme.NeuralMint
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.viewmodel.DevApkBuildPhase
import com.example.ui.viewmodel.DevApkBuildUiState
import com.example.ui.viewmodel.DevStudioProjectSummary
import com.example.ui.viewmodel.DevStudioProjectType
import com.example.ui.viewmodel.DevStudioShellState

@Composable
fun DevStudioProjectChatTab(
    shellState: DevStudioShellState,
    engineState: DevStudioEngineState,
    activeGeminiModel: String,
    settings: TeenaSettings,
    routerDecision: RouterDecision?,
    aiReply: String,
    aiError: String?,
    isAiBusy: Boolean,
    hasLastPrompt: Boolean,
    emergencyStopped: Boolean,
    onCycleStrategy: () -> Unit,
    onGenerateCode: (prompt: String, targetFile: String) -> Unit,
    onRetry: () -> Unit,
    onApplyCodeToFile: (targetFile: String) -> Unit,
    onToggleAutoPreview: () -> Unit,
    onUpdatePlaygroundSystemPrompt: (String) -> Unit,
    onSetPlaygroundTemperature: (Float) -> Unit,
    onAttachBitmap: (Bitmap?, String) -> Unit,
    onAttachUri: (Uri, String) -> Unit,
    onClearAttachment: () -> Unit,
    onClearConversation: () -> Unit,
    onOpenPreviewTab: () -> Unit,
    onOpenCodeTab: () -> Unit
) {
    val project = shellState.activeProject
    val activeTarget = engineState.selectedFilePath.ifBlank {
        project.entryFile.ifBlank { "app.py" }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dev_studio_tab_content_chat"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NeuralCard(borderColor = NeuralCyan.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (project.type) {
                                DevStudioProjectType.WEB_APP -> "Web App Builder"
                                DevStudioProjectType.ANDROID_APP -> "Android Compose Builder"
                                DevStudioProjectType.PLAYGROUND -> "AI Playground"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = NeuralCyan
                        )
                        Text(
                            text = "Target: $activeTarget • ${shellState.activeVersions.size} version(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenCodeTab,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Edit Code", maxLines = 1)
                    }
                }
            }
        }

        item {
            DevStudioAiCopilotCard(
                selectedFilePath = engineState.selectedFilePath,
                targetFileFallback = project.entryFile.ifBlank { "app.py" },
                activeGeminiModel = activeGeminiModel,
                routingStrategy = RoutingCostStrategy.fromString(settings.routingCostStrategy),
                dynamicRoutingEnabled = settings.dynamicPromptRoutingEnabled,
                routerDecision = routerDecision,
                aiReply = aiReply,
                aiError = aiError,
                isBusy = isAiBusy,
                hasLastPrompt = hasLastPrompt,
                emergencyStopped = emergencyStopped,
                onCycleStrategy = onCycleStrategy,
                onGenerateCode = onGenerateCode,
                onRetry = onRetry,
                onApplyCodeToFile = onApplyCodeToFile,
                projectType = project.type,
                autoPreviewOnBuild = shellState.autoPreviewOnBuild,
                playgroundSystemPrompt = shellState.playgroundSystemPrompt,
                playgroundTemperature = shellState.playgroundTemperature,
                buildStage = shellState.buildStage,
                livePlanBullets = shellState.livePlanBullets,
                streamingCharCount = shellState.streamingCharCount,
                attachedBitmap = shellState.attachedBitmap,
                attachedImageLabel = shellState.attachedImageLabel,
                attachedFileName = shellState.attachedFileName,
                conversation = shellState.activeConversation,
                onToggleAutoPreview = onToggleAutoPreview,
                onUpdatePlaygroundSystemPrompt = onUpdatePlaygroundSystemPrompt,
                onSetPlaygroundTemperature = onSetPlaygroundTemperature,
                onAttachBitmap = onAttachBitmap,
                onAttachUri = onAttachUri,
                onClearAttachment = onClearAttachment,
                onClearConversation = onClearConversation,
                onOpenPreview = onOpenPreviewTab
            )
        }
    }
}

@Composable
fun DevStudioProjectPreviewTab(
    shellState: DevStudioShellState,
    engineState: DevStudioEngineState,
    apkBuildState: DevApkBuildUiState,
    doctorFixes: List<ErrorDoctorFixEntity>,
    isAiBusy: Boolean,
    aiError: String?,
    hasLastPrompt: Boolean,
    emergencyStopped: Boolean,
    onRunProject: () -> Unit,
    onQuickEditPrompt: (prompt: String, targetFile: String) -> Unit,
    onRetryAi: () -> Unit,
    onBuildApk: () -> Unit,
    onCancelBuild: () -> Unit,
    onInstallApk: () -> Unit,
    onShareApk: () -> Unit,
    onOpenUnknownAppsSettings: () -> Unit,
    onAskGeminiDoctor: () -> Unit,
    onApplyDoctorPatchAndRebuild: () -> Unit,
    onSwitchToCloudBuild: () -> Unit,
    onWebConsoleMessage: (level: String, message: String, line: Int) -> Unit = { _, _, _ -> },
    onClearWebConsole: () -> Unit = {},
    onOpenChatTab: () -> Unit,
    onOpenCodeTab: () -> Unit
) {
    val project = shellState.activeProject
    var reloadNonce by remember { mutableIntStateOf(0) }
    var quickEditDraft by remember { mutableStateOf("") }
    val targetFile = engineState.selectedFilePath.ifBlank { project.entryFile.ifBlank { "index.html" } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dev_studio_tab_content_preview"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (project.type == DevStudioProjectType.WEB_APP) {
            item {
                NeuralCard(
                    borderColor = NeuralCyan.copy(alpha = 0.6f),
                    modifier = Modifier.testTag("dev_studio_web_preview_card")
                ) {
                    SectionHeader(
                        title = "Live Web Preview",
                        subtitle = "${project.entryFile} • v${shellState.activeVersions.firstOrNull()?.versionNumber ?: 0}",
                        trailing = {
                            FilledTonalButton(
                                onClick = {
                                    onRunProject()
                                    reloadNonce++
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dev_studio_preview_reload_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Reload", maxLines = 1)
                            }
                        }
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        DevStudioSandboxedWebView(
                            htmlSource = shellState.activeWebHtmlContent,
                            reloadNonce = reloadNonce,
                            onConsoleMessage = onWebConsoleMessage
                        )
                    }
                }
            }

            if (shellState.webConsoleLogs.isNotEmpty()) {
                item {
                    val hasErrors = shellState.webConsoleLogs.any { it.level.equals("ERROR", ignoreCase = true) }
                    val errorSummary = shellState.webConsoleLogs
                        .filter { it.level.equals("ERROR", ignoreCase = true) }
                        .takeLast(3)
                        .joinToString("; ") { "line ${it.lineNumber}: ${it.message}" }
                        .ifBlank { shellState.webConsoleLogs.last().message }

                    NeuralCard(
                        borderColor = if (hasErrors) StatusCrimson.copy(alpha = 0.7f) else StatusAmber.copy(alpha = 0.55f),
                        modifier = Modifier.testTag("dev_studio_web_console_card")
                    ) {
                        SectionHeader(
                            title = if (hasErrors) "WebView Console Errors" else "WebView Console",
                            subtitle = "${shellState.webConsoleLogs.size} log(s)",
                            trailing = {
                                TextButton(onClick = onClearWebConsole) { Text("Clear") }
                            }
                        )
                        shellState.webConsoleLogs.takeLast(4).forEach { log ->
                            Text(
                                text = "[${log.level}:L${log.lineNumber}] ${log.message}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = if (log.level.equals("ERROR", ignoreCase = true)) StatusCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (hasErrors) {
                            Button(
                                onClick = {
                                    onQuickEditPrompt(
                                        "Fix this JavaScript / HTML runtime error in $targetFile and keep all features working: $errorSummary",
                                        targetFile
                                    )
                                },
                                enabled = !isAiBusy && !emergencyStopped,
                                colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("dev_studio_fix_web_error_btn")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Fix Error with Gemini", maxLines = 1)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                NeuralCard(
                    borderColor = NeuralMint.copy(alpha = 0.55f),
                    modifier = Modifier.testTag("dev_studio_android_preview_card")
                ) {
                    SectionHeader(
                        title = "${project.name} (${project.type.badge})",
                        subtitle = shellState.lastRunMessage.ifBlank {
                            "Workspace ready (${engineState.workspaceFiles.size} file(s)). Use Build APK for real Android build."
                        },
                        trailing = { StatusPill(project.type.badge) }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onBuildApk,
                            enabled = !apkBuildState.isActive && !emergencyStopped,
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(if (apkBuildState.isActive) "Building..." else "Build APK", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenCodeTab,
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("View Code", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Inline "Change by talking" bar right on Preview tab
        item {
            NeuralCard(
                borderColor = NeuralCyan.copy(alpha = 0.35f),
                modifier = Modifier.testTag("dev_studio_preview_quick_edit_card")
            ) {
                SectionHeader(
                    title = "Change by Talking",
                    subtitle = "Describe a tweak and preview updates automatically",
                    trailing = {
                        OutlinedButton(
                            onClick = onOpenChatTab,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dev_studio_preview_open_chat_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Chat", maxLines = 1)
                        }
                    }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Make buttons bigger & neon cyan",
                        "Add reset button & stats",
                        "Polish dark theme spacing"
                    ).forEach { chipPrompt ->
                        AssistChip(
                            onClick = { quickEditDraft = chipPrompt },
                            label = { Text(chipPrompt, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = quickEditDraft,
                        onValueChange = { quickEditDraft = it },
                        label = { Text("Kya badalna hai?") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dev_studio_preview_quick_edit_input")
                    )
                    Button(
                        onClick = {
                            val prompt = quickEditDraft
                            quickEditDraft = ""
                            onQuickEditPrompt(prompt, targetFile)
                        },
                        enabled = quickEditDraft.isNotBlank() && !isAiBusy && !emergencyStopped,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dev_studio_preview_quick_edit_btn")
                    ) {
                        if (isAiBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.size(4.dp))
                        Text(if (isAiBusy) "..." else "Update", maxLines = 1)
                    }
                }

                if (!aiError.isNullOrBlank()) {
                    Text(
                        text = aiError,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusCrimson
                    )
                    if (hasLastPrompt && !emergencyStopped) {
                        OutlinedButton(
                            onClick = onRetryAi,
                            enabled = !isAiBusy,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }
        }

        if (apkBuildState.phase != DevApkBuildPhase.IDLE || apkBuildState.localPreflight != null) {
            item {
                DevStudioBuildLiveAndOutcomeSection(
                    buildState = apkBuildState,
                    doctorFixes = doctorFixes,
                    onCancelBuild = onCancelBuild,
                    onInstallApk = onInstallApk,
                    onShareApk = onShareApk,
                    onOpenUnknownAppsSettings = onOpenUnknownAppsSettings,
                    onAskGeminiDoctor = onAskGeminiDoctor,
                    onApplyDoctorPatchAndRebuild = onApplyDoctorPatchAndRebuild,
                    onSwitchToCloudBuild = onSwitchToCloudBuild
                )
            }
        }
    }
}

@Composable
fun DevStudioProjectCodeTab(
    engineState: DevStudioEngineState,
    onOpenFile: (String) -> Unit,
    onSaveFile: (String, String) -> Unit,
    onRunPreview: () -> Unit,
    onOpenFilesTab: () -> Unit
) {
    var editorDraft by remember(engineState.selectedFilePath, engineState.selectedFileContent) {
        mutableStateOf(engineState.selectedFileContent)
    }
    val filesOnly = remember(engineState.workspaceFiles) {
        engineState.workspaceFiles.filter { !it.isDirectory }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dev_studio_tab_content_code"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filesOnly.take(12).forEach { node ->
                    val selected = node.relativePath == engineState.selectedFilePath
                    AssistChip(
                        onClick = { onOpenFile(node.relativePath) },
                        label = {
                            Text(
                                text = node.name,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) NeuralMint else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                }
                AssistChip(
                    onClick = onOpenFilesTab,
                    label = { Text("+ Files", maxLines = 1, softWrap = false) }
                )
            }
        }

        item {
            NeuralCard(modifier = Modifier.testTag("dev_studio_code_editor_card")) {
                if (engineState.selectedFilePath.isBlank()) {
                    Text(
                        text = "Koi file open nahi hai. Upar file chip ya Files tab se file chunein.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = onOpenFilesTab,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Open Files Tab")
                    }
                } else {
                    SectionHeader(
                        title = engineState.selectedFilePath,
                        subtitle = "${editorDraft.length} chars",
                        trailing = {
                            OutlinedButton(
                                onClick = {
                                    onSaveFile(engineState.selectedFilePath, editorDraft)
                                    onRunPreview()
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Run", maxLines = 1)
                            }
                        }
                    )
                    Text(
                        text = "Editing: ${engineState.selectedFilePath}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeuralMint,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("dev_studio_editor_title")
                    )
                    OutlinedTextField(
                        value = editorDraft,
                        onValueChange = { editorDraft = it },
                        minLines = 10,
                        maxLines = 20,
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dev_studio_editor_field")
                    )
                    Button(
                        onClick = { onSaveFile(engineState.selectedFilePath, editorDraft) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("dev_studio_save_file_btn")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Save ${engineState.selectedFilePath}")
                    }
                }
            }
        }
    }
}

@Composable
fun DevStudioProjectFilesTab(
    engineState: DevStudioEngineState,
    apkBuildState: DevApkBuildUiState,
    settings: TeenaSettings,
    buildRecords: List<BuildRecordEntity>,
    onCreateFile: (String, String) -> Unit,
    onOpenFileInCode: (String) -> Unit,
    onDeleteFile: (String) -> Unit,
    onRunTerminalCommand: (String) -> Unit,
    onClearTerminal: () -> Unit,
    onToggleAutoBump: (Boolean) -> Unit,
    onGenerateKeystore: () -> Unit,
    onExportKeystoreUri: (Uri) -> Unit,
    onReinstallRecord: (BuildRecordEntity) -> Unit,
    onDeleteRecord: (BuildRecordEntity) -> Unit
) {
    var newFileName by remember { mutableStateOf("sandbox_test.py") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dev_studio_tab_content_files"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NeuralCard(modifier = Modifier.testTag("dev_studio_workspace_card")) {
                SectionHeader(
                    title = "Workspace Files (${engineState.workspaceFiles.size})",
                    subtitle = engineState.workspacePath
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newFileName,
                        onValueChange = { newFileName = it },
                        label = { Text("New file path (e.g. app.py)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dev_studio_new_file_input")
                    )
                    Button(
                        onClick = {
                            onCreateFile(
                                newFileName,
                                "# Created inside Teena Dev Studio sandbox\nprint('Hello from Teena Dev Studio')\n"
                            )
                        },
                        enabled = newFileName.isNotBlank(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dev_studio_create_file_btn")
                    ) {
                        Text("Create")
                    }
                }

                if (engineState.workspaceFiles.isEmpty()) {
                    Text(
                        text = "Workspace empty yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    engineState.workspaceFiles.take(25).forEach { node ->
                        val isSelected = node.relativePath == engineState.selectedFilePath
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !node.isDirectory) {
                                    onOpenFileInCode(node.relativePath)
                                }
                                .padding(vertical = 4.dp)
                                .testTag("dev_studio_workspace_file_${node.name}"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (node.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                                contentDescription = null,
                                tint = if (isSelected) NeuralMint else if (node.isDirectory) StatusAmber else NeuralCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = node.relativePath,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) NeuralMint else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (node.isDirectory) "DIR" else DevStudioEngine.formatBytes(node.sizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!node.isDirectory) {
                                IconButton(
                                    onClick = { onDeleteFile(node.relativePath) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete ${node.name}",
                                        tint = StatusCrimson.copy(alpha = 0.85f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            DevStudioTerminalCard(
                isCommandRunning = engineState.isCommandRunning,
                history = engineState.terminalHistory,
                onRunCommand = onRunTerminalCommand,
                onClearHistory = onClearTerminal
            )
        }

        item {
            DevStudioKeystoreAndBuildHistorySection(
                buildState = apkBuildState,
                settings = settings,
                builds = buildRecords,
                onToggleAutoBump = onToggleAutoBump,
                onGenerateKeystore = onGenerateKeystore,
                onExportKeystoreUri = onExportKeystoreUri,
                onReinstallRecord = onReinstallRecord,
                onDeleteRecord = onDeleteRecord
            )
        }
    }
}

@Composable
fun DevStudioEngineSettingsSheetContent(
    state: DevStudioEngineState,
    apkBuildState: DevApkBuildUiState,
    settings: TeenaSettings,
    emergencyStopped: Boolean,
    onInstallRootfs: (String, String) -> Unit,
    onAutoRepair: () -> Unit,
    onKillAll: () -> Unit,
    onUninstallRootfs: () -> Unit,
    onRefreshStatus: () -> Unit,
    onToggleBridge: () -> Unit,
    onPingBridge: () -> Unit,
    onBuildApk: () -> Unit,
    onCancelBuild: () -> Unit,
    onSelectMode: (DevBuildMode) -> Unit,
    onSelectBuildType: (DevBuildType) -> Unit,
    onSaveGitHubConfig: (String, String, Boolean, String) -> Unit,
    onTestGitHubToken: (String) -> Unit
) {
    var showCustomMirror by remember { mutableStateOf(false) }
    var customUrl by remember { mutableStateOf("") }
    var customSha256 by remember { mutableStateOf("") }

    val isWorking = state.phase in setOf(
        DevStudioPhase.CHECKING_PREREQUISITES,
        DevStudioPhase.DOWNLOADING,
        DevStudioPhase.VERIFYING_SHA256,
        DevStudioPhase.EXTRACTING,
        DevStudioPhase.REPAIRING
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dev_studio_settings_sheet_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DevStudioApkToolbarCard(
                buildState = apkBuildState,
                settings = settings,
                emergencyStopped = emergencyStopped,
                onBuildApk = onBuildApk,
                onCancelBuild = onCancelBuild,
                onSelectMode = onSelectMode,
                onSelectBuildType = onSelectBuildType,
                onSaveGitHubConfig = onSaveGitHubConfig,
                onTestGitHubToken = onTestGitHubToken
            )
        }

        item {
            NeuralCard(
                borderColor = when (state.phase) {
                    DevStudioPhase.READY -> NeuralMint.copy(alpha = 0.7f)
                    DevStudioPhase.ERROR -> StatusCrimson.copy(alpha = 0.75f)
                    else -> NeuralCyan.copy(alpha = 0.55f)
                }
            ) {
                SectionHeader(
                    title = "Linux Sandbox Engine",
                    subtitle = "${state.engineVersion} • On-demand rootfs",
                    trailing = { StatusPill(state.statusLabel) }
                )
                if (isWorking || state.progress.percent in 1..99) {
                    LinearProgressIndicator(
                        progress = { (state.progress.percent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = NeuralCyan
                    )
                }
                Text(
                    text = state.progress.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.progress.lastError != null) StatusCrimson else MaterialTheme.colorScheme.onSurface
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onInstallRootfs(customUrl, customSha256) },
                        enabled = !isWorking && !emergencyStopped && state.abi.isSupported && state.storage.hasEnoughSpace,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("dev_studio_install_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (state.rootfsInstalled) "Reinstall" else "Install", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onAutoRepair,
                        enabled = !isWorking,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("dev_studio_repair_btn")
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Repair", maxLines = 1)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onKillAll,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusCrimson),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("dev_studio_kill_btn")
                    ) {
                        Icon(Icons.Default.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Kill (${state.activeProcesses.size})", maxLines = 1)
                    }
                    if (state.rootfsInstalled) {
                        OutlinedButton(
                            onClick = onUninstallRootfs,
                            enabled = !isWorking,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("dev_studio_uninstall_btn")
                        ) { Text("Remove", maxLines = 1) }
                    } else {
                        OutlinedButton(
                            onClick = onRefreshStatus,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("dev_studio_refresh_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Refresh", maxLines = 1)
                        }
                    }
                }
                TextButton(onClick = { showCustomMirror = !showCustomMirror }) {
                    Text(if (showCustomMirror) "Hide Custom Rootfs URL" else "Custom Rootfs Mirror (Optional)")
                }
                AnimatedVisibility(visible = showCustomMirror) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customUrl,
                            onValueChange = { customUrl = it },
                            label = { Text("Custom .tar.gz URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = customSha256,
                            onValueChange = { customSha256 = it },
                            label = { Text("Expected SHA-256 Hex (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item {
            NeuralCard(modifier = Modifier.testTag("dev_studio_env_card")) {
                SectionHeader(
                    title = "Runtime & Binaries",
                    subtitle = "ABI: ${state.abi.primaryAbi} • Free: ${state.storage.formattedAvailable}",
                    trailing = {
                        StatusPill(
                            if (state.nativeBinaries.hasProot) "BUNDLED" else "SANDBOX_FALLBACK",
                            modifier = Modifier.testTag("dev_studio_proot_pill")
                        )
                    }
                )
                Text(
                    text = state.nativeBinaries.fallbackModeReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            NeuralCard(modifier = Modifier.testTag("dev_studio_bridge_card")) {
                SectionHeader(
                    title = if (state.bridgeStatus.isRunning) "Bridge 127.0.0.1:${state.bridgeStatus.port}" else "IDE Socket Bridge",
                    subtitle = state.bridgeStatus.lastResponse,
                    trailing = {
                        StatusPill(
                            if (state.bridgeStatus.isRunning) "LISTENING" else "STOPPED",
                            modifier = Modifier.testTag("dev_studio_bridge_pill")
                        )
                    }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onToggleBridge,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("dev_studio_bridge_toggle_btn")
                    ) {
                        Icon(Icons.Default.Lan, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (state.bridgeStatus.isRunning) "Stop Bridge" else "Start Bridge", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onPingBridge,
                        enabled = state.bridgeStatus.isRunning,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("dev_studio_bridge_ping_btn")
                    ) {
                        Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Ping", maxLines = 1)
                    }
                }
            }
        }

        if (state.logs.isNotEmpty()) {
            item {
                Text(
                    text = "Engine Logs (last 10):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(state.logs.takeLast(10).reversed()) { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun DevStudioSandboxedWebView(
    htmlSource: String,
    reloadNonce: Int,
    onConsoleMessage: (level: String, message: String, line: Int) -> Unit = { _, _, _ -> }
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
            }
            webViewRef = null
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            runCatching {
                WebView(ctx).apply {
                    settings.apply {
                        javaScriptEnabled = true
                        allowFileAccess = false
                        allowContentAccess = false
                        domStorageEnabled = false
                        databaseEnabled = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                            val msg = consoleMessage ?: return false
                            val lvl = msg.messageLevel()?.name ?: "LOG"
                            if (lvl == "ERROR" || lvl == "WARNING") {
                                onConsoleMessage(lvl, msg.message().orEmpty(), msg.lineNumber())
                            }
                            return super.onConsoleMessage(consoleMessage)
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val scheme = request?.url?.scheme?.lowercase().orEmpty()
                            return scheme != "https" && scheme != "about" && scheme != "data"
                        }

                        override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                            val uri = url?.let { runCatching { Uri.parse(it) }.getOrNull() }
                            val scheme = uri?.scheme?.lowercase().orEmpty()
                            return scheme != "https" && scheme != "about" && scheme != "data"
                        }
                    }
                    webViewRef = this
                }
            }.getOrElse {
                WebView(ctx)
            }
        },
        update = { wv ->
            runCatching {
                val safeHtml = WebsiteForgeEngine.sanitizePreviewHtml(htmlSource)
                val tagMarker = "${safeHtml.hashCode()}:$reloadNonce"
                if (wv.tag != tagMarker) {
                    wv.tag = tagMarker
                    wv.loadDataWithBaseURL(
                        "https://teena-dev-studio.local/",
                        safeHtml,
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            }
        }
    )
}
