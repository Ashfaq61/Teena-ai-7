package com.example.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.ui.viewmodel.DevStudioProjectSummary
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class DevStudioDiffLine(
    val marker: Char, // '+', '-', or ' '
    val text: String
)

data class DevStudioDiffSummary(
    val addedCount: Int,
    val removedCount: Int,
    val lines: List<DevStudioDiffLine>
)

data class DevStudioZipExportResult(
    val zipFile: File,
    val fileName: String,
    val includedFilesCount: Int,
    val sizeBytes: Long,
    val projectName: String,
    val exportedAtMillis: Long = System.currentTimeMillis()
)

data class DevStudioWebConsoleEntry(
    val level: String,
    val message: String,
    val lineNumber: Int,
    val timestampMillis: Long = System.currentTimeMillis()
)

object DevStudioExportAndDiff {

    fun computeLineDiff(
        previous: String?,
        current: String,
        maxDisplayLines: Int = 36
    ): DevStudioDiffSummary {
        val oldLines = previous?.replace("\r\n", "\n")?.split('\n').orEmpty()
        val newLines = current.replace("\r\n", "\n").split('\n')

        if (previous == null) {
            val added = newLines.map { DevStudioDiffLine('+', it) }
            return DevStudioDiffSummary(
                addedCount = newLines.size,
                removedCount = 0,
                lines = added.take(maxDisplayLines)
            )
        }

        // Compact Myers/LCS-lite line diff suitable for mobile diff preview
        val n = oldLines.size
        val m = newLines.size
        if (n * m > 40_000) {
            // Fast fallback for very large files
            val oldSet = oldLines.toHashSet()
            val newSet = newLines.toHashSet()
            val removed = oldLines.filter { it !in newSet }
            val added = newLines.filter { it !in oldSet }
            val combined = removed.map { DevStudioDiffLine('-', it) } + added.map { DevStudioDiffLine('+', it) }
            return DevStudioDiffSummary(
                addedCount = added.size,
                removedCount = removed.size,
                lines = combined.take(maxDisplayLines)
            )
        }

        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (oldLines[i] == newLines[j]) {
                    1 + dp[i + 1][j + 1]
                } else {
                    maxOf(dp[i + 1][j], dp[i][j + 1])
                }
            }
        }

        val diff = mutableListOf<DevStudioDiffLine>()
        var addedCount = 0
        var removedCount = 0
        var i = 0
        var j = 0
        while (i < n || j < m) {
            when {
                i < n && j < m && oldLines[i] == newLines[j] -> {
                    diff.add(DevStudioDiffLine(' ', oldLines[i]))
                    i++
                    j++
                }
                j < m && (i == n || dp[i][j + 1] >= dp[i + 1][j]) -> {
                    diff.add(DevStudioDiffLine('+', newLines[j]))
                    addedCount++
                    j++
                }
                i < n -> {
                    diff.add(DevStudioDiffLine('-', oldLines[i]))
                    removedCount++
                    i++
                }
            }
        }

        // Keep changed lines with 1 line of surrounding context
        val keepIndices = mutableSetOf<Int>()
        diff.forEachIndexed { idx, line ->
            if (line.marker != ' ') {
                keepIndices.add((idx - 1).coerceAtLeast(0))
                keepIndices.add(idx)
                keepIndices.add((idx + 1).coerceAtMost(diff.lastIndex))
            }
        }
        val compact = if (keepIndices.isEmpty()) {
            diff.take(minOf(6, maxDisplayLines))
        } else {
            diff.filterIndexed { idx, _ -> idx in keepIndices }.take(maxDisplayLines)
        }

        return DevStudioDiffSummary(
            addedCount = addedCount,
            removedCount = removedCount,
            lines = compact
        )
    }

    fun exportProjectToZip(
        context: Context,
        workspaceRoot: File,
        project: DevStudioProjectSummary
    ): Result<DevStudioZipExportResult> = runCatching {
        val canonicalWorkspace = workspaceRoot.canonicalFile
        val sourceDir = if (project.folderPrefix.isNotBlank()) {
            DevStudioEngine.resolveSandboxPath(canonicalWorkspace, project.folderPrefix).getOrThrow()
        } else {
            canonicalWorkspace
        }
        val actualSource = if (sourceDir.exists() && sourceDir.isDirectory) sourceDir else canonicalWorkspace
        val canonicalSource = actualSource.canonicalFile

        val slug = project.name.lowercase()
            .replace(Regex("""[^a-z0-9]+"""), "_")
            .trim('_')
            .ifBlank { "teena_project" }
            .take(28)
        val exportsDir = File(context.filesDir, "dev_studio/exports").apply { mkdirs() }
        val zipName = "${slug}_${System.currentTimeMillis()}.zip"
        val outZip = File(exportsDir, zipName)

        var fileCount = 0
        ZipOutputStream(FileOutputStream(outZip)).use { zos ->
            val filesToPack = canonicalSource.walkTopDown()
                .onEnter { dir ->
                    val name = dir.name
                    name != ".teena_versions" &&
                        name != ".git" &&
                        name != "apk_builds" &&
                        name != "build" &&
                        name != ".gradle"
                }
                .filter { it.isFile }
                .filter { f ->
                    val name = f.name
                    name != ".teena_studio_projects.json" && !name.endsWith(".apk")
                }
                .toList()

            val buffer = ByteArray(16 * 1024)
            filesToPack.forEach { file ->
                val rel = runCatching {
                    file.canonicalFile.relativeTo(canonicalSource).invariantSeparatorsPath
                }.getOrNull().orEmpty()
                if (rel.isBlank() || rel.contains("..")) return@forEach

                zos.putNextEntry(ZipEntry(rel))
                FileInputStream(file).use { fis ->
                    var read: Int
                    while (fis.read(buffer).also { read = it } != -1) {
                        zos.write(buffer, 0, read)
                    }
                }
                zos.closeEntry()
                fileCount++
            }
        }

        if (fileCount == 0) {
            outZip.delete()
            throw IllegalStateException("Project workspace me export karne ke liye koi file nahi mili.")
        }

        DevStudioZipExportResult(
            zipFile = outZip,
            fileName = zipName,
            includedFilesCount = fileCount,
            sizeBytes = outZip.length(),
            projectName = project.name
        )
    }

    fun copyZipToUri(context: Context, zipFile: File, targetUri: Uri): Result<Long> = runCatching {
        if (!zipFile.exists()) throw IllegalStateException("Export ZIP file not found.")
        val resolver = context.contentResolver
        resolver.openOutputStream(targetUri)?.use { out ->
            FileInputStream(zipFile).use { input ->
                input.copyTo(out)
            }
        } ?: throw IllegalStateException("Unable to open destination file.")
        zipFile.length()
    }

    fun createShareZipIntent(context: Context, zipFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            zipFile
        )
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Teena Dev Studio Project: ${zipFile.name}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(share, "Share Project ZIP").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
