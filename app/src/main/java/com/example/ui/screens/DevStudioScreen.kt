package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.GeminiRepository
import com.example.system.DevStudioEngine
import com.example.system.DevStudioExportAndDiff
import com.example.ui.theme.NeuralCyan
import com.example.ui.theme.NeuralMint
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.viewmodel.DevStudioDestination
import com.example.ui.viewmodel.DevStudioProjectSheet
import com.example.ui.viewmodel.DevStudioProjectTab
import com.example.ui.viewmodel.DevStudioProjectType
import com.example.ui.viewmodel.TeenaViewModel

@Composable
fun DevStudioScreen(viewModel: TeenaViewModel) {
    val shellState by viewModel.devStudioShell.collectAsStateWithLifecycle()
    val state by viewModel.devStudioState.collectAsStateWithLifecycle()
    val emergencyStopped by viewModel.isEmergencyStopped.collectAsStateWithLifecycle()
    val hasActiveWork by viewModel.hasActiveWork.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val modelCache by viewModel.geminiModelCache.collectAsStateWithLifecycle()
    val routerDecision by viewModel.devStudioRouterDecision.collectAsStateWithLifecycle()
    val aiReply by viewModel.devStudioAiReply.collectAsStateWithLifecycle()
    val aiError by viewModel.devStudioAiError.collectAsStateWithLifecycle()
    val isAiBusy by viewModel.isDevStudioAiBusy.collectAsStateWithLifecycle()
    val lastAiPrompt by viewModel.devStudioLastPrompt.collectAsStateWithLifecycle()
    val apkBuildState by viewModel.devApkBuildState.collectAsStateWithLifecycle()
    val buildRecords by viewModel.buildRecords.collectAsStateWithLifecycle()
    val doctorFixes by viewModel.errorDoctorFixes.collectAsStateWithLifecycle()

    val activeGeminiModel = GeminiRepository.normalizeModelId(settings.geminiTextModel)

    LaunchedEffect(Unit) {
        viewModel.refreshDevStudioStatus()
        viewModel.refreshDevApkStatus()
    }

    BackHandler(
        enabled = shellState.destination != DevStudioDestination.HOME ||
            shellState.activeSheet != DevStudioProjectSheet.NONE
    ) {
        viewModel.handleDevStudioBack()
    }

    when (shellState.destination) {
        DevStudioDestination.HOME -> {
            DevStudioHomeScreen(
                shellState = shellState,
                engineState = state,
                activeModelId = activeGeminiModel,
                apkBuildActive = apkBuildState.isActive,
                onOpenNewBuildModal = { viewModel.openNewDevStudioProjectModal("build") },
                onOpenPlayground = { viewModel.openDevStudioPlayground() },
                onOpenGallery = { viewModel.openDevStudioDestination(DevStudioDestination.GALLERY) },
                onOpenMyProjects = { viewModel.openDevStudioDestination(DevStudioDestination.MY_PROJECTS) },
                onResumeProject = { id -> viewModel.openDevStudioProject(id, DevStudioProjectTab.CHAT) },
                onBuildApk = {
                    viewModel.openDevStudioProject(shellState.activeProjectId, DevStudioProjectTab.PREVIEW)
                    viewModel.startDevApkBuild()
                },
                onOpenModelPicker = { viewModel.openDevStudioSheet(DevStudioProjectSheet.MODEL_PICKER) },
                onOpenEngineSettings = { viewModel.openDevStudioSheet(DevStudioProjectSheet.SETTINGS) }
            )
        }

        DevStudioDestination.GALLERY -> {
            DevStudioGalleryView(
                starters = remember { viewModel.devWorkspaceCoordinator.starterGalleryItems() },
                onBackHome = { viewModel.openDevStudioDestination(DevStudioDestination.HOME) },
                onOpenStarter = { starter -> viewModel.openDevStudioGalleryStarter(starter) }
            )
        }

        DevStudioDestination.MY_PROJECTS -> {
            DevStudioMyProjectsView(
                shellState = shellState,
                onBackHome = { viewModel.openDevStudioDestination(DevStudioDestination.HOME) },
                onNewProjectClick = { viewModel.openNewDevStudioProjectModal("projects") },
                onSearchChange = { viewModel.updateDevStudioProjectSearch(it) },
                onOpenProject = { id, tab -> viewModel.openDevStudioProject(id, tab) },
                onRenameProject = { id, name -> viewModel.renameDevStudioProject(id, name) },
                onDeleteProject = { id -> viewModel.deleteDevStudioProject(id) }
            )
        }

        DevStudioDestination.PROJECT -> {
            DevStudioProjectShell(
                projectTitle = shellState.activeProject.name,
                projectTypeBadge = shellState.activeProject.type.badge,
                activeTab = shellState.activeTab,
                activeModelId = activeGeminiModel,
                isBuildingApk = apkBuildState.isActive,
                buildElapsedSec = apkBuildState.elapsedSeconds,
                emergencyStopped = emergencyStopped,
                hasActiveWork = hasActiveWork,
                onBack = { viewModel.openDevStudioDestination(DevStudioDestination.HOME) },
                onSelectTab = { viewModel.openDevStudioProjectTab(it) },
                onRun = { viewModel.runCurrentDevStudioProject() },
                onBuildApk = {
                    viewModel.openDevStudioProjectTab(DevStudioProjectTab.PREVIEW)
                    viewModel.startDevApkBuild()
                },
                onCancelBuild = { viewModel.cancelDevApkBuild() },
                onEmergencyStop = { viewModel.stopAllActiveRequestsAndResetUi() },
                onEmergencyResume = { viewModel.resumeFromEmergencyStop() },
                onOpenModelPicker = { viewModel.openDevStudioSheet(DevStudioProjectSheet.MODEL_PICKER) },
                onOpenVersions = { viewModel.openDevStudioSheet(DevStudioProjectSheet.VERSIONS) },
                onOpenExport = { viewModel.openDevStudioSheet(DevStudioProjectSheet.EXPORT) },
                onOpenSettings = { viewModel.openDevStudioSheet(DevStudioProjectSheet.SETTINGS) }
            ) {
                when (shellState.activeTab) {
                    DevStudioProjectTab.CHAT -> DevStudioProjectChatTab(
                        shellState = shellState,
                        engineState = state,
                        activeGeminiModel = activeGeminiModel,
                        settings = settings,
                        routerDecision = routerDecision,
                        aiReply = aiReply,
                        aiError = aiError,
                        isAiBusy = isAiBusy,
                        hasLastPrompt = lastAiPrompt.isNotBlank(),
                        emergencyStopped = emergencyStopped,
                        onCycleStrategy = { viewModel.cycleRoutingCostStrategy() },
                        onGenerateCode = { prompt, target -> viewModel.generateDevStudioCodeWithRouter(prompt, target) },
                        onRetry = { viewModel.retryDevStudioAi() },
                        onApplyCodeToFile = { target -> viewModel.applyDevStudioAiCodeToFile(target) },
                        onToggleAutoPreview = { viewModel.toggleDevStudioAutoPreview() },
                        onUpdatePlaygroundSystemPrompt = { viewModel.updateDevStudioPlaygroundSystemPrompt(it) },
                        onSetPlaygroundTemperature = { viewModel.setDevStudioPlaygroundTemperature(it) },
                        onAttachBitmap = { bmp, label -> viewModel.attachDevStudioBitmap(bmp, label) },
                        onAttachUri = { uri, label -> viewModel.attachDevStudioUri(uri, label) },
                        onClearAttachment = { viewModel.clearDevStudioAttachment() },
                        onClearConversation = { viewModel.clearDevStudioConversation() },
                        onOpenPreviewTab = { viewModel.openDevStudioProjectTab(DevStudioProjectTab.PREVIEW) },
                        onOpenCodeTab = { viewModel.openDevStudioProjectTab(DevStudioProjectTab.CODE) }
                    )

                    DevStudioProjectTab.PREVIEW -> DevStudioProjectPreviewTab(
                        shellState = shellState,
                        engineState = state,
                        apkBuildState = apkBuildState,
                        doctorFixes = doctorFixes,
                        isAiBusy = isAiBusy,
                        aiError = aiError,
                        hasLastPrompt = lastAiPrompt.isNotBlank(),
                        emergencyStopped = emergencyStopped,
                        onRunProject = { viewModel.runCurrentDevStudioProject() },
                        onQuickEditPrompt = { prompt, target -> viewModel.generateDevStudioCodeWithRouter(prompt, target) },
                        onRetryAi = { viewModel.retryDevStudioAi() },
                        onBuildApk = { viewModel.startDevApkBuild() },
                        onCancelBuild = { viewModel.cancelDevApkBuild() },
                        onInstallApk = { viewModel.installBuiltDevApk() },
                        onShareApk = { viewModel.shareBuiltDevApk() },
                        onOpenUnknownAppsSettings = { viewModel.openUnknownAppsInstallSettings() },
                        onAskGeminiDoctor = { viewModel.askGeminiForErrorDoctorFix() },
                        onApplyDoctorPatchAndRebuild = { viewModel.applyErrorDoctorPatchAndRebuild() },
                        onSwitchToCloudBuild = { viewModel.selectDevBuildMode(com.example.system.DevBuildMode.CLOUD_GITHUB) },
                        onWebConsoleMessage = { lvl, msg, line -> viewModel.recordDevStudioWebConsole(lvl, msg, line) },
                        onClearWebConsole = { viewModel.clearDevStudioWebConsole() },
                        onOpenChatTab = { viewModel.openDevStudioProjectTab(DevStudioProjectTab.CHAT) },
                        onOpenCodeTab = { viewModel.openDevStudioProjectTab(DevStudioProjectTab.CODE) }
                    )

                    DevStudioProjectTab.CODE -> DevStudioProjectCodeTab(
                        engineState = state,
                        onOpenFile = { path -> viewModel.openDevStudioFile(path) },
                        onSaveFile = { path, content -> viewModel.saveDevStudioFile(path, content) },
                        onRunPreview = { viewModel.runCurrentDevStudioProject() },
                        onOpenFilesTab = { viewModel.openDevStudioProjectTab(DevStudioProjectTab.FILES) }
                    )

                    DevStudioProjectTab.FILES -> DevStudioProjectFilesTab(
                        engineState = state,
                        apkBuildState = apkBuildState,
                        settings = settings,
                        buildRecords = buildRecords,
                        onCreateFile = { name, content -> viewModel.createDevStudioStarterFile(name, content) },
                        onOpenFileInCode = { path ->
                            viewModel.openDevStudioFile(path)
                            viewModel.openDevStudioProjectTab(DevStudioProjectTab.CODE)
                        },
                        onDeleteFile = { path -> viewModel.deleteDevStudioFile(path) },
                        onRunTerminalCommand = { cmd -> viewModel.runDevStudioTerminalCommand(cmd) },
                        onClearTerminal = { viewModel.clearDevStudioTerminal() },
                        onToggleAutoBump = { viewModel.setDevAutoBumpVersion(it) },
                        onGenerateKeystore = { viewModel.generateOrVerifyDevKeystore() },
                        onExportKeystoreUri = { uri -> viewModel.exportDevKeystoreToUri(uri) },
                        onReinstallRecord = { rec -> viewModel.reinstallFromBuildRecord(rec) },
                        onDeleteRecord = { rec -> viewModel.deleteBuildRecord(rec) }
                    )
                }
            }
        }
    }

    // --- Modals & Overflow Sheets ---
    when (shellState.activeSheet) {
        DevStudioProjectSheet.NEW_PROJECT -> {
            NewProjectOneQuestionModal(
                onDismiss = { viewModel.openDevStudioSheet(DevStudioProjectSheet.NONE) },
                onCreate = { name, type -> viewModel.createDevStudioProject(name, type) }
            )
        }

        DevStudioProjectSheet.MODEL_PICKER -> {
            DevStudioModelPickerModal(
                activeModel = activeGeminiModel,
                cachedModels = modelCache.filter { it.supportsGenerateContent }.map { it.modelId to it.probeStatus },
                isRefreshing = shellState.isRefreshingModels,
                statusMessage = shellState.modelRefreshMessage,
                onRefresh = { viewModel.refreshDevStudioModels() },
                onSelectModel = { viewModel.selectDevStudioModel(it) },
                onDismiss = { viewModel.openDevStudioSheet(DevStudioProjectSheet.NONE) }
            )
        }

        DevStudioProjectSheet.VERSIONS -> {
            val versions = shellState.activeVersions
            var expandedDiffId by remember { mutableStateOf<String?>(null) }
            AlertDialog(
                onDismissRequest = { viewModel.openDevStudioSheet(DevStudioProjectSheet.NONE) },
                title = { Text("Versions — ${shellState.activeProject.name}") },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${versions.size} snapshot(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeuralCyan
                            )
                            FilledTonalButton(
                                onClick = { viewModel.saveDevStudioManualCheckpoint() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dev_studio_save_checkpoint_btn")
                            ) {
                                Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Save Checkpoint", maxLines = 1)
                            }
                        }

                        if (versions.isEmpty()) {
                            Text(
                                text = "Abhi koi version save nahi hua hai. Chat, Code Save, ya Save Checkpoint se snapshot banayein.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            versions.forEach { ver ->
                                val isDiffOpen = expandedDiffId == ver.versionId
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = ObsidianCard,
                                    border = BorderStroke(1.dp, NeuralCyan.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "v${ver.versionNumber} • ${ver.modelUsed}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = NeuralMint,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                TextButton(
                                                    onClick = {
                                                        expandedDiffId = if (isDiffOpen) null else ver.versionId
                                                    },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("dev_studio_version_diff_btn_${ver.versionNumber}")
                                                ) {
                                                    Text(if (isDiffOpen) "Hide Diff" else "Diff", maxLines = 1)
                                                }
                                                OutlinedButton(
                                                    onClick = { viewModel.restoreDevStudioVersion(ver.versionId) },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("dev_studio_version_restore_${ver.versionNumber}")
                                                ) {
                                                    Text("Restore", maxLines = 1)
                                                }
                                            }
                                        }
                                        Text(
                                            text = ver.promptSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = ver.changedFiles.joinToString(", "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (isDiffOpen) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(
                                                        MaterialTheme.colorScheme.surfaceContainerLowest,
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .padding(8.dp)
                                                    .testTag("dev_studio_version_diff_box_${ver.versionNumber}"),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                ver.fileSnapshots.take(3).forEach { snap ->
                                                    val diff = remember(ver.versionId, snap.relativePath) {
                                                        DevStudioExportAndDiff.computeLineDiff(
                                                            snap.previousContent,
                                                            snap.newContent,
                                                            maxDisplayLines = 18
                                                        )
                                                    }
                                                    Text(
                                                        text = "${snap.relativePath} (+${diff.addedCount} / -${diff.removedCount})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = NeuralCyan,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    diff.lines.forEach { dLine ->
                                                        Text(
                                                            text = "${dLine.marker} ${dLine.text}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontFamily = FontFamily.Monospace,
                                                            color = when (dLine.marker) {
                                                                '+' -> NeuralMint
                                                                '-' -> StatusCrimson
                                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                            },
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.openDevStudioSheet(DevStudioProjectSheet.NONE) }) {
                        Text("Close")
                    }
                },
                modifier = Modifier.testTag("dev_studio_versions_modal")
            )
        }

        DevStudioProjectSheet.EXPORT -> {
            val zipExportLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/zip")
            ) { uri ->
                if (uri != null) {
                    viewModel.saveDevStudioZipToUri(uri)
                }
            }
            val lastZip = shellState.lastZipExport
            AlertDialog(
                onDismissRequest = { viewModel.openDevStudioSheet(DevStudioProjectSheet.NONE) },
                title = { Text("Export & GitHub Build") },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 460.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeuralCard(
                            borderColor = NeuralMint.copy(alpha = 0.55f),
                            modifier = Modifier.testTag("dev_studio_zip_export_card")
                        ) {
                            SectionHeader(
                                title = "Project ZIP Export",
                                subtitle = "Pack ${shellState.activeProject.name} into a portable .zip"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.exportDevStudioProjectZip() },
                                    enabled = !shellState.isExportingZip,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("dev_studio_export_zip_btn")
                                ) {
                                    Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text(if (shellState.isExportingZip) "Packing..." else "Export ZIP", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val suggested = lastZip?.fileName
                                            ?: "${shellState.activeProject.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "project" }}.zip"
                                        zipExportLauncher.launch(suggested)
                                    },
                                    enabled = !shellState.isExportingZip,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("dev_studio_save_zip_uri_btn")
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Save", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.shareDevStudioZip() },
                                    enabled = lastZip != null && !shellState.isExportingZip,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("dev_studio_share_zip_btn")
                                ) {
                                    Icon(Icons.Default.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Share", maxLines = 1)
                                }
                            }
                            if (lastZip != null) {
                                Text(
                                    text = "${lastZip.fileName} • ${lastZip.includedFilesCount} file(s) • ${DevStudioEngine.formatBytes(lastZip.sizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeuralMint,
                                    modifier = Modifier.testTag("dev_studio_zip_export_status")
                                )
                            } else if (!shellState.zipExportError.isNullOrBlank()) {
                                Text(
                                    text = shellState.zipExportError.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusCrimson
                                )
                            }
                        }

                        DevStudioApkToolbarCard(
                            buildState = apkBuildState,
                            settings = settings,
                            emergencyStopped = emergencyStopped,
                            onBuildApk = {
                                viewModel.openDevStudioSheet(DevStudioProjectSheet.NONE)
                                viewModel.openDevStudioProject(shellState.activeProjectId, DevStudioProjectTab.PREVIEW)
                                viewModel.startDevApkBuild()
                            },
                            onCancelBuild = { viewModel.cancelDevApkBuild() },
                            onSelectMode = { viewModel.selectDevBuildMode(it) },
                            onSelectBuildType = { viewModel.selectDevBuildType(it) },
                            onSaveGitHubConfig = { owner, repo, priv, token ->
                                viewModel.saveDevGitHubConfig(owner, repo, priv, token)
                            },
                            onTestGitHubToken = { draft -> viewModel.testDevGitHubToken(draft) }
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.openDevStudioSheet(DevStudioProjectSheet.NONE) }) {
                        Text("Done")
                    }
                },
                modifier = Modifier.testTag("dev_studio_export_modal")
            )
        }

        DevStudioProjectSheet.SETTINGS -> {
            AlertDialog(
                onDismissRequest = { viewModel.openDevStudioSheet(DevStudioProjectSheet.NONE) },
                title = { Text("Dev Studio Settings & Engine") },
                text = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 460.dp)
                    ) {
                        DevStudioEngineSettingsSheetContent(
                            state = state,
                            apkBuildState = apkBuildState,
                            settings = settings,
                            emergencyStopped = emergencyStopped,
                            onInstallRootfs = { url, sha -> viewModel.installDevStudioEngine(url, sha) },
                            onAutoRepair = { viewModel.autoRepairDevStudio() },
                            onKillAll = { viewModel.killAllDevStudioProcesses() },
                            onUninstallRootfs = { viewModel.uninstallDevStudioRootfs() },
                            onRefreshStatus = { viewModel.refreshDevStudioStatus() },
                            onToggleBridge = {
                                if (state.bridgeStatus.isRunning) viewModel.stopDevStudioBridge()
                                else viewModel.startDevStudioBridge()
                            },
                            onPingBridge = { viewModel.pingDevStudioBridge() },
                            onBuildApk = {
                                viewModel.openDevStudioSheet(DevStudioProjectSheet.NONE)
                                viewModel.openDevStudioProject(shellState.activeProjectId, DevStudioProjectTab.PREVIEW)
                                viewModel.startDevApkBuild()
                            },
                            onCancelBuild = { viewModel.cancelDevApkBuild() },
                            onSelectMode = { viewModel.selectDevBuildMode(it) },
                            onSelectBuildType = { viewModel.selectDevBuildType(it) },
                            onSaveGitHubConfig = { owner, repo, priv, token ->
                                viewModel.saveDevGitHubConfig(owner, repo, priv, token)
                            },
                            onTestGitHubToken = { draft -> viewModel.testDevGitHubToken(draft) }
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.openDevStudioSheet(DevStudioProjectSheet.NONE) }) {
                        Text("Close")
                    }
                },
                modifier = Modifier.testTag("dev_studio_settings_modal")
            )
        }

        DevStudioProjectSheet.NONE -> Unit
    }
}

@Composable
private fun DevStudioProjectShell(
    projectTitle: String,
    projectTypeBadge: String,
    activeTab: DevStudioProjectTab,
    activeModelId: String,
    isBuildingApk: Boolean,
    buildElapsedSec: Long,
    emergencyStopped: Boolean,
    hasActiveWork: Boolean,
    onBack: () -> Unit,
    onSelectTab: (DevStudioProjectTab) -> Unit,
    onRun: () -> Unit,
    onBuildApk: () -> Unit,
    onCancelBuild: () -> Unit,
    onEmergencyStop: () -> Unit,
    onEmergencyResume: () -> Unit,
    onOpenModelPicker: () -> Unit,
    onOpenVersions: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenSettings: () -> Unit,
    content: @Composable () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dev_studio_project_shell")
    ) {
        // Project Top Bar
        Surface(
            color = ObsidianSurface,
            tonalElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dev_studio_project_top_bar")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dev_studio_project_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Studio Home")
                    }

                    Text(
                        text = projectTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dev_studio_project_title")
                    )

                    StatusPill(projectTypeBadge)

                    if (emergencyStopped) {
                        Button(
                            onClick = onEmergencyResume,
                            colors = ButtonDefaults.buttonColors(containerColor = NeuralMint, contentColor = Color.Black),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("emergency_stop_btn")
                        ) {
                            Text("RESUME", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    } else if (hasActiveWork) {
                        Button(
                            onClick = onEmergencyStop,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("emergency_stop_btn")
                        ) {
                            Icon(Icons.Default.StopCircle, contentDescription = "Stop Active Request", modifier = Modifier.size(14.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("STOP", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dev_studio_more_menu_btn")
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Project menu")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Versions") },
                                leadingIcon = { Icon(Icons.Default.History, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenVersions()
                                },
                                modifier = Modifier.testTag("dev_studio_menu_versions")
                            )
                            DropdownMenuItem(
                                text = { Text("Export") },
                                leadingIcon = { Icon(Icons.Default.IosShare, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenExport()
                                },
                                modifier = Modifier.testTag("dev_studio_menu_export")
                            )
                            DropdownMenuItem(
                                text = { Text("Settings") },
                                leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenSettings()
                                },
                                modifier = Modifier.testTag("dev_studio_menu_settings")
                            )
                        }
                    }
                }

                // Compact action row: Run | Build APK | Model Chip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onRun,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dev_studio_top_run_btn")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Run", maxLines = 1)
                    }

                    if (isBuildingApk) {
                        Button(
                            onClick = onCancelBuild,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dev_studio_build_cancel_btn")
                        ) {
                            Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Cancel (${buildElapsedSec}s)", maxLines = 1)
                        }
                    } else {
                        Button(
                            onClick = onBuildApk,
                            enabled = !emergencyStopped,
                            colors = ButtonDefaults.buttonColors(containerColor = NeuralCyan, contentColor = Color.Black),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dev_studio_build_apk_btn")
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Build APK", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    AssistChip(
                        onClick = onOpenModelPicker,
                        leadingIcon = {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp), tint = NeuralCyan)
                        },
                        label = { Text(activeModelId, maxLines = 1, softWrap = false) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dev_studio_model_chip")
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            content()
        }

        // Bottom Tabs: Chat | Preview | Code | Files
        NavigationBar(
            modifier = Modifier
                .navigationBarsPadding()
                .testTag("dev_studio_project_bottom_bar")
        ) {
            DevStudioProjectTab.entries.forEach { tab ->
                val icon = when (tab) {
                    DevStudioProjectTab.CHAT -> Icons.AutoMirrored.Filled.Chat
                    DevStudioProjectTab.PREVIEW -> Icons.Default.Visibility
                    DevStudioProjectTab.CODE -> Icons.Default.Code
                    DevStudioProjectTab.FILES -> Icons.Default.Folder
                }
                NavigationBarItem(
                    selected = activeTab == tab,
                    onClick = { onSelectTab(tab) },
                    icon = { Icon(icon, contentDescription = tab.label) },
                    label = { Text(tab.label, maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("dev_studio_tab_${tab.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun NewProjectOneQuestionModal(
    onDismiss: () -> Unit,
    onCreate: (name: String, type: DevStudioProjectType) -> Unit
) {
    var nameDraft by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New project", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dev_studio_new_project_modal"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Kis tarah ki app banani hai?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Project name (optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dev_studio_new_project_name_input")
                )

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, NeuralCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onCreate(nameDraft, DevStudioProjectType.WEB_APP) }
                        .minimumInteractiveComponentSize()
                        .testTag("dev_studio_new_project_web_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = NeuralCyan, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Web app", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NeuralCyan)
                            Text("HTML/CSS/JS • Turant live WebView preview", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, NeuralMint.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onCreate(nameDraft, DevStudioProjectType.ANDROID_APP) }
                        .minimumInteractiveComponentSize()
                        .testTag("dev_studio_new_project_android_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = NeuralMint, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Android app", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NeuralMint)
                            Text("Kotlin/Compose • Real cloud APK build", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun DevStudioModelPickerModal(
    activeModel: String,
    cachedModels: List<Pair<String, String>>,
    isRefreshing: Boolean,
    statusMessage: String?,
    onRefresh: () -> Unit,
    onSelectModel: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var customDraft by remember(activeModel) { mutableStateOf(activeModel) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Gemini Model", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dev_studio_model_picker_modal"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active: $activeModel",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeuralCyan,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onRefresh,
                        enabled = !isRefreshing,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (isRefreshing) "..." else "Refresh", maxLines = 1)
                    }
                }

                if (!statusMessage.isNullOrBlank()) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusAmber
                    )
                }

                if (cachedModels.isEmpty()) {
                    Text(
                        text = "Model list abhi empty hai. Refresh dabayein (key ke saath) ya custom model ID likhein.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(cachedModels.take(15)) { (modelId, probeStatus) ->
                            val isSelected = modelId == activeModel
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (isSelected) NeuralCyan.copy(alpha = 0.16f) else ObsidianCard,
                                border = BorderStroke(1.dp, if (isSelected) NeuralCyan else Color.Transparent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectModel(modelId) }
                                    .minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = modelId,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (probeStatus == "WORKING") {
                                        StatusPill("WORKING")
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = customDraft,
                    onValueChange = { customDraft = it },
                    label = { Text("Custom model ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (customDraft.isNotBlank()) onSelectModel(customDraft) },
                enabled = customDraft.isNotBlank()
            ) {
                Text("Use Model")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
