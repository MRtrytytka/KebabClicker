package com.kebabclicker.app.ui.i18n

import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/** Supported UI languages. Add new entries alongside values-<code >/strings.xml. */
enum class AppLanguage(val code: String, val flag: String, val nativeName: String) {
    EN("en", "🇬🇧", "English"),
    PL("pl", "🇵🇱", "Polski");

    companion object {
        fun fromCode(code: String): AppLanguage = entries.firstOrNull { it.code == code } ?: EN
    }
}

val LocalAppResources = staticCompositionLocalOf<Resources> {
    error("LocalAppResources not provided")
}

val LocalAppLocale = staticCompositionLocalOf { Locale.ENGLISH }

@Composable
fun ProvideAppLocale(languageCode: String, content: @Composable () -> Unit) {
    val baseContext = LocalContext.current
    val lang = AppLanguage.fromCode(languageCode)
    val locale = remember(lang.code) { Locale(lang.code) }
    val localizedResources = remember(baseContext, lang.code) {
        val config = Configuration(baseContext.resources.configuration).apply {
            setLocale(locale)
        }
        baseContext.createConfigurationContext(config).resources
    }
    CompositionLocalProvider(
        LocalAppResources provides localizedResources,
        LocalAppLocale provides locale,
        content = content,
    )
}

@Composable
@ReadOnlyComposable
fun str(@StringRes id: Int): String = LocalAppResources.current.getString(id)

@Composable
@ReadOnlyComposable
fun str(@StringRes id: Int, vararg args: Any): String = LocalAppResources.current.getString(id, *args)
