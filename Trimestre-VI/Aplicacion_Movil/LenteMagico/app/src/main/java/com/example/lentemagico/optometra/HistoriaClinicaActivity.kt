package com.example.lentemagico.optometra

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.lentemagico.R
import com.example.lentemagico.data.remote.ApiService
import com.example.lentemagico.data.remote.Paciente
import com.example.lentemagico.data.remote.RetrofitClient
import com.example.lentemagico.data.remote.mensaje
import com.example.lentemagico.data.remote.pacientes
import com.google.gson.JsonObject
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoriaClinicaActivity : AppCompatActivity() {

    private lateinit var api: ApiService
    private var sinHistoria = emptyList<Paciente>()   // solo pacientes que aún no tienen historia

    private lateinit var spPaciente: Spinner
    private lateinit var etFechaApertura: EditText
    private lateinit var tvMensaje: TextView
    private lateinit var btnGuardar: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registro_historia_clinica)

        api = RetrofitClient.create(this)

        spPaciente = findViewById(R.id.spPaciente)
        etFechaApertura = findViewById(R.id.etFechaApertura)
        tvMensaje = findViewById(R.id.tvMensaje)
        btnGuardar = findViewById(R.id.btnGuardar)

        findViewById<TextView>(R.id.btnVolver).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnCancelar).setOnClickListener { finish() }
        btnGuardar.setOnClickListener { guardar() }

        etFechaApertura.setText(hoy())
        llenar(listOf("Cargando pacientes..."))

        lifecycleScope.launch {
            try {
                sinHistoria = api.pacientes().filter { it.id_historia == null }
                llenar(listOf("Seleccione un paciente") +
                        sinHistoria.map { "${it.nombre} — Documento: ${it.documento}" })
                if (sinHistoria.isEmpty()) mostrar("Todos los pacientes ya tienen historia clínica.", true)
            } catch (e: Exception) {
                mostrar(e.mensaje())
            }
        }
    }

    private fun guardar() {
        tvMensaje.visibility = View.GONE
        val pac = sinHistoria.getOrNull(spPaciente.selectedItemPosition - 1)
            ?: return mostrar("Selecciona un paciente.")

        val body = JsonObject().apply {
            addProperty("id_cliente", pac.id_cliente)
            addProperty("fecha_apertura", hoy())
        }

        btnGuardar.isEnabled = false
        lifecycleScope.launch {
            try {
                api.crearHistoria(body)
                mostrar("¡Historia clínica registrada con éxito!", true)
                delay(1200)
                startActivity(Intent(this@HistoriaClinicaActivity, AgregarConsultaActivity::class.java))
                finish()
            } catch (e: Exception) {
                mostrar(e.mensaje())
                btnGuardar.isEnabled = true
            }
        }
    }

    private fun llenar(items: List<String>) {
        spPaciente.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
    }

    private fun hoy() = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private fun mostrar(msg: String, exito: Boolean = false) {
        tvMensaje.text = msg
        tvMensaje.setBackgroundColor(if (exito) 0xFFD1E7DD.toInt() else 0xFFF8D7DA.toInt())
        tvMensaje.setTextColor(if (exito) 0xFF0F5132.toInt() else 0xFF842029.toInt())
        tvMensaje.visibility = View.VISIBLE
    }
}