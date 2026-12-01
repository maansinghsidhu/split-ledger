package io.appfactory.splitledger.ui.screens.subscription

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.splitledger.platform.AppTier
import io.appfactory.splitledger.ui.components.TierBadgePill

enum class BillingPlanOption(
    val id: String,
    val title: String,
    val priceLabel: String,
    val periodNote: String,
    val badge: String?,
) {
    MONTHLY(
        id = "pro_monthly",
        title = "Monthly",
        priceLabel = "$3.99 / mo",
        periodNote = "Flexible month-to-month access",
        badge = null,
    ),
    YEARLY(
        id = "pro_yearly",
        title = "Yearly",
        priceLabel = "$26.99 / yr",
        periodNote = "$2.25/mo billed annually",
        badge = "SAVE 44%",
    ),
    LIFETIME(
        id = "pro_lifetime",
        title = "Lifetime",
        priceLabel = "$59.99 once",
        periodNote = "One-time purchase, zero renewals",
        badge = "ONE-TIME",
    ),
}

private data class FeatureRowSpec(
    val feature: String,
    val freeIncluded: Boolean,
    val proIncluded: Boolean,
)

private val FeatureComparisonRows =
    listOf(
        FeatureRowSpec("Unlimited groups & debt simplification", freeIncluded = true, proIncluded = true),
        FeatureRowSpec("Manual receipt splits & JSON/CSV export", freeIncluded = true, proIncluded = true),
        FeatureRowSpec("Offline converter for 32 world currencies", freeIncluded = true, proIncluded = true),
        FeatureRowSpec("On-device itemized receipt line OCR", freeIncluded = false, proIncluded = true),
        FeatureRowSpec("Tap-to-Claim receipt bounding boxes", freeIncluded = false, proIncluded = true),
        FeatureRowSpec("Batch trip receipt scanner & PDF bundle", freeIncluded = false, proIncluded = true),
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
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var selectedPlan by rememberSaveable { mutableStateOf(BillingPlanOption.YEARLY) }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearStatus()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("SplitLedger Pro", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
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
                text = "SplitLedger Pro Vision",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Automated receipt line OCR, Tap-to-Claim overlays, and batch PDF tax packets — " +
                    "100% processed offline on your device.",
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
                    text = if (isPro) "Current Plan: SplitLedger Pro Vision" else "Current Plan: SplitLedger Free",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text =
                    when {
                        isPro && isBillingLive -> "All Pro Vision & batch travel tools unlocked."
                        isPro -> "Pro Vision preview active locally across OCR, Tap-to-Claim, and PDF bundles."
                        isBillingLive -> "Core offline ledger & manual splitting included free forever."
                        else -> "Explore core features free, or activate Pro Vision preview anytime below."
                    },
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
        Text("CHOOSE A PLAN", style = MaterialTheme.typography.labelSmall)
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
                            Text(plan.title, style = MaterialTheme.typography.titleMedium)
                            if (plan.badge != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = MaterialTheme.shapes.extraSmall,
                                ) {
                                    Text(
                                        text = plan.badge,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                }
                            }
                        }
                        Text(
                            text = plan.periodNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = plan.priceLabel,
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
                    text = "FREE VS PRO COMPARISON",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.weight(1f),
                )
                Text("Free", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(44.dp))
                Text("Pro", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(36.dp))
            }
            HorizontalDivider()
            FeatureComparisonRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = row.feature,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Box(modifier = Modifier.width(44.dp), contentAlignment = Alignment.Center) {
                        ComparisonMark(included = row.freeIncluded)
                    }
                    Box(modifier = Modifier.width(36.dp), contentAlignment = Alignment.Center) {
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
            contentDescription = "Included",
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp),
        )
    } else {
        Icon(
            imageVector = Icons.Outlined.Remove,
            contentDescription = "Not included",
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
                    isBillingLive -> "Upgrade · ${selectedPlan.title} (${selectedPlan.priceLabel})"
                    isPro -> "Return to Free Tier"
                    else -> "Activate Pro Vision Preview"
                }
            Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onRestorePurchases,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text("Restore Purchases", maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (!isFossFlavor) {
                OutlinedButton(
                    onClick = onManageSubscription,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("Manage Plan", maxLines = 2, overflow = TextOverflow.Ellipsis)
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
            text =
            if (isFossFlavor) {
                "Open-source FOSS build — core features are free with zero tracking or proprietary SDKs."
            } else {
                "Play Store subscriptions auto-renew unless cancelled at least 24 hours before the end of " +
                    "the current billing period."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onOpenPrivacyPolicy) { Text("Privacy Policy") }
            TextButton(onClick = onOpenTerms) { Text("Terms of Service") }
        }
    }
}
