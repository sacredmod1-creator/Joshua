package com.example.exomotion.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.exomotion.model.ExoMotionContent
import com.example.exomotion.model.LayerKind
import com.example.exomotion.model.MotionProject
import com.example.exomotion.model.RgbaColor
import com.example.exomotion.model.ShapeLibrary
import com.example.exomotion.model.sampleAt
import com.example.exomotion.ui.theme.LocalExoPalette
import kotlin.math.PI
import kotlin.math.cos

@Composable
fun ExoCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalExoPalette.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (palette.isLight) 4.dp else 6.dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = Color.Black.copy(alpha = 0.2f),
                spotColor = Color.Black.copy(alpha = 0.25f),
            ),
        shape = RoundedCornerShape(cornerRadius),
        color = palette.panel,
        border = BorderStroke(1.dp, palette.border.copy(alpha = if (palette.isLight) 0.9f else 0.7f)),
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun ExoPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    testTag: String? = null,
) {
    val palette = LocalExoPalette.current
    val tagModifier = if (testTag != null) modifier.testTag(testTag) else modifier
    if (primary) {
        Button(
            onClick = onClick,
            modifier = tagModifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.mint,
                contentColor = palette.ink,
            ),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = tagModifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, palette.text.copy(alpha = 0.55f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = palette.panel,
                contentColor = palette.text,
            ),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

/** Faithful port of ExoMotion's animated `preview()` wave card artwork from home.rs. */
@Composable
fun MotionWavePreview(
    variant: Int,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = listOf(
        Color(255, 107, 138),
        Color(167, 139, 250),
        Color(255, 173, 102),
        Color(92, 225, 230),
    )
    val accent = colors[variant % colors.size]
    val phase = if (reducedMotion) {
        1.1f
    } else {
        val transition = rememberInfiniteTransition(label = "wave_preview_$variant")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "wave_phase",
        )
        value
    }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(23, 21, 36))
    ) {
        val w = size.width
        val h = size.height
        val cy = h * 0.5f
        fun wavePoint(u: Float): Offset = Offset(
            x = w * (0.14f + 0.72f * u),
            y = cy + h * 0.22f * cos(u * 2f * PI.toFloat()),
        )
        // Subtle radial glow behind path
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(w * 0.5f, cy),
                radius = w * 0.5f,
            )
        )
        for (i in 0..36) {
            drawCircle(
                color = accent.copy(alpha = 0.48f),
                radius = 3.2f,
                center = wavePoint(i / 36f),
            )
        }
        val u = 0.5f - 0.5f * cos(phase)
        for (i in 5 downTo 0) {
            val trailU = (0.5f - 0.5f * cos(phase - i * 0.12f)).coerceIn(0f, 1f)
            val alpha = if (i == 0) 1f else (0.26f - i * 0.038f).coerceAtLeast(0.04f)
            drawCircle(
                color = accent.copy(alpha = alpha),
                radius = h * 0.115f,
                center = wavePoint(trailU),
            )
        }
        drawCircle(
            color = accent.copy(alpha = 0.6f),
            radius = h * 0.165f,
            center = wavePoint(u),
            style = Stroke(width = 2.4f),
        )
    }
}

/** Mini canvas cover thumbnail matching ExoMotion's project card rendering. */
@Composable
fun ProjectThumbnail(
    project: MotionProject,
    modifier: Modifier = Modifier,
) {
    val palette = LocalExoPalette.current
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (project.background.a == 0) palette.surface else project.background.toColor()
            )
            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
    ) {
        val w = size.width
        val h = size.height
        val previewTime = project.durationSec * 0.25f
        for (layer in project.layers.reversed()) {
            if (!layer.visible) continue
            val s = layer.sampleAt(previewTime)
            val cx = s.x * w
            val cy = s.y * h
            val lw = (s.scaleX * w).coerceAtLeast(4f)
            val lh = (s.scaleY * h).coerceAtLeast(4f)
            withTransform({
                translate(cx, cy)
                rotate(s.rotation, pivot = Offset.Zero)
            }) {
                when (layer.kind) {
                    LayerKind.Shape -> {
                        val path = ShapeLibrary.buildPath(layer.shape, lw, lh)
                        drawPath(path, color = layer.color.toColor(s.opacity))
                    }
                    LayerKind.Text -> {
                        drawRoundRect(
                            color = layer.color.toColor(s.opacity * 0.85f),
                            topLeft = Offset(-lw * 0.45f, -lh * 0.22f),
                            size = Size(lw * 0.9f, lh * 0.44f),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                    }
                    else -> {
                        drawCircle(
                            color = layer.kind.timelineColor().copy(alpha = 0.7f * s.opacity),
                            radius = minOf(lw, lh) * 0.35f,
                        )
                    }
                }
            }
        }
        if (project.layers.isEmpty()) {
            drawRoundRect(
                color = palette.mint.copy(alpha = 0.16f),
                topLeft = Offset(w * 0.34f, h * 0.34f),
                size = Size(w * 0.32f, h * 0.32f),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 2f),
            )
        }
    }
}

@Composable
fun ColorSwatchRow(
    selected: RgbaColor,
    swatches: List<RgbaColor> = ExoMotionContent.LAYER_SWATCHES,
    onSelect: (RgbaColor) -> Unit,
) {
    val palette = LocalExoPalette.current
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        items(swatches) { color ->
            val isSelected = selected.r == color.r && selected.g == color.g && selected.b == color.b && selected.a == color.a
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (color.a == 0) palette.surface else color.toColor())
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) palette.mint else palette.border,
                        shape = CircleShape,
                    )
                    .clickable { onSelect(color) }
                    .semantics { contentDescription = "Color ${color.toHex()}" },
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    val dark = (color.r * 0.299 + color.g * 0.587 + color.b * 0.114) > 150
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = if (dark) Color.Black else Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalExoPalette.current
    ExoCard(modifier = modifier, cornerRadius = 12.dp, contentPadding = PaddingValues(16.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surface),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                )
            }
        }
    }
}
