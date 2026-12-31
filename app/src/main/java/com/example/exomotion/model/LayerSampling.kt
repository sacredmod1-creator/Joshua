package com.example.exomotion.model

data class SampledTransform(
    val x: Float,
    val y: Float,
    val z: Float,
    val scaleX: Float,
    val scaleY: Float,
    val rotation: Float,
    val skewX: Float,
    val skewY: Float,
    val opacity: Float,
)

fun Layer.isActiveAt(timeSec: Float): Boolean =
    visible && timeSec >= startSec - 0.001f && timeSec <= endSec + 0.001f

fun Layer.sampleAt(timeSec: Float): SampledTransform {
    val t = sampleTransform(this, timeSec)
    val op = sampleOpacity(this, timeSec)
    return SampledTransform(
        x = t.x,
        y = t.y,
        z = t.z,
        scaleX = t.scaleX,
        scaleY = t.scaleY,
        rotation = t.rotation,
        skewX = t.skewX,
        skewY = t.skewY,
        opacity = op.coerceIn(0f, 1f),
    )
}

private fun sampleTransform(layer: Layer, timeSec: Float): TransformKeyframe {
    val keys = layer.transformKeyframes
    if (keys.isEmpty()) {
        return TransformKeyframe(
            timeSec = timeSec,
            x = layer.x,
            y = layer.y,
            z = layer.z,
            scaleX = layer.scaleX,
            scaleY = layer.scaleY,
            rotation = layer.rotation,
            skewX = layer.skewX,
            skewY = layer.skewY,
            curve = layer.transformCurve,
        )
    }
    val sorted = keys.sortedBy { it.timeSec }
    if (timeSec <= sorted.first().timeSec) return sorted.first()
    if (timeSec >= sorted.last().timeSec) return sorted.last()
    val afterIndex = sorted.indexOfFirst { it.timeSec >= timeSec }
    val a = sorted[afterIndex - 1]
    val b = sorted[afterIndex]
    val span = (b.timeSec - a.timeSec).coerceAtLeast(1e-5f)
    val rawU = ((timeSec - a.timeSec) / span).coerceIn(0f, 1f)
    val w = a.curve.sample(rawU)
    fun lerp(v0: Float, v1: Float) = v0 + (v1 - v0) * w
    return TransformKeyframe(
        timeSec = timeSec,
        x = lerp(a.x, b.x),
        y = lerp(a.y, b.y),
        z = lerp(a.z, b.z),
        scaleX = lerp(a.scaleX, b.scaleX),
        scaleY = lerp(a.scaleY, b.scaleY),
        rotation = lerp(a.rotation, b.rotation),
        skewX = lerp(a.skewX, b.skewX),
        skewY = lerp(a.skewY, b.skewY),
        curve = a.curve,
    )
}

private fun sampleOpacity(layer: Layer, timeSec: Float): Float {
    val keys = layer.opacityKeyframes
    if (keys.isEmpty()) return layer.opacity
    val sorted = keys.sortedBy { it.timeSec }
    if (timeSec <= sorted.first().timeSec) return sorted.first().opacity
    if (timeSec >= sorted.last().timeSec) return sorted.last().opacity
    val afterIndex = sorted.indexOfFirst { it.timeSec >= timeSec }
    val a = sorted[afterIndex - 1]
    val b = sorted[afterIndex]
    val span = (b.timeSec - a.timeSec).coerceAtLeast(1e-5f)
    val w = a.curve.sample(((timeSec - a.timeSec) / span).coerceIn(0f, 1f))
    return a.opacity + (b.opacity - a.opacity) * w
}

fun Layer.hasTransformKeyframeNear(timeSec: Float, fps: Float): Boolean {
    val tol = 0.5f / fps.coerceAtLeast(1f)
    return transformKeyframes.any { kotlin.math.abs(it.timeSec - timeSec) <= tol }
}

fun Layer.hasOpacityKeyframeNear(timeSec: Float, fps: Float): Boolean {
    val tol = 0.5f / fps.coerceAtLeast(1f)
    return opacityKeyframes.any { kotlin.math.abs(it.timeSec - timeSec) <= tol }
}

fun formatTimecode(seconds: Float): String {
    val safe = seconds.coerceAtLeast(0f)
    val mins = (safe / 60f).toInt()
    val secs = (safe % 60f).toInt()
    val hundredths = ((safe - secs - mins * 60) * 100f).toInt().coerceIn(0, 99)
    return String.format("%02d:%02d.%02d", mins, secs, hundredths)
}
