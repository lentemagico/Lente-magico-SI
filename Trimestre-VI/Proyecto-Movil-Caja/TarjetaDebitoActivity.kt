package com.example.lentemagico_caja

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.lentemagico_caja.data.remote.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TarjetaDebitoActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tarjeta_debito)

        val idVenta = intent.getIntExtra("id_venta", 0)
        val totalVenta = intent.getDoubleExtra("total", 0.0)

        val tvInfo = findViewById<TextView>(R.id.tvVentaInfoDebito)
        val btnConfirmar = findViewById<Button>(R.id.btnConfirmarDebito)

        tvInfo.text = "Venta #$idVenta  |  Total: $${String.format("%,.0f", totalVenta)}"

        btnConfirmar.setOnClickListener {
            btnConfirmar.isEnabled = false
            val fechaHoy = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

            val request = PagoLaravelRequest(
                id_venta = idVenta,
                fecha_pago = fechaHoy,
                monto = totalVenta,
                metodo_pago = "Tarjeta Débito",
                monto_recibido = totalVenta,
                cambio = 0.0
            )

            RetrofitClient.create(this).registrarPago(request)
                .enqueue(object : Callback<PagoLaravelResponse> {
                    override fun onResponse(call: Call<PagoLaravelResponse>, response: Response<PagoLaravelResponse>) {
                        btnConfirmar.isEnabled = true
                        if (response.isSuccessful && response.body() != null) {
                            Toast.makeText(
                                this@TarjetaDebitoActivity,
                                "Pago con débito confirmado",
                                Toast.LENGTH_LONG
                            ).show()
                            val i = Intent(this@TarjetaDebitoActivity, MenuActivity::class.java)
                            i.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                            startActivity(i)
                        } else {
                            Toast.makeText(this@TarjetaDebitoActivity, "Error (${response.code()})", Toast.LENGTH_SHORT).show()
                        }
                    }

                    override fun onFailure(call: Call<PagoLaravelResponse>, t: Throwable) {
                        btnConfirmar.isEnabled = true
                        Toast.makeText(this@TarjetaDebitoActivity, "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
                    }
                })
        }
    }
}