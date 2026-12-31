package com.example.exomotion.model

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

object ShapeLibrary {
    val ALL_SHAPES = listOf(
        "Circle",
        "Rounded Rect",
        "Rectangle",
        "Triangle",
        "Star",
        "Hexagon",
        "Pentagon",
        "Diamond",
        "Heart",
        "Cross",
        "Arrow",
        "Sparkle",
        "Moon",
        "Sun",
        "Lightning",
        "Play",
        "Shield",
        "Teardrop",
        "Multifoil",
        "Check Mark",
        "Cloud",
        "Arc",
        "Pie",
        "Ribbon",
    )

    fun buildPath(shapeName: String, width: Float, height: Float): Path {
        val hw = width * 0.5f
        val hh = height * 0.5f
        val path = Path()

        fun addPolygon(points: List<Pair<Float, Float>>) {
            if (points.isEmpty()) return
            path.moveTo(points[0].first * hw, points[0].second * hh)
            for (i in 1 until points.size) {
                path.lineTo(points[i].first * hw, points[i].second * hh)
            }
            path.close()
        }

        fun addRegularPolygon(sides: Int, startAngleDeg: Double = -90.0) {
            val pts = (0 until sides).map { i ->
                val a = Math.toRadians(startAngleDeg + 360.0 * i / sides)
                cos(a).toFloat() to sin(a).toFloat()
            }
            addPolygon(pts)
        }

        fun addRadialLobes(points: Int, lobes: Int, innerRatio: Float) {
            val pts = (0 until points).map { i ->
                val t = i * 2.0 * PI / points
                val r = innerRatio + (1f - innerRatio) * (0.5f + 0.5f * cos(t * lobes).toFloat())
                (sin(t).toFloat() * r) to (-cos(t).toFloat() * r)
            }
            addPolygon(pts)
        }

        when (shapeName) {
            "Circle" -> path.addOval(Rect(-hw, -hh, hw, hh))
            "Rectangle" -> path.addRect(Rect(-hw, -hh, hw, hh))
            "Rounded Rect" -> {
                val r = minOf(width, height) * 0.2f
                path.addRoundRect(RoundRect(-hw, -hh, hw, hh, CornerRadius(r, r)))
            }
            "Triangle" -> addRegularPolygon(3, -90.0)
            "Diamond" -> addPolygon(listOf(0f to -1f, 0.85f to 0f, 0f to 1f, -0.85f to 0f))
            "Pentagon" -> addRegularPolygon(5, -90.0)
            "Hexagon" -> addRegularPolygon(6, -90.0)
            "Star" -> {
                val pts = (0 until 10).map { i ->
                    val a = Math.toRadians(-90.0 + i * 36.0)
                    val r = if (i % 2 == 0) 1.0 else 0.44
                    (cos(a) * r).toFloat() to (sin(a) * r).toFloat()
                }
                addPolygon(pts)
            }
            "Sparkle" -> addRadialLobes(8, 4, 0.30f)
            "Multifoil" -> addRadialLobes(64, 5, 0.54f)
            "Sun" -> addRadialLobes(32, 16, 0.56f)
            "Heart" -> {
                val upright = (0 until 64).map { i ->
                    val t = i * 2.0 * PI / 64.0
                    val x = sin(t).pow(3.0).toFloat()
                    val y = -(13.0 * cos(t) - 5.0 * cos(2 * t) - 2.0 * cos(3 * t) - cos(4 * t)) / 16.0
                    x to y.toFloat()
                }
                addPolygon(upright)
            }
            "Cross" -> addPolygon(
                listOf(
                    -0.3f to -1f, 0.3f to -1f, 0.3f to -0.3f, 1f to -0.3f,
                    1f to 0.3f, 0.3f to 0.3f, 0.3f to 1f, -0.3f to 1f,
                    -0.3f to 0.3f, -1f to 0.3f, -1f to -0.3f, -0.3f to -0.3f,
                )
            )
            "Arrow" -> addPolygon(
                listOf(
                    -1f to -0.34f, 0.1f to -0.34f, 0.1f to -0.82f, 1f to 0f,
                    0.1f to 0.82f, 0.1f to 0.34f, -1f to 0.34f,
                )
            )
            "Play" -> addPolygon(listOf(-0.62f to -0.85f, 0.92f to 0f, -0.62f to 0.85f))
            "Lightning" -> addPolygon(
                listOf(
                    0.16f to -1f, -0.78f to 0.1f, -0.05f to 0.1f,
                    -0.25f to 1f, 0.78f to -0.18f, 0.05f to -0.18f,
                )
            )
            "Shield" -> addPolygon(
                listOf(
                    0f to -1f, 0.85f to -0.65f, 0.82f to 0.1f,
                    0.45f to 0.68f, 0f to 1f, -0.45f to 0.68f,
                    -0.82f to 0.1f, -0.85f to -0.65f,
                )
            )
            "Check Mark" -> addPolygon(
                listOf(
                    -0.95f to 0.05f, -0.3f to 0.75f, 0.95f to -0.58f,
                    0.68f to -0.82f, -0.3f to 0.25f, -0.68f to -0.2f,
                )
            )
            "Moon" -> {
                val outer = (0..40).map { i ->
                    val a = Math.toRadians(60.0 + i * 240.0 / 40.0)
                    cos(a).toFloat() to sin(a).toFloat()
                }
                val inner = (40 downTo 0).map { i ->
                    val t = i / 40.0
                    val a = Math.toRadians(60.0 + t * 240.0)
                    val r = 1.0 - 0.66 * sin(t * PI)
                    (cos(a) * r).toFloat() to (sin(a) * r).toFloat()
                }
                addPolygon(outer + inner)
            }
            "Arc" -> {
                val outer = (0..40).map { i ->
                    val a = i * 4.7f / 40f
                    cos(a) to sin(a)
                }
                val inner = (40 downTo 0).map { i ->
                    val a = i * 4.7f / 40f
                    cos(a) * 0.68f to sin(a) * 0.68f
                }
                addPolygon(outer + inner)
            }
            "Pie" -> {
                path.moveTo(0f, 0f)
                path.arcTo(Rect(-hw, -hh, hw, hh), -90f, 270f, false)
                path.close()
            }
            "Teardrop" -> {
                val pts = (0 until 48).map { i ->
                    val t = i * 2.0 * PI / 48.0
                    val x = (sin(t) * (1.0 - cos(t)) * 0.65).toFloat()
                    val y = (-cos(t)).toFloat()
                    x to y
                }
                addPolygon(pts)
            }
            "Cloud" -> {
                path.addOval(Rect(-hw * 0.9f, -hh * 0.1f, hw * 0.9f, hh * 0.72f))
                path.addOval(Rect(-hw * 0.85f, -hh * 0.45f, -hw * 0.05f, hh * 0.45f))
                path.addOval(Rect(-hw * 0.45f, -hh * 0.72f, hw * 0.45f, hh * 0.3f))
                path.addOval(Rect(hw * 0.05f, -hh * 0.4f, hw * 0.88f, hh * 0.45f))
            }
            "Ribbon" -> addPolygon(
                listOf(
                    -1f to -0.5f, 1f to -0.5f, 0.72f to 0f,
                    1f to 0.5f, -1f to 0.5f, -0.72f to 0f,
                )
            )
            else -> path.addRoundRect(RoundRect(-hw, -hh, hw, hh, CornerRadius(hw * 0.2f, hh * 0.2f)))
        }
        return path
    }
}
