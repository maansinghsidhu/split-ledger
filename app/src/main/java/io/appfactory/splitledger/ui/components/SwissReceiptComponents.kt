package io.appfactory.splitledger.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.splitledger.R
import io.appfactory.splitledger.platform.AppTier
import io.appfactory.splitledger.ui.theme.TabularMoneyTextStyle
import kotlin.math.roundToInt

@Composable
fun SerratedReceiptCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    showSerratedEdges: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val verticalPad = if (showSerratedEdges) 24.dp else 16.dp
    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .drawBehind {
                val stroke = Stroke(width = 1.dp.toPx())
                if (showSerratedEdges) {
                    val toothW = 12.dp.toPx()
                    val toothH = 8.dp.toPx().coerceAtMost(size.height * 0.25f)
                    val path = buildSerratedReceiptPath(size.width, size.height, toothW, toothH)
                    drawPath(path, color = containerColor)
                    drawPath(path, color = borderColor, style = stroke)
                } else {
                    val radius = CornerRadius(12.dp.toPx())
                    drawRoundRect(color = containerColor, cornerRadius = radius)
                    drawRoundRect(color = borderColor, cornerRadius = radius, style = stroke)
                }
            },
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = verticalPad),
            content = content,
        )
    }
}

private fun buildSerratedReceiptPath(
    width: Float,
    height: Float,
    targetToothWidth: Float,
    toothHeight: Float,
): Path {
    val teethCount = (width / targetToothWidth.coerceAtLeast(1f)).roundToInt().coerceAtLeast(1)
    val stepW = width / teethCount
    return Path().apply {
        moveTo(0f, toothHeight)
        for (i in 0 until teethCount) {
            val startX = i * stepW
            val midX = startX + stepW * 0.5f
            val endX = if (i == teethCount - 1) width else (i + 1) * stepW
            lineTo(midX, 0f)
            lineTo(endX, toothHeight)
        }
        lineTo(width, height - toothHeight)
        for (i in teethCount - 1 downTo 0) {
            val endX = if (i == teethCount - 1) width else (i + 1) * stepW
            val midX = endX - stepW * 0.5f
            val startX = i * stepW
            lineTo(midX, height)
            lineTo(startX, height - toothHeight)
        }
        close()
    }
}

@Composable
fun TabularAmountText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleMedium,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style =
        style.merge(
            TabularMoneyTextStyle.copy(
                fontSize = style.fontSize,
                lineHeight = style.lineHeight,
                fontWeight = style.fontWeight ?: FontWeight.SemiBold,
            ),
        ),
    )
}

@Composable
fun SwissRuleDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
fun TierBadgePill(
    tier: AppTier,
    modifier: Modifier = Modifier,
) {
    val isPro = tier == AppTier.PRO
    val bg =
        if (isPro) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    val fg =
        if (isPro) {
            MaterialTheme.colorScheme.onTertiaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    Surface(
        modifier = modifier,
        color = bg,
        shape = MaterialTheme.shapes.extraSmall,
    ) {
        Text(
            text = stringResource(if (isPro) R.string.tier_pro_vision else R.string.tier_free),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun SwissLedgerSectionHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier =
                    Modifier
                        .size(width = 8.dp, height = 8.dp)
                        .background(MaterialTheme.colorScheme.primary),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = eyebrow.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun ReceiptTapeHeaderBar(
    leftLabel: String,
    rightLabel: String,
    modifier: Modifier = Modifier,
) {
    val ruleColor = MaterialTheme.colorScheme.outline
    Canvas(modifier = modifier.fillMaxWidth().height(1.dp)) {
        drawLine(
            color = ruleColor,
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            strokeWidth = 1.dp.toPx(),
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = leftLabel.uppercase(),
            modifier = Modifier.weight(1f, fill = false),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = rightLabel.uppercase(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProPreviewBottomSheet(
    currentTier: AppTier,
    isBillingLive: Boolean,
    onToggleTier: (AppTier) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.pro_sheet_title),
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
            Text(
                text =
                stringResource(
                    if (isBillingLive) {
                        R.string.pro_sheet_desc_billing
                    } else {
                        R.string.pro_sheet_desc_preview
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            ProFeatureLine(stringResource(R.string.pro_feature_1))
            ProFeatureLine(stringResource(R.string.pro_feature_2))
            ProFeatureLine(stringResource(R.string.pro_feature_3))
            ProFeatureLine(stringResource(R.string.pro_feature_4))

            Spacer(modifier = Modifier.height(4.dp))
            ProPreviewSheetActions(
                currentTier = currentTier,
                onToggleTier = onToggleTier,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
private fun ProPreviewSheetActions(
    currentTier: AppTier,
    onToggleTier: (AppTier) -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) {
            Text(
                stringResource(
                    if (currentTier == AppTier.PRO) {
                        R.string.pro_action_keep_pro
                    } else {
                        R.string.pro_action_keep_free
                    },
                ),
            )
        }
        Button(
            onClick = {
                val next = if (currentTier == AppTier.PRO) AppTier.FREE else AppTier.PRO
                onToggleTier(next)
                onDismiss()
            },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) {
            Text(
                stringResource(
                    if (currentTier == AppTier.PRO) {
                        R.string.pro_action_switch_free
                    } else {
                        R.string.pro_action_preview_now
                    },
                ),
            )
        }
    }
}

@Composable
private fun ProFeatureLine(label: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
