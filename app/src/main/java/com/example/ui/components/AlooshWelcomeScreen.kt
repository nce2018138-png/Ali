package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AlooshGradients
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.FloodlightCyan
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumBg
import com.example.ui.theme.TrophyGold

private const val INSTAGRAM_URL = "https://www.instagram.com/it.aloosh"
private const val TELEGRAM_URL = "https://t.me/aloosh_jm"

@Composable
fun InstagramBrandIcon(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val corner = w * 0.28f
        val strokeWidth = w * 0.09f

        val instaBrush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFFEDA75),
                Color(0xFFFA7E1E),
                Color(0xFFD62976),
                Color(0xFF962FBF),
                Color(0xFF4F5BD5),
            ),
            start = Offset(0f, h),
            end = Offset(w, 0f),
        )

        drawRoundRect(
            brush = instaBrush,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(corner, corner),
        )

        val inset = w * 0.17f
        val innerSize = w - inset * 2f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(inset, inset),
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(innerSize * 0.27f, innerSize * 0.27f),
            style = Stroke(width = strokeWidth),
        )

        drawCircle(
            color = Color.White,
            radius = w * 0.165f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = Stroke(width = strokeWidth),
        )

        drawCircle(
            color = Color.White,
            radius = w * 0.055f,
            center = Offset(w * 0.71f, h * 0.29f),
        )
    }
}

@Composable
fun TelegramBrandIcon(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF38BDF8), Color(0xFF229ED9)),
            ),
            radius = w * 0.5f,
            center = Offset(w * 0.5f, h * 0.5f),
        )

        val planePath = Path().apply {
            moveTo(w * 0.22f, h * 0.50f)
            lineTo(w * 0.76f, h * 0.29f)
            lineTo(w * 0.65f, h * 0.74f)
            lineTo(w * 0.49f, h * 0.61f)
            lineTo(w * 0.40f, h * 0.69f)
            lineTo(w * 0.42f, h * 0.56f)
            lineTo(w * 0.67f, h * 0.37f)
            lineTo(w * 0.37f, h * 0.54f)
            close()
        }
        drawPath(
            path = planePath,
            color = Color.White,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeveloperSocialStrip(
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.Transparent,
            border = BorderStroke(
                1.dp,
                Brush.horizontalGradient(
                    listOf(
                        PitchEmerald.copy(alpha = 0.55f),
                        FloodlightCyan.copy(alpha = 0.45f),
                    ),
                ),
            ),
            modifier = Modifier.testTag("developer_credit_badge"),
        ) {
            Row(
                modifier = Modifier
                    .background(AlooshGradients.PrimaryCtaSubtle)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = PitchEmerald,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(R.string.developer_credit),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
            }
        }

        // Instagram Pill
        Surface(
            onClick = { runCatching { uriHandler.openUri(INSTAGRAM_URL) } },
            shape = RoundedCornerShape(12.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, AlooshGradients.InstagramBorder),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("instagram_badge_button"),
        ) {
            Row(
                modifier = Modifier
                    .background(AlooshGradients.InstagramSurface)
                    .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                InstagramBrandIcon(size = if (compact) 16.dp else 18.dp)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "@${stringResource(R.string.instagram_handle)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFCE7F3),
                        maxLines = 1,
                    )
                }
            }
        }

        // Telegram Pill
        Surface(
            onClick = { runCatching { uriHandler.openUri(TELEGRAM_URL) } },
            shape = RoundedCornerShape(12.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, AlooshGradients.TelegramBorder),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("telegram_badge_button"),
        ) {
            Row(
                modifier = Modifier
                    .background(AlooshGradients.TelegramSurface)
                    .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TelegramBrandIcon(size = if (compact) 16.dp else 18.dp)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "@${stringResource(R.string.telegram_handle)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFE0F2FE),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun AlooshWelcomeScreen(
    channelsCount: Int,
    onEnterChannels: () -> Unit,
    onOpenCustomStream: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val pulseTransition = rememberInfiniteTransition(label = "welcomeLivePulse")
    val livePulseScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "liveDotScale",
    )
    val livePulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "liveDotAlpha",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StadiumBg),
    ) {
        // Full-bleed stadium backdrop with layered dark aurora gradient scrim
        Image(
            painter = painterResource(id = R.drawable.img_stadium_hero_1797083788460),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.36f),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            StadiumBg.copy(alpha = 0.72f),
                            Color(0xFF070D1D).copy(alpha = 0.86f),
                            StadiumBg.copy(alpha = 0.98f),
                        ),
                    ),
                )
                .drawBehind {
                    // Top-left emerald aurora bloom
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                PitchEmerald.copy(alpha = 0.22f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.20f, size.height * 0.14f),
                            radius = size.width * 0.78f,
                        ),
                    )
                    // Center-right violet broadcast bloom
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                AuroraViolet.copy(alpha = 0.20f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.32f),
                            radius = size.width * 0.75f,
                        ),
                    )
                    // Bottom cyan floodlight glow behind primary CTA
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                FloodlightCyan.copy(alpha = 0.15f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.50f, size.height * 0.88f),
                            radius = size.width * 0.72f,
                        ),
                    )
                },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Top Luminous Live Status Pill
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        Brush.horizontalGradient(
                            listOf(
                                PitchEmerald.copy(alpha = 0.75f),
                                FloodlightCyan.copy(alpha = 0.55f),
                            ),
                        ),
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .background(AlooshGradients.PrimaryCtaSubtle)
                            .padding(horizontal = 15.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .scale(livePulseScale)
                                    .alpha(livePulseAlpha)
                                    .background(PitchEmerald.copy(alpha = 0.45f), CircleShape),
                            )
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(PitchEmerald, CircleShape),
                            )
                        }
                        Text(
                            text = "بث مباشر فائق الوضوح • $channelsCount قناة رياضية",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = PitchEmerald,
                        )
                    }
                }

                // Glowing Flagship Brand Emblem & Gradient Wordmark
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(104.dp)
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        PitchEmerald.copy(alpha = 0.34f),
                                        FloodlightCyan.copy(alpha = 0.14f),
                                        Color.Transparent,
                                    ),
                                ),
                                radius = size.minDimension * 0.72f,
                            )
                        },
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.8.dp, AlooshGradients.EmeraldCyanBorder),
                        modifier = Modifier
                            .size(88.dp)
                            .shadow(
                                elevation = 20.dp,
                                shape = RoundedCornerShape(28.dp),
                                ambientColor = PitchEmerald,
                                spotColor = FloodlightCyan,
                            ),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF0E2930),
                                            Color(0xFF101935),
                                        ),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LiveTv,
                                contentDescription = stringResource(R.string.app_name),
                                tint = PitchEmerald,
                                modifier = Modifier.size(44.dp),
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontWeight = FontWeight.Bold,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.White,
                                        PitchEmerald,
                                        FloodlightCyan,
                                    ),
                                ),
                            ),
                            textAlign = TextAlign.Center,
                        )
                    }
                    Text(
                        text = "مشاهدة قنوات بي إن سبورت والقنوات الرياضية بث مباشر m3u8 مع تحكم حقيقي بدقة الفيديو",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                // Glassmorphic Feature Highlights Strip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, AlooshGradients.GlassHairlineBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AlooshGradients.GlassCardSurface)
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WelcomeFeatureItem(
                            icon = Icons.Rounded.HighQuality,
                            title = "دقة حقيقية",
                            subtitle = "1080p - 240p",
                            tint = PitchEmerald,
                            secondaryTint = FloodlightCyan,
                        )
                        WelcomeFeatureItem(
                            icon = Icons.Rounded.LiveTv,
                            title = "قنوات بي إن",
                            subtitle = "بث متواصل",
                            tint = FloodlightCyan,
                            secondaryTint = AuroraViolet,
                        )
                        WelcomeFeatureItem(
                            icon = Icons.Rounded.AddLink,
                            title = "روابط m3u8",
                            subtitle = "تشغيل فوري",
                            tint = TrophyGold,
                            secondaryTint = Color(0xFFFF7043),
                        )
                    }
                }

                // Star Football Players Showcase (Bellingham, Yamal, Mbappe, Haaland, Kane, Olise)
                StarPlayersShowcaseSection(
                    title = "أبرز نجوم البث المباشر",
                    cardWidth = 102.dp,
                    cardHeight = 134.dp,
                    onPlayerClick = { onEnterChannels() },
                )

                // Glassmorphic Developer Credit & Gradient Social Accounts Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("welcome_developer_card"),
                    shape = MaterialTheme.shapes.large,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, AlooshGradients.BeinHeroBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF131D35).copy(alpha = 0.94f),
                                        Color(0xFF0C1324).copy(alpha = 0.96f),
                                    ),
                                ),
                            )
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PitchEmerald.copy(alpha = 0.16f),
                                modifier = Modifier.size(28.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = PitchEmerald,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.developer_credit),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.08f),
                            thickness = 1.dp,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Instagram Gradient Account Card
                            Surface(
                                onClick = { runCatching { uriHandler.openUri(INSTAGRAM_URL) } },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 58.dp)
                                    .testTag("welcome_instagram_button"),
                                shape = MaterialTheme.shapes.medium,
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, AlooshGradients.InstagramBorder),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .background(AlooshGradients.InstagramSurface)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    InstagramBrandIcon(size = 24.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "إنستغرام",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFFBCFE8),
                                        )
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = "@${stringResource(R.string.instagram_handle)}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }

                            // Telegram Gradient Account Card
                            Surface(
                                onClick = { runCatching { uriHandler.openUri(TELEGRAM_URL) } },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 58.dp)
                                    .testTag("welcome_telegram_button"),
                                shape = MaterialTheme.shapes.medium,
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, AlooshGradients.TelegramBorder),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .background(AlooshGradients.TelegramSurface)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    TelegramBrandIcon(size = 24.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "تيليجرام",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFBAE6FD),
                                        )
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = "@${stringResource(R.string.telegram_handle)}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Luminous Primary Gradient Entry CTA
                Surface(
                    onClick = onEnterChannels,
                    shape = MaterialTheme.shapes.medium,
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = MaterialTheme.shapes.medium,
                            ambientColor = PitchEmerald,
                            spotColor = FloodlightCyan,
                        )
                        .clip(MaterialTheme.shapes.medium)
                        .testTag("enter_app_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AlooshGradients.PrimaryCta),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.enter_live_broadcast),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }

                // Glass-outlined secondary action
                OutlinedButton(
                    onClick = onOpenCustomStream,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, AlooshGradients.GlassHairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("welcome_custom_m3u8_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddLink,
                        contentDescription = null,
                        tint = FloodlightCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "تشغيل رابط m3u8 مباشر",
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeFeatureItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    secondaryTint: Color,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            tint.copy(alpha = 0.24f),
                            secondaryTint.copy(alpha = 0.14f),
                        ),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
