package com.example.lentemagico

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

// Laravel responde 404 cuando una tabla está vacía: lo tratamos como lista vacía
suspend fun lista(llamada: suspend () -> JsonElement): List<JsonObject> {
    return try {
        val e = llamada()
        if (e.isJsonArray) e.asJsonArray.map { it.asJsonObject } else emptyList()
    } catch (e: HttpException) {
        if (e.code() == 404) emptyList() else throw e
    }
}

fun JsonObject.texto(clave: String): String? =
    if (has(clave) && !get(clave).isJsonNull) get(clave).asString else null

fun idDe(e: JsonElement): String? {
    if (!e.isJsonObject) return null
    val o = e.asJsonObject
    if (o.has("id") && !o.get("id").isJsonNull) return o.get("id").asString
    for ((_, v) in o.entrySet()) idDe(v)?.let { return it }
    return null
}

fun mensajeError(e: Exception): String = when (e) {
    is HttpException -> try {
        val json = JSONObject(e.response()?.errorBody()?.string() ?: "")
        val errores = json.optJSONObject("errors")
        if (errores != null && errores.keys().hasNext()) {
            val k = errores.keys().next()
            errores.getJSONArray(k).getString(0)
        } else json.optString("message", "").ifBlank { "Error del servidor (${e.code()})" }
    } catch (_: Exception) {
        "Error del servidor (${e.code()})"
    }
    is IOException -> "Sin conexión con el servidor"
    else -> e.message ?: "Error inesperado"
}