package br.com.pausa.core

/** Applies Unicode NFKC normalization across targets. */
expect internal fun normalizeCompatibility(value: String): String
