package io.appfactory.splitledger.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.splitledger.data.preferences.AppThemeMode
import io.appfactory.splitledger.platform.AppTier
import io.appfactory.splitledger.platform.ShareFileHelper

private val QUICK_CURRENCY_CODES = listOf("USD", "EUR", "GBP", "JPY", "CHF", "CAD", "AUD", "INR")
private val DEFAULT_TIP_OPTIONS = listOf(0, 10, 15, 18, 20)
private val DEFAULT_TAX_OPTIONS = listOf(0, 5, 8, 10)
private const val PLAY_LISTING_URL = "https://play.google.com/store/apps/details?id=io.appfactory.splitledger"
private const val REPO_RELEASES_URL = "https://github.com/maansinghsidhu/split-ledger/releases"

@Composable
internal fun SubscriptionPlanSummaryCard(
    state: SettingsUiState,
    onOpenSubscription: () -> Unit,
    onRestorePurchases: () -> Unit,
) {
    val isPro = state.tier == AppTier.PRO
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isPro) "SplitLedger Pro Vision Active" else "SplitLedger Free Plan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text =
                        if (isPro) {
                            "Itemized OCR, Tap-to-Claim boxes, and PDF tax packets unlocked."
                        } else {
                            "Compare Free vs Pro Vision features or explore monthly & lifetime plans."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpenSubscription, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(
                        text = if (isPro) "Manage Plan" else "Upgrade & Compare",
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(onClick = onRestorePurchases, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Restore")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PreferencesCard(
    state: SettingsUiState,
    onPrefAction: (SettingsPrefAction) -> Unit,
    onOpenCurrencyPicker: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("PREFERENCES", style = MaterialTheme.typography.labelSmall)
            ThemeAndCurrencySelectors(
                themeMode = state.settings.themeMode,
                defaultCurrency = state.settings.defaultCurrency,
                onPrefAction = onPrefAction,
                onOpenCurrencyPicker = onOpenCurrencyPicker,
            )
            TipAndTaxPresetSelectors(
                defaultTipPercent = state.settings.defaultTipPercent,
                defaultTaxPercent = state.settings.defaultTaxPercent,
                onPrefAction = onPrefAction,
            )
            PreferenceSwitchRow(
                title = "Haptic Feedback",
                subtitle = "Subtle tactile confirmation when claiming receipt lines or settling",
                checked = state.settings.hapticsEnabled,
                onCheckedChange = { onPrefAction(SettingsPrefAction.SetHapticsEnabled(it)) },
            )
            PreferenceSwitchRow(
                title = "Material You Dynamic Palette",
                subtitle = "Optional Android 12+ wallpaper tint over Swiss Utility colors",
                checked = state.settings.dynamicColor,
                onCheckedChange = { onPrefAction(SettingsPrefAction.SetDynamicColor(it)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeAndCurrencySelectors(
    themeMode: AppThemeMode,
    defaultCurrency: String,
    onPrefAction: (SettingsPrefAction) -> Unit,
    onOpenCurrencyPicker: () -> Unit,
) {
    Text("Appearance Theme", style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AppThemeMode.entries.forEach { mode ->
            val label =
                when (mode) {
                    AppThemeMode.SYSTEM -> "System"
                    AppThemeMode.LIGHT -> "Light"
                    AppThemeMode.DARK -> "Dark"
                }
            FilterChip(
                selected = themeMode == mode,
                onClick = { onPrefAction(SettingsPrefAction.SetThemeMode(mode)) },
                label = { Text(label) },
            )
        }
    }

    Text("Default Ledger Currency", style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val quickCodes =
            if (defaultCurrency in QUICK_CURRENCY_CODES) {
                QUICK_CURRENCY_CODES
            } else {
                QUICK_CURRENCY_CODES + defaultCurrency
            }
        quickCodes.forEach { code ->
            FilterChip(
                selected = defaultCurrency == code,
                onClick = { onPrefAction(SettingsPrefAction.SetDefaultCurrency(code)) },
                label = { Text(code) },
            )
        }
        FilterChip(
            selected = false,
            onClick = onOpenCurrencyPicker,
            label = { Text("All 32…") },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TipAndTaxPresetSelectors(
    defaultTipPercent: Int,
    defaultTaxPercent: Int,
    onPrefAction: (SettingsPrefAction) -> Unit,
) {
    Text("Default Tip % & Tax % Presets", style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DEFAULT_TIP_OPTIONS.forEach { pct ->
            FilterChip(
                selected = defaultTipPercent == pct,
                onClick = { onPrefAction(SettingsPrefAction.SetDefaultTipPercent(pct)) },
                label = { Text("Tip $pct%") },
            )
        }
        DEFAULT_TAX_OPTIONS.forEach { pct ->
            FilterChip(
                selected = defaultTaxPercent == pct,
                onClick = { onPrefAction(SettingsPrefAction.SetDefaultTaxPercent(pct)) },
                label = { Text("Tax $pct%") },
            )
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {}
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
internal fun DataAndPrivacyCard(
    onExportJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onExportCsv: () -> Unit,
    onClearCache: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("DATA & PRIVACY", style = MaterialTheme.typography.labelSmall)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onExportJson, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export JSON", maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(onClick = onRestoreJson, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore")
                }
            }
            OutlinedButton(onClick = onExportCsv, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Export All Expenses (.csv)")
            }
            OutlinedButton(onClick = onClearCache, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Clear Temporary Export Cache")
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onOpenPrivacyPolicy, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Policy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Privacy Policy", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(onClick = onOpenTerms, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("Terms of Service", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AboutAndGrowthCard(
    context: Context,
    state: SettingsUiState,
    onOpenLicenses: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val storeUrl = if (state.isFossFlavor) REPO_RELEASES_URL else PLAY_LISTING_URL
    val editionLabel = if (state.isFossFlavor) "Open-Source FOSS Edition" else "Google Play Edition"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ABOUT & SUPPORT", style = MaterialTheme.typography.labelSmall)
            Text(
                text = "SplitLedger ${state.appVersionLabel} · $editionLabel",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = "Tracked locally: ${state.groupCount} group(s), ${state.expenseCount} expense(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { openExternalUrl(context, storeUrl, onNotify) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.StarOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (state.isFossFlavor) "GitHub Releases" else "Rate App")
                }
                OutlinedButton(
                    onClick = {
                        ShareFileHelper.sharePlainText(
                            context = context,
                            text = "Split bills & scan receipts offline with SplitLedger: $storeUrl",
                            subject = "SplitLedger — Offline Expense & Receipt Splitter",
                            chooserTitle = "Share SplitLedger",
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share App")
                }
                OutlinedButton(
                    onClick = { sendFeedbackEmail(context, state.appVersionLabel, onNotify) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Feedback, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Feedback")
                }
                TextButton(onClick = onOpenLicenses, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Open-Source Licenses")
                }
            }
        }
    }
}

@Composable
internal fun DeveloperPreviewAccordionCard(
    state: SettingsUiState,
    onToggleProPreview: (Boolean) -> Unit,
    onActivateDemoProfile: () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val isPro = state.tier == AppTier.PRO

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = { expanded = !expanded },
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Developer / Preview Tools", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Tap to expand offline tier & demo profile controls",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                    )
                }
            }

            if (expanded) {
                PreferenceSwitchRow(
                    title = "Preview Mode (Free <-> Pro)",
                    subtitle = "Switch locally between Free Tier and Pro Vision workflows",
                    checked = isPro,
                    onCheckedChange = onToggleProPreview,
                )
                if (!state.isFossFlavor && !state.authCapabilities.isLiveGoogleFirebaseConfigured) {
                    OutlinedButton(
                        onClick = onActivateDemoProfile,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text("Configure Local Demo Profile")
                    }
                }
            }
        }
    }
}

private fun openExternalUrl(
    context: Context,
    url: String,
    onNotify: (String) -> Unit,
) {
    val opened =
        runCatching {
            val intent =
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            context.startActivity(intent)
        }.isSuccess
    if (!opened) {
        onNotify("No browser available to open link.")
    }
}

private fun sendFeedbackEmail(
    context: Context,
    versionLabel: String,
    onNotify: (String) -> Unit,
) {
    val sent =
        runCatching {
            val mailUri =
                Uri.parse(
                    "mailto:support@appfactory.io?subject=" +
                        Uri.encode("SplitLedger Feedback ($versionLabel)"),
                )
            val intent =
                Intent(Intent.ACTION_SENDTO, mailUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            context.startActivity(intent)
        }.isSuccess
    if (!sent) {
        onNotify("No email app found — share feedback on GitHub Issues.")
    }
}
