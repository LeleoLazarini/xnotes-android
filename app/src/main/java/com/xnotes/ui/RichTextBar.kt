package com.xnotes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatLineSpacing
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xnotes.R
import com.xnotes.canvas.BoxLook
import com.xnotes.core.model.Rgba
import com.xnotes.core.text.ParaAlign
import com.xnotes.ui.theme.LocalPalette
import com.xnotes.ui.theme.toComposeColor

/** Text sizes the size menu offers, in points. */
private val TEXT_SIZES = listOf(10.0, 12.0, 14.0, 16.0, 18.0, 20.0, 24.0, 28.0, 32.0, 40.0, 48.0, 64.0)

/** Box backgrounds: soft paper tints that keep dark text readable. */
private val BOX_FILLS = listOf(
    Rgba(255, 249, 196), Rgba(255, 224, 178), Rgba(248, 215, 218), Rgba(225, 245, 254),
    Rgba(220, 237, 200), Rgba(237, 231, 246), Rgba(238, 238, 238), Rgba(255, 255, 255),
)

/** Highlighter colours for characters. */
private val HIGHLIGHTS = listOf(
    Rgba(255, 235, 59), Rgba(118, 255, 3), Rgba(255, 128, 171), Rgba(128, 216, 255), Rgba(255, 171, 64), Rgba(206, 147, 216),
)

/**
 * The formatting half of the text bar for a note's text box: character styles (bold, italic,
 * underline, strike, colour, highlight, size) on the selection while typing, or on the whole box
 * when it is merely selected; and the box's own layout (alignment, lists, line spacing,
 * background and outline).
 */
@Composable
internal fun RichTextControls(editor: Editor, box: BoxLook, editing: Boolean) {
    val style = editor.textCharStyle()
    BarDivider()
    FormatIcon(Icons.Filled.FormatBold, stringResource(R.string.bold), style.bold) { editor.textToggle({ it.bold }) { s, v -> s.copy(bold = v) } }
    FormatIcon(Icons.Filled.FormatItalic, stringResource(R.string.italic), style.italic) { editor.textToggle({ it.italic }) { s, v -> s.copy(italic = v) } }
    FormatIcon(Icons.Filled.FormatUnderlined, stringResource(R.string.underline), style.underline) { editor.textToggle({ it.underline }) { s, v -> s.copy(underline = v) } }
    FormatIcon(Icons.Filled.FormatStrikethrough, stringResource(R.string.strikethrough), style.strike) { editor.textToggle({ it.strike }) { s, v -> s.copy(strike = v) } }
    BarDivider()
    TextColourButton(editor, style.color ?: box.rgba)
    HighlightMenu(editor, style.highlight)
    CharSizeMenu(editor, style.sizePt)
    BarDivider()
    AlignMenu(editor, box.align)
    if (editing) {
        val list = editor.richSession?.lineList() ?: LineList.NONE
        FormatIcon(Icons.AutoMirrored.Filled.FormatListBulleted, stringResource(R.string.bullet_list), list == LineList.BULLET) { editor.setTextList(LineList.BULLET) }
        FormatIcon(Icons.Filled.FormatListNumbered, stringResource(R.string.ordered_list), list == LineList.NUMBER) { editor.setTextList(LineList.NUMBER) }
        FormatIcon(Icons.Outlined.CheckBox, stringResource(R.string.checkbox_item), list == LineList.TODO || list == LineList.DONE) { editor.setTextList(LineList.TODO) }
    }
    SpacingMenu(editor, box.lineSpacing)
    BoxFrameMenu(editor, box)
}

@Composable
private fun FormatIcon(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Tooltip(label) {
        IconButton(onClick = onClick, modifier = Modifier.size(42.dp)) {
            Icon(
                icon,
                contentDescription = label,
                tint = (if (active) palette.accent else palette.textDim).toComposeColor(),
                modifier = Modifier
                    .size(22.dp)
                    .then(if (active) Modifier.background(palette.selectionBackground.toComposeColor(), RoundedCornerShape(4.dp)) else Modifier),
            )
        }
    }
}

@Composable
private fun BarDivider() {
    Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 10.dp).background(LocalPalette.current.border.toComposeColor()))
}

/** "A" over a bar in the text colour: swatches of the toolbar's colours, and the full picker. */
@Composable
private fun TextColourButton(editor: Editor, shown: Rgba) {
    val palette = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf(false) }
    Box {
        Tooltip(stringResource(R.string.text_colour)) {
            Box(Modifier.size(42.dp).clip(CircleShape).clickable { open = true }, contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("A", color = palette.text.toComposeColor(), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Box(Modifier.width(16.dp).height(3.dp).clip(RoundedCornerShape(1.5.dp)).background(shown.toComposeColor()))
                }
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SwatchGrid(editor.toolbarColors.take(editor.toolbarColorCount) + listOf(Rgba(28, 28, 28), Rgba(255, 255, 255)), shown) {
                editor.setTextColour(it)
                open = false
            }
            DropdownMenuItem(text = { Text(stringResource(R.string.more_colours)) }, onClick = { open = false; picker = true })
        }
        if (picker) {
            ColorPickerPopup(initial = shown, recents = editor.recentColors, onDismiss = { picker = false }, onPick = { editor.setTextColour(it); picker = false })
        }
    }
}

/** Marker behind the characters: a few highlighter colours, or none. */
@Composable
private fun HighlightMenu(editor: Editor, current: Rgba?) {
    val palette = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    Box {
        Tooltip(stringResource(R.string.markup_highlight)) {
            Box(Modifier.size(42.dp).clip(CircleShape).clickable { open = true }, contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(24.dp).clip(MaterialTheme.shapes.small)
                        .background((current ?: palette.panel).toComposeColor())
                        .border(1.dp, palette.border.toComposeColor(), MaterialTheme.shapes.small),
                    contentAlignment = Alignment.Center,
                ) { Text("ab", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.text.toComposeColor()) }
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SwatchGrid(HIGHLIGHTS, current) { c -> editor.textRestyle { it.copy(highlight = c) }; open = false }
            DropdownMenuItem(text = { Text(stringResource(R.string.remove_highlight)) }, onClick = { editor.textRestyle { it.copy(highlight = null) }; open = false })
        }
    }
}

/** A size for the selected characters (the box's base size is the − / + stepper). */
@Composable
private fun CharSizeMenu(editor: Editor, current: Double?) {
    val palette = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    Box {
        Tooltip(stringResource(R.string.text_size_selection)) {
            Box(Modifier.height(42.dp).clip(RoundedCornerShape(8.dp)).clickable { open = true }.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                Text(
                    (current?.let { "${it.toInt()}" } ?: "Aa") + " ▾",
                    color = palette.text.toComposeColor(),
                    fontSize = 13.sp,
                )
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.size_of_box)) }, onClick = { editor.textRestyle { it.copy(sizePt = null) }; open = false })
            TEXT_SIZES.forEach { pt ->
                DropdownMenuItem(
                    text = { Text("${pt.toInt()} pt", fontWeight = if (pt == current) FontWeight.Bold else null) },
                    onClick = { editor.textRestyle { it.copy(sizePt = pt) }; open = false },
                )
            }
        }
    }
}

@Composable
private fun AlignMenu(editor: Editor, current: ParaAlign) {
    var open by remember { mutableStateOf(false) }
    Box {
        FormatIcon(alignIconOf(current), stringResource(R.string.alignment), current != ParaAlign.LEFT) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            listOf(
                ParaAlign.LEFT to R.string.align_left,
                ParaAlign.CENTER to R.string.align_center,
                ParaAlign.RIGHT to R.string.align_right,
                ParaAlign.JUSTIFY to R.string.align_justify,
            ).forEach { (a, label) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label), fontWeight = if (a == current) FontWeight.Bold else null) },
                    leadingIcon = { Icon(alignIconOf(a), contentDescription = null, modifier = Modifier.size(20.dp)) },
                    onClick = { editor.setTextAlign(a); open = false },
                )
            }
        }
    }
}

private fun alignIconOf(a: ParaAlign): ImageVector = when (a) {
    ParaAlign.CENTER -> Icons.Filled.FormatAlignCenter
    ParaAlign.RIGHT -> Icons.AutoMirrored.Filled.FormatAlignRight
    ParaAlign.JUSTIFY -> Icons.Filled.FormatAlignJustify
    ParaAlign.LEFT -> Icons.AutoMirrored.Filled.FormatAlignLeft
}

@Composable
private fun SpacingMenu(editor: Editor, current: Double) {
    var open by remember { mutableStateOf(false) }
    Box {
        FormatIcon(Icons.Filled.FormatLineSpacing, stringResource(R.string.line_spacing), current != 1.0) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            listOf(1.0, 1.15, 1.5, 2.0).forEach { s ->
                DropdownMenuItem(
                    text = { Text(if (s == 1.0) "1,0" else s.toString().replace('.', ','), fontWeight = if (s == current) FontWeight.Bold else null) },
                    onClick = { editor.setTextLineSpacing(s); open = false },
                )
            }
        }
    }
}

/** The box's background and outline. */
@Composable
private fun BoxFrameMenu(editor: Editor, box: BoxLook) {
    val palette = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    Box {
        Tooltip(stringResource(R.string.text_box_frame)) {
            Box(Modifier.size(42.dp).clip(CircleShape).clickable { open = true }, contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(22.dp, 18.dp).clip(RoundedCornerShape(3.dp))
                        .background((box.fill ?: palette.panel).toComposeColor())
                        .border(1.5.dp, (box.border ?: palette.textDim).toComposeColor(), RoundedCornerShape(3.dp)),
                )
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Text(stringResource(R.string.text_box_background), color = palette.textDim.toComposeColor(), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
            SwatchGrid(BOX_FILLS, box.fill) { editor.setTextFill(it) }
            DropdownMenuItem(text = { Text(stringResource(R.string.no_background)) }, onClick = { editor.setTextFill(null) })
            Text(stringResource(R.string.text_box_outline), color = palette.textDim.toComposeColor(), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
            SwatchGrid(editor.toolbarColors.take(editor.toolbarColorCount), box.border) { editor.setTextBorder(it) }
            DropdownMenuItem(text = { Text(stringResource(R.string.no_outline)) }, onClick = { editor.setTextBorder(null) })
        }
    }
}

@Composable
private fun SwatchGrid(colours: List<Rgba>, current: Rgba?, onPick: (Rgba) -> Unit) {
    val palette = LocalPalette.current
    Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        colours.chunked(6).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { c ->
                    Box(
                        Modifier.size(28.dp).clip(CircleShape).background(c.toComposeColor())
                            .border(if (c == current) 2.5.dp else 1.dp, (if (c == current) palette.accent else palette.border).toComposeColor(), CircleShape)
                            .clickable { onPick(c) },
                    )
                }
            }
        }
    }
}
