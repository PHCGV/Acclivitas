package br.com.acclivitas.prototype.shared.data

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH

@OptIn(ExperimentalForeignApi::class, ExperimentalUnsignedTypes::class)
internal actual fun curriculumSha256(value: String): String {
    val bytes = value.encodeToByteArray()
    val input = if (bytes.isEmpty()) byteArrayOf(0) else bytes
    val digest = UByteArray(CC_SHA256_DIGEST_LENGTH)
    input.usePinned { source -> digest.usePinned { result ->
        CC_SHA256(source.addressOf(0), bytes.size.toUInt(), result.addressOf(0))
    } }
    return digest.joinToString("") { it.toString(16).padStart(2, '0') }
}
