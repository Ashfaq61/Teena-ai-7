package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.net.Uri
import com.example.core.TeenaServiceContainer
import com.example.core.security.UntrustedContentSanitizer
import com.example.system.DevStudioBuilderEngine
import com.example.system.DevStudioConversationTurn
import com.example.system.DevStudioExportAndDiff
import com.example.system.DevStudioParsedFileChange
import com.example.system.DevStudioProjectVersion
import com.example.system.DevStudioWebConsoleEntry
import com.example.system.DevStudioZipExportResult
import com.example.system.SandboxFileNode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class DevStudioDestination {
    HOME,
    GALLERY,
    MY_PROJECTS,
    PROJECT
}

enum class DevStudioProjectTab(val label: String) {
    CHAT("Chat"),
    PREVIEW("Preview"),
    CODE("Code"),
    FILES("Files")
}

enum class DevStudioProjectType(val label: String, val badge: String) {
    WEB_APP("Web app", "WEB"),
    ANDROID_APP("Android app", "ANDROID"),
    PLAYGROUND("Playground", "CHAT")
}

enum class DevStudioProjectSheet {
    NONE,
    NEW_PROJECT,
    MODEL_PICKER,
    VERSIONS,
    EXPORT,
    SETTINGS
}

enum class DevStudioBuildStage(val label: String) {
    IDLE("Ready"),
    PLANNING("1. Planning"),
    GENERATING("2. Generating"),
    APPLYING("3. Saving & Preview"),
    READY("App Ready")
}

data class DevStudioProjectSummary(
    val id: String,
    val name: String,
    val type: DevStudioProjectType,
    val entryFile: String,
    val updatedAtMillis: Long,
    val subtitle: String,
    val folderPrefix: String = "",
    val isDefaultSandbox: Boolean = false
)

data class DevStudioGalleryStarter(
    val id: String,
    val title: String,
    val subtitle: String,
    val type: DevStudioProjectType,
    val starterPrompt: String,
    val starterFileName: String,
    val starterContent: String
)

data class DevStudioShellState(
    val destination: DevStudioDestination = DevStudioDestination.HOME,
    val activeTab: DevStudioProjectTab = DevStudioProjectTab.CHAT,
    val activeSheet: DevStudioProjectSheet = DevStudioProjectSheet.NONE,
    val newProjectOrigin: String = "build",
    val projects: List<DevStudioProjectSummary> = emptyList(),
    val activeProjectId: String = DEFAULT_SANDBOX_PROJECT_ID,
    val projectSearchQuery: String = "",
    val lastRunMessage: String = "",
    val activeWebHtmlContent: String = "",
    val isRefreshingModels: Boolean = false,
    val modelRefreshMessage: String? = null,
    val autoPreviewOnBuild: Boolean = true,
    val playgroundSystemPrompt: String = "",
    val playgroundTemperature: Float = 0.7f,
    val buildStage: DevStudioBuildStage = DevStudioBuildStage.IDLE,
    val livePlanBullets: List<String> = emptyList(),
    val streamingCharCount: Int = 0,
    val attachedBitmap: Bitmap? = null,
    val attachedImageLabel: String = "",
    val attachedFileName: String = "",
    val attachedFileSnippet: String = "",
    val conversationsByProject: Map<String, List<DevStudioConversationTurn>> = emptyMap(),
    val versionsByProject: Map<String, List<DevStudioProjectVersion>> = emptyMap(),
    val isExportingZip: Boolean = false,
    val lastZipExport: DevStudioZipExportResult? = null,
    val zipExportError: String? = null,
    val webConsoleLogs: List<DevStudioWebConsoleEntry> = emptyList()
) {
    val activeProject: DevStudioProjectSummary
        get() = projects.firstOrNull { it.id == activeProjectId }
            ?: projects.firstOrNull()
            ?: defaultSandboxSummary()

    val activeConversation: List<DevStudioConversationTurn>
        get() = conversationsByProject[activeProject.id].orEmpty()

    val activeVersions: List<DevStudioProjectVersion>
        get() = versionsByProject[activeProject.id].orEmpty()

    val inProject: Boolean
        get() = destination == DevStudioDestination.PROJECT

    companion object {
        const val DEFAULT_SANDBOX_PROJECT_ID = "sandbox_default"

        fun defaultSandboxSummary(): DevStudioProjectSummary = DevStudioProjectSummary(
            id = DEFAULT_SANDBOX_PROJECT_ID,
            name = "Active Sandbox",
            type = DevStudioProjectType.ANDROID_APP,
            entryFile = "hello_teena.py",
            updatedAtMillis = System.currentTimeMillis(),
            subtitle = "Default Dev Studio workspace & APK project",
            folderPrefix = "",
            isDefaultSandbox = true
        )
    }
}

class DevStudioWorkspaceCoordinator(
    private val container: TeenaServiceContainer,
    private val scope: CoroutineScope,
    private val onBanner: (String) -> Unit
) {
    private val devEngine = container.devStudioEngine

    private val _uiState = MutableStateFlow(
        DevStudioShellState(
            projects = loadProjectsIndex()
        )
    )
    val uiState: StateFlow<DevStudioShellState> = _uiState.asStateFlow()

    fun starterGalleryItems(): List<DevStudioGalleryStarter> = BUNDLED_STARTERS

    fun navigateTo(destination: DevStudioDestination) {
        _uiState.update { it.copy(destination = destination) }
    }

    fun navigateBackToHome(): Boolean {
        val cur = _uiState.value
        if (cur.activeSheet != DevStudioProjectSheet.NONE) {
            _uiState.update { it.copy(activeSheet = DevStudioProjectSheet.NONE) }
            return true
        }
        if (cur.destination != DevStudioDestination.HOME) {
            _uiState.update { it.copy(destination = DevStudioDestination.HOME) }
            return true
        }
        return false
    }

    fun selectProjectTab(tab: DevStudioProjectTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == DevStudioProjectTab.PREVIEW) {
            refreshWebPreviewIfNeeded()
        }
    }

    fun openSheet(sheet: DevStudioProjectSheet) {
        if (sheet == DevStudioProjectSheet.VERSIONS) {
            refreshVersionsForProject(_uiState.value.activeProject.id)
        }
        _uiState.update { it.copy(activeSheet = sheet) }
    }

    fun saveFileWithVersion(relativePath: String, content: String): Result<SandboxFileNode> {
        val project = _uiState.value.activeProject
        val verRes = DevStudioBuilderEngine.applyChangesWithImmutableVersion(
            workspaceRoot = devEngine.workspaceDirectory(),
            projectId = project.id,
            promptSummary = "Manual edit: $relativePath",
            modelUsed = "code-editor",
            changes = listOf(DevStudioParsedFileChange(relativePath, content)),
            devEngine = devEngine
        )
        return verRes.map { ver ->
            refreshVersionsForProject(project.id)
            refreshWebPreviewIfNeeded()
            val norm = devEngine.state.value.workspaceFiles.firstOrNull { it.relativePath == relativePath }
                ?: SandboxFileNode(
                    relativePath = relativePath,
                    name = File(relativePath).name,
                    isDirectory = false,
                    sizeBytes = content.toByteArray(Charsets.UTF_8).size.toLong(),
                    modifiedAtMillis = System.currentTimeMillis()
                )
            onBanner("Saved v${ver.versionNumber}: ${norm.relativePath}")
            norm
        }
    }

    fun saveManualCheckpoint(note: String = "Manual checkpoint") {
        val project = _uiState.value.activeProject
        val activeFile = devEngine.state.value.selectedFilePath.ifBlank { project.entryFile }
        if (activeFile.isBlank()) {
            onBanner("Open a file first to save a checkpoint.")
            return
        }
        val content = devEngine.readSandboxFile(activeFile).getOrElse {
            devEngine.state.value.selectedFileContent
        }
        DevStudioBuilderEngine.applyChangesWithImmutableVersion(
            workspaceRoot = devEngine.workspaceDirectory(),
            projectId = project.id,
            promptSummary = note.ifBlank { "Manual checkpoint" },
            modelUsed = "checkpoint",
            changes = listOf(DevStudioParsedFileChange(activeFile, content)),
            devEngine = devEngine
        ).onSuccess { ver ->
            refreshVersionsForProject(project.id)
            onBanner("Checkpoint v${ver.versionNumber} saved.")
        }.onFailure { err ->
            onBanner(err.localizedMessage ?: "Checkpoint failed")
        }
    }

    fun exportCurrentProjectZip() {
        val project = _uiState.value.activeProject
        scope.launch {
            _uiState.update { it.copy(isExportingZip = true, zipExportError = null) }
            val res = withContext(Dispatchers.IO) {
                DevStudioExportAndDiff.exportProjectToZip(
                    context = container.applicationContext,
                    workspaceRoot = devEngine.workspaceDirectory(),
                    project = project
                )
            }
            res.onSuccess { zipRes ->
                _uiState.update {
                    it.copy(
                        isExportingZip = false,
                        lastZipExport = zipRes,
                        zipExportError = null
                    )
                }
                onBanner("Exported ${zipRes.fileName} (${zipRes.includedFilesCount} files)")
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "ZIP export failed"
                _uiState.update { it.copy(isExportingZip = false, zipExportError = msg) }
                onBanner(msg)
            }
        }
    }

    fun saveExportedZipToUri(targetUri: Uri) {
        val project = _uiState.value.activeProject
        scope.launch {
            _uiState.update { it.copy(isExportingZip = true, zipExportError = null) }
            val zipRes = _uiState.value.lastZipExport ?: withContext(Dispatchers.IO) {
                DevStudioExportAndDiff.exportProjectToZip(
                    context = container.applicationContext,
                    workspaceRoot = devEngine.workspaceDirectory(),
                    project = project
                ).getOrNull()
            }
            if (zipRes == null) {
                _uiState.update { it.copy(isExportingZip = false, zipExportError = "Could not build project ZIP.") }
                return@launch
            }
            val copyRes = withContext(Dispatchers.IO) {
                DevStudioExportAndDiff.copyZipToUri(container.applicationContext, zipRes.zipFile, targetUri)
            }
            copyRes.onSuccess { bytes ->
                _uiState.update { it.copy(isExportingZip = false, lastZipExport = zipRes, zipExportError = null) }
                onBanner("Saved ${zipRes.fileName} (${bytes / 1024L} KB)")
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Unable to write ZIP to URI"
                _uiState.update { it.copy(isExportingZip = false, zipExportError = msg) }
                onBanner(msg)
            }
        }
    }

    fun shareExportedProjectZip() {
        val zipRes = _uiState.value.lastZipExport
        if (zipRes == null || !zipRes.zipFile.exists()) {
            onBanner("Tap Export ZIP first before sharing.")
            return
        }
        runCatching {
            val intent = DevStudioExportAndDiff.createShareZipIntent(container.applicationContext, zipRes.zipFile)
            container.applicationContext.startActivity(intent)
        }.onFailure { err ->
            onBanner(err.localizedMessage ?: "Unable to launch Share sheet")
        }
    }

    fun recordWebConsole(level: String, message: String, lineNumber: Int) {
        val clean = message.trim()
        if (clean.isBlank()) return
        _uiState.update { cur ->
            val existing = cur.webConsoleLogs
            val last = existing.lastOrNull()
            if (last != null && last.message == clean && last.lineNumber == lineNumber) {
                cur
            } else {
                val entry = DevStudioWebConsoleEntry(level = level, message = clean, lineNumber = lineNumber)
                cur.copy(webConsoleLogs = (existing + entry).takeLast(15))
            }
        }
    }

    fun clearWebConsole() {
        _uiState.update { it.copy(webConsoleLogs = emptyList()) }
    }

    fun renameProject(projectId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        val updated = _uiState.value.projects.map {
            if (it.id == projectId) it.copy(name = clean, updatedAtMillis = System.currentTimeMillis()) else it
        }
        saveProjectsIndex(updated)
        _uiState.update { it.copy(projects = updated) }
        onBanner("Renamed project to $clean")
    }

    fun deleteProject(projectId: String) {
        val target = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return
        if (target.isDefaultSandbox) {
            onBanner("Active Sandbox cannot be deleted.")
            return
        }
        val remaining = _uiState.value.projects.filterNot { it.id == projectId }
        val fallbackId = remaining.firstOrNull()?.id ?: DevStudioShellState.DEFAULT_SANDBOX_PROJECT_ID
        saveProjectsIndex(remaining)
        _uiState.update { cur ->
            cur.copy(
                projects = remaining,
                activeProjectId = if (cur.activeProjectId == projectId) fallbackId else cur.activeProjectId
            )
        }
        onBanner("Removed ${target.name} from My Projects")
    }

    fun toggleAutoPreviewOnBuild() {
        _uiState.update { it.copy(autoPreviewOnBuild = !it.autoPreviewOnBuild) }
    }

    fun updatePlaygroundSystemPrompt(prompt: String) {
        _uiState.update { it.copy(playgroundSystemPrompt = prompt) }
    }

    fun setPlaygroundTemperature(temperature: Float) {
        val clamped = temperature.coerceIn(0f, 2f)
        _uiState.update { it.copy(playgroundTemperature = clamped) }
    }

    fun attachBitmap(bitmap: Bitmap?, label: String) {
        _uiState.update {
            it.copy(
                attachedBitmap = bitmap,
                attachedImageLabel = if (bitmap != null) label else ""
            )
        }
        if (bitmap != null) onBanner("$label attached to Dev Studio")
    }

    fun attachUriDocument(uri: Uri, sourceLabel: String) {
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                container.documentEngine.readUriDocument(uri)
            }
            res.onSuccess { doc ->
                val firstImg = doc.renderedPages.firstOrNull()
                val text = doc.textContent.trim()
                val wrapped = if (text.isNotBlank()) {
                    UntrustedContentSanitizer.wrapAsUntrustedData(
                        source = "dev_studio:${doc.displayName}",
                        rawContent = text,
                        maxChars = 3500
                    )
                } else ""
                _uiState.update { cur ->
                    cur.copy(
                        attachedBitmap = firstImg ?: cur.attachedBitmap,
                        attachedImageLabel = if (firstImg != null) "$sourceLabel: ${doc.displayName}" else cur.attachedImageLabel,
                        attachedFileName = doc.displayName,
                        attachedFileSnippet = wrapped
                    )
                }
                onBanner("Attached ${doc.displayName}")
            }.onFailure { err ->
                onBanner(err.localizedMessage ?: "Attachment load failed")
            }
        }
    }

    fun clearAttachment() {
        _uiState.update {
            it.copy(
                attachedBitmap = null,
                attachedImageLabel = "",
                attachedFileName = "",
                attachedFileSnippet = ""
            )
        }
    }

    fun updateBuildPipelineProgress(
        stage: DevStudioBuildStage,
        bullets: List<String> = _uiState.value.livePlanBullets,
        charCount: Int = _uiState.value.streamingCharCount
    ) {
        _uiState.update {
            it.copy(
                buildStage = stage,
                livePlanBullets = bullets,
                streamingCharCount = charCount
            )
        }
    }

    fun resetBuildPipeline() {
        _uiState.update {
            it.copy(
                buildStage = DevStudioBuildStage.IDLE,
                livePlanBullets = emptyList(),
                streamingCharCount = 0
            )
        }
    }

    fun appendConversationTurn(projectId: String, turn: DevStudioConversationTurn) {
        _uiState.update { cur ->
            val updated = (cur.conversationsByProject[projectId].orEmpty() + turn).takeLast(30)
            cur.copy(conversationsByProject = cur.conversationsByProject + (projectId to updated))
        }
    }

    fun clearActiveConversation() {
        val pid = _uiState.value.activeProject.id
        _uiState.update { cur ->
            cur.copy(conversationsByProject = cur.conversationsByProject - pid)
        }
    }

    fun refreshVersionsForProject(projectId: String) {
        val list = DevStudioBuilderEngine.loadVersions(devEngine.workspaceDirectory(), projectId)
        _uiState.update { cur ->
            cur.copy(versionsByProject = cur.versionsByProject + (projectId to list))
        }
    }

    fun applyAiChangesWithVersion(
        project: DevStudioProjectSummary,
        promptSummary: String,
        modelUsed: String,
        rawReply: String,
        fallbackTargetFile: String,
        autoApply: Boolean
    ): Pair<DevStudioProjectVersion?, String> {
        if (!autoApply) {
            return null to DevStudioBuilderEngine.summarizeAssistantReplyForChat(rawReply, emptyList(), null)
        }
        val parsed = DevStudioBuilderEngine.parseGeneratedFilesFromAiReply(
            rawReply = rawReply,
            project = project,
            defaultTargetFile = fallbackTargetFile
        )
        if (parsed.isEmpty()) {
            return null to DevStudioBuilderEngine.summarizeAssistantReplyForChat(rawReply, emptyList(), null)
        }

        val version = DevStudioBuilderEngine.applyChangesWithImmutableVersion(
            workspaceRoot = devEngine.workspaceDirectory(),
            projectId = project.id,
            promptSummary = promptSummary,
            modelUsed = modelUsed,
            changes = parsed,
            devEngine = devEngine
        ).getOrElse { err ->
            onBanner("Version snapshot error: ${err.localizedMessage ?: "failed"}")
            return null to DevStudioBuilderEngine.summarizeAssistantReplyForChat(rawReply, emptyList(), null)
        }

        refreshVersionsForProject(project.id)
        if (project.type == DevStudioProjectType.WEB_APP) {
            val html = readProjectHtmlOrFallback(project)
            _uiState.update { cur ->
                cur.copy(
                    activeWebHtmlContent = html,
                    lastRunMessage = "v${version.versionNumber} built • Live preview updated.",
                    activeTab = if (cur.autoPreviewOnBuild) DevStudioProjectTab.PREVIEW else cur.activeTab
                )
            }
        } else {
            _uiState.update { cur ->
                cur.copy(lastRunMessage = "v${version.versionNumber} saved (${version.changedFiles.joinToString(", ")}).")
            }
        }
        val summary = DevStudioBuilderEngine.summarizeAssistantReplyForChat(
            rawReply = rawReply,
            appliedFiles = version.changedFiles,
            versionNumber = version.versionNumber
        )
        return version to summary
    }

    fun restoreVersion(versionId: String): Result<DevStudioProjectVersion> {
        val project = _uiState.value.activeProject
        val res = DevStudioBuilderEngine.restoreVersion(
            workspaceRoot = devEngine.workspaceDirectory(),
            projectId = project.id,
            versionId = versionId,
            devEngine = devEngine
        )
        res.onSuccess { restored ->
            refreshVersionsForProject(project.id)
            if (project.type == DevStudioProjectType.WEB_APP) {
                refreshWebPreviewIfNeeded()
            }
            _uiState.update { cur ->
                cur.copy(
                    lastRunMessage = "Restored snapshot into v${restored.versionNumber}.",
                    activeSheet = DevStudioProjectSheet.NONE
                )
            }
            onBanner("Restored into v${restored.versionNumber}")
        }.onFailure { err ->
            onBanner(err.localizedMessage ?: "Restore failed")
        }
        return res
    }

    fun openNewProjectModal(origin: String = "build") {
        _uiState.update {
            it.copy(
                newProjectOrigin = origin,
                activeSheet = DevStudioProjectSheet.NEW_PROJECT
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(projectSearchQuery = query) }
    }

    fun openPlayground() {
        val existing = _uiState.value.projects.firstOrNull { it.type == DevStudioProjectType.PLAYGROUND }
        if (existing != null) {
            openProject(existing.id, DevStudioProjectTab.CHAT)
            return
        }
        createProject(
            rawName = "AI Playground",
            type = DevStudioProjectType.PLAYGROUND,
            initialTab = DevStudioProjectTab.CHAT
        )
    }

    fun createProject(
        rawName: String,
        type: DevStudioProjectType,
        initialTab: DevStudioProjectTab = DevStudioProjectTab.CHAT,
        customEntryFile: String? = null,
        customContent: String? = null
    ) {
        val now = System.currentTimeMillis()
        val defaultName = when (type) {
            DevStudioProjectType.WEB_APP -> "Web App ${(_uiState.value.projects.count { it.type == DevStudioProjectType.WEB_APP } + 1)}"
            DevStudioProjectType.ANDROID_APP -> "Android App ${(_uiState.value.projects.count { it.type == DevStudioProjectType.ANDROID_APP } + 1)}"
            DevStudioProjectType.PLAYGROUND -> "AI Playground"
        }
        val cleanName = rawName.trim().ifBlank { defaultName }
        val slug = cleanName.lowercase()
            .replace(Regex("""[^a-z0-9]+"""), "_")
            .trim('_')
            .ifBlank { "project" }
            .take(28)
        val projectId = "proj_${slug}_${now % 100000}"

        val entryFile: String
        val starterContent: String
        val folderPrefix: String
        when (type) {
            DevStudioProjectType.WEB_APP -> {
                folderPrefix = "projects/$projectId"
                val relName = customEntryFile?.trim()?.ifBlank { "index.html" } ?: "index.html"
                entryFile = "$folderPrefix/$relName"
                starterContent = customContent ?: defaultWebStarterHtml(cleanName)
                devEngine.createSandboxFile(entryFile, starterContent)
            }
            DevStudioProjectType.ANDROID_APP -> {
                folderPrefix = ""
                val relName = customEntryFile?.trim()?.ifBlank { "app/src/main/java/MainActivity.kt" }
                    ?: "sandbox_test.py"
                entryFile = relName
                starterContent = customContent ?: defaultAndroidStarterNote(cleanName)
                if (customEntryFile != null && customContent != null) {
                    devEngine.createSandboxFile(entryFile, starterContent)
                } else {
                    devEngine.refreshStatusSnapshot()
                    val wsFiles = devEngine.state.value.workspaceFiles
                    val candidate = wsFiles.firstOrNull { !it.isDirectory }?.relativePath
                    if (candidate != null) {
                        devEngine.readSandboxFile(candidate)
                    }
                }
            }
            DevStudioProjectType.PLAYGROUND -> {
                folderPrefix = "playground"
                entryFile = customEntryFile ?: "playground/prompt_notes.md"
                starterContent = customContent ?: "# $cleanName\nTest prompts, tools, and system instructions.\n"
                devEngine.createSandboxFile(entryFile, starterContent)
            }
        }

        val summary = DevStudioProjectSummary(
            id = projectId,
            name = cleanName,
            type = type,
            entryFile = entryFile,
            updatedAtMillis = now,
            subtitle = when (type) {
                DevStudioProjectType.WEB_APP -> "HTML/CSS/JS live preview workspace"
                DevStudioProjectType.ANDROID_APP -> "Android Compose / Sandbox APK workspace"
                DevStudioProjectType.PLAYGROUND -> "Prompt & model experimentation"
            },
            folderPrefix = folderPrefix,
            isDefaultSandbox = false
        )

        val updatedList = (listOf(summary) + _uiState.value.projects.filterNot { it.id == projectId })
        saveProjectsIndex(updatedList)

        _uiState.update {
            it.copy(
                projects = updatedList,
                activeProjectId = summary.id,
                destination = DevStudioDestination.PROJECT,
                activeTab = initialTab,
                activeSheet = DevStudioProjectSheet.NONE,
                activeWebHtmlContent = if (type == DevStudioProjectType.WEB_APP) starterContent else it.activeWebHtmlContent,
                lastRunMessage = "$cleanName ready."
            )
        }
        onBanner("Opened ${summary.name} (${type.badge})")
    }

    fun openProject(
        projectId: String,
        initialTab: DevStudioProjectTab = DevStudioProjectTab.CHAT
    ) {
        val target = _uiState.value.projects.firstOrNull { it.id == projectId }
            ?: DevStudioShellState.defaultSandboxSummary()

        if (target.entryFile.isNotBlank()) {
            devEngine.readSandboxFile(target.entryFile)
        } else {
            devEngine.refreshStatusSnapshot()
        }

        val webHtml = if (target.type == DevStudioProjectType.WEB_APP) {
            readProjectHtmlOrFallback(target)
        } else {
            ""
        }

        val versions = DevStudioBuilderEngine.loadVersions(devEngine.workspaceDirectory(), target.id)

        _uiState.update {
            it.copy(
                activeProjectId = target.id,
                destination = DevStudioDestination.PROJECT,
                activeTab = initialTab,
                activeSheet = DevStudioProjectSheet.NONE,
                activeWebHtmlContent = webHtml,
                versionsByProject = it.versionsByProject + (target.id to versions),
                lastZipExport = null,
                zipExportError = null,
                webConsoleLogs = emptyList()
            )
        }
    }

    fun openGalleryStarter(starter: DevStudioGalleryStarter) {
        val targetTab = if (starter.type == DevStudioProjectType.WEB_APP) {
            DevStudioProjectTab.PREVIEW
        } else {
            DevStudioProjectTab.CHAT
        }
        createProject(
            rawName = starter.title,
            type = starter.type,
            initialTab = targetTab,
            customEntryFile = starter.starterFileName,
            customContent = starter.starterContent
        )
    }

    fun runCurrentProject() {
        val project = _uiState.value.activeProject
        devEngine.refreshStatusSnapshot()
        when (project.type) {
            DevStudioProjectType.WEB_APP -> {
                val html = readProjectHtmlOrFallback(project)
                _uiState.update {
                    it.copy(
                        activeTab = DevStudioProjectTab.PREVIEW,
                        activeWebHtmlContent = html,
                        webConsoleLogs = emptyList(),
                        lastRunMessage = "Live WebView rendered from ${project.entryFile}."
                    )
                }
            }
            DevStudioProjectType.ANDROID_APP -> {
                val engineState = devEngine.state.value
                val activeFile = engineState.selectedFilePath.ifBlank { project.entryFile }
                val message = "Project ready (${engineState.workspaceFiles.size} file(s), entry: $activeFile). Tap Build APK to compile cloud APK."
                _uiState.update {
                    it.copy(
                        activeTab = DevStudioProjectTab.PREVIEW,
                        lastRunMessage = message
                    )
                }
            }
            DevStudioProjectType.PLAYGROUND -> {
                _uiState.update {
                    it.copy(
                        activeTab = DevStudioProjectTab.CHAT,
                        lastRunMessage = "Playground ready on Chat tab."
                    )
                }
            }
        }
    }

    fun refreshWebPreviewIfNeeded() {
        val project = _uiState.value.activeProject
        if (project.type == DevStudioProjectType.WEB_APP) {
            val html = readProjectHtmlOrFallback(project)
            _uiState.update { it.copy(activeWebHtmlContent = html) }
        }
    }

    fun refreshModelsFromApi() {
        scope.launch {
            _uiState.update {
                it.copy(
                    isRefreshingModels = true,
                    modelRefreshMessage = "Fetching Gemini models from v1beta/models..."
                )
            }
            val result = withContext(Dispatchers.IO) {
                val (_, apiKey) = container.geminiRepository.resolvePrimarySlotAndKey()
                if (apiKey.isNullOrBlank()) {
                    return@withContext Result.failure<Int>(
                        IllegalStateException("Gemini API key set nahi hai — API Manager me key add karein.")
                    )
                }
                container.networkClients.modelRegistry.refreshAndCacheModels(apiKey)
                    .map { list -> list.count { it.supportsGenerateContent } }
            }
            result.onSuccess { count ->
                _uiState.update {
                    it.copy(
                        isRefreshingModels = false,
                        modelRefreshMessage = "Updated $count generateContent model(s) from Gemini API."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isRefreshingModels = false,
                        modelRefreshMessage = err.message ?: "Model list refresh failed."
                    )
                }
            }
        }
    }

    private fun readProjectHtmlOrFallback(project: DevStudioProjectSummary): String {
        val wsState = devEngine.state.value
        val activeFile = wsState.selectedFilePath
        if (activeFile.endsWith(".html", ignoreCase = true) && wsState.selectedFileContent.isNotBlank()) {
            return wsState.selectedFileContent
        }
        val entryText = devEngine.readSandboxFile(project.entryFile).getOrNull()
        if (!entryText.isNullOrBlank()) return entryText
        return defaultWebStarterHtml(project.name)
    }

    private fun projectsIndexFile(): File = File(devEngine.workspaceDirectory(), ".teena_studio_projects.json")

    private fun loadProjectsIndex(): List<DevStudioProjectSummary> {
        val defaultSandbox = DevStudioShellState.defaultSandboxSummary()
        val file = projectsIndexFile()
        if (!file.exists()) return listOf(defaultSandbox)
        val parsed = runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val name = o.optString("name")
                    if (id.isBlank() || name.isBlank()) continue
                    val type = runCatching {
                        DevStudioProjectType.valueOf(o.optString("type"))
                    }.getOrDefault(DevStudioProjectType.ANDROID_APP)
                    add(
                        DevStudioProjectSummary(
                            id = id,
                            name = name,
                            type = type,
                            entryFile = o.optString("entryFile"),
                            updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()),
                            subtitle = o.optString("subtitle"),
                            folderPrefix = o.optString("folderPrefix"),
                            isDefaultSandbox = o.optBoolean("isDefaultSandbox", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        return if (parsed.any { it.id == defaultSandbox.id }) parsed else parsed + defaultSandbox
    }

    private fun saveProjectsIndex(list: List<DevStudioProjectSummary>) {
        runCatching {
            val arr = JSONArray()
            list.forEach { p ->
                arr.put(
                    JSONObject()
                        .put("id", p.id)
                        .put("name", p.name)
                        .put("type", p.type.name)
                        .put("entryFile", p.entryFile)
                        .put("updatedAtMillis", p.updatedAtMillis)
                        .put("subtitle", p.subtitle)
                        .put("folderPrefix", p.folderPrefix)
                        .put("isDefaultSandbox", p.isDefaultSandbox)
                )
            }
            projectsIndexFile().writeText(arr.toString(2), Charsets.UTF_8)
        }
    }

    companion object {
        private fun defaultWebStarterHtml(title: String): String = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <title>$title</title>
              <style>
                * { box-sizing: border-box; margin: 0; padding: 0; font-family: system-ui, -apple-system, sans-serif; }
                body { background: #070B14; color: #F1F5F9; min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 20px; }
                .card { width: 100%; max-width: 420px; background: #111827; border: 1px solid #1E293B; border-radius: 18px; padding: 22px; box-shadow: 0 12px 32px rgba(0,0,0,0.45); }
                .pill { display: inline-block; font-size: 11px; font-weight: 700; color: #22D3EE; background: rgba(34,211,238,0.12); padding: 4px 10px; border-radius: 999px; margin-bottom: 12px; }
                h1 { font-size: 22px; margin-bottom: 8px; }
                p { font-size: 14px; color: #94A3B8; line-height: 1.5; margin-bottom: 16px; }
                button { width: 100%; border: none; border-radius: 12px; padding: 12px; font-weight: 700; font-size: 14px; background: #22D3EE; color: #070B14; cursor: pointer; }
              </style>
            </head>
            <body>
              <div class="card">
                <span class="pill">TEENA DEV STUDIO • WEB</span>
                <h1>$title</h1>
                <p>Chat tab me likhein aap is web app me kya badalna chahte hain.</p>
                <button onclick="this.textContent='Tap tested! Ready for AI edits'">Test Interaction</button>
              </div>
            </body>
            </html>
        """.trimIndent()

        private fun defaultAndroidStarterNote(title: String): String = """
            // $title — Android Compose Workspace
            // Use Chat tab to design features, Files/Terminal to inspect, and Build APK to compile on GitHub Actions.
        """.trimIndent()

        val BUNDLED_STARTERS = listOf(
            DevStudioGalleryStarter(
                id = "starter_expense_web",
                title = "Khata Expense Tracker",
                subtitle = "Mobile-first Web app with daily entries & live total",
                type = DevStudioProjectType.WEB_APP,
                starterPrompt = "Build a sleek dark Hinglish daily expense tracker web app with category chips and balance summary.",
                starterFileName = "index.html",
                starterContent = """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                      <meta charset="UTF-8" />
                      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                      <title>Khata Tracker</title>
                      <style>
                        * { box-sizing: border-box; font-family: system-ui, sans-serif; }
                        body { background:#090E1A; color:#F8FAFC; margin:0; padding:16px; }
                        .box { max-width:420px; margin:0 auto; background:#111827; border:1px solid #1F2937; border-radius:16px; padding:16px; }
                        .total { font-size:28px; font-weight:800; color:#34D399; margin:8px 0 14px; }
                        input, button { width:100%; padding:11px 12px; border-radius:10px; border:1px solid #334155; background:#0F172A; color:#F8FAFC; margin-bottom:8px; }
                        button { background:#22D3EE; color:#090E1A; font-weight:700; border:none; cursor:pointer; }
                        li { list-style:none; display:flex; justify-content:space-between; padding:8px 0; border-bottom:1px solid #1E293B; font-size:14px; }
                      </style>
                    </head>
                    <body>
                      <div class="box">
                        <div style="font-size:12px;color:#38BDF8;font-weight:700;">KHATA EXPENSE TRACKER</div>
                        <div class="total" id="total">Rs 0</div>
                        <input id="item" placeholder="Kya kharch kiya? (e.g. Chai)" />
                        <input id="amt" type="number" placeholder="Kitne Rs?" />
                        <button onclick="addExp()">Add Expense</button>
                        <ul id="list"></ul>
                      </div>
                      <script>
                        let sum = 0;
                        function addExp() {
                          const item = document.getElementById('item').value.trim();
                          const amt = parseFloat(document.getElementById('amt').value || '0');
                          if (!item || amt <= 0) return;
                          sum += amt;
                          document.getElementById('total').textContent = 'Rs ' + sum;
                          const li = document.createElement('li');
                          li.innerHTML = '<span>' + item + '</span><strong>Rs ' + amt + '</strong>';
                          document.getElementById('list').prepend(li);
                          document.getElementById('item').value = '';
                          document.getElementById('amt').value = '';
                        }
                      </script>
                    </body>
                    </html>
                """.trimIndent()
            ),
            DevStudioGalleryStarter(
                id = "starter_pomodoro_web",
                title = "Focus Pomodoro Timer",
                subtitle = "25-min study timer web app with start/pause/reset",
                type = DevStudioProjectType.WEB_APP,
                starterPrompt = "Create a dark neon 25-minute Pomodoro timer web app with task label and session counter.",
                starterFileName = "index.html",
                starterContent = """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                      <meta charset="UTF-8" />
                      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                      <title>Focus Timer</title>
                      <style>
                        body { background:#060A13; color:#F8FAFC; font-family:system-ui,sans-serif; display:flex; justify-content:center; align-items:center; min-height:100vh; margin:0; padding:16px; }
                        .panel { width:100%; max-width:360px; background:#0F172A; border:1px solid #312E81; border-radius:20px; padding:24px; text-align:center; }
                        .clock { font-size:52px; font-weight:800; color:#A78BFA; margin:16px 0; font-variant-numeric:tabular-nums; }
                        .row { display:flex; gap:10px; }
                        button { flex:1; padding:12px; border:none; border-radius:12px; font-weight:700; cursor:pointer; }
                        .go { background:#22D3EE; color:#060A13; }
                        .rst { background:#1E293B; color:#E2E8F0; }
                      </style>
                    </head>
                    <body>
                      <div class="panel">
                        <div style="font-size:12px;color:#22D3EE;font-weight:700;">FOCUS SESSION</div>
                        <div class="clock" id="clock">25:00</div>
                        <div class="row">
                          <button class="go" onclick="toggle()">Start / Pause</button>
                          <button class="rst" onclick="resetT()">Reset</button>
                        </div>
                      </div>
                      <script>
                        let sec = 1500, id = null;
                        function draw(){ document.getElementById('clock').textContent = String(Math.floor(sec/60)).padStart(2,'0')+':'+String(sec%60).padStart(2,'0'); }
                        function toggle(){ if(id){ clearInterval(id); id=null; } else { id=setInterval(()=>{ if(sec>0){sec--; draw();} else {clearInterval(id); id=null;} },1000); } }
                        function resetT(){ clearInterval(id); id=null; sec=1500; draw(); }
                      </script>
                    </body>
                    </html>
                """.trimIndent()
            ),
            DevStudioGalleryStarter(
                id = "starter_android_counter",
                title = "Compose Counter App",
                subtitle = "Starter Android Kotlin/Compose screen ready for APK Build",
                type = DevStudioProjectType.ANDROID_APP,
                starterPrompt = "Generate a Jetpack Compose Material 3 habit counter MainActivity with dark theme and increment/reset buttons.",
                starterFileName = "HabitCounterMain.kt",
                starterContent = """
                    // Starter Jetpack Compose Habit Counter
                    // Open Chat tab to extend or Build APK via GitHub Actions
                    package com.teena.generated

                    import androidx.compose.foundation.layout.*
                    import androidx.compose.material3.*
                    import androidx.compose.runtime.*
                    import androidx.compose.ui.Alignment
                    import androidx.compose.ui.Modifier
                    import androidx.compose.ui.unit.dp

                    @Composable
                    fun HabitCounterScreen() {
                        var count by remember { mutableIntStateOf(0) }
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Daily Count: ${'$'}count", style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = { count++ }) { Text("+1 Complete") }
                        }
                    }
                """.trimIndent()
            ),
            DevStudioGalleryStarter(
                id = "starter_playground_prompt",
                title = "Code Reviewer Prompt",
                subtitle = "Playground preset for Hinglish Kotlin & bug analysis",
                type = DevStudioProjectType.PLAYGROUND,
                starterPrompt = "Review this Kotlin function for null-safety issues, memory leaks, and coroutine cancellation bugs. Reply in terse Hinglish.",
                starterFileName = "playground/reviewer_prompt.md",
                starterContent = "# Hinglish Code Reviewer\nPaste any Kotlin/HTML/Python code in Chat tab to review bugs & performance."
            )
        )
    }
}
