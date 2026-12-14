package com.xnotes.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.xnotes.core.tools.Brush as InkBrush
import com.xnotes.core.tools.PenFamily
import com.xnotes.core.tools.PenPreset
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolConfig

/**
 * Which object a pen's picture shows. Every pen gets the one it really is (a ballpoint and a
 * fountain pen no longer share a drawing); a pen of his own is matched by what it draws.
 */
enum class PenLook {
    BALLPOINT, GEL, FOUNTAIN, DIP_PEN, TECHNICAL, FINELINER, SPEED, DASHED,
    WOOD_PENCIL, MECHANICAL, GRAPHITE_STICK, COLOR_PENCIL, WATERCOLOR_PENCIL, WAX_PENCIL,
    BULLET_MARKER, PERMANENT, FELT_TIP, WHITEBOARD, COPIC,
    HIGHLIGHTER, HIGHLIGHTER_SLIM,
    CHALK, CHARCOAL_VINE, CHARCOAL_BLOCK, CHARCOAL_PENCIL, CONTE, PASTEL_STICK, CRAYON,
    BRUSH_PEN, ROUND_BRUSH, FLAT_BRUSH, WATERCOLOR, SPRAY_CAN, AIRBRUSH, STAMP, ROLLER, NEON, RAINBOW;

    companion object {
        fun of(pen: PenPreset): PenLook = byId(pen.id) ?: of(pen.tool, pen.config, pen.family)

        private fun byId(id: String): PenLook? = when {
            id.startsWith("ballpoint") || id == "correction" || id == "review" || id == "steady" -> BALLPOINT
            id.startsWith("gel") -> GEL
            id.startsWith("fountain") -> FOUNTAIN
            id.startsWith("chisel") -> DIP_PEN
            id.startsWith("technical") -> TECHNICAL
            id.startsWith("fineliner") -> FINELINER
            id == "speed" -> SPEED
            id == "dashed" -> DASHED
            id.startsWith("mechanical") -> MECHANICAL
            id == "graphite-block" -> GRAPHITE_STICK
            id == "cp-watercolor" -> WATERCOLOR_PENCIL
            id == "cp-wax" -> WAX_PENCIL
            id.startsWith("colored-pencil") || id.startsWith("cp-") -> COLOR_PENCIL
            id.startsWith("pencil") || id == "shading" -> WOOD_PENCIL
            id == "marker" -> BULLET_MARKER
            id == "permanent" || id == "fine-marker" -> PERMANENT
            id == "felt-tip" -> FELT_TIP
            id == "whiteboard" -> WHITEBOARD
            id.startsWith("copic") -> COPIC
            id == "hl-fine" -> HIGHLIGHTER_SLIM
            id.startsWith("hl-") -> HIGHLIGHTER
            id.startsWith("chalk") -> CHALK
            id == "charcoal-compressed" -> CHARCOAL_BLOCK
            id == "charcoal-pencil" -> CHARCOAL_PENCIL
            id.startsWith("charcoal") -> CHARCOAL_VINE
            id == "sanguine" || id.startsWith("conte") -> CONTE
            id == "soft-pastel" || id == "pastel" -> PASTEL_STICK
            id.startsWith("crayon") -> CRAYON
            id.startsWith("brushpen") -> BRUSH_PEN
            id == "brush-callig" || id == "gouache" || id == "oil" -> FLAT_BRUSH
            id.startsWith("watercolor") -> WATERCOLOR
            id.startsWith("spray") -> SPRAY_CAN
            id.startsWith("airbrush") -> AIRBRUSH
            id.startsWith("stamp") -> STAMP
            id == "fill" -> ROLLER
            id.startsWith("neon") -> NEON
            id.startsWith("rainbow") -> RAINBOW
            else -> null
        }

        fun of(tool: Tool, config: ToolConfig, family: PenFamily = PenFamily.of(tool, config)): PenLook = when (tool) {
            Tool.HIGHLIGHTER -> if (family == PenFamily.MARKER) COPIC else HIGHLIGHTER
            Tool.TAPER -> BRUSH_PEN
            Tool.CALLIGRAPHY -> if (family == PenFamily.BRUSH) FLAT_BRUSH else FOUNTAIN
            Tool.SPEED -> SPEED
            Tool.DASHED -> DASHED
            Tool.BRUSH -> when (config.brush) {
                InkBrush.PENCIL -> if (family == PenFamily.CHALK) CHARCOAL_PENCIL else WOOD_PENCIL
                InkBrush.LEAD -> MECHANICAL
                InkBrush.CRAYON -> CRAYON
                InkBrush.CHALK -> CHALK
                InkBrush.CHARCOAL -> CHARCOAL_VINE
                InkBrush.PASTEL -> PASTEL_STICK
                InkBrush.WATERCOLOR -> WATERCOLOR
                InkBrush.SPRAY -> SPRAY_CAN
                InkBrush.RAINBOW -> RAINBOW
                InkBrush.GOUACHE -> FLAT_BRUSH
                InkBrush.AIRBRUSH -> AIRBRUSH
                InkBrush.STAMP_STAR, InkBrush.STAMP_HEART, InkBrush.STAMP_DOTS, InkBrush.STAMP_HATCH -> STAMP
            }
            else -> when {
                config.neon -> NEON
                family == PenFamily.MARKER || config.baseWidth >= 4.5 -> BULLET_MARKER
                else -> BALLPOINT
            }
        }

        /** The drawer's own picture, when no single pen is meant. */
        fun of(family: PenFamily): PenLook = when (family) {
            PenFamily.PEN -> BALLPOINT
            PenFamily.PENCIL -> WOOD_PENCIL
            PenFamily.MARKER -> BULLET_MARKER
            PenFamily.HIGHLIGHTER -> HIGHLIGHTER
            PenFamily.CHALK -> CHALK
            PenFamily.BRUSH -> ROUND_BRUSH
        }
    }
}

/**
 * Full-colour pictures of the kit: each object drawn upright with the tip down, shaded like a
 * cylinder (light from the left), then laid on the diagonal. The part that leaves ink — the lead,
 * nib, chisel, chalk or bristles — takes the ink, so the toolbar shows what the pen will draw.
 * Built once per object and colour.
 */
internal object KitIcons {
    private val cache = HashMap<Pair<PenLook, Int>, ImageVector>()

    fun get(family: PenFamily, ink: Color): ImageVector = get(PenLook.of(family), ink)

    fun get(pen: PenPreset, ink: Color): ImageVector = get(PenLook.of(pen), ink)

    fun get(look: PenLook, ink: Color): ImageVector = synchronized(cache) {
        cache.getOrPut(look to ink.hashCode()) { build(look, ink) }
    }

    /** Objects that stand up (a can, a stamp, a roller) rather than lie on the diagonal. */
    private val upright = setOf(PenLook.SPRAY_CAN, PenLook.STAMP, PenLook.ROLLER)

    private fun build(look: PenLook, ink: Color): ImageVector =
        ImageVector.Builder("kit-${look.name}", 24.dp, 24.dp, 100f, 100f).apply {
            if (look in upright) {
                when (look) {
                    PenLook.SPRAY_CAN -> sprayCan(ink)
                    PenLook.STAMP -> stamp(ink)
                    else -> roller(ink)
                }
                return@apply
            }
            // Effects that sit behind the object, in the picture's own frame.
            when (look) {
                PenLook.NEON -> glow(ink)
                else -> Unit
            }
            group(rotate = 45f, pivotX = 50f, pivotY = 50f) {
                when (look) {
                    PenLook.BALLPOINT -> ballpoint(ink)
                    PenLook.GEL -> gel(ink)
                    PenLook.FOUNTAIN -> fountain(ink)
                    PenLook.DIP_PEN -> dipPen(ink)
                    PenLook.TECHNICAL -> technical(ink)
                    PenLook.FINELINER -> fineliner(ink)
                    PenLook.SPEED -> { speedLines(ink); ballpoint(ink) }
                    PenLook.DASHED -> fineliner(ink)
                    PenLook.WOOD_PENCIL -> pencil(ink)
                    PenLook.MECHANICAL -> mechanical(ink)
                    PenLook.GRAPHITE_STICK -> graphiteStick(ink)
                    PenLook.COLOR_PENCIL, PenLook.WATERCOLOR_PENCIL -> colorPencil(ink)
                    PenLook.WAX_PENCIL -> waxPencil(ink)
                    PenLook.BULLET_MARKER -> bulletMarker(ink)
                    PenLook.PERMANENT -> permanent(ink)
                    PenLook.FELT_TIP -> feltTip(ink)
                    PenLook.WHITEBOARD -> whiteboard(ink)
                    PenLook.COPIC -> copic(ink)
                    PenLook.HIGHLIGHTER -> highlighter(ink)
                    PenLook.HIGHLIGHTER_SLIM -> slimHighlighter(ink)
                    PenLook.CHALK -> chalk(ink)
                    PenLook.CHARCOAL_VINE -> vineCharcoal(ink)
                    PenLook.CHARCOAL_BLOCK -> charcoalBlock(ink)
                    PenLook.CHARCOAL_PENCIL -> charcoalPencil(ink)
                    PenLook.CONTE -> conte(ink)
                    PenLook.PASTEL_STICK -> pastelStick(ink)
                    PenLook.CRAYON -> crayon(ink)
                    PenLook.BRUSH_PEN -> brushPen(ink)
                    PenLook.ROUND_BRUSH, PenLook.WATERCOLOR -> brush(ink)
                    PenLook.FLAT_BRUSH -> flatBrush(ink)
                    PenLook.AIRBRUSH -> airbrush(ink)
                    PenLook.NEON -> neon(ink)
                    PenLook.RAINBOW -> rainbowBrush()
                    else -> Unit
                }
            }
            // Effects in front, in the picture's own frame.
            when (look) {
                PenLook.CHALK, PenLook.PASTEL_STICK, PenLook.CHARCOAL_VINE -> dust(ink)
                PenLook.DASHED -> dashes(ink)
                PenLook.WATERCOLOR_PENCIL -> waterDrop()
                PenLook.WATERCOLOR -> splash(ink)
                PenLook.AIRBRUSH -> mist(ink, 6f, 70f)
                else -> Unit
            }
        }.build()

    /** A pink-and-blue school eraser, lying on the diagonal. */
    val eraser: ImageVector by lazy {
        ImageVector.Builder("kit-eraser", 24.dp, 24.dp, 100f, 100f).apply {
            group(rotate = 45f, pivotX = 50f, pivotY = 50f) {
                shape(outline) { roundTop(33f, 9f, 67f, 91f, 9f) }
                shape(round(Color(0xFFF7A1B3), 34f, 66f)) { roundTop(34f, 10f, 66f, 52f, 8f) }
                shape(round(Color(0xFF5B8DEF), 34f, 66f)) { moveTo(34f, 52f); lineTo(66f, 52f); lineTo(66f, 82f); quadTo(66f, 90f, 58f, 90f); lineTo(42f, 90f); quadTo(34f, 90f, 34f, 82f); close() }
                shape(Color(0x55FFFFFF)) { rect(38f, 16f, 42f, 84f) }
            }
        }.build()
    }

    /** A yellow sticky note with its corner lifting. */
    val postIt: ImageVector by lazy {
        ImageVector.Builder("kit-postit", 24.dp, 24.dp, 100f, 100f).apply {
            shape(Color(0x33000000)) { rect(16f, 18f, 90f, 92f) }
            shape(Brush.verticalGradient(listOf(Color(0xFFFFF59D), Color(0xFFFFE45C)), startY = 10f, endY = 88f)) {
                moveTo(10f, 10f); lineTo(86f, 10f); lineTo(86f, 68f); lineTo(66f, 88f); lineTo(10f, 88f); close()
            }
            shape(Color(0x14000000)) { rect(10f, 10f, 86f, 24f) }
            shape(Color(0xFFFFF9C4)) { moveTo(66f, 88f); lineTo(86f, 68f); lineTo(64f, 66f); close() }
            shape(Color(0x40806A00)) { moveTo(66f, 88f); lineTo(64f, 66f); lineTo(62f, 72f); close() }
            shape(Color(0x998A6D00)) { rect(20f, 38f, 64f, 42f); rect(20f, 50f, 56f, 54f) }
        }.build()
    }

    /** A sheet of ruled paper with a red margin line. */
    val paper: ImageVector by lazy {
        ImageVector.Builder("kit-paper", 24.dp, 24.dp, 100f, 100f).apply {
            shape(Color(0x33000000)) { rect(20f, 10f, 86f, 96f) }
            shape(Brush.verticalGradient(listOf(Color.White, Color(0xFFEFF1F5)), startY = 6f, endY = 92f)) { rect(16f, 6f, 82f, 92f) }
            shape(Color(0xFF8DB3E8)) { for (y in listOf(24f, 36f, 48f, 60f, 72f, 84f)) rect(16f, y, 82f, y + 1.8f) }
            shape(Color(0xFFE57373)) { rect(28f, 6f, 29.8f, 92f) }
            shape(Color(0x40000000)) { rect(16f, 6f, 82f, 7f); rect(81f, 6f, 82f, 92f); rect(16f, 91f, 82f, 92f); rect(16f, 6f, 17f, 92f) }
        }.build()
    }

    // --- shading helpers ---

    /** A cylinder across [x0]..[x1]: lit on the left, a highlight, then falling into shadow. */
    private fun round(base: Color, x0: Float, x1: Float): Brush = Brush.linearGradient(
        0f to lerp(base, Color.White, 0.35f),
        0.3f to lerp(base, Color.White, 0.12f),
        0.65f to base,
        1f to lerp(base, Color.Black, 0.35f),
        start = Offset(x0, 0f), end = Offset(x1, 0f),
    )

    private val metal = listOf(Color(0xFFF4F5F7), Color(0xFFB9BDC4), Color(0xFF7D828B), Color(0xFFC9CDD3))
    private fun metal(x0: Float, x1: Float): Brush = Brush.linearGradient(metal, Offset(x0, 0f), Offset(x1, 0f))

    private val gold = listOf(Color(0xFFFFF1B8), Color(0xFFE2B84A), Color(0xFFA9781E), Color(0xFFE9C766))
    private fun gold(x0: Float, x1: Float): Brush = Brush.linearGradient(gold, Offset(x0, 0f), Offset(x1, 0f))

    private fun wood(x0: Float, x1: Float): Brush =
        Brush.linearGradient(listOf(Color(0xFFF5DEB8), Color(0xFFE2BF8E), Color(0xFFC79E6A)), Offset(x0, 0f), Offset(x1, 0f))

    private fun ImageVector.Builder.shape(fill: Brush, draw: PathBuilder.() -> Unit) = path(fill = fill, pathBuilder = draw)
    private fun ImageVector.Builder.shape(fill: Color, draw: PathBuilder.() -> Unit) = path(fill = SolidColor(fill), pathBuilder = draw)

    private fun PathBuilder.rect(x0: Float, y0: Float, x1: Float, y1: Float) {
        moveTo(x0, y0); lineTo(x1, y0); lineTo(x1, y1); lineTo(x0, y1); close()
    }

    private fun PathBuilder.roundTop(x0: Float, y0: Float, x1: Float, y1: Float, r: Float) {
        moveTo(x0, y1); lineTo(x0, y0 + r)
        quadTo(x0, y0, x0 + r, y0); lineTo(x1 - r, y0)
        quadTo(x1, y0, x1, y0 + r); lineTo(x1, y1); close()
    }

    /** A band narrowing (or widening) from [a0]..[a1] at [y0] to [b0]..[b1] at [y1]. */
    private fun PathBuilder.trap(y0: Float, y1: Float, a0: Float, a1: Float, b0: Float, b1: Float) {
        moveTo(a0, y0); lineTo(a1, y0); lineTo(b1, y1); lineTo(b0, y1); close()
    }

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy); arcTo(r, r, 0f, true, true, cx + r, cy); arcTo(r, r, 0f, true, true, cx - r, cy); close()
    }

    private val outline = Color(0x55000000)
    private val plastic = Color(0xFF2B2D31)

    private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

    /** Chalk-like bodies read as white when the ink is (near) black. */
    private fun chalkBody(ink: Color) = if (ink.luminance() < 0.08f) Color(0xFFF2F0EA) else ink

    // --- pens ---

    /** Click ballpoint: a plunger in the ink, a clear barrel showing the refill, metal clip and cone. */
    private fun ImageVector.Builder.ballpoint(ink: Color) {
        shape(outline) { roundTop(41f, 0f, 59f, 79f, 6f) }
        shape(round(ink, 45f, 55f)) { roundTop(45f, 1f, 55f, 9f, 3f) }
        shape(round(Color(0xFFE7EAEE), 42f, 58f)) { roundTop(42f, 8f, 58f, 66f, 5f) }
        shape(ink.copy(alpha = 0.85f)) { rect(48.6f, 12f, 51.4f, 64f) }
        shape(metal(57f, 62f)) { moveTo(57f, 10f); lineTo(61.5f, 10f); lineTo(61.5f, 42f); quadTo(61.5f, 45f, 59.5f, 45f); lineTo(57f, 45f); close() }
        shape(round(plastic, 43f, 57f)) { rect(43f, 66f, 57f, 78f) }
        shape(Color(0x33FFFFFF)) { for (y in listOf(68f, 71f, 74f)) rect(43f, y, 57f, y + 1f) }
        shape(metal(43f, 57f)) { trap(78f, 92f, 43f, 57f, 48f, 52f) }
        shape(ink) { moveTo(48f, 92f); lineTo(52f, 92f); lineTo(50f, 98f); close() }
    }

    /** Gel pen: a tinted see-through body, cap end and clip in the ink, rubber grip, needle tip. */
    private fun ImageVector.Builder.gel(ink: Color) {
        shape(outline) { roundTop(41f, 1f, 59f, 81f, 7f) }
        shape(round(lerp(ink, Color.White, 0.72f), 42f, 58f)) { roundTop(42f, 2f, 58f, 66f, 6f) }
        shape(round(ink, 42f, 58f)) { roundTop(42f, 2f, 58f, 12f, 6f) }
        shape(round(lerp(ink, Color.Black, 0.2f), 57f, 61f)) { moveTo(57f, 5f); lineTo(61f, 5f); lineTo(61f, 36f); quadTo(61f, 39f, 59f, 39f); lineTo(57f, 39f); close() }
        shape(ink.copy(alpha = 0.9f)) { rect(48f, 14f, 52f, 64f) }
        shape(round(lerp(ink, Color.White, 0.3f), 42f, 58f)) { rect(42f, 64f, 58f, 80f) }
        shape(Color(0x30000000)) { for (y in listOf(67f, 71f, 75f)) rect(42f, y, 58f, y + 1.2f) }
        shape(round(lerp(ink, Color.Black, 0.15f), 43f, 57f)) { trap(80f, 89f, 42f, 58f, 47f, 53f) }
        shape(metal(48.5f, 51.5f)) { rect(48.8f, 89f, 51.2f, 95f) }
        shape(ink) { moveTo(48.8f, 95f); lineTo(51.2f, 95f); lineTo(50f, 98.5f); close() }
    }

    /** Fountain pen: black lacquer with gold bands and clip, a gold nib with its slit and breather. */
    private fun ImageVector.Builder.fountain(ink: Color) {
        shape(outline) { roundTop(39f, 1f, 61f, 73f, 8f) }
        shape(round(Color(0xFF1E1F24), 40f, 60f)) { roundTop(40f, 2f, 60f, 63f, 8f) }
        shape(gold(40f, 60f)) { rect(40f, 18f, 60f, 22f); rect(40f, 50f, 60f, 52.5f) }
        shape(gold(58f, 63f)) { moveTo(58.5f, 5f); lineTo(62.5f, 5f); lineTo(62.5f, 34f); quadTo(62.5f, 37f, 60.5f, 37f); lineTo(58.5f, 37f); close() }
        shape(Color(0x44FFFFFF)) { rect(43f, 6f, 45f, 60f) }
        shape(round(Color(0xFF2E3036), 42f, 58f)) { trap(63f, 72f, 42f, 58f, 44f, 56f) }
        shape(gold(41f, 59f)) { moveTo(41f, 72f); lineTo(59f, 72f); curveTo(59f, 82f, 54f, 90f, 50f, 97f); curveTo(46f, 90f, 41f, 82f, 41f, 72f); close() }
        shape(Color(0xFF5A4210)) { rect(49.6f, 81f, 50.4f, 96f); circle(50f, 80f, 1.8f) }
        shape(ink) { moveTo(48.8f, 94.5f); lineTo(51.2f, 94.5f); lineTo(50f, 99f); close() }
    }

    /** Dip pen for broad-edge lettering: a slim wooden holder, a ferrule and a wide square nib. */
    private fun ImageVector.Builder.dipPen(ink: Color) {
        shape(outline) { moveTo(45f, 0f); lineTo(55f, 0f); lineTo(58f, 69f); lineTo(42f, 69f); close() }
        shape(round(Color(0xFF7A4A2C), 44f, 56f)) { moveTo(46f, 1f); lineTo(54f, 1f); lineTo(56f, 58f); lineTo(44f, 58f); close() }
        shape(Color(0x33FFFFFF)) { rect(47f, 4f, 48.4f, 56f) }
        shape(metal(43f, 57f)) { rect(43f, 58f, 57f, 68f) }
        shape(Color(0x33000000)) { rect(43f, 61f, 57f, 62f); rect(43f, 64f, 57f, 65f) }
        shape(Brush.linearGradient(listOf(Color(0xFFD9DCE1), Color(0xFF8C9199), Color(0xFFBFC3C9)), Offset(41f, 0f), Offset(59f, 0f))) {
            trap(68f, 90f, 43f, 57f, 41f, 59f)
        }
        shape(Color(0xFF4A4E55)) { rect(49.5f, 74f, 50.5f, 91f); circle(50f, 73f, 1.6f) }
        shape(ink) { rect(41f, 90f, 59f, 96f) }
    }

    /** Technical pen: long black body with a ring in the ink, a cone and a thin metal tube. */
    private fun ImageVector.Builder.technical(ink: Color) {
        shape(outline) { roundTop(40f, 1f, 60f, 77f, 5f) }
        shape(round(Color(0xFF26282C), 41f, 59f)) { roundTop(41f, 2f, 59f, 62f, 5f) }
        shape(round(ink, 41f, 59f)) { rect(41f, 10f, 59f, 15f) }
        shape(Color(0xFFE8E8E8)) { rect(41f, 44f, 59f, 46.5f) }
        shape(Color(0x33FFFFFF)) { rect(44f, 18f, 46f, 60f) }
        shape(round(Color(0xFF3A3D42), 41f, 59f)) { trap(62f, 76f, 41f, 59f, 46.5f, 53.5f) }
        shape(metal(48.4f, 51.6f)) { rect(48.6f, 76f, 51.4f, 95f) }
        shape(ink) { rect(48.9f, 95f, 51.1f, 98.5f) }
    }

    /** Fineliner: a slim striped body in the ink, a white cone and a fine fibre tip. */
    private fun ImageVector.Builder.fineliner(ink: Color) {
        shape(outline) { roundTop(43f, 1f, 57f, 87f, 5f) }
        shape(round(lerp(ink, Color.White, 0.1f), 44f, 56f)) { roundTop(44f, 2f, 56f, 74f, 4f) }
        shape(round(lerp(ink, Color.Black, 0.3f), 44f, 56f)) { roundTop(44f, 2f, 56f, 10f, 4f) }
        shape(Color(0x66FFFFFF)) {
            var y = 14f
            while (y < 70f) { moveTo(44f, y + 4f); lineTo(56f, y); lineTo(56f, y + 2.4f); lineTo(44f, y + 6.4f); close(); y += 9f }
        }
        shape(round(Color(0xFFE6E8EC), 44f, 56f)) { trap(74f, 86f, 44f, 56f, 48f, 52f) }
        shape(metal(49f, 51f)) { rect(49f, 86f, 51f, 93f) }
        shape(ink) { rect(49.3f, 93f, 50.7f, 98.5f) }
    }

    /** Motion streaks beside a pen, in its own (upright) frame. */
    private fun ImageVector.Builder.speedLines(ink: Color) {
        shape(ink.copy(alpha = 0.45f)) { roundTop(30f, 24f, 33f, 60f, 1.5f); roundTop(24f, 38f, 27f, 66f, 1.5f); roundTop(67f, 30f, 70f, 58f, 1.5f) }
    }

    /** A dashed line drawn out from the tip. */
    private fun ImageVector.Builder.dashes(ink: Color) {
        shape(ink) { for (x in listOf(26f, 42f, 58f, 74f)) roundTop(x, 90f, x + 10f, 94f, 2f) }
    }

    // --- pencils ---

    /** Wooden pencil: yellow hex barrel, metal ferrule, pink eraser, bare wood and the coloured lead. */
    private fun ImageVector.Builder.pencil(ink: Color) {
        val yellow = Color(0xFFF6C443)
        shape(outline) { roundTop(39f, 1f, 61f, 72f, 7f) }
        shape(round(Color(0xFFF08DA0), 40f, 60f)) { roundTop(40f, 2f, 60f, 12f, 6f) }
        shape(metal(40f, 60f)) { rect(40f, 12f, 60f, 22f) }
        shape(Color(0x33000000)) { rect(40f, 15f, 60f, 16f); rect(40f, 18.5f, 60f, 19.5f) }
        shape(lerp(yellow, Color.White, 0.25f)) { rect(40f, 22f, 46.7f, 71f) }
        shape(yellow) { rect(46.7f, 22f, 53.3f, 71f) }
        shape(lerp(yellow, Color.Black, 0.22f)) { rect(53.3f, 22f, 60f, 71f) }
        shape(wood(40f, 60f)) { trap(71f, 86f, 40f, 60f, 46.4f, 53.6f) }
        shape(ink) { moveTo(46.4f, 86f); lineTo(53.6f, 86f); lineTo(50f, 97f); close() }
    }

    /** Mechanical pencil: metal cap, blue-grey body and clip, knurled grip, cone, sleeve and lead. */
    private fun ImageVector.Builder.mechanical(ink: Color) {
        shape(outline) { roundTop(41f, 0f, 59f, 87f, 4f) }
        shape(metal(44f, 56f)) { roundTop(44f, 1f, 56f, 10f, 3f) }
        shape(round(Color(0xFF4A5A73), 42f, 58f)) { rect(42f, 10f, 58f, 56f) }
        shape(metal(57f, 62f)) { moveTo(57f, 12f); lineTo(61.5f, 12f); lineTo(61.5f, 38f); quadTo(61.5f, 41f, 59.5f, 41f); lineTo(57f, 41f); close() }
        shape(metal(42f, 58f)) { rect(42f, 56f, 58f, 74f) }
        shape(Color(0x48000000)) { var y = 57.5f; while (y < 73f) { rect(42f, y, 58f, y + 0.9f); y += 2.6f } }
        shape(round(Color(0xFF2D3748), 42f, 58f)) { trap(74f, 86f, 42f, 58f, 47.5f, 52.5f) }
        shape(metal(48.6f, 51.4f)) { rect(48.8f, 86f, 51.2f, 93f) }
        shape(ink) { rect(49.3f, 93f, 50.7f, 98.5f) }
    }

    /** Woodless graphite: a lacquered stick sharpened to a long graphite cone. */
    private fun ImageVector.Builder.graphiteStick(ink: Color) {
        shape(outline) { moveTo(39f, 5f); quadTo(39f, 1f, 44f, 1f); lineTo(56f, 1f); quadTo(61f, 1f, 61f, 5f); lineTo(61f, 70f); lineTo(50f, 98f); lineTo(39f, 70f); close() }
        shape(round(Color(0xFF34343A), 40f, 60f)) { roundTop(40f, 2f, 60f, 70f, 4f) }
        shape(Color(0x30FFFFFF)) { rect(44f, 6f, 46.5f, 68f) }
        shape(Brush.linearGradient(listOf(Color(0xFFB4B7BD), Color(0xFF6D7178), Color(0xFF3D4046)), Offset(40f, 0f), Offset(60f, 0f))) {
            trap(70f, 90f, 40f, 60f, 46.8f, 53.2f)
        }
        shape(ink) { moveTo(46.8f, 90f); lineTo(53.2f, 90f); lineTo(50f, 98f); close() }
    }

    /** Coloured pencil: a round barrel in the ink, a dipped end, a gold band, wood and lead. */
    private fun ImageVector.Builder.colorPencil(ink: Color) {
        shape(outline) { roundTop(40f, 1f, 60f, 72f, 2f) }
        shape(round(lerp(ink, Color.Black, 0.3f), 41f, 59f)) { roundTop(41f, 2f, 59f, 8f, 2f) }
        shape(round(ink, 41f, 59f)) { rect(41f, 8f, 59f, 71f) }
        shape(Color(0xFFE2BD54)) { rect(41f, 24f, 59f, 26f) }
        shape(Color(0x88FFFFFF)) { rect(41f, 28f, 59f, 29f) }
        shape(wood(41f, 59f)) { trap(71f, 86f, 41f, 59f, 46.6f, 53.4f) }
        shape(ink) { moveTo(46.6f, 86f); lineTo(53.4f, 86f); lineTo(50f, 97f); close() }
    }

    /** A blue water drop: the pencil's colour washes out. */
    private fun ImageVector.Builder.waterDrop() {
        shape(Brush.verticalGradient(listOf(Color(0xFFB3E0FF), Color(0xFF3D9BE9)), startY = 6f, endY = 34f)) {
            moveTo(24f, 6f); curveTo(28f, 14f, 34f, 20f, 34f, 26f); curveTo(34f, 31f, 29.5f, 35f, 24f, 35f); curveTo(18.5f, 35f, 14f, 31f, 14f, 26f); curveTo(14f, 20f, 20f, 14f, 24f, 6f); close()
        }
        shape(Color(0x99FFFFFF)) { circle(20.5f, 26f, 2.4f) }
    }

    /** China marker: a paper-wrapped wax pencil with its pull string and a blunt wax tip. */
    private fun ImageVector.Builder.waxPencil(ink: Color) {
        shape(outline) { roundTop(40f, 1f, 60f, 79f, 6f) }
        shape(round(Color(0xFFF3EFE4), 41f, 59f)) { roundTop(41f, 2f, 59f, 78f, 6f) }
        shape(Color(0x2A000000)) {
            var y = 8f
            while (y < 70f) { moveTo(41f, y); lineTo(59f, y + 6f); lineTo(59f, y + 7.2f); lineTo(41f, y + 1.2f); close(); y += 11f }
        }
        shape(Color(0xFFB3261E)) { rect(41f, 40f, 59f, 41.4f) }
        shape(round(ink, 43f, 57f)) { moveTo(43f, 78f); lineTo(57f, 78f); lineTo(57f, 88f); quadTo(57f, 96f, 50f, 97f); quadTo(43f, 96f, 43f, 88f); close() }
    }

    // --- markers ---

    /** Bullet-tip marker: a fat pale body with a cap and band in the ink, a round fat tip. */
    private fun ImageVector.Builder.bulletMarker(ink: Color) {
        shape(outline) { roundTop(35f, 2f, 65f, 80f, 8f) }
        shape(round(lerp(ink, Color.Black, 0.1f), 36f, 64f)) { roundTop(36f, 3f, 64f, 24f, 7f) }
        shape(round(Color(0xFFF1F2F4), 36f, 64f)) { rect(36f, 24f, 64f, 71f) }
        shape(round(ink, 36f, 64f)) { rect(36f, 38f, 64f, 56f) }
        shape(round(Color(0xFFD4D7DC), 40f, 60f)) { trap(71f, 80f, 38f, 62f, 43f, 57f) }
        shape(round(ink, 43f, 57f)) { moveTo(44f, 80f); lineTo(56f, 80f); lineTo(56f, 87f); quadTo(56f, 95f, 50f, 95f); quadTo(44f, 95f, 44f, 87f); close() }
    }

    /** Permanent marker: black cap with its clip, a grey body with a band in the ink, fine bullet. */
    private fun ImageVector.Builder.permanent(ink: Color) {
        shape(outline) { roundTop(42f, 1f, 58f, 85f, 5f) }
        shape(round(Color(0xFF222428), 43f, 57f)) { roundTop(43f, 2f, 57f, 30f, 5f) }
        shape(round(Color(0xFF3B3E44), 56f, 61f)) { moveTo(56f, 6f); lineTo(60.5f, 6f); lineTo(60.5f, 26f); quadTo(60.5f, 28f, 58.5f, 28f); lineTo(56f, 28f); close() }
        shape(round(Color(0xFFD7DADF), 43f, 57f)) { rect(43f, 30f, 57f, 76f) }
        shape(round(ink, 43f, 57f)) { rect(43f, 44f, 57f, 53f) }
        shape(round(Color(0xFF222428), 43f, 57f)) { trap(76f, 84f, 43f, 57f, 46.5f, 53.5f) }
        shape(ink) { moveTo(47.5f, 84f); lineTo(52.5f, 84f); lineTo(52.5f, 91f); quadTo(52.5f, 95.5f, 50f, 96f); quadTo(47.5f, 95.5f, 47.5f, 91f); close() }
    }

    /** Felt-tip (school) pen: a slim body all in the ink, a white collar and a long fibre cone. */
    private fun ImageVector.Builder.feltTip(ink: Color) {
        shape(outline) { roundTop(43f, 1f, 57f, 81f, 5f) }
        shape(round(Color(0xFFF2F2F2), 44f, 56f)) { roundTop(44f, 2f, 56f, 9f, 4f) }
        shape(round(lerp(ink, Color.White, 0.18f), 44f, 56f)) { rect(44f, 9f, 56f, 72f) }
        shape(Color(0x55FFFFFF)) { rect(46.5f, 11f, 48.5f, 70f) }
        shape(round(Color(0xFFF2F2F2), 44f, 56f)) { trap(72f, 80f, 44f, 56f, 47f, 53f) }
        shape(ink) { moveTo(47.5f, 80f); lineTo(52.5f, 80f); lineTo(50.7f, 97.5f); lineTo(49.3f, 97.5f); close() }
    }

    /** Whiteboard marker: a chunky white body, the cap posted on the end and a fat round tip. */
    private fun ImageVector.Builder.whiteboard(ink: Color) {
        shape(outline) { roundTop(33f, 1f, 67f, 84f, 9f) }
        shape(round(Color(0xFFF4F5F7), 34f, 66f)) { roundTop(34f, 10f, 66f, 74f, 6f) }
        shape(round(ink, 34f, 66f)) { roundTop(34f, 2f, 66f, 18f, 8f) }
        shape(round(ink, 34f, 66f)) { rect(34f, 38f, 66f, 54f) }
        shape(Color(0xCCFFFFFF)) { rect(40f, 44f, 60f, 47f) }
        shape(round(Color(0xFFC9CDD3), 36f, 64f)) { trap(74f, 83f, 36f, 64f, 42f, 58f) }
        shape(ink) { moveTo(43f, 83f); lineTo(57f, 83f); lineTo(57f, 88f); quadTo(57f, 96f, 50f, 96f); quadTo(43f, 96f, 43f, 88f); close() }
    }

    /** Copic-style alcohol marker: pale oval body, colour caps, a colour square and a brush nib. */
    private fun ImageVector.Builder.copic(ink: Color) {
        shape(outline) { roundTop(39f, 0f, 61f, 79f, 6f) }
        shape(round(ink, 40f, 60f)) { roundTop(40f, 1f, 60f, 16f, 6f) }
        shape(Color(0xFFF7F7F7)) { rect(40f, 16f, 60f, 18f) }
        shape(round(Color(0xFFE4E6EA), 40f, 60f)) { rect(40f, 18f, 60f, 66f) }
        shape(ink) { rect(44f, 28f, 56f, 40f) }
        shape(Color(0x66000000)) { rect(45f, 46f, 55f, 47.5f); rect(46.5f, 50f, 53.5f, 51.5f) }
        shape(round(ink, 40f, 60f)) { rect(40f, 66f, 60f, 72f) }
        shape(round(Color(0xFFF7F7F7), 42f, 58f)) { trap(72f, 78f, 42f, 58f, 46f, 54f) }
        shape(ink) { moveTo(46f, 78f); lineTo(54f, 78f); curveTo(55f, 86f, 52f, 92f, 50f, 98f); curveTo(48f, 92f, 45f, 86f, 46f, 78f); close() }
    }

    // --- highlighters ---

    /** Highlighter: a wide translucent body and cap in the ink, a slanted chisel. */
    private fun ImageVector.Builder.highlighter(ink: Color) {
        val bright = lerp(ink, Color.White, 0.15f)
        shape(outline) { roundTop(33f, 2f, 67f, 64f, 8f) }
        shape(round(lerp(ink, Color.Black, 0.2f), 34f, 66f)) { roundTop(34f, 3f, 66f, 22f, 7f) }
        shape(round(bright, 34f, 66f)) { rect(34f, 22f, 66f, 63f) }
        shape(Color(0x66FFFFFF)) { rect(40f, 28f, 44f, 58f) }
        shape(round(Color(0xFF3A3D42), 37f, 63f)) { trap(63f, 75f, 36f, 64f, 42f, 58f) }
        shape(round(ink, 43f, 57f)) { moveTo(43f, 75f); lineTo(57f, 75f); lineTo(57f, 83f); lineTo(43f, 94f); close() }
    }

    /** Pen-style highlighter: a slim bright body with a clip and a narrow chisel. */
    private fun ImageVector.Builder.slimHighlighter(ink: Color) {
        shape(outline) { roundTop(42f, 1f, 58f, 80f, 6f) }
        shape(round(lerp(ink, Color.White, 0.1f), 43f, 57f)) { roundTop(43f, 2f, 57f, 70f, 6f) }
        shape(round(lerp(ink, Color.Black, 0.25f), 56f, 61f)) { moveTo(56f, 5f); lineTo(60.5f, 5f); lineTo(60.5f, 34f); quadTo(60.5f, 37f, 58.5f, 37f); lineTo(56f, 37f); close() }
        shape(Color(0x66FFFFFF)) { rect(46f, 8f, 48f, 66f) }
        shape(round(Color(0xFF3A3D42), 43f, 57f)) { trap(70f, 79f, 43f, 57f, 46f, 54f) }
        shape(ink) { moveTo(46f, 79f); lineTo(54f, 79f); lineTo(54f, 87f); lineTo(46f, 95f); close() }
    }

    // --- chalk, charcoal and pastel ---

    /** A stick of chalk in the ink: chalky, with a worn rounded tip. */
    private fun ImageVector.Builder.chalk(ink: Color) {
        val body = chalkBody(ink)
        shape(outline) { moveTo(39f, 8f); quadTo(39f, 3f, 45f, 3f); lineTo(55f, 3f); quadTo(61f, 3f, 61f, 8f); lineTo(61f, 80f); quadTo(61f, 95f, 50f, 96f); quadTo(39f, 95f, 39f, 80f); close() }
        shape(round(body, 40f, 60f)) { moveTo(40f, 8f); quadTo(40f, 4f, 45f, 4f); lineTo(55f, 4f); quadTo(60f, 4f, 60f, 8f); lineTo(60f, 80f); quadTo(60f, 94f, 50f, 95f); quadTo(40f, 94f, 40f, 80f); close() }
        shape(Color(0x22000000)) { rect(40f, 30f, 60f, 31.5f); rect(40f, 56f, 60f, 57.5f) }
        shape(Color(0x55FFFFFF)) { rect(43f, 8f, 46f, 84f) }
    }

    private fun ImageVector.Builder.dust(ink: Color) {
        val c = (if (ink.luminance() < 0.08f) Color(0xFFBFBDB6) else ink).copy(alpha = 0.6f)
        shape(c) { circle(12f, 86f, 3f); circle(22f, 94f, 2.4f); circle(8f, 74f, 2f) }
    }

    /** Vine charcoal: a knotty, burnt twig. */
    private fun ImageVector.Builder.vineCharcoal(ink: Color) {
        val twig: PathBuilder.() -> Unit = {
            moveTo(44f, 5f); curveTo(47f, 2f, 53f, 2f, 56f, 5f); lineTo(57f, 38f); curveTo(58f, 43f, 55f, 45f, 56f, 50f)
            lineTo(57.5f, 84f); curveTo(57f, 93f, 53f, 97f, 50f, 97f); curveTo(46f, 95f, 44f, 90f, 44f, 84f)
            lineTo(43f, 50f); curveTo(42f, 45f, 45f, 43f, 44f, 38f); close()
        }
        shape(outline, twig)
        shape(round(Color(0xFF2C2A28), 43f, 58f), twig)
        shape(Color(0x3DFFFFFF)) { rect(46.5f, 8f, 47.6f, 36f); rect(46f, 52f, 47.2f, 82f); circle(53f, 44f, 1.6f); circle(48f, 66f, 1.2f) }
        shape(ink.copy(alpha = 0.85f)) { moveTo(44.5f, 86f); curveTo(47f, 89f, 53f, 89f, 57.4f, 86f); curveTo(57f, 93f, 53f, 97f, 50f, 97f); curveTo(46f, 95f, 44.6f, 90f, 44.5f, 86f); close() }
    }

    /** Compressed charcoal: a square black stick cut on the slant. */
    private fun ImageVector.Builder.charcoalBlock(ink: Color) {
        shape(outline) { moveTo(39f, 3f); lineTo(61f, 3f); lineTo(61f, 85f); lineTo(39f, 96f); close() }
        shape(Color(0xFF2A2A2D)) { moveTo(40f, 4f); lineTo(50f, 4f); lineTo(50f, 90f); lineTo(40f, 95f); close() }
        shape(Color(0xFF17171A)) { moveTo(50f, 4f); lineTo(60f, 4f); lineTo(60f, 85f); lineTo(50f, 90f); close() }
        shape(Color(0x22FFFFFF)) { rect(42f, 8f, 44f, 88f) }
        shape(ink) { moveTo(40f, 93f); lineTo(60f, 83f); lineTo(60f, 86f); lineTo(40f, 96f); close() }
    }

    /** Charcoal pencil: a black wooden pencil with a white end and a gold line. */
    private fun ImageVector.Builder.charcoalPencil(ink: Color) {
        val black = Color(0xFF2A2B2F)
        shape(outline) { roundTop(39f, 1f, 61f, 72f, 2f) }
        shape(Color(0xFFF4F4F4)) { roundTop(40f, 2f, 60f, 7f, 2f) }
        shape(lerp(black, Color.White, 0.18f)) { rect(40f, 7f, 46.7f, 71f) }
        shape(black) { rect(46.7f, 7f, 53.3f, 71f) }
        shape(lerp(black, Color.Black, 0.4f)) { rect(53.3f, 7f, 60f, 71f) }
        shape(Color(0xFFE2BD54)) { rect(40f, 30f, 60f, 31.5f) }
        shape(wood(40f, 60f)) { trap(71f, 86f, 40f, 60f, 46.4f, 53.6f) }
        shape(ink) { moveTo(46.4f, 86f); lineTo(53.6f, 86f); lineTo(50f, 97f); close() }
    }

    /** Conté / sanguine: a square stick in the ink, two faces lit differently, a worn tip. */
    private fun ImageVector.Builder.conte(ink: Color) {
        val body = chalkBody(ink)
        shape(outline) { moveTo(40f, 3f); lineTo(60f, 3f); lineTo(60f, 86f); lineTo(55f, 96f); lineTo(45f, 96f); lineTo(40f, 86f); close() }
        shape(lerp(body, Color.White, 0.18f)) { rect(41f, 4f, 50f, 86f) }
        shape(lerp(body, Color.Black, 0.2f)) { rect(50f, 4f, 59f, 86f) }
        shape(lerp(body, Color.Black, 0.35f)) { trap(86f, 95f, 41f, 59f, 45f, 55f) }
        shape(Color(0x22FFFFFF)) { rect(43f, 8f, 44.5f, 82f) }
    }

    /** Soft pastel: a round stick in the ink with a printed paper wrapper round its middle. */
    private fun ImageVector.Builder.pastelStick(ink: Color) {
        val body = chalkBody(ink)
        shape(outline) { roundTop(39f, 2f, 61f, 84f, 8f) }
        shape(round(body, 41f, 59f)) { roundTop(41f, 3f, 59f, 80f, 8f) }
        shape(round(body, 41f, 59f)) { moveTo(41f, 80f); lineTo(59f, 80f); quadTo(59f, 95f, 50f, 96f); quadTo(41f, 95f, 41f, 80f); close() }
        shape(round(Color(0xFFF5F1E6), 40f, 60f)) { rect(40f, 20f, 60f, 64f) }
        shape(round(lerp(body, Color.Black, 0.1f), 40f, 60f)) { rect(40f, 34f, 60f, 44f) }
        shape(Color(0x55000000)) { rect(44f, 50f, 56f, 51.4f); rect(46f, 54f, 54f, 55.4f) }
    }

    /** Wax crayon: a wax stick in the ink, its paper wrapper with dark bands, a cone tip. */
    private fun ImageVector.Builder.crayon(ink: Color) {
        val body = chalkBody(ink)
        shape(outline) { roundTop(39f, 3f, 61f, 73f, 5f) }
        shape(round(body, 41f, 59f)) { roundTop(41f, 4f, 59f, 72f, 4f) }
        shape(round(lerp(body, Color.White, 0.12f), 40f, 60f)) { rect(40f, 16f, 60f, 66f) }
        shape(Color(0xD91A1A1A)) {
            for (y in listOf(18f, 61f)) { moveTo(40f, y); lineTo(60f, y); lineTo(60f, y + 3f); lineTo(40f, y + 3f); close() }
            moveTo(44f, 34f); quadTo(50f, 30f, 56f, 34f); lineTo(56f, 46f); quadTo(50f, 50f, 44f, 46f); close()
        }
        shape(Color(0x99FFFFFF)) { rect(46.5f, 38f, 53.5f, 39.4f); rect(47.5f, 41.5f, 52.5f, 42.9f) }
        shape(round(body, 41f, 59f)) { moveTo(41f, 72f); lineTo(59f, 72f); lineTo(54f, 90f); quadTo(50f, 96f, 46f, 90f); close() }
    }

    // --- brushes and effects ---

    /** Paintbrush: lacquered wooden handle, crimped metal ferrule, bristles dipped in the ink. */
    private fun ImageVector.Builder.brush(ink: Color) {
        shape(outline) { moveTo(44f, 1f); lineTo(56f, 1f); lineTo(55f, 56f); lineTo(45f, 56f); close() }
        shape(round(Color(0xFFB5452C), 45f, 55f)) { moveTo(45f, 2f); lineTo(55f, 2f); lineTo(54.2f, 55f); lineTo(45.8f, 55f); close() }
        shape(metal(42f, 58f)) { rect(42f, 55f, 58f, 70f) }
        shape(Color(0x33000000)) { rect(42f, 61f, 58f, 62.2f); rect(42f, 64.5f, 58f, 65.7f) }
        shape(Brush.verticalGradient(listOf(Color(0xFFE8D3A9), lerp(Color(0xFFE8D3A9), ink, 0.5f), ink), startY = 70f, endY = 98f)) {
            moveTo(42f, 70f); lineTo(58f, 70f); curveTo(59f, 80f, 55f, 89f, 50f, 98f); curveTo(45f, 89f, 41f, 80f, 42f, 70f); close()
        }
    }

    /** A splash of colour beside a watercolour brush. */
    private fun ImageVector.Builder.splash(ink: Color) {
        shape(ink.copy(alpha = 0.45f)) { circle(80f, 82f, 9f); circle(68f, 90f, 4f); circle(90f, 70f, 3f) }
    }

    /** Flat brush: a natural wood handle, a ferrule widening to a square-cut bristle head. */
    private fun ImageVector.Builder.flatBrush(ink: Color) {
        shape(outline) { moveTo(45f, 0f); lineTo(55f, 0f); lineTo(56f, 53f); lineTo(63f, 70f); lineTo(63f, 97f); lineTo(37f, 97f); lineTo(37f, 70f); lineTo(44f, 53f); close() }
        shape(round(Color(0xFFCFA273), 45f, 55f)) { moveTo(46f, 1f); lineTo(54f, 1f); lineTo(55f, 54f); lineTo(45f, 54f); close() }
        shape(Color(0x30FFFFFF)) { rect(47.5f, 4f, 49f, 52f) }
        shape(metal(38f, 62f)) { trap(54f, 70f, 44f, 56f, 38f, 62f) }
        shape(Color(0x33000000)) { rect(41f, 62f, 59f, 63.2f) }
        shape(Brush.verticalGradient(listOf(Color(0xFFE8D3A9), lerp(Color(0xFFE8D3A9), ink, 0.55f), ink), startY = 70f, endY = 96f)) { rect(38f, 70f, 62f, 96f) }
        shape(Color(0x22000000)) { for (x in listOf(44f, 50f, 56f)) rect(x, 72f, x + 0.8f, 95f) }
    }

    /** Brush pen: a dark pen body with a cap end and an ink window, a soft brush tip. */
    private fun ImageVector.Builder.brushPen(ink: Color) {
        shape(outline) { roundTop(42f, 1f, 58f, 73f, 6f) }
        shape(round(Color(0xFF2E3035), 43f, 57f)) { roundTop(43f, 2f, 57f, 64f, 6f) }
        shape(round(ink, 43f, 57f)) { roundTop(43f, 2f, 57f, 11f, 6f) }
        shape(round(lerp(ink, Color.White, 0.25f), 46f, 54f)) { rect(46f, 28f, 54f, 50f) }
        shape(metal(43f, 57f)) { trap(64f, 72f, 43f, 57f, 45f, 55f) }
        shape(ink) { moveTo(45f, 72f); lineTo(55f, 72f); curveTo(56f, 82f, 53f, 90f, 50f, 98f); curveTo(47f, 90f, 44f, 82f, 45f, 72f); close() }
    }

    /** Airbrush: a chrome body with its trigger, a colour cup on the side and a fine needle cap. */
    private fun ImageVector.Builder.airbrush(ink: Color) {
        shape(Color(0xFF3A3D42)) { rect(47f, 0f, 53f, 9f) }
        shape(outline) { roundTop(43f, 7f, 57f, 81f, 6f) }
        shape(metal(44f, 56f)) { roundTop(44f, 8f, 56f, 80f, 6f) }
        shape(round(Color(0xFF2B2D31), 55f, 62f)) { roundTop(55f, 38f, 62f, 46f, 2f) }
        shape(metal(57f, 72f)) { moveTo(56f, 20f); lineTo(70f, 16f); lineTo(72f, 34f); lineTo(56f, 31f); close() }
        shape(ink) { moveTo(58f, 21f); lineTo(69f, 18f); lineTo(70.4f, 31f); lineTo(58f, 29f); close() }
        shape(metal(44f, 56f)) { trap(80f, 93f, 44f, 56f, 48.5f, 51.5f) }
        shape(ink) { rect(49.2f, 93f, 50.8f, 97f) }
    }

    /** Fine paint mist: a cloud of dots around ([cx], [cy]). */
    private fun ImageVector.Builder.mist(ink: Color, cx: Float, cy: Float) {
        shape(ink.copy(alpha = 0.55f)) {
            for ((dx, dy, r) in listOf(Triple(8f, 18f, 2.2f), Triple(14f, 26f, 1.6f), Triple(4f, 26f, 1.8f), Triple(12f, 12f, 1.4f), Triple(2f, 16f, 1.2f), Triple(18f, 20f, 1.2f))) circle(cx + dx, cy + dy, r)
        }
    }

    /** Neon tube marker: a dark body whose window and tip glow in the ink. */
    private fun ImageVector.Builder.neon(ink: Color) {
        shape(outline) { roundTop(42f, 3f, 58f, 84f, 6f) }
        shape(round(Color(0xFF1E1F24), 43f, 57f)) { roundTop(43f, 4f, 57f, 74f, 6f) }
        shape(lerp(ink, Color.White, 0.35f)) { roundTop(46f, 12f, 54f, 68f, 3f) }
        shape(Color(0xB3FFFFFF)) { rect(49.2f, 16f, 50.8f, 64f) }
        shape(round(Color(0xFF3A3D42), 43f, 57f)) { trap(74f, 82f, 43f, 57f, 46.5f, 53.5f) }
        shape(ink) { moveTo(46.5f, 82f); lineTo(53.5f, 82f); lineTo(53.5f, 90f); quadTo(53.5f, 96f, 50f, 96f); quadTo(46.5f, 96f, 46.5f, 90f); close() }
    }

    /** A soft halo in the ink behind a neon pen. */
    private fun ImageVector.Builder.glow(ink: Color) {
        shape(Brush.radialGradient(listOf(ink.copy(alpha = 0.5f), ink.copy(alpha = 0f)), center = Offset(50f, 50f), radius = 50f)) { circle(50f, 50f, 50f) }
    }

    /** A brush whose bristles run through the rainbow. */
    private fun ImageVector.Builder.rainbowBrush() {
        shape(outline) { moveTo(44f, 1f); lineTo(56f, 1f); lineTo(55f, 56f); lineTo(45f, 56f); close() }
        shape(round(Color(0xFF6C4BD8), 45f, 55f)) { moveTo(45f, 2f); lineTo(55f, 2f); lineTo(54.2f, 55f); lineTo(45.8f, 55f); close() }
        shape(metal(42f, 58f)) { rect(42f, 55f, 58f, 70f) }
        shape(Brush.linearGradient(listOf(Color(0xFFE53935), Color(0xFFFB8C00), Color(0xFFFDD835), Color(0xFF43A047), Color(0xFF1E88E5), Color(0xFF8E24AA)), Offset(0f, 70f), Offset(0f, 98f))) {
            moveTo(42f, 70f); lineTo(58f, 70f); curveTo(59f, 80f, 55f, 89f, 50f, 98f); curveTo(45f, 89f, 41f, 80f, 42f, 70f); close()
        }
    }

    /** A spray can standing up, its label in the ink and a puff of paint from the nozzle. */
    private fun ImageVector.Builder.sprayCan(ink: Color) {
        shape(outline) { roundTop(29f, 24f, 71f, 97f, 8f) }
        shape(round(ink, 30f, 70f)) { roundTop(30f, 25f, 70f, 96f, 8f) }
        shape(Color(0xEEFFFFFF)) { rect(30f, 48f, 70f, 74f) }
        shape(round(ink, 30f, 70f)) { rect(30f, 56f, 70f, 63f) }
        shape(metal(34f, 66f)) { moveTo(33f, 27f); quadTo(50f, 13f, 67f, 27f); close() }
        shape(round(Color(0xFF2E3035), 44f, 56f)) { roundTop(44f, 9f, 56f, 20f, 2f) }
        shape(Color(0xFF111111)) { circle(55f, 13f, 1.2f) }
        shape(ink.copy(alpha = 0.55f)) {
            for ((x, y, r) in listOf(Triple(63f, 11f, 2.2f), Triple(70f, 7f, 1.8f), Triple(73f, 14f, 2.4f), Triple(80f, 9f, 1.6f), Triple(84f, 15f, 2f), Triple(78f, 19f, 1.4f), Triple(90f, 6f, 1.4f), Triple(91f, 18f, 1.2f))) circle(x, y, r)
        }
        shape(Color(0x33FFFFFF)) { rect(34f, 30f, 37f, 92f) }
    }

    /** A rubber stamp: a turned wooden knob, a block, the inked rubber and its print. */
    private fun ImageVector.Builder.stamp(ink: Color) {
        shape(outline) { roundTop(37f, 5f, 63f, 27f, 12f) }
        shape(round(Color(0xFFB98A5A), 38f, 62f)) { roundTop(38f, 6f, 62f, 26f, 11f) }
        shape(round(Color(0xFFA47548), 45f, 55f)) { rect(45f, 26f, 55f, 42f) }
        shape(outline) { rect(21f, 41f, 79f, 67f) }
        shape(round(Color(0xFFCFA67A), 22f, 78f)) { rect(22f, 42f, 78f, 66f) }
        shape(Color(0xFF3A3D42)) { rect(24f, 66f, 76f, 72f) }
        shape(ink) {
            // A five-pointed star: the print.
            val cx = 50f; val cy = 86f; val ro = 10f; val ri = 4.2f
            for (i in 0 until 10) {
                val a = Math.PI / 2 + i * Math.PI / 5
                val r = if (i % 2 == 0) ro else ri
                val x = cx + (r * kotlin.math.cos(a)).toFloat()
                val y = cy - (r * kotlin.math.sin(a)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
    }

    /** A paint roller: the roller in the ink, its wire frame and a dark handle. */
    private fun ImageVector.Builder.roller(ink: Color) {
        shape(outline) { roundTop(16f, 12f, 84f, 40f, 8f) }
        shape(Brush.verticalGradient(listOf(lerp(ink, Color.White, 0.35f), ink, lerp(ink, Color.Black, 0.3f)), startY = 13f, endY = 39f)) { roundTop(17f, 13f, 83f, 39f, 7f) }
        shape(Color(0x33FFFFFF)) { rect(22f, 17f, 78f, 19f) }
        shape(metal(80f, 88f)) { rect(83f, 22f, 88f, 26f); rect(84f, 22f, 88f, 52f); rect(50f, 48f, 88f, 52f); rect(48f, 48f, 52f, 62f) }
        shape(round(Color(0xFF2E3035), 43f, 57f)) { roundTop(43f, 60f, 57f, 97f, 6f) }
        shape(Color(0x33FFFFFF)) { rect(46f, 64f, 48f, 93f) }
    }
}

/** The pen's own picture in [ink]. */
internal fun penIcon(pen: PenPreset, ink: Color): ImageVector = KitIcons.get(pen, ink)

