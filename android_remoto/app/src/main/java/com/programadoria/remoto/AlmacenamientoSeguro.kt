package com.programadoria.remoto

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** Guarda la URL del PC y el token Bearer cifrados con EncryptedSharedPreferences. */
class AlmacenamientoSeguro(contexto: Context) {

    private val preferencias: SharedPreferences = run {
        val clave = MasterKey.Builder(contexto)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            contexto,
            "programadoria_remoto",
            clave,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    var url: String
        get() = preferencias.getString(CLAVE_URL, "") ?: ""
        set(valor) = preferencias.edit().putString(CLAVE_URL, valor.trim().trimEnd('/')).apply()

    var token: String
        get() = preferencias.getString(CLAVE_TOKEN, "") ?: ""
        set(valor) = preferencias.edit().putString(CLAVE_TOKEN, valor.trim()).apply()

    val vinculado: Boolean
        get() = url.isNotBlank() && token.isNotBlank()

    fun olvidar() {
        preferencias.edit().clear().apply()
    }

    private companion object {
        const val CLAVE_URL = "url"
        const val CLAVE_TOKEN = "token"
    }
}
