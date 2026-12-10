package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Launch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Parcel
import com.example.model.ParcelScope
import com.example.model.ParcelStatus
import com.example.ui.theme.LocalIcpmDarkTheme
import com.example.ui.theme.StatusCustoms
import com.example.ui.theme.StatusCustomsContainer
import com.example.ui.theme.StatusCustomsContainerDark
import com.example.ui.theme.StatusCustomsDark
import com.example.ui.theme.StatusDelivered
import com.example.ui.theme.StatusDeliveredContainer
import com.example.ui.theme.StatusDeliveredContainerDark
import com.example.ui.theme.StatusDeliveredDark
import com.example.ui.theme.StatusException
import com.example.ui.theme.StatusExceptionContainer
import com.example.ui.theme.StatusExceptionContainerDark
import com.example.ui.theme.StatusExceptionDark
import com.example.ui.theme.StatusInTransit
import com.example.ui.theme.StatusInTransitContainer
import com.example.ui.theme.StatusInTransitContainerDark
import com.example.ui.theme.StatusInTransitDark
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingContainer
import com.example.ui.theme.StatusPendingContainerDark
import com.example.ui.theme.StatusPendingDark

@Composable
fun IcpmLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 12.dp,
) {
    Image(
        painter = painterResource(id = R.drawable.icpm_icon),
        contentDescription = "ICPM Missile Parcel Logo",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius)),
    )
}

@Composable
fun statusColors(status: ParcelStatus): Pair<Color, Color> {
    val dark = LocalIcpmDarkTheme.current
    return when (status) {
        ParcelStatus.DELIVERED -> if (dark) StatusDeliveredDark to StatusDeliveredContainerDark else StatusDelivered to StatusDeliveredContainer
        ParcelStatus.OUT_FOR_DELIVERY,
        ParcelStatus.IN_TRANSIT -> if (dark) StatusInTransitDark to StatusInTransitContainerDark else StatusInTransit to StatusInTransitContainer
        ParcelStatus.CUSTOMS -> if (dark) StatusCustomsDark to StatusCustomsContainerDark else StatusCustoms to StatusCustomsContainer
        ParcelStatus.EXCEPTION -> if (dark) StatusExceptionDark to StatusExceptionContainerDark else StatusException to StatusExceptionContainer
        ParcelStatus.PENDING -> if (dark) StatusPendingDark to StatusPendingContainerDark else StatusPending to StatusPendingContainer
    }
}

fun statusIcon(status: ParcelStatus): ImageVector = when (status) {
    ParcelStatus.PENDING -> Icons.Rounded.Schedule
    ParcelStatus.IN_TRANSIT -> Icons.Rounded.RocketLaunch
    ParcelStatus.CUSTOMS -> Icons.Rounded.Gavel
    ParcelStatus.OUT_FOR_DELIVERY -> Icons.Rounded.LocalShipping
    ParcelStatus.DELIVERED -> Icons.Rounded.CheckCircle
    ParcelStatus.EXCEPTION -> Icons.Rounded.WarningAmber
}

@Composable
fun StatusPill(
    status: ParcelStatus,
    modifier: Modifier = Modifier,
) {
    val (fg, bg) = statusColors(status)
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(50),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = statusIcon(status),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = status.shortLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
            )
        }
    }
}

@Composable
fun ScopePill(
    scope: ParcelScope,
    modifier: Modifier = Modifier,
) {
    val isIntl = scope == ParcelScope.INTERNATIONAL
    val bg = if (isIntl) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val fg = if (isIntl) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (isIntl) Icons.Rounded.Public else Icons.Rounded.LocalShipping,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = scope.badgeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
            )
        }
    }
}

@Composable
fun RouteTrajectoryStrip(
    originCode: String,
    originCity: String,
    destinationCode: String,
    destinationCity: String,
    scope: ParcelScope,
    status: ParcelStatus,
    modifier: Modifier = Modifier,
) {
    val (accentColor, _) = statusColors(status)
    val trackBg = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val leftLabel = originCode.ifBlank { if (scope == ParcelScope.INTERNATIONAL) "INTL" else "ORIG" }
    val rightLabel = destinationCode.ifBlank { "DEST" }
    val leftSub = originCity.ifBlank { "Origin Hub" }
    val rightSub = destinationCity.ifBlank { "Destination" }

    val progressFraction = when (status) {
        ParcelStatus.PENDING -> 0.12f
        ParcelStatus.IN_TRANSIT -> 0.45f
        ParcelStatus.CUSTOMS -> 0.62f
        ParcelStatus.OUT_FOR_DELIVERY -> 0.84f
        ParcelStatus.DELIVERED -> 1.0f
        ParcelStatus.EXCEPTION -> 0.55f
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.width(68.dp)) {
            Text(
                text = leftLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = leftSub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(34.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp),
            ) {
                val startX = 6.dp.toPx()
                val endX = size.width - 6.dp.toPx()
                val baseY = if (scope == ParcelScope.INTERNATIONAL) size.height * 0.72f else size.height * 0.5f

                if (scope == ParcelScope.INTERNATIONAL) {
                    val controlY = 2.dp.toPx()
                    val fullPath = Path().apply {
                        moveTo(startX, baseY)
                        quadraticTo(size.width / 2f, controlY, endX, baseY)
                    }
                    drawPath(
                        path = fullPath,
                        color = trackBg,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                            cap = StrokeCap.Round,
                        ),
                    )
                    // Quadratic Bezier point at t = progressFraction
                    val t = progressFraction
                    val oneMinusT = 1f - t
                    val cx = size.width / 2f
                    val px = oneMinusT * oneMinusT * startX + 2f * oneMinusT * t * cx + t * t * endX
                    val py = oneMinusT * oneMinusT * baseY + 2f * oneMinusT * t * controlY + t * t * baseY

                    drawCircle(color = accentColor, radius = 4.dp.toPx(), center = Offset(startX, baseY))
                    drawCircle(color = trackBg, radius = 3.5.dp.toPx(), center = Offset(endX, baseY))
                    drawCircle(color = accentColor.copy(alpha = 0.25f), radius = 9.dp.toPx(), center = Offset(px, py))
                    drawCircle(color = accentColor, radius = 4.5.dp.toPx(), center = Offset(px, py))
                } else {
                    drawLine(
                        color = trackBg,
                        start = Offset(startX, baseY),
                        end = Offset(endX, baseY),
                        strokeWidth = 2.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                        cap = StrokeCap.Round,
                    )
                    val px = startX + (endX - startX) * progressFraction
                    drawLine(
                        color = accentColor,
                        start = Offset(startX, baseY),
                        end = Offset(px, baseY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(color = accentColor, radius = 4.dp.toPx(), center = Offset(startX, baseY))
                    drawCircle(color = accentColor, radius = 5.dp.toPx(), center = Offset(px, baseY))
                }
            }
        }

        Column(
            modifier = Modifier.width(68.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = rightLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = rightSub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ParcelProgressStepper(
    status: ParcelStatus,
    scope: ParcelScope,
    modifier: Modifier = Modifier,
) {
    val stages = if (scope == ParcelScope.INTERNATIONAL) {
        listOf("Created", "Transit", "Customs", "Out", "Delivered")
    } else {
        listOf("Created", "Transit", "Hub", "Out", "Delivered")
    }
    val activeIdx = status.progressIndex
    val (accent, _) = statusColors(status)
    val muted = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            stages.forEachIndexed { idx, _ ->
                val reached = idx <= activeIdx
                val nodeColor = if (reached) accent else muted
                Box(
                    modifier = Modifier
                        .size(if (idx == activeIdx) 14.dp else 10.dp)
                        .clip(CircleShape)
                        .background(nodeColor),
                )
                if (idx < stages.lastIndex) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(if (idx < activeIdx) accent else muted),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            stages.forEachIndexed { idx, title ->
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (idx <= activeIdx) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
fun ParcelCard(
    parcel: Parcel,
    onClick: () -> Unit,
    onPinToggle: () -> Unit,
    onCopyTracking: () -> Unit,
    onOpenCarrierWeb: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = parcel.parsedStatus
    val scope = parcel.parsedScope

    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("parcel_card_${parcel.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(
            width = if (parcel.pinned) 1.5.dp else 1.dp,
            color = if (parcel.pinned) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (parcel.pinned) 3.dp else 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top metadata row: Scope + Carrier + Status + Pin
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    ScopePill(scope = scope)
                    Text(
                        text = parcel.carrierName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    StatusPill(status = status)
                    IconButton(
                        onClick = onPinToggle,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = if (parcel.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (parcel.pinned) "Unpin parcel" else "Pin parcel",
                            tint = if (parcel.pinned) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Parcel title & tracking number
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = parcel.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = parcel.trackingNumber,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    IconButton(
                        onClick = onCopyTracking,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy tracking number",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    IconButton(
                        onClick = onOpenCarrierWeb,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Launch,
                            contentDescription = "Open carrier tracking page",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // Route trajectory strip
            RouteTrajectoryStrip(
                originCode = parcel.originCountryCode,
                originCity = parcel.originCity,
                destinationCode = parcel.destinationCountryCode,
                destinationCity = parcel.destinationCity,
                scope = scope,
                status = status,
            )

            // Latest checkpoint & ETA footer
            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = MaterialTheme.shapes.small,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (scope == ParcelScope.INTERNATIONAL) {
                                Icons.Rounded.FlightTakeoff
                            } else {
                                Icons.Rounded.LocalShipping
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = parcel.latestEventText.ifBlank { status.displayName },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (parcel.estimatedDeliveryText.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = parcel.estimatedDeliveryText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
