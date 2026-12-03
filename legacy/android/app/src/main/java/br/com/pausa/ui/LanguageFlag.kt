package br.com.pausa.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import br.com.pausa.R

@Composable
internal fun LanguageFlag(code: String, modifier: Modifier = Modifier) {
    val resource = when (code) {
        "en" -> R.drawable.flag_en
        "es" -> R.drawable.flag_es
        "fr" -> R.drawable.flag_fr
        "it" -> R.drawable.flag_it
        "de" -> R.drawable.flag_de
        else -> return
    }
    val corners = RoundedCornerShape(3.dp)
    Image(painterResource(resource), contentDescription = null,
        modifier.size(30.dp, 20.dp).clip(corners).border(1.dp, MaterialTheme.colorScheme.outlineVariant, corners)
            .testTag("flag-$code"))
}
