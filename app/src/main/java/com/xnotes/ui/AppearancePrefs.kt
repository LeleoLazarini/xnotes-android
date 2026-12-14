package com.xnotes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xnotes.R
import com.xnotes.settings.HomeScene
import com.xnotes.settings.Preferences
import com.xnotes.settings.SceneColors
import com.xnotes.settings.SceneElement
import com.xnotes.settings.SceneMotion
import com.xnotes.settings.SceneTexture
import com.xnotes.settings.ToolbarCase
import com.xnotes.ui.theme.LocalPalette
import com.xnotes.ui.theme.toComposeColor
import kotlin.math.roundToInt

/** Preferences → Appearance: the pencil case's material and Home's animated scene. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppearanceSection(prefs: Preferences, update: (Preferences) -> Unit) {
    val palette = LocalPalette.current
    val scene = prefs.homeScene
    fun set(s: HomeScene) = update(prefs.copy(homeScene = s))
    val look = prefs.toolbarLook

    Text(stringResource(R.string.pref_appearance), color = palette.text.toComposeColor(), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))

    Label(stringResource(R.string.pref_case))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (c in ToolbarCase.entries) Chip(stringResource(caseLabel(c)), look.case == c) { update(prefs.copy(toolbarLook = look.copy(case = c))) }
    }

    Label(stringResource(R.string.pref_scene_motion))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (m in SceneMotion.entries) Chip(stringResource(motionLabel(m)), scene.motion == m) { set(scene.copy(motion = m)) }
    }

    Label(stringResource(R.string.pref_scene_element))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (e in SceneElement.entries) Chip(stringResource(elementLabel(e)), scene.element == e) { set(scene.copy(element = e)) }
    }

    Label(stringResource(R.string.pref_scene_colors))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (c in SceneColors.entries) ColorsChip(c, scene.colors == c) { set(scene.copy(colors = c)) }
    }

    Label(stringResource(R.string.pref_scene_texture))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (t in SceneTexture.entries) Chip(stringResource(textureLabel(t)), scene.texture == t) { set(scene.copy(texture = t)) }
    }

    Label(stringResource(R.string.pref_scene_speed, (scene.speed * 100).roundToInt()))
    Slider(
        value = scene.speed.toFloat(),
        onValueChange = { set(scene.copy(speed = (it * 20).roundToInt() / 20.0)) },
        valueRange = 0.25f..2.5f,
        modifier = Modifier.width(280.dp),
    )
    Label(stringResource(R.string.pref_scene_amount, scene.amount))
    Slider(
        value = scene.amount.toFloat(),
        onValueChange = { set(scene.copy(amount = it.roundToInt())) },
        valueRange = HomeScene.MIN_AMOUNT.toFloat()..HomeScene.MAX_AMOUNT.toFloat(),
        modifier = Modifier.width(280.dp),
    )
    Label(stringResource(R.string.pref_scene_intensity, (scene.intensity * 100).roundToInt()))
    Slider(
        value = scene.intensity.toFloat(),
        onValueChange = { set(scene.copy(intensity = (it * 20).roundToInt() / 20.0)) },
        valueRange = 0.2f..1f,
        modifier = Modifier.width(280.dp),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip(stringResource(R.string.pref_scene_reset), false) { set(HomeScene()) }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun Label(text: String) {
    Text(text, color = LocalPalette.current.textDim.toComposeColor(), fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
}

/** A palette choice: its colours as a strip, with the name under it. */
@Composable
private fun ColorsChip(c: SceneColors, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalPalette.current
    val cols = if (c == SceneColors.THEME) {
        val a = palette.accent.toComposeColor()
        listOf(a, a.copy(alpha = 0.7f), a.copy(alpha = 0.45f))
    } else c.argb.map { Color(it) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Box(
            Modifier
                .size(width = 64.dp, height = 26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Brush.horizontalGradient(if (cols.size > 1) cols else cols + cols))
                .border(if (selected) 2.5.dp else 1.dp, if (selected) palette.accent.toComposeColor() else palette.border.toComposeColor(), RoundedCornerShape(13.dp)),
        )
        Text(stringResource(colorsLabel(c)), color = (if (selected) palette.accent else palette.textDim).toComposeColor(), fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

private fun caseLabel(c: ToolbarCase) = when (c) {
    ToolbarCase.CLASSIC -> R.string.case_classic
    ToolbarCase.GLASS -> R.string.case_glass
    ToolbarCase.LEATHER -> R.string.case_leather
    ToolbarCase.WOOD -> R.string.case_wood
    ToolbarCase.DENIM -> R.string.case_denim
    ToolbarCase.METAL -> R.string.case_metal
    ToolbarCase.CANDY -> R.string.case_candy
    ToolbarCase.MIDNIGHT -> R.string.case_midnight
}

private fun motionLabel(m: SceneMotion) = when (m) {
    SceneMotion.NONE -> R.string.motion_none
    SceneMotion.DRIFT -> R.string.motion_drift
    SceneMotion.FALL -> R.string.motion_fall
    SceneMotion.RISE -> R.string.motion_rise
    SceneMotion.ORBIT -> R.string.motion_orbit
    SceneMotion.SWIRL -> R.string.motion_swirl
    SceneMotion.TWINKLE -> R.string.motion_twinkle
    SceneMotion.CONSTELLATION -> R.string.motion_constellation
    SceneMotion.WAVES -> R.string.motion_waves
    SceneMotion.AURORA -> R.string.motion_aurora
    SceneMotion.PULSE -> R.string.motion_pulse
    SceneMotion.WIND -> R.string.motion_wind
}

private fun elementLabel(e: SceneElement) = when (e) {
    SceneElement.BOKEH -> R.string.element_bokeh
    SceneElement.BUBBLES -> R.string.element_bubbles
    SceneElement.STARS -> R.string.element_stars
    SceneElement.SPARKS -> R.string.element_sparks
    SceneElement.HEARTS -> R.string.element_hearts
    SceneElement.LEAVES -> R.string.element_leaves
    SceneElement.PETALS -> R.string.element_petals
    SceneElement.SNOW -> R.string.element_snow
    SceneElement.PENCILS -> R.string.element_pencils
    SceneElement.NOTES -> R.string.element_notes
    SceneElement.INK -> R.string.element_ink
    SceneElement.SHAPES -> R.string.element_shapes
    SceneElement.CONFETTI -> R.string.element_confetti
}

private fun colorsLabel(c: SceneColors) = when (c) {
    SceneColors.THEME -> R.string.colors_theme
    SceneColors.OCEAN -> R.string.colors_ocean
    SceneColors.SUNSET -> R.string.colors_sunset
    SceneColors.FOREST -> R.string.colors_forest
    SceneColors.LAVENDER -> R.string.colors_lavender
    SceneColors.NEON -> R.string.colors_neon
    SceneColors.PASTEL -> R.string.colors_pastel
    SceneColors.COFFEE -> R.string.colors_coffee
    SceneColors.ROSE_GOLD -> R.string.colors_rose_gold
    SceneColors.AUTUMN -> R.string.colors_autumn
    SceneColors.RAINBOW -> R.string.colors_rainbow
    SceneColors.MONO -> R.string.colors_mono
}

private fun textureLabel(t: SceneTexture) = when (t) {
    SceneTexture.PLAIN -> R.string.texture_plain
    SceneTexture.PAPER -> R.string.texture_paper
    SceneTexture.LINEN -> R.string.texture_linen
    SceneTexture.DOTS -> R.string.texture_dots
    SceneTexture.GRID -> R.string.texture_grid
    SceneTexture.LINES -> R.string.texture_lines
    SceneTexture.GRAIN -> R.string.texture_grain
    SceneTexture.BLUEPRINT -> R.string.texture_blueprint
}
