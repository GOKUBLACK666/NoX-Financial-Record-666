package com.nox.financialrecord.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

class PinSecurityManager(context: Context) {

    private val prefs = context.getSharedPreferences("nox_pin_secure_prefs", Context.MODE_PRIVATE)
    private val keyAlias = "NoXFinancialPinKeyAlias_v1"

    fun isPinConfigured(): Boolean {
        return prefs.contains(KEY_CIPHER_PAYLOAD) && prefs.contains(KEY_RECOVERY_HASH)
    }

    fun setupPin(pin: String, recoveryAnswer: String): Result<Unit> {
        val cleanPin = pin.trim()
        val cleanRecovery = recoveryAnswer.trim().lowercase()
        if (cleanPin.length < 4 || !cleanPin.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("PIN kam se kam 4 digits ka hona chahiye."))
        }
        if (cleanRecovery.length < 3) {
            return Result.failure(IllegalArgumentException("Recovery answer kam se kam 3 characters ka hona chahiye."))
        }

        return try {
            val pinToken = createSaltedHash(cleanPin)
            val encryptedToken = encryptWithKeystore(pinToken)
            val recoveryToken = createSaltedHash(cleanRecovery)

            prefs.edit()
                .putString(KEY_CIPHER_PAYLOAD, encryptedToken)
                .putString(KEY_RECOVERY_HASH, recoveryToken)
                .apply()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun verifyPin(pin: String): Boolean {
        val cleanPin = pin.trim()
        if (cleanPin.isEmpty()) return false
        val payload = prefs.getString(KEY_CIPHER_PAYLOAD, null) ?: return false

        return try {
            val storedToken = decryptWithKeystore(payload)
            verifySaltedHash(cleanPin, storedToken)
        } catch (_: Exception) {
            false
        }
    }

    fun changePin(currentPin: String, newPin: String): Result<Unit> {
        if (!verifyPin(currentPin)) {
            return Result.failure(IllegalArgumentException("Purana PIN galat hai."))
        }
        val cleanNew = newPin.trim()
        if (cleanNew.length < 4 || !cleanNew.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Naya PIN kam se kam 4 digits ka hona chahiye."))
        }
        return try {
            val newToken = createSaltedHash(cleanNew)
            val encryptedToken = encryptWithKeystore(newToken)
            prefs.edit()
                .putString(KEY_CIPHER_PAYLOAD, encryptedToken)
                .apply()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun resetPinWithRecovery(recoveryAnswer: String, newPin: String): Result<Unit> {
        val cleanRecovery = recoveryAnswer.trim().lowercase()
        val cleanNew = newPin.trim()
        val storedRecovery = prefs.getString(KEY_RECOVERY_HASH, null)
            ?: return Result.failure(IllegalArgumentException("Recovery data set nahi hai."))

        if (!verifySaltedHash(cleanRecovery, storedRecovery)) {
            return Result.failure(IllegalArgumentException("Recovery answer match nahi hua."))
        }
        if (cleanNew.length < 4 || !cleanNew.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Naya PIN kam se kam 4 digits ka hona chahiye."))
        }

        return try {
            val newToken = createSaltedHash(cleanNew)
            val encryptedToken = encryptWithKeystore(newToken)
            prefs.edit()
                .putString(KEY_CIPHER_PAYLOAD, encryptedToken)
                .apply()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry
        if (existing != null) {
            return existing.secretKey
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encryptWithKeystore(plainText: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))

        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
        return "$ivB64:$ctB64"
    }

    private fun decryptWithKeystore(payload: String): String {
        val parts = payload.split(":")
        require(parts.size == 2) { "Invalid cipher payload" }
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val spec = GCMParameterSpec(128, iv)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), spec)
        val plainBytes = cipher.doFinal(cipherBytes)
        return String(plainBytes, StandardCharsets.UTF_8)
    }

    private fun createSaltedHash(input: String): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val hash = pbkdf2(input.toCharArray(), salt, 10_000, 256)
        val saltHex = salt.joinToString("") { "%02x".format(it) }
        val hashHex = hash.joinToString("") { "%02x".format(it) }
        return "$saltHex:$hashHex"
    }

    private fun verifySaltedHash(input: String, storedSaltAndHash: String): Boolean {
        val parts = storedSaltAndHash.split(":")
        if (parts.size != 2) return false
        val salt = hexToBytes(parts[0]) ?: return false
        val expectedHash = hexToBytes(parts[1]) ?: return false
        val actualHash = pbkdf2(input.toCharArray(), salt, 10_000, expectedHash.size * 8)
        return MessageDigest.isEqual(actualHash, expectedHash)
    }

    private fun pbkdf2(chars: CharArray, salt: ByteArray, iterations: Int, keyLengthBits: Int): ByteArray {
        val spec = PBEKeySpec(chars, salt, iterations, keyLengthBits)
        val skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return skf.generateSecret(spec).encoded
    }

    private fun hexToBytes(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        return try {
            ByteArray(hex.length / 2) { i ->
                hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val KEY_CIPHER_PAYLOAD = "encrypted_pin_payload"
        private const val KEY_RECOVERY_HASH = "recovery_answer_hash"
    }
}
