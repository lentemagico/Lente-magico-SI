package com.example.lentemagico.optometra

import android.content.Intent
import android.os.Bundle
import android.text.InputFilter
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.lentemagico.R
import com.example.lentemagico.data.remote.ApiService
import com.example.lentemagico.data.remote.Paciente
import com.example.lentemagico.data.remote.RetrofitClient
import com.example.lentemagico.data.remote.int
import com.example.lentemagico.data.remote.listaDe
import com.example.lentemagico.data.remote.mensaje
import com.example.lentemagico.data.remote.pacientes
import com.example.lentemagico.data.remote.str
import com.google.gson.JsonObject
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AgregarConsultaActivity : AppCompatActivity() {

    private lateinit var api: ApiService

    private var listaPacientes = emptyList<Paciente>()
    private var listaAgendas = emptyList<JsonObject>()
    private var idUsuario: Int? = null

    private lateinit var spAgenda: Spinner
    private lateinit var spPaciente: Spinner
    private lateinit var spDiagnostico: Spinner
    private lateinit var etOptometra: EditText
    private lateinit var etHistoria: EditText
    private lateinit var etFechaHora: EditText
    private lateinit var etMotivo: EditText
    private lateinit var etResultado: EditText
    private lateinit var etRecomendaciones: EditText
    private lateinit var etEvolucion: EditText
    private lateinit var tvMensaje: TextView
    private lateinit var btnGuardar: Button

    private val diagnosticos = listOf(
        "Seleccione...", "Astigmatismo y Miopía", "Astigmatismo",
        "Miopía", "Hipermetropía", "Presbicia"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registro_consulta)

        api = RetrofitClient.create(this)

        spAgenda = findViewById(R.id.spAgenda)
        spPaciente = findViewById(R.id.spPaciente)
        spDiagnostico = findViewById(R.id.spDiagnostico)
        etOptometra = findViewById(R.id.etOptometra)
        etHistoria = findViewById(R.id.etHistoria)
        etFechaHora = findViewById(R.id.etFechaHora)
        etMotivo = findViewById(R.id.etMotivo)
        etResultado = findViewById(R.id.etResultado)
        etRecomendaciones = findViewById(R.id.etRecomendaciones)
        etEvolucion = findViewById(R.id.etEvolucion)
        tvMensaje = findViewById(R.id.tvMensaje)
        btnGuardar = findViewById(R.id.btnGuardar)

        findViewById<TextView>(R.id.btnVolver).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnCancelar).setOnClickListener { finish() }
        btnGuardar.setOnClickListener { guardar() }

        etFechaHora.setText(ahora())
        etHistoria.setText("Seleccione un paciente")
        etOptometra.setText("Cargando...")

        // Motivo: letras, números y espacios, máx. 40.
        val soloPermitidos = InputFilter { source, _, _, _, _, _ ->
            val limpio = source.toString().replace(Regex("[^A-Za-zÁÉÍÓÚáéíóúñÑüÜ0-9\\s]"), "")
            if (limpio == source.toString()) null else limpio
        }
        etMotivo.filters = arrayOf(soloPermitidos, InputFilter.LengthFilter(40))

        // En la BD consulta.resultado_examen es varchar(100).
        etResultado.filters = arrayOf(InputFilter.LengthFilter(100))

        llenar(spDiagnostico, diagnosticos)
        llenar(spPaciente, listOf("Cargando pacientes..."))
        llenar(spAgenda, listOf("Cargando agenda..."))

        // Al elegir una cita se completan paciente y motivo.
        spAgenda.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                val cita = agendaSeleccionada() ?: return
                val idx = listaPacientes.indexOfFirst { it.id_cliente == cita.int("id_cliente") }
                if (idx >= 0) spPaciente.setSelection(idx + 1)
                etMotivo.setText((cita.str("motivo") ?: "").take(40))
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        // Al cambiar de paciente se actualiza la historia; si no coincide con la cita, se desvincula la cita.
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
                val cita = agendaSeleccionada()
                if (cita != null && pac != null && cita.int("id_cliente") != pac.id_cliente) {
                    spAgenda.setSelection(0)
                }
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        cargar()
    }

    private fun llenar(sp: Spinner, items: List<String>) {
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
    }

    private fun ahora(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

    private fun pacienteSeleccionado(): Paciente? =
        listaPacientes.getOrNull(spPaciente.selectedItemPosition - 1)

    private fun agendaSeleccionada(): JsonObject? =
        listaAgendas.getOrNull(spAgenda.selectedItemPosition - 1)

    // ---------- Cargar usuario (/me), pacientes y citas pendientes ----------
    private fun cargar() {
        lifecycleScope.launch {
            val user = try { api.me().data?.user } catch (e: Exception) { null }
            idUsuario = user?.id?.toIntOrNull()
            etOptometra.setText(
                if (idUsuario != null) "${user?.correo ?: "Optómetra"} (ID: $idUsuario)"
                else "No hay una sesión activa"
            )
            try {
                listaPacientes = api.pacientes()
                listaAgendas = listaDe { api.getAgendas() }.filter { it.str("estado") == "Pendiente" }

                llenar(
                    spPaciente,
                    listOf("Seleccione un paciente") +
                            listaPacientes.map { "${it.nombre} — Documento: ${it.documento}" }
                )
                llenar(
                    spAgenda,
                    listOf("Seleccione una cita pendiente") +
                            listaAgendas.map { a ->
                                val nombre = listaPacientes.firstOrNull { it.id_cliente == a.int("id_cliente") }?.nombre
                                    ?: "Cliente #${a.int("id_cliente")}"
                                "${a.str("fecha_hora")?.take(16) ?: "Sin fecha"} — $nombre — ${a.str("motivo")}"
                            }
                )
            } catch (e: Exception) {
                mostrarError(e.mensaje())
            }
        }
    }

    // ---------- Guardar: POST /api/consulta ----------
    private fun guardar() {
        tvMensaje.visibility = View.GONE

        val pac = pacienteSeleccionado() ?: return mostrarError("Selecciona un paciente.")
        val idAgenda = agendaSeleccionada()?.int("id_agenda")
            ?: return mostrarError("Selecciona una cita agendada (es obligatoria).")
        val usuario = idUsuario ?: return mostrarError("No se encontró el usuario de la sesión.")
        val historia = pac.id_historia
            ?: return mostrarError("Este paciente no tiene historia clínica. Créala primero en Historia clínica.")
        val motivo = etMotivo.text.toString().trim()
        if (motivo.isEmpty()) return mostrarError("Completa el motivo de la consulta.")

        fun texto(et: EditText, porDefecto: String) = et.text.toString().trim().ifEmpty { porDefecto }

        val diagnostico =
            if (spDiagnostico.selectedItemPosition == 0) "Sin diagnóstico registrado"
            else diagnosticos[spDiagnostico.selectedItemPosition]

        val body = JsonObject().apply {
            addProperty("id_usuario", usuario)
            addProperty("id_historia", historia)
            addProperty("id_agenda", idAgenda)
            addProperty("fecha_hora", ahora())
            addProperty("motivo", motivo)
            addProperty("resultado_examen", texto(etResultado, "Sin resultado registrado"))
            addProperty("diagnostico", diagnostico)
            addProperty("recomendaciones", texto(etRecomendaciones, "Sin recomendaciones"))
            addProperty("evolucion", texto(etEvolucion, "Sin evolución registrada"))
        }

        btnGuardar.isEnabled = false
        btnGuardar.text = "Guardando..."

        lifecycleScope.launch {
            try {
                val resp = api.crearConsulta(body)
                val idConsulta = if (resp.isJsonObject) resp.asJsonObject.int("id_consulta") ?: resp.asJsonObject.int("id") else null
                Toast.makeText(this@AgregarConsultaActivity, "¡Consulta registrada con éxito!", Toast.LENGTH_LONG).show()
                startActivity(
                    Intent(this@AgregarConsultaActivity, AntecedentesActivity::class.java)
                        .putExtra("id_consulta", idConsulta ?: -1)
                )
                finish()
            } catch (e: Exception) {
                mostrarError(e.mensaje())
                btnGuardar.isEnabled = true
                btnGuardar.text = "Guardar consulta"
            }
        }
    }

    private fun mostrarError(msg: String) {
        tvMensaje.text = msg
        tvMensaje.visibility = View.VISIBLE
    }
}