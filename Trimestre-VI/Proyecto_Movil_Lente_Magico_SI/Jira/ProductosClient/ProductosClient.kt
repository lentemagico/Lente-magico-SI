package com.example.lente_magico_si_bodega.data.remote

import android.content.Context
import com.example.lente_magico_si_bodega.data.local.TokenManager
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ProductosClient {

    // Laravel (el mismo servidor del login).
    // 🔧 Emulador + php artisan serve:  "http://10.0.2.2:8000/api/"
    // 🔧 Celular físico: IP de tu PC, ej. "http://192.168.1.50:8000/api/"
    //    (y arrancar con: php artisan serve --host=0.0.0.0)
    // OJO: debe terminar siempre con "/"
    private const val BASE_URL = "http://10.0.2.2:8000/api/"

    fun create(context: Context): ProductosApi {
        val tokenManager = TokenManager(context.applicationContext)

        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }

        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenManager))   // manda el token del login
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        val gson = GsonBuilder().serializeNulls().create()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ProductosApi::class.java)
    }
}