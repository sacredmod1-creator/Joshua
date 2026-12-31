package com.example.exomotion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.BorderStyle
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.exomotion.data.EffectCatalog
import com.example.exomotion.data.EffectParamSpec
import com.example.exomotion.data.EffectSpec
import com.example.exomotion.model.AddSubTab
import com.example.exomotion.model.BorderPosition
import com.example.exomotion.model.DrawTool
import com.example.exomotion.model.EasingPreset
import com.example.exomotion.model.FillMode
import com.example.exomotion.model.GradientType
import com.example.exomotion.model.InspectorTab
import com.example.exomotion.model.Layer
import com.example.exomotion.model.LayerBlendMode
import com.example.exomotion.model.LayerEffect
import com.example.exomotion.model.LayerKind
import com.example.exomotion.model.MotionCurve
import com.example.exomotion.model.ShapeLibrary
import com.example.exomotion.model.TransformSubTab
import com.example.exomotion.model.hasOpacityKeyframeNear
import com.example.exomotion.model.hasTransformKeyframeNear
import com.example.exomotion.model.sampleAt
import com.example.exomotion.ui.components.ColorSwatchRow
import com.example.exomotion.ui.theme.JetBrainsMonoFontFamily
import com.example.exomotion.ui.theme.LocalExoPalette
import com.example.exomotion.ui.viewmodel.ExoMotionUiState
import com.example.exomotion.ui.viewmodel.ExoMotionViewModel

@Composable
fun InspectorDock(
    state: ExoMotionUiState,
    viewModel: ExoMotionViewModel,
    onPickImage: () -> Unit,
) {
    val palette = LocalExoPalette.current
    val title = when {
        state.curveEditorOpen -> "Easing Curve"
        state.inspectorTab == InspectorTab.Add -> "Add Layer"
        state.inspectorTab == InspectorTab.EditShape && state.selectedLayer?.kind == LayerKind.Text -> "Edit Text"
        else -> state.inspectorTab.label
    }

    Column(modifier = Modifier.fillMaxSize().background(palette.panel)) {
        // Dock Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(palette.header)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { viewModel.editorNavigateBack() }) {
                Icon(
                    imageVector = if (state.inspectorTab == InspectorTab.LayerActions || state.inspectorTab == InspectorTab.Add) {
                        Icons.Filled.Close
                    } else {
                        Icons.AutoMirrored.Filled.ArrowBack
                    },
                    contentDescription = "Back",
                    tint = palette.textMuted,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.text,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val sel = state.selectedLayer
            if (sel != null && state.inspectorTab == InspectorTab.Effects) {
                TextButton(
                    onClick = { viewModel.setInspectorTab(InspectorTab.Browser) },
                    modifier = Modifier.testTag("add_effect_button"),
                ) {
                    Icon(Icons.Filled.Add, null, tint = palette.mint, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Effect", color = palette.mint)
                }
            }
        }
        HorizontalDivider(color = palette.border)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.curveEditorOpen -> CurveEditorPanel(state = state, viewModel = viewModel)
                state.inspectorTab == InspectorTab.Add -> AddLayerPanel(
                    state = state,
                    viewModel = viewModel,
                    onPickImage = onPickImage,
                )
                state.selectedLayer == null -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Select a layer to inspect", color = palette.textMuted)
                }
                else -> when (state.inspectorTab) {
                    InspectorTab.LayerActions -> LayerActionsPanel(state.selectedLayer!!, viewModel)
                    InspectorTab.Transform -> TransformPanel(state, state.selectedLayer!!, viewModel)
                    InspectorTab.ColorFill -> ColorFillPanel(state.selectedLayer!!, viewModel)
                    InspectorTab.BorderShadow -> BorderShadowPanel(state.selectedLayer!!, viewModel)
                    InspectorTab.Blending -> BlendingPanel(state, state.selectedLayer!!, viewModel)
                    InspectorTab.EditShape -> EditShapeOrTextPanel(state.selectedLayer!!, viewModel)
                    InspectorTab.Speed -> SpeedPanel(state.selectedLayer!!, viewModel)
                    InspectorTab.Drawing -> DrawingToolPanel(state, viewModel)
                    InspectorTab.Effects -> EffectsStackPanel(state, state.selectedLayer!!, viewModel)
                    InspectorTab.Browser -> EffectBrowserPanel(state, viewModel)
                    InspectorTab.Add -> Unit
                }
            }
        }
    }
}

@Composable
private fun AddLayerPanel(
    state: ExoMotionUiState,
    viewModel: ExoMotionViewModel,
    onPickImage: () -> Unit,
) {
    val palette = LocalExoPalette.current
    Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AddSubTab.entries) { tab ->
                FilterChip(
                    selected = state.addSubTab == tab,
                    onClick = { viewModel.setAddSubTab(tab) },
                    label = { Text(tab.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentSoft,
                        selectedLabelColor = palette.accent,
                    ),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        when (state.addSubTab) {
            AddSubTab.Shape -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 72.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(ShapeLibrary.ALL_SHAPES) { shapeName ->
                        Surface(
                            onClick = { viewModel.addShapeLayer(shapeName) },
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surface,
                            modifier = Modifier
                                .height(68.dp)
                                .testTag("add_shape_${shapeName.lowercase().replace(" ", "_")}"),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Canvas(modifier = Modifier.size(28.dp)) {
                                    translate(size.width * 0.5f, size.height * 0.5f) {
                                        val path = ShapeLibrary.buildPath(shapeName, size.width, size.height)
                                        drawPath(path, palette.text)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = shapeName,
                                    fontSize = 10.sp,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            AddSubTab.Object -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickAddRow(Icons.Filled.TextFields, "Text", "Add animated title or caption") {
                        viewModel.addTextLayer("New Title")
                    }
                    QuickAddRow(Icons.Filled.OpenWith, "Null", "Parent helper for grouped transforms") {
                        viewModel.addObjectLayer(LayerKind.Null)
                    }
                    QuickAddRow(Icons.Filled.Videocam, "Camera", "Scene camera rig reference") {
                        viewModel.addObjectLayer(LayerKind.Camera)
                    }
                    QuickAddRow(Icons.Filled.Layers, "Group", "Organize related layers") {
                        viewModel.addObjectLayer(LayerKind.Group)
                    }
                }
            }
            AddSubTab.Media -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAddRow(Icons.Filled.Image, "Photo Picker", "Import a photo from your device (zero permissions)") {
                        onPickImage()
                    }
                }
            }
            AddSubTab.Drawing -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAddRow(Icons.Filled.Brush, "Freehand Drawing", "Sketch directly on the preview stage") {
                        viewModel.addDrawingLayer()
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAddRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val palette = LocalExoPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = palette.surface,
        modifier = Modifier.fillMaxWidth().height(60.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = palette.mint, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = palette.text)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
            }
        }
    }
}

private data class ActionTile(val label: String, val icon: ImageVector, val tab: InspectorTab?, val onClick: (() -> Unit)? = null)

@Composable
private fun LayerActionsPanel(layer: Layer, viewModel: ExoMotionViewModel) {
    val palette = LocalExoPalette.current
    val tiles = listOf(
        ActionTile("Move & Transform", Icons.Filled.OpenWith, InspectorTab.Transform),
        ActionTile("Effects", Icons.Filled.AutoAwesome, InspectorTab.Effects),
        ActionTile("Color & Fill", Icons.Filled.ColorLens, InspectorTab.ColorFill),
        ActionTile("Blending & Opacity", Icons.Filled.Opacity, InspectorTab.Blending),
        ActionTile("Border & Shadow", Icons.Filled.BorderStyle, InspectorTab.BorderShadow),
        ActionTile(
            if (layer.kind == LayerKind.Text) "Edit Text" else if (layer.kind == LayerKind.Drawing) "Draw" else "Edit Shape",
            if (layer.kind == LayerKind.Drawing) Icons.Filled.Brush else Icons.Filled.Edit,
            if (layer.kind == LayerKind.Drawing) InspectorTab.Drawing else InspectorTab.EditShape,
        ),
        ActionTile("Speed", Icons.Filled.Speed, InspectorTab.Speed),
        ActionTile("Duplicate", Icons.Filled.ContentCopy, null) { viewModel.duplicateSelectedLayer() },
        ActionTile("Delete", Icons.Filled.Delete, null) { viewModel.deleteSelectedLayer() },
    )

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 104.dp),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(tiles) { tile ->
            val isDanger = tile.label == "Delete"
            Surface(
                onClick = {
                    if (tile.onClick != null) tile.onClick.invoke()
                    else if (tile.tab != null) viewModel.setInspectorTab(tile.tab)
                },
                shape = RoundedCornerShape(12.dp),
                color = if (isDanger) palette.dangerSoft else palette.surface,
                modifier = Modifier
                    .height(68.dp)
                    .testTag("action_${tile.label.lowercase().replace(" ", "_").replace("&", "and")}"),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = tile.label,
                        tint = if (isDanger) palette.danger else palette.text,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tile.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isDanger) palette.danger else palette.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TransformPanel(state: ExoMotionUiState, layer: Layer, viewModel: ExoMotionViewModel) {
    val palette = LocalExoPalette.current
    val fps = state.activeProject?.frameRate?.fps ?: 30f
    val hasKey = layer.hasTransformKeyframeNear(state.playheadSec, fps)
    val s = layer.sampleAt(state.playheadSec)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(TransformSubTab.entries) { sub ->
                    FilterChip(
                        selected = state.transformSubTab == sub,
                        onClick = { viewModel.setTransformSubTab(sub) },
                        label = { Text(sub.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accentSoft,
                            selectedLabelColor = palette.accent,
                        ),
                    )
                }
            }
            // Keyframe Diamond Toggle
            Surface(
                onClick = { viewModel.toggleTransformKeyframe() },
                shape = RoundedCornerShape(10.dp),
                color = if (hasKey) palette.accentSoft else palette.surface,
                border = BorderStroke(1.dp, if (hasKey) palette.mint else palette.border),
                modifier = Modifier.size(48.dp).testTag("transform_keyframe_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val r = 6.dp.toPx()
                        val d = Path().apply {
                            moveTo(cx, cy - r)
                            lineTo(cx + r, cy)
                            lineTo(cx, cy + r)
                            lineTo(cx - r, cy)
                            close()
                        }
                        if (hasKey) drawPath(d, palette.mint)
                        else drawPath(d, palette.textMuted, style = Stroke(width = 2.5f))
                    }
                }
            }
        }

        when (state.transformSubTab) {
            TransformSubTab.Position -> {
                LabeledSlider("Position X", s.x, -0.2f..1.2f, "${String.format("%.2f", s.x)}") {
                    viewModel.updateSelectedTransform(x = it)
                }
                LabeledSlider("Position Y", s.y, -0.2f..1.2f, "${String.format("%.2f", s.y)}") {
                    viewModel.updateSelectedTransform(y = it)
                }
                LabeledSlider("Depth Z", s.z, -2000f..2000f, "${s.z.toInt()}") {
                    viewModel.updateSelectedTransform(z = it)
                }
            }
            TransformSubTab.Rotation -> {
                LabeledSlider("Angle", s.rotation, -360f..360f, "${String.format("%.0f°", s.rotation)}") {
                    viewModel.updateSelectedTransform(rotation = it)
                }
            }
            TransformSubTab.Scale -> {
                LabeledSlider("Width", s.scaleX, 0.04f..2.0f, "${(s.scaleX * 100).toInt()}%") {
                    if (layer.aspectLock && s.scaleX > 0.01f) {
                        val ratio = it / s.scaleX
                        viewModel.updateSelectedTransform(scaleX = it, scaleY = s.scaleY * ratio)
                    } else {
                        viewModel.updateSelectedTransform(scaleX = it)
                    }
                }
                LabeledSlider("Height", s.scaleY, 0.04f..2.0f, "${(s.scaleY * 100).toInt()}%") {
                    viewModel.updateSelectedTransform(scaleY = it)
                }
            }
            TransformSubTab.Skew -> {
                LabeledSlider("Skew X", s.skewX, -60f..60f, "${String.format("%.0f°", s.skewX)}") {
                    viewModel.updateSelectedTransform(skewX = it)
                }
                LabeledSlider("Skew Y", s.skewY, -60f..60f, "${String.format("%.0f°", s.skewY)}") {
                    viewModel.updateSelectedTransform(skewY = it)
                }
            }
        }

        Surface(
            onClick = { viewModel.toggleCurveEditor(true) },
            shape = RoundedCornerShape(10.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_curve_editor_button"),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Timeline, null, tint = palette.mint, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Easing Curve: ${layer.transformCurve.preset.label}", color = palette.text, modifier = Modifier.weight(1f))
                Text("Edit ›", color = palette.accent, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun CurveEditorPanel(state: ExoMotionUiState, viewModel: ExoMotionViewModel) {
    val palette = LocalExoPalette.current
    val layer = state.selectedLayer ?: return
    val curve = layer.transformCurve
    val currentCurve by rememberUpdatedState(curve)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(EasingPreset.entries) { preset ->
                FilterChip(
                    selected = curve.preset == preset,
                    onClick = { viewModel.setTransformCurve(curve.copy(preset = preset)) },
                    label = { Text(preset.label) },
                )
            }
        }

        // Interactive Cubic Bezier / Easing Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.inputBg)
                .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                .pointerInput(curve.preset) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val ny = (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(-0.4f, 1.4f)
                        val c = currentCurve
                        val d1 = kotlin.math.hypot(nx - c.x1, ny - c.y1)
                        val d2 = kotlin.math.hypot(nx - c.x2, ny - c.y2)
                        val next = if (d1 <= d2) {
                            c.copy(preset = EasingPreset.Bezier, x1 = nx, y1 = ny)
                        } else {
                            c.copy(preset = EasingPreset.Bezier, x2 = nx, y2 = ny)
                        }
                        viewModel.setTransformCurve(next)
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                val w = size.width
                val h = size.height
                // Grid lines
                for (i in 0..4) {
                    val f = i / 4f
                    drawLine(palette.border, Offset(w * f, 0f), Offset(w * f, h), 1f)
                    drawLine(palette.border, Offset(0f, h * f), Offset(w, h * f), 1f)
                }
                // Diagonal linear reference
                drawLine(palette.textDim.copy(alpha = 0.5f), Offset(0f, h), Offset(w, 0f), 1.5f)
                // Sampled curve path
                val path = Path()
                for (i in 0..64) {
                    val u = i / 64f
                    val v = curve.sample(u)
                    val pt = Offset(u * w, (1f - v) * h)
                    if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                }
                drawPath(path, palette.mint, style = Stroke(width = 4f))

                // Draggable Bezier handles
                if (curve.preset == EasingPreset.Bezier) {
                    val h1 = Offset(curve.x1 * w, (1f - curve.y1) * h)
                    val h2 = Offset(curve.x2 * w, (1f - curve.y2) * h)
                    drawLine(palette.textMuted, Offset(0f, h), h1, 2f)
                    drawLine(palette.textMuted, Offset(w, 0f), h2, 2f)
                    drawCircle(palette.mint, 10f, h1)
                    drawCircle(palette.ink, 5f, h1)
                    drawCircle(Color(132, 166, 255), 10f, h2)
                    drawCircle(palette.ink, 5f, h2)
                }
            }
        }
        Text(
            text = "Drag handles to customize cubic bezier (${String.format("%.2f, %.2f, %.2f, %.2f", curve.x1, curve.y1, curve.x2, curve.y2)})",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            color = palette.textMuted,
        )
    }
}

@Composable
private fun ColorFillPanel(layer: Layer, viewModel: ExoMotionViewModel) {
    val palette = LocalExoPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FillMode.entries.forEach { mode ->
                FilterChip(
                    selected = layer.fillMode == mode,
                    onClick = { viewModel.updateLayer { it.copy(fillMode = mode) } },
                    label = { Text(mode.label) },
                )
            }
        }
        if (layer.fillMode != FillMode.None) {
            Text("Primary Color  (${layer.color.toHex()})", style = MaterialTheme.typography.titleSmall, color = palette.textMuted)
            ColorSwatchRow(selected = layer.color) { c -> viewModel.updateLayer { it.copy(color = c) } }
        }
        if (layer.fillMode == FillMode.Gradient) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GradientType.entries.forEach { type ->
                    FilterChip(
                        selected = layer.gradientType == type,
                        onClick = { viewModel.updateLayer { it.copy(gradientType = type) } },
                        label = { Text(type.label) },
                    )
                }
            }
            Text("End Color  (${layer.gradientEndColor.toHex()})", style = MaterialTheme.typography.titleSmall, color = palette.textMuted)
            ColorSwatchRow(selected = layer.gradientEndColor) { c -> viewModel.updateLayer { it.copy(gradientEndColor = c) } }
            LabeledSlider("Angle", layer.gradientAngle, 0f..360f, "${layer.gradientAngle.toInt()}°") {
                viewModel.updateLayer(recordUndo = false) { l -> l.copy(gradientAngle = it) }
            }
        }
    }
}

@Composable
private fun BorderShadowPanel(layer: Layer, viewModel: ExoMotionViewModel) {
    val palette = LocalExoPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Stroke / Border", style = MaterialTheme.typography.titleMedium, color = palette.text, modifier = Modifier.weight(1f))
            Switch(
                checked = layer.borderEnabled,
                onCheckedChange = { on -> viewModel.updateLayer { it.copy(borderEnabled = on) } },
                colors = SwitchDefaults.colors(checkedThumbColor = palette.ink, checkedTrackColor = palette.mint),
            )
        }
        if (layer.borderEnabled) {
            LabeledSlider("Width", layer.borderWidth, 1f..28f, "${String.format("%.1f", layer.borderWidth)} px") {
                viewModel.updateLayer(recordUndo = false) { l -> l.copy(borderWidth = it) }
            }
            ColorSwatchRow(selected = layer.borderColor) { c -> viewModel.updateLayer { it.copy(borderColor = c) } }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BorderPosition.entries.forEach { pos ->
                    FilterChip(
                        selected = layer.borderPosition == pos,
                        onClick = { viewModel.updateLayer { it.copy(borderPosition = pos) } },
                        label = { Text(pos.label) },
                    )
                }
            }
        }
        HorizontalDivider(color = palette.border)
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Drop Shadow", style = MaterialTheme.typography.titleMedium, color = palette.text, modifier = Modifier.weight(1f))
            Switch(
                checked = layer.shadowEnabled,
                onCheckedChange = { on -> viewModel.updateLayer { it.copy(shadowEnabled = on) } },
                colors = SwitchDefaults.colors(checkedThumbColor = palette.ink, checkedTrackColor = palette.mint),
            )
        }
        if (layer.shadowEnabled) {
            LabeledSlider("Size", layer.shadowSize, 1f..40f, "${layer.shadowSize.toInt()} px") {
                viewModel.updateLayer(recordUndo = false) { l -> l.copy(shadowSize = it) }
            }
            LabeledSlider("Alpha", layer.shadowAlpha, 0f..1f, "${(layer.shadowAlpha * 100).toInt()}%") {
                viewModel.updateLayer(recordUndo = false) { l -> l.copy(shadowAlpha = it) }
            }
        }
    }
}

@Composable
private fun BlendingPanel(state: ExoMotionUiState, layer: Layer, viewModel: ExoMotionViewModel) {
    val palette = LocalExoPalette.current
    val fps = state.activeProject?.frameRate?.fps ?: 30f
    val hasKey = layer.hasOpacityKeyframeNear(state.playheadSec, fps)
    val opacity = layer.sampleAt(state.playheadSec).opacity

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Opacity: ${(opacity * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = palette.text, modifier = Modifier.weight(1f))
            TextButton(onClick = { viewModel.toggleOpacityKeyframe() }) {
                Text(if (hasKey) "Remove Key" else "+ Keyframe", color = palette.mint)
            }
        }
        Slider(
            value = opacity,
            onValueChange = { viewModel.updateSelectedOpacity(it) },
            colors = SliderDefaults.colors(thumbColor = palette.mint, activeTrackColor = palette.mint),
        )
        Text("Blend Mode", style = MaterialTheme.typography.titleSmall, color = palette.textMuted)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(LayerBlendMode.entries) { mode ->
                FilterChip(
                    selected = layer.blendMode == mode,
                    onClick = { viewModel.updateLayer { it.copy(blendMode = mode) } },
                    label = { Text(mode.label) },
                )
            }
        }
    }
}

@Composable
private fun EditShapeOrTextPanel(layer: Layer, viewModel: ExoMotionViewModel) {
    val palette = LocalExoPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (layer.kind == LayerKind.Text) {
            OutlinedTextField(
                value = layer.text,
                onValueChange = { txt -> viewModel.updateLayer(recordUndo = false) { it.copy(text = txt, name = txt.take(18).ifEmpty { "Text" }) } },
                label = { Text("Text content") },
                modifier = Modifier.fillMaxWidth(),
            )
            LabeledSlider("Font size", layer.textSize, 16f..140f, "${layer.textSize.toInt()} pt") {
                viewModel.updateLayer(recordUndo = false) { l -> l.copy(textSize = it) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = layer.textBold,
                    onClick = { viewModel.updateLayer { it.copy(textBold = !it.textBold) } },
                    label = { Text("Bold") },
                )
                FilterChip(
                    selected = layer.textSerif,
                    onClick = { viewModel.updateLayer { it.copy(textSerif = !it.textSerif) } },
                    label = { Text("Serif (Lora)") },
                )
            }
        } else {
            Text("Shape Silhouette", style = MaterialTheme.typography.titleSmall, color = palette.textMuted)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ShapeLibrary.ALL_SHAPES) { shapeName ->
                    FilterChip(
                        selected = layer.shape == shapeName,
                        onClick = { viewModel.updateLayer { it.copy(shape = shapeName, name = shapeName) } },
                        label = { Text(shapeName) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedPanel(layer: Layer, viewModel: ExoMotionViewModel) {
    val palette = LocalExoPalette.current
    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LabeledSlider("Playback Speed", layer.speed, 0.25f..4.0f, "${String.format("%.2fx", layer.speed)}") {
            viewModel.updateLayer(recordUndo = false) { l -> l.copy(speed = it) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { sp ->
                FilterChip(
                    selected = kotlin.math.abs(layer.speed - sp) < 0.05f,
                    onClick = { viewModel.updateLayer { it.copy(speed = sp) } },
                    label = { Text("${sp}x") },
                )
            }
        }
        Text("Duration: ${String.format("%.2f s", layer.endSec - layer.startSec)}", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = palette.textMuted)
    }
}

@Composable
private fun DrawingToolPanel(state: ExoMotionUiState, viewModel: ExoMotionViewModel) {
    val palette = LocalExoPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DrawTool.entries.forEach { tool ->
                FilterChip(
                    selected = state.drawTool == tool,
                    onClick = { viewModel.setDrawTool(tool) },
                    label = { Text(tool.label) },
                )
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { viewModel.clearDrawingStrokes() }) {
                Text("Clear", color = palette.danger)
            }
        }
        LabeledSlider("Brush Size", state.brushSize, 0.005f..0.07f, "${(state.brushSize * 1000).toInt()} px") {
            viewModel.setBrushSize(it)
        }
        ColorSwatchRow(selected = state.brushColor) { viewModel.setBrushColor(it) }
        Text("Draw directly on the preview stage above.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
    }
}

@Composable
private fun EffectsStackPanel(state: ExoMotionUiState, layer: Layer, viewModel: ExoMotionViewModel) {
    val palette = LocalExoPalette.current
    if (layer.effects.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.BlurOn, null, tint = palette.textMuted, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(8.dp))
            Text("No effects on this layer", style = MaterialTheme.typography.titleMedium, color = palette.text)
            Spacer(Modifier.height(4.dp))
            Text("Browse ${state.effectSpecs.size} bundled EmoMotion effects.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { viewModel.setInspectorTab(InspectorTab.Browser) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.mint, contentColor = palette.ink),
            ) {
                Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Effect")
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(layer.effects, key = { it.id }) { fx ->
            val spec = state.effectSpecs.firstOrNull { it.id == fx.effectType }
            val expanded = state.expandedEffectId == fx.id
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.card,
                border = BorderStroke(1.dp, if (expanded) palette.mint else palette.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setExpandedEffect(fx.id) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Switch(
                            checked = fx.enabled,
                            onCheckedChange = { viewModel.toggleEffectEnabled(fx.id) },
                            colors = SwitchDefaults.colors(checkedThumbColor = palette.ink, checkedTrackColor = palette.mint),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(fx.name, style = MaterialTheme.typography.titleMedium, color = palette.text, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.removeEffect(fx.id) }) {
                            Icon(Icons.Filled.Delete, "Remove effect", tint = palette.danger, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (expanded && spec != null) {
                        Spacer(Modifier.height(6.dp))
                        HorizontalDivider(color = palette.border)
                        Spacer(Modifier.height(8.dp))
                        spec.params.forEach { param ->
                            DynamicEffectParamControl(param, fx) { updater ->
                                viewModel.updateEffect(fx.id, recordUndo = false, transform = updater)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DynamicEffectParamControl(
    param: EffectParamSpec,
    effect: LayerEffect,
    onUpdate: ((LayerEffect) -> LayerEffect) -> Unit,
) {
    val palette = LocalExoPalette.current
    when (param.type) {
        "float", "angle" -> {
            val value = effect.floatParams[param.id] ?: param.defaultFloat
            val rangeMax = if (param.max > param.min) param.max else param.min + 1f
            val readout = when {
                param.percent -> "${(value * 100).toInt()}%"
                param.type == "angle" -> "${value.toInt()}°"
                else -> String.format("%.2f", value)
            }
            LabeledSlider(param.label, value.coerceIn(param.min, rangeMax), param.min..rangeMax, readout) { v ->
                onUpdate { it.copy(floatParams = it.floatParams + (param.id to v)) }
            }
        }
        "switch" -> {
            val checked = effect.boolParams[param.id] ?: param.defaultBool
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(param.label, style = MaterialTheme.typography.bodyMedium, color = palette.text, modifier = Modifier.weight(1f))
                Switch(
                    checked = checked,
                    onCheckedChange = { v -> onUpdate { it.copy(boolParams = it.boolParams + (param.id to v)) } },
                )
            }
        }
        "choice" -> {
            val selectedIdx = effect.choiceParams[param.id] ?: param.defaultChoice
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(param.label, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(param.options.size) { idx ->
                        FilterChip(
                            selected = selectedIdx == idx,
                            onClick = { onUpdate { it.copy(choiceParams = it.choiceParams + (param.id to idx)) } },
                            label = { Text(param.options[idx]) },
                        )
                    }
                }
            }
        }
        "color" -> {
            val col = effect.colorParams[param.id] ?: param.defaultColor
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${param.label} (${col.toHex()})", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                ColorSwatchRow(selected = col) { c ->
                    onUpdate { it.copy(colorParams = it.colorParams + (param.id to c)) }
                }
            }
        }
    }
}

@Composable
private fun EffectBrowserPanel(state: ExoMotionUiState, viewModel: ExoMotionViewModel) {
    val palette = LocalExoPalette.current
    val filtered = remember(state.effectSpecs, state.effectSearch, state.effectCategory, state.effectFavoritesOnly, state.prefs.favoriteEffects) {
        val q = state.effectSearch.trim()
        state.effectSpecs.filter { spec ->
            val matchCat = state.effectCategory == null || spec.category == state.effectCategory
            val matchFav = !state.effectFavoritesOnly || spec.id in state.prefs.favoriteEffects
            val matchQ = q.isEmpty() || spec.name.contains(q, ignoreCase = true) || spec.description.contains(q, ignoreCase = true)
            matchCat && matchFav && matchQ
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = state.effectSearch,
                onValueChange = { viewModel.setEffectSearch(it) },
                placeholder = { Text("Search ${state.effectSpecs.size} effects") },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = palette.textMuted) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("effect_search_input"),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = state.effectFavoritesOnly,
                        onClick = { viewModel.toggleEffectFavoritesOnly() },
                        label = { Text("Favorites") },
                    )
                }
                item {
                    FilterChip(
                        selected = state.effectCategory == null,
                        onClick = { viewModel.setEffectCategory(null) },
                        label = { Text("All") },
                    )
                }
                items(EffectCatalog.CATEGORIES) { (key, label) ->
                    FilterChip(
                        selected = state.effectCategory == key,
                        onClick = { viewModel.setEffectCategory(key) },
                        label = { Text(label) },
                    )
                }
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(filtered, key = { it.id }) { spec ->
                val isFav = spec.id in state.prefs.favoriteEffects
                Surface(
                    onClick = { viewModel.addEffectToSelectedLayer(spec) },
                    shape = RoundedCornerShape(10.dp),
                    color = palette.card,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(spec.name, style = MaterialTheme.typography.titleMedium, color = palette.text)
                            if (spec.description.isNotEmpty()) {
                                Text(spec.description, style = MaterialTheme.typography.bodySmall, color = palette.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        IconButton(onClick = { viewModel.toggleFavoriteEffect(spec.id) }) {
                            Icon(
                                imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "Toggle favorite",
                                tint = if (isFav) palette.marker else palette.textMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    readout: String,
    onChange: (Float) -> Unit,
) {
    val palette = LocalExoPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.text, modifier = Modifier.weight(1f))
            Text(readout, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = palette.accent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = palette.mint, activeTrackColor = palette.mint),
        )
    }
}
