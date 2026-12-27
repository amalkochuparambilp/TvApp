package com.example.data.parser

import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelHistorySnapshot
import java.io.BufferedReader
import java.io.Reader

object M3uParser {

    private val attrRegex = Regex("""([a-zA-Z0-9\-_]+)="([^"]*)"""")
    private val resolutionRegex = Regex("""\b(2160p|4K|UHD|1080p|FHD|720p|HD|576p|480p|SD)\b""", RegexOption.IGNORE_CASE)
    private val parenResolutionRegex = Regex("""\(\s*(2160p|4K|UHD|1080p|FHD|720p|HD|576p|480p|SD)\s*\)""", RegexOption.IGNORE_CASE)
    private val geoRegex = Regex("""\[\s*Geo-blocked\s*]""", RegexOption.IGNORE_CASE)
    private val not247Regex = Regex("""\[\s*Not\s+24/7\s*]""", RegexOption.IGNORE_CASE)

    fun parse(
        reader: Reader,
        playlistId: Long,
        existingFavorites: Set<String> = emptySet(),
        existingHistory: Map<String, ChannelHistorySnapshot> = emptyMap(),
    ): Pair<List<ChannelEntity>, Int> {
        val buffered = reader as? BufferedReader ?: BufferedReader(reader, 32 * 1024)
        val channels = ArrayList<ChannelEntity>(4096)
        val seenUrls = HashSet<String>(4096)
        val categories = HashSet<String>()

        var pendingName = ""
        var pendingTvgId = ""
        var pendingLogo = ""
        var pendingGroup = "General"
        var pendingCountry = ""
        var pendingLanguage = ""
        var pendingUserAgent = ""
        var pendingReferrer = ""
        var hasPendingExtInf = false

        buffered.use { br ->
            var rawLine: String? = br.readLine()
            while (rawLine != null) {
                val line = rawLine.trim()
                if (line.isNotEmpty()) {
                    when {
                        line.startsWith("#EXTINF", ignoreCase = true) -> {
                            hasPendingExtInf = true
                            pendingTvgId = ""
                            pendingLogo = ""
                            pendingGroup = "General"
                            pendingCountry = ""
                            pendingLanguage = ""
                            pendingUserAgent = ""
                            pendingReferrer = ""

                            val commaIndex = findMetadataCommaIndex(line)
                            val metaPart = if (commaIndex >= 0) line.substring(0, commaIndex) else line
                            val displayPart = if (commaIndex >= 0) line.substring(commaIndex + 1).trim() else ""

                            var tvgName = ""
                            attrRegex.findAll(metaPart).forEach { match ->
                                val key = match.groupValues[1].lowercase()
                                val value = match.groupValues[2].trim()
                                when (key) {
                                    "tvg-id" -> pendingTvgId = value
                                    "tvg-name" -> tvgName = value
                                    "tvg-logo" -> pendingLogo = value
                                    "group-title" -> if (value.isNotBlank()) {
                                        pendingGroup = normalizeGroupTitle(value)
                                    }
                                    "tvg-country" -> pendingCountry = value
                                    "tvg-language" -> pendingLanguage = value
                                    "http-user-agent", "user-agent" -> pendingUserAgent = value
                                    "http-referrer", "http-referer" -> pendingReferrer = value
                                }
                            }
                            pendingName = displayPart.ifBlank { tvgName }.ifBlank { "Live Channel" }
                            if (pendingCountry.isBlank() && pendingTvgId.contains('.')) {
                                val suffix = pendingTvgId.substringAfterLast('.').substringBefore('@').uppercase()
                                if (suffix.length == 2 && suffix.all { it in 'A'..'Z' }) {
                                    pendingCountry = suffix
                                }
                            }
                        }

                        line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                            val opt = line.substringAfter(':').trim()
                            when {
                                opt.startsWith("http-user-agent=", ignoreCase = true) ->
                                    pendingUserAgent = opt.substringAfter('=').trim()
                                opt.startsWith("http-referrer=", ignoreCase = true) ->
                                    pendingReferrer = opt.substringAfter('=').trim()
                                opt.startsWith("http-referer=", ignoreCase = true) ->
                                    pendingReferrer = opt.substringAfter('=').trim()
                            }
                        }

                        line.startsWith("#") -> {
                            // Ignore other playlist directives
                        }

                        line.startsWith("http://", ignoreCase = true) ||
                            line.startsWith("https://", ignoreCase = true) ||
                            line.startsWith("rtmp://", ignoreCase = true) ||
                            line.startsWith("rtsp://", ignoreCase = true) -> {
                            if (seenUrls.add(line)) {
                                val rawTitle = if (hasPendingExtInf) pendingName else "Live Channel"
                                val isGeo = geoRegex.containsMatchIn(rawTitle)
                                val isNot247 = not247Regex.containsMatchIn(rawTitle)
                                val quality = extractQualityTag(rawTitle)
                                val cleanTitle = cleanDisplayName(rawTitle)
                                val group = pendingGroup.ifBlank { "General" }
                                val hist = existingHistory[line]

                                categories.add(group)
                                channels.add(
                                    ChannelEntity(
                                        playlistId = playlistId,
                                        tvgId = pendingTvgId,
                                        name = cleanTitle,
                                        logoUrl = pendingLogo,
                                        groupTitle = group,
                                        streamUrl = line,
                                        qualityTag = quality,
                                        isGeoBlocked = isGeo,
                                        isNot247 = isNot247,
                                        countryCode = pendingCountry,
                                        language = pendingLanguage,
                                        userAgent = pendingUserAgent,
                                        referrer = pendingReferrer,
                                        isFavorite = line in existingFavorites,
                                        lastWatchedAt = hist?.lastWatchedAt ?: 0L,
                                        watchCount = hist?.watchCount ?: 0,
                                    ),
                                )
                            }
                            hasPendingExtInf = false
                            pendingUserAgent = ""
                            pendingReferrer = ""
                        }
                    }
                }
                rawLine = br.readLine()
            }
        }

        return channels to categories.size
    }

    private fun findMetadataCommaIndex(line: String): Int {
        var inQuotes = false
        for (i in line.indices) {
            when (line[i]) {
                '"' -> inQuotes = !inQuotes
                ',' -> if (!inQuotes) return i
            }
        }
        return -1
    }

    private fun normalizeGroupTitle(raw: String): String {
        val primary = raw.substringBefore(';').trim()
        return if (primary.isEmpty() || primary.equals("Undefined", ignoreCase = true)) {
            "General"
        } else {
            primary.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }

    private fun extractQualityTag(rawName: String): String {
        val match = parenResolutionRegex.find(rawName) ?: resolutionRegex.find(rawName)
        return match?.groupValues?.getOrNull(1)?.uppercase() ?: ""
    }

    private fun cleanDisplayName(rawName: String): String {
        return rawName
            .replace(geoRegex, "")
            .replace(not247Regex, "")
            .replace(parenResolutionRegex, "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
            .ifBlank { rawName.trim() }
    }
}
