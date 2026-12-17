package io.github.nagolos.kyivmetro.settings

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.core.content.edit
import androidx.core.os.ConfigurationCompat
import io.github.nagolos.kyivmetro.R
import java.util.Locale

enum class AppLanguage(
    val storageKey: String,
    @param:StringRes val labelRes: Int
) {
    SYSTEM("system", R.string.language_system),
    ENGLISH("en", R.string.language_english),
    UKRAINIAN("uk", R.string.language_ukrainian);

    companion object {
        fun fromStorageKey(value: String?): AppLanguage =
            entries.firstOrNull { it.storageKey == value } ?: SYSTEM
    }
}

fun resolveAppLocale(language: AppLanguage, systemLocale: Locale): Locale =
    when (language) {
        AppLanguage.UKRAINIAN -> Locale.forLanguageTag("uk")
        AppLanguage.ENGLISH -> Locale.ENGLISH
        AppLanguage.SYSTEM -> {
            if (systemLocale.language.equals("uk", ignoreCase = true)) {
                Locale.forLanguageTag("uk")
            } else {
                Locale.ENGLISH
            }
        }
    }

object LanguagePreferences {
    private const val PREFS_NAME = "kyivmetro_settings"
    private const val KEY_LANGUAGE = "app_language"

    fun load(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AppLanguage.fromStorageKey(prefs.getString(KEY_LANGUAGE, null))
    }

    fun save(context: Context, language: AppLanguage) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_LANGUAGE, language.storageKey) }
    }
}

@Composable
fun ProvideAppLanguage(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val systemLocale = ConfigurationCompat.getLocales(baseConfiguration)[0] ?: Locale.getDefault()

    val resolvedLocale = remember(language, systemLocale) {
        resolveAppLocale(language, systemLocale)
    }

    val localizedConfig = remember(baseConfiguration, resolvedLocale) {
        Configuration(baseConfiguration).apply {
            setLocale(resolvedLocale)
        }
    }

    val localizedResources = remember(baseContext, localizedConfig) {
        baseContext.createConfigurationContext(localizedConfig).resources
    }

    CompositionLocalProvider(
        LocalConfiguration provides localizedConfig,
        LocalResources provides localizedResources,
        content = content
    )
}
