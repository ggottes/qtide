package com.qtide.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

/**
 * Renders the small markdown subset parsed by [MarkdownParser] with theme typography and
 * roles: headings (`#`–`####`), paragraphs, indented bullets, bold, inline code and links.
 * Links open through the platform handler (`LinkAnnotation.Url`).
 */
@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(markdown) { MarkdownParser.parse(markdown) }
    val typography = MaterialTheme.typography
    val scheme = MaterialTheme.colorScheme
    val codeStyle = SpanStyle(
        fontFamily = FontFamily.Monospace,
        background = scheme.surfaceContainerHighest,
    )
    val linkStyle = SpanStyle(color = scheme.primary, textDecoration = TextDecoration.Underline)
    val linkStyles = TextLinkStyles(style = linkStyle)

    fun AnnotatedString.Builder.appendSpans(spans: List<MarkdownInline>) {
        for (span in spans) {
            when (span) {
                is MarkdownInline.Text -> append(span.text)
                is MarkdownInline.Bold -> withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                    append(span.text)
                }
                is MarkdownInline.Code -> withStyle(codeStyle) { append(span.text) }
                is MarkdownInline.Link -> withLink(LinkAnnotation.Url(span.url, linkStyles)) {
                    withStyle(linkStyle) { append(span.text) }
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        blocks.forEachIndexed { index, block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> typography.headlineSmall
                        2 -> typography.titleLarge
                        3 -> typography.titleMedium
                        else -> typography.titleSmall
                    }
                    Text(
                        text = buildAnnotatedString { appendSpans(block.spans) },
                        style = style,
                        modifier = Modifier.padding(top = if (index == 0) 0.dp else 10.dp),
                    )
                }
                is MarkdownBlock.Paragraph -> Text(
                    text = buildAnnotatedString { appendSpans(block.spans) },
                    style = typography.bodyMedium,
                )
                is MarkdownBlock.Bullet -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = (block.depth * 16).dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "•",
                        style = typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    Text(
                        text = buildAnnotatedString { appendSpans(block.spans) },
                        style = typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
