package com.qtide.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.qtide.app.R
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.theme.BrandRoles
import com.qtide.app.ui.theme.LocalBrandRoles
import com.qtide.app.ui.theme.LocalQtideDark
import com.qtide.app.ui.theme.brandRolesFor
import com.qtide.app.ui.theme.mixSrgb

/** Shared motion curve of the v2 Brand Stage press squish and pill flash. */
internal val BrandPressEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/** Divider hairline of the v2 design (`--a-card-line`): the outline role at low alpha. */
@Composable
internal fun cardLineColor(): Color {
    val outline = MaterialTheme.colorScheme.outline
    return if (LocalQtideDark.current) outline.copy(alpha = 0.26f) else outline.copy(alpha = 0.30f)
}

/** Press squish of small buttons and chips: 0.96 scale on press, 160 ms brand easing. */
@Composable
internal fun Modifier.pressSquish(
    interaction: MutableInteractionSource,
    pressedScale: Float = 0.96f,
): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = tween(160, easing = BrandPressEasing),
        label = "pressSquish",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Resolved brand roles of [glyph] for the active theme. */
@Composable
internal fun brandRolesOf(glyph: BrandGlyph): BrandRoles {
    val roles = LocalBrandRoles.current[glyph]
    if (roles != null) return roles
    return brandRolesFor(glyph, MaterialTheme.colorScheme, LocalQtideDark.current)
}

/**
 * Stage wash of the Brand Stage cards: the service wash, a radial brand glow from the top
 * left (30 %, 15 % on invite cards) and an ink shade rising from the bottom right (12 %,
 * 8 % on invite cards). [divider] draws the 1 dp ink hairline on the right edge (wide card).
 */
internal fun Modifier.stageBackground(
    roles: BrandRoles,
    scheme: ColorScheme,
    invite: Boolean,
    divider: Boolean,
): Modifier = drawBehind {
    val wash = if (invite) mixSrgb(roles.wash, scheme.surfaceContainerLowest, 0.55f) else roles.wash
    drawRect(wash)
    drawRect(
        Brush.radialGradient(
            0f to roles.brand.copy(alpha = if (invite) 0.15f else 0.30f),
            0.6f to Color.Transparent,
            center = Offset(size.width * 0.10f, 0f),
            radius = size.width * 1.2f,
        ),
    )
    drawRect(
        Brush.linearGradient(
            0f to Color.Transparent,
            0.5f to Color.Transparent,
            1f to roles.ink.copy(alpha = if (invite) 0.08f else 0.12f),
            start = Offset(size.width, 0f),
            end = Offset(0f, size.height),
        ),
    )
    if (divider) {
        val stroke = 1.dp.toPx()
        val x = size.width - stroke / 2f
        drawLine(
            color = roles.ink.copy(alpha = 0.08f),
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = stroke,
        )
    }
}

/**
 * Giant ghost letter behind the stage tile: extra bold, tight tracking, 0.78 line height,
 * painted in [color] at [alpha]. [fontSize] is a dp-equivalent size (not font-scale scaled).
 */
@Composable
internal fun GhostLetter(
    letter: Char,
    color: Color,
    fontSize: Dp,
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val sizeSp = with(density) { fontSize.toSp() }
    Text(
        text = letter.toString(),
        color = color.copy(alpha = alpha),
        fontWeight = FontWeight(800),
        fontSize = sizeSp,
        lineHeight = with(density) { (fontSize * 0.78f).toSp() },
        letterSpacing = (-0.06 * sizeSp.value).sp,
        maxLines = 1,
        softWrap = false,
        modifier = modifier,
    )
}

/** Brand tile on a stage: rounded tile with the brand-tinted drop shadow and top highlight. */
@Composable
internal fun StageTile(
    glyph: BrandGlyph,
    roles: BrandRoles,
    size: Dp,
    corner: Dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(corner)
    val shadowTint = roles.brand.copy(alpha = 0.75f)
    Box(
        modifier = modifier
            .shadow(
                elevation = if (size >= 54.dp) 9.dp else 7.dp,
                shape = shape,
                ambientColor = shadowTint,
                spotColor = shadowTint,
            ),
    ) {
        BrandTile(
            glyph = glyph,
            size = size,
            cornerRadius = corner,
            topHighlight = true,
        )
    }
}

/** Wave / Atmos glyph of a quality word at explicit sizes (the drawables keep their own aspect). */
@Composable
internal fun QualityGlyphIcon(
    glyph: QualityGlyph,
    tint: Color,
    waveWidth: Dp,
    waveHeight: Dp,
    atmosWidth: Dp,
    atmosHeight: Dp,
) {
    when (glyph) {
        QualityGlyph.HI_RES, QualityGlyph.LOSSLESS -> Icon(
            painter = painterResource(R.drawable.ic_quality_lossless),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(width = waveWidth, height = waveHeight),
        )
        QualityGlyph.DOLBY_ATMOS -> Icon(
            painter = painterResource(R.drawable.ic_quality_atmos),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(width = atmosWidth, height = atmosHeight),
        )
        QualityGlyph.NONE -> Unit
    }
}

/**
 * Inline quality tag (mockup `.qtag`): quality glyph + word in one colour, no container.
 * Used for the Services summary sub line, the Home ticker and the detail cover.
 */
@Composable
internal fun QualityQTag(
    tag: QualityTag,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    waveWidth: Dp = 13.dp,
    waveHeight: Dp = 7.dp,
    atmosWidth: Dp = 11.5.dp,
    atmosHeight: Dp = 8.dp,
    gap: Dp = 3.dp,
    fontWeight: Int = 560,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        QualityGlyphIcon(
            glyph = tag.glyph,
            tint = color,
            waveWidth = waveWidth,
            waveHeight = waveHeight,
            atmosWidth = atmosWidth,
            atmosHeight = atmosHeight,
        )
        Text(
            text = tag.label,
            color = color,
            fontSize = fontSize,
            lineHeight = fontSize * 1.2f,
            fontWeight = FontWeight(fontWeight),
            letterSpacing = (-0.005f).em,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Brand-tinted quality chip of the Brand Stage cards (mockup `.sv-chip`): ink-tinted rounded
 * capsule with the inset ink ring, the quality glyph and the word (24 dp wide / 22 dp compact).
 */
@Composable
internal fun BrandChip(
    tag: QualityTag,
    roles: BrandRoles,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalQtideDark.current
    val bg = mixSrgb(roles.ink, scheme.surfaceContainer, if (dark) 0.11f else 0.10f)
    val fg = if (dark) roles.ink else mixSrgb(roles.ink, scheme.onSurface, 0.84f)
    val shape = RoundedCornerShape(if (compact) 7.dp else 8.dp)
    val fontSize = if (compact) 11.5.sp else 12.sp
    Row(
        modifier = modifier
            .height(if (compact) 22.dp else 24.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, roles.ink.copy(alpha = 0.10f), shape)
            .padding(horizontal = if (compact) 7.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp),
    ) {
        QualityGlyphIcon(
            glyph = tag.glyph,
            tint = fg,
            waveWidth = if (compact) 12.dp else 13.dp,
            waveHeight = if (compact) 6.5.dp else 7.dp,
            atmosWidth = if (compact) 10.5.dp else 11.dp,
            atmosHeight = if (compact) 7.dp else 7.5.dp,
        )
        Text(
            text = tag.label,
            color = fg,
            fontSize = fontSize,
            lineHeight = fontSize,
            fontWeight = FontWeight(560),
            letterSpacing = (-0.005f).em,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Wrapped row of [BrandChip]s built from a stored quality summary. Renders nothing when empty. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BrandChipsRow(
    qualitySummary: String?,
    roles: BrandRoles,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val tags = qualityTags(qualitySummary)
    if (tags.isEmpty()) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp),
    ) {
        tags.forEach { tag -> BrandChip(tag = tag, roles = roles, compact = compact) }
    }
}

/** Transient verification phase shown by the Brand Stage pill. */
internal enum class BrandPillPhase { IDLE, SPIN, FLASH }

internal fun brandPillPhase(
    account: AccountUiState,
    verifying: Boolean,
    verifiedFlash: Boolean,
): BrandPillPhase = when {
    verifiedFlash -> BrandPillPhase.FLASH
    verifying || account is AccountUiState.Checking -> BrandPillPhase.SPIN
    else -> BrandPillPhase.IDLE
}

/**
 * Status pill of the Brand Stage cards (mockup `.sv-pill`): 26 dp on wide cards, 24 dp on
 * compact ones. [phase] SPIN swaps the dot for a wavy spinner, FLASH for the check mark with
 * a short scale pulse. On a compact card both phases hide the label and collapse the pill
 * to the 24 dp icon-only circle.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BrandPill(
    text: String,
    tone: StatusTone,
    compact: Boolean,
    modifier: Modifier = Modifier,
    phase: BrandPillPhase = BrandPillPhase.IDLE,
) {
    val colors = statusColors(tone)
    val collapsed = compact && phase != BrandPillPhase.IDLE
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(phase) {
        if (phase == BrandPillPhase.FLASH) {
            pulse.snapTo(1f)
            pulse.animateTo(1.09f, tween(140, easing = LinearEasing))
            pulse.animateTo(1f, tween(260, easing = BrandPressEasing))
        } else {
            pulse.snapTo(1f)
        }
    }
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = pulse.value
                scaleY = pulse.value
            }
            .height(if (compact) 24.dp else 26.dp)
            .clip(CircleShape)
            .background(colors.container)
            .padding(horizontal = when { collapsed -> 6.dp; compact -> 8.dp; else -> 10.dp }),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(
            if (collapsed) 0.dp else if (compact) 4.dp else 5.dp,
            Alignment.CenterHorizontally,
        ),
    ) {
        when (phase) {
            BrandPillPhase.SPIN -> CircularWavyProgressIndicator(
                modifier = Modifier.size(if (compact) 9.dp else 10.dp),
                color = colors.content,
                trackColor = colors.content.copy(alpha = 0.22f),
            )
            BrandPillPhase.FLASH -> Icon(
                painter = painterResource(R.drawable.ic_symbol_check),
                contentDescription = null,
                tint = colors.content,
                modifier = Modifier.size(if (compact) 11.dp else 12.dp),
            )
            BrandPillPhase.IDLE -> Box(
                modifier = Modifier
                    .size(if (compact) 6.dp else 7.dp)
                    .drawBehind {
                        if (colors.halo > 0f) {
                            drawCircle(
                                color = colors.dot,
                                radius = size.minDimension / 2f + 2.5.dp.toPx(),
                                alpha = colors.halo,
                            )
                        }
                        drawCircle(color = colors.dot)
                    },
            )
        }
        if (!collapsed) {
            Text(
                text = text,
                color = colors.content,
                fontSize = 11.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight(640),
                letterSpacing = 0.005.em,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * Brand Stage wide card (the first card of an odd grid): 96 dp stage with the 56 dp tile on
 * the left, service name + status pill, account label + last check and the quality chips.
 */
@Composable
internal fun BrandStageWideCard(
    title: String,
    glyph: BrandGlyph,
    account: AccountUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    ago: String? = null,
    qualitySummary: String? = null,
    verifying: Boolean = false,
    verifiedFlash: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    val roles = brandRolesOf(glyph)
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(160, easing = BrandPressEasing),
        label = "brandWideScale",
    )
    val radius by animateDpAsState(
        targetValue = if (pressed) 38.dp else 32.dp,
        animationSpec = tween(160, easing = BrandPressEasing),
        label = "brandWideRadius",
    )
    val shape = RoundedCornerShape(radius)
    val phase = brandPillPhase(account, verifying, verifiedFlash)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(IntrinsicSize.Min)
            .heightIn(min = 96.dp)
            .clip(shape)
            .background(scheme.surfaceContainer)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(96.dp)
                .fillMaxHeight()
                .stageBackground(roles = roles, scheme = scheme, invite = false, divider = true),
            contentAlignment = Alignment.Center,
        ) {
            GhostLetter(
                letter = glyph.stageLetter,
                color = roles.ink,
                fontSize = 124.dp,
                alpha = 0.24f,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 22.dp, y = 26.dp),
            )
            StageTile(glyph = glyph, roles = roles, size = 56.dp, corner = 16.dp)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 110.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    color = scheme.onSurface,
                    fontSize = 20.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight(700),
                    letterSpacing = (-0.02f).em,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                BrandPill(
                    text = accountStatusLabel(account),
                    tone = accountTone(account),
                    compact = false,
                    phase = phase,
                )
            }
            if (supporting != null || ago != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = supporting.orEmpty(),
                        color = scheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 15.6.sp,
                        fontWeight = FontWeight(500),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (ago != null) {
                        Text(
                            text = ago,
                            color = scheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 15.6.sp,
                                fontWeight = FontWeight(500),
                                fontFeatureSettings = "tnum",
                            ),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            BrandChipsRow(
                qualitySummary = qualitySummary,
                roles = roles,
                compact = false,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

/**
 * Brand Stage compact card: 64 dp stage with the 48 dp tile over it, service name, quality
 * chips and the status pill in the foot (with the optional last check time on Home).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BrandStageCompactCard(
    title: String,
    glyph: BrandGlyph,
    account: AccountUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    qualitySummary: String? = null,
    ago: String? = null,
    verifying: Boolean = false,
    verifiedFlash: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    val roles = brandRolesOf(glyph)
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(160, easing = BrandPressEasing),
        label = "brandCompactScale",
    )
    val radius by animateDpAsState(
        targetValue = if (pressed) 32.dp else 28.dp,
        animationSpec = tween(160, easing = BrandPressEasing),
        label = "brandCompactRadius",
    )
    val shape = RoundedCornerShape(radius)
    val phase = brandPillPhase(account, verifying, verifiedFlash)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 178.dp)
            .clip(shape)
            .background(scheme.surfaceContainer)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        propagateMinConstraints = true,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .stageBackground(roles = roles, scheme = scheme, invite = false, divider = false),
            ) {
                GhostLetter(
                    letter = glyph.stageLetter,
                    color = roles.ink,
                    fontSize = 92.dp,
                    alpha = 0.20f,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-6).dp, y = 18.dp),
                )
                StageTile(
                    glyph = glyph,
                    roles = roles,
                    size = 48.dp,
                    corner = 15.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 12.dp, y = 8.dp),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    color = scheme.onSurface,
                    fontSize = 16.sp,
                    lineHeight = 19.2.sp,
                    fontWeight = FontWeight(680),
                    letterSpacing = (-0.022f).em,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BrandChipsRow(qualitySummary = qualitySummary, roles = roles, compact = true)
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    BrandPill(
                        text = accountStatusLabel(account),
                        tone = accountTone(account),
                        compact = true,
                        phase = phase,
                    )
                    if (ago != null) {
                        Text(
                            text = ago,
                            color = scheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight(500),
                                fontFeatureSettings = "tnum",
                            ),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Brand Stage invite card (signed-out services): the compact card on the lowest surface with
 * an outline-variant ring, a pale stage and the full-width primary "Sign in" call to action.
 * The whole card is the sign-in button.
 */
@Composable
internal fun BrandStageInviteCard(
    title: String,
    glyph: BrandGlyph,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cta: String = stringResource(R.string.services_sign_in),
) {
    val roles = brandRolesOf(glyph)
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(160, easing = BrandPressEasing),
        label = "brandInviteScale",
    )
    val radius by animateDpAsState(
        targetValue = if (pressed) 32.dp else 28.dp,
        animationSpec = tween(160, easing = BrandPressEasing),
        label = "brandInviteRadius",
    )
    val ctaColor by animateColorAsState(
        targetValue = if (pressed) mixSrgb(scheme.primary, scheme.onPrimary, 0.86f) else scheme.primary,
        animationSpec = tween(160),
        label = "brandInviteCta",
    )
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 178.dp)
            .clip(shape)
            .background(scheme.surfaceContainerLowest)
            .border(1.dp, scheme.outlineVariant, shape)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        propagateMinConstraints = true,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .stageBackground(roles = roles, scheme = scheme, invite = true, divider = false),
            ) {
                GhostLetter(
                    letter = glyph.stageLetter,
                    color = roles.ink,
                    fontSize = 92.dp,
                    alpha = 0.12f,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-6).dp, y = 18.dp),
                )
                StageTile(
                    glyph = glyph,
                    roles = roles,
                    size = 48.dp,
                    corner = 15.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 12.dp, y = 8.dp),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    color = scheme.onSurface,
                    fontSize = 16.sp,
                    lineHeight = 19.2.sp,
                    fontWeight = FontWeight(680),
                    letterSpacing = (-0.022f).em,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(ctaColor)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = cta,
                        color = scheme.onPrimary,
                        fontSize = 13.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight(680),
                        letterSpacing = (-0.01f).em,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_symbol_chevron_right),
                        contentDescription = null,
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

/**
 * Brand Stage grid: an odd count promotes the first item to the wide card and lays the rest
 * out two by two; an even count is pairs of compact cards from the start. 10 dp gaps.
 */
@Composable
fun <T> BrandStageGrid(
    items: List<T>,
    modifier: Modifier = Modifier,
    wideCard: @Composable (T) -> Unit,
    compactCard: @Composable (T) -> Unit,
) {
    if (items.isEmpty()) return
    val hasWide = items.size % 2 == 1
    val rest = if (hasWide) items.drop(1) else items
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (hasWide) wideCard(items.first())
        rest.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { item ->
                    Box(Modifier.weight(1f)) { compactCard(item) }
                }
            }
        }
    }
}
