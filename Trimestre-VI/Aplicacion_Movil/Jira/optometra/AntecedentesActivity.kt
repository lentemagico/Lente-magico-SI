package com.example.lentemagico.optometra

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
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

class AntecedentesActivity : AppCompatActivity() {

    private lateinit var api: ApiService
    private var listaPacientes = emptyList<Paciente>()

    private lateinit var spPaciente: Spinner
    private lateinit var etHistoria: EditText
    private lateinit var etAntecedentes: EditText
    private lateinit var tvMensaje: TextView
    private lateinit var btnGuardar: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registro_antecedentes)

        api = RetrofitClient.create(this)

        spPaciente = findViewById(R.id.spPaciente)
        etHistoria = findViewById(R.id.etHistoria)
        etAntecedentes = findViewById(R.id.etAntecedentes)
        tvMensaje = findViewById(R.id.tvMensaje)
        btnGuardar = findViewById(R.id.btnGuardar)

        findViewById<TextView>(R.id.btnVolver).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnCancelar).setOnClickListener { finish() }
        btnGuardar.setOnClickListener { guardar() }

        llenar(listOf("Cargando pacientes..."))

        spPaciente.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                val pac = pacienteSeleccionado()
                etHistoria.setText(
                    when {
                        pac == null -> "Seleccione un paciente"
                        pac.id_historia != null -> "Historia clínica #${pac.id_historia}"
                        else -> "Sin historia clínica"
                    }
                )
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        lifecycleScope.launch {
            try {
                listaPacientes = api.pacientes()
                llenar(listOf("Seleccione un paciente") +
                        listaPacientes.map { "${it.nombre} — Documento: ${it.documento}" })
            } catch (e: Exception) {
                mostrar(e.mensaje())
            }
        }
    }

    private fun pacienteSeleccionado(): Paciente? =
        listaPacientes.getOrNull(spPaciente.selectedItemPosition - 1)

    private fun guardar() {
        tvMensaje.visibility = View.GONE
        val pac = pacienteSeleccionado() ?: return mostrar("Selecciona un paciente.")
        val historia = pac.id_historia
            ?: return mostrar("Este paciente no tiene historia clínica. Créala primero en Historia clínica.")
        val texto = etAntecedentes.text.toString().trim()
        if (texto.isEmpty()) return mostrar("Completa los antecedentes.")

        val body = JsonObject().apply {
            addProperty("id_historia", historia)
            addProperty("antecedentes", texto)
        }

        btnGuardar.isEnabled = false
        lifecycleScope.launch {
            try {
                api.crearAntecedente(body)
                mostrar("¡Antecedente registrado con éxito!", true)
                delay(1200)
                startActivity(
                    Intent(this@AntecedentesActivity, GenerarFormulaActivity::class.java)
                        .putExtra("id_consulta", intent.getIntExtra("id_consulta", -1))
                )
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

    private fun mostrar(msg: String, exito: Boolean = false) {
        tvMensaje.text = msg
        tvMensaje.setBackgroundColor(if (exito) 0xFFD1E7DD.toInt() else 0xFFF8D7DA.toInt())
        tvMensaje.setTextColor(if (exito) 0xFF0F5132.toInt() else 0xFF842029.toInt())
        tvMensaje.visibility = View.VISIBLE
    }
}