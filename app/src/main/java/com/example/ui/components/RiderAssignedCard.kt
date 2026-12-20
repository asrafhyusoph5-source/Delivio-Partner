package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.Order
import com.example.ui.theme.LocalDelivioColors
import com.example.ui.theme.StatusOpenGreen
import com.example.util.PhoneDialer

@Composable
fun RiderAssignedCard(
    order: Order,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    currentTime: Long = System.currentTimeMillis(),
    onRequestRiderAgain: ((Order) -> Unit)? = null
) {
    val context = LocalContext.current
    val customColors = LocalDelivioColors.current
    val riderName = order.effectiveRiderName.ifBlank { "Delivery Rider" }
    val riderPhone = order.effectiveRiderPhone
    val riderPhotoUrl = order.effectiveRiderPhotoUrl
    val vehicle = order.effectiveRiderVehicle.ifBlank { "Motorcycle" }
    val plate = order.effectiveRiderPlate
    val stepText = order.riderStepDisplayText()
    val hasArrived = order.riderStep.trim().equals("at_merchant", ignoreCase = true)

    val containerColor = if (hasArrived) Color(0xFFDCFCE7) else MaterialTheme.colorScheme.surface
    val borderColor = if (hasArrived) StatusOpenGreen.copy(alpha = 0.55f) else customColors.accent.copy(alpha = 0.35f)
    val statusColor = if (hasArrived) Color(0xFF15803D) else customColors.accent
    val avatarSize = if (compact) 40.dp else 48.dp

    Card(
        shape = RoundedCornerShape(if (compact) 12.dp else 16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag(if (compact) "rider_assigned_card_${order.id}" else "detail_rider_assigned_card")
    ) {
        Column(modifier = Modifier.padding(if (compact) 12.dp else 16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = if (compact) 8.dp else 10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (hasArrived) StatusOpenGreen else customColors.accent
                ) {
                    Text(
                        text = "Rider assigned",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (hasArrived) Color.White else customColors.onAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stepText,
                    fontSize = if (compact) 12.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    modifier = Modifier.testTag(if (compact) "rider_step_text_${order.id}" else "detail_rider_step_text")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (riderPhotoUrl.isNotBlank()) {
                        SubcomposeAsyncImage(
                            model = riderPhotoUrl,
                            contentDescription = "Photo of rider $riderName",
                            contentScale = ContentScale.Crop,
                            loading = {
                                RiderAvatarFallback(size = avatarSize)
                            },
                            error = {
                                RiderAvatarFallback(size = avatarSize)
                            },
                            modifier = Modifier
                                .size(avatarSize)
                                .clip(CircleShape)
                                .testTag(if (compact) "rider_photo_${order.id}" else "detail_rider_photo")
                        )
                    } else {
                        RiderAvatarFallback(size = avatarSize)
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = riderName,
                            style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val vehicleLine = if (plate.isNotBlank()) "$vehicle • $plate" else vehicle
                        Text(
                            text = vehicleLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (riderPhone.isNotBlank()) {
                    FilledIconButton(
                        onClick = { PhoneDialer.dial(context, riderPhone) },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = StatusOpenGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag(if (compact) "orders_call_rider_btn_${order.id}" else "call_rider_btn")
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = "Call Rider")
                    }
                }
            }

            if (!compact && onRequestRiderAgain != null && order.canRequestRiderAgain(currentTime)) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onRequestRiderAgain(order) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("detail_request_rider_again_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Request rider again", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun RiderAvatarFallback(size: androidx.compose.ui.unit.Dp) {
    val customColors = LocalDelivioColors.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(customColors.accentTint),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.DirectionsBike,
            contentDescription = "Rider",
            tint = customColors.accent,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}

@Composable
fun RiderWaitingHandoverBanner(
    order: Order,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFDCFCE7),
        border = BorderStroke(1.5.dp, Color(0xFF16A34A)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("rider_waiting_handover_banner_${order.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Rider waiting",
                    tint = Color(0xFF15803D),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Rider is waiting. Hand over the order",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF14532D)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Give rider order number:",
                        fontSize = 11.sp,
                        color = Color(0xFF166534)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF15803D)
            ) {
                Text(
                    text = order.formattedOrderNumber,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}
