package com.example.ompprototype

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey

/** Stores a keyed verifier, never the PIN itself. This is an in-app prototype lock, not device security. */
internal object OmpPinStore {
    private const val KEY_ALIAS = "omp.screen-lock.pin-check.v1"
    private const val PREFS = "omp_screen_lock"
    private const val VERIFIER = "pin_verifier"

    fun hasPin(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains(VERIFIER)

    fun setPin(context: Context, pin: String) {
        require(pin.length == 4 && pin.all(Char::isDigit))
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(getOrCreateKey())
        val verifier = mac.doFinal(pin.toByteArray(Charsets.UTF_8))
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(VERIFIER, Base64.encodeToString(verifier, Base64.NO_WRAP))
            .apply()
    }

    fun matches(context: Context, pin: String): Boolean {
        if (pin.length != 4 || !pin.all(Char::isDigit)) return false
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(VERIFIER, null) ?: return false
        return try {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(getOrCreateKey())
            val candidate = mac.doFinal(pin.toByteArray(Charsets.UTF_8))
            MessageDigest.isEqual(Base64.decode(stored, Base64.NO_WRAP), candidate)
        } catch (_: Exception) {
            false
        }
    }

    fun removePin(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(VERIFIER)
            .apply()
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (keyStore.containsAlias(KEY_ALIAS)) keyStore.deleteEntry(KEY_ALIAS)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_HMAC_SHA256,
            "AndroidKeyStore"
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
            )
                .setDigests(KeyProperties.DIGEST_SHA256)
                .build()
        )
        return generator.generateKey()
    }
}
