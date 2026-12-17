package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AlooshGradients
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.FloodlightCyan
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumBg
import com.example.ui.theme.TrophyGold

data class FeaturedPlayer(
    val id: String,
    val nameAr: String,
    val subtitleAr: String,
    @DrawableRes val imageRes: Int,
    val accentStart: Color,
    val accentEnd: Color,
)

val FEATURED_FOOTBALL_STARS = listOf(
    FeaturedPlayer(
        id = "bellingham",
        nameAr = "جود بيلينغهام",
        subtitleAr = "صانع ألعاب",
        imageRes = R.drawable.img_player_bellingham_1797495655242,
        accentStart = PitchEmerald,
        accentEnd = FloodlightCyan,
    ),
    FeaturedPlayer(
        id = "yamal",
        nameAr = "لامين يامال",
        subtitleAr = "جناح هجومي",
        imageRes = R.drawable.img_player_yamal_1797495655980,
        accentStart = AuroraViolet,
        accentEnd = FloodlightCyan,
    ),
    FeaturedPlayer(
        id = "mbappe",
        nameAr = "كليان مبابي",
        subtitleAr = "مهاجم سريع",
        imageRes = R.drawable.img_player_mbappe_1797495656453,
        accentStart = FloodlightCyan,
        accentEnd = PitchEmerald,
    ),
    FeaturedPlayer(
        id = "haaland",
        nameAr = "إيرلينغ هالاند",
        subtitleAr = "رأس حربة",
        imageRes = R.drawable.img_player_haaland_1797495655442,
        accentStart = Color(0xFF38BDF8),
        accentEnd = PitchEmerald,
    ),
    FeaturedPlayer(
        id = "kane",
        nameAr = "هاري كين",
        subtitleAr = "قناص أهداف",
        imageRes = R.drawable.img_player_kane_1797495655131,
        accentStart = TrophyGold,
        accentEnd = LiveCoral,
    ),
    FeaturedPlayer(
        id = "olise",
        nameAr = "مايكل أوليسي",
        subtitleAr = "مهاري",
        imageRes = R.drawable.img_player_olise_1797495655545,
        accentStart = AuroraViolet,
        accentEnd = PitchEmerald,
    ),
)

@Composable
fun StarPlayersShowcaseSection(
    title: String,
    cardWidth: Dp,
    cardHeight: Dp,
    onPlayerClick: (FeaturedPlayer) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedPlayerId by remember { mutableStateOf(FEATURED_FOOTBALL_STARS.first().id) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("star_players_showcase"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(AlooshGradients.PrimaryCtaSubtle),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = PitchEmerald,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, AlooshGradients.GlassHairlineBorder),
            ) {
                Text(
                    text = "${FEATURED_FOOTBALL_STARS.size} نجوم",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = FloodlightCyan,
                    modifier = Modifier
                        .background(FloodlightCyan.copy(alpha = 0.12f))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(FEATURED_FOOTBALL_STARS, key = { it.id }) { player ->
                val isSelected = player.id == selectedPlayerId
                StarPlayerPosterCard(
                    player = player,
                    isSelected = isSelected,
                    cardWidth = cardWidth,
                    cardHeight = cardHeight,
                    onClick = {
                        selectedPlayerId = player.id
                        onPlayerClick(player)
                    },
                )
            }
        }
    }
}

@Composable
private fun StarPlayerPosterCard(
    player: FeaturedPlayer,
    isSelected: Boolean,
    cardWidth: Dp,
    cardHeight: Dp,
    onClick: () -> Unit,
) {
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            player.accentStart.copy(alpha = if (isSelected) 0.95f else 0.55f),
            player.accentEnd.copy(alpha = if (isSelected) 0.90f else 0.35f),
        ),
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(if (isSelected) 1.8.dp else 1.dp, borderBrush),
        modifier = Modifier
            .width(cardWidth)
            .height(cardHeight)
            .then(
                if (isSelected) {
                    Modifier.shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(18.dp),
                        ambientColor = player.accentStart.copy(alpha = 0.40f),
                        spotColor = player.accentEnd.copy(alpha = 0.35f),
                    )
                } else {
                    Modifier
                },
            )
            .clip(RoundedCornerShape(18.dp))
            .testTag("star_player_card_${player.id}"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = player.imageRes),
                contentDescription = player.nameAr,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            // Bottom gradient scrim for crisp Arabic player name legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                StadiumBg.copy(alpha = 0.78f),
                                StadiumBg.copy(alpha = 0.96f),
                            ),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = player.accentStart.copy(alpha = 0.22f),
                ) {
                    Text(
                        text = player.subtitleAr,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = player.accentStart,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
                Text(
                    text = player.nameAr,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
