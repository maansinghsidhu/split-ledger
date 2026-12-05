package io.appfactory.splitledger

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import io.appfactory.splitledger.domain.currency.CurrencyCatalog
import io.appfactory.splitledger.platform.AppLocaleManager
import io.appfactory.splitledger.ui.TextArg
import io.appfactory.splitledger.ui.localizedText
import io.appfactory.splitledger.ui.resolveLocalizedText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31])
class LocalizationTest {
    private val appContext: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun supportedLocalesContainAllThirteenLanguages() {
        val tags = AppLocaleManager.supportedLocales.map { it.languageTag }
        assertEquals(
            listOf("en", "es", "pt-BR", "fr", "de", "it", "ja", "ko", "zh-CN", "hi", "id", "tr", "ar"),
            tags,
        )
    }

    @Test
    fun normalizeSupportedTagHandlesLegacyIndonesianAndRegionFallbacks() {
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in"))
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in-ID"))
        assertEquals("pt-BR", AppLocaleManager.normalizeSupportedTag("pt"))
        assertEquals("zh-CN", AppLocaleManager.normalizeSupportedTag("zh_Hans_CN"))
        assertEquals("ar", AppLocaleManager.normalizeSupportedTag("ar-SA"))
        assertEquals("", AppLocaleManager.normalizeSupportedTag("xx-UNKNOWN"))
    }

    @Test
    fun arabicLocaleEnablesRtlLayoutDirectionAndLoadsTranslatedStrings() {
        val enContext = AppLocaleManager.createLocalizedContext(appContext, "en")
        val arContext = AppLocaleManager.createLocalizedContext(appContext, "ar")

        assertEquals(View.LAYOUT_DIRECTION_RTL, arContext.resources.configuration.layoutDirection)
        val enSettings = enContext.getString(R.string.nav_settings)
        val arSettings = arContext.getString(R.string.nav_settings)
        assertTrue(arSettings.isNotBlank())
        assertNotEquals(enSettings, arSettings)
    }

    @Test
    fun allTwelveTargetLocalesResolveCoreStringsWithoutFormatErrors() {
        val enSettings = AppLocaleManager.createLocalizedContext(appContext, "en").getString(R.string.nav_settings)
        for (locale in AppLocaleManager.supportedLocales.filter { it.languageTag != "en" }) {
            val localized = AppLocaleManager.createLocalizedContext(appContext, locale.languageTag)
            val appName = localized.getString(R.string.app_name)
            val settingsTitle = localized.getString(R.string.nav_settings)
            val langTitle = localized.getString(R.string.settings_language_title)
            val defaultsBtn = localized.getString(R.string.add_expense_apply_defaults, 8, 18)
            val settlementsHeader = localized.getString(R.string.ledger_simplified_settlements, 3)
            val authModeTitle = localized.getString(R.string.auth_mode_title_foss)
            val resolvedStatus =
                localized.resolveLocalizedText(
                    localizedText(R.string.msg_split_ocr_extracted, TextArg.Raw(6), TextArg.Raw("OCR")),
                    null,
                )
            assertFalse("Blank app_name for ${locale.languageTag}", appName.isBlank())
            assertFalse("Blank nav_settings for ${locale.languageTag}", settingsTitle.isBlank())
            assertFalse("Blank settings_language_title for ${locale.languageTag}", langTitle.isBlank())
            assertFalse("Blank add_expense_apply_defaults for ${locale.languageTag}", defaultsBtn.isBlank())
            assertFalse("Blank ledger_simplified_settlements for ${locale.languageTag}", settlementsHeader.isBlank())
            assertFalse("Blank auth_mode_title_foss for ${locale.languageTag}", authModeTitle.isBlank())
            assertFalse("Blank resolvedStatus for ${locale.languageTag}", resolvedStatus.isNullOrBlank())
            assertNotEquals("Untranslated nav_settings for ${locale.languageTag}", enSettings, settingsTitle)
            assertNotEquals(
                "Untranslated auth_mode_title_foss for ${locale.languageTag}",
                "Offline FOSS Mode",
                authModeTitle,
            )
            val targetLocale = java.util.Locale.forLanguageTag(locale.languageTag)
            val localizedUsd = CurrencyCatalog.localizedName("USD", "US Dollar", targetLocale)
            assertFalse("Blank localized currency for ${locale.languageTag}", localizedUsd.isBlank())
        }
    }
}
