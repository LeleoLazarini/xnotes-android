package com.xnotes.core.tools

import com.xnotes.core.model.Rgba

/** The drawer of the material kit a pen lives in; each one is its own toolbar button. */
enum class PenFamily(val id: String) {
    PEN("pen"),
    PENCIL("pencil"),
    MARKER("marker"),
    HIGHLIGHTER("highlighter"),
    CHALK("chalk"),
    BRUSH("brush");

    companion object {
        fun fromId(id: String?): PenFamily? = entries.firstOrNull { it.id == id }

        /** Where a style belongs when nothing says so: by the tool, the brush, and how bold it is. */
        fun of(tool: Tool, config: ToolConfig): PenFamily = when (tool) {
            Tool.HIGHLIGHTER -> HIGHLIGHTER
            Tool.TAPER -> BRUSH
            Tool.BRUSH -> when (config.brush) {
                Brush.PENCIL, Brush.LEAD -> PENCIL
                Brush.CRAYON, Brush.CHALK, Brush.CHARCOAL, Brush.PASTEL -> CHALK
                Brush.WATERCOLOR, Brush.SPRAY, Brush.RAINBOW, Brush.GOUACHE, Brush.AIRBRUSH,
                Brush.STAMP_STAR, Brush.STAMP_HEART, Brush.STAMP_DOTS, Brush.STAMP_HATCH -> BRUSH
            }
            else -> when {
                config.neon -> BRUSH
                config.baseWidth >= MARKER_WIDTH -> MARKER
                else -> PEN
            }
        }

        /** A plain pen this wide or wider reads as a marker. */
        private const val MARKER_WIDTH = 4.5
    }
}

/**
 * A named pen: a stroke tool and the style it draws with. Picking one arms [tool] with [config],
 * so a pen keeps its own colour ([ToolConfig.colorOverride]) or follows the toolbar's when it has
 * none. The built-in ones ship with the app; the user's own are kept in settings.
 */
data class PenPreset(
    val id: String,
    val name: String,
    val tool: Tool,
    val config: ToolConfig,
    val builtIn: Boolean = false,
    val family: PenFamily = PenFamily.of(tool, config),
) {
    /** The same pen as [other] when tool and style match; the ink colour the toolbar feeds in is ignored. */
    fun matches(tool: Tool, config: ToolConfig): Boolean =
        tool == this.tool && config.copy(rgba = this.config.rgba) == this.config
}

/** The pens every install starts with, drawer by drawer, in the order the menus list them. */
object BuiltInPens {
    private fun pen(family: PenFamily, id: String, name: String, tool: Tool, config: ToolConfig) =
        PenPreset(id, name, tool, config, builtIn = true, family = family)

    private fun d(tool: Tool) = ToolDefaults.configFor(tool)
    private fun lead(width: Double, color: Rgba?, min: Double = 0.85, grain: Double = 0.55) =
        d(Tool.BRUSH).copy(baseWidth = width, pressureMinFactor = min, brush = Brush.LEAD, colorOverride = color, grain = grain)
    private fun pencil(width: Double, min: Double, color: Rgba?, grain: Double = ToolConfig.DEFAULT_GRAIN, size: Double = 1.0) =
        d(Tool.BRUSH).copy(baseWidth = width, pressureMinFactor = min, brush = Brush.PENCIL, colorOverride = color, grain = grain, grainSize = size)
    private fun hl(width: Double, alpha: Double, color: Rgba, straight: Boolean = false) =
        d(Tool.HIGHLIGHTER).copy(baseWidth = width, highlighterAlpha = alpha, colorOverride = color, straightLine = straight)
    private fun flat(width: Double, color: Rgba? = null) =
        d(Tool.PEN).copy(baseWidth = width, pressureEnabled = false, pressureMinFactor = 1.0, colorOverride = color)

    private val F = PenFamily.PEN
    private val L = PenFamily.PENCIL
    private val M = PenFamily.MARKER
    private val H = PenFamily.HIGHLIGHTER
    private val C = PenFamily.CHALK
    private val B = PenFamily.BRUSH

    val all: List<PenPreset> = listOf(
        // Canetas
        pen(F, "ballpoint-fine", "Esferográfica fina", Tool.PEN, d(Tool.PEN).copy(baseWidth = 1.2, pressureMinFactor = 0.75)),
        pen(F, "ballpoint", "Esferográfica", Tool.PEN, d(Tool.PEN).copy(baseWidth = 1.6, pressureMinFactor = 0.70)),
        pen(F, "chisel", "Ponta chanfrada", Tool.CALLIGRAPHY, d(Tool.CALLIGRAPHY).copy(baseWidth = 7.0, pressureMinFactor = 0.9, directionStrength = 0.95)),
        pen(F, "chisel-fine", "Ponta chanfrada fina", Tool.CALLIGRAPHY, d(Tool.CALLIGRAPHY).copy(baseWidth = 3.6, pressureMinFactor = 0.9, directionStrength = 0.95)),
        pen(F, "fountain-wet", "Tinteiro molhado (tinta acumula)", Tool.CALLIGRAPHY, d(Tool.CALLIGRAPHY).copy(baseWidth = 3.2, pressureMinFactor = 0.55, directionStrength = 0.30, inkPool = 0.7)),
        pen(F, "technical-02", "Caneta técnica 0.2", Tool.PEN, flat(0.8)),
        pen(F, "technical-04", "Caneta técnica 0.4", Tool.PEN, flat(1.5)),
        pen(F, "technical-08", "Caneta técnica 0.8", Tool.PEN, flat(2.6)),
        pen(F, "steady", "Caneta estável (letra firme)", Tool.PEN, d(Tool.PEN).copy(baseWidth = 1.8, pressureMinFactor = 0.70, stabilizer = 0.6)),
        pen(F, "gel-05", "Gel 0.5", Tool.PEN, d(Tool.PEN).copy(baseWidth = 2.2, pressureMinFactor = 0.55)),
        pen(F, "gel", "Gel 0.7", Tool.PEN, d(Tool.PEN).copy(baseWidth = 3.0, pressureMinFactor = 0.50)),
        pen(F, "fountain", "Tinteiro", Tool.CALLIGRAPHY, d(Tool.CALLIGRAPHY).copy(baseWidth = 3.6, pressureMinFactor = 0.50, directionStrength = 0.45)),
        pen(F, "fountain-wide", "Tinteiro caligrafia", Tool.CALLIGRAPHY, d(Tool.CALLIGRAPHY).copy(baseWidth = 6.5, pressureMinFactor = 0.45, directionStrength = 0.70)),
        pen(F, "fineliner-01", "Nanquim 0.1", Tool.PEN, flat(0.7)),
        pen(F, "fineliner", "Nanquim 0.3", Tool.PEN, flat(1.0)),
        pen(F, "fineliner-05", "Nanquim 0.5", Tool.PEN, flat(1.6)),
        pen(F, "speed", "Caneta de velocidade", Tool.SPEED, d(Tool.SPEED).copy(baseWidth = 3.0)),
        pen(F, "dashed", "Tracejada", Tool.DASHED, d(Tool.DASHED)),
        pen(F, "correction", "Correção vermelha", Tool.PEN, d(Tool.PEN).copy(baseWidth = 2.2, colorOverride = Rgba(220, 38, 38))),
        pen(F, "review", "Revisão verde", Tool.PEN, d(Tool.PEN).copy(baseWidth = 2.2, colorOverride = Rgba(22, 128, 61))),

        // Lápis
        pen(L, "pencil-4h", "Lápis 4H (bem duro, esboço leve)", Tool.BRUSH, pencil(1.6, 0.8, Rgba(140, 140, 148), grain = 0.85)),
        pen(L, "pencil-2h", "Lápis 2H (duro)", Tool.BRUSH, pencil(1.9, 0.75, Rgba(118, 118, 126), grain = 0.8)),
        pen(L, "pencil-hb", "Lápis HB", Tool.BRUSH, pencil(2.2, 0.65, Rgba(60, 60, 66))),
        pen(L, "pencil-2b", "Lápis 2B", Tool.BRUSH, pencil(2.8, 0.60, Rgba(48, 48, 54))),
        pen(L, "pencil-4b", "Lápis 4B", Tool.BRUSH, pencil(3.3, 0.55, Rgba(42, 42, 47), grain = 0.6)),
        pen(L, "pencil-6b", "Lápis 6B (macio)", Tool.BRUSH, pencil(3.8, 0.55, Rgba(38, 38, 42), grain = 0.55)),
        pen(L, "pencil-8b", "Lápis 8B (bem macio, preto)", Tool.BRUSH, pencil(4.4, 0.50, Rgba(30, 30, 34), grain = 0.5)),
        pen(L, "pencil-smooth", "Lápis liso (acabamento sem grão)", Tool.BRUSH, pencil(2.6, 0.6, Rgba(52, 52, 58), grain = 0.0)),
        pen(L, "pencil-sketch", "Lápis de esboço (grão aberto)", Tool.BRUSH, pencil(3.0, 0.35, Rgba(70, 70, 78), grain = 1.0, size = 1.4)),
        pen(L, "graphite-block", "Grafite integral (largo)", Tool.BRUSH, pencil(8.0, 0.25, Rgba(45, 45, 50), grain = 0.75, size = 1.3)),
        pen(L, "shading", "Lápis de sombrear (deite a caneta)", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 9.0, pressureMinFactor = 0.08, brush = Brush.PENCIL, tiltShade = true)),

        // Lapiseiras: grafite fino, traço de largura quase constante
        pen(L, "mechanical-03", "Lapiseira 0.3", Tool.BRUSH, lead(1.0, Rgba(70, 70, 76))),
        pen(L, "mechanical", "Lapiseira 0.5", Tool.BRUSH, lead(1.4, Rgba(70, 70, 76))),
        pen(L, "mechanical-07", "Lapiseira 0.7", Tool.BRUSH, lead(1.9, Rgba(64, 64, 70))),
        pen(L, "mechanical-09", "Lapiseira 0.9", Tool.BRUSH, lead(2.4, Rgba(60, 60, 66))),
        pen(L, "mechanical-2b", "Lapiseira 0.5 2B (escura)", Tool.BRUSH, lead(1.5, Rgba(40, 40, 45), grain = 0.45)),
        pen(L, "mechanical-20", "Lapiseira 2.0 (grafite grosso)", Tool.BRUSH, lead(4.2, Rgba(55, 55, 60), min = 0.7, grain = 0.65)),

        // Lápis de cor
        pen(L, "colored-pencil", "Lápis de cor", Tool.BRUSH, pencil(3.0, 0.60, null)),
        pen(L, "colored-pencil-wide", "Lápis de cor grosso", Tool.BRUSH, pencil(4.6, 0.55, null)),
        pen(L, "cp-creamy", "Lápis de cor cremoso (cobre bem)", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 3.4, pressureMinFactor = 0.5, brush = Brush.PENCIL, grain = 0.4)),
        pen(L, "cp-soft", "Lápis de cor macio", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 2.8, pressureMinFactor = 0.5, brush = Brush.CRAYON)),
        pen(L, "cp-hard", "Lápis de cor duro (ponta fina)", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 1.4, pressureMinFactor = 0.3, brush = Brush.PENCIL)),
        pen(L, "cp-watercolor", "Lápis aquarelável", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 3.4, pressureMinFactor = 0.45, brush = Brush.WATERCOLOR)),
        pen(L, "cp-pastel", "Lápis pastel seco", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 3.4, pressureMinFactor = 0.6, brush = Brush.CHALK)),
        pen(L, "cp-wax", "Lápis dermatográfico (cera)", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 4.2, pressureMinFactor = 0.85, brush = Brush.CRAYON)),
        pen(L, "cp-coloring", "Lápis de colorir (deitado)", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 7.0, pressureMinFactor = 0.15, brush = Brush.PENCIL, tiltShade = true)),

        // Canetões
        pen(M, "marker", "Pincel atômico", Tool.PEN, flat(6.0)),
        pen(M, "permanent", "Marcador permanente", Tool.PEN, d(Tool.PEN).copy(baseWidth = 4.6, pressureMinFactor = 0.85)),
        pen(M, "felt-tip", "Canetinha hidrocor", Tool.PEN, flat(3.2)),
        pen(M, "fine-marker", "Marcador fino", Tool.PEN, flat(2.4)),
        pen(M, "whiteboard", "Marcador de quadro", Tool.PEN, flat(8.5)),
        // Copic: translucent, darker wherever two strokes cross, like an alcohol marker.
        pen(M, "copic", "Marcador Copic", Tool.HIGHLIGHTER, d(Tool.HIGHLIGHTER).copy(baseWidth = 9.0, highlighterAlpha = 0.55)),
        pen(M, "copic-fine", "Copic fino", Tool.HIGHLIGHTER, d(Tool.HIGHLIGHTER).copy(baseWidth = 4.0, highlighterAlpha = 0.60)),
        pen(M, "copic-wide", "Copic largo", Tool.HIGHLIGHTER, d(Tool.HIGHLIGHTER).copy(baseWidth = 16.0, highlighterAlpha = 0.45)),

        // Marca-textos
        pen(H, "hl-yellow", "Amarelo", Tool.HIGHLIGHTER, hl(16.0, 0.50, Rgba(255, 235, 59))),
        pen(H, "hl-green", "Verde", Tool.HIGHLIGHTER, hl(16.0, 0.50, Rgba(118, 255, 3))),
        pen(H, "hl-pink", "Rosa", Tool.HIGHLIGHTER, hl(16.0, 0.50, Rgba(255, 64, 129))),
        pen(H, "hl-blue", "Azul", Tool.HIGHLIGHTER, hl(16.0, 0.45, Rgba(0, 176, 255))),
        pen(H, "hl-orange", "Laranja", Tool.HIGHLIGHTER, hl(16.0, 0.50, Rgba(255, 145, 0))),
        pen(H, "hl-pastel", "Pastel lilás", Tool.HIGHLIGHTER, hl(20.0, 0.35, Rgba(206, 147, 216))),
        pen(H, "hl-fine", "Fino para sublinhar", Tool.HIGHLIGHTER, hl(7.0, 0.50, Rgba(244, 143, 177))),
        pen(H, "hl-straight", "Reto (régua)", Tool.HIGHLIGHTER, hl(16.0, 0.50, Rgba(255, 235, 59), straight = true)),

        // Gizes
        pen(C, "chalk", "Giz de lousa", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 6.0, pressureMinFactor = 0.80, brush = Brush.CHALK)),
        pen(C, "chalk-wide", "Giz colorido grosso", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 9.0, pressureMinFactor = 0.80, brush = Brush.CHALK)),
        pen(C, "charcoal", "Carvão", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 7.0, pressureMinFactor = 0.65, brush = Brush.CHARCOAL, colorOverride = Rgba(28, 28, 30))),
        pen(C, "charcoal-vine", "Carvão vegetal (fino, claro)", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 4.5, pressureMinFactor = 0.45, brush = Brush.CHARCOAL, colorOverride = Rgba(52, 52, 56), grain = 0.9)),
        pen(C, "charcoal-compressed", "Carvão comprimido (preto intenso)", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 9.0, pressureMinFactor = 0.7, brush = Brush.CHARCOAL, colorOverride = Rgba(18, 18, 20), grain = 0.55)),
        pen(C, "charcoal-pencil", "Lápis carvão", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 3.2, pressureMinFactor = 0.55, brush = Brush.CHARCOAL, colorOverride = Rgba(24, 24, 26), grain = 0.65, grainSize = 0.7)),
        pen(C, "sanguine", "Sanguínea (giz conté)", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 5.0, pressureMinFactor = 0.6, brush = Brush.PASTEL, colorOverride = Rgba(150, 62, 42))),
        pen(C, "conte-white", "Giz conté branco", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 5.0, pressureMinFactor = 0.6, brush = Brush.PASTEL, colorOverride = Rgba(246, 244, 238))),
        pen(C, "soft-pastel", "Pastel seco macio", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 11.0, pressureMinFactor = 0.6, brush = Brush.PASTEL)),
        pen(C, "crayon", "Giz de cera", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 7.0, pressureMinFactor = 0.75, brush = Brush.CRAYON)),
        pen(C, "crayon-fine", "Giz de cera fino", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 4.0, pressureMinFactor = 0.75, brush = Brush.CRAYON)),
        pen(C, "pastel", "Giz pastel", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 12.0, pressureMinFactor = 0.85, brush = Brush.CRAYON)),

        // Pincéis e efeitos
        pen(B, "brushpen", "Pincel", Tool.TAPER, d(Tool.TAPER).copy(baseWidth = 7.0, pressureMinFactor = 0.15, taperMinFactor = 0.0)),
        pen(B, "brushpen-fine", "Pincel fino", Tool.TAPER, d(Tool.TAPER).copy(baseWidth = 3.5, pressureMinFactor = 0.20, taperMinFactor = 0.0)),
        pen(B, "brush-callig", "Pincel caligráfico", Tool.CALLIGRAPHY, d(Tool.CALLIGRAPHY).copy(baseWidth = 9.0, pressureMinFactor = 0.25, directionStrength = 0.80)),
        pen(B, "watercolor", "Aquarela", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 12.0, pressureMinFactor = 0.40, brush = Brush.WATERCOLOR)),
        pen(B, "watercolor-wide", "Aquarela larga", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 22.0, pressureMinFactor = 0.40, brush = Brush.WATERCOLOR)),
        pen(B, "spray", "Spray", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 10.0, pressureMinFactor = 0.60, brush = Brush.SPRAY)),
        pen(B, "spray-fine", "Spray fino", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 5.0, pressureMinFactor = 0.60, brush = Brush.SPRAY)),
        pen(B, "gouache", "Guache", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 12.0, pressureMinFactor = 0.5, brush = Brush.GOUACHE)),
        pen(B, "oil", "Óleo (pincel largo)", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 20.0, pressureMinFactor = 0.6, brush = Brush.GOUACHE)),
        pen(B, "airbrush", "Aerógrafo suave", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 14.0, pressureMinFactor = 0.3, brush = Brush.AIRBRUSH)),
        pen(B, "airbrush-fine", "Aerógrafo fino", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 6.0, pressureMinFactor = 0.3, brush = Brush.AIRBRUSH)),
        pen(B, "stamp-star", "Carimbo de estrelas", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 8.0, pressureMinFactor = 0.6, brush = Brush.STAMP_STAR)),
        pen(B, "stamp-heart", "Carimbo de corações", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 8.0, pressureMinFactor = 0.6, brush = Brush.STAMP_HEART)),
        pen(B, "stamp-dots", "Pontilhado", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 4.0, pressureMinFactor = 0.6, brush = Brush.STAMP_DOTS)),
        pen(B, "stamp-hatch", "Hachura", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 6.0, pressureMinFactor = 0.6, brush = Brush.STAMP_HATCH)),
        pen(B, "fill", "Pincel de preenchimento", Tool.PEN, d(Tool.PEN).copy(baseWidth = 2.0, pressureEnabled = false, fillArea = true)),
        pen(B, "neon", "Neon", Tool.PEN, d(Tool.PEN).copy(baseWidth = 2.5, neon = true, neonStrength = 0.6)),
        pen(B, "neon-bold", "Neon forte", Tool.PEN, d(Tool.PEN).copy(baseWidth = 4.0, neon = true, neonStrength = 0.9)),
        pen(B, "rainbow", "Arco-íris", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 4.0, pressureMinFactor = 0.50, brush = Brush.RAINBOW)),
        pen(B, "rainbow-wide", "Arco-íris largo", Tool.BRUSH, d(Tool.BRUSH).copy(baseWidth = 10.0, pressureMinFactor = 0.50, brush = Brush.RAINBOW)),
    )

    fun of(family: PenFamily): List<PenPreset> = all.filter { it.family == family }
}

/** Starting colours for each drawer's toolbar palette, before the user changes them. */
object FamilyPalettes {
    fun defaultFor(f: PenFamily, current: List<Rgba>): List<Rgba> {
        val six = when (f) {
            PenFamily.HIGHLIGHTER -> listOf(Rgba(255, 235, 59), Rgba(118, 255, 3), Rgba(255, 64, 129), Rgba(0, 176, 255), Rgba(255, 145, 0), Rgba(206, 147, 216))
            PenFamily.PENCIL -> listOf(Rgba(40, 40, 45), Rgba(110, 110, 118), Rgba(190, 40, 40), Rgba(40, 80, 170), Rgba(40, 120, 70), Rgba(120, 80, 40))
            PenFamily.CHALK -> listOf(Rgba(245, 245, 240), Rgba(250, 220, 90), Rgba(240, 140, 170), Rgba(120, 180, 240), Rgba(140, 210, 150), Rgba(245, 160, 80))
            PenFamily.BRUSH -> listOf(Rgba(17, 24, 39), Rgba(220, 38, 38), Rgba(37, 99, 235), Rgba(22, 163, 74), Rgba(234, 179, 8), Rgba(147, 51, 234))
            else -> return current
        }
        // Keep the palette's full length: only the first six slots change.
        return six + current.drop(six.size)
    }
}
