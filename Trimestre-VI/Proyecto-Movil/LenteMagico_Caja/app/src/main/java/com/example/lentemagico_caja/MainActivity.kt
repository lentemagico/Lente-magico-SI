
package com.example.lentemagico_caja

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.lentemagico_caja.LoginActivity.LoginActivityC

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Abrir el login simulado de Caja
        startActivity(
            Intent(this, LoginActivityC::class.java)
        )

        finish()
    }
}
