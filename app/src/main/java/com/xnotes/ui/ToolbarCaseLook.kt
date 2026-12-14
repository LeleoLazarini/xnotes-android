package com.xnotes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.xnotes.settings.ToolbarCase
import com.xnotes.ui.theme.Palette
import com.xnotes.ui.theme.toComposeColor

/**
 * The toolbar drawn as a pencil case in the material Preferences chose: leather with its stitching,
 * denim with a zip, wood grain, brushed metal, frosted glass... Each has a light and a dark make, so
 * the icons (tinted for the theme) always read on it. [ToolbarCase.CLASSIC] keeps the plain panel.
 */
internal fun Modifier.caseSurface(case: ToolbarCase, palette: Palette, shape: Shape, floating: Boolean): Modifier {
    val panel = palette.panel.toComposeColor()
    if (case == ToolbarCase.CLASSIC) {
        return if (!floating) background(panel)
        else shadow(6.dp, shape).clip(shape).background(panel).border(1.dp, palette.border.toComposeColor(), shape)
    }
    val dark = palette.isDark
    val accent = palette.accent.toComposeColor()
    val edge = when (case) {
        ToolbarCase.GLASS -> Brush.linearGradient(listOf(accent.copy(alpha = 0.55f), Color.White.copy(alpha = if (dark) 0.25f else 0.8f), accent.copy(alpha = 0.35f)))
        ToolbarCase.METAL -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.7f), Color(0x55000000)))
        ToolbarCase.CANDY -> Brush.linearGradient(listOf(Color(0xFFF9A8D4), Color(0xFFA5B4FC), Color(0xFF86EFAC)))
        ToolbarCase.MIDNIGHT -> Brush.linearGradient(listOf(accent.copy(alpha = 0.8f), Color(0xFF7C3AED).copy(alpha = 0.6f)))
        else -> Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.12f else 0.45f), Color.Black.copy(alpha = 0.25f)))
    }
    val outer = if (floating) shadow(if (case == ToolbarCase.GLASS) 10.dp else 7.dp, shape, ambientColor = accent, spotColor = Color.Black).clip(shape) else this.clip(RectangleShape)
    return outer
        .drawBehind { drawCase(case, dark, accent, panel, floating) }
        .then(if (floating) Modifier.border(1.2.dp, edge, shape) else Modifier)
}

private val tiles = HashMap<String, ShaderBrush>()

/** A repeating pattern tile, built once per material, theme and screen density. */
private fun DrawScope.tile(key: String, px: Int, draw: (android.graphics.Canvas, Int) -> Unit): ShaderBrush = synchronized(tiles) {
    tiles.getOrPut("$key-$density") {
        val n = (px * density).toInt().coerceAtLeast(4)
        val bmp = android.graphics.Bitmap.createBitmap(n, n, android.graphics.Bitmap.Config.ARGB_8888)
        draw(android.graphics.Canvas(bmp), n)
        ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }
}

private fun paint(argb: Long, stroke: Float = 1f) = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
    color = argb.toInt(); strokeWidth = stroke
}

private fun DrawScope.drawCase(case: ToolbarCase, dark: Boolean, accent: Color, panel: Color, floating: Boolean) {
    val w = size.width
    val h = size.height
    val r = if (floating) minOf(h, w) / 2f else 0f
    val dp = density
    when (case) {
        ToolbarCase.GLASS -> {
            drawRect(panel.copy(alpha = 0.78f))
            drawRect(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.14f), Color.Transparent, accent.copy(alpha = 0.10f))))
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.10f else 0.55f), Color.Transparent), endY = h * 0.55f))
        }
        ToolbarCase.LEATHER -> {
            val base = if (dark) Color(0xFF4A3527) else Color(0xFFE8D2B2)
            drawRect(Brush.verticalGradient(listOf(lerp(base, Color.White, 0.12f), base, lerp(base, Color.Black, 0.12f))))
            drawRect(tile("leather-$dark", 40) { c, n ->
                val rnd = java.util.Random(3)
                repeat(n * n / 60) {
                    val a = if (dark) 0x0CFFFFFF else 0x0D000000
                    c.drawCircle(rnd.nextFloat() * n, rnd.nextFloat() * n, (0.4f + rnd.nextFloat() * 0.7f) * dp, paint(a.toLong() and 0xFFFFFFFFL))
                }
            })
            stitch(if (dark) Color(0xFFD9B48A) else Color(0xFF8B5E34), r, 4.5f * dp)
        }
        ToolbarCase.DENIM -> {
            val base = if (dark) Color(0xFF26344F) else Color(0xFFC7D5EA)
            drawRect(Brush.verticalGradient(listOf(lerp(base, Color.White, 0.1f), base, lerp(base, Color.Black, 0.1f))))
            drawRect(tile("denim-$dark", 6) { c, n ->
                val line = if (dark) 0x22FFFFFFL else 0x1F1E3A8AL
                val p = paint(line, 0.9f * dp)
                c.drawLine(0f, n.toFloat(), n.toFloat(), 0f, p)
                c.drawLine(-n / 2f, n / 2f, n / 2f, -n / 2f, p)
                c.drawLine(n / 2f, n * 1.5f, n * 1.5f, n / 2f, p)
            })
            stitch(Color(0xFFE59A3C), r, 4.5f * dp)
            // The zip along the bottom edge, with its pull at the end.
            val teeth = 3f * dp
            val y = h - 2.2f * dp - teeth
            var x = r + 6f * dp
            val metal = if (dark) Color(0xFF9AA0A8) else Color(0xFF7D828B)
            var up = true
            while (x < w - r - 14f * dp) {
                drawRect(metal, Offset(x, if (up) y else y + teeth / 2f), Size(2.2f * dp, teeth / 2f))
                x += 3.2f * dp; up = !up
            }
            drawRoundRect(metal, Offset(w - r - 12f * dp, y - 2f * dp), Size(8f * dp, 5f * dp), CornerRadius(2f * dp))
        }
        ToolbarCase.WOOD -> {
            val base = if (dark) Color(0xFF4B3524) else Color(0xFFEEDAB8)
            drawRect(Brush.verticalGradient(listOf(lerp(base, Color.White, 0.1f), base, lerp(base, Color.Black, 0.08f))))
            drawRect(tile("wood-$dark", 120) { c, n ->
                val rnd = java.util.Random(11)
                val line = if (dark) 0x18FFFFFFL else 0x1C6B3E1AL
                var y = 0f
                while (y < n) {
                    val path = android.graphics.Path()
                    path.moveTo(0f, y)
                    var x = 0f
                    val amp = (1f + rnd.nextFloat() * 3f) * dp
                    while (x <= n) { path.lineTo(x, y + kotlin.math.sin(x / n * 2 * Math.PI * (1 + rnd.nextInt(2))).toFloat() * amp); x += 4f }
                    c.drawPath(path, paint(line, (0.6f + rnd.nextFloat()) * dp).apply { style = android.graphics.Paint.Style.STROKE })
                    y += (3f + rnd.nextFloat() * 6f) * dp
                }
            })
        }
        ToolbarCase.METAL -> {
            val base = if (dark) Color(0xFF3A3E45) else Color(0xFFE1E4E9)
            drawRect(Brush.verticalGradient(listOf(lerp(base, Color.White, 0.25f), base, lerp(base, Color.Black, 0.15f), lerp(base, Color.White, 0.1f))))
            drawRect(tile("metal-$dark", 64) { c, n ->
                val rnd = java.util.Random(5)
                var y = 0f
                while (y < n) {
                    val a = if (dark) (0x08 + rnd.nextInt(0x10)) else (0x06 + rnd.nextInt(0x10))
                    val col = (a.toLong() shl 24) or (if (dark) 0xFFFFFFL else 0x000000L)
                    c.drawLine(0f, y, n.toFloat(), y, paint(col, 0.7f * dp)); y += 1.3f * dp
                }
            })
            // Rivets near each end.
            val rivet = if (dark) Color(0xFF8A9099) else Color(0xFFA9AFB8)
            for (cx in listOf(r.coerceAtLeast(10f * dp), w - r.coerceAtLeast(10f * dp))) {
                drawCircle(rivet, 2.6f * dp, Offset(cx, h / 2f))
                drawCircle(Color.White.copy(alpha = 0.6f), 1f * dp, Offset(cx - 0.8f * dp, h / 2f - 0.8f * dp))
            }
        }
        ToolbarCase.CANDY -> {
            val a = if (dark) 0.32f else 0.55f
            drawRect(panel)
            drawRect(Brush.horizontalGradient(listOf(Color(0xFFF9A8D4).copy(alpha = a), Color(0xFFFDE68A).copy(alpha = a), Color(0xFF86EFAC).copy(alpha = a), Color(0xFF93C5FD).copy(alpha = a), Color(0xFFC4B5FD).copy(alpha = a))))
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.08f else 0.5f), Color.Transparent), endY = h * 0.5f))
            drawRect(tile("candy-$dark", 14) { c, n -> c.drawCircle(n / 2f, n / 2f, 1.3f * dp, paint(if (dark) 0x30FFFFFFL else 0x60FFFFFFL)) })
        }
        ToolbarCase.MIDNIGHT -> {
            val top = if (dark) Color(0xFF151B3B) else Color(0xFFE6E8FB)
            val bottom = if (dark) Color(0xFF241A45) else Color(0xFFF1E8FB)
            drawRect(Brush.verticalGradient(listOf(top, bottom)))
            drawRect(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.16f), Color.Transparent, Color(0xFF7C3AED).copy(alpha = 0.14f))))
            drawRect(tile("night-$dark", 90) { c, n ->
                val rnd = java.util.Random(17)
                repeat(22) {
                    val col = if (dark) ((0x50 + rnd.nextInt(0x80)).toLong() shl 24) or 0xFFFFFFL else ((0x30 + rnd.nextInt(0x40)).toLong() shl 24) or 0x4338CAL
                    c.drawCircle(rnd.nextFloat() * n, rnd.nextFloat() * n, (0.5f + rnd.nextFloat() * 1.1f) * dp, paint(col))
                }
            })
        }
        ToolbarCase.CLASSIC -> drawRect(panel)
    }
}

/** A row of stitches just inside the edge. */
private fun DrawScope.stitch(color: Color, r: Float, inset: Float) {
    val stroke = Stroke(1.3f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * density, 3.5f * density)))
    val rr = (r - inset).coerceAtLeast(0f)
    drawRoundRect(color.copy(alpha = 0.85f), Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), CornerRadius(rr), style = stroke)
}
