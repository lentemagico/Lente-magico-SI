package com.example.lentemagico_caja

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.lentemagico_caja.data.local.TokenManager
import com.example.lentemagico_caja.data.remote.*
import kotlinx.coroutines.launch
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.awaitResponse
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ConfirmarVentaActivity : AppCompatActivity() {

    private val carrito = mutableListOf<ItemCarrito>()
    private var catalogoProductos: List<ProductoServicio> = emptyList()
    private var resultadosBusqueda: List<ProductoServicio> = emptyList()

    data class ItemCarrito(
        val idProducto: Int,
        val nombre: String,
        val precioUnitario: Double,
        var cantidad: Int,
        val stockActual: Int
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_confirmar_venta)

        val tvUsuario = findViewById<TextView>(R.id.tvUsuarioSesion)
        val etClienteId = findViewById<EditText>(R.id.etClienteIdConfirmar)
        val etBuscarProd = findViewById<EditText>(R.id.etBuscarProductoVenta)
        val btnBuscarProd = findViewById<Button>(R.id.btnBuscarProductoVenta)
        val spResultados = findViewById<Spinner>(R.id.spResultadosProductos)
        val btnAgregar = findViewById<Button>(R.id.btnAgregarAlCarrito)
        val tvResumen = findViewById<TextView>(R.id.tvResumenVenta)
        val spFormaPago = findViewById<Spinner>(R.id.spFormaPago)
        val btnFinalizar = findViewById<Button>(R.id.btnFinalizarVenta)

        val tokenManager = TokenManager(this)
        val idUsuarioSesion = tokenManager.getUserId()?.toIntOrNull()
        tvUsuario.text = if (idUsuarioSesion != null && idUsuarioSesion > 0) {
            "Cajero activo (ID: $idUsuarioSesion)"
        } else {
            "⚠️ No hay sesión activa. Inicia sesión nuevamente."
        }

        val clienteIdIntent = intent.getIntExtra("cliente_id", 0)
        if (clienteIdIntent > 0) {
            etClienteId.setText(clienteIdIntent.toString())
        }

        val prodIdIntent = intent.getIntExtra("producto_id", 0)
        val prodNombreIntent = intent.getStringExtra("producto_nombre") ?: ""
        val prodPrecioIntent = intent.getDoubleExtra("precio_unitario", 0.0)
        val prodCantIntent = intent.getIntExtra("cantidad", 1)

        if (prodIdIntent > 0 && prodNombreIntent.isNotEmpty()) {
            carrito.add(
                ItemCarrito(
                    idProducto = prodIdIntent,
                    nombre = prodNombreIntent,
                    precioUnitario = prodPrecioIntent,
                    cantidad = prodCantIntent,
                    stockActual = 99
                )
            )
        }

        val formasPago = listOf(
            "Efectivo",
            "Tarjeta Crédito",
            "Tarjeta Débito",
            "Plataformas",
            "Transferencia / Banco"
        )
        spFormaPago.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, formasPago)

        fun actualizarCarritoUI() {
            val total = carrito.sumOf { it.precioUnitario * it.cantidad }
            val detalle = if (carrito.isEmpty()) {
                "El carrito está vacío"
            } else {
                carrito.joinToString("\n") {
                    "• ${it.nombre} x${it.cantidad} — $${String.format("%,.0f", it.precioUnitario * it.cantidad)}"
                }
            }
            tvResumen.text = """
                CARRITO DE VENTA:
                $detalle
                
                TOTAL A PAGAR: $${String.format("%,.0f", total)}
            """.trimIndent()
        }

        fun filtrarYMostrar(query: String) {
            val q = query.trim().lowercase(Locale.getDefault())
            resultadosBusqueda = if (q.isEmpty()) {
                catalogoProductos
            } else {
                catalogoProductos.filter { it.nombre.lowercase(Locale.getDefault()).contains(q) }
            }
            val textos = resultadosBusqueda.map {
                "${it.nombre} — $${String.format("%,.0f", it.precioFinal)} (stock: ${it.stockActual})"
            }
            spResultados.adapter = ArrayAdapter(
                this@ConfirmarVentaActivity,
                android.R.layout.simple_spinner_dropdown_item,
                textos
            )
        }

        fun cargarProductos() {
            RetrofitClient.create(this).obtenerProductosYServicios()
                .enqueue(object : Callback<List<ProductoServicio>> {
                    override fun onResponse(
                        call: Call<List<ProductoServicio>>,
                        response: Response<List<ProductoServicio>>
                    ) {
                        if (response.isSuccessful && response.body() != null) {
                            catalogoProductos = response.body()!!
                            filtrarYMostrar(etBuscarProd.text.toString())
                        } else if (response.code() != 404) {
                            Toast.makeText(this@ConfirmarVentaActivity, "Error buscando productos (${response.code()})", Toast.LENGTH_SHORT).show()
                        }
                    }

                    override fun onFailure(call: Call<List<ProductoServicio>>, t: Throwable) {
                        Toast.makeText(this@ConfirmarVentaActivity, "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
                    }
                })
        }

        actualizarCarritoUI()
        cargarProductos()

        btnBuscarProd.setOnClickListener {
            filtrarYMostrar(etBuscarProd.text.toString())
        }

        btnAgregar.setOnClickListener {
            val pos = spResultados.selectedItemPosition
            if (resultadosBusqueda.isEmpty() || pos < 0) {
                Toast.makeText(this, "No hay producto seleccionado", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val prod = resultadosBusqueda[pos]
            if (prod.stockActual <= 0) {
                Toast.makeText(this, "El producto \"${prod.nombre}\" no tiene stock disponible.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val existente = carrito.find { it.idProducto == prod.id }
            if (existente != null) {
                if (existente.cantidad + 1 > prod.stockActual) {
                    Toast.makeText(this, "Stock insuficiente. Disponible: ${prod.stockActual}", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                existente.cantidad += 1
            } else {
                carrito.add(
                    ItemCarrito(
                        idProducto = prod.id,
                        nombre = prod.nombre,
                        precioUnitario = prod.precioFinal,
                        cantidad = 1,
                        stockActual = prod.stockActual
                    )
                )
            }
            actualizarCarritoUI()
        }

        btnFinalizar.setOnClickListener {
            val idUsuario = tokenManager.getUserId()?.toIntOrNull()
            val clienteId = etClienteId.text.toString().toIntOrNull() ?: 0

            if (idUsuario == null || idUsuario <= 0) {
                Toast.makeText(
                    this,
                    "No se encontró el usuario que inició sesión. Cierra sesión y vuelve a entrar.",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            if (clienteId <= 0) {
                Toast.makeText(this, "Debes ingresar un ID de cliente válido.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (carrito.isEmpty()) {
                Toast.makeText(this, "Agrega al menos un producto al carrito.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val total = carrito.sumOf { it.precioUnitario * it.cantidad }
            val metodoSeleccionado = spFormaPago.selectedItem.toString()
            val api = RetrofitClient.create(this)
            val fechaHoy = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

            btnFinalizar.isEnabled = false
            btnFinalizar.text = "Guardando venta..."

            lifecycleScope.launch {
                try {
                    val resVenta = api.crearVenta(
                        VentaLaravelRequest(
                            fecha_venta = fechaHoy,
                            id_usuario = idUsuario,
                            id_cliente = clienteId,
                            estado = "Confirmada"
                        )
                    ).awaitResponse()

                    if (!resVenta.isSuccessful || resVenta.body()?.venta == null) {
                        val err = resVenta.errorBody()?.string() ?: "Error ${resVenta.code()}"
                        Toast.makeText(this@ConfirmarVentaActivity, "Error creando venta: $err", Toast.LENGTH_LONG).show()
                        return@launch
                    }

                    val idVentaCreada = resVenta.body()!!.venta!!.id_venta

                    for (item in carrito) {
                        api.crearDetalleVenta(
                            DetalleVentaLaravelRequest(
                                id_venta = idVentaCreada,
                                id_producto = item.idProducto,
                                cantidad = item.cantidad,
                                precio_unitario = item.precioUnitario
                            )
                        ).awaitResponse()
                    }

                    carrito.clear()
                    Toast.makeText(
                        this@ConfirmarVentaActivity,
                        "✅ Venta #$idVentaCreada registrada",
                        Toast.LENGTH_SHORT
                    ).show()

                    val destino = when (metodoSeleccionado) {
                        "Efectivo" -> EfectivoActivity::class.java
                        "Tarjeta Crédito" -> TarjetaCreditoActivity::class.java
                        "Tarjeta Débito" -> TarjetaDebitoActivity::class.java
                        "Plataformas" -> PlataformasActivity::class.java
                        else -> ConfirmacionBancoActivity::class.java
                    }

                    val intentPago = Intent(this@ConfirmarVentaActivity, destino).apply {
                        putExtra("id_venta", idVentaCreada)
                        putExtra("total", total)
                    }
                    startActivity(intentPago)
                    finish()
                } catch (e: Exception) {
                    Toast.makeText(this@ConfirmarVentaActivity, "Error de red: ${e.message}", Toast.LENGTH_LONG).show()
                } finally {
                    btnFinalizar.isEnabled = true
                    btnFinalizar.text = "CONFIRMAR VENTA Y CONTINUAR AL PAGO"
                }
            }
        }
    }
}