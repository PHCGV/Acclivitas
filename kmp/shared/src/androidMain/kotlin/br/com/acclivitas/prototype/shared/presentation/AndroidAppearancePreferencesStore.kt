package br.com.acclivitas.prototype.shared.presentation

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Prototype-exclusive SharedPreferences store for appearance preferences.
 * Unknown or missing values safely fall back to System theme and 3D Liva.
 */
class AndroidAppearancePreferencesStore(
    private val sharedPreferences: SharedPreferences,
) : AppearancePreferencesStore {

    constructor(
        context: Context,
        prefsName: String = DEFAULT_PREFS_NAME,
    ) : this(
        context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE),
    )

    private val mutablePreferences = MutableStateFlow(readPersisted())
    override val preferences: StateFlow<AppearancePreferences> = mutablePreferences.asStateFlow()

    override fun setTheme(theme: ThemePreference) {
        sharedPreferences.edit()
            .putString(KEY_THEME, theme.persistedValue)
            .apply()
        mutablePreferences.update { current ->
            if (current.theme == theme) current else current.copy(theme = theme)
        }
    }

    override fun setLivaVariant(variant: LivaVariant) {
        sharedPreferences.edit()
            .putString(KEY_LIVA_VARIANT, variant.persistedValue)
            .apply()
        mutablePreferences.update { current ->
            if (current.livaVariant == variant) current else current.copy(livaVariant = variant)
        }
    }

    private fun readPersisted(): AppearancePreferences = AppearancePreferences(
        theme = ThemePreference.fromPersisted(readStringOrNull(KEY_THEME)),
        livaVariant = LivaVariant.fromPersisted(readStringOrNull(KEY_LIVA_VARIANT)),
    )

    private fun readStringOrNull(key: String): String? = try {
        sharedPreferences.getString(key, null)
    } catch (_: ClassCastException) {
        null
    }

    companion object {
        const val DEFAULT_PREFS_NAME = "acclivitas_prototype_appearance"
        const val KEY_THEME = "appearance_theme"
        const val KEY_LIVA_VARIANT = "appearance_liva_variant"
    }
}
