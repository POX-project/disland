/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.canvas

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.agupta07505.smartisland.R
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.ui.components.ColorDots
import com.agupta07505.smartisland.ui.components.IslandColors
import com.agupta07505.smartisland.ui.components.IslandDraft
import com.agupta07505.smartisland.ui.components.Level
import com.agupta07505.smartisland.ui.components.LevelPicker
import com.agupta07505.smartisland.ui.components.LightColors
import com.agupta07505.smartisland.ui.components.StudioChip
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class EditTool(val label: Int, val icon: ImageVector) {
    Place(R.string.tool_place, Icons.Rounded.OpenWith),
    Look(R.string.tool_look, Icons.Rounded.Palette),
    Card(R.string.tool_card, Icons.Rounded.ViewAgenda),
    Motion(R.string.tool_motion, Icons.Rounded.Animation)
}

/** Everything the panel can ask of the screen around it. */
class EditorActions(
    val onDone: () -> Unit,
    val onPlay: () -> Unit,
    val onShowMusic: () -> Unit,
    val onProfiles: () -> Unit,
    val onSaveTemplate: () -> Unit,
    val onApplyTemplate: () -> Unit
)

/** Lower part of the editor. The island itself stays above it, uncovered. */
@Composable
fun EditorPanel(
    tool: EditTool,
    onToolChange: (EditTool) -> Unit,
    draft: IslandDraft,
    screenWidth: Dp,
    hasTemplate: Boolean,
    navInset: Dp,
    actions: EditorActions,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column {
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BoxWithConstraints(Modifier.weight(1f)) {
                    // Icons alone where the name would not fit
                    val room = maxWidth / LocalDensity.current.fontScale
                    ToolBar(tool, onToolChange, showLabel = room >= 250.dp)
                }
                IconButton(
                    onClick = actions.onDone,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.padding(start = 8.dp).size(56.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.btn_done))
                }
            }
            AnimatedContent(
                targetState = tool,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.weight(1f),
                label = "editorTool"
            ) { current ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = navInset + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (current) {
                        EditTool.Place -> PlaceTool(draft, screenWidth, hasTemplate, actions)
                        EditTool.Look -> LookTool(draft)
                        EditTool.Card -> CardTool(draft, actions)
                        EditTool.Motion -> MotionTool(draft, actions)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolBar(tool: EditTool, onToolChange: (EditTool) -> Unit, showLabel: Boolean) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color(0xFF0B0B0C))
            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
            .padding(4.dp)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EditTool.entries.forEach { item ->
            val selected = item == tool
            val label = stringResource(item.label)
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color.White else Color.Transparent)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onToolChange(item) })
                    .semantics { contentDescription = label }
                    .animateContentSize()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    item.icon,
                    contentDescription = null,
                    tint = if (selected) Color(0xFF0B0B0C) else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(22.dp)
                )
                if (selected && showLabel) {
                    Text(label, style = MaterialTheme.typography.labelLarge, color = Color(0xFF0B0B0C), maxLines = 1)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Place

private class Spot(val label: Int, val width: Float, val height: Float, val x: Float, val y: Float, val radius: Float, val pinch: Boolean = false)

private fun spots(screenWidth: Float): List<Spot> {
    val corner = (screenWidth / 2f - 40f).coerceIn(30f, SmartIslandSettings.MAX_X_OFFSET)
    return listOf(
        Spot(R.string.preset_center_hole, 112f, 34f, 0f, 10f, 20f),
        Spot(R.string.preset_wide_island, 150f, 38f, 0f, 12f, 22f),
        Spot(R.string.preset_compact_pill, 92f, 30f, 0f, 8f, 18f),
        Spot(R.string.preset_left_corner, 105f, 34f, -corner, 10f, 20f),
        Spot(R.string.preset_right_corner, 105f, 34f, corner, 10f, 20f),
        Spot(R.string.preset_pinch_notch, 175f, 34f, 0f, 0f, 18f, pinch = true)
    )
}

private fun Spot.matches(s: SmartIslandSettings) =
    pinch == s.pinchNotchEnabled && abs(width - s.width) < 4f && abs(x - s.xOffset) < 5f

@Composable
private fun PlaceTool(draft: IslandDraft, screenWidth: Dp, hasTemplate: Boolean, actions: EditorActions) {
    val settings = draft.value
    Text(stringResource(R.string.place_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    TileRow {
        spots(screenWidth.value).forEach { spot ->
            Tile(
                label = stringResource(spot.label),
                selected = spot.matches(settings),
                onClick = {
                    draft.preview {
                        it.copy(
                            pinchNotchEnabled = spot.pinch, width = spot.width, height = spot.height,
                            xOffset = spot.x, yOffset = spot.y, cornerRadius = spot.radius,
                            contentHorizontalPadding = if (spot.pinch) 14f else it.contentHorizontalPadding,
                            contentVerticalPadding = if (spot.pinch) 0f else it.contentVerticalPadding
                        )
                    }
                    draft.save {
                        setPinchNotchEnabled(it.pinchNotchEnabled)
                        savePlace(it)
                        setContentHorizontalPadding(it.contentHorizontalPadding)
                        setContentVerticalPadding(it.contentVerticalPadding)
                    }
                }
            ) { SpotPicture(spot, screenWidth.value) }
        }
    }
    Heading(stringResource(R.string.place_inside))
    LevelPicker(
        listOf(
            dpLevel(
                stringResource(R.string.level_sides), settings.contentHorizontalPadding,
                SmartIslandSettings.MIN_CONTENT_PADDING..SmartIslandSettings.MAX_CONTENT_PADDING,
                { v -> draft.preview { it.copy(contentHorizontalPadding = v) } },
                { draft.save { setContentHorizontalPadding(it.contentHorizontalPadding) } }
            ),
            dpLevel(
                stringResource(R.string.level_height), settings.contentVerticalPadding,
                SmartIslandSettings.MIN_VERTICAL_PADDING..SmartIslandSettings.MAX_VERTICAL_PADDING,
                { v -> draft.preview { it.copy(contentVerticalPadding = v) } },
                { draft.save { setContentVerticalPadding(it.contentVerticalPadding) } }
            )
        )
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        SoftPill(stringResource(R.string.btn_save_template), actions.onSaveTemplate, Modifier.fillMaxWidth())
        if (hasTemplate) SoftPill(stringResource(R.string.btn_apply_template), actions.onApplyTemplate, Modifier.fillMaxWidth())
        SoftPill(stringResource(R.string.card_profiles_title), actions.onProfiles, Modifier.fillMaxWidth())
        SoftPill(stringResource(R.string.btn_reset_position), { draft.save { resetPosition() } }, Modifier.fillMaxWidth())
    }
}

internal suspend fun com.agupta07505.smartisland.data.SmartIslandSettingsRepository.savePlace(s: SmartIslandSettings) {
    setPosition(width = s.width, height = s.height, xOffset = s.xOffset, yOffset = s.yOffset)
    setCornerRadius(s.cornerRadius)
}

/** The top of a phone with the pill where this preset puts it. */
@Composable
private fun SpotPicture(spot: Spot, screenWidth: Float) {
    Canvas(Modifier.fillMaxSize()) {
        val scale = size.width / screenWidth * 1.15f
        val width = spot.width * scale
        val shift = (spot.x * scale).coerceIn(-(size.width - width) / 2f + 6.dp.toPx(), (size.width - width) / 2f - 6.dp.toPx())
        val height = (spot.height * scale).coerceAtLeast(9.dp.toPx())
        val top = if (spot.pinch) -height * 0.35f else 9.dp.toPx() + spot.y * scale * 0.3f
        drawRoundRect(
            Color.Black,
            topLeft = Offset((size.width - width) / 2f + shift, top),
            size = Size(width, height),
            cornerRadius = CornerRadius(height / 2f)
        )
    }
}

// ---------------------------------------------------------------- Look

private class Theme(val key: String, val label: Int, val fill: Color, val edge: Color, val glow: Color)

private val Themes = listOf(
    Theme("OLED_BLACK", R.string.theme_oled_black, Color.Black, Color.Transparent, Color.Transparent),
    Theme("APPLE_GLASS", R.string.theme_apple_glass, Color(0xE00B0E14), Color(0x59FFFFFF), Color.Transparent),
    Theme("FROSTED_ACRYLIC", R.string.theme_frosted_acrylic, Color(0xA818181B), Color(0x80FFFFFF), Color.Transparent),
    Theme("CYBER_GLOW", R.string.theme_cyber_glow, Color(0xF0050B14), Color(0xFF38BDF8), Color(0x6638BDF8)),
    Theme("NEUMORPHIC", R.string.theme_neumorphic, Color(0xFF26262B), Color(0x33FFFFFF), Color(0x33000000))
)

private fun themeKey(s: SmartIslandSettings): String? = when {
    s.borderWidth == 0f && s.backgroundBlur == 0f && s.opacity >= 0.98f && s.islandBackgroundColor == 0xFF000000L -> "OLED_BLACK"
    abs(s.backgroundBlur - 14f) < 1f && abs(s.opacity - 0.88f) < 0.03f -> "APPLE_GLASS"
    abs(s.backgroundBlur - 22f) < 1f && abs(s.opacity - 0.72f) < 0.03f -> "FROSTED_ACRYLIC"
    abs(s.backgroundBlur - 8f) < 1f && s.shadowColor == 0xFF06B6D4L -> "CYBER_GLOW"
    s.backgroundBlur == 0f && abs(s.innerShadowRadius - 10f) < 1f && s.innerShadowColor == 0xFF000000L -> "NEUMORPHIC"
    else -> null
}

@Composable
private fun LookTool(draft: IslandDraft) {
    val s = draft.value
    val chosen = themeKey(s)
    TileRow {
        Themes.forEach { theme ->
            Tile(
                label = stringResource(theme.label),
                selected = theme.key == chosen,
                onClick = { draft.save { setVisualThemePreset(theme.key) } }
            ) { ThemePicture(theme) }
        }
    }
    Heading(stringResource(R.string.look_color))
    ColorDots(
        selected = s.islandBackgroundColor,
        colors = IslandColors,
        onSelect = { color ->
            draft.preview { it.copy(islandBackgroundColor = color) }
            draft.save { setIslandBackgroundColor(it.islandBackgroundColor) }
        }
    )
    Heading(stringResource(R.string.look_details))
    val shadow = if (s.enableShadow) s.shadowElevation else 0f
    LevelPicker(
        listOf(
            percentLevel(
                stringResource(R.string.level_solid), s.opacity, SmartIslandSettings.MIN_OPACITY..SmartIslandSettings.MAX_OPACITY,
                { v -> draft.preview { it.copy(opacity = v) } }, { draft.save { setOpacity(it.opacity) } }
            ),
            dpLevel(
                stringResource(R.string.level_shadow), shadow,
                SmartIslandSettings.MIN_SHADOW_ELEVATION..SmartIslandSettings.MAX_SHADOW_ELEVATION,
                { v -> draft.preview { it.copy(shadowElevation = v, enableShadow = v > 0f) } },
                {
                    draft.save {
                        setEnableShadow(it.enableShadow)
                        if (it.enableShadow) setShadowElevation(it.shadowElevation)
                    }
                }
            ),
            percentLevel(
                stringResource(R.string.level_shadow_strength), s.shadowAlpha,
                SmartIslandSettings.MIN_SHADOW_ALPHA..SmartIslandSettings.MAX_SHADOW_ALPHA,
                { v -> draft.preview { it.copy(shadowAlpha = v) } }, { draft.save { setShadowAlpha(it.shadowAlpha) } }
            ),
            Level(
                stringResource(R.string.level_edge), s.borderWidth,
                SmartIslandSettings.MIN_BORDER_WIDTH..SmartIslandSettings.MAX_BORDER_WIDTH, 0.2f, { "%.1f dp".format(it) },
                { v -> draft.preview { it.copy(borderWidth = v) } }, { draft.save { setBorderWidth(it.borderWidth) } }
            ),
            percentLevel(
                stringResource(R.string.level_edge_strength), s.borderAlpha,
                SmartIslandSettings.MIN_BORDER_ALPHA..SmartIslandSettings.MAX_BORDER_ALPHA,
                { v -> draft.preview { it.copy(borderAlpha = v) } }, { draft.save { setBorderAlpha(it.borderAlpha) } }
            ),
            dpLevel(
                stringResource(R.string.level_glow), s.innerShadowRadius,
                SmartIslandSettings.MIN_INNER_SHADOW_RADIUS..SmartIslandSettings.MAX_INNER_SHADOW_RADIUS,
                { v ->
                    // A glow without strength is invisible, so the first drag gives it some
                    draft.preview { it.copy(innerShadowRadius = v, innerShadowAlpha = if (it.innerShadowAlpha == 0f) 0.3f else it.innerShadowAlpha) }
                },
                {
                    draft.save {
                        setInnerShadowRadius(it.innerShadowRadius)
                        setInnerShadowAlpha(it.innerShadowAlpha)
                    }
                }
            ),
            percentLevel(
                stringResource(R.string.level_glow_strength), s.innerShadowAlpha,
                SmartIslandSettings.MIN_INNER_SHADOW_ALPHA..SmartIslandSettings.MAX_INNER_SHADOW_ALPHA,
                { v -> draft.preview { it.copy(innerShadowAlpha = v) } }, { draft.save { setInnerShadowAlpha(it.innerShadowAlpha) } }
            )
        )
    ) { selected ->
        when (selected) {
            1, 2 -> ColorDots(s.shadowColor, { c ->
                draft.preview { it.copy(shadowColor = c) }
                draft.save { setShadowColor(it.shadowColor) }
            }, colors = LightColors)
            3, 4 -> ColorDots(s.borderColor, { c ->
                draft.preview { it.copy(borderColor = c) }
                draft.save { setBorderColor(it.borderColor) }
            }, colors = LightColors)
            5, 6 -> ColorDots(s.innerShadowColor, { c ->
                draft.preview { it.copy(innerShadowColor = c) }
                draft.save { setInnerShadowColor(it.innerShadowColor) }
            }, colors = LightColors)
        }
    }
    // The app can't show this on its own canvas, so it is a choice and not a bar
    Heading(stringResource(R.string.look_blur), stringResource(R.string.look_blur_desc))
    Choices(
        listOf(0f to R.string.choice_off, 12f to R.string.choice_soft, 24f to R.string.choice_strong),
        s.backgroundBlur,
        { v ->
            draft.preview { it.copy(backgroundBlur = v) }
            draft.save { setBackgroundBlur(it.backgroundBlur) }
        }
    )
    SoftPill(stringResource(R.string.btn_reset_visual_styles), { draft.save { resetVisualStyles() } }, Modifier.fillMaxWidth())
}

@Composable
private fun ThemePicture(theme: Theme) {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.linearGradient(listOf(Color(0xFFFFB199), Color(0xFF8EA6FF))))
        val pill = Size(size.width * 0.66f, 24.dp.toPx())
        val at = Offset((size.width - pill.width) / 2f, (size.height - pill.height) / 2f)
        val round = CornerRadius(pill.height / 2f)
        if (theme.glow != Color.Transparent) {
            val grow = 4.dp.toPx()
            drawRoundRect(theme.glow, at - Offset(grow, grow), Size(pill.width + grow * 2, pill.height + grow * 2), CornerRadius(round.x + grow))
        }
        drawRoundRect(theme.fill, at, pill, round)
        if (theme.edge != Color.Transparent) drawRoundRect(theme.edge, at, pill, round, style = Stroke(1.5.dp.toPx()))
    }
}

// ---------------------------------------------------------------- Card

@Composable
private fun CardTool(draft: IslandDraft, actions: EditorActions) {
    val s = draft.value
    LevelPicker(
        listOf(
            dpLevel(
                stringResource(R.string.level_gap_sides), s.expandedScreenMargin,
                SmartIslandSettings.MIN_EXPANDED_SCREEN_MARGIN..SmartIslandSettings.MAX_EXPANDED_SCREEN_MARGIN,
                { v -> draft.preview { it.copy(expandedScreenMargin = v) } }, { draft.save { setExpandedScreenMargin(it.expandedScreenMargin) } }
            ),
            dpLevel(
                stringResource(R.string.level_gap_top), s.expandedTopMargin,
                SmartIslandSettings.MIN_EXPANDED_TOP_MARGIN..SmartIslandSettings.MAX_EXPANDED_TOP_MARGIN,
                { v -> draft.preview { it.copy(expandedTopMargin = v) } }, { draft.save { setExpandedTopMargin(it.expandedTopMargin) } }
            ),
            dpLevel(
                stringResource(R.string.level_pad_sides), s.expandedContentHorizontalPadding,
                SmartIslandSettings.MIN_EXPANDED_CONTENT_PADDING..SmartIslandSettings.MAX_EXPANDED_CONTENT_PADDING,
                { v -> draft.preview { it.copy(expandedContentHorizontalPadding = v) } },
                { draft.save { setExpandedContentHorizontalPadding(it.expandedContentHorizontalPadding) } }
            ),
            dpLevel(
                stringResource(R.string.level_pad_top), s.expandedContentVerticalPadding,
                SmartIslandSettings.MIN_EXPANDED_CONTENT_PADDING..SmartIslandSettings.MAX_EXPANDED_CONTENT_PADDING,
                { v -> draft.preview { it.copy(expandedContentVerticalPadding = v) } },
                { draft.save { setExpandedContentVerticalPadding(it.expandedContentVerticalPadding) } }
            )
        )
    )
    Column {
        ToggleRow(stringResource(R.string.toggle_artwork_backdrop_title), stringResource(R.string.toggle_artwork_backdrop_desc), s.enableMusicArtworkBackground) { on ->
            actions.onShowMusic()
            draft.preview { it.copy(enableMusicArtworkBackground = on) }
            draft.save { setEnableMusicArtworkBackground(it.enableMusicArtworkBackground) }
        }
        ToggleRow(stringResource(R.string.toggle_lyrics_title), stringResource(R.string.toggle_lyrics_desc), s.showLyricsUnderControls) { on ->
            actions.onShowMusic()
            draft.preview { it.copy(showLyricsUnderControls = on) }
            draft.save { setShowLyricsUnderControls(it.showLyricsUnderControls) }
        }
        ToggleRow(stringResource(R.string.toggle_split_island_title), stringResource(R.string.toggle_split_island_desc), s.splitIslandEnabled) { on ->
            draft.preview { it.copy(splitIslandEnabled = on) }
            draft.save { setSplitIslandEnabled(it.splitIslandEnabled) }
        }
    }
}

// ---------------------------------------------------------------- Motion

private class Feel(val key: String, val label: Int, val stiffness: Float, val damping: Float)

private val Feels = listOf(
    Feel("APPLE", R.string.anim_preset_apple, 460f, 0.72f),
    Feel("XIAOMI", R.string.anim_preset_xiaomi, 580f, 0.68f),
    Feel("GENTLE", R.string.anim_preset_gentle, 340f, 0.82f)
)

@Composable
private fun MotionTool(draft: IslandDraft, actions: EditorActions) {
    val s = draft.value
    Text(stringResource(R.string.motion_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    TileRow {
        Feels.forEach { feel ->
            Tile(
                label = stringResource(feel.label),
                selected = abs(s.animationSpringStiffness - feel.stiffness) < 10f && abs(s.animationSpringDamping - feel.damping) < 0.02f,
                onClick = {
                    draft.preview { it.copy(animationSpringStiffness = feel.stiffness, animationSpringDamping = feel.damping) }
                    draft.save { setAnimationPreset(feel.key) }
                    actions.onPlay()
                }
            ) { SpringPicture(feel.stiffness, feel.damping) }
        }
    }
    LevelPicker(
        listOf(
            Level(
                stringResource(R.string.level_speed), s.animationSpringStiffness,
                SmartIslandSettings.MIN_SPRING_STIFFNESS..SmartIslandSettings.MAX_SPRING_STIFFNESS, 20f,
                { percent(it, SmartIslandSettings.MIN_SPRING_STIFFNESS, SmartIslandSettings.MAX_SPRING_STIFFNESS) },
                { v -> draft.preview { it.copy(animationSpringStiffness = v) } },
                {
                    draft.save { setAnimationSpringStiffness(it.animationSpringStiffness) }
                    actions.onPlay()
                }
            ),
            // Shown as bounce, which is what people see; stored as damping, its opposite
            Level(
                stringResource(R.string.level_bounce), 1f - s.animationSpringDamping,
                (1f - SmartIslandSettings.MAX_SPRING_DAMPING)..(1f - SmartIslandSettings.MIN_SPRING_DAMPING), 0.02f,
                { percent(it, 1f - SmartIslandSettings.MAX_SPRING_DAMPING, 1f - SmartIslandSettings.MIN_SPRING_DAMPING) },
                { v -> draft.preview { it.copy(animationSpringDamping = 1f - v) } },
                {
                    draft.save { setAnimationSpringDamping(it.animationSpringDamping) }
                    actions.onPlay()
                }
            )
        )
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) { SpringPicture(s.animationSpringStiffness, s.animationSpringDamping) }
    }
    Heading(stringResource(R.string.motion_wait))
    Choices(
        listOf(0f to R.string.choice_none, 150f to R.string.choice_short, 400f to R.string.choice_long),
        s.animationDelayMs.toFloat(),
        { v ->
            draft.preview { it.copy(animationDelayMs = v.toInt()) }
            draft.save { setAnimationDelay(it.animationDelayMs) }
        }
    )
}

/** The path the island's edge takes when it opens: up to its size, past it, and back. */
@Composable
private fun SpringPicture(stiffness: Float, damping: Float) {
    val ink = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.fillMaxSize()) {
        val bottom = size.height * 0.82f
        val target = size.height * 0.34f
        drawLine(ink.copy(alpha = 0.15f), Offset(0f, target), Offset(size.width, target), 1.5.dp.toPx())
        val omega = sqrt(stiffness)
        val damped = omega * sqrt((1f - damping * damping).coerceAtLeast(0.0001f))
        val path = Path()
        for (i in 0..SPRING_POINTS) {
            val t = i / SPRING_POINTS.toFloat() * SPRING_SECONDS
            val progress = 1f - exp(-damping * omega * t) * cos(damped * t)
            val x = size.width * i / SPRING_POINTS
            val y = bottom + (target - bottom) * progress
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, ink, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
    }
}

private const val SPRING_POINTS = 60
private const val SPRING_SECONDS = 0.45f

// ---------------------------------------------------------------- Shared parts

private fun percent(value: Float, min: Float, max: Float) = "${((value - min) / (max - min) * 100f).roundToInt()}%"

private fun dpLevel(
    label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, onDone: () -> Unit
) = Level(label, value, range, 1f, { "${it.roundToInt()} dp" }, onChange, onDone)

private fun percentLevel(
    label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, onDone: () -> Unit
) = Level(label, value, range, 0.05f, { "${(it * 100f).roundToInt()}%" }, onChange, onDone)

@Composable
private fun Heading(text: String, detail: String? = null) {
    Column(Modifier.padding(top = 8.dp)) {
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Choices(options: List<Pair<Float, Int>>, value: Float, onSelect: (Float) -> Unit) {
    // A stored value between two options counts as the closer one
    val nearest = options.minBy { abs(it.first - value) }.first
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        options.forEach { (option, label) ->
            StudioChip(label = stringResource(label), selected = option == nearest, onClick = { onSelect(option) })
        }
    }
}

@Composable
private fun TileRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) { content() }
}

/** A picture of the result, with its name below. */
@Composable
private fun Tile(label: String, selected: Boolean, onClick: () -> Unit, picture: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .width(112.dp)
            .clip(RoundedCornerShape(24.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(scheme.surfaceVariant)
                .then(if (selected) Modifier.border(3.dp, scheme.primary, RoundedCornerShape(24.dp)) else Modifier)
                .clipToBounds(),
            content = picture
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun ToggleRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
