package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CheckInStatus
import com.example.model.RoutineCategory
import com.example.model.RoutinePriority
import com.example.ui.theme.PulseTheme

@Composable
fun categoryColor(category: RoutineCategory): Color = when (category) {
    RoutineCategory.WORK -> PulseTheme.colors.work
    RoutineCategory.HEALTH -> PulseTheme.colors.health
    RoutineCategory.LEARNING -> PulseTheme.colors.learning
    RoutineCategory.PERSONAL -> PulseTheme.colors.personal
}

fun categoryIcon(category: RoutineCategory): ImageVector = when (category) {
    RoutineCategory.WORK -> Icons.Outlined.WorkOutline
    RoutineCategory.HEALTH -> Icons.Outlined.FavoriteBorder
    RoutineCategory.LEARNING -> Icons.Outlined.AutoStories
    RoutineCategory.PERSONAL -> Icons.Outlined.Person
}

@Composable
fun statusColor(status: CheckInStatus): Color = when (status) {
    CheckInStatus.ON_TIME -> PulseTheme.colors.onTime
    CheckInStatus.DELAYED -> PulseTheme.colors.delayed
    CheckInStatus.PARTIAL -> PulseTheme.colors.partial
    CheckInStatus.SKIPPED -> PulseTheme.colors.skipped
    CheckInStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
fun statusContainerColor(status: CheckInStatus): Color = when (status) {
    CheckInStatus.ON_TIME -> PulseTheme.colors.onTimeContainer
    CheckInStatus.DELAYED -> PulseTheme.colors.delayedContainer
    CheckInStatus.PARTIAL -> PulseTheme.colors.partialContainer
    CheckInStatus.SKIPPED -> PulseTheme.colors.skippedContainer
    CheckInStatus.PENDING -> MaterialTheme.colorScheme.surfaceVariant
}

fun statusIcon(status: CheckInStatus): ImageVector = when (status) {
    CheckInStatus.ON_TIME -> Icons.Outlined.CheckCircle
    CheckInStatus.DELAYED -> Icons.Outlined.Schedule
    CheckInStatus.PARTIAL -> Icons.Outlined.PieChart
    CheckInStatus.SKIPPED -> Icons.Outlined.Cancel
    CheckInStatus.PENDING -> Icons.Outlined.AccessTime
}

@Composable
fun StatusPill(
    status: CheckInStatus,
    partialPercent: Int = 0,
    scorePercent: Int? = null,
    modifier: Modifier = Modifier
) {
    val fg = statusColor(status)
    val bg = statusContainerColor(status)
    val text = when {
        status == CheckInStatus.PARTIAL && partialPercent > 0 -> "${partialPercent}% · ${scorePercent ?: 0}pt"
        status.isLogged && scorePercent != null -> "${status.shortLabel} · $scorePercent%"
        else -> status.shortLabel
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = statusIcon(status),
            contentDescription = status.label,
            tint = fg,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun PriorityDot(priority: RoutinePriority, modifier: Modifier = Modifier) {
    val color = when (priority) {
        RoutinePriority.HIGH -> PulseTheme.colors.skipped
        RoutinePriority.MEDIUM -> PulseTheme.colors.delayed
        RoutinePriority.LOW -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = priority.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
fun PerformanceScoreRing(
    scorePercent: Int,
    goalPercent: Int = 80,
    size: Dp = 152.dp,
    strokeWidth: Dp = 14.dp,
    subtitle: String = "Today",
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    modifier: Modifier = Modifier
) {
    val animatedSweep by animateFloatAsState(
        targetValue = (scorePercent.coerceIn(0, 100) / 100f) * 360f,
        animationSpec = tween(durationMillis = 700),
        label = "scoreRingSweep"
    )
    val accentStart = when {
        scorePercent >= goalPercent -> PulseTheme.colors.onTime
        scorePercent >= 55 -> MaterialTheme.colorScheme.primary
        scorePercent > 0 -> PulseTheme.colors.delayed
        else -> MaterialTheme.colorScheme.outline
    }
    val accentEnd = when {
        scorePercent >= goalPercent -> MaterialTheme.colorScheme.primary
        scorePercent >= 55 -> PulseTheme.colors.partial
        scorePercent > 0 -> PulseTheme.colors.skipped
        else -> MaterialTheme.colorScheme.outline
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            // Background track
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active progress arc
            if (animatedSweep > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(accentStart, accentEnd, accentStart)),
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "$scorePercent",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = if (size >= 140.dp) 38.sp else 26.sp,
                        lineHeight = if (size >= 140.dp) 40.sp else 28.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "%",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = if (size >= 140.dp) 6.dp else 3.dp)
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CardContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.large
            )
    ) {
        content()
    }
}

@Composable
fun CategoryBadge(category: RoutineCategory, modifier: Modifier = Modifier) {
    val color = categoryColor(category)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = categoryIcon(category),
            contentDescription = category.label,
            tint = color,
            modifier = Modifier.size(13.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = category.label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
