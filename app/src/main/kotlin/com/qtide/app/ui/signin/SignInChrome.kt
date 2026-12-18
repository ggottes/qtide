package com.qtide.app.ui.signin

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qtide.app.R
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.ExpandableRow
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.QtideTopBar
import com.qtide.app.ui.components.TextActionButton

/**
 * Shared top bar of the sign-in screens and the in-app browser screens. In onboarding mode
 * it adds an eyebrow ("Giriş 1/2 · Deezer") and a "Şimdilik atla" action while keeping the
 * existing bar, back handler and actions unchanged.
 */
@Composable
internal fun SignInTopBar(
    title: String,
    onBack: () -> Unit,
    eyebrow: String? = null,
    onSkip: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column {
        QtideTopBar(title = title, onBack = onBack, actions = actions)
        if (eyebrow != null || onSkip != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (eyebrow != null) {
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (onSkip != null) {
                    TextButton(onClick = onSkip) {
                        Text(stringResource(R.string.signin_skip_for_now))
                    }
                }
            }
        }
    }
}

/**
 * Brand heading of the sign-in screens (mockup `.brand-head`): 56 dp brand tile next to a
 * 16 sp semi-bold heading and a 12.5 sp muted explanation.
 */
@Composable
internal fun SignInBrandHead(
    glyph: BrandGlyph,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandTile(glyph = glyph, size = 56.dp)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 2.dp),
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 21.sp,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Muted helper text (mockup `.fine`): 12 sp / 18 sp by default, 11.5 sp for footnotes. */
@Composable
internal fun SignInFineText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 12.sp,
    lineHeight: TextUnit = 18.sp,
) {
    Text(
        text = text,
        modifier = modifier,
        fontSize = fontSize,
        lineHeight = lineHeight,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Uppercase "Diğer yöntemler" caption above the accordions (mockup `.mini-label`). */
@Composable
internal fun SignInOtherMethodsLabel(modifier: Modifier = Modifier) {
    // Observable locale so Turkish "Diğer" uppercases to "DİĞER" and switches with the in-app language.
    val locale = LocalConfiguration.current.locales[0]
    Text(
        text = stringResource(R.string.signin_other_methods).uppercase(locale),
        modifier = modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 2.dp),
        fontSize = 11.5.sp,
        fontWeight = FontWeight(650),
        letterSpacing = 0.5.sp,
        lineHeight = 15.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** 1 dp divider between the sign-in sections (mockup `.divider`). */
@Composable
internal fun SignInDivider(modifier: Modifier = Modifier) {
    QtideDivider(modifier = modifier.fillMaxWidth())
}

/**
 * Collapsed-by-default "other method" accordion (mockup `.acc`): a flat 56 dp header with a
 * rotating chevron and a body column with 8 dp spacing.
 */
@Composable
internal fun SignInMethodAccordion(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    ExpandableRow(
        title = title,
        expanded = expanded,
        onToggle = onToggle,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            content()
        }
    }
}

/**
 * Outlined sign-in text field (mockup `.tf`): 56 dp tall, 10 dp radius, a 1 dp outline that
 * turns into a 2 dp primary border while focused, an always-visible 11.5 sp label above the
 * 15 sp value and an optional trailing action (e.g. the password visibility toggle).
 */
@Composable
internal fun SignInField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    enabled: Boolean = true,
    secret: Boolean = false,
    visible: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    maxLines: Int = 1,
    trailing: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val scheme = MaterialTheme.colorScheme
    val borderWidth = if (focused) 2.dp else 1.dp
    val borderColor = if (focused) scheme.primary else scheme.outline
    val contentAlpha = if (enabled) 1f else 0.38f
    val horizontal = if (focused) 13.dp else 14.dp
    val vertical = when {
        trailing != null -> 3.dp
        focused -> 5.dp
        else -> 6.dp
    }
    val textColor = scheme.onSurface.copy(alpha = contentAlpha)
    val mutedColor = scheme.onSurfaceVariant.copy(alpha = contentAlpha)
    val transformation: VisualTransformation =
        if (secret && !visible) PasswordVisualTransformation() else VisualTransformation.None
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .border(borderWidth, borderColor, RoundedCornerShape(10.dp))
            .padding(
                start = horizontal,
                end = if (trailing != null) 4.dp else horizontal,
                top = vertical,
                bottom = vertical,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                color = mutedColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = maxLines == 1,
                maxLines = maxLines,
                textStyle = TextStyle(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    color = textColor,
                ),
                cursorBrush = SolidColor(scheme.primary),
                visualTransformation = transformation,
                keyboardOptions = keyboardOptions,
                interactionSource = interaction,
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.text.isEmpty() && placeholder != null) {
                            Text(
                                text = placeholder,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                color = mutedColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                },
            )
        }
        trailing?.invoke()
    }
}

/** Password visibility toggle that keeps the 48 dp touch target inside the field. */
@Composable
internal fun SignInVisibilityToggle(
    visible: Boolean,
    onToggle: () -> Unit,
    enabled: Boolean = true,
) {
    IconButton(
        onClick = onToggle,
        enabled = enabled,
        modifier = Modifier.height(48.dp),
    ) {
        Icon(
            painter = painterResource(
                if (visible) R.drawable.ic_symbol_visibility_off else R.drawable.ic_symbol_visibility,
            ),
            contentDescription = stringResource(
                if (visible) R.string.signin_deezer_hide_password
                else R.string.signin_deezer_show_password,
            ),
            modifier = Modifier.height(22.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 4 dp progress bar with the current stage and an optional Cancel text action (mockup caption:
 * progress bar + stage + "İptal").
 */
@Composable
internal fun SignInProgressBlock(
    stageText: String,
    modifier: Modifier = Modifier,
    cancelText: String? = null,
    onCancel: (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .height(4.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stageText,
                modifier = Modifier.weight(1f),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (cancelText != null && onCancel != null) {
                TextActionButton(text = cancelText, onClick = onCancel)
            }
        }
    }
}

/** Short error line, optional small technical detail and a "Tekrar dene" text action. */
@Composable
internal fun SignInErrorBlock(
    message: String,
    retryText: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    secondary: String? = null,
    retryEnabled: Boolean = true,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = message,
            modifier = Modifier.padding(horizontal = 4.dp),
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.error,
        )
        if (!detail.isNullOrEmpty()) {
            Text(
                text = detail,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .padding(top = 2.dp),
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!secondary.isNullOrEmpty()) {
            SignInFineText(
                text = secondary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
            )
        }
        TextActionButton(text = retryText, onClick = onRetry, enabled = retryEnabled)
    }
}

/** Localized Qobuz error message shared by the sign-in and browser screens. */
@Composable
internal fun qobuzErrorText(reason: QobuzSignInError): String = when (reason) {
    QobuzSignInError.TOKEN_REJECTED -> stringResource(R.string.signin_qobuz_error_rejected)
    QobuzSignInError.NETWORK -> stringResource(R.string.signin_qobuz_error_network)
    QobuzSignInError.STORE_FAILED -> stringResource(R.string.signin_qobuz_error_store)
}

/** Keeps the token field off screenshots and the recents thumbnail while sign-in is open. */
@Composable
internal fun SecureSignInScreen() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        if (window == null) {
            onDispose { }
        } else {
            val hadFlag =
                window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0
            if (!hadFlag) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            onDispose {
                if (!hadFlag) window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}

/** Keeps the system autofill service away from the credential fields of a sign-in screen. */
@Composable
internal fun DisableAutofill() {
    val view = LocalView.current
    DisposableEffect(view) {
        val previous = view.importantForAutofill
        view.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
        onDispose { view.importantForAutofill = previous }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
