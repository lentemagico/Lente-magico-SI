package com.example.lentemagico_caja

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.lentemagico_caja.data.remote.RetrofitClient
import kotlinx.coroutines.launch
import retrofit2.awaitResponse

class VisualizarProductoVendidoActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_visualizar_producto_vendido)

        val lvProductos = findViewById<ListView>(R.id.lvProductosVendidos)
        val api = RetrofitClient.create(this)

        lifecycleScope.launch {
            try {
                val resDetalles = api.getDetallesVenta().awaitResponse()
                val detalles = if (resDetalles.isSuccessful) resDetalles.body().orEmpty() else emptyList()

                val resProds = api.obtenerProductosYServicios().awaitResponse()
                val productos = if (resProds.isSuccessful) resProds.body().orEmpty() else emptyList()

                val resVentas = api.getHistorialVentas().awaitResponse()
                val ventas = if (resVentas.isSuccessful) resVentas.body().orEmpty() else emptyList()

                val mapaProds = productos.associateBy { it.id }
                val mapaVentas = ventas.associateBy { it.id_venta }

                val items = detalles.map { d ->
                    val nombre = mapaProds[d.id_producto]?.nombre ?: "Producto #${d.id_producto}"
                    val fecha = mapaVentas[d.id_venta]?.fecha_venta ?: "Venta #${d.id_venta}"
                    "$nombre (x${d.cantidad})\nPrecio: $${String.format("%,.0f", d.precio_unitario)}  |  $fecha"
                }

                lvProductos.adapter = ArrayAdapter(
                    this@VisualizarProductoVendidoActivity,
                    android.R.layout.simple_list_item_1,
                    items
                )
            } catch (e: Exception) {
                Toast.makeText(this@VisualizarProductoVendidoActivity, "Error de red: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}