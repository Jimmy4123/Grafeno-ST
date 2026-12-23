# Auditoría Zero-Trust de Cumplimiento — Reproductor y Comentarios de Episodio

**Fecha:** 2026-12-22
**Modalidad:** Solo lectura (sin modificaciones de código, dependencias, configuración, Firebase ni archivos de versión).
**Fuentes auditadas:**
- **Fuente A — Prompt 1 original:** **NO RECUPERABLE** (el historial previo fue truncado y no existe ningún archivo de Prompt 1 en el repositorio ni en `public/assets/aistudio/`, que únicamente contiene `PARTE_2_Prompt_maestro_Codespaces_fa2cf5ac.txt` y `Temas_de_Grafeno_01fe3e78.html`). No se inventan requisitos.
- **Fuente B — Plan Maestro:** `public/assets/aistudio/PARTE_2_Prompt_maestro_Codespaces_fa2cf5ac.txt` (244 líneas leídas íntegramente: H01–H23, Fases 0–7, M01–M26, secciones D, E, F y G).
- **Fuente C — Implementación real:** Código fuente en `app/src/main/`, pruebas en `app/src/test/`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `app/src/main/AndroidManifest.xml`, `firebase.json`, `app/src/main/res/values/firebase_applet_config.xml`, `README.md`, `app/docs/player-audit.md`, y ejecución directa de tareas Gradle/Lint en modo solo lectura (`-PskipVersionBump=true`).

> **Nota sobre Git:** El directorio de trabajo no es un repositorio Git (`fatal: not a git repository`). No existen ramas, historial de commits por ID ni `git diff`.

---

## A. Resumen ejecutivo

Inventario exacto auditado: **77 requisitos individuales** (`1` de Fuente A + `23` hallazgos `H01–H23` + `19` subtareas de Fases `F0–F6` + `26` menores `M01–M26` + `8` requisitos de proceso/validación/seguridad).

| Estado | Cantidad | Porcentaje exacto | Cálculo |
| --- | ---: | ---: | --- |
| `CUMPLIDO` | 14 | 18.18% | 14 / 77 |
| `PARCIAL` | 43 | 55.84% | 43 / 77 |
| `NO IMPLEMENTADO` | 6 | 7.79% | 6 / 77 |
| `FALLIDO` | 8 | 10.39% | 8 / 77 |
| `SUSTITUIDO` | 0 | 0.00% | 0 / 77 |
| `BLOQUEADO` | 5 | 6.49% | 5 / 77 |
| `DESCARTADO` | 1 | 1.30% | 1 / 77 |
| **TOTAL** | **77** | **100.00%** | 77 / 77 *(suma redondeada: 99.99%)* |

### Hallazgos de mayor riesgo
1. **Crash `NoSuchMethodError` en API 24–25 (`H03` / `F2-LINT`)**: `:app:lintDebug` falló con **7 errores**, destacando `EmbedIframeWebView.kt:538` (`RenderProcessGoneDetail#didCrash` requiere API 26 con `minSdk = 24`).
2. **Posible fuga de `Cookie` en redirecciones cross-host (`H14` / `SEC-COOKIE`)**: `VideoPreloadManager.kt:148` usa `.addInterceptor(...)` (interceptor de aplicación) mientras `AnimeAv1HttpClient.kt:185` tiene `.followRedirects(true)`. En OkHttp 4.x, una redirección HTTP 302 hacia otro host HTTPS conserva el encabezado manual `Cookie` añadido por un interceptor de aplicación.
3. **Suite completa de pruebas unitarias rota (`F2-TEST`)**: `compileDebugUnitTestKotlin` falla por `FirebaseConfigurationTest.kt` (faltan recursos generados por `app/google-services.json`). **0 de 26 archivos de prueba fueron ejecutados** (`PlayerCoreLogicTest`, `EpisodeCommentsLogicTest`, `PlayerRemediationTest`, `WebEmbedPlayerBridgeTest`, etc.).
4. **Inconsistencia triple de identidad Firebase (`F2-REL`)**:
   - `firebase.json` y `firebase_applet_config.xml`: `ai-studio-android-grafenos-bf5320cc-7524-4a66-be4e-e3c8ab841eec`
   - `FirebaseConfigurationTest.kt`: `gen-lang-client-0750337466` / `86192717338` / `ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190`
   - `README.md`: `propane-forge-518020-q5` / `803024824922` / `ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190`
   - `app/google-services.json`: ausente.
5. **Login desde comentarios expulsa al usuario a Home (`H13`)**: `MainActivity.kt:175,197` envuelve `KoriAnimeRoot` en `key(uid)` / `key("guest")`, recreando `NavController` y perdiendo la ruta del episodio.
6. **Penalización indebida de servidores en errores de red/DNS/renderizador (`H02`)**: `EmbedIframeWebView.kt:494-504,544` convierte fallos de DNS/connect/SSL/renderer kill en 502/503/495/500, y `PlayerScreen.kt:625` los envía a `PlaybackFailureClassifier.classifyHttpStatus(code, ...)` (donde `hasRetriedOnce = true` por defecto), resultando en `penalizeServer = true`.
7. **Código muerto y reporte previo inexacto (`H17`, `F0.4`, `F3.2`)**: `PlaybackEngineState` (`PlaybackEngineState.kt:9`) no se usa en ningún otro archivo del proyecto; `app/docs/player-audit.md` se ubicó en `app/docs/` (no `docs/`) e intercambió `M02`/`M23` y reportó `H03` bajo `M05`.

---

## B. Matriz de cumplimiento

Vocabulario estricto: `CUMPLIDO`, `PARCIAL`, `NO IMPLEMENTADO`, `FALLIDO`, `SUSTITUIDO`, `BLOQUEADO`, `DESCARTADO`.

### B.1 Fuente A — Prompt 1 original

| ID | Fuente | Requisito | P | Estado | Evidencia / Archivos | Diferencias / Pendiente |
| --- | --- | --- | --- | --- | --- | --- |
| A01 | Fuente A | Recuperación e inventario del Prompt 1 original | — | `BLOQUEADO` | `public/assets/aistudio/` solo contiene `PARTE_2_Prompt_maestro_Codespaces_fa2cf5ac.txt` y `Temas_de_Grafeno_01fe3e78.html`; historial truncado. | El propietario debe aportar el texto exacto de Prompt 1 si requiere trazabilidad hacia atrás. |

### B.2 Fuente B — Hallazgos H01–H23

| ID | Fuente | Requisito | P | Estado | Archivos / Funciones | Evidencia y pruebas | Diferencias / Pendiente |
| --- | --- | --- | --- | --- | --- | --- | --- |
| H01 | B | Seek en iframe usa posición viva (`latestBridgeStateRef`); sin `hasVideo` o posición fiable no llama `onExplicitSeek` y deshabilita HUD con indicación | 0 | `PARCIAL` | `EmbedIframeWebView.kt:987-1008`, `PlayerHudOverlay.kt:123,205-219,563,600,684` | `onSeekBySeconds`/`onSeekToPositionMs` validan `hasVideo && durationSec > 0f`. Pruebas no ejecutadas. | Falta indicación visible permanente en HUD cuando el seek está deshabilitado (solo muestra texto al hacer doble toque lateral); sin test unitario específico ni validación de salto tras 5 min oculto. |
| H02 | B | `PlaybackFailureClassifier` puro; HTTP real, esperar red, reintento único, re-resolución 401/403, invalidar solo 404/410, `setEnableDecoderFallback(true)`, no penalizar DNS/offline/decoder | 0 | `FALLIDO` | `PlaybackFailureClassifier.kt:39-221`, `PlayerScreen.kt:624-637,1079-1080,1244-1287`, `EmbedIframeWebView.kt:494-505,540-545`, `ServerPrewarmEngine.kt:383-440` | Clasificador puro existe y `setEnableDecoderFallback(true)` está activo. Test `PlayerCoreLogicTest.kt` escrito, **no ejecutado**. | (1) `EmbedIframeWebView` mapea DNS/connect/SSL/renderer-kill a 502/503/495/500 y `PlayerScreen.kt:625` llama `classifyHttpStatus` con `hasRetriedOnce = true`, penalizando al servidor (`penalizeServer = true`). (2) Ante 401/403 no hay re-resolución de URL. (3) Sin prueba real de 60 s en modo avión. |
| H03 | B | Envolver `AndroidView` en `key(webView)`; reiniciar `renderRecoveryCount` por carga; aislar `onDispose` | 0 | `FALLIDO` | `EmbedIframeWebView.kt:60-84,184,325,529-547,901-909` | `WebViewBridgeSlot` aísla proxies y `AndroidView` usa `key(webView)`. | **Error real en `:app:lintDebug`**: línea 538 llama `detail?.didCrash()` (requiere API 26, `minSdk = 24`) -> crash `NoSuchMethodError` en Android 7.0/7.1. No validado con `WebViewRenderProcess.terminate()`. |
| H04 | B | Controlador en ViewModel (`hidden`, `countdown`, `cancelled`, `execute`); siguiente = primer ep. mayor en `episodes`; `ended` en puente; solo contenido principal | 0 | `PARCIAL` | `AutoNextController.kt`, `PlayerViewModel.kt:167-204`, `WebEmbedBridge.kt:283,558`, `PlayerHudOverlay.kt:135-201`, `PlayerScreen.kt:576-586,1214-1223` | `AutoNextController` y `ended` implementados; `advanceToNextEpisodeIfAvailable()` comprueba `autoNextCancelled`. `PlayerCoreLogicTest` no ejecutado. | `PlayerHudOverlay.kt:135-201` mantiene su propia máquina de estados local (`showAutoNextOverlay`, `localAutoNextCancelled`, `countdownSec`) en lugar de consumir `AutoNextState` del ViewModel; `NativeExoPlayerSurface` no invoca `evaluateAutoNext`. |
| H05 | B | Estado "reanudación pendiente": no persistir hasta confirmar posición objetivo o interacción; ignorar pre-roll | 1 | `PARCIAL` | `ProgressTracker.kt`, `EmbedIframeWebView.kt:595-625`, `PlayerViewModel.kt:160-165,1035-1059` | `ProgressTracker` filtra duraciones `< 60_000L` en embed y ticks `<= 2s`. `PlayerCoreLogicTest` no ejecutado. | **Defecto lógico**: `EmbedIframeWebView.kt:612` evalúa `abs(latest.currentTimeSec - targetSec) <= 6f \|\| latest.currentTimeSec > 5f`; un anuncio/intro de >5 s cancela prematuramente la reanudación y limpia `pendingResume`. |
| H06 | B | Fuente única de posición; sobrevivir recreación sin rebobinar | 1 | `PARCIAL` | `ProgressTracker.kt`, `PlayerViewModel.kt:63-67,242,992-1059`, `PlayerScreen.kt:165,1052`, `EmbedIframeWebView.kt:196` | `ProgressTracker` centraliza reglas y `SavedStateHandle` persiste `active_episode`. | Posición replicada en 4 estados (`playbackPositionMsRef`, `currentPosition`, `lastReportedPosRef`, `savedPositionMs`) y NO se guarda en `SavedStateHandle`. |
| H07 | B | Separar intención (`playWhenReady`/`paused`), buffering y fin; no re-tocar si no pausado; modo degradado | 1 | `PARCIAL` | `WebEmbedBridge.kt:282-292,559-560`, `EmbedIframeWebView.kt:136-139,645-681,956-986`, `PlayerScreen.kt:1380-1397` | `paused`, `waiting` y `ended` separados; `onPlayPause` nativo usa `exoPlayer.playWhenReady` y reinicia en `STATE_ENDED`. | No adopta `rememberPlayPauseButtonState`/`Util.shouldShowPlayButton`/`handlePlayPauseButtonAction` de Media3; sin pruebas ejecutadas en buffering lento. |
| H08 | B | Pausa y persistencia en `ON_STOP`; `setAudioMuted` en iframe; PiP y multiventana | 1 | `PARCIAL` | `PlayerScreen.kt:1164-1193`, `EmbedIframeWebView.kt:744-778` | Migra a `ON_STOP`, usa `WebViewCompat.setAudioMuted(webView, true/false)` con feature check. | Usa `DisposableEffect`+`LifecycleEventObserver` (no `LifecycleStartEffect`). Nativo hace `pause()`+`stop()` en `ON_STOP` y `prepare()` en `ON_START` dejando pausado sin distinguir pausa manual de background. Sin prueba en API 26–28 ni 34+. |
| H09 | B | Mantener pantalla encendida solo con intención de reproducir | 1 | `PARCIAL` | `PlayerScreen.kt:202-213` | `FLAG_KEEP_SCREEN_ON` (adecuado para `composeBom 2024.09.00`) ligado a `isMainPlaybackActivelyPlaying && !isInPipMode`. | No se validó con timeout de 30 s en dispositivo real; criterio pide "intención de reproducir" (durante buffering/pausa). |
| H10 | B | `PlaybackSessionTracker` serializado (`Mutex`), 1 INSERT, `elapsedRealtime`, velocidad actualizada | 1 | `PARCIAL` | `PlaybackSessionTracker.kt`, `PlayerViewModel.kt:103-137,1079-1093`, `PlayerScreen.kt:1316-1344` | `Mutex`, reloj monotónico y `rememberUpdatedState(playbackSpeed)` implementados. Test `PlayerCoreLogicTest` no ejecutado. | `onCleared()` despacha `flushPlaybackSessionAsync` en fire-and-forget (no garantiza persistencia ante muerte del proceso). |
| H11 | B | Watchdog solo en `STARTED`, con red y fuera de toque directo; detectar falta de avance | 1 | `PARCIAL` | `PlaybackEngineState.kt:45-108`, `EmbedIframeWebView.kt:684-718` | `EmbedWatchdogTracker` pausa offline/background/toque directo y detecta `LOAD_TIMEOUT` (18 s) y `STALLED` (20 s). Test no ejecutado. | Watchdog sigue acoplado dentro del composable `EmbedIframeWebView.kt` (no extraído según F3.3). |
| H12 | B | Borradores (texto y spoiler) por `episodeKey`; descartar edición al cambiar | 1 | `PARCIAL` | `EpisodeCommentsViewModel.kt:42-60,188-224,396-427` | `EpisodeDraftStore` implementado y aislado por `episodeKey`. | `EpisodeCommentsLogicTest.kt` escrito, **no ejecutado** por bloqueo de `FirebaseConfigurationTest.kt`. |
| H13 | B | Login desde comentarios habilita publicar sin salir de la pantalla | 1 | `FALLIDO` | `MainActivity.kt:175,197`, `EpisodeCommentsSection.kt:530-556` | `AppAuthGate` envuelve `KoriAnimeRoot` en `key(uid)` / `key("guest")`. | Al iniciar sesión desde `CommentGuestAuthDialog`, se recrea `KoriAnimeRoot` y `rememberNavController()`, devolviendo al usuario a Home en lugar de mantenerlo en el episodio. |
| H14 | B | Captura en hilo principal; no degradar maestro→variante; limpiar sondeadas; acotar `Cookie` al host; aviso subtítulos; allowlist | 1 | `FALLIDO` | `EmbedIframeWebView.kt:422,439`, `PlayerViewModel.kt:666-734`, `VideoPreloadManager.kt:132-161`, `AnimeAv1HttpClient.kt:185`, `PlaybackEngineState.kt:27-39` | Hilo principal, guardia maestro→variante, limpieza de `probedCapturedUrlsThisSession`, aviso de subtítulos y `NativeModeAllowlist` (`null` aún) implementados. | **Fallo crítico de seguridad**: `VideoPreloadManager.kt:148` usa `.addInterceptor` (aplicación) con `.followRedirects(true)`; ante redirección 302 cross-host OkHttp puede reenviar `Cookie`. Falta `MockWebServer` y su test. Allowlist sin definir por el propietario. |
| H15 | B | Comando del puente para ocultar/restaurar máscara CSS en "Toque directo" y vídeos nuevos | 1 | `PARCIAL` | `WebEmbedBridge.kt:31,91-154,307,397-407,516-520`, `EmbedIframeWebView.kt:588-592` | `Command.SetControlsHidden(hidden)` y `removeControlMask()` implementados. | Sin prueba de integración ni validación en iframes reales (Shadow DOM/CSS propio). |
| H16 | B | Superponer fallos de sesión a todas las listas; política única con timeout a primarios; sin efectos en `update`; propagar `CancellationException` | 1 | `PARCIAL` | `PlayerViewModel.kt:369-371,465-477,493-536,592-626,852-856` | `overlaySessionFailures`, `PRIMARY_WAIT_TIMEOUT_MS = 3_500L`, `CancellationException` relanzada y efectos fuera de `update`. | Faltan pruebas ejecutadas de fallo durante sondeo y último recurso no elegido con primarios pendientes. |
| H17 | B | Contrato común de motor; eliminar duplicación; UI no accede a `repository` | 1 | `PARCIAL` | `PlayerScreen.kt:389-535`, `PlayerViewModel.kt:62,144-154`, `PlaybackEngineState.kt:9-21`, `EmbedIframeWebView.kt` | `PlayerScreen` dejó de llamar `viewModel.repository.*`. | (1) `PlaybackEngineState` es **código muerto** (cero referencias externas). (2) `PlayerViewModel.repository` sigue público. (3) `PlayerScreen.kt` duplica ~70 líneas de `NativeExoPlayerSurface`. (4) Sin interfaz común de eventos/comandos. |
| H18 | B | Un único ExoPlayer con dueño explícito; `setMediaSource` por stream; liberar en `ON_STOP`/`onDispose` | 2 | `PARCIAL` | `PlayerScreen.kt:1058-1087,1109-1142,1164-1193,1290-1303` | Instancia única con `remember(appContext)`, `setMediaSource`, `stop()`/`prepare()` y `release()`. | Sigue creándose dentro del composable (no holder/VM externo). Sin LeakCanary ni medición de memoria tras 10 cambios de episodio. |
| H19 | B | Leer brillo y posición solo donde se pintan; bucles bajo `repeatOnLifecycle` | 2 | `PARCIAL` | `PlayerScreen.kt:189,399,479,552,1316-1344`, `PlayerHudOverlay.kt:101,542,835` | Ticker bajo `repeatOnLifecycle(STARTED)` con `elapsedRealtime`. | `brightness: Float` sigue siendo estado en `PlayerScreen.kt` pasado por valor (no `() -> Float`), por lo que arrastrar brillo recompone `PlayerScreen` y la capa de vídeo. Sin métricas de recomposición. |
| H20 | B | Comentarios: `buildThreads` off-main, hidratación delta, likes solo nuevos, `WhileSubscribed`, `LazyColumn` plana, `AnimatedContent` solo spoiler, `snapshotFlow` compacto, `maxConcurrentVideoSlots`, paginación | 2 | `PARCIAL` | `EpisodeCommentsViewModel.kt:130-169,243,281,577`, `EpisodeCommentsSection.kt:138,180-185,370-455`, `CommentCardItem.kt:356`, `EpisodeCommentsRepository.kt:54-65` | Off-main en `bindEpisode`/`setSortMode`, hidratación delta, `key`/`contentType`, `AnimatedContent` solo spoiler, `snapshotFlow` compacto, `maxConcurrentVideoSlots` conectado. | (1) `toggleLike` ejecuta `buildThreads` en hilo principal (`l. 577`). (2) `observeAllLeaderboardsMap` y `observePublicProfile` en `init` no usan `WhileSubscribed`. (3) `EpisodeCommentsRepository` tiene `.limit(150L)` sin `orderBy` ni `startAfter`. (4) Sin benchmark con 500 comentarios/100 respuestas. |
| H21 | B | Dos paneles adaptativos, no forzar orientación en ≥600 dp, `movableContentOf`, `SavedStateHandle`, hoja guardable, `targetSdk` | 1 | `PARCIAL` | `PlayerScreen.kt:152-157,323-341,368-374,785-876`, `PlayerViewModel.kt:63-67,242`, `app/build.gradle.kts:46` | Doble panel `>= 840.dp`, `movableContentOf`, `rememberSaveable`, `SavedStateHandle` (solo episodio), `targetSdk = 36`. | **Error Lint** `PlayerScreen.kt:323 [LocalContextConfigurationRead]`. No usa `WindowSizeClass` formal; no guarda posición en `SavedStateHandle`; no probado en plegable/tablet/kill de proceso. |
| H22 | B | `MediaSession`, subtítulos `CuesState`, pistas `currentTracks`, PiP moderno con `RemoteAction`, scrubbing, DASH si aplica | 2 | `PARCIAL` | `PlayerScreen.kt:262-274,1234-1242,1353`, `NativePlayerSupport.kt`, `PlayerSheetOverlays.kt:547-605`, `gradle/libs.versions.toml` | PiP API 31+ (`autoEnterEnabled`, `sourceRectHint`, aspect ratio) y selectores `currentTracks` + `NativeCueSubtitleOverlay` (`onCues`) implementados. | Faltan `MediaSession` (`media3-session` ausente), `RemoteAction` para iframe PiP, `CuesState` y `setScrubbingModeEnabled`. Sin validación HLS+WebVTT ni auriculares. |
| H23 | B | `PlaybackStatsListener`, logs estructurados sin secretos, LeakCanary, StrictMode, línea base y pruebas | 1 | `PARCIAL` | `PlayerLogger.kt`, `PlayerScreen.kt:1091-1102`, `KoriAnimeApp.kt` | `PlayerLogger` redacta URLs/cabeceras; `PlaybackStatsListener` conectado. | Faltan `LeakCanary` y `StrictMode` en debug; logs `exo_stats` no incluyen `sessionId`, `engine`, `server` ni `errorCode`; cero métricas de línea base medidas; pruebas no ejecutadas. |

### B.3 Subtareas de Fases F0–F6 del Plan Maestro

| ID | Fuente | Requisito | P | Estado | Evidencia / Archivos | Diferencias / Pendiente |
| --- | --- | --- | --- | --- | --- | --- |
| F0.4 | B | Crear `docs/player-audit.md` con estado real por ID y discrepancias | 1 | `PARCIAL` | `app/docs/player-audit.md` (ruta incorrecta; no existe `docs/player-audit.md`) | Ubicado en `app/docs/`; sobre-reporta `H04`, `H14`, `H17`, `H22` como "Implementado", intercambia `M02`↔`M23` y asigna H03 a `M05`. |
| F0.5 | B | `PlaybackStatsListener`, logger estructurado (session/motor/server/código), LeakCanary y StrictMode debug | 1 | `PARCIAL` | `PlayerLogger.kt`, `PlayerScreen.kt:1091-1102`, `gradle/libs.versions.toml`, `KoriAnimeApp.kt` | Sin LeakCanary ni StrictMode en debug; campos `sessionId`/`engine`/`server` ausentes en `exo_stats`. |
| F0.6 | B | Medir línea base (TTFF, rebuffer, frames perdidos, memoria 10 episodios, scroll comentarios, brillo) | 1 | `BLOQUEADO` | Sin emulador ni ADB en contenedor Linux en la nube. | Requiere dispositivo físico o emulador Android (incluyendo gama baja). |
| F0.7 | B | Pruebas de caracterización (`EmbedNavigationPolicy`, `parseIncomingMessage`, `inspectUrlAndHeaders`, `CommentBannerPlaybackPolicy`, selección) | 1 | `PARCIAL` | `PlayerRemediationTest.kt`, `WebEmbedPlayerBridgeTest.kt`, `ServerPriorityAndPrewarmTest.kt`, `CommentBannerPlaybackPolicyTest.kt`, `PlayerCoreLogicTest.kt`, `EpisodeCommentsLogicTest.kt` | Todas existen en disco, pero **ninguna se pudo ejecutar** por error de compilación en `FirebaseConfigurationTest.kt`. |
| F2.1 | B | Evaluar/actualizar Media3 `1.11.2` (`StuckPlayerException`) y `androidx.webkit` `1.17.1` | 2 | `NO IMPLEMENTADO` | `gradle/libs.versions.toml`: `media3 = "1.11.1"`, `webkit = "1.14.0"` | Sin evaluación, actualización ni clasificación de `StuckPlayerException`. |
| F3.1 | B | `ProgressTracker` único por episodio con reglas H01/H05 | 1 | `PARCIAL` | `ProgressTracker.kt`, `PlayerViewModel.kt`, `PlayerScreen.kt:165` | Existe clase pura, pero posición sigue replicada en 4 sitios. |
| F3.2 | B | Contrato común de motor (estado, eventos, comandos) con implementaciones ExoPlayer y WebEmbed | 1 | `NO IMPLEMENTADO` | `PlaybackEngineState.kt:9-21` (sin usos) | Solo se creó una `data class` sin referencias; no existen interfaces ni adaptadores de motor. |
| F3.3 | B | Extraer configuración WebView, controlador de puente y watchdog fuera de `EmbedIframeWebView.kt` | 1 | `NO IMPLEMENTADO` | `EmbedIframeWebView.kt` (1039 líneas) | Configuración, `registerBridgeForOrigins`, `sendBridgeCommand` y watchdog permanecen en el composable. |
| F3.4 | B | Una instancia ExoPlayer con dueño explícito y validación LeakCanary | 2 | `PARCIAL` | `PlayerScreen.kt:1059` | Reutilización implementada dentro del composable; sin dueño externo ni LeakCanary. |
| F3.5 | B | UI deja de llamar a `viewModel.repository` | 1 | `PARCIAL` | `PlayerScreen.kt`, `PlayerViewModel.kt:62` | `PlayerScreen` ya no llama `viewModel.repository.*`, pero `val repository: AnimeRepository` sigue público en `PlayerViewModel`. |
| F3.6 | B | Leer brillo/posición solo donde se pintan; `repeatOnLifecycle` | 2 | `PARCIAL` | `PlayerScreen.kt:189,1316-1344`, `EpisodeCommentsSection.kt:155,180` | `repeatOnLifecycle` aplicado; `brightness: Float` sigue recomponiendo `PlayerScreen`. |
| F4.1 | B | `MediaSession` ligada al reproductor nativo y liberada con él | 2 | `NO IMPLEMENTADO` | `gradle/libs.versions.toml`, `app/build.gradle.kts` | `media3-session` no está añadido; grep de `MediaSession` devuelve 0 coincidencias. |
| F4.2 | B | PiP: `autoEnterEnabled`, `sourceRectHint`, aspect ratio, `RemoteAction` para iframe | 2 | `PARCIAL` | `PlayerScreen.kt:262-274,307-321` | Faltan `RemoteAction` (`setActions(...)`) para controles PiP en modo iframe. |
| F4.3 | B | Subtítulos con `CuesState`; selectores audio/texto/calidad desde `Player.currentTracks` | 2 | `PARCIAL` | `PlayerScreen.kt:1234-1242,1353`, `NativePlayerSupport.kt`, `PlayerSheetOverlays.kt:547-605` | Pistas y subtítulos implementados vía `onCues` + `NativeCueSubtitleOverlay` (no `CuesState`). Sin validación con muestra HLS+WebVTT. |
| F4.4 | B | Scrubbing (`setScrubbingModeEnabled`) al arrastrar seek bar | 2 | `NO IMPLEMENTADO` | `grep setScrubbingModeEnabled`: 0 coincidencias | No implementado. |
| F4.5 | B | DASH solo si el repositorio puede resolverlo | 2 | `DESCARTADO` | `grep` en `app/src/main/`: solo existe `DASH_MANIFEST` en `EmbedNavigationPolicy.kt` | El repositorio no resuelve `.mpd`; no requiere `media3-exoplayer-dash` salvo decisión futura del propietario. |
| F4.6 | B | Audio en segundo plano (`MediaSessionService` + `mediaPlayback`) — opcional, preguntar antes | 2 | `BLOQUEADO` | `AndroidManifest.xml` (sin servicio `mediaPlayback`) | Requiere autorización explícita del propietario. |
| F5.1 | B | Comentarios: rendimiento completo (`WhileSubscribed`, off-main, paginación repositorio, benchmark 500/100) | 2 | `PARCIAL` | `EpisodeCommentsViewModel.kt:130-169,577`, `EpisodeCommentsRepository.kt:54-65` | Faltan `WhileSubscribed` en `init`, `buildThreads` off-main en `toggleLike`, paginación real `orderBy`+`startAfter` (tope fijo 150) y benchmark. |
| F6.1 | B | Adaptabilidad completa, `WindowSizeClass`, rotación/plegable/kill de proceso, `targetSdk` | 1 | `PARCIAL` | `PlayerScreen.kt:323,785`, `app/build.gradle.kts:46` | Error Lint `LocalContextConfigurationRead`; sin `WindowSizeClass` ni persistencia de posición en `SavedStateHandle`. `targetSdk = 36` cumple ago-2026 (pendiente Adaptive ready abr-2027 y API 37 ago-2027). |

### B.4 Hallazgos menores M01–M26

| ID | Fuente | Requisito (Plan Maestro) | Estado | Evidencia / Archivos | Diferencias / Nota |
| --- | --- | --- | --- | --- | --- |
| M01 | B | Con pantalla bloqueada, Back no desbloquea; muestra aviso | `PARCIAL` | `PlayerScreen.kt:237-247` | Código completo; falta prueba UI/Back real. |
| M02 | B | `rememberUpdatedState` para callbacks de la seek bar | `CUMPLIDO` | `PlayerHudOverlay.kt:950-951,969-996` | `currentOnDragFractionChange` y `currentOnSeekFraction` dentro de `pointerInput(enabled)`. *(Intercambiado con M23 en `app/docs/player-audit.md`.)* |
| M03 | B | Declarar estado del HUD antes del `return` de PiP | `CUMPLIDO` | `PlayerHudOverlay.kt:131-143` | Todos los `remember` preceden a `if (isInPipMode) return`. |
| M04 | B | Acumular y reiniciar aviso de doble toque | `PARCIAL` | `PlayerHudOverlay.kt:131-151,331-343` | Lógica correcta en código; falta prueba UI de toques consecutivos. |
| M05 | B | Respetar la pausa cuando el vídeo aparece tarde | `FALLIDO` | `EmbedIframeWebView.kt:646-656` | La verificación `if (!currentShouldAutoPlay)` corre una sola vez tras `1_150 ms` y fija `didAutoTap = true`; si `<video>` aparece después, nunca envía `Pause`. *(En `app/docs/player-audit.md` se listó H03 bajo M05.)* |
| M06 | B | Sin `DOCUMENT_START_SCRIPT`, modo degradado explícito | `PARCIAL` | `EmbedIframeWebView.kt:136-139,950`, `PlayerHudOverlay.kt:608-627` | Aviso y botón de toque directo implementados; no probado en WebView sin soporte de la feature. |
| M07 | B | Usar `isMainFrame`, limitar tamaño de mensaje, sin capturas obsoletas | `PARCIAL` | `EmbedIframeWebView.kt:213-233,423,440`, `WebEmbedBridge.kt:21,546` | Implementado (`MAX_BRIDGE_MESSAGE_CHARS = 8_192`, `activeEmbedUrlRef`); prueba en `WebEmbedPlayerBridgeTest` sin ejecutar. |
| M08 | B | Superponer vista fullscreen web sin desacoplar WebView | `CUMPLIDO` | `EmbedIframeWebView.kt:901-929` | `key(webView) { AndroidView(...) }` permanece montado detrás de `customFullscreenView`. |
| M09 | B | Aplicar cabecera User-Agent del servidor al cambiar de servidor | `CUMPLIDO` | `EmbedIframeWebView.kt:552-556` | `LaunchedEffect(webView, defaultUserAgent)` actualiza `settings.userAgentString`. |
| M10 | B | Unificar los dos clasificadores de URL | `PARCIAL` | `EmbedNavigationPolicy.kt:92-127`, `WebEmbedStreamObserver.kt:92-104` | Delegación unificada; test `PlayerCoreLogicTest` sin ejecutar. |
| M11 | B | No inventar capítulos; abrir la lista en el actual | `CUMPLIDO` | `PlayerSheetOverlays.kt:223,237-241` | Estado vacío cuando `episodes.isEmpty()` y `listState.scrollToItem(targetIdx)`. |
| M12 | B | Deduplicar o usar claves compuestas | `CUMPLIDO` | `PlayerSheetOverlays.kt:249,484,556,575,594` | Claves compuestas `"${ep.number}_$idx"`, `"${entry.source.url}_$idx"`, `"na_${t.id}_$idx"`, etc. |
| M13 | B | Quitar `testTag` duplicado conservando el nombre en un solo nodo | `CUMPLIDO` | `grep player_comments_slot` -> únicamente `EpisodeCommentsSection.kt:265` | Verificado por búsqueda en todo `ui/screens/player/`. |
| M14 | B | Una política de vídeos | `PARCIAL` | `EpisodeCommentsSection.kt:138` | Delega en `CommentBannerPlaybackPolicy.maxConcurrentVideoSlots`; test sin ejecutar. |
| M15 | B | Una comprobación de desenfoque | `CUMPLIDO` | `EpisodeCommentsSection.kt:117`, `CommentComposerBar.kt:95`, `CommentEmojiCatalog.kt:92` | `grep VERSION_CODES.S` confirma cero usos en `comments/`. |
| M16 | B | Conservar composición IME (o `TextFieldState`); sanear una vez | `PARCIAL` | `CommentComposerBar.kt:185,428-443`, `EpisodeCommentsViewModel.kt:306` | Preserva `composition`, pero ejecuta `CommentSanitizer.normalizeForInput` **dos veces** (UI y ViewModel). |
| M17 | B | Serializar likes por comentario | `PARCIAL` | `EpisodeCommentsViewModel.kt:563-599` | Usa `Mutex` por `commentId`, pero ante fallo resta `delta` ciegamente al conteo actual y ejecuta `buildThreads` en main (`l. 577`). |
| M18 | B | Hora relativa actualizada | `PARCIAL` | `EpisodeCommentsSection.kt:155-162` | `timeTick` cada 60 s bajo `repeatOnLifecycle(STARTED)`; falta validación visual. |
| M19 | B | Respuesta con autor correcto conservando hilo raíz | `PARCIAL` | `EpisodeCommentsViewModel.kt:368-394,468-478` | Implementado (`replyToAuthorLabel` + `parentCommentId` raíz); sin test ejecutado. |
| M20 | B | Brillo inicial real | `CUMPLIDO` | `PlayerScreen.kt:189-199` | Fallback a `Settings.System.SCREEN_BRIGHTNESS` cuando `screenBrightness == -1f`. |
| M21 | B | PiP sin alternar fullscreen en API < 26 | `CUMPLIDO` | `PlayerScreen.kt:307-321` | Muestra aviso en API < 26 sin alternar fullscreen. |
| M22 | B | `clipToBounds` si el recorte desborda | `CUMPLIDO` | `PlayerScreen.kt:382` | `.clipToBounds()` en viewport de vídeo. |
| M23 | B | Semántica de progreso y acciones accesibles; quitar `BoxWithConstraints` | `CUMPLIDO` | `PlayerHudOverlay.kt:867-890,955-968` | `VerticalBrightnessBar` usa `Box`; `PlayerSeekBar` usa `height(48.dp)`, `progressBarRangeInfo` y `setProgress`. *(Intercambiado con M02 en `app/docs/player-audit.md`.)* |
| M24 | B | Actualizar antes el episodio | `PARCIAL` | `PlayerViewModel.kt:250-267` | `episodeNumber` se actualiza inmediatamente al iniciar `loadEpisode`; sin test ejecutado. |
| M25 | B | Sin efectos en `update` | `PARCIAL` | `PlayerViewModel.kt:503-523` | `repository.setActivePlaybackUrl(...)` movido fuera de `_uiState.update`; sin test ejecutado. *(En `app/docs/player-audit.md` M25 describía erróneamente el aviso de subtítulos de H14.)* |
| M26 | B | Reloj monotónico | `PARCIAL` | `PlaybackSessionTracker.kt`, `PlayerScreen.kt:1319`, `EmbedIframeWebView.kt:420,692`, `WebEmbedBridge.kt:593` | Migrado a `SystemClock.elapsedRealtime()`; pruebas sin ejecutar. |

### B.5 Proceso, Validación y Seguridad (Secciones E, F y G)

| ID | Fuente | Requisito | P | Estado | Evidencia real |
| --- | --- | --- | --- | --- | --- |
| F1-GIT | B (F.5) | Rama propia, commits pequeños por ID y auditoría de `git diff` | 1 | `NO IMPLEMENTADO` | `git status` → `fatal: not a git repository`. |
| F2-REL | B (F.6) | Compilación Release (con R8) y config Firebase coherente | 0 | `BLOQUEADO` | `:app:verifyReleaseFirebaseConfig` falla: `Falta app/google-services.json para compilar en release`. Tres IDs Firebase distintos en repo. |
| F2-LINT | B (F.6/G) | Android Lint sin fallos nuevos | 0 | `FALLIDO` | `:app:lintDebug` falla: **7 errores, 138 warnings, 6 hints** (ver sección F). |
| F2-TEST | B (F.6/G) | Ejecutar pruebas unitarias y de integración | 0 | `FALLIDO` | `:app:testDebugUnitTest` falla en `compileDebugUnitTestKotlin` (`FirebaseConfigurationTest.kt`); **0 pruebas ejecutadas**. |
| F2-INST | B (F.7) | Pruebas instrumentadas en emulador/dispositivo | 1 | `BLOQUEADO` | Sin emulador Android ni ADB en entorno cloud. |
| SEC-COOKIE | B (H14/E) | `Cookie` acotado estrictamente al host de origen incluso en redirecciones | 0 | `FALLIDO` | `VideoPreloadManager.kt:148` usa `addInterceptor` (aplicación) + `AnimeAv1HttpClient.kt:185` tiene `followRedirects(true)`. |
| SEC-WEB | B (E) | Defensas WebView (HTTPS, sin contenido mixto, sin archivos, popups bloqueados, SSL cancelado, orígenes explícitos) | 0 | `CUMPLIDO` | Verificado en `EmbedIframeWebView.kt:337-393,405-414,508-521` y `AndroidManifest.xml` (sin `usesCleartextTraffic`). |
| SEC-LOG | B (H23/E) | Logs sin query strings, fragmentos, cookies ni tokens | 0 | `CUMPLIDO` | Verificado en `PlayerLogger.kt:17-65`. |

---

## C. Tareas omitidas, parciales o sustituidas

1. **No implementadas (6):**
   - `F2.1` (evaluación Media3 `1.11.2` / `webkit` `1.17.1` y `StuckPlayerException`): no se tocó `libs.versions.toml` ni se registraron notas de versión.
   - `F3.2` (contrato común de motor + implementaciones ExoPlayer/WebEmbed): solo se creó `PlaybackEngineState` data class sin referencias (código muerto).
   - `F3.3` (desacoplar config WebView, puente y watchdog de `EmbedIframeWebView.kt`): el archivo sigue concentrando 1039 líneas con toda la lógica.
   - `F4.1` (`MediaSession`): dependencia `media3-session` ausente.
   - `F4.4` (`setScrubbingModeEnabled`): omitido.
   - `F1-GIT` (rama y commits por ID): el workspace carece de `.git`.
2. **Fallidas (8):**
   - `H02` (penalización indebida en `classifyHttpStatus` por DNS/connect/SSL/renderer kill; sin re-resolución 401/403).
   - `H03` (`NewApi` en `EmbedIframeWebView.kt:538` sobre `minSdk = 24`).
   - `H13` (`key(uid)` en `MainActivity.kt` expulsa al usuario al iniciar sesión desde comentarios).
   - `H14` / `SEC-COOKIE` (interceptor de aplicación en OkHttp con `followRedirects(true)` + falta `MockWebServer`).
   - `M05` (pausa tardía de `<video>` no aplicada tras `didAutoTap = true` en t = 1.15 s).
   - `F2-LINT` (7 errores de Lint).
   - `F2-TEST` (compilación de pruebas bloqueada por `FirebaseConfigurationTest.kt`).
3. **Bloqueadas (5):** `A01` (Prompt 1 irrecuperable), `F0.6` (métricas en dispositivo), `F2-REL` (falta `app/google-services.json`), `F2-INST` (sin emulador/ADB), `F4.6` (`MediaSessionService` requiere autorización).
4. **Parciales (43):** detalladas fila por fila en la Sección B; la causa principal compartida es falta de ejecución de la suite de pruebas (`FirebaseConfigurationTest.kt`), ausencia de dispositivo/emulador, y entregas parciales que dejaron lógica antigua en paralelo (p. ej. `AutoNext` local en `PlayerHudOverlay`, `brightness: Float` en `PlayerScreen`, `repository` público en `PlayerViewModel`).
5. **Descartadas (1):** `F4.5` (DASH no se resuelve en el repositorio; se mantiene documentado para confirmación).

---

## D. Discrepancias arquitectónicas

1. **Contrato de motor (`H17` / `F3.2`)**: `PlaybackEngineState.kt` declara `data class PlaybackEngineState`, pero ni `PlayerScreen` ni `PlayerViewModel` ni `EmbedIframeWebView` lo instancian o consumen.
2. **Doble fuente de verdad de Auto-Next (`H04`)**: `AutoNextController` existe en `PlayerViewModel`, pero `PlayerHudOverlay.kt:135-201` implementa un segundo cálculo paralelo de cuenta atrás y cancelación local.
3. **Múltiples copias de posición (`H06` / `F3.1`)**: coexisten `progressTracker`, `PlayerUiState.savedPositionMs`, `playbackPositionMsRef` (`PlayerScreen`), `currentPosition` (`NativeExoPlayerSurface`) y `lastReportedPosRef` (`EmbedIframeWebView`).
4. **Acceso al repositorio (`F3.5`)**: `PlayerViewModel.kt:62` expone `val repository: AnimeRepository` como propiedad pública y usa `repository.videoPreloadManager` directamente.
5. **Composición de comentarios y paginación (`H20` / `F5.1`)**: `EpisodeCommentsRepository.observeEpisodeComments` limita a `150L` sin `orderBy` ni `startAfter`; `loadMoreRoots()` solo pagina en memoria esos 150 documentos. `observeAllLeaderboardsMap` y `observePublicProfile` se recolectan en `init` sin `SharingStarted.WhileSubscribed`.
6. **Ruta y exactitud de `app/docs/player-audit.md` (`F0.4`)**: se escribió en `app/docs/` en vez de `docs/`, intercambió `M02`↔`M23`, reportó `H03` en `M05`, `H14` en `M25`, y marcó como "Implementado" puntos con código muerto o defectos reales.
7. **Triple desalineación de configuración Firebase**: `firebase.json` / `firebase_applet_config.xml` (`ai-studio-android-grafenos-...`), `FirebaseConfigurationTest.kt` (`gen-lang-client-0750337466` / `ai-studio-android-platiun-...`) y `README.md` (`propane-forge-518020-q5` / `ai-studio-android-platiun-...`).
8. **Sustituciones técnicas válidas por SDK**:
   - `FLAG_KEEP_SCREEN_ON` en lugar de `Modifier.keepScreenOn()` (`composeBom = 2024.09.00`).
   - `NativeCueSubtitleOverlay` consumiendo `onCues` en lugar de `CuesState` (por usar `media3-ui-compose` sin `media3-ui` clásico).
   - `DisposableEffect`+`LifecycleEventObserver` en lugar de `LifecycleStartEffect`.

---

## E. Regresiones y defectos introducidos o expuestos

1. **`EmbedIframeWebView.kt:538` — Crash `NewApi` en API 24–25**: `detail?.didCrash()` introducido en la telemetría de `onRenderProcessGone` rompe Android 7.0/7.1 (`NoSuchMethodError`).
2. **`EmbedIframeWebView.kt:612` — Abandono prematuro de reanudación**: la condición `|| latest.currentTimeSec > 5f` desactiva `pendingResume` y deja de reintentar el `seekTo` si un pre-roll/intro supera 5 s.
3. **`EmbedIframeWebView.kt:494-504,544` + `PlayerScreen.kt:625` — Penalización errónea**: DNS/connect/SSL/renderer-kill terminan en `classifyHttpStatus(code)` con `penalizeServer = true`.
4. **`VideoPreloadManager.kt:148` — `Cookie` en redirecciones cross-host**: usar `addInterceptor` con `followRedirects(true)` no filtra el encabezado `Cookie` tras un 302 hacia otro dominio.
5. **`EpisodeCommentsViewModel.kt:577,592-599` — `buildThreads` en main y rollback no conmutativo en likes**: puede causar jank en hilos largos y desincronizar `likesCount` ante clics concurrentes con error de red.
6. **`EmbedIframeWebView.kt:646-656` — Pausa omitida en carga tardía**: si `shouldAutoPlayOnLoad == false` y el `<video>` aparece después de `1_150 ms`, no se envía `Pause`.
7. **`CommentComposerBar.kt:428` + `EpisodeCommentsViewModel.kt:306` — Doble saneamiento**: `normalizeForInput` se ejecuta dos veces por pulsación.

---

## F. Comprobación obligatoria de los 24 ámbitos funcionales

| # | Ámbito | Funciona (por código/compilación) | No funciona / Riesgo confirmado | No verificado |
| --- | --- | --- | --- | --- |
| 1 | ExoPlayer nativo | Reutilización, `setMediaSource`, `DefaultLoadControl`, fallback decoder | Sin `MediaSession`, sin scrubbing, sin DASH | Reproducción real, TTFF, rebuffer |
| 2 | WebView e iframe | `loadDataWithBaseURL`, sandbox básico, `key(webView)`, `customFullscreenView` montado | `NewApi` API 24–25 en `didCrash()`; watchdog/bridge acoplados | Compatibilidad real por servidor |
| 3 | Cambio entre motores | `switchToCapturedNative`/`returnToIframeMode`, aviso subtítulos, `NativeModeAllowlist` | Allowlist en `null`; código duplicado en `PlayerScreen` | Transición fluida en dispositivo |
| 4 | Detección y selección de servidores | `overlaySessionFailures`, `PRIMARY_WAIT_TIMEOUT_MS`, claves compuestas | Sin ejecución de pruebas de selección | Latencia real de sondeo |
| 5 | Failover y clasificación de errores | `PlaybackFailureClassifier` puro y `RETRY_ONCE` nativo | DNS/SSL/renderer-kill penalizan servidor; 401/403 no re-resuelve | 60 s modo avión |
| 6 | Conectividad y recuperación | `PlayerNetworkMonitor`, espera offline y reintento al volver online | No validado en transiciones Wi-Fi↔datos | Reconexión real |
| 7 | Seek y sincronización | Lee `latestBridgeStateRef`, guarda optimista en `PlayerHudOverlay` | Sin scrubbing ni aviso persistente cuando deshabilitado; 4 copias de posición | Seek tras 5 min con HUD oculto |
| 8 | Reanudación del episodio | `ProgressTracker` + `didInitialSeek` + reintentos | Bug `\|\| latest.currentTimeSec > 5f` ante pre-roll | Secuencia anuncio→contenido |
| 9 | Play, pausa y buffering | `paused`/`waiting` separados; `playWhenReady` nativo | M05 no pausa `<video>` tardío si `shouldAutoPlay == false` | Pausa durante buffering lento |
| 10 | Avance automático y cancelación | `AutoNextController` usa catálogo real y `ended` en puente | Doble lógica local en `PlayerHudOverlay`; nativo salta sin `evaluateAutoNext` | Transición real y cancelación |
| 11 | Recuperación renderizador WebView | `WebViewBridgeSlot` aislado y `key(webView)` | Crash `NewApi` en API 24–25 (`didCrash()`) | `WebViewRenderProcess.terminate()` |
| 12 | Watchdog y bloqueos | `EmbedWatchdogTracker` pausa offline/background/toque directo y detecta `STALLED` | Acoplado dentro del composable | Vídeo congelado / background largo |
| 13 | Ciclo de vida, pantalla y PiP | `ON_STOP`, `FLAG_KEEP_SCREEN_ON`, `setAudioMuted`, PiP API 31+ | Sin `RemoteAction` para iframe; `ON_START` nativo deja pausado siempre | API 24–25, 26–28, 34+ y multiventana |
| 14 | Velocidad, brillo, escala y controles | `0.5–2.0`, brillo real inicial, `clipToBounds`, candado Back | `brightness: Float` recompone `PlayerScreen` | 60 fps arrastrando brillo |
| 15 | Subtítulos y pistas de audio | Selectores `currentTracks` y `NativeCueSubtitleOverlay` (`onCues`) | No usa `CuesState` | Muestra HLS+WebVTT real |
| 16 | MediaSession y controles externos | — | **No implementado** (`media3-session` ausente) | Auriculares / Bluetooth / lock screen |
| 17 | Telemetría y sesiones | `PlaybackSessionTracker` con `Mutex` y `elapsedRealtime` | `onCleared` fire-and-forget; `exo_stats` sin `sessionId`/`engine`/`server` | Estrés concurrente Room |
| 18 | Precalentamiento de episodios | `VideoPreloadManager` acotado, `SimpleCache` LRU | Bug interceptor `Cookie` cross-host; sin `MockWebServer` | Impacto real en arranque |
| 19 | Comentarios, respuestas, likes y borradores | `EpisodeDraftStore`, `replyToAuthorLabel`, `Mutex` likes | `toggleLike` en main + rollback ciego; doble sanitize; tope 150 sin cursor | Tests unitarios y estrés 500/100 |
| 20 | Banners, GIF y vídeos comentarios | `CommentBannerPlaybackPolicy.maxConcurrentVideoSlots`, `LocalMainPlaybackActive` | No verificado en dispositivo gama baja | Jank de scroll con medios activos |
| 21 | Autenticación e identidad | Credential Manager + `AuthScreen` + diálogo invitado | **H13**: `key(uid)` expulsa al usuario a Home; falta `google-services.json` | Login real Google en dispositivo |
| 22 | Rendimiento, recomposiciones y memoria | `LazyColumn` plana, `snapshotFlow` compacto, `AnimatedContent` solo spoiler | `brightness: Float` recompone raíz; sin LeakCanary/StrictMode | Macrobenchmark, TTFF, memoria |
| 23 | Adaptabilidad y estado | Doble panel `>= 840.dp`, `movableContentOf`, `SavedStateHandle` episodio | `LocalContextConfigurationRead`; sin `WindowSizeClass`; posición no en `SavedStateHandle` | Plegable, tablet, kill de proceso |
| 24 | Seguridad y restricciones WebView | HTTPS, sin mixed content/file/content/popups, SSL cancelado, orígenes explícitos | `Cookie` interceptor cross-host en `VideoPreloadManager` | Test `MockWebServer` y revisión externa |

---

## G. Pruebas y evidencias ejecutadas

Comandos ejecutados en modo solo lectura (sin modificar `version.properties`):

| Comando | Resultado | Evidencia real |
| --- | --- | --- |
| `git status` | Fallido (no es repo) | `fatal: not a git repository (or any of the parent directories): .git` |
| `which node npm firebase; node --version` | OK | `/usr/local/bin/node`, `/usr/local/bin/npm`, `/usr/local/bin/firebase`, `v22.24.0` |
| `./gradlew :app:verifyReleaseFirebaseConfig --console=plain` | **FAILED** (exit 1, 1 s) | `Falta app/google-services.json para compilar en release. Copia tu google-services.json válido en app/google-services.json.` |
| `./gradlew :app:testDebugUnitTest --console=plain` | **FAILED** (exit 1, 33 s) | `:app:compileDebugKotlin` **OK**. Falla `:app:compileDebugUnitTestKotlin` en `FirebaseConfigurationTest.kt` líneas 30–34, 59–60 (`Unresolved reference 'project_id'`, `'google_app_id'`, `'google_api_key'`, `'gcm_defaultSenderId'`, `'default_web_client_id'`). **0 pruebas ejecutadas.** |
| `./gradlew :app:assembleDebug -PskipVersionBump=true --console=plain` | **BUILD SUCCESSFUL** (exit 0, 10 s) | `bumpAppVersion SKIPPED` (`version.properties` intacto); APK debug compilado y empaquetado. |
| `./gradlew :app:lintDebug --console=plain` | **FAILED** (exit 1, 5 m 2 s) | **`Lint found 7 errors, 138 warnings and 6 hints.`** Errores exactos abajo. |

### Los 7 errores exactos de `:app:lintDebug`
1. `EmbedIframeWebView.kt:538` (**`NewApi`**, 2 reportes): `RenderProcessGoneDetail#didCrash` requiere API 26 (`minSdk = 24`).
2. `PlayerScreen.kt:323` (**`LocalContextConfigurationRead`**): lectura de `LocalContext.current.resources.configuration`.
3. `EpisodeCommentsSection.kt:543` (**`LocalContextGetResourceValueCall`**): `context.getString(R.string.auth_error_cancelled)`.
4. `AuthScreen.kt:316` (**`LocalContextGetResourceValueCall`**) — fuera del alcance del reproductor (preexistente).
5. `ProfileHubScreen.kt:437` (**`LocalContextGetResourceValueCall`**) — fuera del alcance del reproductor (preexistente).
6. `SettingsScreen.kt:318` (**`LocalContextGetResourceValueCall`**) — fuera del alcance del reproductor (preexistente).

**Separación pruebas escritas vs ejecutadas:** 26 archivos de prueba existen en `app/src/test/` (incluyendo `PlayerCoreLogicTest.kt`, `EpisodeCommentsLogicTest.kt`, `PlayerRemediationTest.kt`, `WebEmbedPlayerBridgeTest.kt`, `ServerPriorityAndPrewarmTest.kt`, `CommentBannerPlaybackPolicyTest.kt`). **0 fueron ejecutados** debido a `FirebaseConfigurationTest.kt`.
**Métricas de rendimiento:** **No disponibles** (sin emulador Android, ADB ni dispositivo físico).
**Pruebas de `firestore.rules`:** No ejecutadas (auditoría de solo lectura; emulador Firestore no iniciado).

---

## H. Plan de corrección priorizado

### 1. Prioridad crítica
1. **PC-01 (`H03` / `F2-LINT`)**: Proteger `detail?.didCrash()` con `Build.VERSION.SDK_INT >= Build.VERSION_CODES.O` en `EmbedIframeWebView.kt:538`.
   - *Riesgo:* Ninguno. *Aceptación:* `:app:lintDebug` reporta 0 errores `NewApi`.
2. **PC-02 (`H14` / `SEC-COOKIE`)**: Cambiar `.addInterceptor` a `.addNetworkInterceptor` (o deshabilitar redirecciones cross-host) en `VideoPreloadManager.kt:148` y añadir prueba con `MockWebServer`.
   - *Dependencias:* añadir `mockwebserver` en `testImplementation` (requiere aprobación si se considera dependencia nueva). *Aceptación:* test demuestra que `Cookie` no se envía al host de redirección 302.
3. **PC-03 (`F2-TEST` / `F2-REL`)**: Unificar configuración Firebase (`firebase.json`, `firebase_applet_config.xml`, `FirebaseConfigurationTest.kt`, `README.md`) y aportar `app/google-services.json` real.
   - *Aceptación:* `:app:verifyReleaseFirebaseConfig`, `:app:assembleRelease` y `:app:testDebugUnitTest` pasan al 100%.

### 2. Estabilidad
4. **ES-01 (`H02`)**: En `EmbedIframeWebView.kt` y `PlayerScreen.kt:625`, clasificar errores no HTTP (DNS, connect, SSL, `renderProcessGone`) con `penalizeServer = false` y evaluar re-resolución ante 401/403 caducado.
   - *Aceptación:* tests unitarios de DNS/SSL/renderer-kill/401/403 verifican `penalizeServer == false` donde corresponde.
5. **ES-02 (`H05`)**: Corregir `EmbedIframeWebView.kt:612` eliminando `|| latest.currentTimeSec > 5f` para no abortar la reanudación por un anuncio/intro >5 s.
   - *Aceptación:* test con secuencia anuncio 10 s → contenido 600 s conserva y reanuda en 600 s.
6. **ES-03 (`M05`)**: Evaluar `shouldAutoPlayOnLoad == false` cada vez que se detecta un `<video>` nuevo (no solo una vez a los 1.15 s) en `EmbedIframeWebView.kt:646-656`.
   - *Aceptación:* `<video>` que aparece a los 3 s recibe `Pause` si `shouldAutoPlayOnLoad == false`.
7. **ES-04 (`H10`)**: Hacer síncrono con timeout acotado el guardado de `capturePendingOnClear()` o usar `WorkManager`/alcance de aplicación persistente al salir.
   - *Aceptación:* test verifica persistencia única incluso si `ViewModel` se limpia con inserción lenta.

### 3. Funcionalidad
8. **FU-01 (`H13`)**: Preservar la ruta activa al autenticarse desde `CommentGuestAuthDialog` (ver decisión H.3).
   - *Aceptación:* iniciar sesión desde comentarios permite publicar sin volver a Home.
9. **FU-02 (`H04`)**: Hacer que `PlayerHudOverlay` y `NativeExoPlayerSurface` consuman directamente `AutoNextState` del `PlayerViewModel`, eliminando el estado duplicado local.
   - *Aceptación:* cancelar y llegar al final no avanza en ninguno de los dos motores.
10. **FU-03 (`H01`)**: Añadir indicación visual discreta en el HUD cuando el seek está deshabilitado (`!canSeek`).
    - *Aceptación:* visible sin necesidad de tocar zonas laterales.
11. **FU-04 (`H22` / `F4.1`, `F4.2`, `F4.4`)**: Integrar `MediaSession` (`media3-session`), `RemoteAction` en PiP para iframe y `setScrubbingModeEnabled` durante arrastre.
    - *Aceptación:* auriculares controlan play/pause/seek; PiP iframe tiene controles; arrastre muestra frames.

### 4. Arquitectura
12. **AR-01 (`H17` / `F3.2`)**: Definir interfaz común de motor (`PlaybackEngine`: estado `PlaybackEngineState`, eventos, comandos) con implementaciones para ExoPlayer y WebEmbed; eliminar código muerto y duplicación de `NativeExoPlayerSurface` en `PlayerScreen.kt`.
13. **AR-02 (`F3.3`)**: Extraer configuración de `WebView`, controlador de puente y watchdog de `EmbedIframeWebView.kt` a clases propias.
14. **AR-03 (`F3.5`)**: Hacer `private val repository` en `PlayerViewModel.kt` (y exponer solo métodos/contratos necesarios).
15. **AR-04 (`H06` / `F3.1`)**: Unificar lectura de posición en `ProgressTracker` y persistir posición en `SavedStateHandle`.
16. **AR-05 (`F0.4`)**: Mover/reemplazar `app/docs/player-audit.md` a `docs/player-audit.md` corrigiendo `M02`↔`M23`, `M05` y `M25`.

### 5. Rendimiento
17. **PE-01 (`H19` / `F3.6`)**: Pasar `brightness` como lambda `() -> Float` y leerlo solo donde se pinta para evitar recomponer `PlayerScreen`.
18. **PE-02 (`H20` / `F5.1`)**: Mover `buildThreads` de `toggleLike` a `Dispatchers.Default`, corregir rollback concurrente (`M17`), migrar listeners de `init` a `SharingStarted.WhileSubscribed` y añadir paginación cursor (`orderBy` + `startAfter`) en `EpisodeCommentsRepository`.
19. **PE-03 (`M16`)**: Eliminar el doble `normalizeForInput` (mantener una sola fuente de saneamiento).
20. **PE-04 (`H21` / `F2-LINT`)**: Corregir `LocalContextConfigurationRead` (`PlayerScreen.kt:323`) y `LocalContextGetResourceValueCall` (`EpisodeCommentsSection.kt:543`, y opcionalmente `AuthScreen`/`ProfileHubScreen`/`SettingsScreen`).

### 6. Mejoras adicionales
21. **ME-01 (`F0.5` / `H23`)**: Añadir `LeakCanary` y `StrictMode` (solo `debug`), más `sessionId`/`engine`/`server`/`errorCode` uniformes en `PlayerLogger` y `exo_stats`.
22. **ME-02 (`F2.1`)**: Evaluar actualización de `media3` a `1.11.2` (`StuckPlayerException`) y `androidx.webkit` a `1.17.1`.
23. **ME-03 (`F0.6` / `F2-INST`)**: Capturar línea base y ejecutar matriz manual en dispositivos/emuladores API 24, 28, 31, 34, 36 y 37.
24. **ME-04 (`F1-GIT`)**: Inicializar repositorio Git (si el propietario lo desea) para mantener historial y commits por ID.

---

## I. Decisiones que requieren autorización del propietario

1. **Identidad Firebase real y `app/google-services.json`**: confirmar cuál proyecto/DB es el correcto (`grafenos` vs `platiun` / `gen-lang-client-0750337466` vs `propane-forge-518020-q5`) y aportar `app/google-services.json` real.
2. **Allowlist de modo nativo (`NativeModeAllowlist.allowedHosts`)**: definir hosts permitidos y confirmar autorización de los proveedores.
3. **Flujo de autenticación desde comentarios (`H13`)**: aprobar refactorización de `AppAuthGate` en `MainActivity.kt` para no destruir `NavController` al iniciar sesión desde comentarios.
4. **Audio en segundo plano (`F4.6` / `MediaSessionService`)**: confirmar si se desea añadir servicio en primer plano `mediaPlayback`.
5. **Soporte DASH (`F4.5`)**: confirmar si se descarta definitivamente o se agrega `media3-exoplayer-dash`.
6. **Nuevas dependencias de calidad/multimedia**: autorizar `media3-session`, `mockwebserver` (`testImplementation`), `leakcanary-android` (`debugImplementation`) y eventual actualización a `media3 1.11.2` / `webkit 1.17.1`.
7. **Corrección de Lint fuera del reproductor**: confirmar si también se corrigen los 3 `LocalContextGetResourceValueCall` de `AuthScreen.kt`, `ProfileHubScreen.kt` y `SettingsScreen.kt`.

---

## DEUDA DE IMPLEMENTACIÓN REAL

| Prioridad | ID | Estado actual | Tarea pendiente | Archivos principales | Bloqueador / Dependencia |
| --- | --- | --- | --- | --- | --- |
| P0 — Crítica | H03 / F2-LINT | `FALLIDO` | Proteger `RenderProcessGoneDetail#didCrash` para API 24–25 | `EmbedIframeWebView.kt:538` | Ninguno |
| P0 — Crítica | H14 / SEC-COOKIE | `FALLIDO` | Cambiar interceptor de `Cookie` a `addNetworkInterceptor` (o bloquear 302 cross-host) + test `MockWebServer` | `VideoPreloadManager.kt:148`, `gradle/libs.versions.toml` | Autorización dep. `mockwebserver` |
| P0 — Crítica | F2-TEST / F2-REL | `FALLIDO` / `BLOQUEADO` | Alinear proyecto Firebase en 4 archivos, aportar `google-services.json`, ejecutar 26 archivos de test y release R8 | `firebase.json`, `firebase_applet_config.xml`, `FirebaseConfigurationTest.kt`, `README.md` | Propietario |
| P0 — Crítica | H02 | `FALLIDO` | No penalizar servidor en DNS/connect/SSL/renderer-kill; re-resolver 401/403; validar modo avión 60 s | `EmbedIframeWebView.kt`, `PlayerScreen.kt`, `PlaybackFailureClassifier.kt` | F2-TEST |
| P0 — Crítica | H13 | `FALLIDO` | Mantener ruta activa al iniciar sesión desde comentarios | `MainActivity.kt:175,197`, `EpisodeCommentsSection.kt` | Autorización propietario |
| P1 — Estabilidad | H05 | `PARCIAL` | Quitar `\|\| latest.currentTimeSec > 5f` en verificación de seek inicial | `EmbedIframeWebView.kt:612` | F2-TEST |
| P1 — Estabilidad | M05 | `FALLIDO` | Aplicar `Pause` a `<video>` tardío cuando `shouldAutoPlayOnLoad == false` | `EmbedIframeWebView.kt:646-656` | F2-TEST |
| P1 — Estabilidad | H10 | `PARCIAL` | Garantizar persistencia de segmento final en `onCleared()` | `PlayerViewModel.kt`, `PlaybackSessionTracker.kt` | F2-TEST |
| P1 — Estabilidad | H08 / H09 | `PARCIAL` | Verificar `ON_STOP`/PiP/multiventana/`FLAG_KEEP_SCREEN_ON` en API 24–36 | `PlayerScreen.kt`, `EmbedIframeWebView.kt` | Dispositivo/emulador |
| P1 — Estabilidad | H11 / H15 / H16 / H12 | `PARCIAL` | Ejecutar tests existentes y probar watchdog/toque directo/failover/borradores | `PlayerCoreLogicTest.kt`, `EpisodeCommentsLogicTest.kt`, `EmbedIframeWebView.kt` | F2-TEST + dispositivo |
| P1 — Funcionalidad | H01 | `PARCIAL` | Mostrar indicación visible cuando seek esté deshabilitado; ejecutar test | `PlayerHudOverlay.kt` | F2-TEST |
| P1 — Funcionalidad | H04 | `PARCIAL` | Unificar estado Auto-Next desde `PlayerViewModel` en `PlayerHudOverlay` y nativo | `PlayerHudOverlay.kt`, `PlayerScreen.kt`, `PlayerViewModel.kt` | F2-TEST |
| P1 — Funcionalidad | H07 | `PARCIAL` | Evaluar helpers Media3 Play/Pause y probar buffering lento | `PlayerScreen.kt`, `EmbedIframeWebView.kt` | Dispositivo |
| P1 — Funcionalidad | H21 / F6.1 | `PARCIAL` | Corregir `LocalContextConfigurationRead`, adoptar `WindowSizeClass`, persistir posición en `SavedStateHandle`, probar foldable/tablet | `PlayerScreen.kt:323`, `PlayerViewModel.kt` | Emulador foldable/tablet |
| P1 — Funcionalidad | F2-LINT (UI) | `FALLIDO` | Corregir `LocalContextGetResourceValueCall` en `EpisodeCommentsSection.kt:543` (+ 3 pantallas si se autoriza) | `EpisodeCommentsSection.kt`, `AuthScreen.kt`, `ProfileHubScreen.kt`, `SettingsScreen.kt` | Autorización para 3 pantallas |
| P1 — Arquitectura | H17 / F3.2 | `NO IMPLEMENTADO` | Implementar interfaz común de motor (`PlaybackEngine`) y eliminar `PlaybackEngineState` muerto y duplicación en `PlayerScreen` | `PlaybackEngineState.kt`, `PlayerScreen.kt`, `PlayerViewModel.kt` | Ninguno |
| P1 — Arquitectura | F3.3 | `NO IMPLEMENTADO` | Extraer config WebView, puente y watchdog de `EmbedIframeWebView.kt` | `EmbedIframeWebView.kt` | F3.2 |
| P1 — Arquitectura | F3.5 | `PARCIAL` | Hacer `private val repository` en `PlayerViewModel` | `PlayerViewModel.kt:62` | Ninguno |
| P1 — Arquitectura | H06 / F3.1 | `PARCIAL` | Eliminar copias redundantes de posición en composables | `PlayerScreen.kt`, `EmbedIframeWebView.kt`, `ProgressTracker.kt` | F3.2 |
| P1 — Arquitectura | F0.4 | `PARCIAL` | Consolidar `docs/player-audit.md` corrigiendo `M02`/`M23`/`M05`/`M25` | `app/docs/player-audit.md` → `docs/player-audit.md` | Ninguno |
| P1 — Gobernanza | F1-GIT | `NO IMPLEMENTADO` | Inicializar Git si se requieren commits por ID | Raíz del proyecto | Autorización propietario |
| P1 — Gobernanza | A01 | `BLOQUEADO` | Recuperar Prompt 1 original si existe copia externa | N/A | Propietario |
| P2 — Multimedia | F4.1 | `NO IMPLEMENTADO` | Integrar `MediaSession` (`media3-session`) | `gradle/libs.versions.toml`, `PlayerScreen.kt` | Autorización dependencia |
| P2 — Multimedia | F4.2 | `PARCIAL` | Añadir `RemoteAction` en PiP para iframe | `PlayerScreen.kt` | Ninguno |
| P2 — Multimedia | F4.3 | `PARCIAL` | Evaluar `CuesState` y validar muestra HLS+WebVTT | `PlayerScreen.kt`, `NativePlayerSupport.kt` | Dispositivo |
| P2 — Multimedia | F4.4 | `NO IMPLEMENTADO` | Implementar `setScrubbingModeEnabled` al arrastrar seek bar | `PlayerScreen.kt`, `PlayerHudOverlay.kt` | Ninguno |
| P2 — Multimedia | F4.6 | `BLOQUEADO` | `MediaSessionService` (audio en segundo plano) | `AndroidManifest.xml`, módulo player | Autorización propietario |
| P2 — Rendimiento | H19 / F3.6 | `PARCIAL` | Diferir lectura de `brightness` con `() -> Float` | `PlayerScreen.kt`, `PlayerHudOverlay.kt` | Ninguno |
| P2 — Rendimiento | H20 / F5.1 / M17 | `PARCIAL` | `buildThreads` off-main en `toggleLike`, rollback seguro, `WhileSubscribed`, paginación cursor `orderBy`+`startAfter` | `EpisodeCommentsViewModel.kt`, `EpisodeCommentsRepository.kt` | Índices Firestore |
| P2 — Rendimiento | M16 | `PARCIAL` | Eliminar doble llamada a `CommentSanitizer.normalizeForInput` | `CommentComposerBar.kt`, `EpisodeCommentsViewModel.kt` | Ninguno |
| P2 — Observabilidad | F0.5 / H23 | `PARCIAL` | Añadir `LeakCanary`/`StrictMode` debug y `sessionId`/`engine`/`server` en logs | `gradle/libs.versions.toml`, `KoriAnimeApp.kt`, `PlayerLogger.kt`, `PlayerScreen.kt` | Autorización dependencia |
| P2 — Dependencias | F2.1 | `NO IMPLEMENTADO` | Evaluar Media3 `1.11.2` (`StuckPlayerException`) y `androidx.webkit` `1.17.1` | `gradle/libs.versions.toml` | Autorización propietario |
| P2 — Validación | F0.6 / F2-INST | `BLOQUEADO` | Medir línea base, 500/100 comentarios y matriz API 24–37 | Dispositivo / emulador | Entorno Android |
| P2 — Opcional | F4.5 | `DESCARTADO` | Soporte DASH (`.mpd`) — solo si se decide resolver DASH | `gradle/libs.versions.toml`, `PlayerScreen.kt` | Autorización propietario |
| P2 — Pruebas | M01, M04, M06, M07, M10, M14, M18, M19, M24, M25, M26 | `PARCIAL` | Ejecutar tests unitarios y validar manualmente en dispositivo | Suite `app/src/test/` y matriz manual | F2-TEST + dispositivo |
