package com.example.lentemagico.administrador

import android.app.AlertDialog
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.lentemagico.R
import com.example.lentemagico.data.remote.ApiService
import com.example.lentemagico.data.remote.RetrofitClient
import com.example.lentemagico.lista
import com.example.lentemagico.mensajeError
import com.example.lentemagico.texto
import com.google.gson.JsonObject
import kotlinx.coroutines.launch

class AutorizacionesActivity : AppCompatActivity() {

    private data class Fila(val id: String, val nombre: String, val usuarios: Int)

    private lateinit var api: ApiService
    private lateinit var contenedor: LinearLayout
    private lateinit var etBuscar: EditText
    private lateinit var tvContador: TextView

    private var filas = listOf<Fila>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_autorizaciones)

        api = RetrofitClient.create(applicationContext)
        contenedor = findViewById(R.id.contenedor)
        etBuscar = findViewById(R.id.etBuscar)
        tvContador = findViewById(R.id.tvContador)

        findViewById<TextView>(R.id.btnVolver).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnNuevo).setOnClickListener { mostrarFormulario(null) }

        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { pintar() }
            override fun afterTextChanged(s: Editable?) {}
        })

        cargar()
    }

    private fun cargar() {
        tvContador.text = "Cargando..."
        lifecycleScope.launch {
            try {
                val roles = lista { api.getAutorizaciones() }
                val asignaciones = lista { api.getAutorizacionUsuario() }
                    .groupingBy { it.texto("id_autorizacion") }.eachCount()

                filas = roles
                    .sortedBy { it.texto("id")?.toIntOrNull() ?: 0 }
                    .map {
                        val id = it.texto("id") ?: ""
                        Fila(id, it.texto("nombre") ?: "-", asignaciones[id] ?: 0)
                    }
                pintar()
            } catch (e: Exception) {
                tvContador.text = "No se pudieron cargar los datos"
                Toast.makeText(this@AutorizacionesActivity, mensajeError(e), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun pintar() {
        val texto = etBuscar.text.toString().trim().lowercase()
        val filtradas = filas.filter { it.nombre.lowercase().contains(texto) }

        contenedor.removeAllViews()
        for (f in filtradas) {
            val vista = layoutInflater.inflate(R.layout.item_autorizacion, contenedor, false)
            vista.findViewById<TextView>(R.id.tvNombre).text = "${f.id} - ${f.nombre}"
            vista.findViewById<TextView>(R.id.tvUsuarios).text = "${f.usuarios} usuario(s) con este rol"
            vista.findViewById<TextView>(R.id.btnEditar).setOnClickListener { mostrarFormulario(f) }
            vista.findViewById<TextView>(R.id.btnEliminar).setOnClickListener { confirmarEliminar(f) }
            contenedor.addView(vista)
        }
        tvContador.text = "${filtradas.size} autorización(es) encontradas"
    }

    private fun confirmarEliminar(f: Fila) {
        if (f.usuarios > 0) {
            AlertDialog.Builder(this)
                .setMessage("No se puede eliminar \"${f.nombre}\": tiene ${f.usuarios} usuario(s) asignado(s).")
                .setPositiveButton("Entendido", null)
                .show()
            return
        }
        AlertDialog.Builder(this)
            .setMessage("¿Seguro que quieres eliminar \"${f.nombre}\"?")
            .setPositiveButton("Eliminar") { _, _ ->
                lifecycleScope.launch {
                    try {
                        api.eliminarAutorizacion(f.id)
                        Toast.makeText(this@AutorizacionesActivity, "Autorización eliminada correctamente", Toast.LENGTH_SHORT).show()
                        cargar()
                    } catch (e: Exception) {
                        Toast.makeText(this@AutorizacionesActivity, mensajeError(e), Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun mostrarFormulario(editando: Fila?) {
        val nombre = EditText(this).apply {
            hint = "Nombre de la autorización *"
            filters = arrayOf(InputFilter.LengthFilter(50))   // Autorizacion.nombre VARCHAR(50)
            setText(editando?.nombre)
        }
        val margen = (20 * resources.displayMetrics.density).toInt()
        val caja = FrameLayout(this).apply {
            setPadding(margen, margen / 2, margen, 0)
            addView(nombre)
        }

        val dialogo = AlertDialog.Builder(this)
            .setTitle(if (editando != null) "Editar autorización" else "Nueva autorización")
            .setView(caja)
            .setPositiveButton("Guardar", null)
            .setNegativeButton("Cancelar", null)
            .create()

        dialogo.setOnShowListener {
            val btnGuardar = dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
            btnGuardar.setOnClickListener {
                val valor = nombre.text.toString().trim()
                if (valor.isEmpty()) {
                    Toast.makeText(this, "El nombre es obligatorio", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val body = JsonObject().apply { addProperty("nombre", valor) }

                btnGuardar.isEnabled = false
                lifecycleScope.launch {
                    try {
                        if (editando == null) api.crearAutorizacion(body)
                        else api.editarAutorizacion(editando.id, body)
                        Toast.makeText(
                            this@AutorizacionesActivity,
                            if (editando == null) "Autorización creada correctamente" else "Autorización actualizada correctamente",
                            Toast.LENGTH_SHORT
                        ).show()
                        dialogo.dismiss()
                        cargar()
                    } catch (e: Exception) {
                        btnGuardar.isEnabled = true
                        Toast.makeText(this@AutorizacionesActivity, mensajeError(e), Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        dialogo.show()
    }
}