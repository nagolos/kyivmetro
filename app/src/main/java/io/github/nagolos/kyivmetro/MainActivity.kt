package io.github.nagolos.kyivmetro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.nagolos.kyivmetro.settings.LanguagePreferences
import io.github.nagolos.kyivmetro.settings.ProvideAppLanguage
import io.github.nagolos.kyivmetro.ui.MetroMapScreen
import io.github.nagolos.kyivmetro.ui.theme.KyivMetroTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var selectedLanguage by remember {
                mutableStateOf(LanguagePreferences.load(this@MainActivity))
            }

            ProvideAppLanguage(language = selectedLanguage) {
                KyivMetroTheme {
                    MetroMapScreen(
                        selectedLanguage = selectedLanguage,
                        onLanguageSelected = { newLanguage ->
                            selectedLanguage = newLanguage
                            LanguagePreferences.save(this@MainActivity, newLanguage)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
