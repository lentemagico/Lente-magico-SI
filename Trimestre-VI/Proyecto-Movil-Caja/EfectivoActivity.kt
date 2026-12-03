package com.example.lentemagico_caja

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.lentemagico_caja.data.remote.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EfectivoActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_efectivo)

        val idVenta = intent.getIntExtra("id_venta", 0)
        val totalVenta = intent.getDoubleExtra("total", 0.0)

        val tvInfo = findViewById<TextView>(R.id.tvVentaInfoEfectivo)
        val etRecibido = findViewById<EditText>(R.id.etMontoRecibido)
        val tvCambio = findViewById<TextView>(R.id.tvCambioEfectivo)
        val cbFactura = findViewById<CheckBox>(R.id.cbFacturaEfectivo)
        val btnConfirmar = findViewById<Button>(R.id.btnConfirmarEfectivo)

        tvInfo.text = "Venta #$idVenta  |  Total: $${String.format("%,.0f", totalVenta)}"

        etRecibido.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val recibido = s.toString().toDoubleOrNull() ?: 0.0
                val diff = recibido - totalVenta
                tvCambio.text = if (diff < 0) {
                    "Faltan: $${String.format("%,.0f", -diff)}"
                } else {
                    "Cambio: $${String.format("%,.0f", diff)}"
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        btnConfirmar.setOnClickListener {
            val recibido = etRecibido.text.toString().toDoubleOrNull() ?: 0.0
            if (recibido < totalVenta) {
                Toast.makeText(this, "El dinero recibido no es suficiente", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnConfirmar.isEnabled = false
            val cambioCalc = recibido - totalVenta
            val fechaHoy = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val api = RetrofitClient.create(this)

            val request = PagoLaravelRequest(
                id_venta = idVenta,
                fecha_pago = fechaHoy,
                monto = totalVenta,
                metodo_pago = "Efectivo",
                monto_recibido = recibido,
                cambio = cambioCalc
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

                        val msg = buildString {
                            append("Pago confirmado. Cambio: $${String.format("%,.0f", cambioCalc)}")
                            if (cbFactura.isChecked) append(" | Factura: $numFactura")
                        }
                        Toast.makeText(this@EfectivoActivity, msg, Toast.LENGTH_LONG).show()
                        val i = Intent(this@EfectivoActivity, MenuActivity::class.java)
                        i.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                        startActivity(i)
                    } else {
                        Toast.makeText(this@EfectivoActivity, "Error (${response.code()})", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<PagoLaravelResponse>, t: Throwable) {
                    btnConfirmar.isEnabled = true
                    Toast.makeText(this@EfectivoActivity, "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }
}