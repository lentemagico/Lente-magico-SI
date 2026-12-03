
package com.example.lentemagico_caja.data.remote

import com.example.lentemagico_caja.data.local.TokenManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val tokenManager: TokenManager
) : Interceptor {

    override fun intercept(
        chain: Interceptor.Chain
    ): Response {

        val token = runBlocking {
            tokenManager.getToken()
        }

        val request = chain.request()
            .newBuilder()
            .addHeader(
                "Accept",
                "application/json"
            )
            .apply {

                if (
                    token != null &&
                    !chain.request().url.encodedPath.endsWith("/login")
                ) {
                    addHeader(
                        "Authorization",
                        "Bearer $token"
                    )
                }
            }
            .build()

        return chain.proceed(request)
    }
}
