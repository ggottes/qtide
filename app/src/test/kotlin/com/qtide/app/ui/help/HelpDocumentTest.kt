package com.qtide.app.ui.help

import com.qtide.app.ui.components.MarkdownBlock
import com.qtide.app.ui.components.MarkdownInline
import com.qtide.app.ui.components.MarkdownParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HelpDocumentTest {
    private val sample = """
        Intro before any topic.

        ## Server and connection

        Short intro line.

        ### Port busy
        - Close the other app.
        - Restart the server.

        ### Crash on start
        Paragraph with **bold** and `code`.

        ## Accounts

        ### Deezer sign-in
        - Use the web page.
    """.trimIndent()

    @Test
    fun `parses topics, intros and items`() {
        val topics = HelpDocument.parse(sample)
        assertEquals(2, topics.size)
        assertEquals("Server and connection", topics[0].title)
        assertEquals("Short intro line.", topics[0].intro)
        assertEquals(listOf("Port busy", "Crash on start"), topics[0].items.map { it.title })
        assertTrue(topics[0].items[0].body.contains("Restart the server."))
        assertEquals("Accounts", topics[1].title)
        assertEquals(listOf("Deezer sign-in"), topics[1].items.map { it.title })
    }

    @Test
    fun `search matches titles and bodies and expands topic title hits`() {
        val topics = HelpDocument.parse(sample)
        assertEquals(listOf("Port busy"), HelpDocument.search(topics, "port").map { it.item.title })
        assertEquals(listOf("Deezer sign-in"), HelpDocument.search(topics, "web page").map { it.item.title })
        assertEquals(2, HelpDocument.search(topics, "Server and connection").size)
        assertEquals(2, HelpDocument.search(topics, "Short intro").size)
        assertTrue(HelpDocument.search(topics, "  ").isEmpty())
        assertTrue(HelpDocument.search(topics, "zzzz").isEmpty())
    }

    @Test
    fun `markdown parser reads headings, bullets, paragraphs and inline spans`() {
        val blocks = MarkdownParser.parse(sample)
        val heading = blocks.filterIsInstance<MarkdownBlock.Heading>().first()
        assertEquals(2, heading.level)
        assertEquals("Server and connection", MarkdownParser.plain(heading.spans))

        val bullets = blocks.filterIsInstance<MarkdownBlock.Bullet>()
        assertEquals(3, bullets.size)
        assertEquals(0, bullets[0].depth)

        val paragraph = blocks.last { it is MarkdownBlock.Paragraph }.spans
        assertTrue(paragraph.any { it is MarkdownInline.Bold && it.text == "bold" })
        assertTrue(paragraph.any { it is MarkdownInline.Code && it.text == "code" })
    }

    @Test
    fun `bundled help files parse and contain no legacy instructions`() {
        for (name in listOf("help_en.md", "help_tr.md")) {
            val markdown = java.io.File("src/main/res/raw/$name").readText(Charsets.UTF_8)
            val topics = HelpDocument.parse(markdown)
            assertTrue("$name should have topics", topics.size >= 5)
            assertTrue("$name should have items", topics.sumOf { it.items.size } >= 15)
            val legacyWords = listOf(
                "qobuz" + ".html",
                "deezer" + ".html",
                "tidal" + ".html",
                "github" + ".io",
                "." + "zip",
                "zip " + "module",
                "Connections tab",
                "Bağlantılar sekmesi",
                "Show onboarding again",
                "Onboarding'i yeniden göster",
            )
            for (legacy in legacyWords) {
                assertTrue("$name must not mention $legacy", !markdown.contains(legacy, ignoreCase = true))
            }
            assertTrue("$name should mention LastWave", markdown.contains("LastWave"))
            val expectedTopics = if (name == "help_tr.md") {
                listOf("Sunucu ve bağlantı", "Hesaplar", "Uygulamalar ve bağlantılar", "BitChord", "Gizlilik ve veriler")
            } else {
                listOf("Server and connection", "Accounts", "Apps and connections", "BitChord", "Privacy and data")
            }
            assertEquals(expectedTopics, topics.map { it.title })
            if (name == "help_tr.md") {
                assertTrue("TR help should say Eklentiler", markdown.contains("Eklentiler"))
            } else {
                assertTrue("EN help should say Add-ons", markdown.contains("Add-ons"))
            }
        }
    }

    @Test
    fun `search snippet centers on the hit and collapses whitespace`() {
        val text = "First line\n\nsecond line with the NEEDLE inside it and more words after that"
        val snippet = HelpDocument.snippet(text, "needle", radius = 12)
        assertTrue(snippet.contains("NEEDLE"))
        assertTrue(snippet.startsWith("…"))
        assertTrue(snippet.endsWith("…"))
        assertTrue(!snippet.contains("\n"))
        assertEquals("short text", HelpDocument.snippet("short   text", "zzz"))
    }

    @Test
    fun `inline links are only accepted for http urls`() {
        val spans = MarkdownParser.parseInline("See [docs](https://example.com/a) and [bad](ftp://x) and [nope](y)")
        val link = spans.filterIsInstance<MarkdownInline.Link>().single()
        assertEquals("docs", link.text)
        assertEquals("https://example.com/a", link.url)
        assertTrue(MarkdownParser.plain(spans).contains("[bad](ftp://x)"))
    }
}
