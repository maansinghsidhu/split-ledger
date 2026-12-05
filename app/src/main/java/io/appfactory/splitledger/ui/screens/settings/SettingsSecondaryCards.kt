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
import androidx.compose.material.icons.outlined.Language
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.splitledger.BuildConfig
import io.appfactory.splitledger.R
import io.appfactory.splitledger.data.preferences.AppThemeMode
import io.appfactory.splitledger.platform.AppLocaleManager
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
                        text =
                        stringResource(
                            if (isPro) R.string.settings_pro_active_title else R.string.settings_free_active_title,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text =
                        stringResource(
                            if (isPro) R.string.settings_pro_active_desc else R.string.settings_free_active_desc,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpenSubscription, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(
                        text =
                        stringResource(
                            if (isPro) R.string.settings_manage_plan else R.string.settings_upgrade_compare,
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(onClick = onRestorePurchases, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_restore))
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
            Text(stringResource(R.string.settings_preferences_header), style = MaterialTheme.typography.labelSmall)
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
                title = stringResource(R.string.settings_haptics_title),
                subtitle = stringResource(R.string.settings_haptics_desc),
                checked = state.settings.hapticsEnabled,
                onCheckedChange = { onPrefAction(SettingsPrefAction.SetHapticsEnabled(it)) },
            )
            PreferenceSwitchRow(
                title = stringResource(R.string.settings_dynamic_color_title),
                subtitle = stringResource(R.string.settings_dynamic_color_desc),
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
    Text(stringResource(R.string.settings_appearance_theme), style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AppThemeMode.entries.forEach { mode ->
            val labelRes =
                when (mode) {
                    AppThemeMode.SYSTEM -> R.string.theme_system
                    AppThemeMode.LIGHT -> R.string.theme_light
                    AppThemeMode.DARK -> R.string.theme_dark
                }
            FilterChip(
                selected = themeMode == mode,
                onClick = { onPrefAction(SettingsPrefAction.SetThemeMode(mode)) },
                label = { Text(stringResource(labelRes)) },
            )
        }
    }

    Text(stringResource(R.string.settings_default_currency_title), style = MaterialTheme.typography.titleSmall)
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
            label = { Text(stringResource(R.string.settings_all_32_currencies)) },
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
    Text(stringResource(R.string.settings_tip_tax_presets), style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DEFAULT_TIP_OPTIONS.forEach { pct ->
            FilterChip(
                selected = defaultTipPercent == pct,
                onClick = { onPrefAction(SettingsPrefAction.SetDefaultTipPercent(pct)) },
                label = { Text(stringResource(R.string.settings_tip_chip, pct)) },
            )
        }
        DEFAULT_TAX_OPTIONS.forEach { pct ->
            FilterChip(
                selected = defaultTaxPercent == pct,
                onClick = { onPrefAction(SettingsPrefAction.SetDefaultTaxPercent(pct)) },
                label = { Text(stringResource(R.string.settings_tax_chip, pct)) },
            )
        }
    }
}

@Composable
internal fun LanguageSectionCard(
    onOpenLanguagePicker: () -> Unit,
) {
    val context = LocalContext.current
    val currentLanguage =
        AppLocaleManager.displayNameForTag(
            AppLocaleManager.getSelectedLocaleTag(context),
            stringResource(R.string.language_system_default),
        )
    Surface(
        onClick = onOpenLanguagePicker,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = currentLanguage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = stringResource(R.string.settings_language_change),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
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
            Text(stringResource(R.string.settings_data_privacy_header), style = MaterialTheme.typography.labelSmall)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onExportJson, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_export_json), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(onClick = onRestoreJson, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_restore))
                }
            }
            OutlinedButton(onClick = onExportCsv, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_export_all_csv))
            }
            OutlinedButton(onClick = onClearCache, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.settings_clear_cache))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onOpenPrivacyPolicy, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Policy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.settings_privacy_policy),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton(onClick = onOpenTerms, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(
                        stringResource(R.string.settings_terms_of_service),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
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
    val editionLabel =
        stringResource(
            if (state.isFossFlavor) R.string.settings_edition_foss else R.string.settings_edition_play,
        )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_about_header), style = MaterialTheme.typography.labelSmall)
            Text(
                text = stringResource(R.string.settings_version_edition, state.appVersionLabel, editionLabel),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(R.string.settings_tracked_locally, state.groupCount, state.expenseCount),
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
                    Text(
                        stringResource(
                            if (state.isFossFlavor) R.string.settings_github_releases else R.string.settings_rate_app,
                        ),
                    )
                }
                OutlinedButton(
                    onClick = {
                        ShareFileHelper.sharePlainText(
                            context = context,
                            text = context.getString(R.string.settings_share_text, storeUrl),
                            subject = context.getString(R.string.settings_share_subject),
                            chooserTitle = context.getString(R.string.settings_share_chooser),
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_share_app))
                }
                OutlinedButton(
                    onClick = { sendFeedbackEmail(context, state.appVersionLabel, onNotify) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Feedback, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_feedback))
                }
                TextButton(onClick = onOpenLicenses, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.settings_open_source_licenses))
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
    if (!BuildConfig.DEBUG && BuildConfig.FLAVOR != "foss") return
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
                        Text(
                            stringResource(R.string.settings_dev_tools_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = stringResource(R.string.settings_dev_tools_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription =
                        stringResource(
                            if (expanded) R.string.settings_collapse_cd else R.string.settings_expand_cd,
                        ),
                    )
                }
            }

            if (expanded) {
                PreferenceSwitchRow(
                    title = stringResource(R.string.settings_preview_mode_title),
                    subtitle = stringResource(R.string.settings_preview_mode_subtitle),
                    checked = isPro,
                    onCheckedChange = onToggleProPreview,
                )
                if (!state.isFossFlavor && !state.authCapabilities.isLiveGoogleFirebaseConfigured) {
                    OutlinedButton(
                        onClick = onActivateDemoProfile,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.settings_configure_demo_profile))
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
        onNotify(context.getString(R.string.settings_err_no_browser))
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
                    "mailto:maanindersinghsidhu@gmail.com?subject=" +
                        Uri.encode(context.getString(R.string.settings_feedback_subject, versionLabel)),
                )
            val intent =
                Intent(Intent.ACTION_SENDTO, mailUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            context.startActivity(intent)
        }.isSuccess
    if (!sent) {
        onNotify(context.getString(R.string.settings_err_no_email))
    }
}
