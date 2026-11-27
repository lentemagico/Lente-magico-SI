package com.example.lentemagico.administrador

import com.example.lentemagico.R
import com.example.lentemagico.lista
import com.example.lentemagico.texto
import com.example.lentemagico.mensajeError
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.lentemagico.data.remote.ApiService
import com.example.lentemagico.data.remote.RetrofitClient
import kotlinx.coroutines.launch

class LogErroresActivity : AppCompatActivity() {

    private data class Fila(
        val nivel: String,
        val usuario: String,
        val mensaje: String,
        val fecha: String
    )

    private lateinit var api: ApiService
    private lateinit var contenedor: LinearLayout
    private lateinit var etBuscar: EditText
    private lateinit var spNivel: Spinner
    private lateinit var tvContador: TextView

    private var filas = listOf<Fila>()
    private val TODOS = "Todos los niveles"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_log_errores)

        api = RetrofitClient.create(applicationContext)
        contenedor = findViewById(R.id.contenedor)
        etBuscar = findViewById(R.id.etBuscar)
        spNivel = findViewById(R.id.spNivel)
        tvContador = findViewById(R.id.tvContador)

        findViewById<TextView>(R.id.btnVolver).setOnClickListener { finish() }

        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { pintar() }
            override fun afterTextChanged(s: Editable?) {}
        })

        spNivel.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { pintar() }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        cargar()
    }

    private fun cargar() {
        tvContador.text = "Cargando registros..."
        lifecycleScope.launch {
            try {
                filas = lista { api.getLogErrores() }
                    .sortedByDescending { it.texto("fecha") ?: "" }
                    .map {
                        Fila(
                            nivel = it.texto("nivel") ?: "-",
                            usuario = it.texto("nombre_usuario") ?: "-",
                            mensaje = it.texto("mensaje") ?: "",
                            fecha = (it.texto("fecha") ?: "").take(10)
                                .split("-").reversed().joinToString("/")
                        )
                    }

                val seleccion = spNivel.selectedItemPosition
                val niveles = listOf(TODOS) + filas.map { it.nivel }.distinct().sorted()
                spNivel.adapter = ArrayAdapter(
                    this@LogErroresActivity, android.R.layout.simple_spinner_dropdown_item, niveles
                )
                if (seleccion in niveles.indices) spNivel.setSelection(seleccion)
                pintar()
            } catch (e: Exception) {
                tvContador.text = "No se pudieron cargar los datos"
                Toast.makeText(this@LogErroresActivity, mensajeError(e), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun colorNivel(nivel: String): String {
        val n = nivel.lowercase()
        return when {
            n.contains("crit") || n.contains("error") || n.contains("fatal") -> "#DC3545"
            n.contains("warn") || n.contains("advert") -> "#FD7E14"
            n.contains("info") -> "#0D6EFD"
            else -> "#6C757D"
        }
    }

    private fun pintar() {
        val texto = etBuscar.text.toString().trim().lowercase()
        val nivelSel = spNivel.selectedItem as? String ?: TODOS

        val filtradas = filas.filter {
            (it.usuario.lowercase().contains(texto) || it.mensaje.lowercase().contains(texto)) &&
                    (nivelSel == TODOS || it.nivel == nivelSel)
        }

        contenedor.removeAllViews()
        for (f in filtradas) {
            val vista = layoutInflater.inflate(R.layout.item_log_error, contenedor, false)
            val tvNivel = vista.findViewById<TextView>(R.id.tvNivel)
            tvNivel.text = f.nivel
            tvNivel.background = GradientDrawable().apply {
                cornerRadius = 40f
                setColor(Color.parseColor(colorNivel(f.nivel)))
            }
            vista.findViewById<TextView>(R.id.tvFecha).text = f.fecha
            vista.findViewById<TextView>(R.id.tvUsuario).text = f.usuario
            vista.findViewById<TextView>(R.id.tvMensaje).text = f.mensaje
            contenedor.addView(vista)
        }
        tvContador.text = "${filtradas.size} registro(s) encontrados"
    }
}