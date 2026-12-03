package com.example.lentemagico_caja

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.lentemagico_caja.data.remote.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ConfirmacionBancoActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_confirmacion_banco)

        val idVenta = intent.getIntExtra("id_venta", 0)
        val totalVenta = intent.getDoubleExtra("total", 0.0)

        val tvInfo = findViewById<TextView>(R.id.tvVentaInfoBanco)
        val spBanco = findViewById<Spinner>(R.id.spBanco)
        val etOtroBanco = findViewById<EditText>(R.id.etOtroBanco)
        val etMonto = findViewById<EditText>(R.id.etMontoBanco)
        val cbFactura = findViewById<CheckBox>(R.id.cbFacturaBanco)
        val btnConfirmar = findViewById<Button>(R.id.btnConfirmarBanco)

        tvInfo.text = "Venta #$idVenta  |  Total: $${String.format("%,.0f", totalVenta)}"
        etMonto.setText(totalVenta.toString())

        val bancos = listOf(
            "Selecciona un banco",
            "Bancolombia",
            "Banco de Bogotá",
            "Davivienda",
            "BBVA",
            "Banco de Occidente",
            "Banco Popular",
            "Banco AV Villas",
            "Banco Caja Social",
            "Scotiabank Colpatria",
            "Otro banco"
        )
        spBanco.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, bancos)

        spBanco.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                etOtroBanco.visibility = if (bancos[position] == "Otro banco") View.VISIBLE else View.GONE
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnConfirmar.setOnClickListener {
            val seleccion = spBanco.selectedItem.toString()
            if (seleccion == "Selecciona un banco") {
                Toast.makeText(this, "Por favor selecciona un banco", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val nombreBanco = if (seleccion == "Otro banco") etOtroBanco.text.toString().trim() else seleccion
            if (nombreBanco.isEmpty()) {
                Toast.makeText(this, "Escribe el nombre del banco", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val monto = etMonto.text.toString().toDoubleOrNull() ?: 0.0
            if (monto < totalVenta) {
                Toast.makeText(this, "El monto debe ser igual o mayor al total de la venta", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnConfirmar.isEnabled = false
            val fechaHoy = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val api = RetrofitClient.create(this)

            val request = PagoLaravelRequest(
                id_venta = idVenta,
                fecha_pago = fechaHoy,
                monto = monto,
                metodo_pago = nombreBanco,
                monto_recibido = monto,
                cambio = monto - totalVenta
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

                        val msg = "Pago confirmado" + (if (cbFactura.isChecked) " | Factura: $numFactura" else "")
                        Toast.makeText(this@ConfirmacionBancoActivity, msg, Toast.LENGTH_LONG).show()
                        val i = Intent(this@ConfirmacionBancoActivity, MenuActivity::class.java)
                        i.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                        startActivity(i)
                    } else {
                        Toast.makeText(this@ConfirmacionBancoActivity, "Error (${response.code()})", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<PagoLaravelResponse>, t: Throwable) {
                    btnConfirmar.isEnabled = true
                    Toast.makeText(this@ConfirmacionBancoActivity, "Sin conexión: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }
}