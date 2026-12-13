package io.github.jakld.savenow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FileNameResolverTest {

    private fun resolve(name: String, vararg existing: String) =
        FileNameResolver.resolveUnique(name, existing.toSet())

    @Test
    fun `free name is kept`() {
        assertEquals("photo.jpg", resolve("photo.jpg"))
        assertEquals("photo.jpg", resolve("photo.jpg", "other.jpg"))
    }

    @Test
    fun `conflict appends counter before extension`() {
        assertEquals("photo (1).jpg", resolve("photo.jpg", "photo.jpg"))
    }

    @Test
    fun `counter increments until a free name is found`() {
        assertEquals("photo (3).jpg", resolve("photo.jpg", "photo.jpg", "photo (1).jpg", "photo (2).jpg"))
    }

    @Test
    fun `gaps are filled with the lowest free number`() {
        assertEquals("photo (1).jpg", resolve("photo.jpg", "photo.jpg", "photo (2).jpg"))
    }

    @Test
    fun `name without extension`() {
        assertEquals("README (1)", resolve("README", "README"))
    }

    @Test
    fun `dotfile has no extension`() {
        assertEquals(".bashrc (1)", resolve(".bashrc", ".bashrc"))
    }

    @Test
    fun `only last extension is split for normal names`() {
        assertEquals("my.report.v2 (1).pdf", resolve("my.report.v2.pdf", "my.report.v2.pdf"))
    }

    @Test
    fun `compound archive extension is kept together`() {
        assertEquals("backup (1).tar.gz", resolve("backup.tar.gz", "backup.tar.gz"))
    }

    @Test
    fun `comparison is case insensitive`() {
        assertEquals("Photo (1).JPG", resolve("Photo.JPG", "photo.jpg"))
    }

    @Test
    fun `existing counter suffix is continued instead of nested`() {
        assertEquals("photo (2).jpg", resolve("photo (1).jpg", "photo (1).jpg", "photo.jpg"))
    }

    @Test
    fun `parentheses that are not a counter are left alone`() {
        assertEquals("Invoice (final) (1).pdf", resolve("Invoice (final).pdf", "Invoice (final).pdf"))
    }

    @Test
    fun `predicate overload works with many existing files`() {
        val existing = (0..999).map { if (it == 0) "a.txt" else "a ($it).txt" }.toSet()
        assertEquals("a (1000).txt", FileNameResolver.resolveUnique("a.txt") { it in existing })
    }

    @Test
    fun `sanitize replaces path separators and reserved characters`() {
        assertEquals("a_b_c_.txt", FileNameResolver.sanitize("a/b\\c?.txt"))
        assertEquals("Report_ Q1.pdf", FileNameResolver.sanitize("Report: Q1.pdf"))
    }

    @Test
    fun `sanitize falls back for empty or unusable names`() {
        assertEquals(FileNameResolver.FALLBACK_NAME, FileNameResolver.sanitize(null))
        assertEquals(FileNameResolver.FALLBACK_NAME, FileNameResolver.sanitize("   "))
        assertEquals(FileNameResolver.FALLBACK_NAME, FileNameResolver.sanitize(".."))
        assertEquals(FileNameResolver.FALLBACK_NAME, FileNameResolver.sanitize("/"))
    }

    @Test
    fun `sanitize trims trailing dots and whitespace`() {
        assertEquals("notes", FileNameResolver.sanitize("  notes. "))
    }

    @Test
    fun `very long names are truncated but keep the extension`() {
        val long = "x".repeat(400) + ".mp4"
        val sanitized = FileNameResolver.sanitize(long)
        assertEquals(255, sanitized.length)
        assertTrue(sanitized.endsWith(".mp4"))

        val resolved = FileNameResolver.resolveUnique(sanitized, setOf(sanitized))
        assertEquals(255, resolved.length)
        assertTrue(resolved.endsWith(" (1).mp4"))
    }

    @Test
    fun `splitExtension edge cases`() {
        assertEquals("file" to ".txt", FileNameResolver.splitExtension("file.txt"))
        assertEquals("file." to "", FileNameResolver.splitExtension("file."))
        assertEquals(".env" to "", FileNameResolver.splitExtension(".env"))
        assertEquals(".tar" to ".gz", FileNameResolver.splitExtension(".tar.gz"))
    }
}
