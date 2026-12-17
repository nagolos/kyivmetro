package io.github.nagolos.kyivmetro

import io.github.nagolos.kyivmetro.settings.AppLanguage
import io.github.nagolos.kyivmetro.settings.resolveAppLocale
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class AppLanguageTest {

    @Test
    fun systemLanguage_usesUkrainianOnlyForUkrainianDeviceLocales() {
        assertEquals("uk", resolveAppLocale(AppLanguage.SYSTEM, Locale.forLanguageTag("uk")).language)
        assertEquals("uk", resolveAppLocale(AppLanguage.SYSTEM, Locale.forLanguageTag("uk-UA")).language)
        assertEquals("en", resolveAppLocale(AppLanguage.SYSTEM, Locale.US).language)
        assertEquals("en", resolveAppLocale(AppLanguage.SYSTEM, Locale.GERMAN).language)
        assertEquals("en", resolveAppLocale(AppLanguage.SYSTEM, Locale.forLanguageTag("pl-PL")).language)
    }

    @Test
    fun explicitLanguage_overridesDeviceLocale() {
        assertEquals("en", resolveAppLocale(AppLanguage.ENGLISH, Locale.forLanguageTag("uk-UA")).language)
        assertEquals("uk", resolveAppLocale(AppLanguage.UKRAINIAN, Locale.US).language)
    }

    @Test
    fun fromStorageKey_parsesKnownKeysAndFallsBackToSystem() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStorageKey("system"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromStorageKey("en"))
        assertEquals(AppLanguage.UKRAINIAN, AppLanguage.fromStorageKey("uk"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStorageKey(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStorageKey("fr"))
    }
}
