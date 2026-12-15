package com.example.data

import com.example.model.ChannelGroup
import com.example.model.SportsChannel

object M3uPlaylistParser {

    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")

    fun parse(content: String): List<SportsChannel> {
        val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val result = mutableListOf<SportsChannel>()

        var pendingName: String? = null
        var pendingId: String? = null
        var pendingGroup: String? = null

        for (line in lines) {
            when {
                line.startsWith("#EXTM3U", ignoreCase = true) -> Unit
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    val commaIndex = line.indexOf(',')
                    val headerPart = if (commaIndex >= 0) line.substring(0, commaIndex) else line
                    val namePart = if (commaIndex >= 0) line.substring(commaIndex + 1).trim() else ""
                    val attrs = attrRegex.findAll(headerPart)
                        .associate { it.groupValues[1].lowercase() to it.groupValues[2] }

                    pendingName = namePart.ifBlank { attrs["tvg-name"] ?: "قناة مباشرة" }
                    pendingId = attrs["tvg-id"]?.takeIf { it.isNotBlank() }
                    pendingGroup = attrs["group-title"]?.takeIf { it.isNotBlank() }
                }
                line.startsWith("#EXTURL:PENDING", ignoreCase = true) -> {
                    val name = pendingName
                    if (!name.isNullOrBlank()) {
                        result += buildChannel(
                            id = pendingId ?: slugify(name, result.size),
                            name = name,
                            rawGroup = pendingGroup,
                            url = null,
                        )
                    }
                    pendingName = null
                    pendingId = null
                    pendingGroup = null
                }
                line.startsWith("#") -> Unit
                else -> {
                    val url = line.takeIf {
                        it.startsWith("http://", ignoreCase = true) ||
                            it.startsWith("https://", ignoreCase = true)
                    }
                    if (pendingName != null || url != null) {
                        val name = pendingName ?: url?.substringAfterLast('/')?.substringBefore('?') ?: "قناة مباشرة"
                        result += buildChannel(
                            id = pendingId ?: slugify(name, result.size),
                            name = name,
                            rawGroup = pendingGroup,
                            url = url,
                        )
                    }
                    pendingName = null
                    pendingId = null
                    pendingGroup = null
                }
            }
        }

        pendingName?.let { name ->
            result += buildChannel(
                id = pendingId ?: slugify(name, result.size),
                name = name,
                rawGroup = pendingGroup,
                url = null,
            )
        }

        return result
    }

    private fun buildChannel(
        id: String,
        name: String,
        rawGroup: String?,
        url: String?,
    ): SportsChannel {
        val group = classifyGroup(rawGroup, name)
        return SportsChannel(
            id = id,
            name = name,
            group = group,
            groupLabel = rawGroup ?: group.displayName,
            streamUrl = url,
        )
    }

    private fun classifyGroup(rawGroup: String?, name: String): ChannelGroup {
        val haystack = "${rawGroup.orEmpty()} $name".lowercase()
        return if ("sport" in haystack || "bein" in haystack || "premier" in haystack) {
            ChannelGroup.SPORT
        } else {
            ChannelGroup.OTHER
        }
    }

    private fun slugify(name: String, index: Int): String {
        val cleaned = name.lowercase()
            .replace(Regex("[^a-z0-9\\u0600-\\u06FF]+"), "_")
            .trim('_')
        return if (cleaned.isNotBlank()) "${cleaned}_$index" else "ch_$index"
    }
}
