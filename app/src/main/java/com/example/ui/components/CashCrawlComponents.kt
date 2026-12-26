package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.customization.SkinDefinition
import com.example.customization.SkinPattern
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyAbyss
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.SkyBluePrimary
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun MoneyPatternBackground(
    modifier: Modifier = Modifier,
    showBannerArt: Boolean = true,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "bg_shimmer")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "drift",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        NavyAbyss,
                        Color(0xFF0A203D),
                        Color(0xFF061528),
                    ),
                ),
            ),
    ) {
        if (showBannerArt) {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_money_arena_banner)
            } else {
                null
            }
            AsyncImage(
                model = R.drawable.img_money_arena_banner,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                alpha = 0.22f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .align(Alignment.TopCenter),
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top emerald glow + bottom gold warmth
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EmeraldPrimary.copy(alpha = 0.18f),
                        Color.Transparent,
                    ),
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.2f, size.height * (0.14f + drift * 0.03f)),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GoldPrimary.copy(alpha = 0.12f),
                        Color.Transparent,
                    ),
                ),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.85f, size.height * (0.72f - drift * 0.03f)),
            )

            // Subtle decorative floating coins & banknotes
            val coinAlpha = 0.11f
            drawDecorativeCoin(
                center = Offset(size.width * 0.12f, size.height * (0.24f + drift * 0.02f)),
                radius = 18.dp.toPx(),
                alpha = coinAlpha,
            )
            drawDecorativeCoin(
                center = Offset(size.width * 0.88f, size.height * (0.20f - drift * 0.02f)),
                radius = 22.dp.toPx(),
                alpha = coinAlpha,
            )
            drawDecorativeCoin(
                center = Offset(size.width * 0.84f, size.height * (0.58f + drift * 0.015f)),
                radius = 15.dp.toPx(),
                alpha = coinAlpha,
            )
            drawDecorativeBanknote(
                topLeft = Offset(size.width * 0.06f, size.height * (0.64f - drift * 0.015f)),
                angle = -14f + drift * 4f,
            )
            drawDecorativeBanknote(
                topLeft = Offset(size.width * 0.72f, size.height * (0.37f + drift * 0.015f)),
                angle = 16f - drift * 4f,
            )
        }
    }
}

private fun DrawScope.drawDecorativeCoin(center: Offset, radius: Float, alpha: Float) {
    drawCircle(
        color = GoldPrimary.copy(alpha = alpha),
        radius = radius,
        center = center,
    )
    drawCircle(
        color = GoldHighlight.copy(alpha = alpha * 1.4f),
        radius = radius * 0.72f,
        center = center,
        style = Stroke(width = 2.dp.toPx()),
    )
}

private fun DrawScope.drawDecorativeBanknote(topLeft: Offset, angle: Float) {
    val billW = 46.dp.toPx()
    val billH = 24.dp.toPx()
    rotate(degrees = angle, pivot = Offset(topLeft.x + billW / 2f, topLeft.y + billH / 2f)) {
        drawRoundRect(
            color = EmeraldPrimary.copy(alpha = 0.09f),
            topLeft = topLeft,
            size = Size(billW, billH),
            cornerRadius = CornerRadius(6.dp.toPx()),
        )
        drawRoundRect(
            color = EmeraldBright.copy(alpha = 0.16f),
            topLeft = topLeft,
            size = Size(billW, billH),
            cornerRadius = CornerRadius(6.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx()),
        )
    }
}

@Composable
fun CoinBalancePill(
    coins: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.testTag("coin_balance_pill"),
        shape = RoundedCornerShape(50),
        color = NavyElevated.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, GoldPrimary.copy(alpha = 0.75f)),
        tonalElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = stringResource(R.string.cd_gold_coin_icon),
                tint = GoldHighlight,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = "%,d".format(coins),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 14.sp,
                    color = GoldHighlight,
                ),
            )
        }
    }
}

@Composable
fun PlayerAvatarBadge(
    playerName: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_player_avatar)
    } else {
        null
    }

    Surface(
        modifier = modifier.testTag("player_avatar_badge"),
        shape = RoundedCornerShape(50),
        color = NavySurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, NavyBorder),
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AsyncImage(
                model = R.drawable.img_player_avatar,
                contentDescription = stringResource(R.string.cd_player_avatar),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, SkyBluePrimary, CircleShape),
            )
            Column {
                Text(
                    text = playerName,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = SkyBluePrimary,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun CashCrawlLogo(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = EmeraldDeep.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.5f)),
        ) {
            Text(
                text = stringResource(R.string.home_phase_badge),
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldBright,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "CASH",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = GoldHighlight,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "CRAWL",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = EmeraldBright,
            )
        }
        Text(
            text = stringResource(R.string.home_tagline),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
            color = SkyBluePrimary,
        )
    }
}

/**
 * Original procedural Canvas illustration of a cute, expressive coiled worm rendered
 * with the active [skin] palette, pattern, eyes, blush cheeks, smile, and optional crown.
 */
@Composable
fun WormIllustration(
    skin: SkinDefinition,
    modifier: Modifier = Modifier,
    animateIdle: Boolean = true,
    size: Dp = 190.dp,
) {
    val phase = if (animateIdle) {
        val infinite = rememberInfiniteTransition(label = "worm_idle")
        val value by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "wave",
        )
        value
    } else {
        0f
    }

    Canvas(
        modifier = modifier
            .size(size)
            .padding(6.dp),
    ) {
        val w = this.size.width
        val h = this.size.height
        val segmentCount = 11

        // Soft ground shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.28f),
            topLeft = Offset(w * 0.14f, h * 0.80f),
            size = Size(w * 0.72f, h * 0.14f),
        )

        // Coiled body segments from tail (index 0) to neck (index segmentCount - 1)
        for (i in 0 until segmentCount) {
            val t = i.toFloat() / (segmentCount - 1).toFloat()
            val radius = w * (0.075f + 0.085f * t)
            val bob = sin(phase + i * 0.55f) * (h * 0.022f)
            val cx = w * (0.18f + 0.52f * t)
            val cy = h * (0.68f - 0.16f * sin(t * PI.toFloat())) + bob

            val baseColor = when (skin.pattern) {
                SkinPattern.CLASSIC_BANDS -> if (i % 2 == 0) skin.primaryColor else skin.secondaryColor
                SkinPattern.SKY_RIBBON -> if (i % 3 == 0) skin.accentColor else skin.primaryColor
                SkinPattern.GOLD_SPOTS -> skin.primaryColor
                SkinPattern.MINT_CHEVRON -> if (i % 2 == 0) skin.primaryColor else skin.secondaryColor
                SkinPattern.ROYAL_CROWN -> if (i % 2 == 0) skin.primaryColor else skin.secondaryColor
                SkinPattern.COSMIC_NEON -> if (i % 2 == 0) skin.primaryColor else skin.secondaryColor
            }

            // Outer outline for crisp arcade readability
            drawCircle(
                color = NavyAbyss,
                radius = radius + 2.5.dp.toPx(),
                center = Offset(cx, cy),
            )
            // Main segment fill
            drawCircle(
                color = baseColor,
                radius = radius,
                center = Offset(cx, cy),
            )
            // Pattern detail
            when (skin.pattern) {
                SkinPattern.GOLD_SPOTS -> {
                    drawCircle(
                        color = skin.accentColor,
                        radius = radius * 0.34f,
                        center = Offset(cx, cy - radius * 0.18f),
                    )
                }
                SkinPattern.COSMIC_NEON -> {
                    drawCircle(
                        color = skin.accentColor.copy(alpha = 0.7f),
                        radius = radius * 0.72f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
                else -> {
                    drawCircle(
                        color = skin.bellyColor.copy(alpha = 0.55f),
                        radius = radius * 0.55f,
                        center = Offset(cx, cy + radius * 0.25f),
                    )
                }
            }
            // Gloss highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.32f),
                radius = radius * 0.28f,
                center = Offset(cx - radius * 0.28f, cy - radius * 0.34f),
            )
        }

        // Cute head at top-right
        val headBob = sin(phase + 2.2f) * (h * 0.025f)
        val headRadius = w * 0.205f
        val headCenter = Offset(w * 0.71f, h * 0.44f + headBob)

        drawCircle(
            color = NavyAbyss,
            radius = headRadius + 3.dp.toPx(),
            center = headCenter,
        )
        drawCircle(
            color = skin.primaryColor,
            radius = headRadius,
            center = headCenter,
        )
        // Gloss on forehead
        drawOval(
            color = Color.White.copy(alpha = 0.28f),
            topLeft = Offset(headCenter.x - headRadius * 0.52f, headCenter.y - headRadius * 0.78f),
            size = Size(headRadius * 0.85f, headRadius * 0.34f),
        )

        // Optional royal crown for crown-bearing skins
        if (skin.hasCrownAccessory) {
            val crownBaseY = headCenter.y - headRadius * 0.82f
            val crownPath = Path().apply {
                moveTo(headCenter.x - headRadius * 0.46f, crownBaseY)
                lineTo(headCenter.x - headRadius * 0.54f, crownBaseY - headRadius * 0.48f)
                lineTo(headCenter.x - headRadius * 0.20f, crownBaseY - headRadius * 0.22f)
                lineTo(headCenter.x, crownBaseY - headRadius * 0.58f)
                lineTo(headCenter.x + headRadius * 0.20f, crownBaseY - headRadius * 0.22f)
                lineTo(headCenter.x + headRadius * 0.54f, crownBaseY - headRadius * 0.48f)
                lineTo(headCenter.x + headRadius * 0.46f, crownBaseY)
                close()
            }
            drawPath(crownPath, color = GoldHighlight)
            drawPath(
                crownPath,
                color = GoldDeep,
                style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round),
            )
        }

        // Expressive eyes
        val leftEyeCenter = Offset(headCenter.x - headRadius * 0.28f, headCenter.y - headRadius * 0.10f)
        val rightEyeCenter = Offset(headCenter.x + headRadius * 0.34f, headCenter.y - headRadius * 0.10f)
        val eyeRadius = headRadius * 0.23f

        listOf(leftEyeCenter, rightEyeCenter).forEach { eyePos ->
            drawCircle(color = Color.White, radius = eyeRadius, center = eyePos)
            drawCircle(
                color = NavyAbyss,
                radius = eyeRadius * 0.62f,
                center = Offset(eyePos.x + eyeRadius * 0.12f, eyePos.y),
            )
            drawCircle(
                color = Color.White,
                radius = eyeRadius * 0.25f,
                center = Offset(eyePos.x - eyeRadius * 0.16f, eyePos.y - eyeRadius * 0.22f),
            )
        }

        // Rosy cheeks
        drawCircle(
            color = Color(0xFFFF7A90).copy(alpha = 0.45f),
            radius = headRadius * 0.16f,
            center = Offset(headCenter.x - headRadius * 0.48f, headCenter.y + headRadius * 0.20f),
        )
        drawCircle(
            color = Color(0xFFFF7A90).copy(alpha = 0.45f),
            radius = headRadius * 0.16f,
            center = Offset(headCenter.x + headRadius * 0.52f, headCenter.y + headRadius * 0.20f),
        )

        // Happy arcade smile
        val smilePath = Path().apply {
            val sx = headCenter.x - headRadius * 0.22f
            val ex = headCenter.x + headRadius * 0.30f
            val sy = headCenter.y + headRadius * 0.24f
            moveTo(sx, sy)
            quadraticTo(
                headCenter.x + headRadius * 0.04f,
                sy + headRadius * 0.30f,
                ex,
                sy,
            )
        }
        drawPath(
            path = smilePath,
            color = NavyAbyss,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}
