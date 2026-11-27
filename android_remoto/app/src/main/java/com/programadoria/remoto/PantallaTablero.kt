package com.programadoria.remoto

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val INTERVALO_MS = 5000L

/** Tablero: cada obra con su avance, costo y botones; debajo, las consultas abiertas. */
@Composable
fun PantallaTablero(api: ClienteApi, alRescatar: (Int) -> Unit, alDesvincular: () -> Unit) {
    var proyectos by remember { mutableStateOf<List<ProyectoMovil>>(emptyList()) }
    var consultas by remember { mutableStateOf<List<ConsultaMovil>>(emptyList()) }
    var error by remember { mutableStateOf("") }
    val alcance = rememberCoroutineScope()

    suspend fun refrescar() {
        val resultado = withContext(Dispatchers.IO) {
            runCatching { api.estado() to api.consultas() }
        }
        resultado.onSuccess { (p, c) -> proyectos = p; consultas = c; error = "" }
            .onFailure { error = "Sin conexión con el PC: ${it.message}" }
    }

    LaunchedEffect(api) {
        while (true) {
            refrescar()
            delay(INTERVALO_MS)
        }
    }

    fun accion(id: Int, nombre: String) = alcance.launch {
        withContext(Dispatchers.IO) { runCatching { api.accion(id, nombre) } }
        refrescar()
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("ProgramadorIA Remoto", style = MaterialTheme.typography.titleLarge)
                OutlinedButton(onClick = alDesvincular) { Text("Desvincular") }
            }
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        }
        items(proyectos, key = { it.id }) { p ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(p.nombre, style = MaterialTheme.typography.titleMedium)
                    Text("${p.estado.replace('_', ' ')} · ${p.aprobadas}/${p.total} tareas · US$ ${"%.2f".format(p.costoUsd)}")
                    LinearProgressIndicator(progress = { p.porcentaje / 100f }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = { accion(p.id, "iniciar") }) { Text("Iniciar") }
                        OutlinedButton(onClick = { accion(p.id, "pausar") }) { Text("Pausar") }
                        OutlinedButton(onClick = { accion(p.id, "continuar") }) { Text("Continuar") }
                        OutlinedButton(onClick = { accion(p.id, "detener") }) { Text("Detener") }
                    }
                    p.log.takeLast(4).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        if (consultas.isNotEmpty()) {
            item { Text("Consultas abiertas (${consultas.size})", style = MaterialTheme.typography.titleMedium) }
        }
        items(consultas, key = { it.id }) { c ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(c.asunto, style = MaterialTheme.typography.titleSmall)
                    Text("${c.proyecto} · ${c.tarea}", style = MaterialTheme.typography.bodySmall)
                    Text(c.cuerpo.take(400))
                    c.opciones.forEach { opcion ->
                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                alcance.launch {
                                    withContext(Dispatchers.IO) { runCatching { api.responder(c.id, opcion) } }
                                    refrescar()
                                }
                            },
                        ) { Text(opcion) }
                    }
                    if (c.tareaId >= 0) {
                        Button(onClick = { alRescatar(c.tareaId) }) { Text("Abrir rescate / editar código") }
                    }
                }
            }
        }
    }
}
