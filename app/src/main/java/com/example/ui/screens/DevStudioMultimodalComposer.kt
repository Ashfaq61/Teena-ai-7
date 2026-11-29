package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.system.SketchFileProvider
import com.example.system.SketchPoint
import com.example.system.SketchStroke
import com.example.ui.theme.NeuralCyan
import com.example.ui.theme.NeuralMint
import com.example.ui.theme.ObsidianCard
import com.example.ui.viewmodel.DevStudioBuildStage

@Composable
fun DevStudioBuildPipelineBanner(
    buildStage: DevStudioBuildStage,
    livePlanBullets: List<String>,
    streamingCharCount: Int,
    isBusy: Boolean
) {
    if (!isBusy && buildStage == DevStudioBuildStage.IDLE) return

    val progressFraction = when (buildStage) {
        DevStudioBuildStage.IDLE -> 0f
        DevStudioBuildStage.PLANNING -> 0.30f
        DevStudioBuildStage.GENERATING -> 0.70f
        DevStudioBuildStage.APPLYING -> 0.90f
        DevStudioBuildStage.READY -> 1f
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ObsidianCard,
        border = BorderStroke(
            1.dp,
            if (buildStage == DevStudioBuildStage.READY) NeuralMint.copy(alpha = 0.65f) else NeuralCyan.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dev_studio_build_pipeline_card")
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (buildStage == DevStudioBuildStage.READY) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Build complete",
                            tint = NeuralMint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = buildStage.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (buildStage == DevStudioBuildStage.READY) NeuralMint else NeuralCyan,
                        modifier = Modifier.testTag("dev_studio_pipeline_stage_text")
                    )
                }
                if (streamingCharCount > 0) {
                    Text(
                        text = "$streamingCharCount chars",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
                color = if (buildStage == DevStudioBuildStage.READY) NeuralMint else NeuralCyan
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Plan",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeuralCyan,
                    fontWeight = if (buildStage == DevStudioBuildStage.PLANNING) FontWeight.Bold else FontWeight.Normal
                )
                Text(
                    text = "Generate files",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (buildStage.ordinal >= DevStudioBuildStage.GENERATING.ordinal) NeuralCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (buildStage == DevStudioBuildStage.GENERATING) FontWeight.Bold else FontWeight.Normal
                )
                Text(
                    text = "Preview ready",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (buildStage == DevStudioBuildStage.READY) NeuralMint else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (buildStage == DevStudioBuildStage.READY) FontWeight.Bold else FontWeight.Normal
                )
            }

            if (livePlanBullets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    livePlanBullets.forEach { bullet ->
                        Text(
                            text = "• $bullet",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DevStudioAttachmentStrip(
    attachedBitmap: Bitmap?,
    attachedImageLabel: String,
    attachedFileName: String,
    onClear: () -> Unit
) {
    if (attachedBitmap == null && attachedFileName.isBlank()) return

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, NeuralCyan.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dev_studio_attachment_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (attachedBitmap != null) {
                Image(
                    bitmap = attachedBitmap.asImageBitmap(),
                    contentDescription = attachedImageLabel.ifBlank { "Attached visual reference" },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    Icons.Default.AttachFile,
                    contentDescription = null,
                    tint = NeuralCyan,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attachedImageLabel.ifBlank { attachedFileName.ifBlank { "Attached reference" } },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = NeuralCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (attachedFileName.isNotBlank() && attachedImageLabel != attachedFileName) {
                    Text(
                        text = attachedFileName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dev_studio_clear_attachment_btn")
            ) {
                Icon(Icons.Default.Close, contentDescription = "Remove attachment")
            }
        }
    }
}

@Composable
fun DevStudioQuickSketchDialog(
    onDismiss: () -> Unit,
    onAttachSketch: (Bitmap) -> Unit
) {
    val strokes = remember { mutableStateListOf<SketchStroke>() }
    var activePoints by remember { mutableStateOf<List<SketchPoint>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    val strokeColor = NeuralCyan
    val bgColor = Color(0xFF0A101F)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Brush, contentDescription = null, tint = NeuralCyan)
                Text("Quick UI Wireframe Sketch")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Ungli se UI wireframe draw karein — Gemini isi layout ke hisaab se app banayega.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bgColor)
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                    val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                    activePoints = listOf(
                                        SketchPoint(
                                            (offset.x / w).coerceIn(0f, 1f),
                                            (offset.y / h).coerceIn(0f, 1f)
                                        )
                                    )
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                    val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                    activePoints = activePoints + SketchPoint(
                                        (change.position.x / w).coerceIn(0f, 1f),
                                        (change.position.y / h).coerceIn(0f, 1f)
                                    )
                                },
                                onDragEnd = {
                                    if (activePoints.isNotEmpty()) {
                                        strokes.add(SketchStroke(activePoints, strokeColor.toArgb(), 8f))
                                        activePoints = emptyList()
                                    }
                                },
                                onDragCancel = {
                                    activePoints = emptyList()
                                }
                            )
                        }
                        .testTag("dev_studio_sketch_canvas")
                ) {
                    val w = size.width
                    val h = size.height
                    fun drawPts(pts: List<SketchPoint>, widthPx: Float) {
                        if (pts.isEmpty()) return
                        if (pts.size == 1) {
                            drawCircle(
                                color = strokeColor,
                                radius = widthPx / 2f,
                                center = Offset(pts[0].xFraction * w, pts[0].yFraction * h)
                            )
                        } else {
                            val path = Path().apply {
                                moveTo(pts[0].xFraction * w, pts[0].yFraction * h)
                                for (i in 1 until pts.size) {
                                    lineTo(pts[i].xFraction * w, pts[i].yFraction * h)
                                }
                            }
                            drawPath(
                                path = path,
                                color = strokeColor,
                                style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                    strokes.forEach { drawPts(it.points, it.strokeWidthPx) }
                    drawPts(activePoints, 8f)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strokes.size} stroke(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { strokes.clear() },
                        enabled = strokes.isNotEmpty(),
                        modifier = Modifier.testTag("dev_studio_sketch_clear_btn")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Clear")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bmp = SketchFileProvider.renderStrokesToBitmap(
                        strokes = strokes.toList(),
                        widthPx = 720,
                        heightPx = 720,
                        backgroundColorArgb = android.graphics.Color.rgb(10, 16, 31)
                    )
                    onAttachSketch(bmp)
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dev_studio_sketch_attach_btn")
            ) {
                Text("Attach Sketch")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        modifier = Modifier.testTag("dev_studio_sketch_dialog")
    )
}
