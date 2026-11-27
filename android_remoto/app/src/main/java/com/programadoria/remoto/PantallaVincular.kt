package com.programadoria.remoto

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Vincula el teléfono con el PC. Acepta el texto de vinculación completo
 * ({"url": ..., "token": ...} del diálogo del PC) o la URL y el token por separado.
 */
@Composable
fun PantallaVincular(almacen: AlmacenamientoSeguro, alVincular: () -> Unit) {
    var url by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var pegado by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf("") }
    var probando by remember { mutableStateOf(false) }
    val alcance = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Vincular con el PC", style = MaterialTheme.typography.headlineSmall)
        Text("En el PC: Herramientas → Móvil y remoto → Control Remoto Móvil (API). Copie los datos de vinculación.")
        OutlinedTextField(
            value = pegado,
            onValueChange = { texto ->
                pegado = texto
                runCatching { JSONObject(texto) }.getOrNull()?.let { j ->
                    if (j.has("url")) url = j.getString("url")
                    if (j.has("token")) token = j.getString("token")
                }
            },
            label = { Text("Datos de vinculación (JSON)") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = url, onValueChange = { url = it },
            label = { Text("URL (http://100.x.y.z:8765 con Tailscale)") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = token, onValueChange = { token = it },
            label = { Text("Token") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            enabled = !probando && url.isNotBlank() && token.isNotBlank(),
            onClick = {
                probando = true
                mensaje = "Probando la conexión…"
                alcance.launch {
                    val error = withContext(Dispatchers.IO) {
                        runCatching { ClienteApi(url.trim().trimEnd('/'), token.trim()).estado() }.exceptionOrNull()
                    }
                    probando = false
                    if (error == null) {
                        almacen.url = url
                        almacen.token = token
                        alVincular()
                    } else {
                        mensaje = if (error is ErrorApi && error.codigo == 401) "Token incorrecto."
                        else "No se pudo conectar: ${error.message}"
                    }
                }
            },
        ) { Text("Vincular") }
        if (mensaje.isNotBlank()) Text(mensaje)
    }
}
