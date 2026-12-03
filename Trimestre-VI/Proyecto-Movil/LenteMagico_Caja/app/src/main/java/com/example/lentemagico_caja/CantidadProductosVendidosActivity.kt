package com.example.lentemagico_caja

import android.app.AlertDialog
import android.os.Bundle
import android.text.InputType
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.lentemagico_caja.data.remote.*
import kotlinx.coroutines.launch
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.awaitResponse
import java.util.Locale

class CantidadProductosVendidosActivity : AppCompatActivity() {

    data class ItemCantidadUI(
        val id: Int,
        val idVenta: Int,
        val idProducto: Int,
        val nombreProducto: String,
        val cantidadProducto: Int,
        val precioUnitario: Double
    )

    private var listaActual: List<ItemCantidadUI> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cantidad_productos_vendidos)

        val etBuscar = findViewById<EditText>(R.id.etBuscarProdVendido)
        val btnBuscar = findViewById<Button>(R.id.btnBuscarProdVendido)
        val btnNuevo = findViewById<Button>(R.id.btnNuevoProdVendido)
        val tvTotal = findViewById<TextView>(R.id.tvTotalVendidosGlobal)
        val lvProductos = findViewById<ListView>(R.id.lvCantidadProductos)

        cargarDatos("", tvTotal, lvProductos)

        btnBuscar.setOnClickListener {
            cargarDatos(etBuscar.text.toString().trim(), tvTotal, lvProductos)
        }

        btnNuevo.setOnClickListener {
            mostrarDialogoFormulario(null, etBuscar, tvTotal, lvProductos)
        }

        lvProductos.setOnItemClickListener { _, _, position, _ ->
            val item = listaActual[position]
            AlertDialog.Builder(this)
                .setTitle("Registro #${item.id}")
                .setItems(arrayOf("Editar", "Eliminar")) { _, which ->
                    if (which == 0) {
                        mostrarDialogoFormulario(item, etBuscar, tvTotal, lvProductos)
                    } else {
                        eliminarRegistro(item.id, etBuscar.text.toString().trim(), tvTotal, lvProductos)
                    }
                }
                .show()
        }
    }

    private fun cargarDatos(search: String, tvTotal: TextView, lv: ListView) {
        val api = RetrofitClient.create(this)
        lifecycleScope.launch {
            try {
                val resDetalles = api.getDetallesVenta().awaitResponse()
                val detalles = if (resDetalles.isSuccessful) resDetalles.body().orEmpty() else emptyList()

                val resProds = api.obtenerProductosYServicios().awaitResponse()
                val productos = if (resProds.isSuccessful) resProds.body().orEmpty() else emptyList()
                val mapaProds = productos.associateBy { it.id }

                val q = search.lowercase(Locale.getDefault())
                listaActual = detalles.map { d ->
                    ItemCantidadUI(
                        id = d.id_detalle,
                        idVenta = d.id_venta,
                        idProducto = d.id_producto,
                        nombreProducto = mapaProds[d.id_producto]?.nombre ?: "Producto #${d.id_producto}",
                        cantidadProducto = d.cantidad,
                        precioUnitario = d.precio_unitario
                    )
                }.filter {
                    q.isEmpty() || it.nombreProducto.lowercase(Locale.getDefault()).contains(q) || it.idVenta.toString() == q
                }

                val totalUnidades = listaActual.sumOf { it.cantidadProducto }
                tvTotal.text = "Total de Productos Vendidos: $totalUnidades"

                val filas = listaActual.map {
                    "#${it.id} - ${it.nombreProducto} | Cant: ${it.cantidadProducto} un."
                }
                lv.adapter = ArrayAdapter(
                    this@CantidadProductosVendidosActivity,
                    android.R.layout.simple_list_item_1,
                    filas
                )
            } catch (e: Exception) {
                Toast.makeText(this@CantidadProductosVendidosActivity, "Sin conexión: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun mostrarDialogoFormulario(
        editar: ItemCantidadUI?,
        etBuscar: EditText,
        tvTotal: TextView,
        lv: ListView
    ) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 10)
        }
        val etIdVenta = EditText(this).apply {
            hint = "ID de la Venta *"
            inputType = InputType.TYPE_CLASS_NUMBER
            if (editar != null) setText(editar.idVenta.toString())
        }
        val etIdProducto = EditText(this).apply {
            hint = "ID del Producto *"
            inputType = InputType.TYPE_CLASS_NUMBER
            if (editar != null) setText(editar.idProducto.toString())
        }
        val etCantidad = EditText(this).apply {
            hint = "Cantidad Vendida *"
            inputType = InputType.TYPE_CLASS_NUMBER
            if (editar != null) setText(editar.cantidadProducto.toString())
        }
        val etPrecio = EditText(this).apply {
            hint = "Precio Unitario *"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            if (editar != null) setText(editar.precioUnitario.toString())
        }
        layout.addView(etIdVenta)
        layout.addView(etIdProducto)
        layout.addView(etCantidad)
        layout.addView(etPrecio)

        AlertDialog.Builder(this)
            .setTitle(if (editar != null) "Editar Producto Vendido" else "Nuevo Producto Vendido")
            .setView(layout)
            .setPositiveButton("Guardar") { _, _ ->
                val idV = etIdVenta.text.toString().toIntOrNull()
                val idP = etIdProducto.text.toString().toIntOrNull()
                val cant = etCantidad.text.toString().toIntOrNull()
                val precio = etPrecio.text.toString().toDoubleOrNull() ?: 0.0

                if (idV == null || idP == null || cant == null || cant <= 0) {
                    Toast.makeText(this, "Completa los campos obligatorios", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val req = DetalleVentaLaravelRequest(idV, idP, cant, precio)
                val api = RetrofitClient.create(this)
                val call = if (editar != null) api.actualizarDetalleVenta(editar.id, req)
                else api.crearDetalleVenta(req)

                call.enqueue(object : Callback<DetalleVentaLaravelResponse> {
                    override fun onResponse(call: Call<DetalleVentaLaravelResponse>, response: Response<DetalleVentaLaravelResponse>) {
                        if (response.isSuccessful) {
                            Toast.makeText(this@CantidadProductosVendidosActivity, "Guardado exitosamente", Toast.LENGTH_SHORT).show()
                            cargarDatos(etBuscar.text.toString().trim(), tvTotal, lv)
                        } else {
                            Toast.makeText(this@CantidadProductosVendidosActivity, "Error al guardar (${response.code()})", Toast.LENGTH_SHORT).show()
                        }
                    }
                    override fun onFailure(call: Call<DetalleVentaLaravelResponse>, t: Throwable) {
                        Toast.makeText(this@CantidadProductosVendidosActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                    }
                })
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun eliminarRegistro(id: Int, search: String, tvTotal: TextView, lv: ListView) {
        RetrofitClient.create(this).eliminarDetalleVenta(id)
            .enqueue(object : Callback<Void> {
                override fun onResponse(call: Call<Void>, response: Response<Void>) {
                    if (response.isSuccessful) {
                        Toast.makeText(this@CantidadProductosVendidosActivity, "Eliminado exitosamente", Toast.LENGTH_SHORT).show()
                        cargarDatos(search, tvTotal, lv)
                    } else {
                        Toast.makeText(this@CantidadProductosVendidosActivity, "Error al eliminar (${response.code()})", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: Call<Void>, t: Throwable) {
                    Toast.makeText(this@CantidadProductosVendidosActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }
}