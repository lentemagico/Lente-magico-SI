package com.example.lente_magico_si_bodega.data.model

data class Producto(
    val id: String? = null,          // id_producto (null = producto nuevo)
    val codigo: String = "",         // codigo_producto
    val nombre: String,
    val idCategoria: Int? = null,
    val categoria: String = "-",     // nombre de la categoría (se une con cat_producto)
    val precio: Double,              // precio_venta
    val stock: Int,                  // stock_actual
    val stockMinimo: Int,
    // Campos que tu Laravel exige al guardar. Se conservan al editar.
    val descripcion: String = "",
    val estado: String = "Activo",
    val fechaCreacion: String = ""
)

data class Categoria(
    val id: Int,
    val nombre: String
)