package com.example.crypto

import android.net.Uri
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

enum class TotpAlgorithm(val label: String, val jcaName: String) {
    SHA1("SHA-1", "HmacSHA1"),
    SHA256("SHA-256", "HmacSHA256"),
    SHA512("SHA-512", "HmacSHA512");

    companion object {
        fun fromString(value: String?): TotpAlgorithm {
            return when (value?.uppercase()?.replace("-", "")) {
                "SHA256" -> SHA256
                "SHA512" -> SHA512
                else -> SHA1
            }
        }
    }
}

data class ParsedOtpAuthUri(
    val issuer: String,
    val accountName: String,
    val secret: String,
    val digits: Int = 6,
    val period: Int = 30,
    val algorithm: TotpAlgorithm = TotpAlgorithm.SHA1
)

object TotpGenerator {

    private const val BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    fun sanitizeSecret(raw: String): String {
        return raw.uppercase()
            .replace(" ", "")
            .replace("-", "")
            .replace("=", "")
            .trim()
    }

    fun isValidBase32(raw: String): Boolean {
        val cleaned = sanitizeSecret(raw)
        if (cleaned.length < 8) return false
        return cleaned.all { it in BASE32_ALPHABET }
    }

    fun generateRandomSecret(length: Int = 20): String {
        val random = SecureRandom()
        return buildString(length) {
            repeat(length) {
                append(BASE32_ALPHABET[random.nextInt(BASE32_ALPHABET.length)])
            }
        }
    }

    fun decodeBase32(input: String): ByteArray {
        val cleaned = sanitizeSecret(input)
        if (cleaned.isEmpty()) return ByteArray(0)

        var buffer = 0
        var bitsLeft = 0
        val out = ArrayList<Byte>((cleaned.length * 5) / 8)

        for (char in cleaned) {
            val value = BASE32_ALPHABET.indexOf(char)
            if (value < 0) {
                throw IllegalArgumentException("Invalid Base32 character: $char")
            }
            buffer = (buffer shl 5) or value
            bitsLeft += 5
            if (bitsLeft >= 8) {
                bitsLeft -= 8
                out.add(((buffer shr bitsLeft) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }

    fun generateCode(
        secretBase32: String,
        timeSeconds: Long = System.currentTimeMillis() / 1000L,
        periodSeconds: Int = 30,
        digits: Int = 6,
        algorithm: TotpAlgorithm = TotpAlgorithm.SHA1
    ): String {
        val safePeriod = periodSeconds.coerceAtLeast(1)
        val safeDigits = digits.coerceIn(6, 8)
        val keyBytes = decodeBase32(secretBase32)
        if (keyBytes.isEmpty()) return "0".repeat(safeDigits)

        val counter = timeSeconds / safePeriod
        val counterBytes = ByteBuffer.allocate(8).putLong(counter).array()

        val mac = Mac.getInstance(algorithm.jcaName)
        mac.init(SecretKeySpec(keyBytes, algorithm.jcaName))
        val hash = mac.doFinal(counterBytes)

        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)

        val modulus = 10.0.pow(safeDigits).toInt()
        val otp = binary % modulus
        return otp.toString().padStart(safeDigits, '0')
    }

    fun remainingSeconds(
        timeSeconds: Long = System.currentTimeMillis() / 1000L,
        periodSeconds: Int = 30
    ): Int {
        val safePeriod = periodSeconds.coerceAtLeast(1)
        val elapsed = (timeSeconds % safePeriod).toInt()
        return safePeriod - elapsed
    }

    fun formatOtp(code: String): String {
        return when (code.length) {
            6 -> "${code.substring(0, 3)} ${code.substring(3)}"
            8 -> "${code.substring(0, 4)} ${code.substring(4)}"
            else -> code
        }
    }

    fun parseOtpAuthUri(uriString: String): ParsedOtpAuthUri? {
        val trimmed = uriString.trim()
        if (!trimmed.startsWith("otpauth://totp/", ignoreCase = true)) return null
        return runCatching {
            val uri = Uri.parse(trimmed)
            val secret = sanitizeSecret(uri.getQueryParameter("secret") ?: return null)
            if (!isValidBase32(secret)) return null

            val rawLabel = uri.path?.removePrefix("/")?.trim().orEmpty()
            val labelParts = rawLabel.split(":", limit = 2)
            val labelIssuer = if (labelParts.size == 2) labelParts[0].trim() else ""
            val accountName = if (labelParts.size == 2) labelParts[1].trim() else rawLabel.ifBlank { "Account" }
            val queryIssuer = uri.getQueryParameter("issuer")?.trim().orEmpty()
            val issuer = queryIssuer.ifBlank { labelIssuer.ifBlank { "Service" } }

            val digits = uri.getQueryParameter("digits")?.toIntOrNull()?.takeIf { it in listOf(6, 8) } ?: 6
            val period = uri.getQueryParameter("period")?.toIntOrNull()?.takeIf { it in 15..120 } ?: 30
            val algorithm = TotpAlgorithm.fromString(uri.getQueryParameter("algorithm"))

            ParsedOtpAuthUri(
                issuer = issuer,
                accountName = accountName,
                secret = secret,
                digits = digits,
                period = period,
                algorithm = algorithm
            )
        }.getOrNull()
    }
}
