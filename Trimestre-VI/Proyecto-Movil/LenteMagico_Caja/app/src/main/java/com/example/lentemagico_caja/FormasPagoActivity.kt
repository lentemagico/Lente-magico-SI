package com.example.lentemagico_caja

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.lentemagico_caja.data.remote.PagoLaravelDto
import com.example.lentemagico_caja.data.remote.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class FormasPagoActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_formas_pago)

        val lvFormasPago = findViewById<ListView>(R.id.lvFormasPago)
        val tvTotalGeneral = findViewById<TextView>(R.id.tvTotalGeneralPagos)

        RetrofitClient.create(this).getPagos()
            .enqueue(object : Callback<List<PagoLaravelDto>> {
                override fun onResponse(
                    call: Call<List<PagoLaravelDto>>,
                    response: Response<List<PagoLaravelDto>>
                ) {
                    if (response.isSuccessful && response.body() != null) {
                        val pagos = response.body()!!
                        val totalGeneral = pagos.sumOf { it.monto }
                        tvTotalGeneral.text = "Total general: $${String.format("%,.0f", totalGeneral)}"

                        val agrupado = pagos.groupBy { it.metodo_pago ?: "Otro" }
                        val filas = agrupado.map { (metodo, lista) ->
                            val suma = lista.sumOf { it.monto }
                            "$metodo | Pagos: ${lista.size} | Recaudado: $${String.format("%,.0f", suma)}"
                        }
                        lvFormasPago.adapter = ArrayAdapter(
                            this@FormasPagoActivity,
                            android.R.layout.simple_list_item_1,
                            filas
                        )
                    } else if (response.code() == 404) {
                        tvTotalGeneral.text = "Total general: $0"
                    } else {
                        Toast.makeText(this@FormasPagoActivity, "Error al cargar formas de pago", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<List<PagoLaravelDto>>, t: Throwable) {
                    Toast.makeText(this@FormasPagoActivity, "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }
}