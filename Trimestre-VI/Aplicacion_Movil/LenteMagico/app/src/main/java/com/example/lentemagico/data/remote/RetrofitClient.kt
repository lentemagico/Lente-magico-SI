package com.example.lentemagico.data.remote

import android.content.Context
import android.os.Build
import com.example.lentemagico.data.local.TokenManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    private const val URL_EMULADOR = "http://10.0.2.2:8000/api/"

    // Celular físico conectado al hotspot del PC
    //private const val URL_CELULAR = "http://192.168.137.1:8000/api/"
    private const val URL_CELULAR = "http://192.168.1.12:8000/api/"

    private fun esEmulador(): Boolean {
        return Build.FINGERPRINT.contains("generic") ||
                Build.FINGERPRINT.contains("emulator") ||
                Build.MODEL.contains("Emulator") ||
                Build.MODEL.contains("Android SDK built for") ||
                Build.MANUFACTURER.contains("Genymotion") ||
                Build.PRODUCT.contains("sdk") ||
                Build.HARDWARE.contains("ranchu") ||
                Build.HARDWARE.contains("goldfish")
    }
    private const val RECUP_EMULADOR = "http://10.0.2.2:5000/api/recuperar/"
    private const val RECUP_CELULAR = "http://192.168.137.1:5000/api/recuperar/"

    fun createRecuperar(): RecuperarApi {
        val emulador = android.os.Build.FINGERPRINT.contains("generic") ||
                android.os.Build.HARDWARE.contains("ranchu") ||
                android.os.Build.HARDWARE.contains("goldfish")

        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(if (emulador) RECUP_EMULADOR else RECUP_CELULAR)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(RecuperarApi::class.java)
    }

    private val BASE_URL: String
        get() = if (esEmulador()) URL_EMULADOR else URL_CELULAR

    fun create(context: Context): ApiService {
        val tokenManager = TokenManager(context.applicationContext)

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenManager))
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}