package br.com.acclivitas.prototype.shared.data

import java.security.MessageDigest

internal actual fun curriculumSha256(value: String): String =
    MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
