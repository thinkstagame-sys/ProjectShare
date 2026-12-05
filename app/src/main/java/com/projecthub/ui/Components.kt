package com.projecthub.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.projecthub.data.GateDecision
import com.projecthub.data.TaskStatus

val GreenColor = Color(0xFF2E9E4F)
val BlueColor = Color(0xFF3F7BEA)
val RedColor = Color(0xFFE5484D)
val OrangeColor = Color(0xFFF08C1A)
val GrayColor = Color(0xFF8E92A3)
val HeaderBrush = Brush.linearGradient(listOf(Color(0xFF9C25FB), Color(0xFF5A07C9), Color(0xFF4D03B3)))

fun statusColor(s: TaskStatus): Color = when (s) {
    TaskStatus.TODO -> GrayColor
    TaskStatus.DOING -> BlueColor
    TaskStatus.BLOCKED -> RedColor
    TaskStatus.DONE -> GreenColor
}

fun decisionColor(d: GateDecision): Color = when (d) {
    GateDecision.PENDING -> GrayColor
    GateDecision.GO -> GreenColor
    GateDecision.HOLD -> OrangeColor
    GateDecision.RECYCLE -> BlueColor
    GateDecision.KILL -> RedColor
}

/** Gradient banner with slowly drifting translucent circles. */
@Composable
fun GradientHeader(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val transition = rememberInfiniteTransition(label = "header")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(HeaderBrush)
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = size.minDimension * 0.75f,
                center = Offset(size.width * (0.85f + 0.08f * drift), size.height * 0.05f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * (0.10f - 0.05f * drift), size.height)
            )
            drawCircle(
                color = Color(0xFF69F0AE).copy(alpha = 0.10f),
                radius = size.minDimension * 0.28f,
                center = Offset(size.width * (0.55f + 0.10f * drift), size.height * (0.95f - 0.15f * drift))
            )
        }
        androidx.compose.foundation.layout.Column(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            content = content
        )
    }
}

/** Card with rounded corners, soft shadow and an optional coloured accent strip. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    accent: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    val elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp, pressedElevation = 8.dp)
    val shape = RoundedCornerShape(20.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "press"
    )
    val inner: @Composable ColumnScope.() -> Unit = {
        Row(Modifier.height(IntrinsicSize.Min)) {
            if (accent != null) {
                Box(Modifier.width(6.dp).fillMaxHeight().background(accent))
            }
            androidx.compose.foundation.layout.Column(
                Modifier.weight(1f).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content
            )
        }
    }
    if (onClick != null) {
        ElevatedCard(
            onClick = onClick,
            modifier = modifier.graphicsLayer { scaleX = scale; scaleY = scale },
            shape = shape, colors = colors, elevation = elevation,
            interactionSource = interaction,
            content = inner
        )
    } else {
        ElevatedCard(modifier = modifier, shape = shape, colors = colors, elevation = elevation, content = inner)
    }
}

/** Fade + slide-up entrance, slightly staggered by list position. */
@Composable
fun Appear(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val state = remember { MutableTransitionState(false).apply { targetState = true } }
    val delay = minOf(index, 8) * 45
    AnimatedVisibility(
        visibleState = state,
        modifier = modifier,
        enter = fadeIn(tween(350, delayMillis = delay)) +
            slideInVertically(tween(350, delayMillis = delay)) { it / 5 }
    ) { content() }
}

@Composable
fun Tag(text: String, color: Color, modifier: Modifier = Modifier, pulse: Boolean = false) {
    val alpha = if (pulse) {
        val transition = rememberInfiniteTransition(label = "pulse")
        transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "alpha"
        ).value
    } else 1f
    Surface(
        color = color.copy(alpha = 0.18f),
        shape = RoundedCornerShape(50),
        modifier = modifier.alpha(alpha)
    ) {
        Text(
            text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

/** Animated gradient progress bar with percentage. */
@Composable
fun ProgressRow(percent: Int, modifier: Modifier = Modifier) {
    val anim by animateFloatAsState(
        targetValue = percent.coerceIn(0, 100) / 100f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "bar"
    )
    val cs = MaterialTheme.colorScheme
    val shimmer = rememberInfiniteTransition(label = "shimmer")
    val sweep by shimmer.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "sweep"
    )
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .weight(1f)
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(cs.surfaceVariant)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(anim)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(cs.primary, cs.secondary)))
            ) {
                Canvas(Modifier.matchParentSize()) {
                    val w = size.width
                    val x = (sweep * 1.6f - 0.3f) * w
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent),
                            startX = x - w * 0.25f,
                            endX = x + w * 0.25f
                        )
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Text("$percent%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

/** Animated circular progress with the percentage in the middle. */
@Composable
fun ProgressRing(
    percent: Int,
    diameter: Dp,
    stroke: Dp,
    modifier: Modifier = Modifier,
    onDark: Boolean = false,
    textStyle: TextStyle = MaterialTheme.typography.titleMedium
) {
    val anim by animateFloatAsState(
        targetValue = percent.coerceIn(0, 100) / 100f,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "ring"
    )
    val shown by animateIntAsState(
        targetValue = percent.coerceIn(0, 100),
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "count"
    )
    val cs = MaterialTheme.colorScheme
    val track = if (onDark) Color.White.copy(alpha = 0.25f) else cs.surfaceVariant
    val c1 = if (onDark) Color.White else cs.primary
    val c2 = if (onDark) Color(0xFFB9F3E8) else cs.secondary
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val topLeft = Offset(sw / 2, sw / 2)
            val arcSize = Size(size.width - sw, size.height - sw)
            drawArc(
                color = track, startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(width = sw)
            )
            drawArc(
                brush = Brush.linearGradient(listOf(c1, c2)),
                startAngle = -90f, sweepAngle = 360f * anim, useCenter = false,
                topLeft = topLeft, size = arcSize,
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
        }
        Text(
            "$shown%",
            style = textStyle,
            fontWeight = FontWeight.Bold,
            color = if (onDark) Color.White else cs.onSurface
        )
    }
}

@Composable
fun Avatar(name: String, diameter: Dp = 42.dp) {
    val palette = listOf(
        Color(0xFF3F51D9), Color(0xFF12A594), Color(0xFFE8590C),
        Color(0xFF7B4DDB), Color(0xFFD6336C), Color(0xFF1C7ED6)
    )
    val c = palette[(name.hashCode() and 0x7fffffff) % palette.size]
    Box(
        Modifier
            .size(diameter)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(c, c.copy(alpha = 0.6f)))),
        contentAlignment = Alignment.Center
    ) {
        Text(
            name.trim().take(1).uppercase().ifEmpty { "?" },
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

/** FR / EN pill switch, designed for the gradient header. */
@Composable
fun LanguageToggle(french: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.2f))
            .padding(3.dp)
    ) {
        listOf(true to "FR", false to "EN").forEach { (isFrench, code) ->
            val selected = french == isFrench
            val bg by animateColorAsState(
                targetValue = if (selected) Color.White else Color.Transparent,
                label = "lang"
            )
            Text(
                code,
                color = if (selected) Color(0xFF5A07C9) else Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .clickable { onChange(isFrench) }
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
fun <T> ChipRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { o ->
            FilterChip(
                selected = o == selected,
                onClick = { onSelect(o) },
                label = { Text(label(o)) }
            )
        }
    }
}

@Composable
fun DropdownField(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (Int) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            Text("$label: $value", maxLines = 1)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEachIndexed { i, o ->
                DropdownMenuItem(
                    text = { Text(o) },
                    onClick = { onSelect(i); open = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    epochDay: Long,
    onChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    var show by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { show = true }, modifier = modifier) {
        Text("$label: ${s.date(epochDay)}", maxLines = 1, style = MaterialTheme.typography.labelMedium)
    }
    if (show) {
        val st = rememberDatePickerState(initialSelectedDateMillis = epochDay * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { show = false },
            confirmButton = {
                TextButton(onClick = {
                    st.selectedDateMillis?.let { onChange(it / 86_400_000L) }
                    show = false
                }) { Text(s.ok) }
            },
            dismissButton = { TextButton(onClick = { show = false }) { Text(s.cancel) } }
        ) { DatePicker(state = st) }
    }
}

/** Soft violet wash behind a whole screen. */
@Composable
fun AppBackground(content: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(cs.background, cs.primaryContainer.copy(alpha = 0.45f))))
    ) { content() }
}

/** Small translucent pill for the gradient header. */
@Composable
fun HeaderPill(text: String, onClick: () -> Unit) {
    Text(
        text,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.2f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}
