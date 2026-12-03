package br.com.pausa.core

import platform.Foundation.NSString
import platform.Foundation.precomposedStringWithCompatibilityMapping

internal actual fun normalizeCompatibility(value: String): String =
    (value as NSString).precomposedStringWithCompatibilityMapping
