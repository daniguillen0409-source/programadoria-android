package com.programadoria.remoto

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val almacen = AlmacenamientoSeguro(applicationContext)
        setContent {
            MaterialTheme {
                Surface { Aplicacion(almacen) }
            }
        }
    }
}

/** Navegación mínima: vincular → tablero → rescate de una tarea bloqueada. */
@Composable
fun Aplicacion(almacen: AlmacenamientoSeguro) {
    var vinculado by remember { mutableStateOf(almacen.vinculado) }
    var tareaDeRescate by remember { mutableStateOf<Int?>(null) }

    if (!vinculado) {
        PantallaVincular(almacen) { vinculado = true }
        return
    }
    val api = remember(almacen.url, almacen.token) { ClienteApi(almacen.url, almacen.token) }
    val tarea = tareaDeRescate
    if (tarea != null) {
        PantallaRescate(api, tarea) { tareaDeRescate = null }
    } else {
        PantallaTablero(
            api = api,
            alRescatar = { tareaDeRescate = it },
            alDesvincular = {
                almacen.olvidar()
                vinculado = false
            },
        )
    }
}
