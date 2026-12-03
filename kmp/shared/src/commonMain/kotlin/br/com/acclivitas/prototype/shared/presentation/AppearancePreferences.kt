package br.com.acclivitas.prototype.shared.presentation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ThemePreference(
    val persistedValue: String,
    val label: String,
) {
    SYSTEM("system", "Sistema"),
    LIGHT("light", "Claro"),
    DARK("dark", "Escuro"),
    ;

    companion object {
        fun fromPersisted(raw: String?): ThemePreference {
            val normalized = raw?.trim()?.lowercase() ?: return SYSTEM
            return entries.firstOrNull {
                it.persistedValue == normalized || it.name.lowercase() == normalized
            } ?: SYSTEM
        }
    }
}

enum class LivaVariant(
    val persistedValue: String,
    val label: String,
) {
    TWO_D("2d", "Liva 2D"),
    THREE_D("3d", "Liva 3D"),
    ;

    companion object {
        fun fromPersisted(raw: String?): LivaVariant {
            val normalized = raw?.trim()?.lowercase() ?: return THREE_D
            return when (normalized) {
                "2d", "two_d", "v2d" -> TWO_D
                "3d", "three_d", "v3d" -> THREE_D
                else -> THREE_D
            }
        }
    }
}

data class AppearancePreferences(
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val livaVariant: LivaVariant = LivaVariant.THREE_D,
)

interface AppearancePreferencesStore {
    val preferences: StateFlow<AppearancePreferences>

    fun setTheme(theme: ThemePreference)

    fun setLivaVariant(variant: LivaVariant)
}

class InMemoryAppearancePreferencesStore(
    initial: AppearancePreferences = AppearancePreferences(),
) : AppearancePreferencesStore {
    private val mutablePreferences = MutableStateFlow(initial)
    override val preferences: StateFlow<AppearancePreferences> = mutablePreferences.asStateFlow()

    override fun setTheme(theme: ThemePreference) {
        mutablePreferences.update { current ->
            if (current.theme == theme) current else current.copy(theme = theme)
        }
    }

    override fun setLivaVariant(variant: LivaVariant) {
        mutablePreferences.update { current ->
            if (current.livaVariant == variant) current else current.copy(livaVariant = variant)
        }
    }
}
