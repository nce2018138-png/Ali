package com.example.model

enum class MatchStatus {
    LIVE,
    UPCOMING,
    FINISHED,
}

enum class MatchFilter {
    ALL,
    LIVE,
    UPCOMING,
    FINISHED,
}

data class TeamInfo(
    val name: String,
    val shortCode: String,
    val accentHex: Long,
)

data class StreamSource(
    val label: String,
    val url: String,
)

data class FootballMatch(
    val id: String,
    val league: String,
    val homeTeam: TeamInfo,
    val awayTeam: TeamInfo,
    val homeScore: Int?,
    val awayScore: Int?,
    val status: MatchStatus,
    val timeOrMinute: String,
    val stadium: String,
    val channelName: String,
    val streams: List<StreamSource>,
    val isCustom: Boolean = false,
    val isFromYallaShoot: Boolean = false,
    val externalPageUrl: String? = null,
)
