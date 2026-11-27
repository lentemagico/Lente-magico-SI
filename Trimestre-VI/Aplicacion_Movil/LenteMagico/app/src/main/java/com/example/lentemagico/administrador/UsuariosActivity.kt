package com.example.lentemagico.administrador

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.lentemagico.R
import com.example.lentemagico.data.remote.ApiService
import com.example.lentemagico.data.remote.RetrofitClient
import com.example.lentemagico.idDe
import com.example.lentemagico.lista
import com.example.lentemagico.mensajeError
import com.example.lentemagico.texto
import com.google.gson.JsonObject
import kotlinx.coroutines.launch

class UsuariosActivity : AppCompatActivity() {

    // Una fila = una tabla Usuario unida con Datos_personales y Autorizacion
    private data class Fila(
        val usuario: JsonObject,          // fila de la tabla Usuario
        val datos_personales: JsonObject?, // fila de la tabla Datos_personales
        val id_autorizacion: String?,
        val tipo_documento: String,       // sigla (Tipo_documento.sigla)
        val numero_documento: String,
        val nombre_completo: String,
        val correo: String,
        val rol: String,                  // Autorizacion.nombre
        val activar_usuario: Boolean
    )

    private lateinit var api: ApiService
    private lateinit var contenedor: LinearLayout
    private lateinit var etBuscar: EditText
    private lateinit var spFiltroRol: Spinner
    private lateinit var tvContador: TextView

    private var filas = listOf<Fila>()
    // Cada par es: id a texto que se muestra
    private var tipo_documento_lista = listOf<Pair<String, String>>()
    private var autorizacion_lista = listOf<Pair<String, String>>()
    private val TODOS = "Todos los roles"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_usuarios)

        api = RetrofitClient.create(applicationContext)
        contenedor = findViewById(R.id.contenedor)
        etBuscar = findViewById(R.id.etBuscar)
        spFiltroRol = findViewById(R.id.spFiltroRol)
        tvContador = findViewById(R.id.tvContador)

        findViewById<TextView>(R.id.btnVolver).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnNuevo).setOnClickListener { mostrarFormulario(null) }

        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { pintar() }
            override fun afterTextChanged(s: Editable?) {}
        })

        spFiltroRol.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { pintar() }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        cargar()
    }

    // ---------------------------------------------------------------- LISTAR
    private fun cargar() {
        tvContador.text = "Cargando usuarios..."
        lifecycleScope.launch {
            try {
                val usuarios = lista { api.getUsuarios() }
                val datos_personales = lista { api.getDatosPersonales() }.associateBy { it.texto("id") }
                val tipo_documento_raw = lista { api.getTiposDocumento() }
                val autorizacion_raw = lista { api.getAutorizaciones() }
                val autorizacion_usuario = lista { api.getAutorizacionUsuario() }
                    .associate { it.texto("id_sistema_usuario") to it.texto("id_autorizacion") }

                tipo_documento_lista = tipo_documento_raw.map {
                    (it.texto("id") ?: "") to
                            "${it.texto("sigla") ?: ""} - ${it.texto("nombre_documento") ?: ""}"
                }
                autorizacion_lista = autorizacion_raw.map {
                    (it.texto("id") ?: "") to (it.texto("nombre") ?: "")
                }
                val sigla_por_id = tipo_documento_raw.associate { it.texto("id") to (it.texto("sigla") ?: "") }
                val nombre_por_id = autorizacion_raw.associate { it.texto("id") to (it.texto("nombre") ?: "") }

                filas = usuarios
                    .sortedByDescending { it.texto("id")?.toIntOrNull() ?: 0 }
                    .map { usuario ->
                        val dp = datos_personales[usuario.texto("id_datos_personales")]
                        val nombre_completo = listOfNotNull(
                            dp?.texto("primer_nombre"), dp?.texto("segundo_nombre"),
                            dp?.texto("primer_apellido"), dp?.texto("segundo_apellido")
                        ).joinToString(" ")
                        val id_autorizacion = autorizacion_usuario[usuario.texto("id")]
                        Fila(
                            usuario = usuario,
                            datos_personales = dp,
                            id_autorizacion = id_autorizacion,
                            tipo_documento = sigla_por_id[dp?.texto("id_tipo_documento")] ?: "",
                            numero_documento = dp?.texto("numero_documento") ?: "",
                            nombre_completo = nombre_completo.ifBlank { "-" },
                            correo = dp?.texto("correo") ?: "-",
                            rol = nombre_por_id[id_autorizacion] ?: "Sin rol asignado",
                            activar_usuario = usuario.texto("activar_usuario")
                                .let { it == "1" || it == "true" }
                        )
                    }

                val seleccion = spFiltroRol.selectedItemPosition
                val nombres_roles = listOf(TODOS) + nombre_por_id.values.filter { it.isNotBlank() }
                spFiltroRol.adapter = ArrayAdapter(
                    this@UsuariosActivity, android.R.layout.simple_spinner_dropdown_item, nombres_roles
                )
                if (seleccion in nombres_roles.indices) spFiltroRol.setSelection(seleccion)
                pintar()
            } catch (e: Exception) {
                tvContador.text = "No se pudieron cargar los datos"
                Toast.makeText(this@UsuariosActivity, mensajeError(e), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun pintar() {
        val texto = etBuscar.text.toString().trim().lowercase()
        val rol_seleccionado = spFiltroRol.selectedItem as? String ?: TODOS

        val filtradas = filas.filter {
            (it.nombre_completo.lowercase().contains(texto) ||
                    "${it.tipo_documento} ${it.numero_documento}".lowercase().contains(texto) ||
                    it.correo.lowercase().contains(texto)) &&
                    (rol_seleccionado == TODOS || it.rol == rol_seleccionado)
        }

        contenedor.removeAllViews()
        for (f in filtradas) {
            val vista = layoutInflater.inflate(R.layout.item_usuario, contenedor, false)
            vista.findViewById<TextView>(R.id.tvDocumento).text =
                "${f.tipo_documento} ${f.numero_documento}".trim()
            vista.findViewById<TextView>(R.id.tvNombre).text = f.nombre_completo
            vista.findViewById<TextView>(R.id.tvCorreo).text = f.correo
            vista.findViewById<TextView>(R.id.tvRol).text = f.rol
            val tvEstado = vista.findViewById<TextView>(R.id.tvEstado)
            tvEstado.text = if (f.activar_usuario) "Activo" else "Inactivo"
            tvEstado.background = GradientDrawable().apply {
                cornerRadius = 40f
                setColor(Color.parseColor(if (f.activar_usuario) "#198754" else "#DC3545"))
            }
            vista.findViewById<TextView>(R.id.btnEditar).setOnClickListener { mostrarFormulario(f) }
            vista.findViewById<TextView>(R.id.btnEliminar).setOnClickListener { confirmarEliminar(f) }
            contenedor.addView(vista)
        }
        tvContador.text = "${filtradas.size} usuario(s) encontrados"
    }

    // -------------------------------------------------------------- ELIMINAR
    private fun confirmarEliminar(f: Fila) {
        AlertDialog.Builder(this)
            .setMessage("¿Seguro que quieres eliminar a ${f.nombre_completo}?")
            .setPositiveButton("Eliminar") { _, _ ->
                lifecycleScope.launch {
                    try {
                        api.eliminarUsuario(f.usuario.texto("id") ?: "")
                        // Si la persona también es cliente, la BD lo rechaza y se deja
                        f.usuario.texto("id_datos_personales")?.let {
                            try { api.eliminarDatosPersonales(it) } catch (_: Exception) {}
                        }
                        Toast.makeText(this@UsuariosActivity, "Usuario eliminado correctamente", Toast.LENGTH_SHORT).show()
                        cargar()
                    } catch (e: Exception) {
                        Toast.makeText(this@UsuariosActivity, mensajeError(e), Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    // ------------------------------------------------------- CREAR / EDITAR
    private fun soloLetras() = InputFilter { src, s, e, _, _, _ ->
        val limpio = src.subSequence(s, e).filter { it.isLetter() || it == ' ' }
        if (limpio.length == e - s) null else limpio
    }

    private fun mostrarFormulario(editando: Fila?) {
        if (tipo_documento_lista.isEmpty() || autorizacion_lista.isEmpty()) {
            Toast.makeText(this, "Aún no cargan los catálogos", Toast.LENGTH_SHORT).show()
            return
        }
        val vista = layoutInflater.inflate(R.layout.dialog_usuario, null)
        val sp_id_tipo_documento = vista.findViewById<Spinner>(R.id.sp_id_tipo_documento)
        val et_numero_documento = vista.findViewById<EditText>(R.id.et_numero_documento)
        val et_primer_nombre = vista.findViewById<EditText>(R.id.et_primer_nombre)
        val et_segundo_nombre = vista.findViewById<EditText>(R.id.et_segundo_nombre)
        val et_primer_apellido = vista.findViewById<EditText>(R.id.et_primer_apellido)
        val et_segundo_apellido = vista.findViewById<EditText>(R.id.et_segundo_apellido)
        val et_fecha_nacimiento = vista.findViewById<EditText>(R.id.et_fecha_nacimiento)
        val sp_genero = vista.findViewById<Spinner>(R.id.sp_genero)
        val et_telefono = vista.findViewById<EditText>(R.id.et_telefono)
        val et_correo = vista.findViewById<EditText>(R.id.et_correo)
        val sp_id_autorizacion = vista.findViewById<Spinner>(R.id.sp_id_autorizacion)
        val et_contrasenia = vista.findViewById<EditText>(R.id.et_contrasenia)
        val sp_clave_idioma = vista.findViewById<Spinner>(R.id.sp_clave_idioma)
        val sp_activar_usuario = vista.findViewById<Spinner>(R.id.sp_activar_usuario)

        // Límites de la base de datos
        et_numero_documento.filters = arrayOf(InputFilter.LengthFilter(20))
        et_telefono.filters = arrayOf(InputFilter.LengthFilter(20))
        et_correo.filters = arrayOf(InputFilter.LengthFilter(40))
        for (et in listOf(et_primer_nombre, et_segundo_nombre, et_primer_apellido, et_segundo_apellido)) {
            et.filters = arrayOf(soloLetras(), InputFilter.LengthFilter(50))
        }

        fun adaptador(items: List<String>) =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)

        val generos = listOf("Seleccionar", "Femenino", "Masculino", "Otro")
        sp_id_tipo_documento.adapter = adaptador(tipo_documento_lista.map { it.second })
        sp_genero.adapter = adaptador(generos)
        sp_id_autorizacion.adapter = adaptador(autorizacion_lista.map { it.second })
        sp_clave_idioma.adapter = adaptador(listOf("Español", "Inglés"))
        sp_activar_usuario.adapter = adaptador(listOf("Activo", "Inactivo"))

        et_fecha_nacimiento.setOnClickListener {
            val c = java.util.Calendar.getInstance()
            DatePickerDialog(this, { _, a, m, d ->
                et_fecha_nacimiento.setText(String.format("%04d-%02d-%02d", a, m + 1, d))
            }, c.get(java.util.Calendar.YEAR) - 20, c.get(java.util.Calendar.MONTH),
                c.get(java.util.Calendar.DAY_OF_MONTH)).show()
        }

        // Precargar al editar
        if (editando != null) {
            val dp = editando.datos_personales
            val usuario = editando.usuario
            tipo_documento_lista.indexOfFirst { it.first == dp?.texto("id_tipo_documento") }
                .takeIf { it >= 0 }?.let { sp_id_tipo_documento.setSelection(it) }
            et_numero_documento.setText(dp?.texto("numero_documento"))
            et_primer_nombre.setText(dp?.texto("primer_nombre"))
            et_segundo_nombre.setText(dp?.texto("segundo_nombre"))
            et_primer_apellido.setText(dp?.texto("primer_apellido"))
            et_segundo_apellido.setText(dp?.texto("segundo_apellido"))
            et_fecha_nacimiento.setText(dp?.texto("fecha_nacimiento")?.take(10))
            generos.indexOf(dp?.texto("genero")).takeIf { it >= 0 }?.let { sp_genero.setSelection(it) }
            et_telefono.setText(dp?.texto("telefono"))
            et_correo.setText(dp?.texto("correo"))
            autorizacion_lista.indexOfFirst { it.first == editando.id_autorizacion }
                .takeIf { it >= 0 }?.let { sp_id_autorizacion.setSelection(it) }
            sp_clave_idioma.setSelection(if (usuario.texto("clave_idioma") == "en") 1 else 0)
            sp_activar_usuario.setSelection(if (editando.activar_usuario) 0 else 1)
            et_contrasenia.hint = "Contraseña "
        }

        val dialogo = AlertDialog.Builder(this)
            .setTitle(if (editando != null) "Editar usuario" else "Nuevo usuario")
            .setView(vista)
            .setPositiveButton("Guardar", null)
            .setNegativeButton("Cancelar", null)
            .create()

        dialogo.setOnShowListener {
            val btnGuardar = dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
            btnGuardar.setOnClickListener {
                val numero_documento = et_numero_documento.text.toString().trim()
                val primer_nombre = et_primer_nombre.text.toString().trim()
                val segundo_nombre = et_segundo_nombre.text.toString().trim()
                val primer_apellido = et_primer_apellido.text.toString().trim()
                val segundo_apellido = et_segundo_apellido.text.toString().trim()
                val fecha_nacimiento = et_fecha_nacimiento.text.toString().trim()
                val telefono = et_telefono.text.toString().trim()
                val correo = et_correo.text.toString().trim()
                val contrasenia = et_contrasenia.text.toString()

                val error = when {
                    numero_documento.isEmpty() -> "El número de documento es obligatorio"
                    primer_nombre.isEmpty() -> "El primer nombre es obligatorio"
                    primer_apellido.isEmpty() -> "El primer apellido es obligatorio"
                    fecha_nacimiento.isEmpty() -> "La fecha de nacimiento es obligatoria"
                    correo.isEmpty() -> "El correo es obligatorio"
                    !android.util.Patterns.EMAIL_ADDRESS.matcher(correo).matches() -> "El correo no es válido"
                    editando == null && contrasenia.isBlank() -> "La contraseña es obligatoria para un usuario nuevo"
                    else -> null
                }
                if (error != null) {
                    Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val id_tipo_documento = tipo_documento_lista[sp_id_tipo_documento.selectedItemPosition].first.toInt()
                val id_autorizacion = autorizacion_lista[sp_id_autorizacion.selectedItemPosition].first.toInt()
                val clave_idioma = if (sp_clave_idioma.selectedItemPosition == 1) "en" else "es"
                val activar_usuario = if (sp_activar_usuario.selectedItemPosition == 0) 1 else 0

                // Cuerpo para la tabla Datos_personales
                val datos_personales = JsonObject().apply {
                    addProperty("id_tipo_documento", id_tipo_documento)
                    addProperty("numero_documento", numero_documento)
                    addProperty("primer_nombre", primer_nombre)
                    if (segundo_nombre.isNotEmpty()) addProperty("segundo_nombre", segundo_nombre)
                    addProperty("primer_apellido", primer_apellido)
                    if (segundo_apellido.isNotEmpty()) addProperty("segundo_apellido", segundo_apellido)
                    addProperty("fecha_nacimiento", fecha_nacimiento)
                    if (sp_genero.selectedItemPosition > 0) addProperty("genero", generos[sp_genero.selectedItemPosition])
                    if (telefono.isNotEmpty()) addProperty("telefono", telefono)
                    addProperty("correo", correo)
                }

                // Al editar se conservan los valores que ya tenía el usuario
                val usuario_actual = editando?.usuario
                val hora_reinicio = usuario_actual?.texto("hora_reinicio")?.take(19)?.replace("T", " ")
                    ?: java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                        .format(java.util.Date())

                // Cuerpo para la tabla Usuario (más id_autorizacion para Autorizacion_usuario)
                fun cuerpoUsuario(id_datos_personales: String) = JsonObject().apply {
                    addProperty("id_datos_personales", id_datos_personales.toInt())
                    if (contrasenia.isNotBlank()) addProperty("contrasenia", contrasenia)
                    addProperty("activar_usuario", activar_usuario)
                    addProperty("clave_idioma", clave_idioma)
                    addProperty("clave_activacion", usuario_actual?.texto("clave_activacion") ?: "activo")
                    addProperty("llave_reinicio", usuario_actual?.texto("llave_reinicio") ?: "sin_reinicio")
                    addProperty("hora_reinicio", hora_reinicio)
                    addProperty("id_autorizacion", id_autorizacion)
                }

                btnGuardar.isEnabled = false
                lifecycleScope.launch {
                    if (editando == null) {
                        var id_datos_personales: String? = null
                        try {
                            id_datos_personales = idDe(api.crearDatosPersonales(datos_personales))
                                ?: throw Exception("No se pudo leer el id de los datos personales")
                            api.crearUsuario(cuerpoUsuario(id_datos_personales))
                            Toast.makeText(this@UsuariosActivity, "Usuario creado correctamente", Toast.LENGTH_SHORT).show()
                            dialogo.dismiss()
                            cargar()
                        } catch (e: Exception) {
                            if (id_datos_personales != null) {
                                try { api.eliminarDatosPersonales(id_datos_personales) } catch (_: Exception) {}
                            }
                            btnGuardar.isEnabled = true
                            Toast.makeText(this@UsuariosActivity, mensajeError(e), Toast.LENGTH_LONG).show()
                        }
                    } else {
                        try {
                            val id = editando.usuario.texto("id") ?: ""
                            val id_datos_personales = editando.usuario.texto("id_datos_personales") ?: ""
                            api.editarDatosPersonales(id_datos_personales, datos_personales)
                            api.editarUsuario(id, cuerpoUsuario(id_datos_personales))
                            Toast.makeText(this@UsuariosActivity, "Usuario actualizado correctamente", Toast.LENGTH_SHORT).show()
                            dialogo.dismiss()
                            cargar()
                        } catch (e: Exception) {
                            btnGuardar.isEnabled = true
                            Toast.makeText(this@UsuariosActivity, mensajeError(e), Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
        dialogo.show()
    }
}