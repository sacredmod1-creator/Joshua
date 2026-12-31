package com.example.exomotion.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Grid4x4
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.exomotion.R
import com.example.exomotion.data.TunnelConnectionState
import com.example.exomotion.model.DrawTool
import com.example.exomotion.model.FillMode
import com.example.exomotion.model.GradientType
import com.example.exomotion.model.InspectorTab
import com.example.exomotion.model.Layer
import com.example.exomotion.model.LayerBlendMode
import com.example.exomotion.model.LayerKind
import com.example.exomotion.model.LayerStroke
import com.example.exomotion.model.MotionProject
import com.example.exomotion.model.PointF
import com.example.exomotion.model.ShapeLibrary
import com.example.exomotion.model.formatTimecode
import com.example.exomotion.model.isActiveAt
import com.example.exomotion.model.sampleAt
import com.example.exomotion.ui.theme.JetBrainsMonoFontFamily
import com.example.exomotion.ui.theme.LocalExoPalette
import com.example.exomotion.ui.viewmodel.ExoMotionUiState
import com.example.exomotion.ui.viewmodel.ExoMotionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun EditorScreen(
    state: ExoMotionUiState,
    viewModel: ExoMotionViewModel,
    onPickImage: () -> Unit,
    onShareExport: () -> Unit,
    onOpenTunnel: () -> Unit,
    onCloseEditor: () -> Unit,
) {
    val project = state.activeProject ?: return
    val palette = LocalExoPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.stage)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        EditorTopBar(
            project = project,
            showGrid = state.prefs.showGrid,
            tunnelConnected = state.anyMcpLive,
            onBack = onCloseEditor,
            onToggleGrid = { viewModel.setShowGrid(!state.prefs.showGrid) },
            onOpenTunnel = onOpenTunnel,
            onProjectSettings = { viewModel.toggleProjectSettings(true) },
            onExport = onShareExport,
        )

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 840.dp
            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        StageViewport(
                            project = project,
                            state = state,
                            viewModel = viewModel,
                            modifier = Modifier.weight(0.60f).fillMaxWidth(),
                        )
                        TransportAndTimeline(
                            project = project,
                            state = state,
                            viewModel = viewModel,
                            modifier = Modifier.weight(0.40f).fillMaxWidth(),
                        )
                    }
                    Surface(
                        color = palette.panel,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.width(340.dp).fillMaxHeight(),
                    ) {
                        InspectorDock(
                            state = state,
                            viewModel = viewModel,
                            onPickImage = onPickImage,
                        )
                    }
                }
            } else {
                // Stacked portrait layout faithfully matching app/src/mobile.rs
                val showInspector = state.inspectorOpen
                Column(modifier = Modifier.fillMaxSize()) {
                    StageViewport(
                        project = project,
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier
                            .weight(if (showInspector) 0.42f else 0.50f)
                            .fillMaxWidth(),
                    )
                    TransportAndTimeline(
                        project = project,
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier
                            .weight(if (showInspector) 0.22f else 0.50f)
                            .fillMaxWidth(),
                    )
                    if (showInspector) {
                        Surface(
                            color = palette.panel,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .weight(0.36f)
                                .fillMaxWidth(),
                        ) {
                            InspectorDock(
                                state = state,
                                viewModel = viewModel,
                                onPickImage = onPickImage,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorTopBar(
    project: MotionProject,
    showGrid: Boolean,
    tunnelConnected: Boolean,
    onBack: () -> Unit,
    onToggleGrid: () -> Unit,
    onOpenTunnel: () -> Unit,
    onProjectSettings: () -> Unit,
    onExport: () -> Unit,
) {
    val palette = LocalExoPalette.current
    Surface(color = palette.header, modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.text,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${project.width}×${project.height} · ${project.frameRate.numerator}fps",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = palette.textMuted,
                    )
                }
                IconButton(
                    onClick = onOpenTunnel,
                    modifier = Modifier.testTag("editor_tunnel_button"),
                ) {
                    Icon(
                        imageVector = if (tunnelConnected) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                        contentDescription = stringResource(R.string.cd_tunnel_button),
                        tint = if (tunnelConnected) palette.mint else palette.textMuted,
                    )
                }
                IconButton(onClick = onToggleGrid) {
                    Icon(
                        imageVector = Icons.Filled.Grid4x4,
                        contentDescription = "Toggle grid",
                        tint = if (showGrid) palette.accent else palette.textMuted,
                    )
                }
                IconButton(onClick = onProjectSettings) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Project settings",
                        tint = palette.textMuted,
                    )
                }
                IconButton(onClick = onExport, modifier = Modifier.testTag("editor_export_button")) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Export project JSON",
                        tint = palette.accent,
                    )
                }
            }
            HorizontalDivider(color = palette.border)
        }
    }
}

@Composable
private fun StageViewport(
    project: MotionProject,
    state: ExoMotionUiState,
    viewModel: ExoMotionViewModel,
    modifier: Modifier = Modifier,
) {
    val palette = LocalExoPalette.current
    val context = LocalContext.current
    val bitmapCache = remember { mutableStateMapOf<String, ImageBitmap>() }
    val activeStrokePoints = remember { mutableStateListOf<PointF>() }

    // Load media layer bitmaps lazily off the main thread
    val mediaUris = remember(project.layers) {
        project.layers.mapNotNull { it.mediaUri }.distinct()
    }
    LaunchedEffect(mediaUris) {
        for (uriStr in mediaUris) {
            if (uriStr !in bitmapCache) {
                val bmp = withContext(Dispatchers.IO) {
                    try {
                        val uri = Uri.parse(uriStr)
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
                if (bmp != null) bitmapCache[uriStr] = bmp
            }
        }
    }

    val currentProject by rememberUpdatedState(project)
    val currentState by rememberUpdatedState(state)
    val isDrawingMode = state.inspectorOpen && state.inspectorTab == InspectorTab.Drawing &&
        state.selectedLayer?.kind == LayerKind.Drawing

    Box(
        modifier = modifier
            .background(palette.viewport)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val availW = maxWidth
            val availH = maxHeight
            val ratio = project.aspectRatio
            val (stageW, stageH) = if (availW / availH > ratio) {
                (availH * ratio) to availH
            } else {
                availW to (availW / ratio)
            }

            Box(
                modifier = Modifier
                    .size(stageW, stageH)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (project.background.a == 0) palette.surface else project.background.toColor())
                    .border(1.dp, palette.border, RoundedCornerShape(4.dp))
                    .pointerInput(isDrawingMode, state.selectedLayerId) {
                        detectTapGestures { tap ->
                            if (isDrawingMode) return@detectTapGestures
                            val nx = tap.x / size.width.coerceAtLeast(1)
                            val ny = tap.y / size.height.coerceAtLeast(1)
                            val hit = currentProject.layers.firstOrNull { layer ->
                                if (!layer.isActiveAt(currentState.playheadSec)) return@firstOrNull false
                                val s = layer.sampleAt(currentState.playheadSec)
                                val hw = (s.scaleX * 0.5f).coerceAtLeast(0.08f)
                                val hh = (s.scaleY * 0.5f).coerceAtLeast(0.08f)
                                abs(nx - s.x) <= hw && abs(ny - s.y) <= hh
                            }
                            viewModel.selectLayer(hit?.id)
                        }
                    }
                    .pointerInput(isDrawingMode, state.selectedLayerId, state.drawTool, state.brushColor, state.brushSize) {
                        detectDragGestures(
                            onDragStart = { start ->
                                if (isDrawingMode) {
                                    activeStrokePoints.clear()
                                    activeStrokePoints.add(
                                        PointF(
                                            (start.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                            (start.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f),
                                        )
                                    )
                                } else {
                                    viewModel.snapshotForDrag()
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val w = size.width.coerceAtLeast(1).toFloat()
                                val h = size.height.coerceAtLeast(1).toFloat()
                                if (isDrawingMode) {
                                    activeStrokePoints.add(
                                        PointF(
                                            (change.position.x / w).coerceIn(0f, 1f),
                                            (change.position.y / h).coerceIn(0f, 1f),
                                        )
                                    )
                                } else {
                                    val sel = currentState.selectedLayer ?: return@detectDragGestures
                                    val s = sel.sampleAt(currentState.playheadSec)
                                    viewModel.updateSelectedTransform(
                                        recordUndo = false,
                                        x = (s.x + dragAmount.x / w).coerceIn(-0.5f, 1.5f),
                                        y = (s.y + dragAmount.y / h).coerceIn(-0.5f, 1.5f),
                                    )
                                }
                            },
                            onDragEnd = {
                                if (isDrawingMode && activeStrokePoints.size >= 2) {
                                    viewModel.addStrokeToSelectedLayer(
                                        LayerStroke(
                                            points = activeStrokePoints.toList(),
                                            color = currentState.brushColor,
                                            size = currentState.brushSize,
                                            isEraser = currentState.drawTool == DrawTool.Eraser,
                                        )
                                    )
                                    activeStrokePoints.clear()
                                }
                            },
                            onDragCancel = { activeStrokePoints.clear() },
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Transparent checkerboard if alpha == 0
                    if (project.background.a == 0) {
                        val tile = 20f
                        val cols = (w / tile).toInt() + 1
                        val rows = (h / tile).toInt() + 1
                        for (r in 0..rows) {
                            for (c in 0..cols) {
                                if ((r + c) % 2 == 0) {
                                    drawRect(
                                        color = Color.White.copy(alpha = 0.08f),
                                        topLeft = Offset(c * tile, r * tile),
                                        size = Size(tile, tile),
                                    )
                                }
                            }
                        }
                    }

                    // Render layers bottom-to-top
                    for (layer in project.layers.reversed()) {
                        if (!layer.isActiveAt(state.playheadSec)) continue
                        drawLayer(
                            layer = layer,
                            timeSec = state.playheadSec,
                            canvasW = w,
                            canvasH = h,
                            mediaBitmap = layer.mediaUri?.let { bitmapCache[it] },
                            isSelected = layer.id == state.selectedLayerId && !state.playing,
                            accent = palette.mint,
                        )
                    }

                    // Active in-progress drawing stroke
                    if (isDrawingMode && activeStrokePoints.size >= 2) {
                        val path = Path().apply {
                            moveTo(activeStrokePoints[0].x * w, activeStrokePoints[0].y * h)
                            for (i in 1 until activeStrokePoints.size) {
                                lineTo(activeStrokePoints[i].x * w, activeStrokePoints[i].y * h)
                            }
                        }
                        drawPath(
                            path = path,
                            color = if (state.drawTool == DrawTool.Eraser) Color.White.copy(alpha = 0.5f) else state.brushColor.toColor(),
                            style = Stroke(
                                width = state.brushSize * minOf(w, h),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }

                    // Alignment grid overlay
                    if (state.prefs.showGrid) {
                        val lineColor = Color.White.copy(alpha = 0.22f)
                        for (i in 1..2) {
                            drawLine(lineColor, Offset(w * i / 3f, 0f), Offset(w * i / 3f, h), 1.5f)
                            drawLine(lineColor, Offset(0f, h * i / 3f), Offset(w, h * i / 3f), 1.5f)
                        }
                        drawLine(palette.mint.copy(alpha = 0.35f), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), 1.5f)
                        drawLine(palette.mint.copy(alpha = 0.35f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1.5f)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawLayer(
    layer: Layer,
    timeSec: Float,
    canvasW: Float,
    canvasH: Float,
    mediaBitmap: ImageBitmap?,
    isSelected: Boolean,
    accent: Color,
) {
    val s = layer.sampleAt(timeSec)
    val depthScale = (1f + s.z / 10800f).coerceIn(0.1f, 2f)
    val lw = (s.scaleX * depthScale * canvasW).coerceAtLeast(2f)
    val lh = (s.scaleY * depthScale * canvasH).coerceAtLeast(2f)
    val cx = s.x * canvasW
    val cy = s.y * canvasH

    // Inspect active bundled effects for live preview approximations
    val activeFx = layer.effects.filter { it.enabled }
    val glowFx = activeFx.firstOrNull { it.effectType in setOf("glow", "lightglow", "softglow", "deepglow", "warmglow", "edgeglow") }
    val vignetteFx = activeFx.firstOrNull { it.effectType == "vignette" }
    val rgbSplitFx = activeFx.firstOrNull { it.effectType in setOf("rgbsplit", "beatrgbsplit") }
    val pixelateFx = activeFx.firstOrNull { it.effectType in setOf("pixelate", "mosaic") }
    val scanlinesFx = activeFx.firstOrNull { it.effectType in setOf("scanlines", "vhs") }
    val invertFx = activeFx.firstOrNull { it.effectType == "invert" }
    val blinkFx = activeFx.firstOrNull { it.effectType == "blink" }

    val effectiveOpacity = if (blinkFx != null) {
        val freq = blinkFx.floatParams["freq"] ?: 4f
        if ((sin(timeSec * freq * 2f * PI.toFloat()) >= 0f)) s.opacity else s.opacity * 0.15f
    } else s.opacity

    val composeBlend = when (layer.blendMode) {
        LayerBlendMode.Normal -> BlendMode.SrcOver
        LayerBlendMode.Multiply -> BlendMode.Multiply
        LayerBlendMode.Screen -> BlendMode.Screen
        LayerBlendMode.Overlay -> BlendMode.Overlay
        LayerBlendMode.Darken -> BlendMode.Darken
        LayerBlendMode.Lighten -> BlendMode.Lighten
        LayerBlendMode.Difference -> BlendMode.Difference
        LayerBlendMode.Exclusion -> BlendMode.Exclusion
    }

    val fillColor = if (invertFx != null) {
        Color(1f - layer.color.r / 255f, 1f - layer.color.g / 255f, 1f - layer.color.b / 255f, effectiveOpacity)
    } else {
        layer.color.toColor(effectiveOpacity)
    }

    withTransform({
        translate(cx, cy)
        rotate(s.rotation, pivot = Offset.Zero)
    }) {
        when (layer.kind) {
            LayerKind.Shape -> {
                val path = ShapeLibrary.buildPath(layer.shape, lw, lh)

                // Drop shadow
                if (layer.shadowEnabled) {
                    withTransform({ translate(layer.shadowSize * 0.5f, layer.shadowSize * 0.8f) }) {
                        drawPath(path, layer.shadowColor.toColor(layer.shadowAlpha * effectiveOpacity))
                    }
                }
                // Live Glow effect preview
                if (glowFx != null) {
                    val glowCol = glowFx.colorParams["color"]?.toColor(0.32f * effectiveOpacity)
                        ?: Color(1f, 1f, 0.65f, 0.32f * effectiveOpacity)
                    val radiusBoost = (glowFx.floatParams["radius"] ?: 40f).coerceIn(5f, 160f) * 0.25f
                    drawPath(path, glowCol, style = Stroke(width = radiusBoost * 2.2f))
                    drawPath(path, glowCol.copy(alpha = glowCol.alpha * 0.55f), style = Stroke(width = radiusBoost * 4f))
                }
                // RGB Split preview offset ghosts
                if (rgbSplitFx != null) {
                    val offset = (rgbSplitFx.floatParams["strength"] ?: 0.08f) * 80f
                    withTransform({ translate(-offset, 0f) }) {
                        drawPath(path, Color.Red.copy(alpha = 0.35f * effectiveOpacity), blendMode = BlendMode.Screen)
                    }
                    withTransform({ translate(offset, 0f) }) {
                        drawPath(path, Color.Cyan.copy(alpha = 0.35f * effectiveOpacity), blendMode = BlendMode.Screen)
                    }
                }
                // Main fill
                when (layer.fillMode) {
                    FillMode.None -> Unit
                    FillMode.Solid -> drawPath(path, fillColor, blendMode = composeBlend)
                    FillMode.Gradient -> {
                        val c1 = fillColor
                        val c2 = layer.gradientEndColor.toColor(effectiveOpacity)
                        val brush = if (layer.gradientType == GradientType.Radial) {
                            Brush.radialGradient(listOf(c1, c2), center = Offset.Zero, radius = maxOf(lw, lh) * 0.6f)
                        } else {
                            val rad = Math.toRadians(layer.gradientAngle.toDouble())
                            val dx = cos(rad).toFloat() * lw * 0.5f
                            val dy = sin(rad).toFloat() * lh * 0.5f
                            Brush.linearGradient(listOf(c1, c2), start = Offset(-dx, -dy), end = Offset(dx, dy))
                        }
                        drawPath(path, brush, blendMode = composeBlend)
                    }
                }
                // Border stroke
                if (layer.borderEnabled && layer.borderWidth > 0f) {
                    drawPath(
                        path = path,
                        color = layer.borderColor.toColor(effectiveOpacity),
                        style = Stroke(width = layer.borderWidth * 1.5f),
                    )
                }
                // Scanlines overlay preview
                if (scanlinesFx != null) {
                    var y = -lh * 0.5f
                    while (y < lh * 0.5f) {
                        drawLine(Color.Black.copy(alpha = 0.25f), Offset(-lw * 0.5f, y), Offset(lw * 0.5f, y), 1.5f)
                        y += 6f
                    }
                }
                // Pixelate grid hint
                if (pixelateFx != null) {
                    var x = -lw * 0.5f
                    while (x < lw * 0.5f) {
                        drawLine(Color.Black.copy(alpha = 0.14f), Offset(x, -lh * 0.5f), Offset(x, lh * 0.5f), 1f)
                        x += 14f
                    }
                }
                // Vignette overlay hint
                if (vignetteFx != null) {
                    drawPath(
                        path = path,
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)),
                            center = Offset.Zero,
                            radius = maxOf(lw, lh) * 0.62f,
                        ),
                    )
                }
            }
            LayerKind.Text -> {
                val paint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = fillColor.toArgb()
                    textSize = (layer.textSize * (canvasW / 720f)).coerceAtLeast(14f)
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.create(
                        if (layer.textSerif) android.graphics.Typeface.SERIF else android.graphics.Typeface.SANS_SERIF,
                        if (layer.textBold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL,
                    )
                    if (layer.shadowEnabled) {
                        setShadowLayer(
                            layer.shadowSize.coerceAtLeast(2f),
                            0f,
                            layer.shadowSize * 0.25f,
                            layer.shadowColor.toColor(layer.shadowAlpha * effectiveOpacity).toArgb(),
                        )
                    }
                }
                if (glowFx != null) {
                    val glowPaint = android.graphics.Paint(paint).apply {
                        style = android.graphics.Paint.Style.STROKE
                        strokeWidth = 8f
                        color = (glowFx.colorParams["color"]?.toColor(0.45f * effectiveOpacity)
                            ?: Color(1f, 1f, 0.7f, 0.45f)).toArgb()
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        layer.text,
                        0f,
                        -(paint.descent() + paint.ascent()) * 0.5f,
                        glowPaint,
                    )
                }
                drawContext.canvas.nativeCanvas.drawText(
                    layer.text,
                    0f,
                    -(paint.descent() + paint.ascent()) * 0.5f,
                    paint,
                )
            }
            LayerKind.Media -> {
                if (mediaBitmap != null) {
                    drawImage(
                        image = mediaBitmap,
                        dstOffset = IntOffset((-lw * 0.5f).roundToInt(), (-lh * 0.5f).roundToInt()),
                        dstSize = IntSize(lw.roundToInt().coerceAtLeast(1), lh.roundToInt().coerceAtLeast(1)),
                        alpha = effectiveOpacity,
                        blendMode = composeBlend,
                    )
                } else {
                    drawRoundRect(
                        color = layer.kind.timelineColor().copy(alpha = 0.4f),
                        topLeft = Offset(-lw * 0.5f, -lh * 0.5f),
                        size = Size(lw, lh),
                        cornerRadius = CornerRadius(12f, 12f),
                    )
                }
            }
            LayerKind.Drawing -> {
                // Drawing strokes live in composition-normalized coordinates
                withTransform({ translate(-cx, -cy) }) {
                    for (stroke in layer.strokes) {
                        if (stroke.points.size < 2) continue
                        val p = Path().apply {
                            moveTo(stroke.points[0].x * canvasW, stroke.points[0].y * canvasH)
                            for (i in 1 until stroke.points.size) {
                                lineTo(stroke.points[i].x * canvasW, stroke.points[i].y * canvasH)
                            }
                        }
                        drawPath(
                            path = p,
                            color = if (stroke.isEraser) Color.Transparent else stroke.color.toColor(effectiveOpacity),
                            style = Stroke(
                                width = stroke.size * minOf(canvasW, canvasH),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                            blendMode = if (stroke.isEraser) BlendMode.Clear else BlendMode.SrcOver,
                        )
                    }
                }
            }
            LayerKind.Null, LayerKind.Camera, LayerKind.Group -> {
                val c = layer.kind.timelineColor()
                drawRect(
                    color = c.copy(alpha = 0.8f),
                    topLeft = Offset(-lw * 0.5f, -lh * 0.5f),
                    size = Size(lw, lh),
                    style = Stroke(width = 2.5f),
                )
                drawLine(c, Offset(-12f, 0f), Offset(12f, 0f), 2f)
                drawLine(c, Offset(0f, -12f), Offset(0f, 12f), 2f)
            }
        }

        // Selection bounding box & corner handles
        if (isSelected && layer.kind != LayerKind.Drawing) {
            drawRect(
                color = accent,
                topLeft = Offset(-lw * 0.5f, -lh * 0.5f),
                size = Size(lw, lh),
                style = Stroke(width = 2.5f),
            )
            listOf(
                Offset(-lw * 0.5f, -lh * 0.5f),
                Offset(lw * 0.5f, -lh * 0.5f),
                Offset(lw * 0.5f, lh * 0.5f),
                Offset(-lw * 0.5f, lh * 0.5f),
            ).forEach { corner ->
                drawCircle(Color.White, radius = 6f, center = corner)
                drawCircle(accent, radius = 6f, center = corner, style = Stroke(width = 2f))
            }
        }
    }
}

@Composable
private fun TransportAndTimeline(
    project: MotionProject,
    state: ExoMotionUiState,
    viewModel: ExoMotionViewModel,
    modifier: Modifier = Modifier,
) {
    val palette = LocalExoPalette.current
    var layerMenuOpen by remember { mutableStateOf(false) }

    Box(modifier = modifier.background(palette.tracks)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 7-slot Transport Bar matching mobile.rs
            Surface(color = palette.panel, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    IconButton(onClick = { viewModel.undo() }, enabled = state.undoStack.isNotEmpty()) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = stringResource(R.string.editor_undo),
                            tint = if (state.undoStack.isNotEmpty()) palette.text else palette.textDim,
                        )
                    }
                    IconButton(onClick = { viewModel.redo() }, enabled = state.redoStack.isNotEmpty()) {
                        Icon(
                            Icons.AutoMirrored.Filled.Redo,
                            contentDescription = stringResource(R.string.editor_redo),
                            tint = if (state.redoStack.isNotEmpty()) palette.text else palette.textDim,
                        )
                    }
                    IconButton(onClick = { viewModel.jumpMarker(false) }) {
                        Icon(
                            Icons.Filled.SkipPrevious,
                            contentDescription = stringResource(R.string.editor_prev_marker),
                            tint = palette.text,
                        )
                    }
                    IconButton(
                        onClick = { viewModel.togglePlayback() },
                        modifier = Modifier.testTag("editor_play_button"),
                    ) {
                        Icon(
                            imageVector = if (state.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.editor_play_pause),
                            tint = if (state.playing) palette.mint else palette.text,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    IconButton(onClick = { viewModel.jumpMarker(true) }) {
                        Icon(
                            Icons.Filled.SkipNext,
                            contentDescription = stringResource(R.string.editor_next_marker),
                            tint = palette.text,
                        )
                    }
                    Box {
                        IconButton(onClick = { layerMenuOpen = true }) {
                            Icon(
                                Icons.Filled.MoreVert,
                                contentDescription = stringResource(R.string.editor_layer_menu),
                                tint = palette.text,
                            )
                        }
                        DropdownMenu(expanded = layerMenuOpen, onDismissRequest = { layerMenuOpen = false }) {
                            val sel = state.selectedLayer
                            DropdownMenuItem(
                                text = { Text("Add Layer") },
                                leadingIcon = { Icon(Icons.Filled.Add, null) },
                                onClick = {
                                    layerMenuOpen = false
                                    viewModel.openAddLayerSheet()
                                },
                            )
                            if (sel != null) {
                                DropdownMenuItem(
                                    text = { Text("Duplicate Layer") },
                                    leadingIcon = { Icon(Icons.Filled.ContentCopy, null) },
                                    onClick = {
                                        layerMenuOpen = false
                                        viewModel.duplicateSelectedLayer()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Bring Forward") },
                                    leadingIcon = { Icon(Icons.Filled.ArrowUpward, null) },
                                    onClick = {
                                        layerMenuOpen = false
                                        viewModel.moveLayerOrder(sel.id, true)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Send Backward") },
                                    leadingIcon = { Icon(Icons.Filled.ArrowDownward, null) },
                                    onClick = {
                                        layerMenuOpen = false
                                        viewModel.moveLayerOrder(sel.id, false)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete Layer", color = palette.danger) },
                                    leadingIcon = { Icon(Icons.Filled.Delete, null, tint = palette.danger) },
                                    onClick = {
                                        layerMenuOpen = false
                                        viewModel.deleteSelectedLayer()
                                    },
                                )
                            }
                        }
                    }
                    IconButton(onClick = { viewModel.setLooping(!state.prefs.looping) }) {
                        Icon(
                            Icons.Filled.Repeat,
                            contentDescription = "Loop playback",
                            tint = if (state.prefs.looping) palette.accent else palette.textDim,
                        )
                    }
                }
            }
            HorizontalDivider(color = palette.border)

            // Scrubbable Time Ruler + Beat Marker badge
            val hasMarker = project.markers.any { abs(it - state.playheadSec) < 0.06f }
            val currentDuration by rememberUpdatedState(project.durationSec)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .background(palette.panelAlt)
                    .pointerInput(project.durationSec) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            viewModel.seek(frac * currentDuration)
                        }
                    }
                    .pointerInput(project.durationSec) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            viewModel.seek(frac * currentDuration)
                        }
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val totalTicks = (project.durationSec * 4).toInt().coerceAtLeast(4)
                    for (i in 0..totalTicks) {
                        val x = (i / totalTicks.toFloat()) * w
                        val major = i % 4 == 0
                        drawLine(
                            color = palette.textMuted.copy(alpha = if (major) 0.7f else 0.35f),
                            start = Offset(x, 0f),
                            end = Offset(x, if (major) h * 0.45f else h * 0.25f),
                            strokeWidth = if (major) 2f else 1f,
                        )
                    }
                    // Beat markers
                    for (m in project.markers) {
                        val mx = (m / project.durationSec.coerceAtLeast(0.1f)) * w
                        drawLine(palette.marker, Offset(mx, 0f), Offset(mx, h), strokeWidth = 3f)
                        drawCircle(palette.marker, radius = 4.5f, center = Offset(mx, 6f))
                    }
                    // Playhead line
                    val px = (state.playheadSec / project.durationSec.coerceAtLeast(0.1f)) * w
                    drawLine(
                        color = if (hasMarker) palette.marker else palette.text,
                        start = Offset(px, 0f),
                        end = Offset(px, h),
                        strokeWidth = 3f,
                    )
                }

                // Tappable Timecode badge (toggles marker at playhead!)
                Surface(
                    onClick = { viewModel.toggleMarkerAtPlayhead() },
                    shape = RoundedCornerShape(6.dp),
                    color = palette.surface,
                    border = if (hasMarker) BorderStroke(1.dp, palette.marker) else BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .minimumInteractiveComponentSize()
                        .testTag("timeline_timecode_badge"),
                ) {
                    Text(
                        text = formatTimecode(state.playheadSec),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = if (hasMarker) palette.marker else palette.text,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            HorizontalDivider(color = palette.border)

            // Color-coded Layer Track List
            if (project.layers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No layers yet — tap + to add a shape, text, or image",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    itemsIndexed(project.layers, key = { _, l -> l.id }) { _, layer ->
                        TimelineLayerRow(
                            layer = layer,
                            durationSec = project.durationSec,
                            playheadSec = state.playheadSec,
                            selected = layer.id == state.selectedLayerId,
                            onSelect = { viewModel.selectLayer(layer.id) },
                            onToggleVisible = { viewModel.toggleLayerVisibility(layer.id) },
                            onTimingChange = { s, e -> viewModel.updateLayerTiming(layer.id, s, e) },
                        )
                    }
                }
            }
        }

        // Floating Mint + Add Layer button when inspector is closed (matching mobile.rs)
        if (!state.inspectorOpen) {
            Surface(
                onClick = { viewModel.openAddLayerSheet() },
                shape = CircleShape,
                color = palette.panel,
                border = BorderStroke(2.dp, palette.mint),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
                    .size(50.dp)
                    .testTag("editor_add_layer_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.editor_add_layer),
                        tint = palette.mint,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineLayerRow(
    layer: Layer,
    durationSec: Float,
    playheadSec: Float,
    selected: Boolean,
    onSelect: () -> Unit,
    onToggleVisible: () -> Unit,
    onTimingChange: (start: Float, end: Float) -> Unit,
) {
    val palette = LocalExoPalette.current
    val trackColor = layer.kind.timelineColor()
    val currentLayer by rememberUpdatedState(layer)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(if (selected) palette.navActiveBg else palette.panel)
            .clickable(onClick = onSelect)
            .padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onToggleVisible) {
            Icon(
                imageVector = if (layer.visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                contentDescription = if (layer.visible) "Hide layer" else "Show layer",
                tint = if (layer.visible) palette.textMuted else palette.textDim,
                modifier = Modifier.size(18.dp),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(30.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.surface.copy(alpha = 0.45f))
                .pointerInput(layer.id, durationSec) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val dt = (dragAmount.x / size.width.coerceAtLeast(1)) * durationSec
                        val cur = currentLayer
                        val len = cur.endSec - cur.startSec
                        val newStart = (cur.startSec + dt).coerceIn(0f, (durationSec - len).coerceAtLeast(0f))
                        onTimingChange(newStart, newStart + len)
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val x0 = (layer.startSec / durationSec.coerceAtLeast(0.1f)) * w
                val x1 = (layer.endSec / durationSec.coerceAtLeast(0.1f)) * w
                drawRoundRect(
                    color = trackColor.copy(alpha = if (layer.visible) 0.88f else 0.32f),
                    topLeft = Offset(x0, 1f),
                    size = Size((x1 - x0).coerceAtLeast(14f), h - 2f),
                    cornerRadius = CornerRadius(8f, 8f),
                )
                if (selected) {
                    drawRoundRect(
                        color = palette.mint,
                        topLeft = Offset(x0, 1f),
                        size = Size((x1 - x0).coerceAtLeast(14f), h - 2f),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = Stroke(width = 2.5f),
                    )
                }
                // Keyframe diamonds along clip
                val keyTimes = (layer.transformKeyframes.map { it.timeSec } + layer.opacityKeyframes.map { it.timeSec }).distinct()
                for (kt in keyTimes) {
                    val kx = (kt / durationSec.coerceAtLeast(0.1f)) * w
                    val cy = h * 0.5f
                    val d = 6.5f
                    val diamond = Path().apply {
                        moveTo(kx, cy - d)
                        lineTo(kx + d, cy)
                        lineTo(kx, cy + d)
                        lineTo(kx - d, cy)
                        close()
                    }
                    drawPath(diamond, palette.mint)
                    drawPath(diamond, Color.Black.copy(alpha = 0.6f), style = Stroke(width = 1.2f))
                }
                // Playhead line inside track
                val px = (playheadSec / durationSec.coerceAtLeast(0.1f)) * w
                drawLine(palette.text.copy(alpha = 0.65f), Offset(px, 0f), Offset(px, h), strokeWidth = 2f)
            }
            Text(
                text = layer.name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(horizontal = 10.dp),
            )
        }
    }
}
