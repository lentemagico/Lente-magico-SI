package com.example.lentemagico_caja

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.graphics.Color
import android.os.Bundle
import android.text.InputFilter
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.lentemagico_caja.data.remote.*
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.util.Calendar
import java.util.Locale

class AgendarConsultaActivity : AppCompatActivity() {

    private lateinit var apiService: ApiService
    private lateinit var etBuscar: EditText
    private lateinit var pbCargando: ProgressBar
    private lateinit var tvVacio: TextView
    private lateinit var contenedor: LinearLayout
    private var listaClientes: List<ClienteDto> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_agendar_consulta)

        apiService = RetrofitClient.create(this)

        etBuscar = findViewById(R.id.etBuscarConsulta)
        pbCargando = findViewById(R.id.pbConsultas)
        tvVacio = findViewById(R.id.tvSinConsultas)
        contenedor = findViewById(R.id.contenedorConsultas)

        findViewById<Button>(R.id.btnBuscarConsulta).setOnClickListener {
            cargarConsultas(etBuscar.text.toString().trim())
        }

        findViewById<Button>(R.id.btnNuevaConsulta).setOnClickListener {
            mostrarDialogoConsulta(null, null)
        }

        val idClientePreseleccionado = intent.getIntExtra("id_cliente", -1)

        lifecycleScope.launch {
            try {
                val clientesRaw = try {
                    apiService.getClientesLaravel()
                } catch (e: HttpException) {
                    if (e.code() == 404) emptyList() else throw e
                }
                val datosRaw = try {
                    apiService.getDatosPersonales()
                } catch (e: HttpException) {
                    if (e.code() == 404) emptyList() else throw e
                }
                val mapaDatos = datosRaw.associateBy { it.id }

                listaClientes = clientesRaw.map { c ->
                    val dp = mapaDatos[c.id_datos_personales]
                    ClienteDto(
                        id_cliente = c.id_cliente,
                        id_datos_personales = c.id_datos_personales,
                        numero_documento = dp?.numero_documento,
                        primer_nombre = dp?.primer_nombre,
                        segundo_nombre = dp?.segundo_nombre,
                        primer_apellido = dp?.primer_apellido,
                        segundo_apellido = dp?.segundo_apellido
                    )
                }

                if (idClientePreseleccionado != -1) {
                    mostrarDialogoConsulta(null, idClientePreseleccionado)
                }
            } catch (_: Exception) { }
            cargarConsultas("")
        }
    }

    private fun cargarConsultas(termino: String) {
        pbCargando.visibility = View.VISIBLE
        tvVacio.visibility = View.GONE
        contenedor.removeAllViews()

        lifecycleScope.launch {
            try {
                val listaRaw = try {
                    apiService.getConsultas()
                } catch (e: HttpException) {
                    if (e.code() == 404) emptyList() else throw e
                }

                val mapaClientes = listaClientes.associateBy { it.id_cliente }

                val lista = listaRaw.map { c ->
                    val cli = c.id_cliente?.let { mapaClientes[it] }
                    c.copy(
                        primer_nombre = c.primer_nombre ?: cli?.primer_nombre,
                        segundo_nombre = c.segundo_nombre ?: cli?.segundo_nombre,
                        primer_apellido = c.primer_apellido ?: cli?.primer_apellido,
                        segundo_apellido = c.segundo_apellido ?: cli?.segundo_apellido,
                        numero_documento = c.numero_documento ?: cli?.numero_documento
                    )
                }.filter { c ->
                    if (termino.isBlank()) true
                    else {
                        val q = termino.lowercase(Locale.getDefault())
                        (c.motivo ?: "").lowercase(Locale.getDefault()).contains(q) ||
                                (c.primer_nombre ?: "").lowercase(Locale.getDefault()).contains(q) ||
                                (c.primer_apellido ?: "").lowercase(Locale.getDefault()).contains(q) ||
                                (c.numero_documento ?: "").lowercase(Locale.getDefault()).contains(q) ||
                                (c.estado ?: "").lowercase(Locale.getDefault()).contains(q)
                    }
                }

                if (lista.isEmpty()) {
                    tvVacio.visibility = View.VISIBLE
                } else {
                    lista.forEach { consulta -> agregarTarjetaConsulta(consulta) }
                }
            } catch (e: HttpException) {
                val detalle = e.response()?.errorBody()?.string() ?: e.message()
                Toast.makeText(this@AgendarConsultaActivity, "Error (${e.code()}): $detalle", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this@AgendarConsultaActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                pbCargando.visibility = View.GONE
            }
        }
    }

    private fun agregarTarjetaConsulta(c: ConsultaDto) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(32, 24, 32, 24)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 20) }
        }

        val nombrePaciente = listOfNotNull(
            c.primer_nombre,
            c.segundo_nombre?.takeIf { it != "N/A" },
            c.primer_apellido,
            c.segundo_apellido?.takeIf { it != "N/A" }
        ).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Cliente ID: ${c.id_cliente}" }

        val estado = c.estado ?: "Pendiente"
        val colorEstado = when (estado) {
            "Completada" -> Color.parseColor("#198754")
            "Cancelada" -> Color.parseColor("#DC3545")
            else -> Color.parseColor("#E67E22")
        }

        val tvPaciente = TextView(this).apply {
            text = "$nombrePaciente (${c.numero_documento ?: "-"})"
            textSize = 16f
            setTextColor(Color.parseColor("#176B9A"))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        val tvInfo = TextView(this).apply {
            text = "Motivo: ${c.motivo ?: "-"}\nFecha/Hora: ${c.fecha_hora?.replace("T", " ")?.take(16) ?: "-"}"
            setTextColor(Color.DKGRAY)
            setPadding(0, 6, 0, 6)
        }

        val tvEstado = TextView(this).apply {
            text = "Estado: $estado"
            setTextColor(colorEstado)
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 12)
        }

        val filaBotones = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

        val btnEditar = Button(this).apply {
            text = "Editar"
            setOnClickListener { mostrarDialogoConsulta(c, null) }
        }

        val btnEliminar = Button(this).apply {
            text = "Eliminar"
            setTextColor(Color.RED)
            setOnClickListener { confirmarEliminarConsulta(c.id_agenda) }
        }

        filaBotones.addView(btnEditar)
        filaBotones.addView(btnEliminar)

        card.addView(tvPaciente)
        card.addView(tvInfo)
        card.addView(tvEstado)
        card.addView(filaBotones)
        contenedor.addView(card)
    }

    private fun mostrarDialogoConsulta(consultaEditar: ConsultaDto?, idClienteInicial: Int?) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 24, 40, 24)
        }

        val lblCliente = TextView(this).apply { text = "Cliente *" }
        val spCliente = Spinner(this)
        val nombresClientes = listaClientes.map {
            "${it.primer_nombre ?: ""} ${it.primer_apellido ?: ""} — Doc: ${it.numero_documento ?: "-"}"
        }
        spCliente.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, nombresClientes)

        val targetId = consultaEditar?.id_cliente ?: idClienteInicial
        if (targetId != null) {
            val idx = listaClientes.indexOfFirst { it.id_cliente == targetId }
            if (idx >= 0) spCliente.setSelection(idx)
        }
        if (consultaEditar != null) {
            spCliente.isEnabled = false
        }

        val lblFecha = TextView(this).apply { text = "Fecha y Hora *"; setPadding(0, 16, 0, 0) }
        val etFechaHora = EditText(this).apply {
            hint = "Toca para elegir fecha y hora"
            isFocusable = false
            isClickable = true
            setText(consultaEditar?.fecha_hora?.replace("T", " ")?.take(16) ?: "")
        }

        etFechaHora.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(this, { _, y, m, d ->
                TimePickerDialog(this, { _, hour, minute ->
                    val dt = String.format(Locale.US, "%04d-%02d-%02d %02d:%02d:00", y, m + 1, d, hour, minute)
                    etFechaHora.setText(dt)
                }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        val lblEstado = TextView(this).apply { text = "Estado *"; setPadding(0, 16, 0, 0) }
        val spEstado = Spinner(this)
        val estados = listOf("Pendiente", "Completada", "Cancelada")
        spEstado.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, estados)
        if (consultaEditar?.estado != null) {
            val idxEst = estados.indexOf(consultaEditar.estado)
            if (idxEst >= 0) spEstado.setSelection(idxEst)
        }

        val lblMotivo = TextView(this).apply { text = "Motivo (máx. 40 caracteres) *"; setPadding(0, 16, 0, 0) }
        val etMotivo = EditText(this).apply {
            hint = "Ej: Valoración visual"
            filters = arrayOf(InputFilter.LengthFilter(40))
            setText(consultaEditar?.motivo ?: "")
        }

        layout.addView(lblCliente)
        layout.addView(spCliente)
        layout.addView(lblFecha)
        layout.addView(etFechaHora)
        layout.addView(lblEstado)
        layout.addView(spEstado)
        layout.addView(lblMotivo)
        layout.addView(etMotivo)

        AlertDialog.Builder(this)
            .setTitle(if (consultaEditar == null) "Nueva Consulta" else "Editar Consulta")
            .setView(layout)
            .setPositiveButton(if (consultaEditar == null) "Guardar" else "Actualizar") { _, _ ->
                val posCliente = spCliente.selectedItemPosition
                val idCliente = if (consultaEditar != null) {
                    consultaEditar.id_cliente ?: 0
                } else if (listaClientes.isNotEmpty() && posCliente >= 0) {
                    listaClientes[posCliente].id_cliente
                } else 0

                var fechaHora = etFechaHora.text.toString().trim().replace("T", " ")
                if (fechaHora.length == 16) fechaHora += ":00"

                val motivo = etMotivo.text.toString().trim()
                val estado = estados[spEstado.selectedItemPosition]

                if (idCliente == 0 || fechaHora.isBlank() || motivo.isBlank()) {
                    Toast.makeText(this, "Todos los campos son requeridos", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                lifecycleScope.launch {
                    try {
                        val req = ConsultaRequest(
                            id_cliente = idCliente,
                            motivo = motivo,
                            fecha_hora = fechaHora,
                            estado = estado
                        )
                        val res = if (consultaEditar == null) {
                            apiService.crearConsulta(req)
                        } else {
                            apiService.actualizarConsulta(consultaEditar.id_agenda, req)
                        }
                        Toast.makeText(this@AgendarConsultaActivity, res.message ?: "Consulta guardada", Toast.LENGTH_SHORT).show()
                        cargarConsultas(etBuscar.text.toString().trim())
                    } catch (e: HttpException) {
                        val detalle = e.response()?.errorBody()?.string() ?: e.message()
                        Toast.makeText(this@AgendarConsultaActivity, "Error (${e.code()}): $detalle", Toast.LENGTH_LONG).show()
                    } catch (e: Exception) {
                        Toast.makeText(this@AgendarConsultaActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun confirmarEliminarConsulta(idAgenda: Int) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar Consulta")
            .setMessage("¿Está seguro de eliminar esta consulta?")
            .setPositiveButton("Eliminar") { _, _ ->
                lifecycleScope.launch {
                    try {
                        val res = apiService.eliminarConsulta(idAgenda)
                        if (res.isSuccessful) {
                            Toast.makeText(this@AgendarConsultaActivity, "Consulta eliminada", Toast.LENGTH_SHORT).show()
                            cargarConsultas(etBuscar.text.toString().trim())
                        } else {
                            Toast.makeText(this@AgendarConsultaActivity, "Error al eliminar (${res.code()})", Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this@AgendarConsultaActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}