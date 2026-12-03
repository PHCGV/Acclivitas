package br.com.acclivitas.prototype.shared.presentation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import platform.Foundation.NSUserDefaults

/**
 * Prototype-exclusive NSUserDefaults store for appearance preferences on iOS.
 * Unknown or missing values safely fall back to System theme and 3D Liva.
 */
class IosAppearancePreferencesStore(
    private val userDefaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
) : AppearancePreferencesStore {

    private val mutablePreferences = MutableStateFlow(readPersisted())
    override val preferences: StateFlow<AppearancePreferences> = mutablePreferences.asStateFlow()

    override fun setTheme(theme: ThemePreference) {
        userDefaults.setObject(theme.persistedValue, forKey = KEY_THEME)
        mutablePreferences.update { current ->
            if (current.theme == theme) current else current.copy(theme = theme)
        }
    }

    override fun setLivaVariant(variant: LivaVariant) {
        userDefaults.setObject(variant.persistedValue, forKey = KEY_LIVA_VARIANT)
        mutablePreferences.update { current ->
            if (current.livaVariant == variant) current else current.copy(livaVariant = variant)
        }
    }

    private fun readPersisted(): AppearancePreferences = AppearancePreferences(
        theme = ThemePreference.fromPersisted(userDefaults.stringForKey(KEY_THEME)),
        livaVariant = LivaVariant.fromPersisted(userDefaults.stringForKey(KEY_LIVA_VARIANT)),
    )

    companion object {
        const val KEY_THEME = "br.com.acclivitas.prototype.appearance.theme"
        const val KEY_LIVA_VARIANT = "br.com.acclivitas.prototype.appearance.liva_variant"
    }
}
