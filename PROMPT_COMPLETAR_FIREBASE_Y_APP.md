# Prompt paso a paso: completar Firebase, pruebas, decisiones pendientes y verificación en móvil

> Uso: copia y pega este prompt completo en tu entorno de desarrollo (o síguelo fase por fase) para terminar al 100% la configuración de Firebase, destrabar las pruebas automatizadas, cerrar los pendientes arquitectónicos y preparar la compilación para probarla manualmente en un móvil real.
>
> **Regla de seguridad:** no pegues llaves privadas, tokens, cookies ni el contenido completo de `google-services.json` en commits, issues ni logs. `app/google-services.json` está ignorado en `.gitignore`.

---

## Contexto actual del repositorio (verificado)

- **Identidad Android** (`app/build.gradle.kts`):
  - `namespace = "com.example"`
  - `applicationId = "com.aistudio.applet.lpxvef"`
  - `minSdk = 24`, `targetSdk = 36`, `compileSdk = release(36) { minorApiLevel = 1 }`
- **Configuración de Firestore ya existente**:
  - `firebase.json` apunta a la base nombrada: `ai-studio-android-grafenos-bf5320cc-7524-4a66-be4e-e3c8ab841eec`
  - `app/src/main/res/values/firebase_applet_config.xml` declara el mismo `firestore_database_id`: `ai-studio-android-grafenos-bf5320cc-7524-4a66-be4e-e3c8ab841eec`
  - Existen en raíz: `firestore.rules`, `firestore.indexes.json`, `firestore.test.js`, `firebase-blueprint.json`, `package.json` (`@firebase/rules-unit-testing`, `firebase`).
- **Bloqueos reales pendientes**:
  1. Falta `app/google-services.json` (necesario para Google Sign-In/Credential Manager, Firebase en tiempo de ejecución, compilación release y la suite `:app:testDebugUnitTest`).
  2. `app/src/test/java/com/example/FirebaseConfigurationTest.kt` contiene valores hardcodeados de un proyecto anterior (`gen-lang-client-0750337466`, `86192717338`, `ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190`) que **no coinciden** con `firebase_applet_config.xml` (`ai-studio-android-grafenos-bf5320cc-7524-4a66-be4e-e3c8ab841eec`).
  3. Falta verificación en dispositivo real para los hallazgos de reproducción y comentarios documentados en `app/docs/player-audit.md`.
  4. Quedan decisiones de producto/arquitectura pendientes: `NativeModeAllowlist.allowedHosts`, conservación de ruta tras login desde comentarios (`H13`), `MediaSessionService`, DASH (`.mpd`) y `minSdk`.

---

## PROMPT PARA EJECUTAR (copiar desde aquí)

Actúa como ingeniero senior de Android (Kotlin, Jetpack Compose, Media3, Firebase Auth/Firestore y seguridad). Termina al 100% la integración de Firebase, las pruebas automatizadas y los pendientes abiertos de este proyecto siguiendo estos pasos en orden exacto. No inventes configuraciones falsas, no modifiques `debug.keystore` ni `signingConfigs` en `app/build.gradle.kts`, y no expongas secretos en logs ni en el repositorio.

### Fase 1 — Provisionar y validar Firebase real

1. **Verificar proyecto y base de datos en Firebase Console (o herramienta de provisión si está disponible):**
   - Usa el proyecto Firebase dueño de la base `ai-studio-android-grafenos-bf5320cc-7524-4a66-be4e-e3c8ab841eec` (o crea/asigna la base que corresponda y actualiza ambos archivos de forma consistente).
   - Confirma que **Firestore** existe con el `databaseId` exacto de `firebase.json` y `app/src/main/res/values/firebase_applet_config.xml`.
   - Confirma que **Authentication → Sign-in method → Google** está habilitado (no uses autenticación anónima; la app usa Google Sign-In con Credential Manager).
2. **Registrar la app Android y sus certificados SHA:**
   - `package_name` obligatorio: `com.aistudio.applet.lpxvef`.
   - Obtén los SHA-1 y SHA-256 de **debug** y **release** (sin subir ni alterar keystores):
     - En terminal: `keytool -list -v -keystore <ruta_keystore> -alias <alias>`
   - Registra ambos pares (SHA-1 y SHA-256) en **Firebase Console → Project Settings → Your apps → Android app**.
   - Verifica que exista un cliente **OAuth 2.0 Web** (`client_type = 3` en `oauth_client`) para que `default_web_client_id` funcione con Jetpack `CredentialManager`.
3. **Instalar `app/google-services.json`:**
   - Descarga el archivo real y colócalo en `app/google-services.json`.
   - Comprueba que `.gitignore` siga ignorando `/app/google-services.json`.
   - Verifica que `project_info.project_id`, `project_info.project_number` y `client[].client_info.android_client_info.package_name == "com.aistudio.applet.lpxvef"` sean válidos y no contengan `"remixed-project-id"`.
4. **Sincronizar `app/src/main/res/values/firebase_applet_config.xml` y `firebase.json`:**
   - Asegura que `firestore_database_id` en ambos archivos coincida exactamente con la base aprovisionada en Firebase.
5. **Desplegar y probar reglas e índices de Firestore:**
   - Revisa `firestore.rules` y `firestore.indexes.json` (incluyendo colecciones de comentarios, likes, reportes, perfiles, bans y progreso).
   - Ejecuta las pruebas de reglas con el emulador de Firestore (`firebase.json` usa `127.0.0.1:8085`):
     ```bash
     npm install
     npx firebase emulators:exec --only firestore "node --test firestore.test.js"
     ```
   - Corrige cualquier fallo de reglas o índice faltante antes de desplegar:
     ```bash
     npx firebase deploy --only firestore:rules,firestore:indexes
     ```

### Fase 2 — Corregir `FirebaseConfigurationTest.kt` y ejecutar toda la suite JVM/Robolectric

1. Actualiza `app/src/test/java/com/example/FirebaseConfigurationTest.kt`:
   - Elimina los IDs viejos hardcodeados (`gen-lang-client-0750337466`, `86192717338`, `ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190`).
   - Valida contra el `app/google-services.json` real presente en el entorno y contra `context.getString(R.string.firestore_database_id)` (sin hardcodear secretos ni datos de otro proyecto).
   - Mantén `@Config(sdk = [36])` en todas las clases Robolectric.
2. Ejecuta la suite completa de pruebas unitarias:
   ```bash
   ./gradlew :app:testDebugUnitTest --console=plain
   ```
3. Verifica especialmente que pasen sin errores:
   - `FirebaseConfigurationTest`
   - `PlayerCoreLogicTest`
   - `EpisodeCommentsLogicTest`
   - `PlayerBufferAndPreloadTest`
   - `WebEmbedPlayerBridgeTest`
   - `CommentBannerPlaybackPolicyTest`
   - `CommentSanitizerTest`
   - `ServerPriorityAndPrewarmTest`
   - `ServerFailoverAndTrackingTest`
   - `SecurityAndReliabilityTest`
4. Si alguna prueba falla, diagnostica la causa raíz con evidencia, corrige el mínimo necesario y vuelve a ejecutar `./gradlew :app:testDebugUnitTest --console=plain` hasta obtener `BUILD SUCCESSFUL`.

### Fase 3 — Cerrar decisiones de producto y arquitectura pendientes

Pregunta o aplica según corresponda las siguientes definiciones (no hagas cambios destructivos sin confirmar):

1. **`NativeModeAllowlist.allowedHosts` (`H14`):**
   - En `app/src/main/java/com/example/ui/screens/player/PlaybackEngineState.kt`, define explícitamente el conjunto de hosts autorizados para conmutar de iframe a reproducción nativa (ExoPlayer).
   - Mantén la validación de HTTPS público y el interceptor de `Cookie` acotado por origen en `VideoPreloadManager`.
   - Añade o actualiza pruebas unitarias que verifiquen que los hosts permitidos pasan y los no autorizados son rechazados.
2. **Conservación de ruta tras iniciar sesión desde comentarios (`H13`):**
   - En `app/src/main/java/com/example/MainActivity.kt` (líneas ~175 y ~197), `AppAuthGate` envuelve `KoriAnimeRoot` en `key(uid)` / `key("guest")`, lo que recrea `NavController` y saca al usuario del reproductor al hacer login desde `CommentGuestAuthDialog`.
   - Si el propietario aprueba corregir esto: preserva de forma segura el slug/episodio actual al cambiar de `"guest"` a `uid` (por ejemplo, guardando la ruta pendiente de retorno o rehidratando los ViewModels scoped a usuario sin mezclar datos de cuentas), y añade una prueba que cubra la transición invitado → autenticado.
3. **Audio en segundo plano (`MediaSessionService`):**
   - Confirmar si se requiere reproducción con pantalla apagada. Solo si se aprueba, agregar `media3-session`, servicio en primer plano `mediaPlayback`, notificación multimedia y permisos mínimos requeridos en `AndroidManifest.xml`.
4. **Soporte DASH (`.mpd`):**
   - `media3-exoplayer-dash` no está instalado. Solo si se aprueba, añadir la dependencia alineada a Media3 `1.11.1`, construir `DashMediaSource` en `PlayerScreen.kt` y cubrir con pruebas.
5. **Validación de `minSdk`:**
   - Mantener `minSdk = 24` salvo decisión explícita del propietario.
6. **Ubicación de documentación:**
   - Si se desea tener la auditoría en raíz, mover o enlazar `app/docs/player-audit.md` → `docs/player-audit.md` y actualizar referencias.
7. **Verificación de `WebEmbedBridge` / `EmbedIframeWebView` y `EpisodeCommentsSection`:**
   - Confirma que `WebViewFeature.MUTE_AUDIO` y `WebViewCompat.setAudioMuted` se comportan correctamente en dispositivos reales API 24–36 (fallback silencioso si no hay soporte).
   - Confirma que `PlayerLogger` nunca imprime query strings, fragmentos, cookies ni tokens en Logcat.

### Fase 4 — Compilar APK de debug y validar release

1. Compila debug para instalación manual en móvil:
   ```bash
   ./gradlew :app:assembleDebug --console=plain
   ```
2. Valida que la compilación de release pase las comprobaciones de `google-services.json` (requiere keystore de release configurado en tu entorno):
   ```bash
   ./gradlew :app:assembleRelease --console=plain
   ```
   *(Si no hay keystore de release en el entorno local, documenta que solo se validó `assembleDebug` y el chequeo de `google-services.json`.)*
3. Ejecuta lint si es necesario antes de publicar:
   ```bash
   ./gradlew :app:lintDebug --console=plain
   ```

### Fase 5 — Actualizar `app/docs/player-audit.md` con evidencia real

- Actualiza el estado de cada hallazgo tras las pruebas de Firebase, unitarias y manuales en móvil.
- Registra los resultados exactos de:
  - `node --test firestore.test.js`
  - `./gradlew :app:testDebugUnitTest --console=plain`
  - `./gradlew :app:assembleDebug --console=plain`
  - Métricas reales obtenidas en Logcat filtrando `GrafenoPlayer` (`event=exo_stats`: `rebufferCount`, `rebufferMs`, `droppedFrames`, `joinMs`) antes y después de cambios relevantes.
- No marques nada como validado en dispositivo si no fue probado realmente en el móvil.

---

## Lista de pruebas manuales en tu móvil (para hacer tú mismo)

Instala el APK (`app/build/outputs/apk/debug/app-debug.apk`) y valida cada punto marcando `[x]`:

### A. Firebase y cuenta
- [ ] Inicio de sesión con Google funciona sin error de SHA-1/SHA-256 ni `DEVELOPER_ERROR`.
- [ ] Cerrar sesión y entrar como **invitado** funciona; al intentar comentar/dar like abre el diálogo de acceso.
- [ ] Verifica si al iniciar sesión desde un episodio te regresa a Home (comportamiento actual `H13`) o si ya vuelve al mismo episodio tras aplicar la Fase 3.
- [ ] Perfil público, progreso de episodio y comentarios se sincronizan en Firestore y sobreviven a cerrar y reabrir la app.

### B. Reproductor nativo (ExoPlayer) e iframe (WebView)
- [ ] Reproducir episodio en **Wi-Fi**: arranca, muestra duración real, barra de progreso operable y controles visibles/auto-ocultables.
- [ ] **Reanudación de progreso**: adelanta al minuto ~3:00, cierra la app, vuelve a abrir el episodio y verifica que reanuda ahí (no se sobrescribe a `00:00` por pre-roll o ticks iniciales).
- [ ] **Cambio de servidor y audio (SUB/DUB)**: cambia rápido 2–3 veces; mantiene el minuto aproximado y no duplica audio ni deja pantallas negras.
- [ ] **Failover**: si un servidor falla o responde 403/404/timeout, cambia al siguiente sin volver a elegir el fallido en la misma sesión.
- [ ] **Red lenta / modo avión / cambio Wi-Fi ↔ Datos**: al quedar offline muestra aviso de espera sin penalizar el servidor; al volver la red reanuda.
- [ ] **Bloqueo de pantalla (candado)**: con candado activo, el botón **Atrás** no te saca del reproductor y muestra aviso; al desbloquear funciona normalmente.
- [ ] **Brillo y volumen/doble toque**: brillo inicial coherente con el sistema; doble toque acumula correctamente (`+10s`, `+20s`, etc.) y reinicia el temporizador.
- [ ] **Pantalla encendida (`FLAG_KEEP_SCREEN_ON`)**: la pantalla NO se apaga mientras reproduce; SÍ se apaga al pausar o salir.
- [ ] **Fondo / Multiventana (`ON_STOP` / `ON_START`)**: un diálogo de sistema o vista dividida no corta indebidamente; al ir a Home (sin PiP) pausa, silencia audio y guarda progreso; al volver reanuda sin cuelgues.
- [ ] **Picture-in-Picture (Android 8+ / 12+)**: al salir con reproducción activa entra en PiP (Android 12+); en pausa NO fuerza PiP.
- [ ] **Capítulos y auto-siguiente**: la lista hace scroll al episodio actual; no inventa episodios inexistentes; cancelar la cuenta atrás de "Siguiente" impide el avance automático.
- [ ] **Subtítulos y pistas nativas** (cuando el stream los incluye): cambiar pista de audio, subtítulos (y desactivar) o calidad desde el menú.
- [ ] **Toque directo en iframe**: al activar/desactivar toque directo, los controles del iframe se ocultan o restauran correctamente.
- [ ] **Tablet / Foldable / Rotación** (si dispones): en ancho grande muestra diseño de doble panel (vídeo + comentarios) sin perder texto ni reiniciar reproducción.

### C. Comentarios de episodio
- [ ] Scroll rápido con muchos comentarios y respuestas expandidas: fluido, sin tirones ni parpadeos de banners/GIFs.
- [ ] **Borradores por episodio (`H12`)**: escribe un borrador en Ep. 1, cambia a Ep. 2 (debe estar vacío), escribe otro, regresa a Ep. 1 (debe conservar el primero).
- [ ] **Editar / cancelar edición**: no pierde ni sobrescribe el borrador previo del episodio.
- [ ] **Likes concurrentes**: toca like/unlike rápido varias veces; el contador y el estado del ícono quedan consistentes tras refrescar.
- [ ] **Spoiler**: los comentarios marcados se ocultan con máscara y revelan con animación solo al tocar; los comentarios normales no muestran animación innecesaria.
- [ ] **Responder a una respuesta**: el compositor muestra el `@usuario` real al que respondes y la respuesta se publica en el hilo correcto.
- [ ] **Tiempo relativo**: se actualiza solo cada minuto mientras la app está abierta.
- [ ] **Teclado / emojis**: escribir con autocorrección/composición IME no rompe el cursor ni duplica letras; insertar emojis funciona en la posición del cursor.

### D. Diagnóstico rápido con Logcat (opcional desde PC con USB)
Conecta el móvil con depuración USB y ejecuta:
```bash
adb logcat -s GrafenoPlayer
```
Comprueba que:
- Aparecen eventos `exo_stats` con métricas (`rebufferCount`, `rebufferMs`, `droppedFrames`, `joinMs`).
- **NO** aparecen query strings con tokens (`?token=...`, `?sig=...`), cookies ni cabeceras `Authorization` en ninguna línea.

---

## Criterio de "100% terminado"

1. `app/google-services.json` real instalado y fuera de git.
2. `firestore.rules` e índices validados con `node --test firestore.test.js` y desplegados.
3. `./gradlew :app:testDebugUnitTest --console=plain` en **BUILD SUCCESSFUL** (incluyendo `FirebaseConfigurationTest`).
4. `./gradlew :app:assembleDebug --console=plain` en **BUILD SUCCESSFUL** (y `assembleRelease` cuando tengas el keystore de release).
5. Decisiones pendientes (`NativeModeAllowlist`, `H13`, `MediaSessionService`, DASH) resueltas o explícitamente aplazadas.
6. Checklist manual en móvil completada y evidencias volcadas en `app/docs/player-audit.md`.
