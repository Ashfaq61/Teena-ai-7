package com.example.system

import com.example.ai.WebsiteForgeEngine
import com.example.core.security.SecurityAuditor
import com.example.ui.viewmodel.DevStudioProjectSummary
import com.example.ui.viewmodel.DevStudioProjectType
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class DevStudioParsedFileChange(
    val relativePath: String,
    val content: String
)

data class DevStudioSnapshotFile(
    val relativePath: String,
    val previousContent: String?,
    val newContent: String
)

data class DevStudioProjectVersion(
    val versionId: String,
    val versionNumber: Int,
    val timestampMillis: Long,
    val promptSummary: String,
    val modelUsed: String,
    val changedFiles: List<String>,
    val fileSnapshots: List<DevStudioSnapshotFile>
)

data class DevStudioConversationTurn(
    val id: String,
    val role: String, // "user" or "assistant"
    val text: String,
    val modelUsed: String = "",
    val changedFiles: List<String> = emptyList(),
    val planBullets: List<String> = emptyList(),
    val versionNumber: Int? = null,
    val isError: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

object DevStudioBuilderEngine {

    private val MULTI_FILE_BLOCK_REGEX = Regex(
        """(?m)^(?:===|###)\s*FILE:\s*([^\r\n=#]+?)\s*(?:===|###)?\s*\r?\n```[a-zA-Z0-9_+-]*\s*\r?\n([\s\S]*?)```"""
    )
    private val BOLD_FILE_BLOCK_REGEX = Regex(
        """(?m)^\*\*File:\s*`?([^`\r\n*]+)`?\*\*\s*\r?\n```[a-zA-Z0-9_+-]*\s*\r?\n([\s\S]*?)```""",
        setOf(RegexOption.IGNORE_CASE)
    )
    private val ANY_FENCED_BLOCK_REGEX = Regex("""```[a-zA-Z0-9_+-]*\s*\n([\s\S]*?)```""")

    fun buildSystemInstruction(
        project: DevStudioProjectSummary,
        activeFile: String,
        workspaceFiles: List<String>,
        customSystemPrompt: String
    ): String {
        val fileListPreview = workspaceFiles.take(20).joinToString(", ").ifBlank { activeFile }
        return when (project.type) {
            DevStudioProjectType.WEB_APP -> """
                You are Teena Dev Studio App Builder (Google AI Studio Build style).
                Project: ${project.name} (WEB_APP), entry file: ${project.entryFile}.
                Existing workspace files: $fileListPreview.
                First output a short `### Plan` section with 2-4 concise Hinglish bullet points (`- ...`) explaining what you will build/change.
                Then output a COMPLETE, self-contained, mobile-first dark-theme HTML5+CSS+JS app inside a single ```html fenced block (or `=== FILE: ${project.entryFile} ===` followed by ```html).
                Ensure responsive mobile viewport, clean typography, and real working JavaScript interactivity with zero external broken links.
            """.trimIndent()

            DevStudioProjectType.ANDROID_APP -> """
                You are Teena Dev Studio Android Builder powered by the shared Gemini engine.
                Project: ${project.name} (ANDROID_APP), target file: $activeFile.
                Existing workspace files: $fileListPreview.
                First write a short `### Plan` section with 2-4 concise Hinglish bullet points (`- ...`), then return clean runnable code.
                If updating multiple files, label each block as:
                === FILE: relative/path.kt ===
                ```kotlin
                ...
                ```
                Otherwise return a single fenced code block for $activeFile.
            """.trimIndent()

            DevStudioProjectType.PLAYGROUND -> {
                val base = customSystemPrompt.trim()
                if (base.isNotEmpty()) base
                else """
                    You are Teena Dev Studio Playground powered strictly by the shared Gemini engine.
                    Active file context: $activeFile.
                    Reply concisely in clear Hinglish/English. Include fenced code blocks whenever code is requested.
                """.trimIndent()
            }
        }
    }

    fun buildContextualPrompt(
        userPrompt: String,
        project: DevStudioProjectSummary,
        activeFile: String,
        currentFileContent: String,
        recentHistory: List<DevStudioConversationTurn>,
        attachedImageLabel: String = "",
        attachedFileName: String = "",
        attachedFileSnippet: String = ""
    ): String {
        return buildString {
            if (recentHistory.isNotEmpty()) {
                appendLine("Recent conversation context:")
                recentHistory.takeLast(4).forEach { turn ->
                    val prefix = if (turn.role == "user") "User" else "Assistant"
                    appendLine("$prefix: ${turn.text.take(280)}")
                }
                appendLine()
            }
            if (attachedImageLabel.isNotBlank()) {
                appendLine("Attached visual reference ($attachedImageLabel): inspect the attached image/sketch carefully and match its layout, colors, and features.")
                appendLine()
            }
            if (attachedFileSnippet.isNotBlank()) {
                appendLine("Attached file `${attachedFileName.ifBlank { "attachment" }}`:")
                appendLine(attachedFileSnippet.take(3500))
                appendLine()
            }
            appendLine("User request:")
            appendLine(userPrompt.trim())
            if (currentFileContent.isNotBlank()) {
                appendLine()
                appendLine("Current file `$activeFile` (${project.type.badge}) content:")
                appendLine("```")
                appendLine(currentFileContent.take(6000))
                appendLine("```")
            }
        }.trim()
    }

    fun extractPlanBullets(rawText: String, maxBullets: Int = 4): List<String> {
        val beforeCode = rawText.substringBefore("```")
        val lines = beforeCode.lines().map { it.trim() }
        val explicitBullets = lines
            .filter {
                it.startsWith("- ") ||
                    it.startsWith("* ") ||
                    it.startsWith("• ") ||
                    Regex("""^\d+[.)]\s+.+""").matches(it)
            }
            .map { line ->
                line.removePrefix("- ")
                    .removePrefix("* ")
                    .removePrefix("• ")
                    .replace(Regex("""^\d+[.)]\s+"""), "")
                    .trim()
            }
            .filter { it.isNotBlank() && !it.startsWith("===") && !it.startsWith("###") }
            .distinct()
            .take(maxBullets)
        return explicitBullets
    }

    fun parseGeneratedFilesFromAiReply(
        rawReply: String,
        project: DevStudioProjectSummary,
        defaultTargetFile: String
    ): List<DevStudioParsedFileChange> {
        val trimmed = rawReply.trim()
        if (trimmed.isEmpty()) return emptyList()

        val multiMatches = MULTI_FILE_BLOCK_REGEX.findAll(trimmed).toList()
        val chosenMatches = if (multiMatches.isNotEmpty()) {
            multiMatches
        } else {
            BOLD_FILE_BLOCK_REGEX.findAll(trimmed).toList()
        }

        if (chosenMatches.isNotEmpty()) {
            val parsed = chosenMatches.mapNotNull { match ->
                val rawPath = match.groupValues[1].trim()
                val body = match.groupValues[2].trim()
                val scopedPath = scopeProjectRelativePath(rawPath, project)
                if (scopedPath.isBlank() || body.isEmpty()) null
                else DevStudioParsedFileChange(scopedPath, body)
            }.distinctBy { it.relativePath }
            if (parsed.isNotEmpty()) return parsed
        }

        if (project.type == DevStudioProjectType.WEB_APP) {
            val extractedHtml = WebsiteForgeEngine.extractHtmlDocumentFromText(trimmed, project.name)
            if (!extractedHtml.isNullOrBlank()) {
                val target = project.entryFile.ifBlank { defaultTargetFile }.ifBlank { "index.html" }
                return listOf(DevStudioParsedFileChange(scopeProjectRelativePath(target, project), extractedHtml))
            }
        }

        val hasFence = ANY_FENCED_BLOCK_REGEX.containsMatchIn(trimmed)
        if (hasFence) {
            val code = DevStudioEngine.extractCodeBlockFromAiReply(trimmed)
            if (!code.isNullOrBlank()) {
                val target = defaultTargetFile.ifBlank { project.entryFile }.ifBlank { "app.py" }
                return listOf(DevStudioParsedFileChange(scopeProjectRelativePath(target, project), code))
            }
        }

        return emptyList()
    }

    fun summarizeAssistantReplyForChat(
        rawReply: String,
        appliedFiles: List<String>,
        versionNumber: Int?
    ): String {
        val withoutFences = rawReply
            .replace(Regex("""```[\s\S]*?```"""), "")
            .replace(Regex("""(?m)^(?:===|###)\s*FILE:.*$"""), "")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
            .take(500)

        return buildString {
            if (versionNumber != null && appliedFiles.isNotEmpty()) {
                append("v$versionNumber saved • ${appliedFiles.joinToString(", ")}")
                if (withoutFences.isNotBlank()) {
                    append("\n")
                    append(withoutFences)
                }
            } else {
                append(withoutFences.ifBlank { rawReply.trim().take(700) })
            }
        }.trim()
    }

    fun applyChangesWithImmutableVersion(
        workspaceRoot: File,
        projectId: String,
        promptSummary: String,
        modelUsed: String,
        changes: List<DevStudioParsedFileChange>,
        devEngine: DevStudioEngine
    ): Result<DevStudioProjectVersion> {
        if (changes.isEmpty()) {
            return Result.failure(IllegalArgumentException("No generated file changes found to apply."))
        }
        return runCatching {
            val snapshots = mutableListOf<DevStudioSnapshotFile>()
            changes.forEach { change ->
                val resolved = DevStudioEngine.resolveSandboxPath(workspaceRoot, change.relativePath).getOrThrow()
                val prev = if (resolved.exists() && resolved.isFile) {
                    runCatching { resolved.readText(Charsets.UTF_8) }.getOrNull()
                } else {
                    null
                }
                snapshots.add(
                    DevStudioSnapshotFile(
                        relativePath = change.relativePath,
                        previousContent = prev,
                        newContent = change.content
                    )
                )
            }

            val existing = loadVersions(workspaceRoot, projectId)
            val nextNumber = (existing.maxOfOrNull { it.versionNumber } ?: 0) + 1
            val now = System.currentTimeMillis()
            val version = DevStudioProjectVersion(
                versionId = "v${nextNumber}_$now",
                versionNumber = nextNumber,
                timestampMillis = now,
                promptSummary = SecurityAuditor.redactSecrets(promptSummary.trim()).take(120),
                modelUsed = modelUsed,
                changedFiles = changes.map { it.relativePath },
                fileSnapshots = snapshots
            )

            // Save immutable version BEFORE writing files
            val updated = listOf(version) + existing
            saveVersions(workspaceRoot, projectId, updated)

            changes.forEach { change ->
                devEngine.saveSandboxFile(change.relativePath, change.content).getOrThrow()
            }
            version
        }
    }

    fun restoreVersion(
        workspaceRoot: File,
        projectId: String,
        versionId: String,
        devEngine: DevStudioEngine
    ): Result<DevStudioProjectVersion> {
        val versions = loadVersions(workspaceRoot, projectId)
        val target = versions.firstOrNull { it.versionId == versionId }
            ?: return Result.failure(IllegalArgumentException("Version $versionId not found."))
        val restoreChanges = target.fileSnapshots.map { snap ->
            DevStudioParsedFileChange(snap.relativePath, snap.newContent)
        }
        return applyChangesWithImmutableVersion(
            workspaceRoot = workspaceRoot,
            projectId = projectId,
            promptSummary = "Restored v${target.versionNumber}: ${target.promptSummary}",
            modelUsed = "version-restore",
            changes = restoreChanges,
            devEngine = devEngine
        )
    }

    fun loadVersions(workspaceRoot: File, projectId: String): List<DevStudioProjectVersion> {
        val file = versionsFile(workspaceRoot, projectId)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val filesArr = o.optJSONArray("changedFiles") ?: JSONArray()
                    val changedFiles = buildList {
                        for (j in 0 until filesArr.length()) {
                            val s = filesArr.optString(j)
                            if (s.isNotBlank()) add(s)
                        }
                    }
                    val snapsArr = o.optJSONArray("fileSnapshots") ?: JSONArray()
                    val snaps = buildList {
                        for (j in 0 until snapsArr.length()) {
                            val so = snapsArr.optJSONObject(j) ?: continue
                            val path = so.optString("relativePath")
                            if (path.isBlank()) continue
                            add(
                                DevStudioSnapshotFile(
                                    relativePath = path,
                                    previousContent = if (so.isNull("previousContent")) null else so.optString("previousContent"),
                                    newContent = so.optString("newContent")
                                )
                            )
                        }
                    }
                    add(
                        DevStudioProjectVersion(
                            versionId = o.optString("versionId"),
                            versionNumber = o.optInt("versionNumber", 1),
                            timestampMillis = o.optLong("timestampMillis", 0L),
                            promptSummary = o.optString("promptSummary"),
                            modelUsed = o.optString("modelUsed"),
                            changedFiles = changedFiles,
                            fileSnapshots = snaps
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveVersions(
        workspaceRoot: File,
        projectId: String,
        versions: List<DevStudioProjectVersion>
    ) {
        val file = versionsFile(workspaceRoot, projectId)
        file.parentFile?.mkdirs()
        val arr = JSONArray()
        versions.take(40).forEach { v ->
            val filesArr = JSONArray().apply { v.changedFiles.forEach { put(it) } }
            val snapsArr = JSONArray().apply {
                v.fileSnapshots.forEach { s ->
                    put(
                        JSONObject()
                            .put("relativePath", s.relativePath)
                            .put("previousContent", s.previousContent ?: JSONObject.NULL)
                            .put("newContent", s.newContent)
                    )
                }
            }
            arr.put(
                JSONObject()
                    .put("versionId", v.versionId)
                    .put("versionNumber", v.versionNumber)
                    .put("timestampMillis", v.timestampMillis)
                    .put("promptSummary", v.promptSummary)
                    .put("modelUsed", v.modelUsed)
                    .put("changedFiles", filesArr)
                    .put("fileSnapshots", snapsArr)
            )
        }
        file.writeText(arr.toString(2), Charsets.UTF_8)
    }

    private fun versionsFile(workspaceRoot: File, projectId: String): File {
        val safeProj = projectId.replace(Regex("""[^a-zA-Z0-9_-]"""), "_").ifBlank { "default" }
        return File(workspaceRoot, ".teena_versions/$safeProj/versions.json")
    }

    private fun scopeProjectRelativePath(rawPath: String, project: DevStudioProjectSummary): String {
        val clean = rawPath.trim().replace('\\', '/').trimStart('/')
        if (clean.isEmpty() || clean.contains("..")) return ""
        val prefix = project.folderPrefix.trim('/')
        return if (prefix.isNotEmpty() && !clean.startsWith("$prefix/")) {
            "$prefix/$clean"
        } else {
            clean
        }
    }
}
