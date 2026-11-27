package com.programadoria.remoto

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Rescate remoto de una tarea bloqueada: muestra el motivo y el código implicado,
 * permite editarlo y reanudar la obra desde el teléfono.
 */
@Composable
fun PantallaRescate(api: ClienteApi, tareaId: Int, alVolver: () -> Unit) {
    var rescate by remember { mutableStateOf<RescateMovil?>(null) }
    var actual by remember { mutableStateOf(0) }
    var texto by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf("Cargando…") }
    var guardando by remember { mutableStateOf(false) }
    val alcance = rememberCoroutineScope()

    LaunchedEffect(tareaId) {
        val r = withContext(Dispatchers.IO) { runCatching { api.archivosDeTarea(tareaId) } }
        r.onSuccess {
            rescate = it
            texto = it.archivos.firstOrNull()?.contenido.orEmpty()
            mensaje = if (it.archivos.isEmpty()) "No hay archivos asociados a esta tarea." else ""
        }.onFailure { mensaje = "No se pudo cargar: ${it.message}" }
    }

    fun guardar(continuar: Boolean) {
        val archivo = rescate?.archivos?.getOrNull(actual) ?: return
        guardando = true
        alcance.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching { api.guardarArchivo(tareaId, archivo.ruta, texto, continuar) }
            }
            guardando = false
            r.onSuccess { if (continuar) alVolver() else mensaje = "Guardado en el PC." }
                .onFailure { mensaje = "No se pudo guardar: ${it.message}" }
        }
    }

    Column(
        Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Rescate de tarea", style = MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick = alVolver) { Text("Volver") }
        }
        rescate?.let { r ->
            Text(r.titulo, style = MaterialTheme.typography.titleMedium)
            Text(r.motivo, style = MaterialTheme.typography.bodySmall)
            r.archivos.forEachIndexed { i, a ->
                OutlinedButton(onClick = { actual = i; texto = a.contenido }) {
                    Text("${a.ruta} (línea ${a.lineaError})")
                }
            }
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                modifier = Modifier.fillMaxWidth().height(360.dp),
                textStyle = TextStyle(fontFamily = FontFamily.Monospace),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(enabled = !guardando, onClick = { guardar(false) }) { Text("Guardar") }
                Button(enabled = !guardando, onClick = { guardar(true) }) { Text("Guardar y Continuar Obra") }
            }
        }
        if (mensaje.isNotBlank()) Text(mensaje)
    }
}
