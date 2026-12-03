package com.example.lentemagico_caja

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class PrecioCadaProductoActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_precio_cada_producto)

        val clienteId = intent.getIntExtra("cliente_id", 0)
        val productoId = intent.getIntExtra("producto_id", 0)
        val nombre = intent.getStringExtra("producto_nombre") ?: "Servicio"
        val precioUnitario = intent.getDoubleExtra("precio_unitario", 0.0)
        val cantidad = intent.getIntExtra("cantidad", 1)

        val tvDetalle = findViewById<TextView>(R.id.tvDetalleProducto)
        val tvPrecioUnit = findViewById<TextView>(R.id.tvPrecioUnitario)
        val tvSubtotal = findViewById<TextView>(R.id.tvSubtotal)
        val btnConfirmar = findViewById<Button>(R.id.btnIrConfirmarVenta)

        tvDetalle.text = "Ítem: $nombre (x$cantidad)"
        tvPrecioUnit.text = "Precio unitario: $$precioUnitario"

        var totalCalculado = precioUnitario * cantidad
        tvSubtotal.text = "Total a pagar: $$totalCalculado"


        btnConfirmar.setOnClickListener {
            val intent = Intent(this, ConfirmarVentaActivity::class.java).apply {
                putExtra("cliente_id", clienteId)
                putExtra("producto_id", productoId)
                putExtra("producto_nombre", nombre)
                putExtra("precio_unitario", precioUnitario)
                putExtra("cantidad", cantidad)
                putExtra("total", totalCalculado)
            }
            startActivity(intent)
        }
    }
}