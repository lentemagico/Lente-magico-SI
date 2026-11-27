package com.example.lentemagico.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.lentemagico.data.local.TokenManager
import com.example.lentemagico.data.remote.RetrofitClient

class AuthViewModelFactory(private val context: Context) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val appContext = context.applicationContext
        return AuthViewModel(
            api = RetrofitClient.create(appContext),
            tokenManager = TokenManager(appContext)
        ) as T
    }
}