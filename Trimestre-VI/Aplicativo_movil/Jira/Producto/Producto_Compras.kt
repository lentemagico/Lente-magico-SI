package com.example.lentemagicocompras.data.model

import com.google.gson.annotations.SerializedName

// Solo lo necesario para elegir el producto en la compra
data class Producto_Compras(
    @SerializedName("id_producto") val id: Int,
    val nombre: String = ""
)