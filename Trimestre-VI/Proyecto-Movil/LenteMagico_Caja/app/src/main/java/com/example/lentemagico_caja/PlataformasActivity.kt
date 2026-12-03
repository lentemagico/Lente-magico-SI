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

class PlataformasActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plataformas)

        val idVenta = intent.getIntExtra("id_venta", 0)
        val totalVenta = intent.getDoubleExtra("total", 0.0)

        val tvInfo = findViewById<TextView>(R.id.tvVentaInfoPlataforma)
        val spPlataforma = findViewById<Spinner>(R.id.spPlataforma)
        val etOtro = findViewById<EditText>(R.id.etOtraPlataforma)
        val etReferencia = findViewById<EditText>(R.id.etNumeroReferencia)
        val etValor = findViewById<EditText>(R.id.etValorPlataforma)
        val cbFactura = findViewById<CheckBox>(R.id.cbFacturaPlataforma)
        val btnConfirmar = findViewById<Button>(R.id.btnConfirmarPlataforma)

        tvInfo.text = "Venta #$idVenta  |  Total: $${String.format("%,.0f", totalVenta)}"
        etValor.setText(totalVenta.toString())

        val plataformas = listOf("Nequi", "Daviplata", "PSE", "Otros")
        spPlataforma.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, plataformas)

        spPlataforma.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                etOtro.visibility = if (plataformas[position] == "Otros") View.VISIBLE else View.GONE
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnConfirmar.setOnClickListener {
            val seleccion = spPlataforma.selectedItem.toString()
            val nombrePlataforma = if (seleccion == "Otros") etOtro.text.toString().trim() else seleccion
            val referencia = etReferencia.text.toString().trim()
            val valor = etValor.text.toString().toDoubleOrNull() ?: 0.0

            if (nombrePlataforma.isEmpty() || referencia.isEmpty()) {
                Toast.makeText(this, "Completa la plataforma y la referencia", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (valor != totalVenta) {
                Toast.makeText(this, "El valor debe ser igual al total de la venta", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnConfirmar.isEnabled = false
            val fechaHoy = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val api = RetrofitClient.create(this)

            val request = PagoLaravelRequest(
                id_venta = idVenta,
                fecha_pago = fechaHoy,
                monto = valor,
                metodo_pago = "$nombrePlataforma (Ref: $referencia)",
                monto_recibido = valor,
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

                        val msg = "Pago registrado" + (if (cbFactura.isChecked) " | Factura: $numFactura" else "")
                        Toast.makeText(this@PlataformasActivity, msg, Toast.LENGTH_LONG).show()
                        val i = Intent(this@PlataformasActivity, MenuActivity::class.java)
                        i.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                        startActivity(i)
                    } else {
                        Toast.makeText(this@PlataformasActivity, "Error (${response.code()})", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<PagoLaravelResponse>, t: Throwable) {
                    btnConfirmar.isEnabled = true
                    Toast.makeText(this@PlataformasActivity, "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }
}