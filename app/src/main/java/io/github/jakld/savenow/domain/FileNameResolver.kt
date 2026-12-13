package io.github.jakld.savenow.domain

/**
 * Pure naming logic: sanitizes incoming display names and resolves conflicts with
 * existing files by appending " (1)", " (2)", ... before the extension.
 */
object FileNameResolver {

    const val FALLBACK_NAME = "file"
    private const val MAX_NAME_LENGTH = 255

    // Characters that are invalid on FAT/exFAT (SD cards) or have meaning in paths.
    private val INVALID_CHARS = Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]")
    private val SUFFIX_PATTERN = Regex("^(.*) \\((\\d+)\\)$")

    /** Makes a display name safe to use as a file name. */
    fun sanitize(name: String?): String {
        val cleaned = name.orEmpty()
            .replace(INVALID_CHARS, "_")
            .trim()
            .trimEnd('.')
            .trim()
        if (cleaned.isEmpty() || cleaned.all { it == '_' || it == '.' }) return FALLBACK_NAME
        return truncate(cleaned)
    }

    /**
     * Returns [desired] if it is free, otherwise the first free "base (n).ext".
     * Comparison is case-insensitive because most storage backends (FAT, sdcardfs) are.
     */
    fun resolveUnique(desired: String, existingNames: Set<String>): String {
        val taken = existingNames.mapTo(HashSet()) { it.lowercase() }
        return resolveUnique(desired) { it.lowercase() in taken }
    }

    fun resolveUnique(desired: String, exists: (String) -> Boolean): String {
        if (!exists(desired)) return desired
        val (base, ext) = splitExtension(desired)
        // "photo (2).jpg" already exists -> continue counting from "photo", not "photo (2) (1)".
        val root = SUFFIX_PATTERN.matchEntire(base)?.groupValues?.get(1) ?: base
        var n = 1
        while (true) {
            val candidate = withSuffix(root, " ($n)", ext)
            if (!exists(candidate)) return candidate
            n++
        }
    }

    /**
     * Splits "name.ext" into ("name", ".ext"). Dotfiles like ".bashrc" have no extension.
     * Compound archive extensions (".tar.gz" etc.) are kept together.
     */
    fun splitExtension(name: String): Pair<String, String> {
        val lower = name.lowercase()
        for (compound in COMPOUND_EXTENSIONS) {
            if (lower.endsWith(compound) && lower.length > compound.length) {
                val cut = name.length - compound.length
                return name.substring(0, cut) to name.substring(cut)
            }
        }
        val dot = name.lastIndexOf('.')
        if (dot <= 0 || dot == name.length - 1) return name to ""
        return name.substring(0, dot) to name.substring(dot)
    }

    private val COMPOUND_EXTENSIONS = listOf(".tar.gz", ".tar.bz2", ".tar.xz", ".tar.zst")

    /** "root" + suffix + ext, shortening only the root so the counter never gets cut off. */
    private fun withSuffix(root: String, suffix: String, ext: String): String {
        val safeExt = if (ext.length < MAX_NAME_LENGTH / 2) ext else ""
        val room = MAX_NAME_LENGTH - suffix.length - safeExt.length
        return root.take(room) + suffix + safeExt
    }

    private fun truncate(name: String): String {
        if (name.length <= MAX_NAME_LENGTH) return name
        val (base, ext) = splitExtension(name)
        return truncate(base, ext)
    }

    private fun truncate(base: String, ext: String): String {
        val full = base + ext
        if (full.length <= MAX_NAME_LENGTH) return full
        val safeExt = if (ext.length < MAX_NAME_LENGTH / 2) ext else ""
        return base.take(MAX_NAME_LENGTH - safeExt.length) + safeExt
    }
}
