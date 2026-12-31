package com.example.exomotion.data

import android.content.Context
import android.net.Uri
import com.example.exomotion.model.EasingPreset
import com.example.exomotion.model.FrameRate
import com.example.exomotion.model.Layer
import com.example.exomotion.model.LayerKind
import com.example.exomotion.model.MotionCurve
import com.example.exomotion.model.MotionProject
import com.example.exomotion.model.RgbaColor
import com.example.exomotion.model.TransformKeyframe
import com.example.exomotion.model.newId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

class ProjectRepository(private val context: Context) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val projectsDir: File
        get() = File(context.filesDir, "projects").apply { mkdirs() }

    suspend fun loadAll(): List<MotionProject> = withContext(Dispatchers.IO) {
        projectsDir.listFiles { file -> file.extension == "json" }
            ?.mapNotNull { file ->
                try {
                    json.decodeFromString(MotionProject.serializer(), file.readText())
                } catch (_: Exception) {
                    null
                }
            }
            ?.sortedByDescending { it.updatedAtMs }
            ?: emptyList()
    }

    suspend fun save(project: MotionProject): MotionProject = withContext(Dispatchers.IO) {
        val updated = project.copy(updatedAtMs = System.currentTimeMillis())
        val file = File(projectsDir, "${updated.id}.json")
        file.writeText(json.encodeToString(MotionProject.serializer(), updated))
        updated
    }

    suspend fun deletePermanently(projectId: String) = withContext(Dispatchers.IO) {
        File(projectsDir, "$projectId.json").delete()
    }

    fun exportJson(project: MotionProject): String =
        json.encodeToString(MotionProject.serializer(), project)

    suspend fun importFromUri(uri: Uri): Result<MotionProject> = withContext(Dispatchers.IO) {
        try {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: return@withContext Result.failure(IllegalStateException("Could not read selected file"))
            val decoded = json.decodeFromString(MotionProject.serializer(), content)
            val copy = decoded.copy(
                id = newId("proj"),
                inTrash = false,
                updatedAtMs = System.currentTimeMillis(),
            )
            save(copy)
            Result.success(copy)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun copyMediaToLocal(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
            val dest = File(mediaDir, "${newId("img")}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null
            Uri.fromFile(dest).toString()
        } catch (_: Exception) {
            null
        }
    }

    /** Faithful port of ExoMotion's `starter(index)` sample project from app/src/app/home.rs. */
    fun createSampleProject(index: Int = 0): MotionProject {
        val titles = listOf("First motion", "Sky drift", "Rose orbit", "Golden hour")
        val colors = listOf(RgbaColor.Mint, RgbaColor.SkyBlue, RgbaColor.Rose, RgbaColor.Gold)
        val chosenColor = colors[index % colors.size]
        val ease = MotionCurve(EasingPreset.EaseInOut)
        val circle = Layer(
            id = newId("layer"),
            name = "Circle",
            kind = LayerKind.Shape,
            shape = "Circle",
            color = chosenColor,
            startSec = 0f,
            endSec = 4f,
            x = 0.14f,
            y = 0.72f,
            scaleX = 0.13f,
            scaleY = 0.23f,
            transformCurve = ease,
            transformKeyframes = listOf(
                TransformKeyframe(0f, x = 0.14f, y = 0.72f, scaleX = 0.13f, scaleY = 0.23f, curve = ease),
                TransformKeyframe(1f, x = 0.50f, y = 0.28f, scaleX = 0.17f, scaleY = 0.30f, curve = ease),
                TransformKeyframe(2f, x = 0.86f, y = 0.72f, scaleX = 0.13f, scaleY = 0.23f, curve = ease),
                TransformKeyframe(3f, x = 0.50f, y = 0.28f, scaleX = 0.17f, scaleY = 0.30f, curve = ease),
                TransformKeyframe(4f, x = 0.14f, y = 0.72f, scaleX = 0.13f, scaleY = 0.23f, curve = ease),
            ),
        )
        val title = Layer(
            id = newId("layer"),
            name = "Title",
            kind = LayerKind.Text,
            text = "EmoMotion",
            textSize = 46f,
            color = RgbaColor.White,
            startSec = 0f,
            endSec = 4f,
            x = 0.5f,
            y = 0.16f,
            scaleX = 0.5f,
            scaleY = 0.15f,
            opacity = 0.92f,
            shadowEnabled = true,
            shadowColor = RgbaColor.Black,
            shadowSize = 12f,
            shadowAlpha = 0.55f,
        )
        val bg = Layer(
            id = newId("layer"),
            name = "Background",
            kind = LayerKind.Shape,
            shape = "Rectangle",
            color = RgbaColor.DeepNavy,
            startSec = 0f,
            endSec = 4f,
            x = 0.5f,
            y = 0.5f,
            scaleX = 1.0f,
            scaleY = 1.0f,
        )
        return MotionProject(
            id = newId("proj"),
            title = titles[index % titles.size],
            width = 1280,
            height = 720,
            frameRate = FrameRate(30, 1),
            durationSec = 4f,
            background = RgbaColor.DeepNavy,
            layers = listOf(title, circle, bg),
            markers = listOf(1f, 2f, 3f),
        )
    }
}
