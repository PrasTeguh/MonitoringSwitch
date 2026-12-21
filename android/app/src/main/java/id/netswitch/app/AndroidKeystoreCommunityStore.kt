package id.netswitch.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores SNMPv2c community strings encrypted with an Android Keystore AES key.
 * Only an opaque reference is stored with a switch record; plaintext is returned
 * only to the native SNMP transport at request time.
 */
class AndroidKeystoreCommunityStore(context: Context) : SnmpCommunityProvider {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    @Synchronized
    fun save(credentialReference: String, community: String) {
        require(credentialReference.isNotBlank()) { "Credential reference is required." }
        require(community.isNotEmpty()) { "Community string is required." }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        cipher.updateAAD(credentialReference.toByteArray(Charsets.UTF_8))
        val encrypted = cipher.doFinal(community.toByteArray(Charsets.UTF_8))
        val payload = cipher.iv + encrypted
        check(preferences.edit().putString(credentialReference, Base64.encodeToString(payload, Base64.NO_WRAP)).commit()) {
            "Unable to persist encrypted SNMP credential."
        }
    }

    @Synchronized
    fun delete(credentialReference: String) {
        preferences.edit().remove(credentialReference).apply()
    }

    @Synchronized
    override suspend fun readCommunity(credentialReference: String): String {
        require(credentialReference.isNotBlank()) { "Credential reference is required." }
        val encoded = preferences.getString(credentialReference, null)
            ?: throw IllegalStateException("SNMP credential was not found.")
        val payload = Base64.decode(encoded, Base64.NO_WRAP)
        require(payload.size > GCM_IV_BYTES) { "Stored SNMP credential is invalid." }
        val iv = payload.copyOfRange(0, GCM_IV_BYTES)
        val ciphertext = payload.copyOfRange(GCM_IV_BYTES, payload.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(credentialReference.toByteArray(Charsets.UTF_8))
        return cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val PREFERENCES = "netswitch_encrypted_credentials"
        const val KEY_ALIAS = "netswitch.snmp.community.v1"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_BYTES = 12
        const val GCM_TAG_BITS = 128
    }
}
