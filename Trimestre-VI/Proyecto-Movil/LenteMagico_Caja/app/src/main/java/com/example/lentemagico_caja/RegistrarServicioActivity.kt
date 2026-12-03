package com.example.lentemagico_caja

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.lentemagico_caja.data.remote.ProductoServicio
import com.example.lentemagico_caja.data.remote.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class RegistrarServicioActivity : AppCompatActivity() {

    private var catalogoCompleto: List<ProductoServicio> = emptyList()
    private var listaFiltrada: List<ProductoServicio> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registrar_servicio)

        val etClienteId = findViewById<EditText>(R.id.etClienteId)
        val spTipoItem = findViewById<Spinner>(R.id.spTipoItem)
        val spProductos = findViewById<Spinner>(R.id.spProductosServicios)
        val etCantidad = findViewById<EditText>(R.id.etCantidad)
        val btnContinuar = findViewById<Button>(R.id.btnContinuarPrecios)

        val clienteIdRecibido = intent.getIntExtra("cliente_id", -1)
        if (clienteIdRecibido != -1) {
            etClienteId.setText(clienteIdRecibido.toString())
        }

        val tipos = listOf("Producto", "Consulta")
        spTipoItem.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, tipos)

        spTipoItem.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                filtrarCatalogo(tipos[position], spProductos, etCantidad)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        cargarCatalogoDesdeBackend(spTipoItem, spProductos, etCantidad)

        btnContinuar.setOnClickListener {
            val clienteId = etClienteId.text.toString().toIntOrNull()
            val cantidad = etCantidad.text.toString().toIntOrNull() ?: 1
            val posicion = spProductos.selectedItemPosition

            if (clienteId == null || clienteId <= 0) {
                Toast.makeText(this, "Ingresa un ID de cliente válido", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (listaFiltrada.isEmpty() || posicion < 0) {
                Toast.makeText(this, "Selecciona un producto o consulta", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val seleccionado = listaFiltrada[posicion]
            val intent = Intent(this, PrecioCadaProductoActivity::class.java).apply {
                putExtra("cliente_id", clienteId)
                putExtra("producto_id", seleccionado.id)
                putExtra("producto_nombre", seleccionado.nombre)
                putExtra("precio_unitario", seleccionado.precioFinal)
                putExtra("cantidad", cantidad)
            }
            startActivity(intent)
        }
    }

    private fun cargarCatalogoDesdeBackend(spTipo: Spinner, spProductos: Spinner, etCantidad: EditText) {
        RetrofitClient.create(this).obtenerProductosYServicios()
            .enqueue(object : Callback<List<ProductoServicio>> {
                override fun onResponse(
                    call: Call<List<ProductoServicio>>,
                    response: Response<List<ProductoServicio>>
                ) {
                    if (response.isSuccessful && response.body() != null) {
                        catalogoCompleto = response.body()!!.filter { it.nombre.isNotBlank() }
                        val tipoActual = spTipo.selectedItem?.toString() ?: "Producto"
                        filtrarCatalogo(tipoActual, spProductos, etCantidad)
                    } else {
                        Toast.makeText(
                            this@RegistrarServicioActivity,
                            "Error al cargar catálogo (${response.code()})",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(call: Call<List<ProductoServicio>>, t: Throwable) {
                    Toast.makeText(
                        this@RegistrarServicioActivity,
                        "Fallo de red: ${t.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun filtrarCatalogo(tipoSeleccionado: String, spinner: Spinner, etCantidad: EditText) {
        if (tipoSeleccionado == "Consulta") {
            etCantidad.setText("1")
            listaFiltrada = listOf(
                ProductoServicio(id = 1, nombre = "Consulta Optometría", precio = 50000.0),
                ProductoServicio(id = 2, nombre = "Control Visual", precio = 30000.0)
            )
        } else {
            listaFiltrada = catalogoCompleto
        }

        val textos = listaFiltrada.map { "${it.nombre} ($${String.format("%,.0f", it.precioFinal)})" }
        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            textos
        )
    }
}