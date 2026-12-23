package com.example.ui.omega

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.OmegaAmbientViolet
import com.example.ui.theme.OmegaDeepIndigo
import com.example.ui.theme.OmegaError
import com.example.ui.theme.OmegaGlassBorder
import com.example.ui.theme.OmegaGlassCard
import com.example.ui.theme.OmegaLavenderGlow
import com.example.ui.theme.OmegaMidnightBg
import com.example.ui.theme.OmegaObsidianText
import com.example.ui.theme.OmegaSuccess
import com.example.ui.theme.OmegaTextPrimary
import com.example.ui.theme.OmegaViolet
import com.example.ui.theme.OmegaVioletBright
import com.example.ui.theme.OmegaVioletDeep
import com.example.ui.theme.OmegaVoidBg
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Full-bleed midnight-purple atmospheric background matching the reference image's
 * luminous electric-violet bloom behind the center power button, globe, and lower cards.
 */
@Composable
fun OmegaAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(OmegaVoidBg, OmegaMidnightBg, OmegaDeepIndigo, OmegaVoidBg)
                )
            )
            .drawBehind {
                // Top-center subtle violet haze
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(OmegaAmbientViolet.copy(alpha = 0.65f), Color.Transparent),
                        center = Offset(size.width * 0.45f, size.height * 0.08f),
                        radius = size.width * 0.65f
                    ),
                    center = Offset(size.width * 0.45f, size.height * 0.08f),
                    radius = size.width * 0.65f
                )
                // Bright electric bloom behind the central power/location intersection
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            OmegaLavenderGlow.copy(alpha = 0.42f),
                            OmegaVioletBright.copy(alpha = 0.34f),
                            OmegaViolet.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.60f, size.height * 0.56f),
                        radius = size.maxDimension * 0.38f
                    ),
                    center = Offset(size.width * 0.60f, size.height * 0.56f),
                    radius = size.maxDimension * 0.38f
                )
                // Bottom-left deep purple atmospheric glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            OmegaViolet.copy(alpha = 0.40f),
                            OmegaDeepIndigo.copy(alpha = 0.15f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.25f, size.height * 0.90f),
                        radius = size.maxDimension * 0.42f
                    ),
                    center = Offset(size.width * 0.25f, size.height * 0.90f),
                    radius = size.maxDimension * 0.42f
                )
            },
        content = content
    )
}

/**
 * Floating dark plum-slate glassmorphism card with subtle specular hairline border.
 */
@Composable
fun OmegaGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    borderColor: Color = OmegaGlassBorder,
    borderWidth: Dp = 1.dp,
    backgroundBrush: Brush = Brush.verticalGradient(
        colors = listOf(
            Color(0xEB221A3D),
            OmegaGlassCard
        )
    ),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .shadow(
                elevation = 16.dp,
                shape = shape,
                ambientColor = Color(0x88000000),
                spotColor = OmegaVioletDeep.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(backgroundBrush)
            .border(
                width = borderWidth,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        borderColor.copy(alpha = (borderColor.alpha * 1.4f).coerceAtMost(1f)),
                        borderColor.copy(alpha = (borderColor.alpha * 0.35f).coerceAtLeast(0.05f))
                    )
                ),
                shape = shape
            ),
        content = content
    )
}

/**
 * Crisp white circular brand badge matching the top-left emblem in the reference image.
 */
@Composable
fun OmegaBrandLogo(
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(10.dp, CircleShape, spotColor = OmegaLavenderGlow.copy(alpha = 0.45f))
            .clip(CircleShape)
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Ω",
            color = OmegaObsidianText,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.54f).sp
        )
    }
}

/**
 * Iconic central circular power button with luminous electric-violet halo glow.
 */
@Composable
fun OmegaPowerButton(
    isConnected: Boolean,
    isConnecting: Boolean,
    hasError: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 74.dp
) {
    val pulseTransition = rememberInfiniteTransition(label = "power_halo")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isConnecting) 750 else 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val ringColor = when {
        hasError -> OmegaError
        isConnected -> OmegaSuccess
        isConnecting -> OmegaLavenderGlow
        else -> OmegaVioletBright
    }

    Box(
        modifier = modifier
            .size(buttonSize * 1.95f)
            .semantics {
                contentDescription = when {
                    isConnected -> "Disconnect tunnel"
                    isConnecting -> "Connecting tunnel"
                    else -> "Connect tunnel"
                }
            }
            .drawBehind {
                val r = (size.minDimension / 2f) * pulseScale
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isConnected) 0.50f else 0.36f),
                            ringColor.copy(alpha = if (isConnected) 0.58f else 0.65f),
                            OmegaViolet.copy(alpha = 0.25f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = r
                    ),
                    center = center,
                    radius = r
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(buttonSize)
                .shadow(18.dp, CircleShape, spotColor = ringColor)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF1F163E), Color(0xFF0E0922))
                    )
                )
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.85f),
                            ringColor.copy(alpha = 0.8f),
                            Color.White.copy(alpha = 0.3f)
                        )
                    ),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true, color = OmegaLavenderGlow),
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isConnecting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(buttonSize * 0.44f),
                    color = OmegaLavenderGlow,
                    strokeWidth = 2.6.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = if (isConnected) OmegaSuccess else OmegaTextPrimary,
                    modifier = Modifier.size(buttonSize * 0.46f)
                )
            }
        }
    }
}

/**
 * Interactive 3D dot-matrix glowing globe faithfully echoing the reference image's
 * half-rising violet horizon globe with rotating dotted continents.
 */
@Composable
fun OmegaDottedGlobe(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val rotationTransition = rememberInfiniteTransition(label = "globe_rot")
    val lonOffset by rotationTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 22000 else 55000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "globe_lon"
    )
    val pulse by rotationTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "globe_pulse"
    )

    Canvas(modifier = modifier) {
        val radius = size.width * 0.56f
        val center = Offset(size.width * 0.5f, size.height * 0.98f)

        // Outer neon horizon bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.45f),
                    OmegaLavenderGlow.copy(alpha = 0.40f),
                    OmegaVioletBright.copy(alpha = 0.55f),
                    OmegaViolet.copy(alpha = 0.18f),
                    Color.Transparent
                ),
                center = center,
                radius = radius * 1.18f
            ),
            center = center,
            radius = radius * 1.18f
        )

        // Sphere interior fill
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    OmegaVioletDeep.copy(alpha = 0.92f),
                    Color(0xFF281972),
                    OmegaVioletBright.copy(alpha = 0.92f),
                    OmegaLavenderGlow.copy(alpha = 0.95f)
                ),
                center = Offset(center.x, center.y - radius * 0.1f),
                radius = radius
            ),
            center = center,
            radius = radius
        )

        // Dotted geographical continents clipped to sphere
        val spherePath = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    left = center.x - radius,
                    top = center.y - radius,
                    right = center.x + radius,
                    bottom = center.y + radius
                )
            )
        }

        clipPath(spherePath) {
            val tiltRad = 20.0 * PI / 180.0
            val sinTilt = sin(tiltRad)
            val cosTilt = cos(tiltRad)

            var lat = -60
            while (lat <= 75) {
                val latRad = lat * PI / 180.0
                val y0 = sin(latRad)
                val ringR = cos(latRad)
                val lonStep = if (kotlin.math.abs(lat) > 55) 9 else 6
                var lon = -180
                while (lon < 180) {
                    val isLand = isApproximateContinent(lat, lon)
                    val rotatedLon = (lon + lonOffset) * PI / 180.0
                    val x0 = ringR * sin(rotatedLon)
                    val z0 = ringR * cos(rotatedLon)

                    val yRot = y0 * cosTilt - z0 * sinTilt
                    val zRot = y0 * sinTilt + z0 * cosTilt

                    if (zRot > 0.05) {
                        val px = center.x + (x0 * radius * 0.96f).toFloat()
                        val py = center.y - (yRot * radius * 0.96f).toFloat()
                        if (py <= size.height + 4f && py >= 0f) {
                            val depthAlpha = (zRot.toFloat().coerceIn(0f, 1f))
                            if (isLand) {
                                drawCircle(
                                    color = Color.White.copy(alpha = (0.35f + 0.62f * depthAlpha)),
                                    radius = (1.35f + 1.25f * depthAlpha),
                                    center = Offset(px, py)
                                )
                            } else {
                                drawCircle(
                                    color = OmegaLavenderGlow.copy(alpha = 0.09f * depthAlpha),
                                    radius = 1.0f,
                                    center = Offset(px, py)
                                )
                            }
                        }
                    }
                    lon += lonStep
                }
                lat += 5
            }

            // Active node beacon arc
            if (isActive) {
                val beaconX = center.x + radius * 0.14f
                val beaconY = center.y - radius * 0.56f
                drawCircle(
                    color = OmegaSuccess.copy(alpha = 0.25f * pulse),
                    radius = 18f * pulse,
                    center = Offset(beaconX, beaconY)
                )
                drawCircle(
                    color = OmegaSuccess,
                    radius = 5.5f,
                    center = Offset(beaconX, beaconY)
                )
            }
        }

        // Crisp luminous horizon arc rim
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.95f),
                    OmegaLavenderGlow.copy(alpha = 0.72f),
                    OmegaVioletBright.copy(alpha = 0.15f)
                ),
                startY = center.y - radius,
                endY = center.y + radius * 0.2f
            ),
            radius = radius,
            center = center,
            style = Stroke(width = 3.2f)
        )
    }
}

private fun isApproximateContinent(lat: Int, lon: Int): Boolean {
    // North America
    if (lat in 25..68 && lon in -135..-62) {
        if (lat < 32 && lon < -118) return false
        if (lat > 58 && lon > -80) return false
        return true
    }
    if (lat in 10..26 && lon in -108..-82) return true
    // Greenland
    if (lat in 60..78 && lon in -55..-20) return true
    // South America
    if (lat in -52..12 && lon in -78..-35) {
        val westEdge = -78 + ((12 - lat) * 0.18)
        val eastEdge = -35 - (kotlin.math.abs(lat + 10) * 0.65)
        if (lon >= westEdge && lon <= eastEdge) return true
    }
    // Europe
    if (lat in 38..68 && lon in -10..42) {
        if (lat > 58 && lon in -10..5) return false
        return true
    }
    // Africa
    if (lat in -34..35 && lon in -17..50) {
        if (lat < 5 && lon < 8) return false
        return true
    }
    // Asia
    if (lat in 12..70 && lon in 40..145) {
        if (lat < 24 && lon in 58..68) return false
        if (lat < 20 && lon in 84..95) return false
        return true
    }
    // Southeast Asia / Singapore / Indonesia hints
    if (lat in -8..10 && lon in 98..128) return true
    // Australia
    if (lat in -38..-13 && lon in 114..152) return true
    return false
}

/**
 * Crisp circular country flag badges drawn natively on Canvas (no external assets needed).
 */
@Composable
fun OmegaFlagBadge(
    countryCode: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val code = countryCode.uppercase()
    Canvas(
        modifier = modifier
            .size(size)
            .shadow(8.dp, CircleShape, spotColor = Color.Black.copy(alpha = 0.5f))
            .clip(CircleShape)
            .border(1.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
    ) {
        val w = this.size.width
        val h = this.size.height
        val c = Offset(w / 2f, h / 2f)

        when (code) {
            "SG" -> {
                drawRect(Color(0xFFEF3340), Offset.Zero, Size(w, h / 2f))
                drawRect(Color.White, Offset(0f, h / 2f), Size(w, h / 2f))
                // Crescent
                drawCircle(Color.White, radius = w * 0.14f, center = Offset(w * 0.30f, h * 0.28f))
                drawCircle(Color(0xFFEF3340), radius = w * 0.12f, center = Offset(w * 0.35f, h * 0.28f))
                // Tiny star cluster hint
                val starPts = listOf(0.39f to 0.20f, 0.44f to 0.25f, 0.42f to 0.33f, 0.36f to 0.33f, 0.34f to 0.25f)
                starPts.forEach { (sx, sy) ->
                    drawCircle(Color.White, radius = w * 0.022f, center = Offset(w * sx, h * sy))
                }
            }
            "US" -> {
                val stripeCount = 13
                val stripeH = h / stripeCount
                for (i in 0 until stripeCount) {
                    drawRect(
                        color = if (i % 2 == 0) Color(0xFFB22234) else Color.White,
                        topLeft = Offset(0f, i * stripeH),
                        size = Size(w, stripeH + 0.5f)
                    )
                }
                drawRect(Color(0xFF3C3B6E), Offset.Zero, Size(w * 0.48f, h * 0.54f))
                for (row in 0..3) {
                    for (col in 0..3) {
                        drawCircle(
                            Color.White,
                            radius = w * 0.024f,
                            center = Offset(w * (0.10f + col * 0.10f), h * (0.10f + row * 0.11f))
                        )
                    }
                }
            }
            "JP" -> {
                drawRect(Color.White, Offset.Zero, Size(w, h))
                drawCircle(Color(0xFFBC002D), radius = w * 0.27f, center = c)
            }
            "CA" -> {
                drawRect(Color(0xFFD52B1E), Offset.Zero, Size(w * 0.26f, h))
                drawRect(Color.White, Offset(w * 0.26f, 0f), Size(w * 0.48f, h))
                drawRect(Color(0xFFD52B1E), Offset(w * 0.74f, 0f), Size(w * 0.26f, h))
                val diamond = Path().apply {
                    moveTo(w * 0.5f, h * 0.30f)
                    lineTo(w * 0.65f, h * 0.52f)
                    lineTo(w * 0.5f, h * 0.70f)
                    lineTo(w * 0.35f, h * 0.52f)
                    close()
                }
                drawPath(diamond, Color(0xFFD52B1E))
            }
            "DE" -> {
                drawRect(Color(0xFF1A1A1A), Offset.Zero, Size(w, h / 3f))
                drawRect(Color(0xFFDD0000), Offset(0f, h / 3f), Size(w, h / 3f))
                drawRect(Color(0xFFFFCE00), Offset(0f, h * 2f / 3f), Size(w, h / 3f + 1f))
            }
            "NL" -> {
                drawRect(Color(0xFFAE1C28), Offset.Zero, Size(w, h / 3f))
                drawRect(Color.White, Offset(0f, h / 3f), Size(w, h / 3f))
                drawRect(Color(0xFF21468B), Offset(0f, h * 2f / 3f), Size(w, h / 3f + 1f))
            }
            "FR" -> {
                drawRect(Color(0xFF0055A4), Offset.Zero, Size(w / 3f, h))
                drawRect(Color.White, Offset(w / 3f, 0f), Size(w / 3f, h))
                drawRect(Color(0xFFEF4135), Offset(w * 2f / 3f, 0f), Size(w / 3f + 1f, h))
            }
            "TR" -> {
                drawRect(Color(0xFFE30A17), Offset.Zero, Size(w, h))
                drawCircle(Color.White, radius = w * 0.22f, center = Offset(w * 0.42f, h * 0.5f))
                drawCircle(Color(0xFFE30A17), radius = w * 0.17f, center = Offset(w * 0.48f, h * 0.5f))
                drawCircle(Color.White, radius = w * 0.06f, center = Offset(w * 0.68f, h * 0.5f))
            }
            "GB" -> {
                drawRect(Color(0xFF012169), Offset.Zero, Size(w, h))
                drawLine(Color.White, Offset.Zero, Offset(w, h), strokeWidth = w * 0.16f)
                drawLine(Color.White, Offset(w, 0f), Offset(0f, h), strokeWidth = w * 0.16f)
                drawLine(Color(0xFFC8102E), Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = w * 0.16f)
                drawLine(Color(0xFFC8102E), Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = w * 0.16f)
            }
            else -> {
                drawRect(
                    Brush.linearGradient(listOf(OmegaViolet, Color(0xFF281972))),
                    Offset.Zero,
                    Size(w, h)
                )
                drawCircle(Color.White.copy(alpha = 0.7f), radius = w * 0.28f, center = c, style = Stroke(width = w * 0.06f))
                drawLine(Color.White.copy(alpha = 0.7f), Offset(w * 0.22f, h * 0.5f), Offset(w * 0.78f, h * 0.5f), strokeWidth = w * 0.04f)
                drawRoundRect(
                    Color.White.copy(alpha = 0.7f),
                    topLeft = Offset(w * 0.36f, h * 0.22f),
                    size = Size(w * 0.28f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.14f, h * 0.28f),
                    style = Stroke(width = w * 0.04f)
                )
            }
        }
    }
}
