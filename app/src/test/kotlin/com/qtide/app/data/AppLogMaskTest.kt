package com.qtide.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class AppLogMaskTest {

    private val pathKey = "0123456789abcdef0123456789abcdef"

    @Test
    fun masksAudioTokens() {
        val token = "A".repeat(32)
        val masked = LogMasker.mask("GET /$pathKey/audio/$token 206 1024 3", listOf(pathKey))
        assertEquals("GET /***/audio/*** 206 1024 3", masked)
        assertFalse(masked.contains(token))
        assertFalse(masked.contains(pathKey))
    }

    @Test
    fun masksQueryAndJsonSecrets() {
        val cases = mapOf(
            "search?q=test&token=abc123secret" to "token=***",
            "arl=supersecretarlvalue&x=1" to "arl=***",
            "password=hunter2pass&email=a@b.c" to "password=***",
            "refresh_token=refresher123" to "refresh_token=***",
            "access_token=access123" to "access_token=***",
            "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.payload.sig" to "Authorization: ***",
            """{"token":"tok-123456","user":"x"}""" to "\"token\":\"***\"",
            """{"password": "p@ssword1"}""" to "\"password\": \"***\"",
        )
        for ((input, expectedPart) in cases) {
            val out = LogMasker.mask(input)
            assertTrue("expected [$expectedPart] in [$out] for [$input]", out.contains(expectedPart))
        }
        val secrets = listOf("abc123secret", "supersecretarlvalue", "hunter2pass", "refresher123", "access123", "eyJhbGciOiJIUzI1NiJ9.payload.sig", "tok-123456", "p@ssword1")
        for (secret in secrets) {
            assertFalse("leaked $secret", LogMasker.mask(cases.keys.first { it.contains(secret) || secret in it }).contains(secret))
        }
    }

    @Test
    fun masksLiteralSecretsOnlyWhenLongEnough() {
        val out = LogMasker.mask("url=http://127.0.0.1:8765/$pathKey/deezer key=abc", listOf(pathKey, "abc"))
        assertEquals("url=http://127.0.0.1:8765/***/deezer key=abc", out)
    }

    @Test
    fun logEntryMasksOnInsertAndRegistersLiterals() {
        val log = AppLog(maxEntries = 10, now = { 0L }, file = null, fileEnabled = { false }, fileExecutor = Runnable::run)
        log.addLiteralSecret(pathKey)
        log.addLiteralSecret("MyRefreshTokenValue123")
        log.info("http", "GET /$pathKey/deezer/search?q=hello&token=querysecret99 200 0 5")
        log.warn("auth", "refresh=MyRefreshTokenValue123")
        val lines = log.snapshot().map { it.message }
        assertEquals("GET /***/deezer/search?q=hello&token=*** 200 0 5", lines[0])
        assertEquals("refresh=***", lines[1])
        assertTrue(log.formatAll().contains(" I http "))
        assertTrue(log.formatAll().contains(" W auth "))
    }

    @Test
    fun ringBufferKeepsNewestEntriesOnly() {
        var t = 1_000L
        val log = AppLog(maxEntries = 5, now = { t++ }, file = null, fileEnabled = { false }, fileExecutor = Runnable::run)
        for (i in 1..12) log.info("t", "line-$i")
        val snap = log.snapshot()
        assertEquals(5, snap.size)
        assertEquals(listOf("line-8", "line-9", "line-10", "line-11", "line-12"), snap.map { it.message })
        assertEquals(5, log.entries.value.size)
        assertEquals(listOf("line-11", "line-12"), log.tail(2).map { it.message })
        log.clear()
        assertTrue(log.snapshot().isEmpty())
        assertTrue(log.entries.value.isEmpty())
    }

    @Test
    fun fileSinkWritesOnlyWhenEnabledAndRotatesAtOneMb() {
        val dir = Files.createTempDirectory("qtide-log-test").toFile()
        val file = File(dir, "logs/qtide.log")
        var enabled = false
        val log = AppLog(maxEntries = 50, now = { 0L }, file = file, fileEnabled = { enabled }, fileExecutor = Runnable::run)
        log.info("t", "first")
        assertFalse(file.exists())

        enabled = true
        log.info("t", "second")
        assertTrue(file.isFile)
        assertTrue(file.readText().contains("second"))
        assertFalse(file.readText().contains("first"))

        // Grow the file past the 1 MB rotation threshold, then write one more line.
        file.writeText("x".repeat(AppLog.MAX_FILE_BYTES.toInt()))
        log.info("t", "after-rotate")
        val rotated = File(file.parentFile, "qtide.log.1")
        assertTrue("current file should rotate to .1", rotated.isFile)
        assertEquals(AppLog.MAX_FILE_BYTES, rotated.length())
        assertTrue(file.readText().contains("after-rotate"))
        assertTrue(LogMasker.mask("password=secretvalue1").contains("password=***"))
        dir.deleteRecursively()
    }
}
