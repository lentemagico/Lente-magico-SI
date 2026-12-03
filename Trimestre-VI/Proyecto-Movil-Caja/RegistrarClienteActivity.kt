package com.example.lentemagico_caja

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.lentemagico_caja.data.remote.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import retrofit2.HttpException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class RegistrarClienteActivity : AppCompatActivity() {

    private lateinit var apiService: ApiService
    private var listaTiposDoc: List<TipoDocumentoDto> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registrar_cliente)

        apiService = RetrofitClient.create(this)

        val spTipoDoc = findViewById<Spinner>(R.id.spTipoDocumento)
        val etDocumento = findViewById<EditText>(R.id.etNumeroDocumento)
        val etPrimerNombre = findViewById<EditText>(R.id.etPrimerNombre)
        val etSegundoNombre = findViewById<EditText>(R.id.etSegundoNombre)
        val etPrimerApellido = findViewById<EditText>(R.id.etPrimerApellido)
        val etSegundoApellido = findViewById<EditText>(R.id.etSegundoApellido)
        val etFechaNac = findViewById<EditText>(R.id.etFechaNacimiento)
        val spGenero = findViewById<Spinner>(R.id.spGenero)
        val etCorreo = findViewById<EditText>(R.id.etCorreoCliente)
        val etTelefono = findViewById<EditText>(R.id.etTelefonoCliente)
        val btnGuardar = findViewById<Button>(R.id.btnGuardarCliente)
        val pbCargando = findViewById<ProgressBar>(R.id.pbRegistrarCliente)

        val generos = listOf("Seleccionar...", "Femenino", "Masculino", "Otro")
        spGenero.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, generos)

        etFechaNac.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    val fechaFormateada = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                    etFechaNac.setText(fechaFormateada)
                },
                cal.get(Calendar.YEAR) - 25,
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        lifecycleScope.launch {
            try {
                listaTiposDoc = apiService.getTiposDocumento()
                val nombresTipos = listaTiposDoc.map { "${it.sigla} — ${it.nombre_documento}" }
                spTipoDoc.adapter = ArrayAdapter(
                    this@RegistrarClienteActivity,
                    android.R.layout.simple_spinner_dropdown_item,
                    nombresTipos
                )
            } catch (e: Exception) {
                Toast.makeText(this@RegistrarClienteActivity, "Error cargando tipos de documento: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }

        btnGuardar.setOnClickListener {
            val posTipo = spTipoDoc.selectedItemPosition
            val idTipoDoc = if (listaTiposDoc.isNotEmpty() && posTipo >= 0) listaTiposDoc[posTipo].id else 0

            val doc = etDocumento.text.toString().trim()
            val pNombre = etPrimerNombre.text.toString().trim()
            val sNombre = etSegundoNombre.text.toString().trim().ifBlank { "N/A" }
            val pApellido = etPrimerApellido.text.toString().trim()
            val sApellido = etSegundoApellido.text.toString().trim().ifBlank { "N/A" }
            val fechaNac = etFechaNac.text.toString().trim()
            val generoSel = if (spGenero.selectedItemPosition > 0) generos[spGenero.selectedItemPosition] else "No especificado"
            val correo = etCorreo.text.toString().trim().ifBlank { "sin_correo@lentemagico.com" }
            val telefono = etTelefono.text.toString().trim().ifBlank { "0000000000" }

            if (idTipoDoc == 0 || doc.isBlank() || pNombre.isBlank() || pApellido.isBlank() || fechaNac.isBlank()) {
                Toast.makeText(this, "Completa todos los campos obligatorios (*)", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnGuardar.isEnabled = false
            pbCargando.visibility = View.VISIBLE

            lifecycleScope.launch {
                try {
                    // 1. Verificar si ya existe en datos_personales por número de documento
                    val existentes = try {
                        apiService.getDatosPersonales()
                    } catch (e: HttpException) {
                        if (e.code() == 404) emptyList() else throw e
                    }

                    val yaExisteDp = existentes.find { it.numero_documento == doc }
                    val idDatosPersonales = if (yaExisteDp != null) {
                        yaExisteDp.id
                    } else {
                        val resDp = apiService.crearDatosPersonales(
                            DatosPersonalesRequest(
                                id_tipo_documento = idTipoDoc,
                                numero_documento = doc,
                                primer_nombre = pNombre,
                                segundo_nombre = sNombre,
                                primer_apellido = pApellido,
                                segundo_apellido = sApellido,
                                fecha_nacimiento = fechaNac,
                                genero = generoSel,
                                correo = correo,
                                telefono = telefono
                            )
                        )
                        resDp.datos_personales?.id ?: 0
                    }

                    if (idDatosPersonales <= 0) {
                        Toast.makeText(this@RegistrarClienteActivity, "No se obtuvo ID de datos personales", Toast.LENGTH_LONG).show()
                        return@launch
                    }

                    // 2. Verificar que no esté ya en la tabla cliente
                    val clientesExistentes = try {
                        apiService.getClientesLaravel()
                    } catch (e: HttpException) {
                        if (e.code() == 404) emptyList() else throw e
                    }

                    if (clientesExistentes.any { it.id_datos_personales == idDatosPersonales }) {
                        Toast.makeText(this@RegistrarClienteActivity, "El cliente ya se encuentra registrado en el sistema", Toast.LENGTH_LONG).show()
                        return@launch
                    }

                    // 3. Registrar en /api/cliente
                    val hoy = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    val resCliente = apiService.crearClienteLaravel(
                        ClienteLaravelRequest(
                            fecha_registro = hoy,
                            id_datos_personales = idDatosPersonales
                        )
                    )

                    Toast.makeText(
                        this@RegistrarClienteActivity,
                        resCliente.message ?: "Cliente registrado exitosamente",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                } catch (e: HttpException) {
                    val raw = e.response()?.errorBody()?.string()
                    val msgBackend = try {
                        val json = JSONObject(raw ?: "{}")
                        json.optString("message").ifBlank { json.optString("error", raw ?: e.message()) }
                    } catch (_: Exception) {
                        raw ?: e.message()
                    }
                    Toast.makeText(this@RegistrarClienteActivity, msgBackend, Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    Toast.makeText(this@RegistrarClienteActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                } finally {
                    btnGuardar.isEnabled = true
                    pbCargando.visibility = View.GONE
                }
            }
        }
    }
}