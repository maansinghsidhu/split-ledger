package io.appfactory.splitledger.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.appfactory.splitledger.R
import io.appfactory.splitledger.domain.math.MoneyFormatter
import io.appfactory.splitledger.domain.model.LedgerMember
import io.appfactory.splitledger.domain.model.ReceiptLineItem
import io.appfactory.splitledger.ui.theme.MemberClaimPalette
import io.appfactory.splitledger.ui.theme.SplitAmberDark
import io.appfactory.splitledger.ui.theme.SplitAmberTextLight
import kotlin.math.roundToInt

/**
 * Interactive visual receipt overlay where diners tap directly on detected OCR bounding boxes
 * over the receipt image to claim dishes and see live proportional per-person shares.
 */
@Composable
fun TapToClaimVisualReceiptOverlay(
    receiptBitmap: Bitmap?,
    lineItems: List<ReceiptLineItem>,
    members: List<LedgerMember>,
    activeClaimantId: Long?,
    currencyCode: String,
    onSelectClaimant: (Long) -> Unit,
    onToggleItemClaim: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val memberColorMap =
        members.mapIndexed { idx, member ->
            member.id to MemberClaimPalette[idx % MemberClaimPalette.size]
        }.toMap()
    val membersById = members.associateBy { it.id }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.overlay_title),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.overlay_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        DinerClaimSelectorStrip(
            members = members,
            memberColorMap = memberColorMap,
            activeClaimantId = activeClaimantId,
            onSelectClaimant = onSelectClaimant,
        )

        if (receiptBitmap != null) {
            val aspectRatio =
                (receiptBitmap.width.toFloat() / receiptBitmap.height.coerceAtLeast(1)).coerceIn(0.45f, 1.4f)
            Surface(
                modifier = Modifier.fillMaxWidth().aspectRatio(aspectRatio),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val containerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                    val containerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                    Image(
                        bitmap = receiptBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.overlay_receipt_cd),
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )
                    val validBoxedItems =
                        lineItems.filter { item ->
                            val b = item.box ?: return@filter false
                            b.leftNorm.isFinite() &&
                                b.topNorm.isFinite() &&
                                b.rightNorm.isFinite() &&
                                b.bottomNorm.isFinite()
                        }
                    validBoxedItems.forEachIndexed { idx, item ->
                        val prevBottom = validBoxedItems.getOrNull(idx - 1)?.box?.bottomNorm
                        val nextTop = validBoxedItems.getOrNull(idx + 1)?.box?.topNorm
                        ReceiptOverlayBoundingBox(
                            index = idx,
                            item = item,
                            containerW = containerW,
                            containerH = containerH,
                            prevBottomNorm = prevBottom,
                            nextTopNorm = nextTop,
                            activeClaimantId = activeClaimantId,
                            currencyCode = currencyCode,
                            memberColorMap = memberColorMap,
                            membersById = membersById,
                            onToggleItemClaim = { onToggleItemClaim(item.id) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DinerClaimSelectorStrip(
    members: List<LedgerMember>,
    memberColorMap: Map<Long, Color>,
    activeClaimantId: Long?,
    onSelectClaimant: (Long) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        members.forEach { member ->
            val isSelected = member.id == activeClaimantId
            val dotColor = memberColorMap[member.id] ?: MaterialTheme.colorScheme.primary
            val activeDinerDesc = stringResource(R.string.overlay_active_diner_cd, member.name)
            Surface(
                modifier =
                Modifier
                    .heightIn(min = 48.dp)
                    .semantics {
                        role = Role.Tab
                        selected = isSelected
                        contentDescription = activeDinerDesc
                    }
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectClaimant(member.id)
                    },
                shape = MaterialTheme.shapes.small,
                color = if (isSelected) dotColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                border =
                BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) dotColor else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = member.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

private data class OverlaySlotBounds(
    val leftPx: Int,
    val touchTopPx: Int,
    val widthDp: androidx.compose.ui.unit.Dp,
    val touchHeightDp: androidx.compose.ui.unit.Dp,
    val visualHeightDp: androidx.compose.ui.unit.Dp,
    val spansPriceColumn: Boolean,
)

private data class OverlaySlotRequest(
    val box: io.appfactory.splitledger.domain.model.ReceiptBoundingBox,
    val containerW: Float,
    val containerH: Float,
    val density: Float,
    val prevBottomNorm: Float?,
    val nextTopNorm: Float?,
)

private fun computeOverlaySlotBounds(req: OverlaySlotRequest): OverlaySlotBounds {
    val safeLeft = req.box.leftNorm.coerceIn(0f, 1f)
    val safeTop = req.box.topNorm.coerceIn(0f, 1f)
    val safeRight = req.box.rightNorm.coerceIn(safeLeft, 1f)
    val safeBottom = req.box.bottomNorm.coerceIn(safeTop, 1f)
    val containerWInt = req.containerW.roundToInt().coerceAtLeast(1)
    val minBoxPx = (48f * req.density).roundToInt().coerceAtMost(containerWInt)
    val rawLeftPx = (safeLeft * req.containerW).roundToInt()
    val maxLeftPx = (containerWInt - minBoxPx).coerceAtLeast(0)
    val leftPx = rawLeftPx.coerceIn(0, maxLeftPx)
    val maxAvailWidthDp = ((containerWInt - leftPx) / req.density).dp.coerceAtLeast(48.dp)
    val rawWidthDp = ((safeRight - safeLeft) * req.containerW / req.density).dp.coerceAtLeast(48.dp)
    val widthDp = minOf(rawWidthDp, maxAvailWidthDp)
    val visualHeightDp = ((safeBottom - safeTop) * req.containerH / req.density).dp.coerceAtLeast(28.dp)

    val visualTopPx = (safeTop * req.containerH).roundToInt()
    val visualBottomPx = (safeBottom * req.containerH).roundToInt()
    val midAbovePx =
        req.prevBottomNorm
            ?.takeIf { it.isFinite() }
            ?.let { (((it.coerceIn(0f, 1f) + safeTop) * 0.5f) * req.containerH).roundToInt() }
            ?: 0
    val midBelowPx =
        req.nextTopNorm
            ?.takeIf { it.isFinite() }
            ?.let { (((safeBottom + it.coerceIn(0f, 1f)) * 0.5f) * req.containerH).roundToInt() }
            ?: req.containerH.roundToInt()
    val minTouchPx = (48f * req.density).roundToInt()
    val maxSlotPx = (midBelowPx - midAbovePx).coerceAtLeast(1)
    val touchHeightPx =
        if (maxSlotPx >= minTouchPx) {
            minOf(maxSlotPx, maxOf(visualBottomPx - visualTopPx, minTouchPx))
        } else {
            maxOf(visualBottomPx - visualTopPx, minTouchPx)
        }
    val touchTopPx =
        if (maxSlotPx >= minTouchPx) {
            ((visualTopPx + visualBottomPx - touchHeightPx) / 2)
                .coerceIn(midAbovePx, (midBelowPx - touchHeightPx).coerceAtLeast(midAbovePx))
        } else {
            ((visualTopPx + visualBottomPx - touchHeightPx) / 2).coerceAtLeast(0)
        }
    val touchHeightDp = (touchHeightPx / req.density).dp
    return OverlaySlotBounds(
        leftPx = leftPx,
        touchTopPx = touchTopPx,
        widthDp = widthDp,
        touchHeightDp = touchHeightDp,
        visualHeightDp = visualHeightDp,
        spansPriceColumn = safeRight > 0.65f,
    )
}

@Composable
private fun ReceiptOverlayBoundingBox(
    index: Int,
    item: ReceiptLineItem,
    containerW: Float,
    containerH: Float,
    prevBottomNorm: Float?,
    nextTopNorm: Float?,
    activeClaimantId: Long?,
    currencyCode: String,
    memberColorMap: Map<Long, Color>,
    membersById: Map<Long, LedgerMember>,
    onToggleItemClaim: () -> Unit,
) {
    val box = item.box ?: return
    val hasFiniteBounds =
        box.leftNorm.isFinite() && box.topNorm.isFinite() && box.rightNorm.isFinite() && box.bottomNorm.isFinite()
    if (!hasFiniteBounds) return
    val density = LocalDensity.current.density
    val haptics = LocalHapticFeedback.current
    val bounds =
        computeOverlaySlotBounds(
            OverlaySlotRequest(
                box = box,
                containerW = containerW,
                containerH = containerH,
                density = density,
                prevBottomNorm = prevBottomNorm,
                nextTopNorm = nextTopNorm,
            ),
        )

    val claimedByActive = activeClaimantId != null && activeClaimantId in item.claimedByMemberIds
    val primaryColor =
        item.claimedByMemberIds.firstOrNull()?.let { memberColorMap[it] } ?: MaterialTheme.colorScheme.tertiary
    val fill by animateColorAsState(
        targetValue = resolveBoxFillColor(claimedByActive, item.claimedByMemberIds.isNotEmpty(), primaryColor),
        label = "claimBoxFill",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (claimedByActive) 2.dp else 1.25.dp,
        label = "claimBoxBorder",
    )
    val strokeColor = if (item.claimedByMemberIds.isNotEmpty()) primaryColor else MaterialTheme.colorScheme.tertiary
    val claimStateText = resolveClaimStateDescription(item.claimedByMemberIds, membersById)
    val priceText = MoneyFormatter.formatMinor(item.lineTotalMinor, currencyCode)
    val itemContentDesc = stringResource(R.string.overlay_claim_item_cd, index + 1, item.name, priceText)

    Box(
        modifier =
        Modifier
            .absoluteOffset { IntOffset(bounds.leftPx, bounds.touchTopPx) }
            .widthIn(min = 48.dp)
            .size(width = bounds.widthDp, height = bounds.touchHeightDp)
            .semantics {
                role = Role.Button
                stateDescription = claimStateText
                contentDescription = itemContentDesc
            }
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleItemClaim()
            },
        contentAlignment = Alignment.Center,
    ) {
        val priceClearanceDp = computePriceClearanceDp(bounds)
        val badgeAlignment = badgeAlignmentFor(bounds)
        Box(
            modifier =
            Modifier
                .width(bounds.widthDp)
                .heightIn(min = bounds.visualHeightDp)
                .background(fill, RoundedCornerShape(4.dp))
                .border(borderWidth, strokeColor, RoundedCornerShape(4.dp))
                .absolutePadding(left = 6.dp, top = 2.dp, right = priceClearanceDp, bottom = 2.dp),
            contentAlignment = badgeAlignment,
        ) {
            ClaimBoxBadgeChips(item, memberColorMap, membersById)
        }
    }
}

private fun computePriceClearanceDp(bounds: OverlaySlotBounds): androidx.compose.ui.unit.Dp {
    val width = bounds.widthDp
    return when {
        bounds.spansPriceColumn && width > 120.dp ->
            (width * 0.30f).coerceIn(58.dp, 92.dp)
        bounds.spansPriceColumn -> 48.dp
        else -> 6.dp
    }
}

private fun badgeAlignmentFor(bounds: OverlaySlotBounds): Alignment {
    val narrowPriceColumn = bounds.spansPriceColumn && bounds.widthDp <= 120.dp
    return if (narrowPriceColumn) AbsoluteAlignment.CenterLeft else AbsoluteAlignment.CenterRight
}

@Composable
private fun resolveBoxFillColor(
    claimedByActive: Boolean,
    hasAnyClaimant: Boolean,
    primaryColor: Color,
): Color = when {
    claimedByActive -> primaryColor.copy(alpha = 0.24f)
    hasAnyClaimant -> primaryColor.copy(alpha = 0.14f)
    else -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f)
}

@Composable
private fun resolveClaimStateDescription(
    claimedIds: Set<Long>,
    membersById: Map<Long, LedgerMember>,
): String {
    if (claimedIds.isEmpty()) return stringResource(R.string.overlay_unclaimed)
    val names = claimedIds.mapNotNull { membersById[it]?.name }
    return if (names.isEmpty()) {
        stringResource(R.string.overlay_claimed)
    } else {
        stringResource(R.string.overlay_claimed_by, names.joinToString(", "))
    }
}

@Composable
private fun ClaimBoxBadgeChips(
    item: ReceiptLineItem,
    memberColorMap: Map<Long, Color>,
    membersById: Map<Long, LedgerMember>,
) {
    if (item.claimedByMemberIds.isNotEmpty()) {
        val visibleIds = item.claimedByMemberIds.take(3)
        val extraCount = item.claimedByMemberIds.size - visibleIds.size
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            visibleIds.forEach { claimantId ->
                val tagColor = memberColorMap[claimantId] ?: MaterialTheme.colorScheme.primary
                val initials = membersById[claimantId]?.name?.take(1)?.uppercase() ?: "?"
                Surface(color = tagColor, shape = CircleShape) {
                    Text(
                        text = initials,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (extraCount > 0) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = CircleShape) {
                    Text(
                        text = "+$extraCount",
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    } else {
        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(3.dp)) {
            Text(
                text = stringResource(R.string.overlay_tap_badge),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}

@Composable
fun ClaimableReceiptItemRow(
    item: ReceiptLineItem,
    members: List<LedgerMember>,
    activeClaimantId: Long?,
    currencyCode: String,
    onToggleClaim: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val memberColorMap =
        members.mapIndexed { idx, m -> m.id to MemberClaimPalette[idx % MemberClaimPalette.size] }.toMap()
    val membersById = members.associateBy { it.id }
    val isClaimedByActive = activeClaimantId != null && activeClaimantId in item.claimedByMemberIds

    val stateDesc =
        when {
            isClaimedByActive -> stringResource(R.string.overlay_claimed_by_active)
            item.claimedByMemberIds.isNotEmpty() -> stringResource(R.string.overlay_claimed)
            else -> stringResource(R.string.overlay_unclaimed)
        }

    Surface(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics {
                stateDescription = stateDesc
            }
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleClaim()
            },
        shape = MaterialTheme.shapes.small,
        color =
        if (isClaimedByActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border =
        BorderStroke(
            width = if (isClaimedByActive) 1.5.dp else 1.dp,
            color =
            if (isClaimedByActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val qtyPrefix = if (item.quantity > 1) "${item.quantity}x " else ""
                Text(
                    text = "$qtyPrefix${item.name}",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                ClaimantNamePills(item.claimedByMemberIds, memberColorMap, membersById)
            }
            Spacer(modifier = Modifier.width(12.dp))
            TabularAmountText(
                text = MoneyFormatter.formatMinor(item.lineTotalMinor, currencyCode),
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClaimantNamePills(
    claimedIds: Set<Long>,
    memberColorMap: Map<Long, Color>,
    membersById: Map<Long, LedgerMember>,
) {
    if (claimedIds.isEmpty()) {
        val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        val unclaimedColor = if (isDark) SplitAmberDark else SplitAmberTextLight
        Text(
            text = stringResource(R.string.overlay_unclaimed_tap),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = unclaimedColor,
        )
    } else {
        val fallbackMember = stringResource(R.string.label_member_fallback)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            claimedIds.forEach { claimantId ->
                val dotColor = memberColorMap[claimantId] ?: MaterialTheme.colorScheme.primary
                val name = membersById[claimantId]?.name ?: fallbackMember
                Surface(
                    color = dotColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, dotColor.copy(alpha = 0.65f)),
                    shape = MaterialTheme.shapes.extraSmall,
                ) {
                    Text(
                        text = name,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
