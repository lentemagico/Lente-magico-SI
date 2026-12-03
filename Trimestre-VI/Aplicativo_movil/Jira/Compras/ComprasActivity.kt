package com.example.lentemagicocompras

import android.app.DatePickerDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.lentemagicocompras.Loginactivity.LoginActivity
import com.example.lentemagicocompras.data.model.Compra
import com.example.lentemagicocompras.data.model.CompraRequest
import com.example.lentemagicocompras.data.model.DetalleCompra
import com.example.lentemagicocompras.data.model.LineaRequest
import com.example.lentemagicocompras.data.model.Producto_Compras
import com.example.lentemagicocompras.data.remote.RetrofitClient
import com.example.lentemagicocompras.viewmodel.AuthViewModel
import com.example.lentemagicocompras.viewmodel.AuthViewModelFactory
import com.example.lentemagicocompras.viewmodel.CompraViewModel
import com.example.lentemagicocompras.viewmodel.CompraViewModelFactory
import java.util.Calendar
import java.util.Locale

// ================== AYUDAS DE FORMATO ==================
fun formatoPeso(valor: Double): String =
    "$" + String.format(Locale("es", "CO"), "%,.0f", valor)

// "2026-09-11" o "2026-09-11T19:36:43.000Z" -> "11/09/2026"
fun formatoFecha(fecha: String?): String {
    val f = fecha?.take(10)?.split("-") ?: return "---"
    return if (f.size == 3) "${f[2]}/${f[1]}/${f[0]}" else "---"
}

fun totalDe(c: Compra): Double =
    c.detalle.orEmpty().sumOf { it.cantidad * it.costoUnitario }

private fun numTexto(d: Double) = if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()

// Colores del badge de estado (mismos que la web)
fun pintarEstado(tv: TextView, estado: String?) {
    val (fondo, texto) = when (estado) {
        "Completada" -> "#D1FAE5" to "#065F46"
        "Pendiente" -> "#FEF3C7" to "#92400E"
        else -> "#F3F4F6" to "#374151"
    }
    tv.text = estado ?: "---"
    tv.backgroundTintList = ColorStateList.valueOf(Color.parseColor(fondo))
    tv.setTextColor(Color.parseColor(texto))
}

class ComprasActivity : AppCompatActivity() {

    private val viewModel: CompraViewModel by viewModels {
        CompraViewModelFactory(
            RetrofitClient.createCompras(applicationContext),
            RetrofitClient.createProveedores(applicationContext),
            RetrofitClient.createProductos(applicationContext)
        )
    }

    // Para cerrar sesión desde el menú lateral
    private val authViewModel: AuthViewModel by viewModels {
        AuthViewModelFactory(applicationContext)
    }

    private lateinit var adapter: CompraAdapter
    private var listaCompleta: List<Compra> = emptyList()
    private var busqueda = ""

    private val estados = listOf("Pendiente", "Completada", "Anulada")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_compras)

        DrawerNavigation.configurar(this) {
            authViewModel.logout {
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
        }

        adapter = CompraAdapter(
            onVer = { mostrarFactura(it) },
            onEditar = { mostrarFormulario(it) },
            onEliminar = { confirmarEliminar(it) }
        )
        findViewById<RecyclerView>(R.id.rvRegistro).apply {
            layoutManager = LinearLayoutManager(this@ComprasActivity)
            adapter = this@ComprasActivity.adapter
        }

        findViewById<View>(R.id.btnAgregar).setOnClickListener { mostrarFormulario(null) }

        findViewById<EditText>(R.id.etBuscar).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                busqueda = s.toString()
                aplicarFiltro()
            }
        })

        viewModel.compras.observe(this) {
            listaCompleta = it
            findViewById<TextView>(R.id.tvTotal).text = it.size.toString()
            findViewById<TextView>(R.id.tvCompletadas).text =
                it.count { c -> c.estado == "Completada" }.toString()
            findViewById<TextView>(R.id.tvPendientes).text =
                it.count { c -> c.estado == "Pendiente" }.toString()
            aplicarFiltro()
        }
        viewModel.mensaje.observe(this) { msg ->
            if (msg != null) {
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                viewModel.mensajeMostrado()
            }
        }

        viewModel.cargar()
    }

    // Filtra por ID, proveedor, comprobante o estado (igual que la web)
    private fun aplicarFiltro() {
        val q = busqueda.trim().lowercase()
        val filtrada = listaCompleta.filter {
            (it.id?.toString() ?: "").contains(q) ||
                    (it.proveedor ?: "").lowercase().contains(q) ||
                    (it.numComprobante ?: "").lowercase().contains(q) ||
                    (it.estado ?: "").lowercase().contains(q)
        }
        adapter.submitList(filtrada)
        findViewById<View>(R.id.tvVacio).visibility =
            if (filtrada.isEmpty()) View.VISIBLE else View.GONE
        findViewById<TextView>(R.id.tvResumen).text =
            "${filtrada.size} compra(s) · Total general: ${formatoPeso(filtrada.sumOf { totalDe(it) })}"
    }

    private fun confirmarEliminar(c: Compra) {
        AlertDialog.Builder(this)
            .setTitle("Confirmar eliminación")
            .setMessage("¿Está seguro de eliminar la compra #${c.id}? Se devolverá el stock al inventario.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Sí, eliminar") { _, _ -> viewModel.eliminar(c) }
            .show()
    }

    // ================== FACTURA ==================
    private fun mostrarFactura(c: Compra) {
        val vista = LayoutInflater.from(this).inflate(R.layout.dialog_factura, null)
        vista.findViewById<TextView>(R.id.tvFacturaNum).text =
            "🧾 ${c.numComprobante ?: "Factura de compra"}"
        pintarEstado(vista.findViewById(R.id.tvFacturaEstado), c.estado)
        vista.findViewById<TextView>(R.id.tvFacturaInfo).text =
            "N° Compra: ${c.id}\nProveedor: ${c.proveedor ?: "---"}\n" +
                    "Fecha: ${formatoFecha(c.fechaCompra)}\nComprobante: ${c.numComprobante ?: "---"}"

        val contenedor = vista.findViewById<LinearLayout>(R.id.llLineas)
        c.detalle.orEmpty().forEach { d ->
            val fila = LayoutInflater.from(this).inflate(R.layout.row_factura_linea, contenedor, false)
            fila.findViewById<TextView>(R.id.tvNombre).text = d.nombreProducto ?: "---"
            fila.findViewById<TextView>(R.id.tvCalculo).text =
                "${d.cantidad} x ${formatoPeso(d.costoUnitario)}"
            fila.findViewById<TextView>(R.id.tvSubtotalLinea).text =
                formatoPeso(d.cantidad * d.costoUnitario)
            contenedor.addView(fila)
        }
        vista.findViewById<TextView>(R.id.tvFacturaTotal).text = "Total: ${formatoPeso(totalDe(c))}"

        AlertDialog.Builder(this)
            .setTitle("Factura de compra")
            .setView(vista)
            .setPositiveButton("Cerrar", null)
            .show()
    }

    // ================== FORMULARIO ==================
    // compra == null -> registrar; si no -> editar
    private fun mostrarFormulario(compra: Compra?) {
        val proveedores = viewModel.proveedores.value.orEmpty()
        val productos = viewModel.productos.value.orEmpty()
        if (proveedores.isEmpty()) {
            Toast.makeText(this, "Primero registra un proveedor.", Toast.LENGTH_SHORT).show()
            return
        }
        if (productos.isEmpty()) {
            Toast.makeText(this, "No hay productos registrados en Bodega.", Toast.LENGTH_SHORT).show()
            return
        }

        val vista = LayoutInflater.from(this).inflate(R.layout.dialog_compra, null)
        val spProveedor = vista.findViewById<Spinner>(R.id.spProveedor)
        val tvFecha = vista.findViewById<TextView>(R.id.tvFecha)
        val etComprobante = vista.findViewById<EditText>(R.id.etComprobante)
        val spEstado = vista.findViewById<Spinner>(R.id.spEstado)
        val llDetalle = vista.findViewById<LinearLayout>(R.id.llDetalle)
        val tvTotalForm = vista.findViewById<TextView>(R.id.tvTotalForm)

        spProveedor.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, proveedores.map { it.razonSocial }
        )
        spEstado.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, estados)

        // Fecha en formato yyyy-MM-dd (el que espera Laravel)
        var fecha = compra?.fechaCompra?.take(10) ?: ""
        fun pintarFecha() {
            tvFecha.text = if (fecha.isBlank()) "Seleccionar fecha" else formatoFecha(fecha)
        }
        pintarFecha()
        tvFecha.setOnClickListener {
            val p = fecha.split("-")
            val hoy = Calendar.getInstance()
            val anio = p.getOrNull(0)?.toIntOrNull() ?: hoy.get(Calendar.YEAR)
            val mes = (p.getOrNull(1)?.toIntOrNull() ?: (hoy.get(Calendar.MONTH) + 1)) - 1
            val dia = p.getOrNull(2)?.toIntOrNull() ?: hoy.get(Calendar.DAY_OF_MONTH)
            DatePickerDialog(this, { _, y, m, d ->
                fecha = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                pintarFecha()
            }, anio, mes, dia).show()
        }

        // Total del formulario: suma todas las líneas
        fun recalcular() {
            var total = 0.0
            for (i in 0 until llDetalle.childCount) {
                val f = llDetalle.getChildAt(i)
                val cant = f.findViewById<EditText>(R.id.etCantidad).text.toString().toIntOrNull() ?: 0
                val costo = f.findViewById<EditText>(R.id.etCosto).text.toString().toDoubleOrNull() ?: 0.0
                total += cant * costo
            }
            tvTotalForm.text = "Total: ${formatoPeso(total)}"
        }

        // Precarga (edición) o una línea vacía (nueva)
        if (compra != null) {
            etComprobante.setText(compra.numComprobante ?: "")
            spProveedor.setSelection(proveedores.indexOfFirst { it.id == compra.idProveedor }.coerceAtLeast(0))
            spEstado.setSelection(estados.indexOf(compra.estado).coerceAtLeast(0))
            val detalle = compra.detalle.orEmpty()
            if (detalle.isEmpty()) agregarFila(llDetalle, productos, null, ::recalcular)
            else detalle.forEach { agregarFila(llDetalle, productos, it, ::recalcular) }
        } else {
            agregarFila(llDetalle, productos, null, ::recalcular)
        }
        recalcular()

        vista.findViewById<View>(R.id.btnAgregarLinea).setOnClickListener {
            agregarFila(llDetalle, productos, null, ::recalcular)
        }

        val dialogo = AlertDialog.Builder(this)
            .setTitle(if (compra == null) "Registrar nueva compra" else "Editar compra")
            .setView(vista)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton(if (compra == null) "Registrar compra" else "Actualizar compra", null)
            .create()
        dialogo.show()

        // Listener propio para que no se cierre si faltan datos
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val comprobante = etComprobante.text.toString().trim()
            if (fecha.isBlank() || comprobante.isBlank()) {
                Toast.makeText(this, "La fecha y el N° de comprobante son obligatorios.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Lee las líneas; una línea sin cantidad ni costo se ignora
            val lineas = mutableListOf<LineaRequest>()
            for (i in 0 until llDetalle.childCount) {
                val f = llDetalle.getChildAt(i)
                val producto = productos[f.findViewById<Spinner>(R.id.spProducto).selectedItemPosition]
                val cant = f.findViewById<EditText>(R.id.etCantidad).text.toString().toIntOrNull() ?: 0
                val costoTxt = f.findViewById<EditText>(R.id.etCosto).text.toString()
                if (cant == 0 && costoTxt.isBlank()) continue
                lineas.add(LineaRequest(producto.id, cant, costoTxt.toDoubleOrNull() ?: 0.0))
            }
            if (lineas.isEmpty() || lineas.any { it.cantidad < 1 }) {
                Toast.makeText(this, "Cada producto necesita una cantidad mínima de 1.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val req = CompraRequest(
                idProveedor = proveedores[spProveedor.selectedItemPosition].id ?: return@setOnClickListener,
                fechaCompra = fecha,
                numComprobante = comprobante,
                estado = estados[spEstado.selectedItemPosition],
                detalle = lineas
            )
            viewModel.guardar(compra?.id, req) { dialogo.dismiss() }
        }
    }

    // Agrega una línea de producto al formulario
    private fun agregarFila(
        contenedor: LinearLayout,
        productos: List<Producto_Compras>,
        d: DetalleCompra?,
        onCambio: () -> Unit
    ) {
        val fila = LayoutInflater.from(this).inflate(R.layout.row_detalle_compra, contenedor, false)
        val spProducto = fila.findViewById<Spinner>(R.id.spProducto)
        val etCantidad = fila.findViewById<EditText>(R.id.etCantidad)
        val etCosto = fila.findViewById<EditText>(R.id.etCosto)
        val tvSubtotal = fila.findViewById<TextView>(R.id.tvSubtotal)

        spProducto.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, productos.map { it.nombre }
        )

        d?.let {
            spProducto.setSelection(productos.indexOfFirst { p -> p.id == it.idProducto }.coerceAtLeast(0))
            etCantidad.setText(it.cantidad.toString())
            etCosto.setText(numTexto(it.costoUnitario))
        }

        fun actualizarSubtotal() {
            val cant = etCantidad.text.toString().toIntOrNull() ?: 0
            val costo = etCosto.text.toString().toDoubleOrNull() ?: 0.0
            tvSubtotal.text = "Subtotal: ${formatoPeso(cant * costo)}"
        }
        actualizarSubtotal()
        etCantidad.doAfterTextChanged { actualizarSubtotal(); onCambio() }
        etCosto.doAfterTextChanged { actualizarSubtotal(); onCambio() }

        fila.findViewById<View>(R.id.btnQuitar).setOnClickListener {
            if (contenedor.childCount > 1) {
                contenedor.removeView(fila)
                onCambio()
            }
        }
        contenedor.addView(fila)
    }
}

// ================== ADAPTER ==================
class CompraAdapter(
    private val onVer: (Compra) -> Unit,
    private val onEditar: (Compra) -> Unit,
    private val onEliminar: (Compra) -> Unit
) : ListAdapter<Compra, CompraAdapter.VH>(Diff) {

    object Diff : DiffUtil.ItemCallback<Compra>() {
        override fun areItemsTheSame(a: Compra, b: Compra) = a.id == b.id
        override fun areContentsTheSame(a: Compra, b: Compra) = a == b
    }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val id: TextView = v.findViewById(R.id.tvId)
        val proveedor: TextView = v.findViewById(R.id.tvProveedor)
        val estado: TextView = v.findViewById(R.id.tvEstado)
        val info: TextView = v.findViewById(R.id.tvInfo)
        val total: TextView = v.findViewById(R.id.tvTotalCompra)
        val ver: View = v.findViewById(R.id.btnVer)
        val editar: View = v.findViewById(R.id.btnEditar)
        val eliminar: View = v.findViewById(R.id.btnEliminar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_registro_compra, parent, false))

    override fun onBindViewHolder(h: VH, position: Int) {
        val c = getItem(position)
        h.id.text = "#${c.id ?: "-"}"
        h.proveedor.text = c.proveedor ?: "---"
        h.info.text = "📅 ${formatoFecha(c.fechaCompra)} · 📄 ${c.numComprobante ?: "---"}"
        h.total.text = "Total: ${formatoPeso(totalDe(c))}"
        pintarEstado(h.estado, c.estado)

        h.ver.setOnClickListener { onVer(c) }
        h.editar.setOnClickListener { onEditar(c) }
        h.eliminar.setOnClickListener { onEliminar(c) }
    }
}