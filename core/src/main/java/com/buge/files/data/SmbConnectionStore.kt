// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Buge Studio

package com.buge.files

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

data class SmbCredentials(
    val host: String,
    val share: String,
    val username: String,
    val password: String,
    val domain: String = "",
    val port: Int = 445
) {
    val authority: String get() = "$host/$share"
    val displayLabel: String get() = if (share.isBlank()) host else "$host/$share"
}

class SmbConnectionStore(private val context: Context) {
    private val fallbackPrefs: SharedPreferences by lazy {
        context.getSharedPreferences("buge_smb_connections_fallback", Context.MODE_PRIVATE)
    }
    private val encryptedPrefs: SharedPreferences? by lazy {
        runCatching {
            val key = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                "buge_smb_connections",
                key,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrNull()
    }

    fun save(credentials: SmbCredentials) {
        val saved = encryptedPrefs?.let { prefs -> runCatching { saveTo(prefs, credentials) }.isSuccess } == true
        if (!saved) saveTo(fallbackPrefs, credentials)
    }

    fun load(host: String, share: String): SmbCredentials? {
        val fromEncrypted = encryptedPrefs?.let { prefs -> runCatching { loadFrom(prefs, host, share) }.getOrNull() }
        if (fromEncrypted != null) return fromEncrypted
        return runCatching { loadFrom(fallbackPrefs, host, share) }.getOrNull()
    }

    fun remove(host: String, share: String) {
        encryptedPrefs?.let { prefs -> runCatching { removeFrom(prefs, host, share) } }
        runCatching { removeFrom(fallbackPrefs, host, share) }
    }

    private fun saveTo(prefs: SharedPreferences, credentials: SmbCredentials) {
        val authority = credentials.authority
        val prefix = keyPrefix(authority)
        prefs.edit()
            .putString(prefix + "host", credentials.host)
            .putString(prefix + "share", credentials.share)
            .putString(prefix + "user", credentials.username)
            .putString(prefix + "pass", credentials.password)
            .putString(prefix + "domain", credentials.domain)
            .putInt(prefix + "port", credentials.port)
            .putStringSet(indexKey, prefs.getStringSet(indexKey, emptySet()).orEmpty() + authority)
            .apply()
    }

    private fun loadFrom(prefs: SharedPreferences, host: String, share: String): SmbCredentials? {
        val authority = "$host/$share"
        val prefix = keyPrefix(authority)
        val storedHost = prefs.getString(prefix + "host", null)
        if (storedHost != null) {
            return SmbCredentials(
                host = storedHost,
                share = prefs.getString(prefix + "share", share).orEmpty(),
                username = prefs.getString(prefix + "user", "").orEmpty(),
                password = prefs.getString(prefix + "pass", "").orEmpty(),
                domain = prefs.getString(prefix + "domain", "").orEmpty(),
                port = prefs.getInt(prefix + "port", 445)
            )
        }
        if (share.isNotBlank()) {
            return loadFrom(prefs, host, "")?.copy(share = share)
        }
        return null
    }

    private fun removeFrom(prefs: SharedPreferences, host: String, share: String) {
        val authority = "$host/$share"
        val prefix = keyPrefix(authority)
        prefs.edit()
            .remove(prefix + "host")
            .remove(prefix + "share")
            .remove(prefix + "user")
            .remove(prefix + "pass")
            .remove(prefix + "domain")
            .remove(prefix + "port")
            .putStringSet(indexKey, prefs.getStringSet(indexKey, emptySet()).orEmpty() - authority)
            .apply()
    }

    private fun keyPrefix(authority: String) = authority.replace(Regex("[^A-Za-z0-9]"), "_") + "::"

    private companion object {
        const val indexKey = "connection_index"
    }
}
