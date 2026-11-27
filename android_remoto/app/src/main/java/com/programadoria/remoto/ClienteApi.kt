package com.programadoria.remoto

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class ErrorApi(val codigo: Int, mensaje: String) : IOException(mensaje)

data class ProyectoMovil(
    val id: Int,
    val nombre: String,
    val estado: String,
    val porcentaje: Int,
    val aprobadas: Int,
    val total: Int,
    val costoUsd: Double,
    val consultasAbiertas: Int,
    val log: List<String>,
)

data class ConsultaMovil(
    val id: Int,
    val proyecto: String,
    val tareaId: Int,
    val tarea: String,
    val asunto: String,
    val cuerpo: String,
    val evidencia: String,
    val opciones: List<String>,
)

data class ArchivoMovil(val ruta: String, val contenido: String, val lineaError: Int)

data class RescateMovil(
    val tareaId: Int,
    val titulo: String,
    val motivo: String,
    val archivos: List<ArchivoMovil>,
    val otros: List<String>,
)

/** Cliente REST de la API del PC (`/api/movil/...`) con token Bearer. */
class ClienteApi(private val url: String, private val token: String) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    private val json = "application/json; charset=utf-8".toMediaType()

    private fun llamar(metodo: String, ruta: String, cuerpo: JSONObject? = null): JSONObject {
        val peticion = Request.Builder()
            .url("$url/api/movil$ruta")
            .header("Authorization", "Bearer $token")
            .method(metodo, cuerpo?.toString()?.toRequestBody(json))
            .build()
        http.newCall(peticion).execute().use { respuesta ->
            val texto = respuesta.body?.string().orEmpty()
            if (!respuesta.isSuccessful) {
                val mensaje = runCatching { JSONObject(texto).optString("error") }.getOrNull()
                throw ErrorApi(respuesta.code, mensaje?.takeIf { it.isNotBlank() } ?: "HTTP ${respuesta.code}")
            }
            return if (texto.isBlank()) JSONObject() else JSONObject(texto)
        }
    }

    fun estado(): List<ProyectoMovil> {
        val lista = llamar("GET", "/estado").getJSONArray("proyectos")
        return (0 until lista.length()).map { i ->
            val p = lista.getJSONObject(i)
            val progreso = p.getJSONObject("progreso")
            ProyectoMovil(
                id = p.getInt("id"),
                nombre = p.getString("nombre"),
                estado = p.getString("estado"),
                porcentaje = progreso.getInt("porcentaje"),
                aprobadas = progreso.getInt("aprobadas"),
                total = progreso.getInt("total"),
                costoUsd = p.optDouble("costo_usd", 0.0),
                consultasAbiertas = p.optInt("consultas_abiertas", 0),
                log = textos(p.optJSONArray("log")),
            )
        }
    }

    fun accion(proyectoId: Int, accion: String) {
        llamar("POST", "/proyectos/$proyectoId/accion", JSONObject().put("accion", accion))
    }

    fun consultas(): List<ConsultaMovil> {
        val lista = llamar("GET", "/consultas").getJSONArray("consultas")
        return (0 until lista.length()).map { i ->
            val c = lista.getJSONObject(i)
            ConsultaMovil(
                id = c.getInt("id"),
                proyecto = c.optString("proyecto"),
                tareaId = c.optInt("tarea_id", -1),
                tarea = c.optString("tarea"),
                asunto = c.optString("asunto"),
                cuerpo = c.optString("cuerpo"),
                evidencia = c.optString("evidencia"),
                opciones = textos(c.optJSONArray("opciones")),
            )
        }
    }

    fun responder(consultaId: Int, respuesta: String) {
        llamar("POST", "/consultas/$consultaId/responder", JSONObject().put("respuesta", respuesta))
    }

    fun archivosDeTarea(tareaId: Int, ruta: String = ""): RescateMovil {
        val sufijo = if (ruta.isBlank()) "" else "?ruta=" + java.net.URLEncoder.encode(ruta, "UTF-8")
        val r = llamar("GET", "/tareas/$tareaId/archivos$sufijo")
        val archivos = r.getJSONArray("archivos")
        return RescateMovil(
            tareaId = tareaId,
            titulo = r.optString("titulo"),
            motivo = r.optString("motivo"),
            archivos = (0 until archivos.length()).map { i ->
                val a = archivos.getJSONObject(i)
                ArchivoMovil(a.getString("ruta"), a.optString("contenido"), a.optInt("linea_error", 1))
            },
            otros = textos(r.optJSONArray("otros")),
        )
    }

    /** `guardarYContinuar` = true: aplica el cambio y reanuda la obra con la tarea siguiente. */
    fun guardarArchivo(tareaId: Int, ruta: String, contenido: String, guardarYContinuar: Boolean) {
        llamar(
            "PUT", "/tareas/$tareaId/archivo",
            JSONObject().put("ruta", ruta).put("contenido", contenido).put("guardar_y_continuar", guardarYContinuar),
        )
    }

    private fun textos(a: JSONArray?): List<String> =
        if (a == null) emptyList() else (0 until a.length()).map { a.optString(it) }
}
