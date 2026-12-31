package com.example.exomotion.data

import android.content.Context
import com.example.exomotion.model.LayerEffect
import com.example.exomotion.model.RgbaColor
import com.example.exomotion.model.newId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class EffectParamSpec(
    val id: String,
    val label: String,
    val type: String,
    val min: Float = 0f,
    val max: Float = 1f,
    val step: Float = 0.01f,
    val percent: Boolean = false,
    val options: List<String> = emptyList(),
    val defaultFloat: Float = 0f,
    val defaultColor: RgbaColor = RgbaColor.White,
    val defaultBool: Boolean = false,
    val defaultChoice: Int = 0,
    val defaultText: String = "",
)

data class EffectSpec(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val params: List<EffectParamSpec>,
) {
    fun instantiate(): LayerEffect {
        val floats = mutableMapOf<String, Float>()
        val colors = mutableMapOf<String, RgbaColor>()
        val bools = mutableMapOf<String, Boolean>()
        val choices = mutableMapOf<String, Int>()
        val texts = mutableMapOf<String, String>()
        for (p in params) {
            when (p.type) {
                "float", "angle" -> floats[p.id] = p.defaultFloat
                "color" -> colors[p.id] = p.defaultColor
                "switch" -> bools[p.id] = p.defaultBool
                "choice" -> choices[p.id] = p.defaultChoice
                "text" -> texts[p.id] = p.defaultText
            }
        }
        return LayerEffect(
            id = newId("fx"),
            effectType = id,
            name = name,
            enabled = true,
            strength = 1f,
            floatParams = floats,
            colorParams = colors,
            boolParams = bools,
            choiceParams = choices,
            textParams = texts,
        )
    }
}

object EffectCatalog {
    val CATEGORIES: List<Pair<String, String>> = listOf(
        "color" to "Color & Light",
        "drawing" to "Drawing & Edge",
        "blur" to "Blur",
        "distort" to "Distortion/Warp",
        "procedural" to "Procedural",
        "3d" to "3D",
        "move" to "Move/Transform",
        "repeat" to "Repeat",
        "key" to "Matte/Mask/Key",
        "opacity" to "Opacity/Visibility",
        "text" to "Text",
        "other" to "Other",
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    @Volatile
    private var cached: List<EffectSpec>? = null

    suspend fun load(context: Context): List<EffectSpec> = withContext(Dispatchers.IO) {
        cached?.let { return@withContext it }
        val result = mutableListOf<EffectSpec>()
        val skipNames = setOf("index.json", "releases.json")
        try {
            val files = context.assets.list("effects")?.filter { it.endsWith(".json") && it !in skipNames } ?: emptyList()
            for (fileName in files) {
                try {
                    val raw = context.assets.open("effects/$fileName").bufferedReader().use { it.readText() }
                    val obj = json.parseToJsonElement(raw).jsonObject
                    val id = obj["id"]?.jsonPrimitive?.content ?: fileName.removeSuffix(".json")
                    val name = obj["name"]?.jsonPrimitive?.content ?: id
                    val category = obj["category"]?.jsonPrimitive?.content ?: "other"
                    val description = obj["description"]?.jsonPrimitive?.content ?: ""
                    val params = obj["params"]?.jsonArray?.mapNotNull { parseParam(it) } ?: emptyList()
                    result.add(EffectSpec(id, name, category, description, params))
                } catch (_: Exception) {
                    // Ignore malformed descriptor
                }
            }
        } catch (_: Exception) {
            // Fallback empty
        }
        val sorted = result.sortedWith(compareBy({ categoryIndex(it.category) }, { it.name }))
        cached = sorted
        sorted
    }

    private fun categoryIndex(cat: String): Int {
        val idx = CATEGORIES.indexOfFirst { it.first == cat }
        return if (idx >= 0) idx else CATEGORIES.size
    }

    fun categoryLabel(key: String): String =
        CATEGORIES.firstOrNull { it.first == key }?.second ?: key.replaceFirstChar { it.uppercase() }

    private fun parseParam(element: JsonElement): EffectParamSpec? {
        val obj = element as? JsonObject ?: return null
        val id = (obj["id"] as? JsonPrimitive)?.content ?: return null
        val type = (obj["type"] as? JsonPrimitive)?.content ?: return null
        if (type !in setOf("float", "angle", "color", "switch", "choice", "text")) return null
        val label = (obj["label"] as? JsonPrimitive)?.content ?: id
        val min = (obj["min"] as? JsonPrimitive)?.doubleOrNull?.toFloat() ?: 0f
        val max = (obj["max"] as? JsonPrimitive)?.doubleOrNull?.toFloat() ?: if (type == "angle") 360f else 1f
        val step = (obj["step"] as? JsonPrimitive)?.doubleOrNull?.toFloat() ?: 0.01f
        val percent = (obj["percent"] as? JsonPrimitive)?.booleanOrNull ?: false
        val options = (obj["options"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.content } ?: emptyList()
        val def = obj["default"] as? JsonPrimitive
        return EffectParamSpec(
            id = id,
            label = label,
            type = type,
            min = min,
            max = max,
            step = step,
            percent = percent,
            options = options,
            defaultFloat = def?.doubleOrNull?.toFloat() ?: min,
            defaultColor = def?.content?.let { RgbaColor.fromHex(it, RgbaColor.White) } ?: RgbaColor.White,
            defaultBool = def?.booleanOrNull ?: false,
            defaultChoice = def?.intOrNull ?: 0,
            defaultText = def?.content ?: "",
        )
    }
}
