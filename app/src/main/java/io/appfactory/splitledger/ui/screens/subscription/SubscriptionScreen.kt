package io.appfactory.splitledger.ui.screens.subscription

import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.splitledger.R
import io.appfactory.splitledger.platform.AppTier
import io.appfactory.splitledger.ui.LocalizedText
import io.appfactory.splitledger.ui.components.TierBadgePill
import io.appfactory.splitledger.ui.resolveLocalizedText

private data class FeatureRowSpec(
    @StringRes val featureRes: Int,
    val freeIncluded: Boolean,
    val proIncluded: Boolean,
)

private val FeatureComparisonRows =
    listOf(
        FeatureRowSpec(R.string.sub_feat_1, freeIncluded = true, proIncluded = true),
        FeatureRowSpec(R.string.sub_feat_2, freeIncluded = true, proIncluded = true),
        FeatureRowSpec(R.string.sub_feat_3, freeIncluded = true, proIncluded = true),
        FeatureRowSpec(R.string.sub_feat_4, freeIncluded = false, proIncluded = true),
        FeatureRowSpec(R.string.sub_feat_5, freeIncluded = false, proIncluded = true),
        FeatureRowSpec(R.string.sub_feat_6, freeIncluded = false, proIncluded = true),
    )

private const val PLAY_SUBSCRIPTIONS_URL =
    "https://play.google.com/store/account/subscriptions?package=io.appfactory.splitledger"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    currentTier: AppTier,
    isBillingLive: Boolean,
    isFossFlavor: Boolean,
    statusMessage: String?,
    onClearStatus: () -> Unit,
    onSelectUpgradePlan: (BillingPlanOption) -> Unit,
    onTogglePreviewPro: (Boolean) -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    statusText: LocalizedText? = null,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var selectedPlan by rememberSaveable { mutableStateOf(BillingPlanOption.YEARLY) }

    LaunchedEffect(statusMessage, statusText) {
        val msg = context.resolveLocalizedText(statusText, statusMessage) ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearStatus()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            SubscriptionTopBar(currentTier = currentTier, onBack = onBack)
        },
    ) { innerPadding ->
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SubscriptionPrismHero()
            ActivePlanStatusCard(currentTier = currentTier, isBillingLive = isBillingLive)
            PlanSelectionList(
                selectedPlan = selectedPlan,
                onSelectPlan = { selectedPlan = it },
            )
            FeatureComparisonMatrix()
            SubscriptionActionsSection(
                currentTier = currentTier,
                isBillingLive = isBillingLive,
                isFossFlavor = isFossFlavor,
                selectedPlan = selectedPlan,
                onSelectUpgradePlan = onSelectUpgradePlan,
                onTogglePreviewPro = onTogglePreviewPro,
                onRestorePurchases = onRestorePurchases,
                onManageSubscription = {
                    runCatching {
                        val intent =
                            Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_SUBSCRIPTIONS_URL)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        context.startActivity(intent)
                    }
                },
            )
            SubscriptionLegalFooter(
                isFossFlavor = isFossFlavor,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                onOpenTerms = onOpenTerms,
            )
        }
    }
}

@Composable
private fun SubscriptionPrismHero() {
    val cobalt = MaterialTheme.colorScheme.primary
    val emerald = MaterialTheme.colorScheme.secondary
    val amber = MaterialTheme.colorScheme.tertiary

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                val frameW = (size.width * 0.42f).coerceAtMost(184.dp.toPx())
                val frameH = size.height * 0.78f
                val left = (size.width - frameW) * 0.5f
                val top = (size.height - frameH) * 0.5f
                drawRoundRect(
                    color = cobalt.copy(alpha = 0.08f),
                    topLeft = Offset(left, top),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(8.dp.toPx()),
                )
                drawRoundRect(
                    color = cobalt,
                    topLeft = Offset(left, top),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(8.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                val scanY = top + frameH * 0.48f
                drawLine(
                    color = emerald,
                    start = Offset(left - 10.dp.toPx(), scanY),
                    end = Offset(left + frameW + 10.dp.toPx(), scanY),
                    strokeWidth = 2.5.dp.toPx(),
                )
                drawRect(
                    color = amber.copy(alpha = 0.25f),
                    topLeft = Offset(left + 14.dp.toPx(), top + 12.dp.toPx()),
                    size = Size(frameW - 28.dp.toPx(), 12.dp.toPx()),
                )
            }
            Text(
                text = stringResource(R.string.pro_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.sub_hero_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ActivePlanStatusCard(
    currentTier: AppTier,
    isBillingLive: Boolean,
) {
    val isPro = currentTier == AppTier.PRO
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color =
        if (isPro) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint =
                if (isPro) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(if (isPro) R.string.sub_current_pro else R.string.sub_current_free),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text =
                    stringResource(
                        when {
                            isPro && isBillingLive -> R.string.sub_desc_pro_live
                            isPro -> R.string.sub_desc_pro_preview
                            isBillingLive -> R.string.sub_desc_free_live
                            else -> R.string.sub_desc_free_preview
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PlanSelectionList(
    selectedPlan: BillingPlanOption,
    onSelectPlan: (BillingPlanOption) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.sub_choose_plan), style = MaterialTheme.typography.labelSmall)
        BillingPlanOption.entries.forEach { plan ->
            val selected = selectedPlan == plan
            Surface(
                onClick = { onSelectPlan(plan) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                color =
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border =
                BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color =
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                shape = MaterialTheme.shapes.medium,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(stringResource(plan.titleRes), style = MaterialTheme.typography.titleMedium)
                            plan.badgeRes?.let { badgeResId ->
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = MaterialTheme.shapes.extraSmall,
                                ) {
                                    Text(
                                        text = stringResource(badgeResId),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(plan.periodNoteRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(plan.priceLabelRes),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureComparisonMatrix() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.sub_matrix_header),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(R.string.sub_col_free),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(60.dp),
                )
                Text(
                    stringResource(R.string.sub_col_pro),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(42.dp),
                )
            }
            HorizontalDivider()
            FeatureComparisonRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(row.featureRes),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Box(modifier = Modifier.width(60.dp), contentAlignment = Alignment.Center) {
                        ComparisonMark(included = row.freeIncluded)
                    }
                    Box(modifier = Modifier.width(42.dp), contentAlignment = Alignment.Center) {
                        ComparisonMark(included = row.proIncluded)
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonMark(included: Boolean) {
    if (included) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = stringResource(R.string.sub_included_cd),
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp),
        )
    } else {
        Icon(
            imageVector = Icons.Outlined.Remove,
            contentDescription = stringResource(R.string.sub_not_included_cd),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun SubscriptionActionsSection(
    currentTier: AppTier,
    isBillingLive: Boolean,
    isFossFlavor: Boolean,
    selectedPlan: BillingPlanOption,
    onSelectUpgradePlan: (BillingPlanOption) -> Unit,
    onTogglePreviewPro: (Boolean) -> Unit,
    onRestorePurchases: () -> Unit,
    onManageSubscription: () -> Unit,
) {
    val isPro = currentTier == AppTier.PRO
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = {
                if (isBillingLive) {
                    onSelectUpgradePlan(selectedPlan)
                } else {
                    onTogglePreviewPro(!isPro)
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            val label =
                when {
                    isBillingLive ->
                        stringResource(
                            R.string.sub_cta_upgrade,
                            stringResource(selectedPlan.titleRes),
                            stringResource(selectedPlan.priceLabelRes),
                        )
                    isPro -> stringResource(R.string.sub_cta_return_free)
                    else -> stringResource(R.string.sub_cta_activate_preview)
                }
            Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onRestorePurchases,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.sub_restore_purchases), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (!isFossFlavor) {
                OutlinedButton(
                    onClick = onManageSubscription,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.settings_manage_plan), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SubscriptionLegalFooter(
    isFossFlavor: Boolean,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(if (isFossFlavor) R.string.sub_legal_foss else R.string.sub_legal_play),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onOpenPrivacyPolicy) { Text(stringResource(R.string.settings_privacy_policy)) }
            TextButton(onClick = onOpenTerms) { Text(stringResource(R.string.settings_terms_of_service)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubscriptionTopBar(
    currentTier: AppTier,
    onBack: () -> Unit,
) {
    TopAppBar(
        title = {
            Text(
                stringResource(R.string.sub_screen_title),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                )
            }
        },
        actions = {
            TierBadgePill(tier = currentTier, modifier = Modifier.padding(end = 12.dp))
        },
        colors =
        TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
        ),
    )
}
