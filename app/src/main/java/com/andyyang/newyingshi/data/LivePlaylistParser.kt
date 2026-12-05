package com.andyyang.newyingshi.data

/** A live TV channel from an M3U playlist or a TXT source. */
data class LiveChannel(
    val name: String,
    val url: String,
    val group: String = ""
)

/**
 * Parses M3U (#EXTM3U / #EXTINF) and simple TXT channel lists.
 * Supported TXT line formats:
 *   "频道名,http://..."   /   "频道名#http://..."
 * M3U group is read from #EXTINF:-1,group-title="xxx",频道名.
 */
object LivePlaylistParser {
    fun parse(raw: String): List<LiveChannel> {
        val text = raw.replace("\r\n", "\n").trim()
        if (text.isEmpty()) return emptyList()
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        return if (lines.first().startsWith("#EXTM3U", ignoreCase = true)) {
            parseM3u(lines)
        } else {
            parseTxt(lines)
        }
    }

    private fun parseM3u(lines: List<String>): List<LiveChannel> {
        val result = mutableListOf<LiveChannel>()
        var pendingName = ""
        var pendingGroup = ""
        for (line in lines) {
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                val group = GROUP_REGEX.find(line)?.groupValues?.get(1).orEmpty()
                val name = line.substringAfterLast(',').trim()
                pendingGroup = group
                pendingName = name.ifBlank { "频道 ${result.size + 1}" }
            } else if (line.startsWith("#")) {
                continue
            } else if (line.contains("://")) {
                if (pendingName.isNotEmpty()) {
                    result.add(LiveChannel(pendingName, line, pendingGroup))
                    pendingName = ""
                    pendingGroup = ""
                }
            }
        }
        return result
    }

    private fun parseTxt(lines: List<String>): List<LiveChannel> {
        return lines.mapNotNull { line ->
            val sep = when {
                line.contains(',') -> ','
                line.contains('#') -> '#'
                else -> return@mapNotNull null
            }
            val parts = line.split(sep, limit = 2)
            if (parts.size == 2 && parts[1].trim().contains("://")) {
                LiveChannel(parts[0].trim(), parts[1].trim())
            } else null
        }
    }

    private val GROUP_REGEX = Regex("group-title=\"([^\"]*)\"", RegexOption.IGNORE_CASE)
}
