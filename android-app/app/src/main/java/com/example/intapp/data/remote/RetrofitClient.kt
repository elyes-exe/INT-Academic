package com.example.intapp.data.remote

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.intapp.BuildConfig
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private var service: IntApiService? = null
    private var cookieJar: SecureSessionCookieJar? = null

    val apiService: IntApiService
        get() = checkNotNull(service) { "RetrofitClient.initialize(context) must run before creating repositories." }

    @Synchronized
    fun initialize(context: Context) {
        if (service != null) return
        val baseUrl = BuildConfig.API_BASE_URL.trim()
        require(baseUrl.startsWith("https://") || (BuildConfig.DEBUG && baseUrl.startsWith("http://"))) {
            "Configure INT_API_BASE_URL (debug) or INT_RELEASE_API_BASE_URL (release) with an HTTPS URL."
        }
        require(baseUrl.endsWith("/")) { "The API base URL must end with a slash." }

        val jar = SecureSessionCookieJar(context.applicationContext)
        cookieJar = jar
        val client = OkHttpClient.Builder()
            .cookieJar(jar)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
        service = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(IntApiService::class.java)
    }

    fun clearSession() {
        cookieJar?.clear()
    }
}

/** Persists only the server's HttpOnly int_session cookie, encrypted with an Android Keystore key. */
private class SecureSessionCookieJar(context: Context) : CookieJar {
    private val preferences = context.getSharedPreferences("secure_server_session", Context.MODE_PRIVATE)
    private val alias = "int_session_cookie_key"
    private val field = "encrypted_cookie"

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val sessionCookie = cookies.firstOrNull { it.name == "int_session" && it.matches(url) }
        if (sessionCookie == null) return
        val serialized = listOf(
            sessionCookie.name,
            sessionCookie.value,
            sessionCookie.domain,
            sessionCookie.path,
            sessionCookie.expiresAt.toString(),
            sessionCookie.secure.toString(),
            sessionCookie.httpOnly.toString(),
            sessionCookie.hostOnly.toString()
        ).joinToString("\n")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getKey())
        val encrypted = cipher.iv + cipher.doFinal(serialized.toByteArray(Charsets.UTF_8))
        preferences.edit().putString(field, Base64.encodeToString(encrypted, Base64.NO_WRAP)).apply()
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val encoded = preferences.getString(field, null) ?: return emptyList()
        return try {
            val bytes = Base64.decode(encoded, Base64.NO_WRAP)
            if (bytes.size <= 12) return emptyList()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getKey(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
            val values = cipher.doFinal(bytes.copyOfRange(12, bytes.size)).toString(Charsets.UTF_8).split('\n')
            if (values.size != 8) return emptyList()
            val builder = Cookie.Builder()
                .name(values[0]).value(values[1]).path(values[3])
                .expiresAt(values[4].toLong())
            if (values[7].toBoolean()) builder.hostOnlyDomain(values[2]) else builder.domain(values[2])
            if (values[5].toBoolean()) builder.secure()
            if (values[6].toBoolean()) builder.httpOnly()
            val cookie = builder.build()
            if (cookie.expiresAt <= System.currentTimeMillis() || !cookie.matches(url)) {
                clear()
                emptyList()
            } else listOf(cookie)
        } catch (_: Exception) {
            clear()
            emptyList()
        }
    }

    @Synchronized
    fun clear() {
        preferences.edit().remove(field).apply()
    }

    private fun getKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
