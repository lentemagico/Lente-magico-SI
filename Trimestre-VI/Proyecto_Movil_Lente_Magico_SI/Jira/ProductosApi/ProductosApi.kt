package com.example.lente_magico_si_bodega.data.remote

import com.google.gson.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// Campos de la tabla `producto` (ProductosModelo de tu Laravel)
data class ProductoDto(
    val id_producto: String?,
    val id_categoria: Int?,
    val codigo_producto: String?,
    val nombre: String?,
    val descripcion: String?,
    val precio_venta: Double?,
    val estado: String?,
    val fecha_creacion: String?,
    val stock_actual: Int?,
    val stock_minimo: Int?
)

// Campos de la tabla `cat_producto` (CategoriasModelo)
data class CategoriaDto(
    val id_categoria: Int?,
    val nombre_categoria: String?,
    val descripcion: String?,
    val estado: String?
)

// Tu ProductosControlador exige TODOS estos campos tanto en POST como en PUT
data class ProductoRequest(
    val id_producto: Int,
    val id_categoria: Int,
    val codigo_producto: String,
    val nombre: String,
    val descripcion: String,
    val precio_venta: Double,
    val estado: String,
    val fecha_creacion: String,
    val stock_actual: Int,
    val stock_minimo: Int
)

interface ProductosApi {

    @GET("producto")
    suspend fun productos(): JsonElement

    @GET("cat_producto")
    suspend fun categorias(): JsonElement

    @POST("producto")
    suspend fun crear(@Body body: ProductoRequest): Response<Unit>

    @PUT("producto/{id}")
    suspend fun actualizar(@Path("id") id: String, @Body body: ProductoRequest): Response<Unit>

    @DELETE("producto/{id}")
    suspend fun eliminar(@Path("id") id: String): Response<Unit>
}