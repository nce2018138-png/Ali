package com.example

import com.example.data.M3uPlaylistParser
import com.example.data.YallaShootScraper
import com.example.model.ChannelGroup
import com.example.model.MatchStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun parseM3uPlaylist_preservesExactOrderAndChannelNames() {
        val m3u = """
            #EXTM3U
            #EXTINF:-1 tvg-id="premier_sports" tvg-name="Premier Sports" group-title="Sport",Premier Sports
            http://edge01.cdn.omxx.net/live/en/uk/unit/premier_sports/tracks-v1a1/mono.ts.m3u8
            #EXTINF:-1 tvg-id="bein1" tvg-name="beIN SPORTS 1" group-title="Sport",beIN SPORTS 1
            http://edge02.cdn.omxx.net/live/ar/qa/bein/bein_sports_fhd/tracks-v1a1/mono.ts.m3u8
            #EXTINF:-1 tvg-id="bein2" tvg-name="beIN SPORTS 2" group-title="Sport",beIN SPORTS 2
            http://edge02.cdn.omxx.net/live/ar/qa/bein/bein_sport_2_fhd/tracks-v1a1/mono.ts.m3u8
        """.trimIndent()

        val channels = M3uPlaylistParser.parse(m3u)
        assertEquals(3, channels.size)
        assertEquals(listOf("Premier Sports", "beIN SPORTS 1", "beIN SPORTS 2"), channels.map { it.name })
        assertTrue(channels.all { it.group == ChannelGroup.SPORT && it.hasPlayableStream })
        assertTrue(channels.all { it.streamFormatBadge == "HLS m3u8" })
    }

    @Test
    fun parseYallaShootHtml_extractsLiveAndUpcomingMatches() {
        val html = """
            <div class="tournament-block">
              <div class="tournament-header"><h2 class="league-name">دوري أبطال أوروبا</h2></div>
              <div class="match-card" data-match-id="101">
                <span class="time">22:00</span>
                <span class="status live">مباشر</span>
                <div class="team home"><span class="team-name">ريال مدريد</span></div>
                <div class="score-box"><span class="score-home">2</span>-<span class="score-away">1</span></div>
                <div class="team away"><span class="team-name">برشلونة</span></div>
                <span class="channel">القناة: beIN SPORTS 1</span>
              </div>
              <div class="match-card" data-match-id="102">
                <span class="time">23:30</span>
                <span class="status">لم تبدأ</span>
                <div class="team home"><span class="team-name">ليفربول</span></div>
                <div class="team away"><span class="team-name">أرسنال</span></div>
                <span class="channel">القناة: beIN SPORTS 2</span>
              </div>
            </div>
        """.trimIndent()

        val matches = YallaShootScraper().parseMatchesHtml(html, "https://www.yallashoot.com")
        assertEquals(2, matches.size)
        assertEquals(MatchStatus.LIVE, matches[0].status)
        assertEquals("ريال مدريد", matches[0].homeTeam.name)
        assertEquals(2, matches[0].homeScore)
        assertEquals(1, matches[0].awayScore)
        assertEquals("beIN SPORTS 1", matches[0].channelName)
        assertEquals(MatchStatus.UPCOMING, matches[1].status)
    }
}
