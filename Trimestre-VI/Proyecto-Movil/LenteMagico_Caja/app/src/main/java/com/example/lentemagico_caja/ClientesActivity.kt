package com.example.lentemagico_caja

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.lentemagico_caja.data.remote.*
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ClientesActivity : AppCompatActivity() {

    private lateinit var apiService: ApiService
    private lateinit var etBuscar: EditText
    private lateinit var pbCargando: ProgressBar
    private lateinit var tvVacio: TextView
    private lateinit var contenedor: LinearLayout
    private var tiposDocumento: List<TipoDocumentoDto> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_clientes)

        apiService = RetrofitClient.create(this)

        etBuscar = findViewById(R.id.etBuscarCliente)
        pbCargando = findViewById(R.id.pbClientes)
        tvVacio = findViewById(R.id.tvSinClientes)
        contenedor = findViewById(R.id.contenedorClientes)

        findViewById<Button>(R.id.btnBuscarCliente).setOnClickListener {
            cargarClientes(etBuscar.text.toString().trim())
        }

        findViewById<Button>(R.id.btnIrRegistrarCliente).setOnClickListener {
            startActivity(Intent(this, RegistrarClienteActivity::class.java))
        }

        findViewById<Button>(R.id.btnIrAgendar).setOnClickListener {
            startActivity(Intent(this, AgendarConsultaActivity::class.java))
        }

        cargarTiposDocumento()
    }

    override fun onResume() {
        super.onResume()
        cargarClientes(etBuscar.text.toString().trim())
    }

    private fun cargarTiposDocumento() {
        lifecycleScope.launch {
            try {
                tiposDocumento = apiService.getTiposDocumento()
            } catch (_: Exception) { }
        }
    }

    private fun cargarClientes(termino: String) {
        pbCargando.visibility = View.VISIBLE
        tvVacio.visibility = View.GONE
        contenedor.removeAllViews()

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
                val mapaTipos = tiposDocumento.associateBy { it.id }

                val combinados = clientesRaw.map { c ->
                    val dp = mapaDatos[c.id_datos_personales]
                    val tipo = dp?.id_tipo_documento?.let { mapaTipos[it] }
                    ClienteDto(
                        id_cliente = c.id_cliente,
                        id_datos_personales = c.id_datos_personales,
                        id_tipo_documento = dp?.id_tipo_documento ?: 1,
                        sigla = tipo?.sigla ?: "Doc",
                        numero_documento = dp?.numero_documento,
                        primer_nombre = dp?.primer_nombre,
                        segundo_nombre = dp?.segundo_nombre,
                        primer_apellido = dp?.primer_apellido,
                        segundo_apellido = dp?.segundo_apellido,
                        fecha_nacimiento = dp?.fecha_nacimiento,
                        fecha_registro = c.fecha_registro,
                        genero = dp?.genero,
                        correo = dp?.correo,
                        telefono = dp?.telefono
                    )
                }.filter { cli ->
                    if (termino.isBlank()) true
                    else {
                        val q = termino.lowercase(Locale.getDefault())
                        (cli.numero_documento ?: "").lowercase(Locale.getDefault()).contains(q) ||
                                (cli.primer_nombre ?: "").lowercase(Locale.getDefault()).contains(q) ||
                                (cli.primer_apellido ?: "").lowercase(Locale.getDefault()).contains(q) ||
                                (cli.correo ?: "").lowercase(Locale.getDefault()).contains(q)
                    }
                }

                if (combinados.isEmpty()) {
                    tvVacio.visibility = View.VISIBLE
                } else {
                    combinados.forEach { cliente -> agregarTarjetaCliente(cliente) }
                }
            } catch (e: Exception) {
                Toast.makeText(this@ClientesActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                pbCargando.visibility = View.GONE
            }
        }
    }

    private fun agregarTarjetaCliente(c: ClienteDto) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(32, 24, 32, 24)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 20) }
        }

        val nombreCompleto = listOfNotNull(
            c.primer_nombre,
            c.segundo_nombre?.takeIf { it != "N/A" },
            c.primer_apellido,
            c.segundo_apellido?.takeIf { it != "N/A" }
        ).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Cliente #${c.id_cliente}" }

        val tvNombre = TextView(this).apply {
            text = nombreCompleto
            textSize = 17f
            setTextColor(Color.parseColor("#176B9A"))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        val tvDetalle = TextView(this).apply {
            text = "${c.sigla ?: "Doc"}: ${c.numero_documento ?: "-"}\nCorreo: ${c.correo ?: "-"}\nTel: ${c.telefono ?: "-"}"
            setTextColor(Color.DKGRAY)
            setPadding(0, 8, 0, 16)
        }

        val filaBotones = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val btnAgendar = Button(this).apply {
            text = "Agendar"
            setOnClickListener {
                val intent = Intent(this@ClientesActivity, AgendarConsultaActivity::class.java)
                intent.putExtra("id_cliente", c.id_cliente)
                startActivity(intent)
            }
        }

        val btnEditar = Button(this).apply {
            text = "Editar"
            setOnClickListener { mostrarDialogoEditar(c) }
        }

        val btnEliminar = Button(this).apply {
            text = "Eliminar"
            setTextColor(Color.RED)
            setOnClickListener { confirmarEliminar(c, nombreCompleto) }
        }

        filaBotones.addView(btnAgendar)
        filaBotones.addView(btnEditar)
        filaBotones.addView(btnEliminar)

        card.addView(tvNombre)
        card.addView(tvDetalle)
        card.addView(filaBotones)
        contenedor.addView(card)
    }

    private fun mostrarDialogoEditar(c: ClienteDto) {
        val scroll = ScrollView(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 24, 40, 24)
        }

        val etDoc = EditText(this).apply { hint = "Documento *"; setText(c.numero_documento ?: "") }
        val etPName = EditText(this).apply { hint = "Primer nombre *"; setText(c.primer_nombre ?: "") }
        val etSName = EditText(this).apply {
            hint = "Segundo nombre"
            setText(c.segundo_nombre?.takeIf { it != "N/A" } ?: "")
        }
        val etPLast = EditText(this).apply { hint = "Primer apellido *"; setText(c.primer_apellido ?: "") }
        val etSLast = EditText(this).apply {
            hint = "Segundo apellido"
            setText(c.segundo_apellido?.takeIf { it != "N/A" } ?: "")
        }
        val etFecha = EditText(this).apply {
            hint = "Fecha nacimiento (YYYY-MM-DD) *"
            setText(c.fecha_nacimiento?.take(10) ?: "")
        }
        val etCorreo = EditText(this).apply { hint = "Correo"; setText(c.correo ?: "") }
        val etTel = EditText(this).apply { hint = "Teléfono"; setText(c.telefono ?: "") }

        listOf(etDoc, etPName, etSName, etPLast, etSLast, etFecha, etCorreo, etTel).forEach {
            layout.addView(it)
        }
        scroll.addView(layout)

        AlertDialog.Builder(this)
            .setTitle("Editar Cliente")
            .setView(scroll)
            .setPositiveButton("Actualizar") { _, _ ->
                lifecycleScope.launch {
                    try {
                        val reqDp = DatosPersonalesRequest(
                            id_tipo_documento = c.id_tipo_documento,
                            numero_documento = etDoc.text.toString().trim(),
                            primer_nombre = etPName.text.toString().trim(),
                            segundo_nombre = etSName.text.toString().trim().ifBlank { "N/A" },
                            primer_apellido = etPLast.text.toString().trim(),
                            segundo_apellido = etSLast.text.toString().trim().ifBlank { "N/A" },
                            fecha_nacimiento = etFecha.text.toString().trim().ifBlank { "2000-01-01" },
                            genero = c.genero?.ifBlank { "No especificado" } ?: "No especificado",
                            correo = etCorreo.text.toString().trim().ifBlank { "sin_correo@lentemagico.com" },
                            telefono = etTel.text.toString().trim().ifBlank { "0000000000" }
                        )

                        if (c.id_datos_personales > 0) {
                            apiService.actualizarDatosPersonales(c.id_datos_personales, reqDp)
                        }

                        val fechaReg = c.fecha_registro?.take(10)
                            ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        val res = apiService.actualizarClienteLaravel(
                            c.id_cliente,
                            ClienteLaravelRequest(
                                fecha_registro = fechaReg,
                                id_datos_personales = c.id_datos_personales
                            )
                        )
                        Toast.makeText(this@ClientesActivity, res.message ?: "Actualizado", Toast.LENGTH_SHORT).show()
                        cargarClientes(etBuscar.text.toString().trim())
                    } catch (e: Exception) {
                        Toast.makeText(this@ClientesActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun confirmarEliminar(c: ClienteDto, nombre: String) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar Cliente")
            .setMessage("¿Está seguro de eliminar al cliente $nombre?")
            .setPositiveButton("Eliminar") { _, _ ->
                lifecycleScope.launch {
                    try {
                        val res = apiService.eliminarCliente(c.id_cliente)
                        if (res.isSuccessful) {
                            Toast.makeText(this@ClientesActivity, "Cliente eliminado", Toast.LENGTH_SHORT).show()
                            cargarClientes(etBuscar.text.toString().trim())
                        } else {
                            Toast.makeText(this@ClientesActivity, "No se pudo eliminar (${res.code()})", Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this@ClientesActivity, "No se pudo eliminar: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}