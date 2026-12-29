package com.famispace.app.ui.components

val LANGUAGE_OPTIONS_WITH_FLAGS = listOf(
    "all" to "🌍 All Languages",
    "en" to "🇬🇧 English",
    "id" to "🇮🇩 Bahasa Indonesia",
    "bilingual" to "🌐 Bilingual (EN + ID)",
    "es" to "🇪🇸 Español",
    "ar" to "🇸🇦 Arabic",
    "zh" to "🇨🇳 Mandarin",
    "ja" to "🇯🇵 Japanese",
    "ko" to "🇰🇷 Korean",
    "fr" to "🇫🇷 Français",
    "ms" to "🇲🇾 Bahasa Melayu",
    "hi" to "🇮🇳 Hindi"
)

val CULTURE_OPTIONS_WITH_FLAGS = listOf(
    "GLOBAL" to "🌍 Global Mix",
    "ID" to "🇮🇩 Indonesia",
    "MY_SG" to "🇲🇾 Malay & SG",
    "EA" to "🇯🇵 East Asia",
    "MENA" to "🇸🇦 Middle East",
    "LATAM" to "🇪🇸 Latin America",
    "EU" to "🇪🇺 Europe",
    "SA" to "🇮🇳 South Asia"
)

fun parseMultiSelection(raw: String?, defaultCode: String, ignoreCase: Boolean = true): Set<String> {
    val parts = raw.orEmpty()
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { if (ignoreCase) it.lowercase() else it }
        .toSet()
    val normDefault = if (ignoreCase) defaultCode.lowercase() else defaultCode
    return if (parts.isEmpty()) setOf(normDefault) else parts
}

fun isMultiOptionSelected(raw: String?, code: String, defaultCode: String, ignoreCase: Boolean = true): Boolean {
    val selected = parseMultiSelection(raw, defaultCode, ignoreCase)
    val normCode = if (ignoreCase) code.lowercase() else code
    return normCode in selected
}

fun toggleMultiSelection(raw: String?, code: String, defaultCode: String, ignoreCase: Boolean = true): String {
    val normDefault = if (ignoreCase) defaultCode.lowercase() else defaultCode
    val normCode = if (ignoreCase) code.lowercase() else code
    if (normCode == normDefault) return defaultCode

    val current = parseMultiSelection(raw, defaultCode, ignoreCase).toMutableSet()
    current.remove(normDefault)
    if (!current.add(normCode)) {
        current.remove(normCode)
    }
    return if (current.isEmpty()) defaultCode else current.joinToString(",")
}
