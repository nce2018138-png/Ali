package com.example.data

import com.example.model.FootballMatch
import com.example.model.MatchStatus
import com.example.model.StreamSource
import com.example.model.TeamInfo
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

sealed interface YallaShootFetchResult {
    data class Success(
        val matches: List<FootballMatch>,
        val sourceUrl: String,
    ) : YallaShootFetchResult

    data class EmptyOrUnrecognized(
        val sourceUrl: String,
    ) : YallaShootFetchResult

    data class Error(
        val sourceUrl: String,
        val reason: String,
        val isProtected: Boolean = false,
    ) : YallaShootFetchResult
}

class YallaShootScraper(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build(),
) {

    private val m3u8Regex = Regex("""https?://[^\s"'<>]+\.m3u8[^\s"'<>]*""", RegexOption.IGNORE_CASE)

    suspend fun fetchMatches(sourceUrl: String): YallaShootFetchResult = withContext(Dispatchers.IO) {
        val normalized = normalizeHttpUrl(sourceUrl)
            ?: return@withContext YallaShootFetchResult.Error(
                sourceUrl = sourceUrl,
                reason = "رابط المصدر غير صالح. يجب أن يبدأ بـ http:// أو https://",
            )

        try {
            val request = Request.Builder()
                .url(normalized)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
                )
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "ar,en-US;q=0.9,en;q=0.8")
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.code == 403 || response.code == 503 || isProtectionChallenge(body)) {
                    return@withContext YallaShootFetchResult.Error(
                        sourceUrl = normalized,
                        reason = "الموقع محمي ببوابة تحقق (HTTP ${response.code}). يمكنك تجربة رابط بديل من إعدادات المصدر.",
                        isProtected = true,
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext YallaShootFetchResult.Error(
                        sourceUrl = normalized,
                        reason = "تعذر الاتصال بالمصدر (رمز الاستجابة ${response.code}).",
                    )
                }

                val parsed = parseMatchesHtml(body, normalized)
                if (parsed.isEmpty()) {
                    YallaShootFetchResult.EmptyOrUnrecognized(normalized)
                } else {
                    YallaShootFetchResult.Success(parsed, normalized)
                }
            }
        } catch (e: Exception) {
            YallaShootFetchResult.Error(
                sourceUrl = normalized,
                reason = e.localizedMessage ?: "تعذر الوصول إلى موقع يلا شوت.",
            )
        }
    }

    suspend fun fetchRemotePlaylist(playlistUrl: String): Result<String> = withContext(Dispatchers.IO) {
        val normalized = normalizeHttpUrl(playlistUrl)
            ?: return@withContext Result.failure(IllegalArgumentException("رابط القائمة غير صالح"))

        try {
            val request = Request.Builder()
                .url(normalized)
                .header("User-Agent", "KoraLive/1.0 (Android)")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${response.code}"))
                }
                val text = response.body?.string().orEmpty()
                if (text.isBlank()) {
                    Result.failure(IllegalStateException("ملف القائمة فارغ"))
                } else {
                    Result.success(text)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseMatchesHtml(html: String, baseUrl: String): List<FootballMatch> {
        val doc = Jsoup.parse(html, baseUrl)
        val cards = doc.select(
            ".AY_Match, .match-card, .match-item, .albaplayer_match, .match-box, div[data-match-id]",
        )
        if (cards.isEmpty()) return emptyList()

        return cards.mapIndexedNotNull { index, element ->
            parseSingleCard(element, index)
        }.distinctBy { "${it.homeTeam.name}_${it.awayTeam.name}_${it.timeOrMinute}" }
    }

    private fun parseSingleCard(el: Element, index: Int): FootballMatch? {
        val homeName = firstNonBlankText(
            el,
            listOf(
                ".TM1 .TM_Name",
                ".team.home .team-name",
                ".home-team .team-name",
                ".home-team",
                ".team-a",
                ".right-team .name",
            ),
        )
        val awayName = firstNonBlankText(
            el,
            listOf(
                ".TM2 .TM_Name",
                ".team.away .team-name",
                ".away-team .team-name",
                ".away-team",
                ".team-b",
                ".left-team .name",
            ),
        )

        if (homeName.isBlank() || awayName.isBlank()) return null

        val league = firstNonBlankText(
            el,
            listOf(".league-name", ".MT_League", ".championship", ".cup-name"),
        ).ifBlank {
            el.parents().firstOrNull { parent ->
                parent.selectFirst(".league-name, .tournament-header h2, h2.title") != null
            }?.selectFirst(".league-name, .tournament-header h2, h2.title")?.text().orEmpty()
        }.ifBlank { "مباراة اليوم" }

        val statusText = firstNonBlankText(
            el,
            listOf(".MT_Stat", ".status", ".match-status", ".badge-status"),
        )
        val timeText = firstNonBlankText(
            el,
            listOf(".MT_Time", ".time", ".match-time", ".date"),
        )

        val (homeScore, awayScore) = extractScores(el)
        val status = classifyStatus(el, statusText, timeText, homeScore, awayScore)

        val channelRaw = firstNonBlankText(
            el,
            listOf(".MT_Channel", ".channel", ".tv-channel", ".match-meta .channel"),
        ).replace("القناة:", "").trim().ifBlank { "بث يلا شوت" }

        val matchPageUrl = el.selectFirst("a[href]")?.absUrl("href")?.takeIf { it.isNotBlank() }
        val inlineM3u8 = m3u8Regex.find(el.outerHtml())?.value
        val streams = if (inlineM3u8 != null) {
            listOf(StreamSource("بث مباشر m3u8", inlineM3u8))
        } else {
            emptyList()
        }

        val idSuffix = el.attr("data-match-id").ifBlank { index.toString() }

        return FootballMatch(
            id = "ys_${idSuffix}_${homeName.hashCode()}",
            league = league,
            homeTeam = TeamInfo(
                name = homeName,
                shortCode = buildShortCode(homeName),
                accentHex = pickAccentHex(homeName),
            ),
            awayTeam = TeamInfo(
                name = awayName,
                shortCode = buildShortCode(awayName),
                accentHex = pickAccentHex(awayName),
            ),
            homeScore = homeScore,
            awayScore = awayScore,
            status = status,
            timeOrMinute = when {
                status == MatchStatus.LIVE && statusText.isNotBlank() -> statusText
                status == MatchStatus.FINISHED -> "انتهت"
                timeText.isNotBlank() -> timeText
                statusText.isNotBlank() -> statusText
                else -> "اليوم"
            },
            stadium = "مباشر",
            channelName = channelRaw,
            streams = streams,
            isFromYallaShoot = true,
            externalPageUrl = matchPageUrl,
        )
    }

    private fun extractScores(el: Element): Pair<Int?, Int?> {
        val homeRaw = firstNonBlankText(el, listOf(".score-home", ".RS-A", ".goal-home"))
        val awayRaw = firstNonBlankText(el, listOf(".score-away", ".RS-B", ".goal-away"))
        val h = homeRaw.toIntOrNull()
        val a = awayRaw.toIntOrNull()
        if (h != null && a != null) return h to a

        val combined = firstNonBlankText(el, listOf(".MT_Result", ".score-box", ".result"))
        val nums = Regex("""\d+""").findAll(combined).mapNotNull { it.value.toIntOrNull() }.toList()
        return if (nums.size >= 2) nums[0] to nums[1] else null to null
    }

    private fun classifyStatus(
        el: Element,
        statusText: String,
        timeText: String,
        homeScore: Int?,
        awayScore: Int?,
    ): MatchStatus {
        val combined = "${el.className()} $statusText $timeText".lowercase()
        return when {
            "live" in combined || "مباشر" in combined || "جاري" in combined || "الآن" in combined ||
                el.selectFirst(".live, .status.live") != null -> MatchStatus.LIVE
            "انتهت" in combined || "finished" in combined || "نهاية" in combined ||
                "ft" in combined || "end" in combined -> MatchStatus.FINISHED
            homeScore != null && awayScore != null -> MatchStatus.FINISHED
            else -> MatchStatus.UPCOMING
        }
    }

    private fun firstNonBlankText(root: Element, selectors: List<String>): String {
        for (selector in selectors) {
            val text = root.selectFirst(selector)?.text()?.trim()
            if (!text.isNullOrBlank()) return text
        }
        return ""
    }

    private fun isProtectionChallenge(html: String): Boolean {
        val sample = html.take(4096).lowercase()
        return "cf-browser-verification" in sample ||
            "just a moment" in sample ||
            "challenge-platform" in sample
    }

    private fun normalizeHttpUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return withScheme.takeIf {
            it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
        }
    }

    private fun buildShortCode(name: String): String {
        val clean = name.trim().replace("ال", "")
        return clean.take(3).uppercase().ifBlank { "FC" }
    }

    private fun pickAccentHex(name: String): Long {
        val palette = listOf(
            0xFF38BDF8L,
            0xFF00E676L,
            0xFFFACC15L,
            0xFFEF4444L,
            0xFFA855F7L,
            0xFFF97316L,
        )
        val idx = (name.hashCode() and 0x7FFFFFFF) % palette.size
        return palette[idx]
    }
}
