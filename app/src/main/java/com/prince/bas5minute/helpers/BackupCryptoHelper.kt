package com.prince.bas5minute.helpers

import android.util.Base64
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

sealed class BackupReadResult {
    data class PlainData(val dataJson: String) : BackupReadResult()
    data object NeedsPassword : BackupReadResult()
    data class Error(val message: String) : BackupReadResult()
}

object BackupCryptoHelper {

    private const val BACKUP_APP_ID = "Bas 5 Minute"
    private const val BACKUP_VERSION = 1
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    private val random = SecureRandom()

    fun wrapBackup(dataJson: String, password: String?): String {
        val cleanPassword = password?.trim().orEmpty()
        val envelope = JSONObject()
            .put("app", BACKUP_APP_ID)
            .put("version", BACKUP_VERSION)

        if (cleanPassword.isEmpty()) {
            envelope.put("encrypted", false)
            envelope.put("data", JSONObject(dataJson))
        } else {
            val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
            val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
            val secretKey = deriveKey(cleanPassword, salt)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            val ciphertext = cipher.doFinal(dataJson.toByteArray(Charsets.UTF_8))

            envelope.put("encrypted", true)
            envelope.put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            envelope.put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            envelope.put("ciphertext", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
        }

        return envelope.toString(2)
    }

    fun unwrapBackup(fileContent: String, password: String? = null): BackupReadResult {
        val envelope = runCatching { JSONObject(fileContent) }.getOrNull()
            ?: return BackupReadResult.Error("Invalid backup file.")

        if (!envelope.optBoolean("encrypted", false)) {
            val dataObj = envelope.optJSONObject("data") ?: envelope
            return BackupReadResult.PlainData(dataObj.toString())
        }

        val cleanPassword = password?.trim().orEmpty()
        if (cleanPassword.isEmpty()) {
            return BackupReadResult.NeedsPassword
        }

        return try {
            val salt = Base64.decode(envelope.getString("salt"), Base64.NO_WRAP)
            val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
            val ciphertext = Base64.decode(envelope.getString("ciphertext"), Base64.NO_WRAP)
            val secretKey = deriveKey(cleanPassword, salt)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            val plainBytes = cipher.doFinal(ciphertext)
            BackupReadResult.PlainData(String(plainBytes, Charsets.UTF_8))
        } catch (_: Exception) {
            BackupReadResult.Error("Wrong password or corrupted backup.")
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }
}
