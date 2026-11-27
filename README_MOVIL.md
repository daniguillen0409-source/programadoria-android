# ProgramadorIA Remoto — control desde el móvil

Controle sus obras desde Android: ver el avance, pausar/continuar, responder consultas y
editar el código de una tarea bloqueada («Guardar y Continuar Obra»).

## 1. En el PC
1. Instale las dependencias (`pip install -r requirements.txt`: fastapi, uvicorn, qrcode).
2. **Herramientas → Móvil y remoto → Control Remoto Móvil (API)** → active la API (puerto 8765).
3. Copie los **datos de vinculación** (URL + token) o escanee el QR.

## 2. Red: Tailscale (recomendado)
Para controlar el PC fuera de casa sin abrir puertos del router:
1. Instale **Tailscale** en el PC y en el móvil, con la misma cuenta.
2. En el móvil use la IP de Tailscale del PC (`100.x.y.z`): `http://100.x.y.z:8765`.
   El tráfico va cifrado por WireGuard, por eso la app admite HTTP.
3. En la misma wifi basta con la IP local que muestra el diálogo.

## 3. Avisos al teléfono: ntfy
1. Instale la app **ntfy** y suscríbase al canal que muestra el diálogo (p. ej. `programadoria-ab12cd34`).
2. Pulse **Probar notificación en teléfono** en el PC.
3. Recibirá avisos de bloqueos (prioridad alta) y de obras terminadas.

## 4. Obtener el APK con GitHub Actions
1. Suba el proyecto a GitHub (rama `main`).
2. Pestaña **Actions → Compilar APK ProgramadorIA Remoto → Run workflow** (o haga push a `android_remoto/`).
3. Al terminar, descargue el artefacto **ProgramadorIA-Remoto** (`ProgramadorIA-Remoto.apk`) e instálelo
   (permita «orígenes desconocidos»). Es un APK *debug*, válido para uso personal.

Compilar localmente: abra `android_remoto/` en Android Studio, o ejecute `gradle assembleDebug`.

## 5. Seguridad
- El token es la única credencial: no lo comparta. Se guarda cifrado en el móvil (EncryptedSharedPreferences).
- Use siempre Tailscale o una red de confianza; no exponga el puerto 8765 a Internet.
- «Desvincular» borra URL y token del móvil. Genere un token nuevo en el PC para invalidar el anterior.
