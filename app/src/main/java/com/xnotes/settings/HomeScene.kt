package com.xnotes.settings

import org.json.JSONObject

/**
 * The animated backdrop behind Home, its sidebar and Preferences: how things move, what moves,
 * in which colours, over which texture, and how fast and how many.
 */
data class HomeScene(
    val motion: SceneMotion = SceneMotion.DRIFT,
    val element: SceneElement = SceneElement.BOKEH,
    val colors: SceneColors = SceneColors.THEME,
    val texture: SceneTexture = SceneTexture.PAPER,
    /** 0.25 (slow) .. 2.5 (fast). */
    val speed: Double = 1.0,
    /** How many elements: 8 .. 140. */
    val amount: Int = 46,
    /** How strongly the scene shows through, 0.2 .. 1. */
    val intensity: Double = 0.85,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("motion", motion.id)
        .put("element", element.id)
        .put("colors", colors.id)
        .put("texture", texture.id)
        .put("speed", speed)
        .put("amount", amount)
        .put("intensity", intensity)

    companion object {
        const val MIN_AMOUNT = 8
        const val MAX_AMOUNT = 140

        fun fromJson(o: JSONObject?): HomeScene {
            if (o == null) return HomeScene()
            val d = HomeScene()
            return HomeScene(
                motion = SceneMotion.fromId(o.optString("motion")) ?: d.motion,
                element = SceneElement.fromId(o.optString("element")) ?: d.element,
                colors = SceneColors.fromId(o.optString("colors")) ?: d.colors,
                texture = SceneTexture.fromId(o.optString("texture")) ?: d.texture,
                speed = o.optDouble("speed", d.speed).coerceIn(0.25, 2.5),
                amount = o.optInt("amount", d.amount).coerceIn(MIN_AMOUNT, MAX_AMOUNT),
                intensity = o.optDouble("intensity", d.intensity).coerceIn(0.2, 1.0),
            )
        }
    }
}

/** How the scene moves: each one its own animation. */
enum class SceneMotion(val id: String) {
    NONE("none"),
    DRIFT("drift"),
    FALL("fall"),
    RISE("rise"),
    ORBIT("orbit"),
    SWIRL("swirl"),
    TWINKLE("twinkle"),
    CONSTELLATION("constellation"),
    WAVES("waves"),
    AURORA("aurora"),
    PULSE("pulse"),
    WIND("wind");

    companion object {
        fun fromId(id: String): SceneMotion? = entries.find { it.id == id }
    }
}

/** What floats in the scene. */
enum class SceneElement(val id: String) {
    BOKEH("bokeh"),
    BUBBLES("bubbles"),
    STARS("stars"),
    SPARKS("sparks"),
    HEARTS("hearts"),
    LEAVES("leaves"),
    PETALS("petals"),
    SNOW("snow"),
    PENCILS("pencils"),
    NOTES("notes"),
    INK("ink"),
    SHAPES("shapes"),
    CONFETTI("confetti");

    companion object {
        fun fromId(id: String): SceneElement? = entries.find { it.id == id }
    }
}

/** The colours the scene is painted in; THEME follows the app's own accent. */
enum class SceneColors(val id: String, val argb: LongArray) {
    THEME("theme", longArrayOf()),
    OCEAN("ocean", longArrayOf(0xFF0EA5E9, 0xFF06B6D4, 0xFF3B82F6, 0xFF14B8A6, 0xFF93C5FD)),
    SUNSET("sunset", longArrayOf(0xFFF97316, 0xFFF43F5E, 0xFFFBBF24, 0xFFEC4899, 0xFFFB7185)),
    FOREST("forest", longArrayOf(0xFF16A34A, 0xFF65A30D, 0xFF059669, 0xFFA3E635, 0xFF4D7C0F)),
    LAVENDER("lavender", longArrayOf(0xFF8B5CF6, 0xFFA78BFA, 0xFFC084FC, 0xFF818CF8, 0xFFE9D5FF)),
    NEON("neon", longArrayOf(0xFF22D3EE, 0xFFF0ABFC, 0xFFA3E635, 0xFFFDE047, 0xFFFB7185)),
    PASTEL("pastel", longArrayOf(0xFFFBCFE8, 0xFFBFDBFE, 0xFFBBF7D0, 0xFFFDE68A, 0xFFDDD6FE)),
    COFFEE("coffee", longArrayOf(0xFF92400E, 0xFFB45309, 0xFFD6A77A, 0xFF78350F, 0xFFE7C9A9)),
    ROSE_GOLD("rose_gold", longArrayOf(0xFFE8A1A1, 0xFFD4A373, 0xFFF4C7C3, 0xFFB76E79, 0xFFF1D1B5)),
    AUTUMN("autumn", longArrayOf(0xFFD97706, 0xFFB91C1C, 0xFFCA8A04, 0xFF9A3412, 0xFFEA580C)),
    RAINBOW("rainbow", longArrayOf(0xFFEF4444, 0xFFF59E0B, 0xFFEAB308, 0xFF22C55E, 0xFF3B82F6, 0xFF8B5CF6)),
    MONO("mono", longArrayOf(0xFF6B7280, 0xFF9CA3AF, 0xFF4B5563, 0xFFD1D5DB));

    companion object {
        fun fromId(id: String): SceneColors? = entries.find { it.id == id }
    }
}

/** The surface under the scene. */
enum class SceneTexture(val id: String) {
    PLAIN("plain"),
    PAPER("paper"),
    LINEN("linen"),
    DOTS("dots"),
    GRID("grid"),
    LINES("lines"),
    GRAIN("grain"),
    BLUEPRINT("blueprint");

    companion object {
        fun fromId(id: String): SceneTexture? = entries.find { it.id == id }
    }
}
