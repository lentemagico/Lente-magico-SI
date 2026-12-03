package com.example.lentemagico_caja

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.lentemagico_caja.data.remote.RetrofitClient
import kotlinx.coroutines.launch
import retrofit2.HttpException
import retrofit2.awaitResponse

class VisualizarVentaActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_visualizar_venta)

        val lvVentas = findViewById<ListView>(R.id.lvVisualizarVentas)
        val api = RetrofitClient.create(this)

        lifecycleScope.launch {
            try {
                val resVentas = api.getHistorialVentas().awaitResponse()
                val ventas = if (resVentas.isSuccessful) resVentas.body().orEmpty() else emptyList()

                val clientes = try { api.getClientesLaravel() } catch (_: Exception) { emptyList() }
                val datos = try { api.getDatosPersonales() } catch (_: Exception) { emptyList() }

                val mapaDatos = datos.associateBy { it.id }
                val mapaClientes = clientes.associateBy { it.id_cliente }

                val filas = ventas.map { v ->
                    val cli = mapaClientes[v.id_cliente]
                    val dp = cli?.let { mapaDatos[it.id_datos_personales] }
                    val nombre = if (dp != null) "${dp.primer_nombre} ${dp.primer_apellido}" else "Cliente #${v.id_cliente}"
                    val doc = dp?.numero_documento ?: ""
                    val fecha = (v.fecha_venta ?: "").take(16).replace("T", " ")
                    "Venta #${v.id_venta} - $nombre ($doc)\nFecha: $fecha  |  Estado: ${v.estado ?: ""}"
                }

                lvVentas.adapter = ArrayAdapter(
                    this@VisualizarVentaActivity,
                    android.R.layout.simple_list_item_1,
                    filas
                )
            } catch (e: HttpException) {
                if (e.code() != 404) {
                    Toast.makeText(this@VisualizarVentaActivity, "Error al cargar ventas (${e.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@VisualizarVentaActivity, "Sin conexión: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}