package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.system.DevStudioEngineState
import com.example.ui.theme.NeuralCyan
import com.example.ui.theme.NeuralMint
import com.example.ui.theme.NeuralViolet
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.StatusAmber
import com.example.ui.viewmodel.DevStudioDestination
import com.example.ui.viewmodel.DevStudioGalleryStarter
import com.example.ui.viewmodel.DevStudioProjectSummary
import com.example.ui.viewmodel.DevStudioProjectTab
import com.example.ui.viewmodel.DevStudioProjectType
import com.example.ui.viewmodel.DevStudioShellState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DevStudioHomeScreen(
    shellState: DevStudioShellState,
    engineState: DevStudioEngineState,
    activeModelId: String,
    apkBuildActive: Boolean,
    onOpenNewBuildModal: () -> Unit,
    onOpenPlayground: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenMyProjects: () -> Unit,
    onResumeProject: (String) -> Unit,
    onBuildApk: () -> Unit,
    onOpenModelPicker: () -> Unit,
    onOpenEngineSettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dev_studio_home_list"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = ObsidianCard,
                border = BorderStroke(1.dp, NeuralCyan.copy(alpha = 0.4f)),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dev_studio_home_hero")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    NeuralCyan.copy(alpha = 0.14f),
                                    NeuralViolet.copy(alpha = 0.10f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Teena Dev Studio",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "App likho, turant dekho, aur APK pack karo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                status = engineState.statusLabel,
                                modifier = Modifier.testTag("dev_studio_status_pill")
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AssistChip(
                                onClick = onOpenModelPicker,
                                leadingIcon = {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeuralCyan)
                                },
                                label = { Text(activeModelId, maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag("dev_studio_home_model_chip")
                            )
                            AssistChip(
                                onClick = onOpenEngineSettings,
                                leadingIcon = {
                                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeuralMint)
                                },
                                label = { Text("Engine & GitHub", maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag("dev_studio_home_engine_chip")
                            )
                            AssistChip(
                                onClick = onBuildApk,
                                enabled = !apkBuildActive,
                                leadingIcon = {
                                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp), tint = StatusAmber)
                                },
                                label = { Text(if (apkBuildActive) "Building..." else "Build APK", maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag("dev_studio_home_build_apk_chip")
                            )
                        }
                    }
                }
            }
        }

        // 4 Big Studio Cards in 2x2 phone-first grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StudioBigActionCard(
                    title = "Build",
                    subtitle = "Prompt to app",
                    badge = "WEB / APK",
                    icon = Icons.Default.AutoAwesome,
                    accent = NeuralCyan,
                    testTag = "dev_studio_home_card_build",
                    onClick = onOpenNewBuildModal,
                    modifier = Modifier.weight(1f)
                )
                StudioBigActionCard(
                    title = "Chat",
                    subtitle = "Playground",
                    badge = "GEMINI",
                    icon = Icons.AutoMirrored.Filled.Chat,
                    accent = NeuralViolet,
                    testTag = "dev_studio_home_card_chat",
                    onClick = onOpenPlayground,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StudioBigActionCard(
                    title = "Gallery",
                    subtitle = "Templates & examples",
                    badge = "${DevStudioGalleryStarterCountLabel()}",
                    icon = Icons.Default.Apps,
                    accent = NeuralMint,
                    testTag = "dev_studio_home_card_gallery",
                    onClick = onOpenGallery,
                    modifier = Modifier.weight(1f)
                )
                StudioBigActionCard(
                    title = "My Projects",
                    subtitle = "${shellState.projects.size} saved workspace(s)",
                    badge = "OPEN",
                    icon = Icons.Default.FolderOpen,
                    accent = StatusAmber,
                    testTag = "dev_studio_home_card_projects",
                    onClick = onOpenMyProjects,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            val active = shellState.activeProject
            NeuralCard(
                borderColor = NeuralMint.copy(alpha = 0.45f),
                modifier = Modifier.testTag("dev_studio_home_resume_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Continue: ${active.name}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = NeuralMint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${active.type.badge} • ${active.entryFile.ifBlank { "${engineState.workspaceFiles.size} files" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                    Button(
                        onClick = { onResumeProject(active.id) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dev_studio_resume_active_btn")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Open", maxLines = 1)
                    }
                }
            }
        }
    }
}

private fun DevStudioGalleryStarterCountLabel(): String = "STARTERS"

@Composable
private fun StudioBigActionCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        tonalElevation = 3.dp,
        modifier = modifier
            .heightIn(min = 104.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.18f)
                    ) {
                        Icon(
                            icon,
                            contentDescription = title,
                            tint = accent,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(20.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(Modifier.size(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun DevStudioGalleryView(
    starters: List<DevStudioGalleryStarter>,
    onBackHome: () -> Unit,
    onOpenStarter: (DevStudioGalleryStarter) -> Unit
) {
    var filterType by remember { mutableStateOf<DevStudioProjectType?>(null) }
    val filtered = remember(starters, filterType) {
        if (filterType == null) starters else starters.filter { it.type == filterType }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dev_studio_gallery_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBackHome,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dev_studio_gallery_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Studio Home")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Gallery Templates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Ready starter apps — tap Open to customize", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterType == null,
                    onClick = { filterType = null },
                    label = { Text("All (${starters.size})") }
                )
                FilterChip(
                    selected = filterType == DevStudioProjectType.WEB_APP,
                    onClick = { filterType = DevStudioProjectType.WEB_APP },
                    label = { Text("Web apps") }
                )
                FilterChip(
                    selected = filterType == DevStudioProjectType.ANDROID_APP,
                    onClick = { filterType = DevStudioProjectType.ANDROID_APP },
                    label = { Text("Android") }
                )
                FilterChip(
                    selected = filterType == DevStudioProjectType.PLAYGROUND,
                    onClick = { filterType = DevStudioProjectType.PLAYGROUND },
                    label = { Text("Prompts") }
                )
            }
        }

        items(filtered, key = { it.id }) { starter ->
            val accent = when (starter.type) {
                DevStudioProjectType.WEB_APP -> NeuralCyan
                DevStudioProjectType.ANDROID_APP -> NeuralMint
                DevStudioProjectType.PLAYGROUND -> NeuralViolet
            }
            NeuralCard(borderColor = accent.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(starter.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent)
                        Text(starter.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill(starter.type.badge)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = starter.starterFileName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = { onOpenStarter(starter) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dev_studio_gallery_open_${starter.id}")
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Use Template", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun DevStudioMyProjectsView(
    shellState: DevStudioShellState,
    onBackHome: () -> Unit,
    onNewProjectClick: () -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenProject: (String, DevStudioProjectTab) -> Unit,
    onRenameProject: (String, String) -> Unit = { _, _ -> },
    onDeleteProject: (String) -> Unit = {}
) {
    val q = shellState.projectSearchQuery.trim().lowercase()
    val filtered = remember(shellState.projects, q) {
        if (q.isBlank()) shellState.projects
        else shellState.projects.filter {
            it.name.lowercase().contains(q) ||
                it.type.badge.lowercase().contains(q) ||
                it.entryFile.lowercase().contains(q)
        }
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.US) }
    var renameTarget by remember { mutableStateOf<DevStudioProjectSummary?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Project") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = { Text("New project name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dev_studio_rename_project_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameProject(target.id, renameDraft)
                        renameTarget = null
                    },
                    enabled = renameDraft.isNotBlank(),
                    modifier = Modifier.testTag("dev_studio_rename_project_confirm_btn")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel")
                }
            },
            modifier = Modifier.testTag("dev_studio_rename_project_modal")
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dev_studio_my_projects_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBackHome,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dev_studio_projects_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Studio Home")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("My Projects (${shellState.projects.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Select a project or create a new one", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = onNewProjectClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dev_studio_projects_new_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("New", maxLines = 1)
                }
            }
        }

        item {
            OutlinedTextField(
                value = shellState.projectSearchQuery,
                onValueChange = onSearchChange,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                label = { Text("Search projects...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dev_studio_projects_search")
            )
        }

        items(filtered, key = { it.id }) { proj ->
            val accent = when (proj.type) {
                DevStudioProjectType.WEB_APP -> NeuralCyan
                DevStudioProjectType.ANDROID_APP -> NeuralMint
                DevStudioProjectType.PLAYGROUND -> NeuralViolet
            }
            val isActive = proj.id == shellState.activeProjectId
            NeuralCard(
                borderColor = if (isActive) accent else accent.copy(alpha = 0.35f),
                modifier = Modifier
                    .clickable { onOpenProject(proj.id, DevStudioProjectTab.CHAT) }
                    .testTag("dev_studio_project_card_${proj.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(proj.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent)
                        Text(
                            text = "${proj.entryFile} • ${dateFmt.format(Date(proj.updatedAtMillis))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(proj.type.badge)
                        IconButton(
                            onClick = {
                                renameTarget = proj
                                renameDraft = proj.name
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dev_studio_rename_btn_${proj.id}")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Rename ${proj.name}", modifier = Modifier.size(18.dp))
                        }
                        if (!proj.isDefaultSandbox) {
                            IconButton(
                                onClick = { onDeleteProject(proj.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dev_studio_delete_btn_${proj.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete ${proj.name}", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onOpenProject(proj.id, DevStudioProjectTab.CHAT) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    ) {
                        Text("Chat", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onOpenProject(proj.id, DevStudioProjectTab.CODE) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    ) {
                        Text("Code", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onOpenProject(proj.id, DevStudioProjectTab.FILES) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    ) {
                        Text("Files", maxLines = 1)
                    }
                }
            }
        }
    }
}
