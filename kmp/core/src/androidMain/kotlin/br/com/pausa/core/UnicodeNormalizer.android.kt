package br.com.pausa.core

import java.text.Normalizer

internal actual fun normalizeCompatibility(value: String): String =
    Normalizer.normalize(value, Normalizer.Form.NFKC)
