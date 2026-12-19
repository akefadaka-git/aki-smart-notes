package com.akitech.akismartnotes.vault

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Holds a random data-encryption key only in memory while the vault is unlocked.
 * The data key is wrapped by an auth-per-use Android Keystore AES key.
 */
class VaultCryptoManager(context: Context) {
    private val appContext = context.applicationContext
    private val keyAlias = "com.akitech.akismartnotes.vault.wrap.v1"
    private val wrappedKeyFile = File(appContext.filesDir, "vault/key.wrap")
    private var pendingDataKey: ByteArray? = null
    private var pendingWrappedCiphertext: ByteArray? = null
    private var activeDataKey: ByteArray? = null

    val isUnlocked: Boolean get() = activeDataKey != null
    val isConfigured: Boolean get() = wrappedKeyFile.isFile

    @Synchronized
    fun prepareCreateCipher(): Cipher {
        check(!isConfigured) { "The secure vault is already configured." }
        lock()
        val dataKey = ByteArray(DATA_KEY_BYTES).also(SecureRandom()::nextBytes)
        pendingDataKey = dataKey
        return Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.ENCRYPT_MODE, getOrCreateWrappingKey())
        }
    }

    @Synchronized
    fun completeCreate(cipher: Cipher): Boolean {
        val dataKey = pendingDataKey ?: return false
        return try {
            val encryptedKey = cipher.doFinal(dataKey)
            writeAtomic(wrappedKeyFile, cipher.iv + encryptedKey)
            activeDataKey = dataKey
            pendingDataKey = null
            true
        } catch (error: Exception) {
            dataKey.fill(0)
            pendingDataKey = null
            throw error
        }
    }

    @Synchronized
    fun prepareUnlockCipher(): Cipher {
        check(isConfigured) { "The secure vault has not been configured." }
        lock()
        val wrapped = wrappedKeyFile.readBytes()
        if (wrapped.size <= GCM_IV_BYTES) throw IOException("The secure vault key file is damaged.")
        val iv = wrapped.copyOfRange(0, GCM_IV_BYTES)
        pendingWrappedCiphertext = wrapped.copyOfRange(GCM_IV_BYTES, wrapped.size)
        return Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, getExistingWrappingKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        }
    }

    @Synchronized
    fun completeUnlock(cipher: Cipher): Boolean {
        val wrapped = pendingWrappedCiphertext ?: return false
        return try {
            val key = cipher.doFinal(wrapped)
            if (key.size != DATA_KEY_BYTES) {
                key.fill(0)
                throw IOException("The secure vault key has an invalid length.")
            }
            activeDataKey?.fill(0)
            activeDataKey = key
            pendingWrappedCiphertext = null
            true
        } catch (error: Exception) {
            pendingWrappedCiphertext = null
            throw error
        }
    }

    @Synchronized
    fun encrypt(plaintext: ByteArray, associatedData: String): ByteArray {
        val keyBytes = activeDataKey ?: error("Unlock the secure vault before saving content.")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, KeyProperties.KEY_ALGORITHM_AES))
        cipher.updateAAD(associatedData.toByteArray(Charsets.UTF_8))
        return cipher.iv + cipher.doFinal(plaintext)
    }

    @Synchronized
    fun decrypt(payload: ByteArray, associatedData: String): ByteArray {
        val keyBytes = activeDataKey ?: error("Unlock the secure vault before reading content.")
        if (payload.size <= GCM_IV_BYTES) throw IOException("Encrypted vault content is damaged.")
        val iv = payload.copyOfRange(0, GCM_IV_BYTES)
        val ciphertext = payload.copyOfRange(GCM_IV_BYTES, payload.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(keyBytes, KeyProperties.KEY_ALGORITHM_AES),
            GCMParameterSpec(GCM_TAG_BITS, iv),
        )
        cipher.updateAAD(associatedData.toByteArray(Charsets.UTF_8))
        return cipher.doFinal(ciphertext)
    }

    @Synchronized
    fun lock() {
        activeDataKey?.fill(0)
        activeDataKey = null
        pendingDataKey?.fill(0)
        pendingDataKey = null
        pendingWrappedCiphertext?.fill(0)
        pendingWrappedCiphertext = null
    }

    private fun getExistingWrappingKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return keyStore.getKey(keyAlias, null) as? SecretKey
            ?: throw IOException("The Android Keystore vault key is missing or invalidated; encrypted content cannot be recovered in this build.")
    }

    private fun getOrCreateWrappingKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(keyAlias, null) as? SecretKey)?.let { return it }

        val builder = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(
                0,
                KeyProperties.AUTH_BIOMETRIC_STRONG or KeyProperties.AUTH_DEVICE_CREDENTIAL,
            )
        } else {
            // API 26–29: auth-per-use biometric key; device-credential fallback is unavailable
            // for CryptoObject-backed authentication on these Android versions.
            builder.setUserAuthenticationValidityDurationSeconds(-1)
        }

        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE).run {
            init(builder.build())
            generateKey()
        }
    }

    private fun writeAtomic(file: File, bytes: ByteArray) {
        file.parentFile?.mkdirs()
        val atomic = AtomicFile(file)
        val stream = atomic.startWrite()
        try {
            stream.write(bytes)
            stream.fd.sync()
            atomic.finishWrite(stream)
        } catch (error: Exception) {
            atomic.failWrite(stream)
            throw error
        }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val DATA_KEY_BYTES = 32
        private const val GCM_IV_BYTES = 12
        private const val GCM_TAG_BITS = 128
    }
}
