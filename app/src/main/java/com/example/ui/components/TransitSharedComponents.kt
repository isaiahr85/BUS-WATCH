package com.example.ui.components

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.*
import com.example.ui.theme.*
import com.example.viewmodel.TransitUiState
import kotlinx.coroutines.launch

enum class AlohaButtonStyle {
    PRIMARY,   // Pacific Ocean (#48CAE4 -> #0077B6)
    AI,        // Volcanic (#FF6B35 -> #D62828)
    COMMUNITY  // Kukui Forest (#2D6A4F -> #52B788)
}

fun delayAccentColor(delayMinutes: Int): Color = when {
    delayMinutes >= 10 -> VolcanoRed
    delayMinutes >= 5 -> EmberYellow
    else -> FernGreen
}

fun delayContainerColor(delayMinutes: Int): Color = when {
    delayMinutes >= 10 -> CrimsonContainer
    delayMinutes >= 5 -> AmberContainer
    else -> EmeraldContainer
}

@DrawableRes
fun busStatusDrawableRes(bus: SimulatedBusState): Int = when {
    bus.recalibrationCount > 0 -> R.drawable.bus_status_verified
    bus.delayMinutes >= 5 -> R.drawable.bus_status_delayed
    else -> R.drawable.bus_status_active
}

/**
 * Oversized 3D pop-out bus badge that breaks beyond card borders with a soft
 * status-colored radial aura and an interactive spring bounce on tap.
 */
@Composable
fun ExplosiveBusBadge(
    @DrawableRes drawableRes: Int,
    contentDescription: String,
    glowColor: Color,
    size: Dp = 108.dp,
    testTagName: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val bounceScale = remember { Animatable(1f) }
    val bounceTilt = remember { Animatable(0f) }
    val glowBoost = remember { Animatable(0f) }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .zIndex(4f)
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                scope.launch {
                    bounceScale.snapTo(1.24f)
                    bounceTilt.snapTo(-7f)
                    glowBoost.snapTo(1f)
                    launch {
                        bounceScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }
                    launch {
                        bounceTilt.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }
                    launch {
                        glowBoost.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 520)
                        )
                    }
                }
                onClick?.invoke()
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val glowScale = 1.24f + glowBoost.value * 0.28f
                    scaleX = glowScale
                    scaleY = glowScale
                }
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowColor.copy(alpha = 0.44f + glowBoost.value * 0.30f),
                            glowColor.copy(alpha = 0.18f + glowBoost.value * 0.14f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val visualScale = 1.18f * bounceScale.value
                    scaleX = visualScale
                    scaleY = visualScale
                    rotationZ = bounceTilt.value
                    translationY = -((bounceScale.value - 1f) * 38f)
                }
        )
    }
}

@Composable
fun HawaiiBlueprintBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OceanDeepStart)
    ) {
        // Enlarged, centered glowing Hawaiʻi Island blueprint artwork filling the entire app canvas
        Image(
            painter = painterResource(id = R.drawable.bg_hawaii_blueprint),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(horizontalBias = 0.34f, verticalBias = 0.0f),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.48f
                    scaleY = 1.48f
                }
                .alpha(0.92f)
        )
        // Subtle ocean vignette to preserve card contrast while keeping the glowing island bright
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to OceanDeepStart.copy(alpha = 0.36f),
                            0.28f to OceanDeepStart.copy(alpha = 0.14f),
                            0.72f to OceanMid.copy(alpha = 0.18f),
                            1.0f to OceanDeepStart.copy(alpha = 0.50f)
                        )
                    )
                )
        )
        content()
    }
}

@Composable
fun AlohaGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = GlassBorder,
    cornerRadius: Dp = 26.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        shape = shape,
        color = GlassSurface,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.10f),
                            Color.White.copy(alpha = 0.02f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        }
    }
}

@Composable
fun AlohaGradientButton(
    text: String,
    onClick: () -> Unit,
    style: AlohaButtonStyle = AlohaButtonStyle.PRIMARY,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    testTagName: String? = null,
    modifier: Modifier = Modifier
) {
    val gradientColors = when (style) {
        AlohaButtonStyle.PRIMARY -> listOf(LagoonBlue, PacificBlue)
        AlohaButtonStyle.AI -> listOf(LavaOrange, VolcanoRed)
        AlohaButtonStyle.COMMUNITY -> listOf(KukuiGreen, FernGreen)
    }
    val borderColor = when (style) {
        AlohaButtonStyle.PRIMARY -> TropicalAqua.copy(alpha = 0.65f)
        AlohaButtonStyle.AI -> SunsetGold.copy(alpha = 0.60f)
        AlohaButtonStyle.COMMUNITY -> LightTropical.copy(alpha = 0.60f)
    }
    val shape = RoundedCornerShape(18.dp)
    val effectiveAlpha = if (enabled) 1f else 0.45f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .alpha(effectiveAlpha)
            .background(Brush.horizontalGradient(gradientColors))
            .border(1.dp, borderColor, shape)
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .clickable(enabled = enabled && !isLoading, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = InkPrimary
                )
                Spacer(Modifier.width(8.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = text,
                    tint = InkPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun HeritageAccentPill(
    text: String,
    accentColor: Color = SunsetGold,
    containerColor: Color = OceanDeepStart.copy(alpha = 0.82f),
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.72f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = HeritageAccentStyle,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun AnimatedAssetGif(
    assetName: String,
    contentDescription: String,
    scaleType: ImageView.ScaleType = ImageView.ScaleType.FIT_CENTER,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { ctx ->
            ImageView(ctx).apply {
                this.scaleType = scaleType
                this.contentDescription = contentDescription
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    runCatching {
                        val source = ImageDecoder.createSource(ctx.assets, assetName)
                        val drawable = ImageDecoder.decodeDrawable(source)
                        setImageDrawable(drawable)
                        if (drawable is AnimatedImageDrawable) {
                            drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                            drawable.start()
                        }
                    }
                } else {
                    runCatching {
                        ctx.assets.open(assetName).use { stream ->
                            setImageBitmap(BitmapFactory.decodeStream(stream))
                        }
                    }
                }
            }
        },
        update = { imageView ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val d = imageView.drawable
                if (d is AnimatedImageDrawable && !d.isRunning) {
                    d.start()
                }
            }
        },
        onRelease = { imageView ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                (imageView.drawable as? AnimatedImageDrawable)?.stop()
            }
            imageView.setImageDrawable(null)
        },
        modifier = modifier
    )
}

@Composable
fun PolynesianFramedGifCard(
    gifAssetName: String = "anim_hawaii_transit_map.gif",
    contentDescription: String,
    badgeLabel: String,
    title: String,
    subtitle: String,
    height: Dp = 360.dp,
    testTagName: String = "polynesian_gif_card",
    modifier: Modifier = Modifier,
    bottomContent: (@Composable RowScope.() -> Unit)? = null
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = OceanDeepStart),
        border = BorderStroke(1.8.dp, SunsetGold.copy(alpha = 0.72f)),
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .testTag(testTagName)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedAssetGif(
                assetName = gifAssetName,
                contentDescription = contentDescription,
                scaleType = ImageView.ScaleType.CENTER_CROP,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.12f
                        scaleY = 1.12f
                    }
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.56f to Color.Transparent,
                                0.78f to OceanDeepStart.copy(alpha = 0.74f),
                                1.0f to OceanDeepStart.copy(alpha = 0.96f)
                            )
                        )
                    )
            )
            Image(
                painter = painterResource(id = R.drawable.frame_polynesian_border),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.88f)
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HeritageAccentPill(
                    text = badgeLabel,
                    accentColor = SunsetGold,
                    containerColor = OceanDeepStart.copy(alpha = 0.86f)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (bottomContent != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = bottomContent
                    )
                }
            }
        }
    }
}

@Composable
fun HawaiianAiMascotCard(
    title: String,
    message: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    buttonStyle: AlohaButtonStyle = AlohaButtonStyle.PRIMARY,
    heritageTag: String = "ALOHA • KAI AI",
    isLoading: Boolean = false,
    testTagName: String = "hawaiian_ai_mascot_card",
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val mascotScale = remember { Animatable(1f) }
    val mascotTilt = remember { Animatable(0f) }
    val glowPulseTransition = rememberInfiniteTransition(label = "kai_holo_motion")
    val floatOffsetPx by glowPulseTransition.animateFloat(
        initialValue = -7f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kai_float_y"
    )
    val auraAlpha by glowPulseTransition.animateFloat(
        initialValue = 0.24f,
        targetValue = 0.46f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kai_aura_alpha"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 34.dp)
            .testTag(testTagName)
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = GlassSurface),
            border = BorderStroke(1.5.dp, LagoonBlue.copy(alpha = 0.62f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                DeepOcean.copy(alpha = 0.65f),
                                OceanMid.copy(alpha = 0.55f),
                                KukuiGreen.copy(alpha = 0.28f)
                            )
                        )
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.frame_polynesian_border),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.28f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 148.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HeritageAccentPill(
                            text = heritageTag,
                            accentColor = SunsetGold,
                            containerColor = OceanDeepStart.copy(alpha = 0.78f)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        AlohaGradientButton(
                            text = actionLabel,
                            onClick = onActionClick,
                            style = buttonStyle,
                            isLoading = isLoading,
                            testTagName = "${testTagName}_action",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        // Enlarged 3D exploding animated KAI mascot inside a glowing arched holographic portal
        val portalShape = RoundedCornerShape(
            topStart = 74.dp,
            topEnd = 74.dp,
            bottomStart = 26.dp,
            bottomEnd = 26.dp
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-6).dp, y = (-6).dp)
                .size(width = 148.dp, height = 196.dp)
                .zIndex(5f)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) {
                    scope.launch {
                        mascotScale.snapTo(1.16f)
                        mascotTilt.snapTo(-4.5f)
                        launch {
                            mascotScale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                        launch {
                            mascotTilt.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    }
                }
        ) {
            // Outer pulsing Pacific cyan + Sunset gold holographic aura
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.20f * mascotScale.value
                        scaleY = 1.16f * mascotScale.value
                    }
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LagoonBlue.copy(alpha = auraAlpha + 0.12f),
                                SunsetGold.copy(alpha = auraAlpha * 0.55f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
            )
            // Arched 3D holographic portal playing the live animated KAI GIF
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = mascotScale.value
                        scaleY = mascotScale.value
                        rotationZ = mascotTilt.value
                        translationY = floatOffsetPx - ((mascotScale.value - 1f) * 28f)
                    }
                    .clip(portalShape)
                    .background(OceanDeepStart)
                    .border(
                        width = 2.2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                SunsetGold,
                                LagoonBlue,
                                TropicalAqua,
                                SunsetGold
                            )
                        ),
                        shape = portalShape
                    )
            ) {
                AnimatedAssetGif(
                    assetName = "anim_kai_mascot.gif",
                    contentDescription = "Animated KAI Hawaiian AI transit wayfinder mascot",
                    scaleType = ImageView.ScaleType.CENTER_CROP,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.08f
                            scaleY = 1.08f
                        }
                )
                // Soft ocean edge integration vignette so KAI glows seamlessly on the dark glass card
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to LagoonBlue.copy(alpha = 0.14f),
                                    0.18f to Color.Transparent,
                                    0.76f to Color.Transparent,
                                    1.0f to OceanDeepStart.copy(alpha = 0.82f)
                                )
                            )
                        )
                )
                // Live KAI holographic indicator pill along portal base
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = OceanDeepStart.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, LagoonBlue.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(FernGreen.copy(alpha = 0.55f + auraAlpha))
                        )
                        Text(
                            text = "KAI LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = TropicalAqua
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MapIllustratedActionChip(
    @DrawableRes iconRes: Int,
    label: String,
    active: Boolean,
    accentColor: Color = LagoonBlue,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (active) accentColor.copy(alpha = 0.28f) else OceanDeepStart.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (active) 1.6.dp else 1.2.dp,
            color = if (active) accentColor else GlassBorder
        ),
        modifier = modifier
            .heightIn(min = 58.dp)
            .testTag(testTagName)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) InkPrimary else InkSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TransitTopBar(
    uiState: TransitUiState,
    onToggleLiveSim: (Boolean) -> Unit,
    onSyncWeather: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = rememberInfiniteTransition(label = "twin_pulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    val isFlood = uiState.weather.hasFloodWarning
    val simColor = when {
        !uiState.isLiveSimRunning -> InkMuted
        isFlood -> VolcanoRed
        uiState.weather.rainMmHr >= 8f -> EmberYellow
        else -> LagoonBlue
    }

    Surface(
        color = OceanDeepStart.copy(alpha = 0.74f),
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                OceanDeepStart.copy(alpha = 0.68f),
                                OceanMid.copy(alpha = 0.62f),
                                OceanDeepStart.copy(alpha = 0.68f)
                            )
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_heleon_app_icon),
                        contentDescription = "Hele-On Twin app icon",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.2.dp, SunsetGold.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "HELE-ON",
                                style = HeritageTitleStyle,
                                color = SunsetGold,
                                maxLines = 1
                            )
                            Text(
                                text = "TWIN",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = "${uiState.hstClock} • ${uiState.buses.size} Routes • ${uiState.weather.tempF}°F",
                            style = MaterialTheme.typography.labelSmall,
                            color = TropicalAqua,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (uiState.isLiveSimRunning) simColor.copy(alpha = 0.20f) else OceanElevatedGlass,
                        border = BorderStroke(1.3.dp, if (uiState.isLiveSimRunning) simColor else GlassBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("top_live_sim_toggle")
                            .clickable { onToggleLiveSim(!uiState.isLiveSimRunning) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (uiState.isLiveSimRunning) simColor.copy(alpha = dotAlpha) else InkMuted)
                            )
                            Text(
                                text = if (uiState.isLiveSimRunning) "TWIN LIVE" else "PAUSED",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.isLiveSimRunning) simColor else InkSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onSyncWeather,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("top_sync_weather_button")
                    ) {
                        if (uiState.isSyncingWeather) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = LagoonBlue
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.CloudSync,
                                contentDescription = stringResource(R.string.sync_nws_label),
                                tint = TropicalAqua
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = LagoonBlue.copy(alpha = 0.26f), thickness = 1.dp)
        }
    }
}

@Composable
fun DelayStatusBadge(delayMinutes: Int, modifier: Modifier = Modifier) {
    val color = delayAccentColor(delayMinutes)
    val label = when {
        delayMinutes >= 10 -> "+${delayMinutes}m DELAY"
        delayMinutes >= 5 -> "+${delayMinutes}m SLOW"
        delayMinutes <= -2 -> "${delayMinutes}m EARLY"
        else -> "ON TIME"
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = delayContainerColor(delayMinutes),
        border = BorderStroke(1.dp, color.copy(alpha = 0.72f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun TransitMetricTile(
    label: String,
    value: String,
    accent: Color = TropicalAqua,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassSurface,
        border = BorderStroke(1.2.dp, GlassBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteDropdownField(
    label: String,
    selectedRouteId: String,
    onRouteSelected: (String) -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = HeleOnNetworkDataset.routesById[selectedRouteId] ?: HeleOnNetworkDataset.routes.first()

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = "Route ${selected.shortCode} • ${selected.name.substringAfter("— ").ifBlank { selected.name }}",
            onValueChange = {},
            readOnly = true,
            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            textStyle = MaterialTheme.typography.bodySmall.copy(color = InkPrimary, fontWeight = FontWeight.SemiBold),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = LagoonBlue,
                unfocusedBorderColor = GlassBorderStrong,
                focusedContainerColor = OceanDeepStart.copy(alpha = 0.72f),
                unfocusedContainerColor = OceanDeepStart.copy(alpha = 0.62f)
            ),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth()
                .testTag(testTagName)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = OceanElevatedGlass
        ) {
            HeleOnNetworkDataset.routes.forEach { route ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text("Route ${route.shortCode} • ${route.name}", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                            Text("${route.sector.label} • ${route.frequencyNote}", style = MaterialTheme.typography.labelSmall, color = TropicalAqua)
                        }
                    },
                    onClick = {
                        onRouteSelected(route.routeId)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StopDropdownField(
    label: String,
    selectedStopId: String,
    onStopSelected: (String) -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = HeleOnNetworkDataset.stopsById[selectedStopId] ?: HeleOnNetworkDataset.stops.first()

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = "${selected.shortName} (${selected.officialStopId})",
            onValueChange = {},
            readOnly = true,
            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            textStyle = MaterialTheme.typography.bodySmall.copy(color = InkPrimary, fontWeight = FontWeight.SemiBold),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = LagoonBlue,
                unfocusedBorderColor = GlassBorderStrong,
                focusedContainerColor = OceanDeepStart.copy(alpha = 0.72f),
                unfocusedContainerColor = OceanDeepStart.copy(alpha = 0.62f)
            ),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth()
                .testTag(testTagName)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = OceanElevatedGlass
        ) {
            HeleOnNetworkDataset.stops.forEach { stop ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(stop.name, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                            Text(
                                text = "${stop.officialStopId} • ${stop.sector.label} • Routes ${stop.transferRouteIds.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TropicalAqua
                            )
                        }
                    },
                    onClick = {
                        onStopSelected(stop.id)
                        expanded = false
                    }
                )
            }
        }
    }
}
