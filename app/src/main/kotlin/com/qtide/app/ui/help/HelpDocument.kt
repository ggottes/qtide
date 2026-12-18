package com.qtide.app.ui.help

import com.qtide.app.ui.components.MarkdownParser

/** One expandable entry inside a help topic: `### Title` plus its raw markdown body. */
data class HelpItem(val title: String, val body: String) {
    /** Searchable plain text of the title and body. */
    val plainText: String by lazy {
        buildString {
            append(title)
            append(' ')
            for (block in MarkdownParser.parse(body)) {
                append(MarkdownParser.plain(block.spans))
                append(' ')
            }
        }
    }
}

/** A `## Title` help topic with an optional intro and its entries. */
data class HelpTopic(val title: String, val intro: String, val items: List<HelpItem>)

/** A search hit: the item and the title of the topic it belongs to. */
data class HelpMatch(val topicTitle: String, val item: HelpItem)

/**
 * Splits the bundled help markdown into topics (`## `), entries (`### `) and intro text, and
 * filters entries for the search field. Pure JVM so it can be unit tested.
 */
object HelpDocument {
    fun parse(markdown: String): List<HelpTopic> {
        val topics = ArrayList<HelpTopic>()
        var topicTitle: String? = null
        val intro = StringBuilder()
        val items = ArrayList<HelpItem>()
        var itemTitle: String? = null
        val itemBody = StringBuilder()

        fun flushItem() {
            val title = itemTitle ?: return
            items += HelpItem(title, itemBody.toString().trim())
            itemTitle = null
            itemBody.clear()
        }
        fun flushTopic() {
            flushItem()
            val title = topicTitle ?: return
            topics += HelpTopic(title, intro.toString().trim(), items.toList())
            topicTitle = null
            intro.clear()
            items.clear()
        }

        for (raw in markdown.lines()) {
            val line = raw.trimEnd()
            when {
                line.startsWith("## ") -> {
                    flushTopic()
                    topicTitle = line.removePrefix("## ").trim()
                }
                line.startsWith("### ") && topicTitle != null -> {
                    flushItem()
                    itemTitle = line.removePrefix("### ").trim()
                }
                itemTitle != null -> itemBody.appendLine(line)
                topicTitle != null -> intro.appendLine(line)
            }
        }
        flushTopic()
        return topics
    }

    /**
     * Entries whose title/body contains [query]; a hit in the topic title or its intro
     * returns all entries of that topic.
     */
    fun search(topics: List<HelpTopic>, query: String): List<HelpMatch> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return topics.flatMap { topic ->
            val introHit = topic.intro.isNotBlank() && plain(topic.intro).contains(q, ignoreCase = true)
            if (topic.title.contains(q, ignoreCase = true) || introHit) {
                topic.items.map { HelpMatch(topic.title, it) }
            } else {
                topic.items
                    .filter { it.plainText.contains(q, ignoreCase = true) }
                    .map { HelpMatch(topic.title, it) }
            }
        }
    }

    private fun plain(markdown: String): String = buildString {
        for (block in MarkdownParser.parse(markdown)) {
            append(MarkdownParser.plain(block.spans))
            append(' ')
        }
    }
}
