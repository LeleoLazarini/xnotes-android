package com.xnotes.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import com.xnotes.settings.HomeScene
import com.xnotes.settings.SceneColors
import com.xnotes.settings.SceneElement
import com.xnotes.settings.SceneMotion
import com.xnotes.settings.SceneTexture
import com.xnotes.ui.theme.LocalPalette
import com.xnotes.ui.theme.toComposeColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The animated backdrop of Home and its menus ([HomeScene]). Every element's place is worked out
 * from the clock alone, so a frame costs no allocation and nothing recomposes: the clock is read
 * only while drawing, and the canvas redraws on every display frame (120 Hz where the screen is).
 */
@Composable
fun SceneBackdrop(scene: HomeScene, modifier: Modifier = Modifier, paused: Boolean = false) {
    val palette = LocalPalette.current
    val density = LocalDensity.current.density
    val dark = palette.bg.let { 0.2126 * it.r + 0.7152 * it.g + 0.0722 * it.b } < 128
    val colors = remember(scene.colors, palette.accent) { sceneColors(scene.colors, palette.accent.toComposeColor()) }
    val tints = remember(colors) { colors.map { ColorFilter.tint(it) } }
    val particles = remember(scene.amount) { List(scene.amount) { Particle(it) } }
    val texture = remember(scene.texture, dark, density) { textureBrush(scene.texture, dark, density) }
    val soft = remember { softDisc() }
    val paths = remember(scene.element) { ElementPaths(scene.element) }
    val wave = remember { Path() }
    val clock = remember { mutableFloatStateOf(0f) }
    // Home stays composed under an open note; its clock stops there so the pen keeps every frame.
    if (scene.motion != SceneMotion.NONE && !paused) {
        LaunchedEffect(scene.motion) {
            val resumeAt = clock.floatValue
            var start = -1L
            while (true) withFrameNanos { now ->
                if (start < 0) start = now
                clock.floatValue = resumeAt + (now - start) / 1_000_000_000f
            }
        }
    }
    // The still part (wash and texture) is recorded once; only the layer above it redraws per frame,
    // and being its own layer, it never makes the notes drawn over it re-record.
    Canvas(modifier.fillMaxSize()) {
        val k = scene.intensity.toFloat()
        // A faint wash of the first colour from the top, so the scene has a mood even when still.
        drawRect(Brush.verticalGradient(listOf(colors[0].copy(alpha = 0.10f * k), Color.Transparent), endY = size.height * 0.75f))
        texture?.let { drawRect(it, alpha = if (dark) 0.9f else 1f) }
    }
    Canvas(modifier.fillMaxSize().graphicsLayer()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val k = scene.intensity.toFloat()
        val t = clock.floatValue * scene.speed.toFloat()
        when (scene.motion) {
            SceneMotion.AURORA -> aurora(colors, t, k, dark)
            SceneMotion.WAVES -> waves(wave, colors, t, k)
            else -> Unit
        }
        val unit = 9f * density
        val link = min(w, h) * 0.17f
        if (scene.motion == SceneMotion.CONSTELLATION) {
            // Lines between near neighbours, fading with distance.
            val n = min(particles.size, 90)
            for (i in 0 until n) {
                val a = particles[i].place(scene.motion, t, w, h, unit)
                for (j in i + 1 until n) {
                    val b = particles[j].place(scene.motion, t, w, h, unit)
                    val dx = a.x - b.x
                    val dy = a.y - b.y
                    val d = sqrt(dx * dx + dy * dy)
                    if (d < link) drawLine(colors[particles[i].color % colors.size], a, b, strokeWidth = 1.2f * density, alpha = (1f - d / link) * 0.45f * k)
                }
            }
        }
        for (p in particles) {
            val at = p.place(scene.motion, t, w, h, unit)
            var s = p.size
            var alpha = (if (dark) 0.62f else 0.5f) * k
            when (scene.motion) {
                SceneMotion.TWINKLE, SceneMotion.AURORA -> {
                    val g = 0.5f + 0.5f * sin(t * 2.1f * p.pace + p.phase * 6f)
                    alpha *= 0.15f + 0.85f * g * g
                }
                SceneMotion.PULSE -> s *= 0.65f + 0.5f * (0.5f + 0.5f * sin(t * 1.6f * p.pace + p.phase * 6f))
                SceneMotion.SWIRL -> alpha *= p.swirlFade(t)
                else -> Unit
            }
            val angle = p.rot + t * p.spin * (if (scene.motion == SceneMotion.WIND) 3f else 1f)
            val color = colors[p.color % colors.size]
            drawElement(scene.element, paths, p, at, s * unit, angle, color, tints[p.color % tints.size], soft, alpha, t, density)
        }
    }
}

/** One floating thing, fixed by its index: where it starts, how big, how fast, which colour. */
private class Particle(private val i: Int) {
    private fun r(salt: Int): Float {
        var x = (i * 0x9E3779B1.toInt() + salt * 0x85EBCA6B.toInt()).toLong() and 0xFFFFFFFFL
        x = x xor (x ushr 15); x = (x * 0x2C1B3C6DL) and 0xFFFFFFFFL
        x = x xor (x ushr 12); x = (x * 0x297A2D39L) and 0xFFFFFFFFL
        x = x xor (x ushr 15)
        return (x and 0xFFFFFF).toFloat() / 0x1000000.toFloat()
    }

    val x0 = r(1)
    val y0 = r(2)
    val size = 0.55f + r(3) * 1.1f
    val phase = r(4) * 2f * PI.toFloat()
    val pace = 0.6f + r(5) * 0.8f
    val rot = r(6) * 360f
    val spin = (r(7) - 0.5f) * 50f
    val color = (r(8) * 64).toInt()
    val variant = (r(9) * 4).toInt()

    fun swirlFade(t: Float): Float {
        val f = frac(y0 + t * 0.035f * pace)
        return (1f - f).coerceIn(0f, 1f) * (f * 6f).coerceAtMost(1f)
    }

    fun place(m: SceneMotion, t: Float, w: Float, h: Float, unit: Float): Offset {
        val margin = unit * 6f
        return when (m) {
            SceneMotion.NONE -> Offset(x0 * w, y0 * h)
            SceneMotion.FALL -> Offset(
                x0 * w + sin(t * 0.8f * pace + phase) * unit * 2.5f,
                wrap(y0 * (h + 2 * margin) + t * h * 0.055f * pace, h + 2 * margin) - margin,
            )
            SceneMotion.RISE -> Offset(
                x0 * w + sin(t * 0.7f * pace + phase) * unit * 2.5f,
                h + margin - wrap(y0 * (h + 2 * margin) + t * h * 0.05f * pace, h + 2 * margin),
            )
            SceneMotion.WIND -> Offset(
                wrap(x0 * (w + 2 * margin) + t * w * 0.07f * pace, w + 2 * margin) - margin,
                y0 * h + sin(t * 1.3f * pace + phase) * h * 0.035f,
            )
            SceneMotion.ORBIT -> {
                val r = (0.1f + x0 * 0.9f) * min(w, h) * 0.55f
                val a = phase + t * 0.16f * pace * (1.3f - x0 * 0.6f)
                Offset(w / 2 + cos(a) * r * (w / max(1f, min(w, h))) * 0.85f, h / 2 + sin(a) * r)
            }
            SceneMotion.SWIRL -> {
                val big = sqrt(w * w + h * h) * 0.55f
                val f = frac(y0 + t * 0.035f * pace)
                val r = big * (1f - f)
                val a = phase + t * 0.35f * pace + f * 5f
                Offset(w / 2 + cos(a) * r, h / 2 + sin(a) * r)
            }
            SceneMotion.TWINKLE, SceneMotion.PULSE -> Offset(
                x0 * w + sin(t * 0.12f * pace + phase) * unit,
                y0 * h + cos(t * 0.1f * pace + phase) * unit,
            )
            SceneMotion.CONSTELLATION -> Offset(
                x0 * w + sin(t * 0.18f * pace + phase) * w * 0.06f,
                y0 * h + cos(t * 0.15f * pace + phase * 1.7f) * h * 0.06f,
            )
            else -> Offset( // DRIFT, WAVES, AURORA
                x0 * w + sin(t * 0.22f * pace + phase) * w * 0.045f + cos(t * 0.09f * pace + phase * 2f) * w * 0.03f,
                y0 * h + cos(t * 0.19f * pace + phase) * h * 0.05f,
            )
        }
    }
}

private fun frac(x: Float) = x - floor(x)
private fun wrap(x: Float, m: Float) = x - floor(x / m) * m

/** The palette's colours, or a family built around the app's accent. */
private fun sceneColors(c: SceneColors, accent: Color): List<Color> {
    if (c != SceneColors.THEME) return c.argb.map { Color(it) }
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(android.graphics.Color.argb(255, (accent.red * 255).toInt(), (accent.green * 255).toInt(), (accent.blue * 255).toInt()), hsv)
    fun at(dh: Float, ds: Float, dv: Float) = Color(android.graphics.Color.HSVToColor(floatArrayOf((hsv[0] + dh + 360f) % 360f, (hsv[1] * ds).coerceIn(0f, 1f), (hsv[2] * dv).coerceIn(0f, 1f))))
    return listOf(at(0f, 1f, 1f), at(28f, 0.9f, 1.05f), at(-28f, 0.9f, 1f), at(0f, 0.55f, 1.15f), at(55f, 0.8f, 1f))
}

/** A white disc with soft edges, tinted per colour: bokeh, glows and bubbles' sheen. */
private fun softDisc(): ImageBitmap {
    val n = 96
    val bmp = android.graphics.Bitmap.createBitmap(n, n, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    p.shader = android.graphics.RadialGradient(
        n / 2f, n / 2f, n / 2f,
        intArrayOf(0xFFFFFFFF.toInt(), 0xCCFFFFFF.toInt(), 0x33FFFFFF, 0x00FFFFFF),
        floatArrayOf(0f, 0.45f, 0.8f, 1f), android.graphics.Shader.TileMode.CLAMP,
    )
    c.drawCircle(n / 2f, n / 2f, n / 2f, p)
    return bmp.asImageBitmap()
}

/** The surface pattern as a repeating tile, or null for a plain one. */
private fun textureBrush(texture: SceneTexture, dark: Boolean, density: Float): Brush? {
    if (texture == SceneTexture.PLAIN) return null
    val n = (when (texture) {
        SceneTexture.GRID, SceneTexture.BLUEPRINT -> 32f
        SceneTexture.LINES -> 34f
        SceneTexture.DOTS -> 22f
        else -> 96f
    } * density).toInt().coerceAtLeast(8)
    val bmp = android.graphics.Bitmap.createBitmap(n, n, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val ink = if (dark) 0xFFFFFF else 0x1E2230
    fun paint(alpha: Int) = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = (alpha shl 24) or ink }
    val rnd = java.util.Random(7L + texture.ordinal)
    when (texture) {
        SceneTexture.PAPER -> {
            repeat(n * n / 18) { c.drawPoint(rnd.nextFloat() * n, rnd.nextFloat() * n, paint(6 + rnd.nextInt(14))) }
            repeat(n / 3) {
                val x = rnd.nextFloat() * n; val y = rnd.nextFloat() * n
                val a = rnd.nextFloat() * PI.toFloat(); val l = (3 + rnd.nextFloat() * 9) * density
                c.drawLine(x, y, x + cos(a) * l, y + sin(a) * l, paint(10).apply { strokeWidth = 0.6f * density })
            }
        }
        SceneTexture.GRAIN -> repeat(n * n / 5) { c.drawPoint(rnd.nextFloat() * n, rnd.nextFloat() * n, paint(5 + rnd.nextInt(18))) }
        SceneTexture.LINEN -> {
            var y = 0f
            while (y < n) { c.drawLine(0f, y, n.toFloat(), y, paint(8 + rnd.nextInt(10)).apply { strokeWidth = 0.8f * density }); y += 2.6f * density }
            var x = 0f
            while (x < n) { c.drawLine(x, 0f, x, n.toFloat(), paint(5 + rnd.nextInt(8)).apply { strokeWidth = 0.8f * density }); x += 3.1f * density }
        }
        SceneTexture.DOTS -> c.drawCircle(n / 2f, n / 2f, 1.3f * density, paint(46))
        SceneTexture.GRID -> {
            val p = paint(22).apply { strokeWidth = 1f * density }
            c.drawLine(0f, 0.5f, n.toFloat(), 0.5f, p); c.drawLine(0.5f, 0f, 0.5f, n.toFloat(), p)
        }
        SceneTexture.LINES -> c.drawLine(0f, n - 1f, n.toFloat(), n - 1f, paint(30).apply { strokeWidth = 1f * density })
        SceneTexture.BLUEPRINT -> {
            c.drawColor(if (dark) 0x2A3B82F6 else 0x1A2563EB)
            val p = android.graphics.Paint().apply { color = if (dark) 0x3093C5FD else 0x302563EB; strokeWidth = 1f * density }
            c.drawLine(0f, 0.5f, n.toFloat(), 0.5f, p); c.drawLine(0.5f, 0f, 0.5f, n.toFloat(), p)
            val q = android.graphics.Paint().apply { color = if (dark) 0x1893C5FD else 0x142563EB; strokeWidth = 0.6f * density }
            c.drawLine(0f, n / 2f, n.toFloat(), n / 2f, q); c.drawLine(n / 2f, 0f, n / 2f, n.toFloat(), q)
        }
        SceneTexture.PLAIN -> Unit
    }
    return ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
}

/** Large soft lights drifting across the top: the northern lights. */
private fun DrawScope.aurora(colors: List<Color>, t: Float, k: Float, dark: Boolean) {
    val w = size.width
    val h = size.height
    val a = (if (dark) 0.42f else 0.3f) * k
    for (i in 0 until 4) {
        val c = colors[i % colors.size]
        val cx = w * (0.2f + 0.6f * (0.5f + 0.5f * sin(t * 0.07f * (1 + i * 0.3f) + i * 1.7f)))
        val cy = h * (0.18f + 0.3f * (0.5f + 0.5f * cos(t * 0.05f * (1 + i * 0.25f) + i)))
        val r = max(w, h) * (0.35f + 0.1f * sin(t * 0.11f + i))
        drawCircle(Brush.radialGradient(listOf(c.copy(alpha = a), c.copy(alpha = 0f)), Offset(cx, cy), r), r, Offset(cx, cy))
    }
}

/** Layered sea waves rolling along the bottom of the screen. */
private fun DrawScope.waves(path: Path, colors: List<Color>, t: Float, k: Float) {
    val w = size.width
    val h = size.height
    for (layer in 0 until 4) {
        path.reset()
        val base = h * (0.62f + layer * 0.09f)
        val amp = h * (0.035f - layer * 0.005f)
        val len = w * (0.55f + layer * 0.18f)
        val speed = 0.5f + layer * 0.22f
        path.moveTo(0f, h)
        var x = 0f
        val step = w / 48f
        while (x <= w + step) {
            val y = base + sin((x / len) * 2f * PI.toFloat() + t * speed + layer * 1.3f) * amp + sin((x / len) * 4.6f + t * speed * 1.7f) * amp * 0.35f
            path.lineTo(x, y)
            x += step
        }
        path.lineTo(w, h)
        path.close()
        drawPath(path, colors[layer % colors.size], alpha = (0.12f + layer * 0.05f) * k)
    }
}

/** The shapes of each element, built once in a -1..1 box. */
private class ElementPaths(element: SceneElement) {
    val main = ArrayList<Path>()
    val detail = ArrayList<Path?>()

    init {
        when (element) {
            SceneElement.STARS -> add(star(5, 0.42f))
            SceneElement.SPARKS -> add(Path().apply { moveTo(0f, -1f); quadraticTo(0.12f, -0.12f, 1f, 0f); quadraticTo(0.12f, 0.12f, 0f, 1f); quadraticTo(-0.12f, 0.12f, -1f, 0f); quadraticTo(-0.12f, -0.12f, 0f, -1f); close() })
            SceneElement.HEARTS -> add(Path().apply { moveTo(0f, 0.9f); cubicTo(-1.25f, 0f, -0.7f, -1.05f, 0f, -0.35f); cubicTo(0.7f, -1.05f, 1.25f, 0f, 0f, 0.9f); close() })
            SceneElement.LEAVES -> {
                add(Path().apply { moveTo(0f, -1f); quadraticTo(0.95f, -0.1f, 0f, 0.85f); quadraticTo(-0.95f, -0.1f, 0f, -1f); close() }, Path().apply { addRectShape(-0.035f, -0.85f, 0.035f, 1f) })
                add(Path().apply { moveTo(0f, -1f); cubicTo(0.7f, -0.7f, 0.75f, 0.4f, 0f, 0.9f); cubicTo(-0.75f, 0.4f, -0.7f, -0.7f, 0f, -1f); close() }, Path().apply { addRectShape(-0.035f, -0.8f, 0.035f, 1f) })
            }
            SceneElement.PETALS -> add(Path().apply { moveTo(0f, -1f); cubicTo(0.85f, -0.55f, 0.55f, 0.8f, 0f, 1f); cubicTo(-0.55f, 0.8f, -0.85f, -0.55f, 0f, -1f); close() })
            SceneElement.SNOW -> add(snowflake())
            SceneElement.PENCILS -> add(
                Path().apply { addRectShape(-0.2f, -1f, 0.2f, 0.42f) },
                Path().apply { moveTo(-0.2f, 0.42f); lineTo(0.2f, 0.42f); lineTo(0f, 1f); close() },
            )
            SceneElement.NOTES -> add(
                Path().apply { moveTo(-0.9f, -0.9f); lineTo(0.9f, -0.9f); lineTo(0.9f, 0.45f); lineTo(0.45f, 0.9f); lineTo(-0.9f, 0.9f); close() },
                Path().apply { addRectShape(-0.65f, -0.45f, 0.6f, -0.35f); addRectShape(-0.65f, -0.1f, 0.6f, 0f); addRectShape(-0.65f, 0.25f, 0.2f, 0.35f) },
            )
            SceneElement.INK -> for (v in 0 until 3) add(blob(v))
            SceneElement.SHAPES -> {
                add(Path().apply { moveTo(0f, -1f); lineTo(0.95f, 0.75f); lineTo(-0.95f, 0.75f); close() })
                add(Path().apply { addRectShape(-0.8f, -0.8f, 0.8f, 0.8f) })
                add(Path().apply { addRectShape(-0.25f, -1f, 0.25f, 1f); addRectShape(-1f, -0.25f, 1f, 0.25f) })
                add(Path().apply { moveTo(0f, -1f); lineTo(1f, 0f); lineTo(0f, 1f); lineTo(-1f, 0f); close() })
            }
            SceneElement.CONFETTI -> add(Path().apply { addRectShape(-1f, -0.42f, 1f, 0.42f) })
            SceneElement.BOKEH, SceneElement.BUBBLES -> Unit
        }
    }

    private fun add(p: Path, d: Path? = null) { main += p; detail += d }

    private fun Path.addRectShape(x0: Float, y0: Float, x1: Float, y1: Float) {
        moveTo(x0, y0); lineTo(x1, y0); lineTo(x1, y1); lineTo(x0, y1); close()
    }

    private fun star(points: Int, inner: Float) = Path().apply {
        for (i in 0 until points * 2) {
            val a = -PI / 2 + i * PI / points
            val r = if (i % 2 == 0) 1f else inner
            val x = (r * cos(a)).toFloat(); val y = (r * sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    private fun snowflake() = Path().apply {
        for (k in 0 until 3) {
            val a = k * PI / 3
            val cs = cos(a).toFloat(); val sn = sin(a).toFloat()
            fun pt(x: Float, y: Float) = Offset(x * cs - y * sn, x * sn + y * cs)
            val c = listOf(pt(-1f, -0.08f), pt(1f, -0.08f), pt(1f, 0.08f), pt(-1f, 0.08f))
            moveTo(c[0].x, c[0].y); for (q in c.drop(1)) lineTo(q.x, q.y); close()
        }
    }

    private fun blob(v: Int) = Path().apply {
        val n = 28
        for (i in 0..n) {
            val a = i * 2 * PI / n
            val r = 0.78f + 0.13f * sin(a * 3 + v).toFloat() + 0.08f * sin(a * 5 + v * 2.3).toFloat()
            val x = (r * cos(a)).toFloat(); val y = (r * sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

private val wood = Color(0xFFE2BF8E)

private fun DrawScope.drawElement(
    element: SceneElement,
    paths: ElementPaths,
    p: Particle,
    at: Offset,
    px: Float,
    angle: Float,
    color: Color,
    tint: ColorFilter,
    soft: ImageBitmap,
    alpha: Float,
    t: Float,
    density: Float,
) {
    when (element) {
        SceneElement.BOKEH -> {
            val r = px * 2.6f
            drawImage(soft, dstOffset = androidx.compose.ui.unit.IntOffset((at.x - r).toInt(), (at.y - r).toInt()), dstSize = IntSize((2 * r).toInt(), (2 * r).toInt()), alpha = alpha * 0.85f, colorFilter = tint)
        }
        SceneElement.BUBBLES -> {
            val r = px * 1.4f
            drawCircle(color, r, at, alpha = alpha * 0.18f)
            drawCircle(color, r, at, alpha = alpha * 0.9f, style = Stroke(1.4f * density))
            drawCircle(Color.White, r * 0.22f, Offset(at.x - r * 0.38f, at.y - r * 0.38f), alpha = alpha * 0.8f)
        }
        else -> {
            if (paths.main.isEmpty()) return
            val v = p.variant % paths.main.size
            val flip = if (element == SceneElement.CONFETTI) cos(t * 3f * p.pace + p.phase) else 1f
            val sz = if (element == SceneElement.NOTES || element == SceneElement.PENCILS) px * 1.35f else px
            if (element == SceneElement.SPARKS || element == SceneElement.STARS) {
                val r = sz * 2.2f
                drawImage(soft, dstOffset = androidx.compose.ui.unit.IntOffset((at.x - r).toInt(), (at.y - r).toInt()), dstSize = IntSize((2 * r).toInt(), (2 * r).toInt()), alpha = alpha * 0.35f, colorFilter = tint)
            }
            withTransform({
                translate(at.x, at.y)
                rotate(angle, Offset.Zero)
                scale(sz * flip, sz, Offset.Zero)
            }) {
                drawPath(paths.main[v], color, alpha = alpha)
                paths.detail[v]?.let { d ->
                    val dc = when (element) {
                        SceneElement.PENCILS -> wood
                        SceneElement.LEAVES -> Color.Black.copy(alpha = 0.25f)
                        else -> Color.Black.copy(alpha = 0.18f)
                    }
                    drawPath(d, dc, alpha = alpha)
                }
            }
        }
    }
}
