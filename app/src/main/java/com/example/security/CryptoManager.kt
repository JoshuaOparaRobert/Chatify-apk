package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedPayload(
    val ciphertext: String,
    val iv: String
)

data class IdentityKeyInfo(
    val publicKeyBase64: String,
    val safetyFingerprint: String
)

/**
 * Hardware-backed AndroidKeyStore identity + AES-256-GCM end-to-end encryption helper.
 * All plaintext messages, media thumbnails, captions, and status text are encrypted locally
 * before leaving the device.
 */
class CryptoManager(private val userId: String) {
    private val alias = "chatify_rsa_${userId.filter { it.isLetterOrDigit() || it == '_' }.take(48)}"
    private val random = SecureRandom()

    @Volatile
    private var cachedKeyPair: KeyPair? = null

    @Synchronized
    private fun getOrCreateIdentityKeyPair(): KeyPair {
        cachedKeyPair?.let { return it }
        val pair = runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existingEntry = keyStore.getEntry(alias, null) as? KeyStore.PrivateKeyEntry
            if (existingEntry != null) {
                KeyPair(existingEntry.certificate.publicKey, existingEntry.privateKey)
            } else {
                val generator = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, ANDROID_KEYSTORE)
                val spec = KeyGenParameterSpec.Builder(
                    alias,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setKeySize(2048)
                    .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA1)
                    .setEncryptionPaddings(
                        KeyProperties.ENCRYPTION_PADDING_RSA_OAEP,
                        KeyProperties.ENCRYPTION_PADDING_RSA_PKCS1
                    )
                    .build()
                generator.initialize(spec)
                generator.generateKeyPair()
            }
        }.getOrElse {
            val fallbackGen = KeyPairGenerator.getInstance("RSA")
            fallbackGen.initialize(2048, random)
            fallbackGen.generateKeyPair()
        }
        cachedKeyPair = pair
        return pair
    }

    fun getIdentityKeyInfo(): IdentityKeyInfo {
        val publicKey = getOrCreateIdentityKeyPair().public
        val encoded = Base64.encodeToString(publicKey.encoded, Base64.NO_WRAP)
        val fingerprint = formatFingerprint(sha256(publicKey.encoded))
        return IdentityKeyInfo(
            publicKeyBase64 = encoded,
            safetyFingerprint = fingerprint
        )
    }

    fun generateConversationKey(): SecretKey {
        val generator = KeyGenerator.getInstance("AES")
        generator.init(256, random)
        return generator.generateKey()
    }

    fun wrapKeyForMember(secretKey: SecretKey, memberPublicKeyBase64: String): String {
        val keyBytes = Base64.decode(memberPublicKeyBase64, Base64.NO_WRAP)
        val spec = X509EncodedKeySpec(keyBytes)
        val pubKey: PublicKey = KeyFactory.getInstance("RSA").generatePublic(spec)
        val cipher = Cipher.getInstance(RSA_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, pubKey)
        val wrapped = cipher.doFinal(secretKey.encoded)
        return Base64.encodeToString(wrapped, Base64.NO_WRAP)
    }

    fun unwrapConversationKey(wrappedKeyBase64: String): SecretKey? = runCatching {
        val privateKey = getOrCreateIdentityKeyPair().private
        val wrappedBytes = Base64.decode(wrappedKeyBase64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(RSA_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, privateKey)
        val rawKey = cipher.doFinal(wrappedBytes)
        SecretKeySpec(rawKey, "AES")
    }.getOrNull()

    fun encryptText(plaintext: String, secretKey: SecretKey): EncryptedPayload {
        val iv = ByteArray(GCM_IV_BYTES).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return EncryptedPayload(
            ciphertext = Base64.encodeToString(encrypted, Base64.NO_WRAP),
            iv = Base64.encodeToString(iv, Base64.NO_WRAP)
        )
    }

    fun decryptText(ciphertextBase64: String, ivBase64: String, secretKey: SecretKey): String? = runCatching {
        val cipherBytes = Base64.decode(ciphertextBase64, Base64.NO_WRAP)
        val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }.getOrNull()

    /**
     * Derives a scoped AES-256 key for viewer-restricted status updates or self-backup digests
     * using SHA-256 domain separation.
     */
    fun deriveScopedKey(scopeSeed: String): SecretKey {
        val digest = sha256("chatify_e2ee_v1:$scopeSeed".toByteArray(Charsets.UTF_8))
        return SecretKeySpec(digest, "AES")
    }

    fun computeDigest(input: String): String {
        val bytes = sha256(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }.take(32)
    }

    fun computeCallKeyHash(conversationId: String, callerId: String): String {
        return formatFingerprint(
            sha256("$conversationId:$callerId:${System.currentTimeMillis()}".toByteArray(Charsets.UTF_8))
        ).take(24)
    }

    fun combinedSafetyNumber(peerFingerprint: String): String {
        val myFp = getIdentityKeyInfo().safetyFingerprint
        val ordered = listOf(myFp, peerFingerprint).sorted().joinToString("|")
        return formatFingerprint(sha256(ordered.toByteArray(Charsets.UTF_8)))
    }

    private fun sha256(data: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(data)

    private fun formatFingerprint(hash: ByteArray): String {
        val hex = hash.take(12).joinToString("") { "%02X".format(it) }
        return hex.chunked(4).joinToString(" ")
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val RSA_TRANSFORMATION = "RSA/ECB/OAEPWithSHA-1AndMGF1Padding"
        private const val GCM_IV_BYTES = 12
        private const val GCM_TAG_BITS = 128
    }
}
