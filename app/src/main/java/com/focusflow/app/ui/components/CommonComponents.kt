package com.focusflow.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.focusflow.app.ui.theme.LocalFocusPalette

@Composable
fun AmbientBackground(
    animate: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalFocusPalette.current
    val transition = rememberInfiniteTransition(label = "bgGlow")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )
    val factor = if (animate) drift else 0.35f

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.bgTop, palette.bgBottom)
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.glowPrimary, Color.Transparent),
                    center = Offset(size.width * (0.18f + 0.10f * factor), size.height * (0.14f + 0.08f * factor)),
                    radius = size.maxDimension * 0.50f
                ),
                radius = size.maxDimension * 0.50f,
                center = Offset(size.width * (0.18f + 0.10f * factor), size.height * (0.14f + 0.08f * factor))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.glowSecondary, Color.Transparent),
                    center = Offset(size.width * (0.85f - 0.08f * factor), size.height * (0.82f - 0.06f * factor)),
                    radius = size.maxDimension * 0.45f
                ),
                radius = size.maxDimension * 0.45f,
                center = Offset(size.width * (0.85f - 0.08f * factor), size.height * (0.82f - 0.06f * factor))
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    contentPadding: Dp = 18.dp,
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalFocusPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = palette.surface,
        border = BorderStroke(1.dp, borderColor ?: palette.surfaceBorder),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    val palette = LocalFocusPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = palette.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    isActive: Boolean = true
) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = color.copy(alpha = if (isActive) 0.16f else 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = if (isActive) 0.45f else 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun DarkModeToggleButton(onToggle: () -> Unit) {
    val palette = LocalFocusPalette.current
    Surface(
        shape = CircleShape,
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.surfaceBorder)
    ) {
        IconButton(onClick = onToggle, modifier = Modifier.size(38.dp)) {
            Icon(
                imageVector = if (palette.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = if (palette.isDark) "Switch to Light Mode" else "Switch to Dark Mode",
                tint = palette.accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun SpeechBubble(
    text: String,
    accentColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusPalette.current
    val strokeColor = accentColor ?: palette.accent
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, strokeColor.copy(alpha = 0.4f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = palette.textPrimary
        )
    }
}

@Composable
fun PermissionStatusRow(
    title: String,
    description: String,
    granted: Boolean,
    optionalLabel: String? = null,
    onAction: () -> Unit
) {
    val palette = LocalFocusPalette.current
    Surface(
        onClick = onAction,
        shape = RoundedCornerShape(16.dp),
        color = palette.surfaceElevated.copy(alpha = 0.78f),
        border = BorderStroke(
            1.dp,
            if (granted) palette.accent.copy(alpha = 0.45f) else palette.warning.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (granted) palette.accent else palette.warning,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    if (optionalLabel != null) {
                        Text(
                            text = optionalLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
            Spacer(Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (granted) palette.accent.copy(alpha = 0.14f) else palette.accent
            ) {
                Text(
                    text = if (granted) "On" else "Enable",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (granted) palette.accent else (if (palette.isDark) Color(0xFF041311) else Color.White)
                )
            }
        }
    }
}

/**
 * Cypher — FocusFlow's sleek shield-bot study companion, matching the redesigned app logo.
 */
@Composable
fun CypherMascot(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    moodStrict: Boolean = false,
    animate: Boolean = false
) {
    val palette = LocalFocusPalette.current
    val pulse = if (animate) {
        val t = rememberInfiniteTransition(label = "cypherPulse")
        val v by t.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bob"
        )
        v
    } else 0.5f

    val bobOffset = (pulse - 0.5f) * (if (animate) 0.05f else 0f)

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val dy = h * bobOffset

        // Ambient halo
        drawCircle(
            color = (if (moodStrict) palette.accentSecondary else palette.accent).copy(alpha = 0.15f),
            radius = w * 0.48f,
            center = Offset(w * 0.5f, h * 0.5f)
        )

        // Shield body matching the launcher icon
        val shieldPath = Path().apply {
            moveTo(w * 0.5f, h * 0.13f + dy)
            cubicTo(w * 0.67f, h * 0.13f + dy, w * 0.80f, h * 0.19f + dy, w * 0.84f, h * 0.25f + dy)
            cubicTo(w * 0.84f, h * 0.46f + dy, w * 0.84f, h * 0.60f + dy, w * 0.74f, h * 0.74f + dy)
            cubicTo(w * 0.65f, h * 0.86f + dy, w * 0.5f, h * 0.91f + dy, w * 0.5f, h * 0.91f + dy)
            cubicTo(w * 0.5f, h * 0.91f + dy, w * 0.35f, h * 0.86f + dy, w * 0.26f, h * 0.74f + dy)
            cubicTo(w * 0.16f, h * 0.60f + dy, w * 0.16f, h * 0.46f + dy, w * 0.16f, h * 0.25f + dy)
            cubicTo(w * 0.20f, h * 0.19f + dy, w * 0.33f, h * 0.13f + dy, w * 0.5f, h * 0.13f + dy)
            close()
        }

        drawPath(shieldPath, color = if (palette.isDark) Color(0xFF0B1628) else Color(0xFF10243A))
        drawPath(
            shieldPath,
            brush = Brush.linearGradient(
                colors = if (moodStrict) listOf(palette.accentSecondary, palette.accent)
                else listOf(palette.accent, palette.accentSecondary)
            ),
            style = Stroke(width = w * 0.052f, join = StrokeJoin.Round)
        )

        // Top crest spark
        val crest = Path().apply {
            moveTo(w * 0.5f, h * 0.21f + dy)
            lineTo(w * 0.55f, h * 0.28f + dy)
            lineTo(w * 0.5f, h * 0.26f + dy)
            lineTo(w * 0.45f, h * 0.28f + dy)
            close()
        }
        drawPath(crest, color = palette.accent)

        // Sleek visor band
        drawRoundRect(
            color = Color(0xFF050D18),
            topLeft = Offset(w * 0.25f, h * 0.37f + dy),
            size = Size(w * 0.50f, h * 0.22f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )

        // Glowing eyes
        val eyeY = h * 0.48f + dy
        val eyeR = w * (if (moodStrict) 0.052f else 0.06f)
        drawCircle(color = palette.accent, radius = eyeR, center = Offset(w * 0.39f, eyeY))
        drawCircle(color = palette.accentSecondary, radius = eyeR, center = Offset(w * 0.61f, eyeY))
        drawCircle(color = Color.White, radius = eyeR * 0.38f, center = Offset(w * 0.405f, eyeY - h * 0.015f))
        drawCircle(color = Color.White, radius = eyeR * 0.38f, center = Offset(w * 0.625f, eyeY - h * 0.015f))

        // Smile using quadraticTo (non-deprecated API)
        val smile = Path().apply {
            moveTo(w * 0.41f, h * 0.69f + dy)
            quadraticTo(w * 0.50f, h * 0.76f + dy, w * 0.59f, h * 0.69f + dy)
        }
        drawPath(
            smile,
            color = palette.accent,
            style = Stroke(width = w * 0.04f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun CircularProgressTimer(
    progress: Float,
    timeText: String,
    subtitle: String,
    badge: String? = null,
    modifier: Modifier = Modifier,
    diameter: Dp = 270.dp,
    accentColor: Color? = null
) {
    val palette = LocalFocusPalette.current
    val ringColor = accentColor ?: palette.accent
    Box(
        modifier = modifier.size(diameter),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()
            val inset = stroke / 2f + 6.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            drawCircle(
                color = ringColor.copy(alpha = 0.06f),
                radius = size.minDimension / 2f - 4.dp.toPx()
            )
            drawArc(
                color = palette.surfaceBorder.copy(alpha = 0.55f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(ringColor, palette.accentSecondary, ringColor)
                ),
                startAngle = -90f,
                sweepAngle = (progress.coerceIn(0f, 1f) * 360f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (!badge.isNullOrBlank()) {
                StatusPill(text = badge, color = ringColor)
                Spacer(Modifier.size(10.dp))
            }
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.size(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
    }
}
