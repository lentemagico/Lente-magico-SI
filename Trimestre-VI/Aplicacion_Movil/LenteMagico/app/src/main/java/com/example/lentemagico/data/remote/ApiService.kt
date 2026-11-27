package com.example.lentemagico.data.remote

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import retrofit2.HttpException
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import java.io.IOException

data class LoginRequest(val correo: String, val contrasenia: String)

data class AutorizacionDto(val id: String, val nombre: String?)

data class UserDto(
    val id: String,
    val correo: String?,
    val autorizacion: List<AutorizacionDto>?
)

data class LoginData(
    val user: UserDto,
    val token: String,
    val token_type: String?,
    val expires_in: Long?
)

data class LoginResponse(val success: Boolean, val data: LoginData?)

data class MeData(val user: UserDto)

data class MeResponse(val success: Boolean, val data: MeData?)

interface ApiService {

    @POST("login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @GET("me")
    suspend fun me(): MeResponse

    @POST("logout")
    suspend fun logout()

    // ---- Listas ----
    @GET("usuario") suspend fun getUsuarios(): JsonElement
    @GET("datos_personales") suspend fun getDatosPersonales(): JsonElement
    @GET("tipo_documento") suspend fun getTiposDocumento(): JsonElement
    @GET("autorizacion_usuario") suspend fun getAutorizacionUsuario(): JsonElement
    @GET("autorizacion") suspend fun getAutorizaciones(): JsonElement

    // ---- Crear ----
    @POST("datos_personales")
    suspend fun crearDatosPersonales(@Body body: JsonObject): JsonElement

    @POST("usuario")
    suspend fun crearUsuario(@Body body: JsonObject): JsonElement

    // ---- Editar ----
    @PUT("datos_personales/{id}")
    suspend fun editarDatosPersonales(@Path("id") id: String, @Body body: JsonObject): JsonElement

    @PUT("usuario/{id}")
    suspend fun editarUsuario(@Path("id") id: String, @Body body: JsonObject): JsonElement

    // ---- Eliminar ----
    @DELETE("usuario/{id}")
    suspend fun eliminarUsuario(@Path("id") id: String): JsonElement

    @DELETE("datos_personales/{id}")
    suspend fun eliminarDatosPersonales(@Path("id") id: String): JsonElement

    @GET("log_errores")
    suspend fun getLogErrores(): JsonElement

    @POST("autorizacion")
    suspend fun crearAutorizacion(@Body body: JsonObject): JsonElement

    @PUT("autorizacion/{id}")
    suspend fun editarAutorizacion(@Path("id") id: String, @Body body: JsonObject): JsonElement

    @DELETE("autorizacion/{id}")
    suspend fun eliminarAutorizacion(@Path("id") id: String): JsonElement

    // =====================  MÓDULO OPTÓMETRA  =====================
    @GET("cliente") suspend fun getClientes(): JsonElement
    @GET("agenda_consulta") suspend fun getAgendas(): JsonElement

    @GET("historia_clinica") suspend fun getHistorias(): JsonElement
    @POST("historia_clinica") suspend fun crearHistoria(@Body body: JsonObject): JsonElement

    @POST("antecedentes") suspend fun crearAntecedente(@Body body: JsonObject): JsonElement

    @GET("consulta") suspend fun getConsultas(): JsonElement
    @POST("consulta") suspend fun crearConsulta(@Body body: JsonObject): JsonElement

    @GET("formula_optica") suspend fun getFormulas(): JsonElement
    @POST("formula_optica") suspend fun crearFormula(@Body body: JsonObject): JsonElement
}

// ============ Ayudas del módulo optómetra (los nombres de campos = columnas de la BD) ============

// Para mostrar en pantalla: cliente + datos_personales + historia_clínica ya unidos.
data class Paciente(val id_cliente: Int, val nombre: String, val documento: String, val id_historia: Int?)

fun JsonObject.int(k: String): Int? =
    try { get(k)?.takeIf { !it.isJsonNull }?.asInt } catch (e: Exception) { null }

fun JsonObject.str(k: String): String? =
    try { get(k)?.takeIf { !it.isJsonNull }?.asString } catch (e: Exception) { null }

// Laravel responde 404 cuando una lista está vacía: aquí eso NO es un error.
suspend fun listaDe(llamada: suspend () -> JsonElement): List<JsonObject> =
    try {
        val r = llamada()
        if (r.isJsonArray) r.asJsonArray.filter { it.isJsonObject }.map { it.asJsonObject } else emptyList()
    } catch (e: HttpException) {
        if (e.code() == 404) emptyList() else throw e
    }

// Texto de error listo para mostrar al usuario.
fun Throwable.mensaje(): String = when (this) {
    is HttpException ->
        if (code() == 401) "Tu sesión expiró. Inicia sesión de nuevo."
        else try {
            val o = JsonParser.parseString(response()?.errorBody()?.string().orEmpty()).asJsonObject
            val msg = o.get("message")?.asString ?: "Error ${code()}"
            val detalle = o.getAsJsonObject("errors")?.entrySet()
                ?.joinToString("\n") { e -> e.value.asJsonArray.joinToString { it.asString } }
            if (detalle.isNullOrBlank()) msg else "$msg\n$detalle"
        } catch (x: Exception) {
            "Error ${code()} del servidor."
        }
    is IOException -> "No se pudo conectar con el servidor."
    else -> message ?: "Ocurrió un error inesperado."
}

suspend fun ApiService.pacientes(): List<Paciente> {
    val datos = listaDe { getDatosPersonales() }.associateBy { it.int("id") }
    val historias = listaDe { getHistorias() }.associateBy { it.int("id_cliente") }
    return listaDe { getClientes() }.mapNotNull { c ->
        val id = c.int("id_cliente") ?: return@mapNotNull null
        val d = datos[c.int("id_datos_personales")]
        val nombre = listOfNotNull(
            d?.str("primer_nombre"), d?.str("segundo_nombre"),
            d?.str("primer_apellido"), d?.str("segundo_apellido")
        ).joinToString(" ").ifBlank { "Cliente #$id" }
        Paciente(id, nombre, d?.str("numero_documento").orEmpty(), historias[id]?.int("id_historia"))
    }
}

// Consultas que aún no tienen fórmula (formula_optica.id_consulta es UNIQUE).
suspend fun ApiService.consultasSinFormula(): List<JsonObject> {
    val conFormula = listaDe { getFormulas() }.mapNotNull { it.int("id_consulta") }.toSet()
    return listaDe { getConsultas() }.filter { it.int("id_consulta") !in conFormula }

}
interface RecuperarApi {
    @POST("recuperar")
    suspend fun solicitar(@Body body: JsonObject): JsonElement

    @POST("cambiar-contrasena")
    suspend fun cambiar(@Body body: JsonObject): JsonElement
}