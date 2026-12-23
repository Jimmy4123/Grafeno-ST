# Prompt: Finalizar configuración y pruebas del sistema de Notificaciones y Eventos

Asume que la base de datos real de Firebase/Firestore de este proyecto ya está configurada, conectada y en funcionamiento. Tu objetivo es completar únicamente el despliegue de reglas, validación de esquema, pruebas y verificación funcional del sistema de **Eventos (incluyendo Actualizaciones)** y **Notificaciones en tiempo real**.

## 1. Colecciones y esquema en Firestore

Verifica y despliega la configuración actualizada en `firestore.rules` para las siguientes colecciones:

1. **`/global_events/{eventId}`** (lectura pública; escritura limitada a `canManageEvents`):
   - Campos nuevos opcionales (compatibles con documentos previos):
     - `displayLocations`: lista de valores permitidos (`HOME`, `PROFILE`, `STORE`, `SEARCH`, `COLLECTION`, `STATS`)
     - `eventType`: `ANNOUNCEMENT` | `UPDATE`
     - `targetVersionName`: string (máx. 24 caracteres, ej. `"19.3"`)
     - `targetVersionCode`: entero opcional (`0`–`1_000_000`)
     - `hideIfUpToDate`: boolean
     - `githubUrl`: URL pública `https://` válida o vacía
     - `secondaryCtaLabel`: string (máx. 24 caracteres, ej. `"MediaFire"`, `"Drive"`, `"MEGA"`)
     - `secondaryCtaUrl`: URL pública `https://` válida o vacía
   - Audiencia: `ALL`, `SIGNED_IN`, `GUESTS_ONLY` (con compatibilidad de lectura para `NEW_USERS`).
   - CTA: `NONE`, `STORE`, `PROFILE`, `ANIME`, `EXTERNAL_URL` (validando `https://` público).

2. **`/broadcast_notifications/{notifId}`** (lectura pública para todos/invitados/registrados; escritura limitada a `canManageEvents`):
   - Campañas en tiempo real para `ALL`, `SIGNED_IN` y `GUESTS_ONLY`.

3. **`/users/{userId}/direct_notifications/{notifId}`** (lectura exclusiva para el dueño `userId` o staff con `canManageEvents`; escritura limitada a `canManageEvents`):
   - Campañas en tiempo real dirigidas a un usuario específico (`SPECIFIC_USER`).

4. **`/admin_notification_log/{notifId}`** (lectura y escritura exclusivas para staff con `canManageEvents`):
   - Historial unificado de campañas globales y directas para supervisión, parada remota y eliminación.

> **Nota sobre índices:** las consultas actuales (`orderBy("createdAtMs", DESC)` con `limit`) usan índices automáticos de un solo campo en Firestore; no requieren índices compuestos adicionales en `firestore.indexes.json`.

## 2. Despliegue de reglas

1. Despliega el archivo `firestore.rules` actualizado al proyecto/base de datos real activa.
2. Verifica que el despliegue finalice sin errores de sintaxis ni permisos.

## 3. Pruebas automatizadas

1. **Pruebas de reglas de Firestore (`firestore.test.js`):**
   - Asegúrate de tener instaladas las dependencias de desarrollo (`npm install`).
   - Ejecuta el emulador de Firestore con las pruebas (`firebase emulators:exec --only firestore "node --test firestore.test.js"`).
   - Confirma que pasen los casos nuevos:
     - `GlobalEvents Update type: enforces HTTPS URLs and valid displayLocations` (acepta URLs `https://` y ubicaciones válidas; rechaza `javascript:`, `http://` y ubicaciones desconocidas).
     - `Notifications: broadcast public read, direct privacy isolation, admin log restricted, burst caps enforced` (aislamiento de `direct_notifications`, bloqueo de `admin_notification_log` a usuarios/invitados, y límites `repeatCount <= 5` y `repeatIntervalMs >= 3000`).

2. **Pruebas unitarias de dominio (`app/src/test/java/com/example/EventsAndNotificationsDomainTest.kt`):**
   - Ejecuta la clase de pruebas:
     `./gradlew :app:testDebugUnitTest --tests "com.example.EventsAndNotificationsDomainTest"`
   - Confirma que pasen:
     - `appVersionMatcher_comparesNumericSegmentsAndCodes`
     - `globalEvent_filtersByLocationAudienceAndUpdateVersion`
     - `remoteNotificationCampaign_respectsAudienceStoppedAndVersion`

## 4. Comprobaciones de integración en ejecución

Valida manualmente en la app conectada a la base de datos real:

1. **Eventos y Actualizaciones (`AdminConsoleRoute` → pestaña Eventos):**
   - Crear un evento de tipo **Actualización** con versión superior a la instalada (`BuildConfig.VERSION_NAME` / `BuildConfig.VERSION_CODE`), enlace de **GitHub**, nombre y enlace del segundo botón (`MediaFire`, `Drive`, etc.) y ubicaciones (`HOME`, `PROFILE`, `STORE`, `SEARCH`, `COLLECTION`, `STATS`).
   - Verificar que se muestre únicamente en las secciones seleccionadas y que ambos botones abran sus enlaces `https://` en el navegador externo.
   - Activar **"Ocultar a usuarios ya actualizados"**, fijar la versión objetivo igual o menor a la instalada y comprobar que el banner desaparezca automáticamente; desactivarlo y comprobar que vuelva a mostrarse.
   - Probar el botón de duplicar evento y confirmar que crea un borrador inactivo editable.

2. **Centro de Notificaciones (`AdminEventsTab` → botón Notificaciones → `AdminNotificationsRoute`):**
   - Confirmar que se mantienen visibles la barra superior de KPIs y el dock inferior del panel admin, y que el botón de volver está arriba a la derecha regresando a la pestaña Eventos.
   - Probar **"Probar aquí"** para cada estilo (`TOP_ISLAND`, `TOP_BANNER`, `BOTTOM_SNACKBAR`, `SIDE_PANEL`, `TILTED_STICKER`) y validar que `BOTTOM_SNACKBAR` se alinea abajo sin tapar el dock.
   - Enviar una campaña `broadcast` a `ALL` y otra dirigida a un usuario concreto (`SPECIFIC_USER`): verificar entrega inmediata en tiempo real, no repetición al reiniciar la app (deduplicación en `UserPreferencesRepository`) y aislamiento entre usuarios.
   - Enviar una ráfaga controlada (`x3`, pausa `5s`) y usar **Detener** desde el historial para confirmar la cancelación inmediata de los envíos restantes.
   - Activar **"Mostrar dentro del reproductor"** y comprobar que la notificación aparece en pantalla completa mientras permanece pausada en modo PiP.
   - Enviar una notificación con tipo **Actualización** + versión objetivo y confirmar el ocultamiento automático cuando el dispositivo ya está actualizado.

3. **Permisos de rol delegado (si aplica):**
   - Verificar que una cuenta con `canManageEvents = true` puede crear/editar/detener eventos y notificaciones, mientras que una cuenta sin ese permiso recibe denegación en Firestore.

## 5. Criterio de cierre y entrega

Reporta al finalizar:
1. Resultado del despliegue de `firestore.rules`.
2. Salida de `node --test firestore.test.js` y `EventsAndNotificationsDomainTest`.
3. Resultado de cada verificación funcional en la app real (con evidencia concreta o indicando si algún paso quedó pendiente de probar en dispositivo físico).
