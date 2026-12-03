package com.example.lentemagico_caja.LoginActivity

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.lentemagico_caja.MenuActivity
import com.example.lentemagico_caja.R
import com.example.lentemagico_caja.data.local.TokenManager
import com.example.lentemagico_caja.data.remote.RetrofitClient
import com.example.lentemagico_caja.viewmodel.AuthUiState
import com.example.lentemagico_caja.viewmodel.AuthViewModel
import com.example.lentemagico_caja.viewmodel.AuthViewModelFactory
import kotlinx.coroutines.launch

class LoginActivityC : AppCompatActivity() {

    private val viewModel: AuthViewModel by viewModels {
        AuthViewModelFactory(
            RetrofitClient.create(this),
            TokenManager(this)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_login2)

        val etUsuario = findViewById<EditText>(R.id.etEmail)
        val etClave = findViewById<EditText>(R.id.etPassword)
        val btnIngresar = findViewById<Button>(R.id.btnLogin)

        btnIngresar.setOnClickListener {

            val usuario = etUsuario.text.toString().trim()
            val clave = etClave.text.toString()

            if (usuario.isBlank() || clave.isBlank()) {
                Toast.makeText(
                    this,
                    "Completa todos los campos",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            viewModel.login(usuario, clave)
        }

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                viewModel.uiState.collect { state ->

                    when (state) {

                        is AuthUiState.Loading -> {
                            btnIngresar.isEnabled = false
                            btnIngresar.text = "Ingresando..."
                        }

                        is AuthUiState.Success -> {

                            val intent = Intent(
                                this@LoginActivityC,
                                MenuActivity::class.java
                            ).apply {
                                putExtra("nombre", state.user.displayName)
                                putExtra("rol", state.user.rol)
                                putExtra("userId", state.user.userId)
                            }

                            Toast.makeText(
                                this@LoginActivityC,
                                "¡Bienvenido!",
                                Toast.LENGTH_SHORT
                            ).show()

                            startActivity(intent)
                            finish()
                        }

                        is AuthUiState.Error -> {

                            btnIngresar.isEnabled = true
                            btnIngresar.text = "Ingresar"

                            Toast.makeText(
                                this@LoginActivityC,
                                state.message,
                                Toast.LENGTH_LONG
                            ).show()
                        }

                        is AuthUiState.Idle -> {

                            btnIngresar.isEnabled = true
                            btnIngresar.text = "Ingresar"
                        }
                    }
                }
            }
        }
    }
}