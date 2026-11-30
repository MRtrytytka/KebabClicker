package com.kebabclicker.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kebabclicker.app.R
import com.kebabclicker.app.ui.i18n.str
import com.kebabclicker.app.ui.theme.KColors
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

fun formatNumber(v: Double): String =
    if (v >= 9e15) String.format(Locale.US, "%.3e", v)
    else NumberFormat.getIntegerInstance(Locale.US).format(floor(v).toLong())

fun formatNumber(v: Long) = formatNumber(v.toDouble())

fun formatDuration(totalSec: Long): String {
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "${h}h ${m}m ${s}s" else if (m > 0) "${m}m ${s}s" else "${s}s"
}

fun formatTimeLeft(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0L)
    val d = totalSec / 86_400
    val h = (totalSec % 86_400) / 3_600
    val m = (totalSec % 3_600) / 60
    val s = totalSec % 60
    return when {
        d > 0 -> "${d}d ${h}h ${m}m ${s}s"
        h > 0 -> "${h}h ${m}m ${s}s"
        else -> "${m}m ${s}s"
    }
}

fun formatEventDate(ms: Long, locale: Locale): String {
    val formatter = DateTimeFormatter.ofPattern("MMM d, HH:mm", locale)
    return Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(formatter)
}

val OrangeGradient = Brush.horizontalGradient(listOf(KColors.Yellow, KColors.Orange, KColors.Red))
val PurpleGradient = Brush.horizontalGradient(listOf(KColors.Purple, Color(0xFF7A3FD1)))
val ChristmasGradient = Brush.horizontalGradient(listOf(KColors.XmasRed, KColors.XmasGold, KColors.XmasGreen))

/** Spring "squish" on press, with a custom click handler (no ripple). */
@Composable
fun Modifier.bouncyClickable(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && enabled) 0.94f else 1f,
        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "press",
    )
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

@Composable
fun KButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    brush: Brush = OrangeGradient,
    height: Dp = 52.dp,
    textColor: Color = Color(0xFF2A1100),
) {
    Box(
        modifier
            .height(height)
            .clip(RoundedCornerShape(18.dp))
            .background(if (enabled) brush else Brush.horizontalGradient(listOf(KColors.SurfaceHi, KColors.SurfaceHi)))
            .bouncyClickable(enabled, onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            color = if (enabled) textColor else KColors.Muted,
            maxLines = 1,
        )
    }
}

@Composable
fun KCard(
    modifier: Modifier = Modifier,
    border: Color = KColors.Brown,
    highlight: Boolean = false,
    highlightColor: Color = KColors.Orange,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(KColors.SurfaceHi, KColors.Surface)))
            .border(
                BorderStroke(if (highlight) 1.5.dp else 1.dp, if (highlight) highlightColor else border),
                RoundedCornerShape(22.dp),
            )
            .padding(16.dp),
        content = content,
    )
}

@Composable
fun AnimatedBar(
    progress: Float,
    modifier: Modifier = Modifier,
    brush: Brush = OrangeGradient,
    height: Dp = 12.dp,
) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(500, easing = FastOutSlowInEasing), label = "bar")
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(KColors.BgDeep)) {
        Box(Modifier.fillMaxWidth(p).fillMaxHeight().clip(CircleShape).background(brush))
    }
}

@Composable
fun Chip(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = KColors.Orange,
    onClick: (() -> Unit)? = null,
) {
    val base = modifier
        .clip(RoundedCornerShape(50))
        .background(color.copy(alpha = 0.16f))
        .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(50))
    val mod = if (onClick != null) base.bouncyClickable(onClick = onClick) else base
    Box(mod.padding(horizontal = 11.dp, vertical = 5.dp)) {
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}

/** Slowly rising glowing embers behind normal screens. */
@Composable
fun EmberBackground(modifier: Modifier = Modifier.fillMaxSize()) {
    val t = rememberInfiniteTransition(label = "embers")
    val phase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(16000, easing = LinearEasing)), label = "phase")
    val embers = remember { List(20) { Triple(Random.nextFloat(), Random.nextFloat(), 0.4f + Random.nextFloat() * 1.1f) } }
    Canvas(modifier) {
        embers.forEachIndexed { i, (x, off, sz) ->
            val p = (phase + off) % 1f
            val cx = size.width * (x + 0.03f * sin(p * 2f * PI.toFloat() * 2f + i))
            val cy = size.height * (1f - p)
            val alpha = sin(p * PI.toFloat()) * 0.35f
            drawCircle(KColors.Orange.copy(alpha = alpha), radius = sz * 4.dp.toPx(), center = Offset(cx, cy))
        }
    }
}

private data class SnowflakeData(val x: Float, val offset: Float, val speed: Float, val radius: Float, val drift: Float)

/** Performant multi-layered falling snowflakes for the December 1–31 Christmas Event. */
@Composable
fun SnowfallCanvas(modifier: Modifier = Modifier.fillMaxSize()) {
    val t = rememberInfiniteTransition(label = "snowfall")
    val phase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(18000, easing = LinearEasing)), label = "snowPhase")
    val flakes = remember {
        List(34) {
            SnowflakeData(
                x = Random.nextFloat(),
                offset = Random.nextFloat(),
                speed = 1f + (it % 3) * 0.5f,
                radius = 1.8f + (it % 4) * 1.1f,
                drift = 0.015f + (it % 3) * 0.01f,
            )
        }
    }
    Canvas(modifier) {
        flakes.forEachIndexed { i, f ->
            val p = (phase * f.speed + f.offset) % 1f
            val cx = size.width * (f.x + f.drift * sin(p * 2f * PI.toFloat() * 2f + i))
            val cy = size.height * p
            val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.65f
            val r = f.radius.dp.toPx()
            drawCircle(KColors.XmasSnow.copy(alpha = alpha), radius = r, center = Offset(cx, cy))
        }
    }
}

/** Festive pulsing holiday lights strip used during the Christmas Event. */
@Composable
fun FestiveLightsStrip(modifier: Modifier = Modifier.fillMaxWidth()) {
    val t = rememberInfiniteTransition(label = "lights")
    val blink by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "blink")
    val colors = remember { listOf(KColors.XmasRed, KColors.XmasGold, KColors.XmasGreen, KColors.XmasIce) }
    Canvas(modifier.height(14.dp)) {
        val count = 13
        val step = size.width / (count + 1)
        val wireY = 3.dp.toPx()
        drawLine(Color(0xFF285943), Offset(0f, wireY), Offset(size.width, wireY), strokeWidth = 2.dp.toPx())
        for (i in 1..count) {
            val c = colors[(i - 1) % colors.size]
            val wave = sin((blink * 2f * PI.toFloat()) + i * 0.8f)
            val a = 0.45f + 0.55f * ((wave + 1f) * 0.5f)
            val cx = step * i
            val cy = 8.dp.toPx()
            drawCircle(c.copy(alpha = a * 0.35f), radius = 7.dp.toPx(), center = Offset(cx, cy))
            drawCircle(c.copy(alpha = a), radius = 3.5.dp.toPx(), center = Offset(cx, cy))
        }
    }
}

@Composable
fun ScreenBackground(
    christmasMode: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val bgColors = if (christmasMode) {
        listOf(KColors.XmasBgTop, KColors.XmasBgMid, KColors.XmasBgDeep)
    } else {
        listOf(Color(0xFF2A150C), KColors.Bg, KColors.BgDeep)
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(bgColors))) {
        if (christmasMode) SnowfallCanvas() else EmberBackground()
        content()
    }
}

/** Standard screen frame: gradient background, embers/snow, top bar with back button. */
@Composable
fun KScaffold(
    title: String,
    onBack: () -> Unit,
    christmasMode: Boolean = false,
    trailing: @Composable (RowScope.() -> Unit) = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    ScreenBackground(christmasMode = christmasMode) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(KColors.SurfaceHi).bouncyClickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, str(R.string.back), tint = KColors.Cream) }
                Spacer(Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                trailing()
            }
            content()
        }
    }
}
