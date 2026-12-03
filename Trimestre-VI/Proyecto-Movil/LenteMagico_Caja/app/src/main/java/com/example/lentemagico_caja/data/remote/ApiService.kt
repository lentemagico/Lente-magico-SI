package com.example.lentemagico_caja.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.*

// ========================
// 1. AUTENTICACIÓN JWT (LARAVEL AuthController)
// ========================
data class LoginRequest(
    val correo: String,
    val contrasenia: String
)

data class AutorizacionLaravelDto(
    val id: Int,
    val nombre: String?
)

data class UserLaravelDto(
    val id: Int,
    val correo: String?,
    val autorizacion: List<AutorizacionLaravelDto>? = emptyList()
)

data class LoginDataDto(
    val user: UserLaravelDto?,
    val token: String?,
    val token_type: String?,
    val expires_in: Int?
)

data class LoginResponse(
    val success: Boolean = false,
    val message: String? = null,
    val data: LoginDataDto? = null
)

// ========================
// 2. TIPOS DE DOCUMENTO, DATOS PERSONALES Y CLIENTES
// ========================
data class TipoDocumentoDto(
    val id: Int,
    val sigla: String?,
    val nombre_documento: String?
)

data class DatosPersonalesDto(
    val id: Int = 0,
    val id_tipo_documento: Int = 1,
    val numero_documento: String? = null,
    val primer_nombre: String? = null,
    val segundo_nombre: String? = null,
    val primer_apellido: String? = null,
    val segundo_apellido: String? = null,
    val fecha_nacimiento: String? = null,
    val genero: String? = null,
    val correo: String? = null,
    val telefono: String? = null
)

data class DatosPersonalesRequest(
    val id_tipo_documento: Int,
    val numero_documento: String,
    val primer_nombre: String,
    val segundo_nombre: String,
    val primer_apellido: String,
    val segundo_apellido: String,
    val fecha_nacimiento: String,
    val genero: String,
    val correo: String,
    val telefono: String
)

data class DatosPersonalesStoreResponse(
    val message: String? = null,
    val datos_personales: DatosPersonalesDto? = null,
    val status: Int? = null
)

data class ClienteLaravelDto(
    val id_cliente: Int = 0,
    val fecha_registro: String? = null,
    val id_datos_personales: Int = 0
)

data class ClienteLaravelRequest(
    val fecha_registro: String,
    val id_datos_personales: Int
)

data class ClienteStoreResponse(
    val message: String? = null,
    val cliente: ClienteLaravelDto? = null,
    val status: Int? = null
)

// Modelo unificado para la UI de ClientesActivity
data class ClienteDto(
    val id_cliente: Int = 0,
    val id_datos_personales: Int = 0,
    val id_tipo_documento: Int = 1,
    val sigla: String? = null,
    val numero_documento: String? = null,
    val primer_nombre: String? = null,
    val segundo_nombre: String? = null,
    val primer_apellido: String? = null,
    val segundo_apellido: String? = null,
    val fecha_nacimiento: String? = null,
    val fecha_registro: String? = null,
    val genero: String? = null,
    val correo: String? = null,
    val telefono: String? = null
)

// ========================
// 3. AGENDA DE CONSULTAS (AgendaConsultaControlador)
// ========================
data class ConsultaDto(
    val id_agenda: Int = 0,
    val id_cliente: Int? = null,
    val fecha_hora: String? = null,
    val motivo: String? = null,
    val estado: String? = null,
    val primer_nombre: String? = null,
    val segundo_nombre: String? = null,
    val primer_apellido: String? = null,
    val segundo_apellido: String? = null,
    val numero_documento: String? = null
)

data class ConsultaRequest(
    val id_cliente: Int,
    val motivo: String,
    val fecha_hora: String,
    val estado: String
)

data class ConsultaLaravelResponse(
    val message: String? = null,
    val agenda_consulta: ConsultaDto? = null,
    val status: Int? = null
)

// ========================
// 4. PRODUCTOS, VENTAS, DETALLES, PAGOS Y FACTURAS
// ========================
data class ProductoServicio(
    @SerializedName(value = "id_producto", alternate = ["id"])
    val id: Int,
    val nombre: String,
    val precio: Double = 0.0,
    val precio_venta: Double? = null,
    val estado: String? = null,
    @SerializedName("stock_actual")
    val stockActual: Int = 0
) {
    val precioFinal: Double
        get() = precio_venta ?: precio
}

data class VentaLaravelRequest(
    val fecha_venta: String,
    val id_usuario: Int,
    val id_cliente: Int,
    val estado: String
)

data class VentaLaravelDto(
    val id_venta: Int = 0,
    val fecha_venta: String? = null,
    val id_usuario: Int = 0,
    val id_cliente: Int = 0,
    val estado: String? = null
)

data class VentaLaravelResponse(
    val message: String? = null,
    val venta: VentaLaravelDto? = null,
    val status: Int? = null
)

data class DetalleVentaLaravelRequest(
    val id_venta: Int,
    val id_producto: Int,
    val cantidad: Int,
    val precio_unitario: Double
)

data class DetalleVentaLaravelDto(
    val id_detalle: Int = 0,
    val id_venta: Int = 0,
    val id_producto: Int = 0,
    val cantidad: Int = 0,
    val precio_unitario: Double = 0.0
)

data class DetalleVentaLaravelResponse(
    val message: String? = null,
    val detalleVenta: DetalleVentaLaravelDto? = null,
    val status: Int? = null
)

data class PagoLaravelRequest(
    val id_venta: Int,
    val fecha_pago: String,
    val monto: Double,
    val metodo_pago: String,
    val monto_recibido: Double,
    val cambio: Double
)

data class PagoLaravelDto(
    val id_pagos: Int = 0,
    val id_venta: Int = 0,
    val fecha_pago: String? = null,
    val monto: Double = 0.0,
    val metodo_pago: String? = null,
    val monto_recibido: Double = 0.0,
    val cambio: Double = 0.0
)

data class PagoLaravelResponse(
    val message: String? = null,
    val pago: PagoLaravelDto? = null,
    val status: Int? = null
)

data class FacturaLaravelRequest(
    val fecha_emision: String,
    val id_pago: Int,
    val num_factura: String
)

data class FacturaLaravelResponse(
    val message: String? = null,
    val status: Int? = null
)

// ========================
// INTERFAZ RETROFIT PARA LARAVEL (/api/...)
// ========================
interface ApiService {

    // 1. Login y Sesión JWT
    @POST("api/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("api/logout")
    suspend fun logout(): Response<Unit>

    // 2. Tipos de Documento, Datos Personales y Clientes
    @GET("api/tipo_documento")
    suspend fun getTiposDocumento(): List<TipoDocumentoDto>

    @GET("api/datos_personales")
    suspend fun getDatosPersonales(): List<DatosPersonalesDto>

    @POST("api/datos_personales")
    suspend fun crearDatosPersonales(@Body request: DatosPersonalesRequest): DatosPersonalesStoreResponse

    @PUT("api/datos_personales/{id}")
    suspend fun actualizarDatosPersonales(
        @Path("id") id: Int,
        @Body request: DatosPersonalesRequest
    ): DatosPersonalesStoreResponse

    @GET("api/cliente")
    suspend fun getClientesLaravel(): List<ClienteLaravelDto>

    @POST("api/cliente")
    suspend fun crearClienteLaravel(@Body request: ClienteLaravelRequest): ClienteStoreResponse

    @PUT("api/cliente/{id}")
    suspend fun actualizarClienteLaravel(
        @Path("id") idCliente: Int,
        @Body request: ClienteLaravelRequest
    ): ClienteStoreResponse

    @DELETE("api/cliente/{id}")
    suspend fun eliminarCliente(@Path("id") idCliente: Int): Response<Unit>

    // 3. Agenda de Consultas
    @GET("api/agenda_consulta")
    suspend fun getConsultas(): List<ConsultaDto>

    @POST("api/agenda_consulta")
    suspend fun crearConsulta(@Body request: ConsultaRequest): ConsultaLaravelResponse

    @PUT("api/agenda_consulta/{id}")
    suspend fun actualizarConsulta(
        @Path("id") idAgenda: Int,
        @Body request: ConsultaRequest
    ): ConsultaLaravelResponse

    @DELETE("api/agenda_consulta/{id}")
    suspend fun eliminarConsulta(@Path("id") idAgenda: Int): Response<Unit>

    // 4. Productos, Ventas, Detalle de Venta, Pagos y Facturas
    @GET("api/producto")
    fun obtenerProductosYServicios(): Call<List<ProductoServicio>>

    @GET("api/venta")
    fun getHistorialVentas(): Call<List<VentaLaravelDto>>

    @POST("api/venta")
    fun crearVenta(@Body request: VentaLaravelRequest): Call<VentaLaravelResponse>

    @GET("api/detalle_venta")
    fun getDetallesVenta(): Call<List<DetalleVentaLaravelDto>>

    @POST("api/detalle_venta")
    fun crearDetalleVenta(@Body request: DetalleVentaLaravelRequest): Call<DetalleVentaLaravelResponse>

    @PUT("api/detalle_venta/{id}")
    fun actualizarDetalleVenta(
        @Path("id") idDetalle: Int,
        @Body request: DetalleVentaLaravelRequest
    ): Call<DetalleVentaLaravelResponse>

    @DELETE("api/detalle_venta/{id}")
    fun eliminarDetalleVenta(@Path("id") idDetalle: Int): Call<Void>

    @GET("api/pago")
    fun getPagos(): Call<List<PagoLaravelDto>>

    @POST("api/pago")
    fun registrarPago(@Body request: PagoLaravelRequest): Call<PagoLaravelResponse>

    @POST("api/factura")
    fun crearFactura(@Body request: FacturaLaravelRequest): Call<FacturaLaravelResponse>
}