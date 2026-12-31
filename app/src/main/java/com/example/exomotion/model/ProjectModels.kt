package com.example.exomotion.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable
import java.util.UUID

fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID().toString().take(8)}"

@Serializable
enum class ThemeMode {
    System, Dark, Light
}

enum class AppPage {
    Home, Tutorials, Projects, Templates, Editor
}

enum class LibrarySection {
    Projects, Trash
}

enum class InspectorTab(val label: String) {
    LayerActions("Layer Actions"),
    ColorFill("Color & Fill"),
    BorderShadow("Border & Shadow"),
    Blending("Blending & Opacity"),
    EditShape("Edit Shape"),
    Speed("Speed"),
    Effects("Effects"),
    Browser("Effect Browser"),
    Transform("Move & Transform"),
    Drawing("Drawing"),
    Add("Add Layer"),
}

enum class AddSubTab(val label: String) {
    Shape("Shape"),
    Object("Object"),
    Media("Media"),
    Drawing("Draw"),
}

enum class TransformSubTab(val label: String) {
    Position("Position"),
    Rotation("Rotation"),
    Scale("Scale"),
    Skew("Skew"),
}

enum class DrawTool(val label: String) {
    Pencil("Pencil"),
    Brush("Brush"),
    Eraser("Eraser"),
}

@Serializable
enum class LayerKind(val label: String) {
    Shape("Shape"),
    Text("Text"),
    Drawing("Drawing"),
    Camera("Camera"),
    Null("Null"),
    Group("Group"),
    Media("Media");

    fun timelineColor(): Color = when (this) {
        Shape -> Color(76, 109, 156)
        Text -> Color(140, 110, 199)
        Drawing -> Color(140, 110, 199)
        Camera -> Color(224, 70, 114)
        Null -> Color(100, 116, 139)
        Group -> Color(14, 165, 164)
        Media -> Color(76, 109, 156)
    }
}

@Serializable
enum class FillMode(val label: String) {
    None("None"),
    Solid("Solid"),
    Gradient("Gradient"),
}

@Serializable
enum class GradientType(val label: String) {
    Linear("Linear"),
    Radial("Radial"),
}

@Serializable
enum class BorderPosition(val label: String) {
    Inside("Inside"),
    Center("Center"),
    Outside("Outside"),
}

@Serializable
enum class LayerBlendMode(val label: String) {
    Normal("Normal"),
    Multiply("Multiply"),
    Screen("Screen"),
    Overlay("Overlay"),
    Darken("Darken"),
    Lighten("Lighten"),
    Difference("Difference"),
    Exclusion("Exclusion"),
}

@Serializable
data class RgbaColor(
    val r: Int = 255,
    val g: Int = 255,
    val b: Int = 255,
    val a: Int = 255,
) {
    fun toColor(opacityMultiplier: Float = 1f): Color = Color(
        red = r.coerceIn(0, 255) / 255f,
        green = g.coerceIn(0, 255) / 255f,
        blue = b.coerceIn(0, 255) / 255f,
        alpha = (a.coerceIn(0, 255) / 255f * opacityMultiplier.coerceIn(0f, 1f)).coerceIn(0f, 1f),
    )

    fun toHex(): String = String.format("#%02X%02X%02X", r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))

    companion object {
        val White = RgbaColor(255, 255, 255, 255)
        val Black = RgbaColor(0, 0, 0, 255)
        val Transparent = RgbaColor(0, 0, 0, 0)
        val DarkGrey = RgbaColor(64, 64, 64, 255)
        val Grey = RgbaColor(128, 128, 128, 255)
        val LightGrey = RgbaColor(215, 215, 215, 255)
        val Mint = RgbaColor(255, 107, 138, 255)
        val DeepNavy = RgbaColor(23, 21, 36, 255)
        val SkyBlue = RgbaColor(167, 139, 250, 255)
        val Rose = RgbaColor(255, 92, 130, 255)
        val Gold = RgbaColor(255, 173, 102, 255)

        fun fromHex(hex: String, fallback: RgbaColor = White): RgbaColor {
            val clean = hex.trim().removePrefix("#")
            return try {
                when (clean.length) {
                    6 -> RgbaColor(
                        clean.substring(0, 2).toInt(16),
                        clean.substring(2, 4).toInt(16),
                        clean.substring(4, 6).toInt(16),
                        255,
                    )
                    8 -> RgbaColor(
                        clean.substring(2, 4).toInt(16),
                        clean.substring(4, 6).toInt(16),
                        clean.substring(6, 8).toInt(16),
                        clean.substring(0, 2).toInt(16),
                    )
                    else -> fallback
                }
            } catch (_: Exception) {
                fallback
            }
        }
    }
}

@Serializable
data class PointF(val x: Float = 0.5f, val y: Float = 0.5f)

@Serializable
data class LayerStroke(
    val points: List<PointF> = emptyList(),
    val color: RgbaColor = RgbaColor.Mint,
    val size: Float = 0.015f,
    val isEraser: Boolean = false,
)

@Serializable
data class TransformKeyframe(
    val timeSec: Float,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val z: Float = 0f,
    val scaleX: Float = 0.32f,
    val scaleY: Float = 0.32f,
    val rotation: Float = 0f,
    val skewX: Float = 0f,
    val skewY: Float = 0f,
    val curve: MotionCurve = MotionCurve(),
)

@Serializable
data class OpacityKeyframe(
    val timeSec: Float,
    val opacity: Float = 1f,
    val curve: MotionCurve = MotionCurve(),
)

@Serializable
data class LayerEffect(
    val id: String = newId("fx"),
    val effectType: String,
    val name: String,
    val enabled: Boolean = true,
    val strength: Float = 1f,
    val floatParams: Map<String, Float> = emptyMap(),
    val colorParams: Map<String, RgbaColor> = emptyMap(),
    val boolParams: Map<String, Boolean> = emptyMap(),
    val choiceParams: Map<String, Int> = emptyMap(),
    val textParams: Map<String, String> = emptyMap(),
)

@Serializable
data class Layer(
    val id: String = newId("layer"),
    val name: String,
    val kind: LayerKind = LayerKind.Shape,
    val visible: Boolean = true,
    val startSec: Float = 0f,
    val endSec: Float = 4f,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val z: Float = 0f,
    val scaleX: Float = 0.32f,
    val scaleY: Float = 0.32f,
    val rotation: Float = 0f,
    val skewX: Float = 0f,
    val skewY: Float = 0f,
    val aspectLock: Boolean = true,
    val opacity: Float = 1f,
    val color: RgbaColor = RgbaColor.Mint,
    val fillMode: FillMode = FillMode.Solid,
    val gradientType: GradientType = GradientType.Linear,
    val gradientAngle: Float = 135f,
    val gradientEndColor: RgbaColor = RgbaColor.SkyBlue,
    val shape: String = "Circle",
    val text: String = "EmoMotion",
    val textSize: Float = 48f,
    val textBold: Boolean = true,
    val textSerif: Boolean = false,
    val mediaUri: String? = null,
    val blendMode: LayerBlendMode = LayerBlendMode.Normal,
    val borderEnabled: Boolean = false,
    val borderColor: RgbaColor = RgbaColor.Mint,
    val borderWidth: Float = 4f,
    val borderPosition: BorderPosition = BorderPosition.Inside,
    val shadowEnabled: Boolean = false,
    val shadowColor: RgbaColor = RgbaColor.Black,
    val shadowSize: Float = 10f,
    val shadowAlpha: Float = 0.65f,
    val speed: Float = 1f,
    val transformKeyframes: List<TransformKeyframe> = emptyList(),
    val transformCurve: MotionCurve = MotionCurve(),
    val opacityKeyframes: List<OpacityKeyframe> = emptyList(),
    val effects: List<LayerEffect> = emptyList(),
    val strokes: List<LayerStroke> = emptyList(),
)

@Serializable
data class FrameRate(
    val numerator: Int = 30,
    val denominator: Int = 1,
) {
    val fps: Float get() = numerator.coerceAtLeast(1).toFloat() / denominator.coerceAtLeast(1).toFloat()
}

@Serializable
data class MotionProject(
    val formatVersion: Int = 1,
    val id: String = newId("proj"),
    val title: String = "Untitled Project",
    val width: Int = 1080,
    val height: Int = 1920,
    val frameRate: FrameRate = FrameRate(30, 1),
    val durationSec: Float = 8f,
    val background: RgbaColor = RgbaColor.DeepNavy,
    val layers: List<Layer> = emptyList(),
    val markers: List<Float> = emptyList(),
    val isTemplate: Boolean = false,
    val inTrash: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis(),
) {
    val aspectRatio: Float get() = width.coerceAtLeast(1).toFloat() / height.coerceAtLeast(1).toFloat()
}

data class TutorialLesson(
    val title: String,
    val body: String,
    val effectKey: String,
)

object ExoMotionContent {
    val TUTORIALS = listOf(
        TutorialLesson("Getting Started - Part One", "Learn the basics of layers and the timeline.", "starfield"),
        TutorialLesson("Getting Started - Part Two", "Move a shape with position keyframes.", "cube"),
        TutorialLesson("Smooth Transitions", "Fine-tune speed with easing curves.", "wavewarp"),
    )

    val LESSONS = listOf(
        TutorialLesson("Start with a shape", "Open the sample to try these steps. In a blank project, tap + and choose a circle from Shape.", "starfield"),
        TutorialLesson("Pick your layer", "Tap the circle in the preview or select its colored strip on the timeline. Open Move & Transform.", "glitch"),
        TutorialLesson("Set the start", "Move the playhead to the start. Drag the circle to the left. Tap the diamond to record its position.", "glow"),
        TutorialLesson("Add a second key", "Move the playhead one second ahead. Drag the circle toward the center and add a position keyframe.", "cube"),
        TutorialLesson("Make an arc", "Raise the middle position. At two seconds, add a final keyframe near the lower right.", "rgbsplit"),
        TutorialLesson("Change the speed", "Move two diamonds closer together to speed up that section. Move them apart to slow it down.", "blur"),
        TutorialLesson("Smooth the motion", "Select the segment and open the curve editor. Try Ease In Out to soften both ends.", "wavewarp"),
        TutorialLesson("Play and save", "Press Play to review the motion. Use Save to keep a project file you can edit again.", "hueshift"),
    )

    val ASPECT_RATIOS = listOf(
        "16:9" to (16 to 9),
        "9:16" to (9 to 16),
        "4:5" to (4 to 5),
        "1:1" to (1 to 1),
        "4:3" to (4 to 3),
    )

    val RESOLUTIONS = listOf(
        2160 to "2160p (4K)",
        1440 to "1440p (QHD)",
        1080 to "1080p (FHD)",
        720 to "720p (HD)",
        540 to "540p (SD)",
    )

    val FRAME_RATES = listOf(12, 15, 18, 20, 24, 25, 30, 48, 50, 60, 90, 120)

    val BACKGROUND_SWATCHES = listOf(
        "Transparent" to RgbaColor.Transparent,
        "Black" to RgbaColor.Black,
        "Dark Grey" to RgbaColor.DarkGrey,
        "Grey" to RgbaColor.Grey,
        "Light Grey" to RgbaColor.LightGrey,
        "Navy" to RgbaColor.DeepNavy,
        "White" to RgbaColor.White,
    )

    val LAYER_SWATCHES = listOf(
        RgbaColor.Mint,
        RgbaColor(0, 200, 150, 255),
        RgbaColor.SkyBlue,
        RgbaColor(99, 102, 241, 255),
        RgbaColor(140, 110, 199, 255),
        RgbaColor.Rose,
        RgbaColor(224, 70, 114, 255),
        RgbaColor(255, 107, 126, 255),
        RgbaColor.Gold,
        RgbaColor(245, 183, 49, 255),
        RgbaColor.White,
        RgbaColor(148, 163, 184, 255),
        RgbaColor.DarkGrey,
        RgbaColor.DeepNavy,
        RgbaColor.Black,
    )
}
