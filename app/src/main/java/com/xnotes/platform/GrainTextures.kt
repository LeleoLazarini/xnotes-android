package com.xnotes.platform

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Shader
import com.xnotes.core.pal.GRAIN_LEVELS
import com.xnotes.core.tools.Brush
import java.nio.ByteBuffer
import java.util.Random

/**
 * The paper grain the textured pens fill through, generated once per brush, coverage level and
 * texture amount.
 *
 * A pencil looks like graphite because the paper is not flat: light pressure only touches the
 * peaks of its tooth, harder pressure reaches further down. So each brush has one tileable
 * height field (fine tooth plus a broader fibre wave plus per-texel noise), and level k shows the
 * top [density] share of it. Coverage is cut by rank, not by raw height, so a level covers exactly
 * the share it says whatever the field's distribution; and because every level cuts the same
 * field, a denser level covers every grain of a lighter one, which is what lets runs of different
 * pressure meet without a seam.
 *
 * Where the grain sits is the caller's: each pass of a stroke shifts it (see
 * [AndroidRenderer.fillGrainRibbon]), so going over an area again reaches the gaps the last pass
 * skipped and the pigment builds up to solid, the way rubbing a real pencil does. A grain fixed to
 * the paper left the same holes under every pass, so an area could never be filled in.
 */
internal object GrainTextures {
    private const val SIZE = 256
    private const val TONE_FLOOR = 0.55f

    /** How finely the pen's texture amount is cached: 0 (smooth) .. [AMOUNT_STEPS] (full grain). */
    private const val AMOUNT_STEPS = 10

    private class Spec(
        val fineCells: Int,
        val midCells: Int,
        val wFine: Float,
        val wMid: Float,
        val wWhite: Float,
        val densityLo: Float,
        val densityHi: Float,
        val softness: Float,
        val maxAlpha: Float,
        /** Page px per texel: how coarse the tooth is on the paper. */
        val texel: Float,
        val seed: Long,
    )

    private fun spec(brush: Brush): Spec = when (brush) {
        // Tuned against an offline render of test strokes: the fine tooth carries the look, the
        // broad wave only breaks up the evenness, and pressure darkens the tone as well as the coverage.
        Brush.CRAYON -> Spec(80, 24, 0.55f, 0.20f, 0.25f, 0.50f, 0.94f, 0.10f, 0.95f, 0.55f, 0xC0FFEE)
        Brush.CHALK -> Spec(64, 16, 0.50f, 0.25f, 0.25f, 0.40f, 0.85f, 0.08f, 0.95f, 0.65f, 0xC4A1C)
        Brush.CHARCOAL -> Spec(48, 12, 0.45f, 0.35f, 0.20f, 0.30f, 0.92f, 0.10f, 0.98f, 0.80f, 0xCA4B0)
        Brush.PASTEL -> Spec(72, 20, 0.50f, 0.20f, 0.30f, 0.50f, 0.93f, 0.12f, 0.95f, 0.60f, 0x9A57E1)
        Brush.LEAD -> Spec(160, 40, 0.40f, 0.10f, 0.50f, 0.45f, 0.97f, 0.25f, 0.90f, 0.30f, 0x1EAD)
        else -> Spec(128, 32, 0.45f, 0.15f, 0.40f, 0.30f, 0.97f, 0.22f, 0.85f, 0.40f, 0x9E9C11)
    }

    private val ranks = HashMap<Brush, FloatArray>()
    private val bitmaps = HashMap<Int, Bitmap>()

    /** The side of one grain tile on the page, in page px, at [size] coarseness. */
    fun tilePx(brush: Brush, size: Double): Float = SIZE * spec(brush).texel * size.toFloat()

    /**
     * A shader for one run: [level] of coverage at texture [amount], the tooth scaled by [size]
     * and shifted by ([dx], [dy]) page px. A new shader each call, so runs drawn from different
     * threads never share a mutable local matrix; the bitmap behind it is cached.
     */
    fun shader(brush: Brush, level: Int, amount: Double, size: Double, dx: Float, dy: Float): BitmapShader {
        val l = level.coerceIn(0, GRAIN_LEVELS - 1)
        val step = (amount.coerceIn(0.0, 1.0) * AMOUNT_STEPS + 0.5).toInt()
        val bmp = synchronized(bitmaps) {
            bitmaps.getOrPut((brush.ordinal * GRAIN_LEVELS + l) * (AMOUNT_STEPS + 1) + step) {
                build(brush, l, step / AMOUNT_STEPS.toFloat())
            }
        }
        val t = spec(brush).texel * size.toFloat()
        return BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply {
            setLocalMatrix(Matrix().apply { setScale(t, t); postTranslate(dx, dy) })
        }
    }

    private fun build(brush: Brush, level: Int, amount: Float): Bitmap {
        val s = spec(brush)
        val rank = synchronized(ranks) { ranks.getOrPut(brush) { rankField(s) } }
        val k = level / (GRAIN_LEVELS - 1).toFloat()
        val density = s.densityLo + (s.densityHi - s.densityLo) * k
        // The amount pulls the cut down toward "cover everything": at 0 the pigment lies smooth
        // and only the pressure tone is left, at 1 it is the brush's full tooth.
        val cut = (1f - density) * amount
        val soft = s.softness * amount
        // A light touch leaves less graphite on the grains it does reach, not only fewer grains.
        val tone = TONE_FLOOR + (1f - TONE_FLOOR) * k
        val bytes = ByteArray(SIZE * SIZE)
        for (i in bytes.indices) {
            val cover = if (soft < 1e-4f) (if (rank[i] >= cut) 1f else 0f) else smoothstep(cut - soft, cut + soft, rank[i])
            val a = cover * s.maxAlpha * tone
            bytes[i] = (a * 255f + 0.5f).toInt().coerceIn(0, 255).toByte()
        }
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ALPHA_8)
        bmp.copyPixelsFromBuffer(ByteBuffer.wrap(bytes))
        bmp.setHasMipMap(true)
        return bmp
    }

    /** The brush's height field, replaced by each texel's rank in it (0 = lowest, 1 = highest). */
    private fun rankField(s: Spec): FloatArray {
        val rnd = Random(s.seed)
        val fine = lattice(s.fineCells, rnd)
        val mid = lattice(s.midCells, rnd)
        val h = FloatArray(SIZE * SIZE)
        for (y in 0 until SIZE) for (x in 0 until SIZE) {
            h[y * SIZE + x] = s.wFine * sample(fine, s.fineCells, x, y) +
                s.wMid * sample(mid, s.midCells, x, y) +
                s.wWhite * rnd.nextFloat()
        }
        val order = (0 until h.size).sortedBy { h[it] }
        val rank = FloatArray(h.size)
        val last = (h.size - 1).toFloat()
        order.forEachIndexed { r, i -> rank[i] = r / last }
        return rank
    }

    private fun lattice(cells: Int, rnd: Random) = FloatArray(cells * cells) { rnd.nextFloat() }

    /** Smooth value noise over a [cells]² lattice that wraps, so the texture tiles seamlessly. */
    private fun sample(grid: FloatArray, cells: Int, x: Int, y: Int): Float {
        val fx = x * cells / SIZE.toFloat()
        val fy = y * cells / SIZE.toFloat()
        val x0 = fx.toInt()
        val y0 = fy.toInt()
        val tx = ease(fx - x0)
        val ty = ease(fy - y0)
        fun g(cx: Int, cy: Int) = grid[(cy % cells) * cells + (cx % cells)]
        val top = g(x0, y0) + (g(x0 + 1, y0) - g(x0, y0)) * tx
        val bottom = g(x0, y0 + 1) + (g(x0 + 1, y0 + 1) - g(x0, y0 + 1)) * tx
        return top + (bottom - top) * ty
    }

    private fun ease(t: Float) = t * t * (3f - 2f * t)

    private fun smoothstep(a: Float, b: Float, x: Float): Float {
        val t = ((x - a) / (b - a)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}
