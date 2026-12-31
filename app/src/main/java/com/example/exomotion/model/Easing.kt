package com.example.exomotion.model

import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow

@Serializable
enum class EasingPreset(val label: String) {
    Linear("Linear"),
    EaseIn("Ease In"),
    EaseOut("Ease Out"),
    EaseInOut("Ease In Out"),
    Bezier("Cubic Bezier"),
    Bounce("Bounce"),
    Elastic("Elastic"),
    Step("Step"),
}

@Serializable
data class MotionCurve(
    val preset: EasingPreset = EasingPreset.Linear,
    val x1: Float = 0.42f,
    val y1: Float = 0.0f,
    val x2: Float = 0.58f,
    val y2: Float = 1.0f,
) {
    fun sample(time: Float): Float {
        val u = time.coerceIn(0f, 1f).toDouble()
        return when (preset) {
            EasingPreset.Linear -> u.toFloat()
            EasingPreset.EaseIn -> (u * u).toFloat()
            EasingPreset.EaseOut -> (1.0 - (1.0 - u) * (1.0 - u)).toFloat()
            EasingPreset.EaseInOut -> {
                if (u < 0.5) (2.0 * u * u).toFloat()
                else (1.0 - (-2.0 * u + 2.0).pow(2) * 0.5).toFloat()
            }
            EasingPreset.Bezier -> cubicBezier(x1.toDouble(), y1.toDouble(), x2.toDouble(), y2.toDouble(), u).toFloat()
            EasingPreset.Bounce -> bounce(0.5, 0.45, u).toFloat()
            EasingPreset.Elastic -> elastic(0.32, 0.45, 0.55, u).toFloat()
            EasingPreset.Step -> step(0.25, 0.0, u).toFloat()
        }.let { if (it.isFinite()) it else u.toFloat() }
    }
}

private fun bezierAt(a: Double, b: Double, s: Double): Double {
    val c1 = 3.0 * a
    val c2 = 3.0 * (b - a) - c1
    val c3 = 1.0 - c1 - c2
    return ((c3 * s + c2) * s + c1) * s
}

private fun bezierSlope(a: Double, b: Double, s: Double): Double {
    val c1 = 3.0 * a
    val c2 = 3.0 * (b - a) - c1
    val c3 = 1.0 - c1 - c2
    return (3.0 * c3 * s + 2.0 * c2) * s + c1
}

fun cubicBezier(rawX1: Double, y1: Double, rawX2: Double, y2: Double, u: Double): Double {
    val x1 = if (rawX1.isNaN()) 0.0 else rawX1.coerceIn(0.0, 1.0)
    val x2 = if (rawX2.isNaN()) 0.0 else rawX2.coerceIn(0.0, 1.0)
    if (u <= 0.0) {
        return u * when {
            x1 > 0.0 -> y1 / x1
            y1 == 0.0 && x2 > 0.0 -> y2 / x2
            else -> 0.0
        }
    }
    if (u >= 1.0) {
        return 1.0 + (u - 1.0) * when {
            x2 < 1.0 -> (y2 - 1.0) / (x2 - 1.0)
            y2 == 1.0 && x1 < 1.0 -> (y1 - 1.0) / (x1 - 1.0)
            else -> 0.0
        }
    }
    var s = u
    var found = false
    for (i in 0 until 8) {
        val miss = bezierAt(x1, x2, s) - u
        if (abs(miss) < 1e-5) {
            found = s in 0.0..1.0
            break
        }
        val slope = bezierSlope(x1, x2, s)
        if (abs(slope) < 1e-6) break
        s -= miss / slope
    }
    if (!found) {
        var lo = 0.0
        var hi = 1.0
        for (i in 0 until 48) {
            s = (lo + hi) * 0.5
            if (bezierAt(x1, x2, s) < u) lo = s else hi = s
        }
    }
    return bezierAt(y1, y2, s)
}

private fun bounce(length: Double, b: Double, u: Double): Double {
    if (length <= 0.0) return u
    val drop = length / 2.0
    if (u < drop) return (u / drop).pow(2)
    var start = drop
    var span = length * b
    var height = b
    for (i in 0 until 1000) {
        if (!(height >= 0.0055 && (start + span <= 1.0 + 1e-6 || (u < 1.0 && span >= 0.1 && 3.0 * (1.0 - start) >= span)))) {
            break
        }
        if (u < start + span) {
            return 1.0 - 4.0 * height * (u - start) * (start + span - u) / (span * span)
        }
        start += span
        span *= b
        height *= b
    }
    return 1.0
}

private fun elastic(a: Double, c: Double, d: Double, u: Double): Double {
    if (a <= 0.0) return u
    val power = 1.0 + 15.0 * c * c
    fun ring(t: Double) = 1.0 - d * abs(1.0 - t).pow(power) * cos(PI * t / a)
    val x = u / a
    if (x >= 1.0) return ring(u)
    val fade = x * x * x
    return fade * ring(u) + (1.0 - fade) * ring(a) * (1.0 - cos(PI * x)) / 2.0
}

private fun step(length: Double, smoothing: Double, u: Double): Double {
    if (length <= 0.0) return u
    val stair = floor(u / length)
    val rise = smoothing * length
    val into = u - stair * length - (length - rise)
    val up = if (rise > 0.0 && into > 0.0) {
        val x = into / rise
        x * x * (3.0 - 2.0 * x)
    } else 0.0
    return length * (stair + up)
}
