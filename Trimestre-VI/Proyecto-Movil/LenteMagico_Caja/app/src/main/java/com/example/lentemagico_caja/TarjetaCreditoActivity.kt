package com.example.lentemagico_caja

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.lentemagico_caja.data.remote.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TarjetaCreditoActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tarjeta_credito)

        val idVenta = intent.getIntExtra("id_venta", 0)
        val totalVenta = intent.getDoubleExtra("total", 0.0)

        val tvInfo = findViewById<TextView>(R.id.tvVentaInfoCredito)
        val spCuotas = findViewById<Spinner>(R.id.spCuotasCredito)
        val cbFactura = findViewById<CheckBox>(R.id.cbFacturaCredito)
        val btnConfirmar = findViewById<Button>(R.id.btnConfirmarCredito)

        tvInfo.text = "Venta #$idVenta  |  Total: $${String.format("%,.0f", totalVenta)}"

        val cuotasValores = listOf(1, 3, 6, 12, 18, 24)
        val cuotasLabels = cuotasValores.map { if (it == 1) "1 cuota" else "$it cuotas" }
        spCuotas.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, cuotasLabels)

        btnConfirmar.setOnClickListener {
            btnConfirmar.isEnabled = false
            val cuotasElegidas = cuotasValores[spCuotas.selectedItemPosition]
            val fechaHoy = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val api = RetrofitClient.create(this)

            val request = PagoLaravelRequest(
                id_venta = idVenta,
                fecha_pago = fechaHoy,
                monto = totalVenta,
                metodo_pago = "Tarjeta Crédito ($cuotasElegidas cuotas)",
                monto_recibido = totalVenta,
                cambio = 0.0
            )

            api.registrarPago(request).enqueue(object : Callback<PagoLaravelResponse> {
                override fun onResponse(call: Call<PagoLaravelResponse>, response: Response<PagoLaravelResponse>) {
                    btnConfirmar.isEnabled = true
                    if (response.isSuccessful && response.body() != null) {
                        val idPago = response.body()!!.pago?.id_pagos ?: 0
                        val numFactura = "FAC-${System.currentTimeMillis().toString().takeLast(6)}"

                        if (cbFactura.isChecked && idPago > 0) {
                            api.crearFactura(
                                FacturaLaravelRequest(
                                    fecha_emision = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
                                    id_pago = idPago,
                                    num_factura = numFactura
                                )
                            ).enqueue(object : Callback<FacturaLaravelResponse> {
                                override fun onResponse(c: Call<FacturaLaravelResponse>, r: Response<FacturaLaravelResponse>) {}
                                override fun onFailure(c: Call<FacturaLaravelResponse>, t: Throwable) {}
                            })
                        }

                        val msg = "Cobro aprobado" + (if (cbFactura.isChecked) " | Factura: $numFactura" else "")
                        Toast.makeText(this@TarjetaCreditoActivity, msg, Toast.LENGTH_LONG).show()
                        val i = Intent(this@TarjetaCreditoActivity, MenuActivity::class.java)
                        i.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                        startActivity(i)
                    } else {
                        Toast.makeText(this@TarjetaCreditoActivity, "Error (${response.code()})", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<PagoLaravelResponse>, t: Throwable) {
                    btnConfirmar.isEnabled = true
                    Toast.makeText(this@TarjetaCreditoActivity, "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }
}