package com.example.lente_magico_si_bodega

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.example.lente_magico_si_bodega.ui.navigation.ProductosNavGraph
import com.example.lente_magico_si_bodega.ui.theme.Lente_Magico_si_BodegaTheme
import com.example.lente_magico_si_bodega.viewmodel.ProductoViewModel
import com.example.lente_magico_si_bodega.viewmodel.ProductoViewModelFactory

class ProductosActivity : ComponentActivity() {

    private val vm: ProductoViewModel by viewModels { ProductoViewModelFactory(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Lente_Magico_si_BodegaTheme {
                ProductosNavGraph(vm = vm, onSalir = { finish() })
            }
        }
    }
}