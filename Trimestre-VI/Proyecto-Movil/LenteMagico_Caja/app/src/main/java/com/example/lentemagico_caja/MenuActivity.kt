package com.example.lentemagico_caja

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class MenuActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_menu)

        findViewById<Button>(R.id.btnModuloClientes).setOnClickListener {
            startActivity(Intent(this, ClientesActivity::class.java))
        }

        findViewById<Button>(R.id.btnModuloConsultas).setOnClickListener {
            startActivity(Intent(this, AgendarConsultaActivity::class.java))
        }

        findViewById<Button>(R.id.btnModuloVentas).setOnClickListener {
            startActivity(Intent(this, RegistrarServicioActivity::class.java))
        }

        findViewById<Button>(R.id.btnFormasPago).setOnClickListener {
            startActivity(Intent(this, FormasPagoActivity::class.java))
        }

        findViewById<Button>(R.id.btnReportesVentas).setOnClickListener {
            startActivity(Intent(this, VisualizarVentaActivity::class.java))
        }

        findViewById<Button>(R.id.btnProductosVendidos).setOnClickListener {
            startActivity(Intent(this, VisualizarProductoVendidoActivity::class.java))
        }

        findViewById<Button>(R.id.btnCantidadVendidos).setOnClickListener {
            startActivity(Intent(this, CantidadProductosVendidosActivity::class.java))
        }

        findViewById<Button>(R.id.btnCerrarSesion).setOnClickListener {
            finish()
        }
    }
}