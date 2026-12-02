package com.example.lentemagico.LoginActivity

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.text.InputType
import android.text.Spannable
import android.text.SpannableString
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.lentemagico.MenuActivity
import com.example.lentemagico.R
import com.example.lentemagico.data.remote.RetrofitClient
import com.example.lentemagico.viewmodel.AuthUiState
import com.example.lentemagico.viewmodel.AuthViewModel
import com.example.lentemagico.viewmodel.AuthViewModelFactory
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException


class LoginActivity : AppCompatActivity() {

    private val viewModel: AuthViewModel by viewModels {
        AuthViewModelFactory(applicationContext)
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
                Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            viewModel.login(usuario, clave)
        }

        // Igual que la web: "¿Olvidaste tu contraseña?" en color normal y solo "Recupérala aquí" en azul y negrita
        val tvOlvido = findViewById<TextView>(R.id.tvOlvidoContrasena)
        val textoOlvido = "¿Olvidaste tu contraseña? Recupérala aquí"
        val inicioLink = textoOlvido.indexOf("Recupérala aquí")

        tvOlvido.text = SpannableString(textoOlvido).apply {
            setSpan(object : ClickableSpan() {
                override fun onClick(widget: View) {
                    mostrarRecuperar()
                }

                override fun updateDrawState(ds: TextPaint) {
                    ds.color = Color.parseColor("#0D6EFD") // solo esta parte en azul
                    ds.isUnderlineText = false
                    ds.typeface = Typeface.DEFAULT_BOLD
                }
            }, inicioLink, textoOlvido.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        tvOlvido.movementMethod = LinkMovementMethod.getInstance()
        tvOlvido.highlightColor = Color.TRANSPARENT

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is AuthUiState.Loading -> {
                            btnIngresar.isEnabled = false
                            btnIngresar.text = "Ingresando..."
                        }
                        is AuthUiState.Success -> {
                            Toast.makeText(this@LoginActivity, "¡Bienvenido!", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this@LoginActivity, MenuActivity::class.java))
                            finish()
                        }
                        is AuthUiState.Error -> {
                            btnIngresar.isEnabled = true
                            btnIngresar.text = "Ingresar"
                            Toast.makeText(this@LoginActivity, state.message, Toast.LENGTH_LONG).show()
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

    // ---------- Colores del diseño (los mismos de la web) ----------
    private val azul = Color.parseColor("#0D6EFD")
    private val azulClaro = Color.parseColor("#6EA8FE")
    private val borde = Color.parseColor("#DEE2E6")
    private val textoOscuro = Color.parseColor("#212529")
    private val textoGris = Color.parseColor("#6C757D")
    private val rojo = Color.parseColor("#DC3545")

    // ---------- Utilidades de diseño (todo se crea por codigo, sin XML) ----------
    private fun dpR(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    // Rectangulo con esquinas redondeadas y borde opcional
    private fun fondo(color: Int, radio: Int, colorBorde: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dpR(radio).toFloat()
            if (colorBorde != null) setStroke(dpR(1), colorBorde)
        }

    // Agrega una vista al contenedor con margen superior y alto opcional
    private fun LinearLayout.agregar(
        vista: View,
        margenSuperior: Int = 0,
        alto: Int = ViewGroup.LayoutParams.WRAP_CONTENT,
        ancho: Int = ViewGroup.LayoutParams.MATCH_PARENT,
    ) {
        addView(vista, LinearLayout.LayoutParams(ancho, alto).apply {
            topMargin = dpR(margenSuperior)
        })
    }

    private fun contenedor(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = fondo(Color.WHITE, 16)
        setPadding(dpR(24), dpR(24), dpR(24), dpR(24))
    }

    private fun titulo(t: String) = TextView(this).apply {
        text = t
        textSize = 22f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setTextColor(textoOscuro)
    }

    private fun descripcion(t: String) = TextView(this).apply {
        text = t
        textSize = 14f
        gravity = Gravity.CENTER
        setTextColor(textoGris)
    }

    private fun etiqueta(t: String) = TextView(this).apply {
        text = t
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(textoOscuro)
    }

    private fun campoR(hint: String, tipo: Int): EditText = EditText(this).apply {
        this.hint = hint
        inputType = tipo
        textSize = 15f
        background = fondo(Color.WHITE, 8, borde)
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dpR(14), 0, dpR(14), 0)
        setTextColor(textoOscuro)
        setHintTextColor(textoGris)
    }

    // Texto rojo para errores, oculto hasta que haga falta
    private fun mensajeError() = TextView(this).apply {
        textSize = 13f
        setTextColor(rojo)
        visibility = View.GONE
    }

    private fun mostrarMensaje(tv: TextView, texto: String) {
        tv.text = texto
        tv.visibility = View.VISIBLE
    }

    // Boton azul con esquinas redondeadas; se aclara cuando esta deshabilitado
    private fun botonPrimario(t: String) = Button(this).apply {
        text = t
        isAllCaps = false
        textSize = 15f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        background = StateListDrawable().apply {
            addState(intArrayOf(-android.R.attr.state_enabled), fondo(azulClaro, 8))
            addState(intArrayOf(), fondo(azul, 8))
        }
    }

    // Enlace azul tipo "Volver"
    private fun enlace(t: String) = TextView(this).apply {
        text = t
        textSize = 15f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(azul)
        setPadding(dpR(4), dpR(4), dpR(4), dpR(4))
    }

    // Dialogo con fondo transparente para que se vean las esquinas redondeadas
    private fun crearDialogo(vista: View): AlertDialog {
        val dialogo = AlertDialog.Builder(this).setView(vista).create()
        dialogo.window?.setBackgroundDrawableResource(android.R.color.transparent)
        return dialogo
    }

    private fun errorRecuperar(e: Throwable): String = when (e) {
        is HttpException -> try {
            JsonParser.parseString(e.response()?.errorBody()?.string().orEmpty())
                .asJsonObject.get("error")?.asString ?: "Error ${e.code()}"
        } catch (x: Exception) {
            "Error ${e.code()} del servidor."
        }
        is IOException -> "No se pudo conectar con el servidor de recuperación."
        else -> e.message ?: "Ocurrió un error inesperado."
    }

    // ---------- Paso 1: pedir el código por correo ----------
    private fun mostrarRecuperar() {
        val etCorreo = campoR(
            "Ingrese su correo",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        )
        val tvMsg = mensajeError()
        val btn = botonPrimario("Enviar solicitud")
        val tvVolver = enlace("Volver")

        val caja = contenedor().apply {
            agregar(titulo("Recuperar contraseña"))
            agregar(descripcion("Ingresa tu correo electrónico para recuperar el acceso a tu cuenta."), 8)
            agregar(etiqueta("Correo electrónico"), 20)
            agregar(etCorreo, 8, dpR(50))
            agregar(tvMsg, 8)
            agregar(btn, 16, dpR(50))
            agregar(tvVolver, 12, ancho = ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        val dialogo = crearDialogo(caja)
        dialogo.show()

        tvVolver.setOnClickListener { dialogo.dismiss() }

        btn.setOnClickListener {
            val correo = etCorreo.text.toString().trim()
            if (correo.isEmpty()) {
                mostrarMensaje(tvMsg, "Escribe tu correo.")
                return@setOnClickListener
            }
            tvMsg.visibility = View.GONE
            btn.isEnabled = false
            btn.text = "Enviando..."
            lifecycleScope.launch {
                try {
                    val body = JsonObject().apply { addProperty("correo", correo) }
                    val r = RetrofitClient.createRecuperar().solicitar(body)
                    val msg = if (r.isJsonObject) r.asJsonObject.get("mensaje")?.asString else null
                    Toast.makeText(
                        this@LoginActivity,
                        msg ?: "Revisa tu correo, te enviamos un código.",
                        Toast.LENGTH_LONG
                    ).show()
                    dialogo.dismiss()
                    mostrarRestablecer(correo)
                } catch (e: Exception) {
                    mostrarMensaje(tvMsg, errorRecuperar(e))
                    btn.isEnabled = true
                    btn.text = "Enviar solicitud"
                }
            }
        }
    }

    // ---------- Paso 2: código + nueva contraseña ----------
    private fun mostrarRestablecer(correoInicial: String) {
        val etCorreo = campoR(
            "Ingrese su correo",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        )
        etCorreo.setText(correoInicial)
        val etCodigo = campoR("Código de 6 dígitos", InputType.TYPE_CLASS_NUMBER)
        val pass = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        val etNueva = campoR("Mínimo 8 caracteres", pass)
        val etConfirmar = campoR("Repite la contraseña", pass)
        val tvMsg = mensajeError()
        val btn = botonPrimario("Cambiar contraseña")
        val tvVolver = enlace("Volver")

        val caja = contenedor().apply {
            agregar(titulo("Nueva contraseña"))
            agregar(descripcion("Ingresa el código que enviamos a tu correo y tu nueva contraseña."), 8)
            agregar(tvMsg, 12)
            agregar(etiqueta("Correo electrónico"), 16)
            agregar(etCorreo, 8, dpR(50))
            agregar(etiqueta("Código de recuperación"), 14)
            agregar(etCodigo, 8, dpR(50))
            agregar(etiqueta("Nueva contraseña"), 14)
            agregar(etNueva, 8, dpR(50))
            agregar(etiqueta("Confirmar contraseña"), 14)
            agregar(etConfirmar, 8, dpR(50))
            agregar(btn, 20, dpR(50))
            agregar(tvVolver, 12, ancho = ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        // ScrollView para que se pueda desplazar cuando aparece el teclado
        val dialogo = crearDialogo(ScrollView(this).apply { addView(caja) })
        dialogo.show()

        tvVolver.setOnClickListener { dialogo.dismiss() }

        btn.setOnClickListener {
            val correo = etCorreo.text.toString().trim()
            val codigo = etCodigo.text.toString().trim()
            val nueva = etNueva.text.toString()
            val confirmar = etConfirmar.text.toString()

            when {
                correo.isEmpty() || codigo.isEmpty() -> {
                    mostrarMensaje(tvMsg, "Completa el correo y el código."); return@setOnClickListener
                }
                nueva.length < 8 -> {
                    mostrarMensaje(tvMsg, "La contraseña debe tener mínimo 8 caracteres."); return@setOnClickListener
                }
                nueva != confirmar -> {
                    mostrarMensaje(tvMsg, "Las contraseñas no coinciden."); return@setOnClickListener
                }
            }

            tvMsg.visibility = View.GONE
            btn.isEnabled = false
            btn.text = "Guardando..."
            lifecycleScope.launch {
                try {
                    val body = JsonObject().apply {
                        addProperty("correo", correo)
                        addProperty("codigo", codigo)
                        addProperty("nuevaContrasena", nueva)
                    }
                    val r = RetrofitClient.createRecuperar().cambiar(body)
                    val msg = if (r.isJsonObject) r.asJsonObject.get("mensaje")?.asString else null
                    Toast.makeText(
                        this@LoginActivity,
                        msg ?: "Contraseña actualizada. Ya puedes iniciar sesión.",
                        Toast.LENGTH_LONG
                    ).show()
                    dialogo.dismiss()
                } catch (e: Exception) {
                    mostrarMensaje(tvMsg, errorRecuperar(e))
                    btn.isEnabled = true
                    btn.text = "Cambiar contraseña"
                }
            }
        }
    }
}