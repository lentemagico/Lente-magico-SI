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
import com.example.lentemagico.data.remote.consultasSinFormula
import com.example.lentemagico.data.remote.int
import com.example.lentemagico.data.remote.mensaje
import com.example.lentemagico.data.remote.pacientes
import com.example.lentemagico.data.remote.str
import com.google.gson.JsonObject
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GenerarFormulaActivity : AppCompatActivity() {

    private lateinit var api: ApiService
    private var consultas = emptyList<JsonObject>()
    private var porHistoria = emptyMap<Int, Paciente>()

    private val tiposLente = listOf("Seleccione...", "Monofocal", "Bifocal", "Progresivo", "Contacto")
    private val usos = listOf("Seleccione...", "Permanente", "Para lectura", "Para distancia", "Ocasional")

    private lateinit var spConsulta: Spinner
    private lateinit var spTipoLente: Spinner
    private lateinit var spUso: Spinner
    private lateinit var etPaciente: EditText
    private lateinit var etEsferaOD: EditText
    private lateinit var etEsferaOI: EditText
    private lateinit var etCilindroOD: EditText
    private lateinit var etCilindroOI: EditText
    private lateinit var etEjeOD: EditText
    private lateinit var etEjeOI: EditText
    private lateinit var etAdicion: EditText
    private lateinit var etObservaciones: EditText
    private lateinit var tvMensaje: TextView
    private lateinit var btnGenerar: Button
    private lateinit var btnCompartir: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_generar_formula)

        api = RetrofitClient.create(this)

        spConsulta = findViewById(R.id.spConsulta)
        spTipoLente = findViewById(R.id.spTipoLente)
        spUso = findViewById(R.id.spUso)
        etPaciente = findViewById(R.id.etPaciente)
        etEsferaOD = findViewById(R.id.etEsferaOD)
        etEsferaOI = findViewById(R.id.etEsferaOI)
        etCilindroOD = findViewById(R.id.etCilindroOD)
        etCilindroOI = findViewById(R.id.etCilindroOI)
        etEjeOD = findViewById(R.id.etEjeOD)
        etEjeOI = findViewById(R.id.etEjeOI)
        etAdicion = findViewById(R.id.etAdicion)
        etObservaciones = findViewById(R.id.etObservaciones)
        tvMensaje = findViewById(R.id.tvMensaje)
        btnGenerar = findViewById(R.id.btnGenerar)
        btnCompartir = findViewById(R.id.btnCompartir)

        findViewById<TextView>(R.id.btnVolver).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnCancelar).setOnClickListener { finish() }
        btnGenerar.setOnClickListener { generar() }
        btnCompartir.setOnClickListener { compartir() }
        btnCompartir.isEnabled = false

        llenar(spTipoLente, tiposLente)
        llenar(spUso, usos)
        llenar(spConsulta, listOf("Cargando consultas..."))

        // Al cambiar de consulta se muestra el paciente y se vuelve a habilitar "Generar".
        spConsulta.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                val c = consultaSeleccionada()
                etPaciente.setText(c?.let { nombre(it) } ?: "Seleccione una consulta")
                btnGenerar.isEnabled = true
                btnCompartir.isEnabled = false
                tvMensaje.visibility = View.GONE
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        lifecycleScope.launch {
            try {
                porHistoria = api.pacientes()
                    .filter { it.id_historia != null }
                    .associateBy { it.id_historia!! }
                consultas = api.consultasSinFormula()
                llenar(spConsulta, listOf("Seleccione una consulta") +
                        consultas.map { "${nombre(it)} — ${it.str("motivo")}" })

                val idConsulta = intent.getIntExtra("id_consulta", -1)
                val idx = consultas.indexOfFirst { it.int("id_consulta") == idConsulta }
                if (idx >= 0) spConsulta.setSelection(idx + 1)
            } catch (e: Exception) {
                mostrar(e.mensaje())
            }
        }
    }

    private fun consultaSeleccionada(): JsonObject? = consultas.getOrNull(spConsulta.selectedItemPosition - 1)

    private fun nombre(c: JsonObject): String {
        val h = c.int("id_historia")
        return porHistoria[h]?.nombre ?: "Historia #$h"
    }

    private fun v(et: EditText, def: String) = et.text.toString().trim().ifEmpty { def }

    private fun generar() {
        tvMensaje.visibility = View.GONE
        val idConsulta = consultaSeleccionada()?.int("id_consulta")
            ?: return mostrar("Selecciona una consulta.")
        if (spTipoLente.selectedItemPosition == 0 || spUso.selectedItemPosition == 0) {
            return mostrar("Completa el tipo de lente y el uso.")
        }

        val body = JsonObject().apply {
            addProperty("id_consulta", idConsulta)
            addProperty("esfera_ojo_derecho_e_izquierdo", "OD: ${v(etEsferaOD, "0.00")} | OI: ${v(etEsferaOI, "0.00")}")
            addProperty("cilindro_ojo_derecho_e_izquierdo", "OD: ${v(etCilindroOD, "0.00")} | OI: ${v(etCilindroOI, "0.00")}")
            addProperty("eje_ojo_derecho_e_izquierdo", "OD: ${v(etEjeOD, "0")}° | OI: ${v(etEjeOI, "0")}°")
            addProperty("adicion", v(etAdicion, "Sin adición"))
            addProperty("tipo_lente", spTipoLente.selectedItem.toString())
            addProperty("uso", spUso.selectedItem.toString())
            addProperty("observaciones", v(etObservaciones, "Sin observaciones"))
            addProperty("fecha_generacion", SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
        }

        btnGenerar.isEnabled = false
        lifecycleScope.launch {
            try {
                api.crearFormula(body)
                mostrar("¡Fórmula óptica generada con éxito!", true)
                btnCompartir.isEnabled = true
            } catch (e: Exception) {
                mostrar(e.mensaje())
                btnGenerar.isEnabled = true
            }
        }
    }

    private fun compartir() {
        val texto = """
            Fórmula óptica - Lente Mágico
            Paciente: ${etPaciente.text}
            Tipo de lente: ${spTipoLente.selectedItem}   Uso: ${spUso.selectedItem}
            Adición: ${v(etAdicion, "Sin adición")}

            Esfera OD: ${v(etEsferaOD, "0.00")}   OI: ${v(etEsferaOI, "0.00")}
            Cilindro OD: ${v(etCilindroOD, "0.00")}   OI: ${v(etCilindroOI, "0.00")}
            Eje OD: ${v(etEjeOD, "0")}°   OI: ${v(etEjeOI, "0")}°

            Observaciones: ${v(etObservaciones, "Sin observaciones")}
        """.trimIndent()
        val envio = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, texto)
        }
        startActivity(Intent.createChooser(envio, "Compartir fórmula"))
    }

    private fun llenar(sp: Spinner, items: List<String>) {
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
    }

    private fun mostrar(msg: String, exito: Boolean = false) {
        tvMensaje.text = msg
        tvMensaje.setBackgroundColor(if (exito) 0xFFD1E7DD.toInt() else 0xFFF8D7DA.toInt())
        tvMensaje.setTextColor(if (exito) 0xFF0F5132.toInt() else 0xFF842029.toInt())
        tvMensaje.visibility = View.VISIBLE
    }
}