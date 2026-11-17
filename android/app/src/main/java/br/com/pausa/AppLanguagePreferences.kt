package br.com.pausa

import android.content.Context
import br.com.pausa.core.MainLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class AppLanguagePreferences(context: Context) {
    private val preferences = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)

    private val current = MutableStateFlow(preferences.getString("main_language", null))
    val selection = current.asStateFlow()

    fun select(tag: String?) {
        require(tag == null || MainLanguage.entries.any { it.tag == tag })
        preferences.edit().putString("main_language", tag).apply()
        current.value = tag
    }
}
