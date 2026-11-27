package com.example.lentemagico

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import com.example.lentemagico.LoginActivity.LoginActivity
import com.example.lentemagico.administrador.AutorizacionesActivity
import com.example.lentemagico.administrador.LogErroresActivity
import com.example.lentemagico.administrador.UsuariosActivity
import com.example.lentemagico.data.local.TokenManager
import com.example.lentemagico.data.remote.RetrofitClient
import com.example.lentemagico.data.remote.int
import com.example.lentemagico.data.remote.listaDe
import com.example.lentemagico.data.remote.mensaje
import com.example.lentemagico.data.remote.pacientes
import com.example.lentemagico.data.remote.str
import com.example.lentemagico.optometra.AgregarConsultaActivity
import com.example.lentemagico.optometra.AntecedentesActivity
import com.example.lentemagico.optometra.GenerarFormulaActivity
import com.example.lentemagico.optometra.HistoriaClinicaActivity
import com.google.android.material.card.MaterialCardView
import com.google.gson.JsonObject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MenuActivity : AppCompatActivity() {

    private lateinit var drawer: DrawerLayout
    private lateinit var headAdmin: TextView
    private lateinit var subAdmin: ViewGroup
    private lateinit var headOptometra: TextView
    private lateinit var subOptometra: ViewGroup
    private lateinit var tvBienvenida: TextView
    private lateinit var tvSubtitulo: TextView
    private lateinit var contenidoAdmin: View
    private lateinit var contenidoOptometra: LinearLayout

    private data class Accion(
        val icono: String,
        val titulo: String,
        val descripcion: String,
        val color: String,
        val destino: Class<*>?
    )

    private class Datos(
        val usuarios: List<JsonObject>,
        val roles: List<JsonObject>,
        val logs: List<JsonObject>,
        val personales: List<JsonObject>
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_menu)

        drawer = findViewById(R.id.drawerLayout)
        headAdmin = findViewById(R.id.headAdmin)
        subAdmin = findViewById(R.id.subAdmin)
        headOptometra = findViewById(R.id.headOptometra)
        subOptometra = findViewById(R.id.subOptometra)
        tvBienvenida = findViewById(R.id.tvBienvenida)
        tvSubtitulo = findViewById(R.id.tvSubtitulo)
        contenidoAdmin = findViewById(R.id.contenidoAdmin)
        contenidoOptometra = findViewById(R.id.contenidoOptometra)

        // Hasta saber el rol, no se muestra ningún módulo
        headAdmin.visibility = View.GONE
        subAdmin.visibility = View.GONE
        headOptometra.visibility = View.GONE
        subOptometra.visibility = View.GONE
        contenidoAdmin.visibility = View.GONE
        contenidoOptometra.visibility = View.GONE

        findViewById<TextView>(R.id.btnHamburguesa).setOnClickListener {
            drawer.openDrawer(GravityCompat.START)
        }
        findViewById<TextView>(R.id.btnCerrarSesion).setOnClickListener {
            cerrarSesion()
        }
        findViewById<TextView>(R.id.itemInicio).setOnClickListener {
            drawer.closeDrawer(GravityCompat.START)
        }

        headAdmin.setOnClickListener { alternar(subAdmin) }
        headOptometra.setOnClickListener { alternar(subOptometra) }

        configurarOpciones(subAdmin)
        configurarOpciones(subOptometra)

        cargarRol()
    }

    private fun normalizar(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}"), "")
            .lowercase()

    private fun cargarRol() {
        val api = RetrofitClient.create(applicationContext)

        lifecycleScope.launch {
            try {
                val roles = api.me().data?.user?.autorizacion
                    ?.mapNotNull { it.nombre }
                    ?.map { normalizar(it) }
                    .orEmpty()

                val esAdmin = roles.any { it.contains("administrador") }
                val esOptometra = roles.any { it.contains("optometr") }

                val verAdmin = esAdmin
                val verOptometra = esOptometra || esAdmin

                headAdmin.visibility = if (verAdmin) View.VISIBLE else View.GONE
                subAdmin.visibility = View.GONE
                headOptometra.visibility = if (verOptometra) View.VISIBLE else View.GONE
                subOptometra.visibility = View.GONE

                when {
                    esAdmin -> {
                        tvBienvenida.text = "Bienvenido al Módulo de Administrador"
                        tvSubtitulo.text =
                            "Gestiona accesos, roles de usuario y registros del sistema."
                        contenidoAdmin.visibility = View.VISIBLE
                        construirAcciones()
                        cargarDashboard()
                    }

                    esOptometra -> {
                        tvBienvenida.text = "Bienvenido al Módulo de Optómetra"
                        tvSubtitulo.text =
                            "Gestiona historias clínicas, consultas, antecedentes y fórmulas."
                        contenidoOptometra.visibility = View.VISIBLE
                        cargarDashboardOptometra()
                    }

                    else -> {
                        tvBienvenida.text = "Bienvenido"
                        tvSubtitulo.text =
                            "Tu rol no tiene módulos disponibles en la app móvil."
                    }
                }

            } catch (e: HttpException) {
                if (e.code() == 401) {
                    Toast.makeText(
                        this@MenuActivity,
                        "Tu sesión expiró, inicia sesión de nuevo",
                        Toast.LENGTH_LONG
                    ).show()
                    irAlLogin()
                } else {
                    Toast.makeText(
                        this@MenuActivity,
                        "Error del servidor (${e.code()})",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@MenuActivity,
                    "Sin conexión con el servidor",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // ===================== DASHBOARD ADMIN =====================

    private fun construirAcciones() {
        val contenedor = findViewById<LinearLayout>(R.id.llAcciones)
        val acciones = listOf(
            Accion("👤", "Gestionar usuarios", "Crear, editar o desactivar cuentas de acceso.", "#2563EB", UsuariosActivity::class.java),
            Accion("🔐", "Configurar roles", "Administrar permisos y autorizaciones.", "#7C3AED", AutorizacionesActivity::class.java),
            Accion("⚠️", "Log de errores", "Consultar fallos y registros del sistema.", "#DC2626", LogErroresActivity::class.java),
            Accion("💵", "Caja", "Gestionar clientes, ventas y pagos.", "#16A34A", null),
            Accion("📦", "Compras", "Gestionar proveedores, categorías y registros de compra.", "#D97706", null),
            Accion("🏬", "Bodega", "Consultar productos e inventario disponible.", "#0D9488", null),
            Accion("👓", "Optómetra", "Consultas, historia clínica y fórmulas ópticas.", "#DB2777", AgregarConsultaActivity::class.java)
        )
        llenarAcciones(contenedor, acciones)
    }

    private fun llenarAcciones(contenedor: LinearLayout, acciones: List<Accion>) {
        contenedor.removeAllViews()
        for (a in acciones) {
            val item = LayoutInflater.from(this).inflate(R.layout.item_accion, contenedor, false)

            val tvIcono = item.findViewById<TextView>(R.id.tvIcono)
            tvIcono.text = a.icono
            tvIcono.background = GradientDrawable().apply {
                cornerRadius = 20f
                setColor(Color.parseColor(a.color))
            }

            item.findViewById<TextView>(R.id.tvTitulo).text = a.titulo
            item.findViewById<TextView>(R.id.tvDescripcion).text = a.descripcion

            item.setOnClickListener {
                if (a.destino != null) {
                    startActivity(Intent(this, a.destino))
                } else {
                    Toast.makeText(this, "${a.titulo}: próximamente", Toast.LENGTH_SHORT).show()
                }
            }
            contenedor.addView(item)
        }
    }

    private fun cargarDashboard() {
        val api = RetrofitClient.create(applicationContext)
        val tvError = findViewById<TextView>(R.id.tvError)
        tvError.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val datos = coroutineScope {
                    val u = async { listaDe { api.getUsuarios() } }
                    val r = async { listaDe { api.getAutorizaciones() } }
                    val l = async { listaDe { api.getLogErrores() } }
                    val d = async { listaDe { api.getDatosPersonales() } }
                    Datos(u.await(), r.await(), l.await(), d.await())
                }

                val hoy = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val criticosHoy = datos.logs.count { log ->
                    val nivel = (log.str("nivel") ?: "").lowercase()
                    val fecha = (log.str("fecha") ?: "").take(10)
                    (nivel == "crítico" || nivel == "critico") && fecha == hoy
                }

                findViewById<TextView>(R.id.tvTotalUsuarios).text = datos.usuarios.size.toString()
                findViewById<TextView>(R.id.tvTotalRoles).text = datos.roles.size.toString()
                findViewById<TextView>(R.id.tvCriticosHoy).text = criticosHoy.toString()
                findViewById<TextView>(R.id.tvTotalLogs).text = datos.logs.size.toString()

                mostrarUltimosUsuarios(datos.usuarios, datos.personales)

            } catch (e: Exception) {
                tvError.text = e.mensaje()
                tvError.visibility = View.VISIBLE
                findViewById<TextView>(R.id.tvSinUsuarios).text =
                    "No se encontraron registros de usuarios en el servidor."
            }
        }
    }

    // ===================== DASHBOARD OPTÓMETRA =====================

    private fun cargarDashboardOptometra() {
        val api = RetrofitClient.create(applicationContext)
        val tvError = findViewById<TextView>(R.id.tvError)
        tvError.visibility = View.GONE

        contenidoOptometra.removeAllViews()

        val tvPacientes = texto("...", "#212529", 26f, true)
        val tvCitas = texto("...", "#212529", 26f, true)
        val tvConsultas = texto("...", "#212529", 26f, true)
        val tvFormulas = texto("...", "#212529", 26f, true)

        contenidoOptometra.addView(filaStats(
            tarjetaStat("Pacientes", tvPacientes),
            tarjetaStat("Citas pendientes", tvCitas)
        ).apply { (layoutParams as LinearLayout.LayoutParams).topMargin = dp(16) })
        contenidoOptometra.addView(filaStats(
            tarjetaStat("Consultas registradas", tvConsultas),
            tarjetaStat("Fórmulas emitidas", tvFormulas)
        ))

        contenidoOptometra.addView(tituloSeccion("Acciones rápidas", 20f, 20))
        val llAcc = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        contenidoOptometra.addView(llAcc)
        llenarAcciones(
            llAcc, listOf(
                Accion("📋", "Historia clínica", "Consultar el historial de cada paciente.", "#2563EB", HistoriaClinicaActivity::class.java),
                Accion("🩺", "Agregar consulta", "Registrar una nueva valoración para un paciente.", "#16A34A", AgregarConsultaActivity::class.java),
                Accion("📝", "Antecedentes", "Registrar antecedentes médicos del paciente.", "#D97706", AntecedentesActivity::class.java),
                Accion("👓", "Generar fórmula", "Crear la fórmula óptica de una consulta.", "#DB2777", GenerarFormulaActivity::class.java)
            )
        )

        val tarjetaUltimas = MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
            setCardBackgroundColor(Color.WHITE)
            radius = dp(12).toFloat()
            cardElevation = dp(1).toFloat()
        }
        val colUltimas = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        colUltimas.addView(tituloSeccion("Últimas consultas", 18f, 0))
        val tvVacio = texto("Cargando información...", "#6C757D", 14f).apply {
            setPadding(0, dp(12), 0, 0)
        }
        colUltimas.addView(tvVacio)
        val llConsultas = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        colUltimas.addView(llConsultas)
        tarjetaUltimas.addView(colUltimas)
        contenidoOptometra.addView(tarjetaUltimas)

        lifecycleScope.launch {
            try {
                val pacientes = api.pacientes()
                val (agendas, consultas, formulas) = coroutineScope {
                    val a = async { listaDe { api.getAgendas() } }
                    val c = async { listaDe { api.getConsultas() } }
                    val f = async { listaDe { api.getFormulas() } }
                    Triple(a.await(), c.await(), f.await())
                }

                // Si la agenda no tiene campo "estado", este contador queda en 0
                val pendientes = agendas.count {
                    (it.str("estado") ?: "").lowercase().contains("pendiente")
                }

                tvPacientes.text = pacientes.size.toString()
                tvCitas.text = pendientes.toString()
                tvConsultas.text = consultas.size.toString()
                tvFormulas.text = formulas.size.toString()

                llConsultas.removeAllViews()
                val ultimas = consultas.sortedByDescending { it.int("id_consulta") ?: 0 }.take(5)

                if (ultimas.isEmpty()) {
                    tvVacio.text = "Aún no hay consultas registradas."
                    tvVacio.visibility = View.VISIBLE
                } else {
                    tvVacio.visibility = View.GONE
                    for (c in ultimas) {
                        val idCliente = c.int("id_cliente")
                        val idHistoria = c.int("id_historia")
                        val paciente = pacientes.firstOrNull {
                            (idCliente != null && it.id_cliente == idCliente) ||
                                    (idHistoria != null && it.id_historia == idHistoria)
                        }
                        val fecha = c.str("fecha_hora") ?: c.str("fecha_consulta")
                        ?: c.str("fecha") ?: "-"

                        llConsultas.addView(
                            filaConsulta(
                                paciente?.nombre ?: "Paciente sin identificar",
                                c.str("motivo") ?: "Sin motivo",
                                fecha.take(16)
                            )
                        )
                    }
                }

            } catch (e: Exception) {
                tvError.text = e.mensaje()
                tvError.visibility = View.VISIBLE
                tvVacio.text = "No se pudo cargar la información."
            }
        }
    }

    private fun tarjetaStat(etiqueta: String, valor: TextView): View {
        val card = MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            ).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) }
            setCardBackgroundColor(Color.WHITE)
            radius = dp(10).toFloat()
            cardElevation = dp(1).toFloat()
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        col.addView(texto(etiqueta.uppercase(), "#6C757D", 11f))
        col.addView(valor)
        card.addView(col)
        return card
    }

    private fun filaStats(a: View, b: View): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
            addView(a)
            addView(b)
        }

    private fun tituloSeccion(t: String, size: Float, margenArriba: Int): LinearLayout =
        LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(margenArriba)
                bottomMargin = dp(10)
            }
            addView(View(context).apply {
                setBackgroundColor(Color.parseColor("#0D6EFD"))
                layoutParams = LinearLayout.LayoutParams(dp(3), dp(22))
            })
            addView(texto(t, "#212529", size, true).apply { setPadding(dp(8), 0, 0, 0) })
        }

    private fun filaConsulta(nombre: String, motivo: String, fecha: String): View {
        val fila = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }
        fila.addView(texto(nombre, "#212529", 15f, true))
        fila.addView(texto(motivo, "#6C757D", 13f))
        fila.addView(texto(fecha, "#ADB5BD", 12f))
        fila.addView(View(this).apply {
            setBackgroundColor(Color.parseColor("#E9ECEF"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1)
            ).apply { topMargin = dp(10) }
        })
        return fila
    }

    // ---------- Ayudas para dibujar por código ----------

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun texto(
        t: String, color: String, size: Float, negrita: Boolean = false
    ): TextView = TextView(this).apply {
        text = t
        setTextColor(Color.parseColor(color))
        textSize = size
        if (negrita) setTypeface(typeface, Typeface.BOLD)
    }

    private fun mostrarUltimosUsuarios(
        usuarios: List<JsonObject>,
        personales: List<JsonObject>
    ) {
        val contenedor = findViewById<LinearLayout>(R.id.llUsuarios)
        val tvVacio = findViewById<TextView>(R.id.tvSinUsuarios)
        contenedor.removeAllViews()

        val ultimos = usuarios.sortedByDescending { it.int("id") ?: 0 }.take(5)

        if (ultimos.isEmpty()) {
            tvVacio.text = "No se encontraron registros de usuarios en el servidor."
            tvVacio.visibility = View.VISIBLE
            return
        }
        tvVacio.visibility = View.GONE

        val porId = personales.associateBy { it.int("id") }

        for (u in ultimos) {
            val idDatos = u.int("id_datos_personales") ?: u.int("datos_personales")
            val d = porId[idDatos]

            val nombre = listOf(
                d?.str("primer_nombre"), d?.str("segundo_nombre"),
                d?.str("primer_apellido"), d?.str("segundo_apellido")
            ).filterNot { it.isNullOrBlank() }.joinToString(" ").ifBlank { "Sin nombre" }

            val activo = u.int("activar_usuario") == 1

            val fila = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(10), 0, dp(10))
            }

            val linea1 = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
            val tvNombre = texto(nombre, "#212529", 15f, true).apply {
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
            }
            val tvEstado = texto(if (activo) "Activo" else "Inactivo", "#FFFFFF", 12f).apply {
                setPadding(dp(10), dp(3), dp(10), dp(3))
                background = GradientDrawable().apply {
                    cornerRadius = 40f
                    setColor(Color.parseColor(if (activo) "#198754" else "#6C757D"))
                }
            }
            linea1.addView(tvNombre)
            linea1.addView(tvEstado)

            val tvCorreo = texto(u.str("correo") ?: "-", "#6C757D", 13f)

            val linea3 = LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(6), 0, 0)
            }
            val tvId = texto("#ID ${u.int("id") ?: "-"}", "#ADB5BD", 12f).apply {
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
            }
            val btnVer = texto("Ver usuarios", "#0D6EFD", 12f).apply {
                setPadding(dp(12), dp(6), dp(12), dp(6))
                background = GradientDrawable().apply {
                    cornerRadius = 12f
                    setColor(Color.WHITE)
                    setStroke(2, Color.parseColor("#0D6EFD"))
                }
                setOnClickListener {
                    startActivity(Intent(this@MenuActivity, UsuariosActivity::class.java))
                }
            }
            linea3.addView(tvId)
            linea3.addView(btnVer)

            val separador = View(this).apply {
                setBackgroundColor(Color.parseColor("#E9ECEF"))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(1)
                ).apply { topMargin = dp(10) }
            }

            fila.addView(linea1)
            fila.addView(tvCorreo)
            fila.addView(linea3)
            fila.addView(separador)
            contenedor.addView(fila)
        }
    }

    // ===================== SESIÓN Y MENÚ =====================

    private fun cerrarSesion() {
        val api = RetrofitClient.create(applicationContext)

        lifecycleScope.launch {
            try {
                api.logout()
            } catch (_: Exception) {
            }
            TokenManager(applicationContext).clearToken()
            irAlLogin()
        }
    }

    private fun irAlLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun alternar(contenedor: View) {
        contenedor.visibility =
            if (contenedor.visibility == View.VISIBLE) View.GONE else View.VISIBLE
    }

    private fun configurarOpciones(contenedor: ViewGroup) {
        for (i in 0 until contenedor.childCount) {
            val opcion = contenedor.getChildAt(i) as? TextView ?: continue

            opcion.setOnClickListener {
                when (normalizar(opcion.text.toString())) {
                    "03 - usuarios" ->
                        startActivity(Intent(this, UsuariosActivity::class.java))

                    "62 - log de errores" ->
                        startActivity(Intent(this, LogErroresActivity::class.java))

                    "01 - autorizaciones" ->
                        startActivity(Intent(this, AutorizacionesActivity::class.java))

                    "agregar consulta", "consulta" ->
                        startActivity(Intent(this, AgregarConsultaActivity::class.java))

                    "antecedentes" ->
                        startActivity(Intent(this, AntecedentesActivity::class.java))

                    "generar formula", "formula optica" ->
                        startActivity(Intent(this, GenerarFormulaActivity::class.java))

                    "historia clinica" ->
                        startActivity(Intent(this, HistoriaClinicaActivity::class.java))

                    else -> Toast.makeText(this, opcion.text, Toast.LENGTH_SHORT).show()
                }
                drawer.closeDrawer(GravityCompat.START)
            }
        }
    }
}