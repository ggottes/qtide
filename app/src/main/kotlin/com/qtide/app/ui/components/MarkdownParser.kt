package com.qtide.app.ui.components

/** Inline markdown span rendered by [MarkdownText]. */
sealed interface MarkdownInline {
    data class Text(val text: String) : MarkdownInline
    data class Bold(val text: String) : MarkdownInline
    data class Code(val text: String) : MarkdownInline
    data class Link(val text: String, val url: String) : MarkdownInline
}

/** One block of the small markdown subset used by the bundled help files. */
sealed interface MarkdownBlock {
    val spans: List<MarkdownInline>

    data class Heading(val level: Int, override val spans: List<MarkdownInline>) : MarkdownBlock
    data class Paragraph(override val spans: List<MarkdownInline>) : MarkdownBlock
    data class Bullet(val depth: Int, override val spans: List<MarkdownInline>) : MarkdownBlock
}

/**
 * Dependency-free parser for the help markdown subset: `#`–`####` headings, paragraphs,
 * `-`/`*` bullets (two spaces of indentation per nesting level), `**bold**`, `` `code` `` and
 * `[label](https://…)` links. Pure JVM so it can be unit tested.
 */
object MarkdownParser {
    private val HEADING = Regex("^(#{1,4})\\s+(.*)$")
    private val BULLET = Regex("^(\\s*)[-*]\\s+(.*)$")

    fun parse(markdown: String): List<MarkdownBlock> {
        val blocks = ArrayList<MarkdownBlock>()
        val paragraph = StringBuilder()
        fun flushParagraph() {
            if (paragraph.isNotEmpty()) {
                blocks += MarkdownBlock.Paragraph(parseInline(paragraph.toString()))
                paragraph.clear()
            }
        }
        for (rawLine in markdown.lines()) {
            val line = rawLine.trimEnd()
            if (line.isBlank()) {
                flushParagraph()
                continue
            }
            val heading = HEADING.matchEntire(line.trimStart())
            if (heading != null) {
                flushParagraph()
                blocks += MarkdownBlock.Heading(
                    level = heading.groupValues[1].length,
                    spans = parseInline(heading.groupValues[2].trim()),
                )
                continue
            }
            val bullet = BULLET.matchEntire(line)
            if (bullet != null) {
                flushParagraph()
                val indent = bullet.groupValues[1].replace("\t", "  ").length
                val depth = (indent / 2).coerceIn(0, 3)
                blocks += MarkdownBlock.Bullet(
                    depth = depth,
                    spans = parseInline(bullet.groupValues[2].trim()),
                )
                continue
            }
            if (paragraph.isNotEmpty()) paragraph.append(' ')
            paragraph.append(line.trim())
        }
        flushParagraph()
        return blocks
    }

    fun parseInline(text: String): List<MarkdownInline> {
        val spans = ArrayList<MarkdownInline>()
        val plain = StringBuilder()
        fun flush() {
            if (plain.isNotEmpty()) {
                spans += MarkdownInline.Text(plain.toString())
                plain.clear()
            }
        }
        var i = 0
        while (i < text.length) {
            when {
                text.startsWith("**", i) -> {
                    val end = text.indexOf("**", i + 2)
                    if (end > i + 2) {
                        flush()
                        spans += MarkdownInline.Bold(text.substring(i + 2, end))
                        i = end + 2
                    } else {
                        plain.append("**")
                        i += 2
                    }
                }
                text[i] == '`' -> {
                    val end = text.indexOf('`', i + 1)
                    if (end > i + 1) {
                        flush()
                        spans += MarkdownInline.Code(text.substring(i + 1, end))
                        i = end + 1
                    } else {
                        plain.append('`')
                        i++
                    }
                }
                text[i] == '[' -> {
                    val close = text.indexOf("](", i + 1)
                    val end = if (close > i + 1) text.indexOf(')', close + 2) else -1
                    val url = if (close > i + 1 && end > close + 2) {
                        text.substring(close + 2, end).trim()
                    } else {
                        ""
                    }
                    if (url.startsWith("https://") || url.startsWith("http://")) {
                        flush()
                        spans += MarkdownInline.Link(text.substring(i + 1, close), url)
                        i = end + 1
                    } else {
                        plain.append(text[i])
                        i++
                    }
                }
                else -> {
                    plain.append(text[i])
                    i++
                }
            }
        }
        flush()
        return spans
    }

    /** Flattened text of [spans], used for search and content descriptions. */
    fun plain(spans: List<MarkdownInline>): String = buildString {
        for (span in spans) {
            append(
                when (span) {
                    is MarkdownInline.Text -> span.text
                    is MarkdownInline.Bold -> span.text
                    is MarkdownInline.Code -> span.text
                    is MarkdownInline.Link -> span.text
                },
            )
        }
    }
}
