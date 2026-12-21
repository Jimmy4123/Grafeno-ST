# Guía paso a paso: cierre de la fase de Economía y despliegue de `firestore.rules`

Esta guía reúne los pasos exactos para validar, endurecer, probar y desplegar las reglas de Cloud Firestore y la configuración inicial de la economía de **Grafeno ST** sin cometer errores. Todo está alineado con los archivos actuales del proyecto.

---

## 0. Datos exactos del proyecto (verificados)

Antes de ejecutar comandos, ten a mano estos valores reales del repositorio:

| Concepto | Valor exacto |
| --- | --- |
| Base de datos Firestore (nombrada) | `ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190` |
| Recurso Android del ID de base | `R.string.firestore_database_id` (`app/src/main/res/values/firebase_applet_config.xml`) |
| Archivo de reglas | `firestore.rules` (en la raíz del proyecto) |
| Configuración de CLI / emulador | `firebase.json` (una sola entrada apuntando a la base nombrada, puerto `8085`) |
| Pruebas de reglas | `firestore.test.js` |
| Correo super administrador | `saoblood77@gmail.com` (exige `email_verified == true` en reglas) |
| Documento de parámetros económicos | `app_config/economy` |

> **Regla crítica:** este proyecto **NO** usa la base `(default)`. Tanto los despliegues como las revisiones en Firebase Console deben apuntar siempre a `ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190`.

---

## 1. Colecciones y subcolecciones de la nueva economía

Confirma que todas están declaradas en `firestore.rules` (ya incluidas en el archivo actual):

### Subcolecciones privadas bajo `/users/{userId}/`
- `economy_ledger/{entryId}` — libro contable inmutable (`update, delete: false`).
- `economy_wallet_ext/{docId}` — estado extendido (`docId == 'state'`), créditos/gastos extra, regalos, custodia de subastas, temporada y cosméticos equipados.
- `mission_claims/{claimId}` — recibos idempotentes de misiones reclamadas (`update, delete: false`).
- `gift_limits/{dayKey}` — topes diarios antifraude de envío y recepción de regalos P2P.

### Colecciones globales
- `economy_leaderboards/{userId}` — clasificación pública sin PII y fuente de rangos en comentarios/perfil.
- `economy_seasons/{seasonId}` — temporadas configuradas por administración.
- `economy_missions/{missionId}` — misiones/contratos (sin disparadores por cantidad de comentarios).
- `point_gifts/{giftId}` — historial inmutable de regalos P2P (`update, delete: false`).
- `community_polls/{pollId}` y `poll_votes/{voteId}` (`voteId = {pollId}__{uid}`).
- `exclusive_events/{eventId}` y `event_entries/{entryId}` (`entryId = {eventId}__{uid}`).
- `community_clubs/{clubId}` y `club_memberships/{membershipId}` (`membershipId = {clubId}__{uid}`).
- `auctions/{auctionId}` y `auction_bids/{bidId}` (pujas inmutables).
- `economy_adjustments/{adjustmentId}` — registro inmutable de emisiones y quemas manuales de administración.

---

## 2. Paso 1: revisar el estado de seguridad antes de publicar

Las reglas actuales en `firestore.rules` ya incluyen las 17 rutas nuevas y bloquean por defecto (`match /{document=**} { allow read, write: if false; }`). Sin embargo, antes de abrir la economía a usuarios reales en producción, conviene conocer y corregir estos puntos detectados en la revisión del archivo actual:

| Ruta en `firestore.rules` | Riesgo actual | Mejora recomendada antes de producción |
| --- | --- | --- |
| `/point_gifts/{giftId}` | `allow list: if isSignedIn();` permite listar regalos ajenos. | Restringir `list` a `resource.data.senderId == request.auth.uid \|\| resource.data.receiverId == request.auth.uid \|\| hasAdminCap('canManageEconomy') \|\| hasAdminCap('canViewAuditLogs')`. Las consultas en `EconomySocialRepository.kt` y `AdminEconomyOpsRepository.kt` ya filtran por `senderId`, `receiverId` o `flaggedAnomaly`. |
| `/poll_votes/{voteId}` y `/event_entries/{entryId}` | `allow list: if isSignedIn();` permite listar votos/inscripciones de otros usuarios. | Restringir `list` a `resource.data.userId == request.auth.uid \|\| hasAdminCap('canManageEconomy') \|\| hasAdminCap('canManageEvents')`. Las consultas ya usan `.whereEqualTo("userId", userId)`. |
| `/users/{userId}/economy_wallet_ext/{docId}` | `allow update` permite a terceros incrementar `giftsReceivedPoints` o `auctionRefundPoints` sin verificar un documento padre (`point_gifts` o `auctions`) en la misma transacción. | Validar con `existsAfter`/`getAfter` el recibo de regalo o subasta correspondiente, o mover créditos entre usuarios a Cloud Functions. |
| `/users/{userId}/economy_ledger/{entryId}` | El propio usuario puede crear entradas en su historial. | Aceptable en fase de validación interna; para integridad contable estricta en producción, delegar emisiones/ajustes a backend confiable (Cloud Functions). |
| Listas blancas `keys().hasOnly([...])` | Varias colecciones nuevas validan campos individuales sin cerrar claves extra. | Añadir `incoming().keys().hasOnly([...])` a todas las colecciones nuevas en `firestore.rules` para impedir campos basura. |
| `economy_wallet_ext` y `gift_limits` (`allow get`) | Cualquier usuario autenticado puede consultar el estado extendido o tope diario de otro usuario por ID. | Mantenerlo solo si el flujo cliente-a-cliente valida el tope desde el emisor; si pasas regalos a Cloud Functions, ciérralo a `isOwner(userId) \|\| hasAdminCap(...)`. |

> **No debilites reglas** si aparece `PERMISSION_DENIED`: revisa primero qué campo sobra, qué tipo cambió (`Int` vs `Long` vs `Double`), o si falta un `.whereEqualTo(...)` en la consulta.

---

## 3. Paso 2: añadir pruebas de la nueva economía en `firestore.test.js`

Actualmente `firestore.test.js` cubre las colecciones base hasta el borrado de cuenta, pero **no incluye aún** casos para las 17 colecciones/subcolecciones de economía.

Antes de desplegar a producción, agrega al final de `firestore.test.js` al menos estos escenarios:

1. **Sin sesión (`unauthenticatedContext`)**:
   - Deniega leer/escribir `economy_ledger`, `economy_wallet_ext`, `mission_claims`, `gift_limits`, `point_gifts`, `poll_votes`, `event_entries`, `economy_adjustments`.
   - Permite leer `economy_leaderboards`, `economy_seasons`, `economy_missions`, `community_polls`, `exclusive_events`, `community_clubs`, `auctions`.
2. **Aislamiento entre usuarios (`alice` vs `bob`)**:
   - `bob` no puede leer `economy_ledger` ni `mission_claims` de `alice`.
   - `bob` no puede modificar `equippedTitle`, `activeClubId` ni `extraSpentPoints` en `economy_wallet_ext` de `alice`.
   - Nadie puede `update` o `delete` documentos inmutables (`economy_ledger`, `mission_claims`, `point_gifts`, `auction_bids`, `economy_adjustments`).
3. **Regalos P2P (`point_gifts`)**:
   - Falla si `senderId != auth.uid`.
   - Falla si `receiverId == senderId` (autorregalo).
   - Falla si `amountPoints <= 0` o `> 10000`.
   - Falla si el usuario tiene sanción (`blockAppAccess` o `blockStoreAccess`).
4. **Misiones (`economy_missions` y `mission_claims`)**:
   - Usuario normal no puede crear/editar/borrar `economy_missions`.
   - Admin con `canManageEconomy` no puede crear misión con un `triggerType` fuera de la lista permitida (por ejemplo, conteo de comentarios).
   - Reclamación duplicada con el mismo `claimId` falla.
5. **Votaciones, eventos, clubes y subastas**:
   - `poll_votes`: falla si `voteId != pollId + '__' + uid` o si `votesCast > 20`.
   - `event_entries`: falla si `entryId != eventId + '__' + uid`.
   - `community_clubs`: en `create`, falla si `membersCount != 1` o `ownerId != uid`.
   - `auctions`: falla puja menor a `startingBid` (si `bidsCount == 0`) o menor a `currentBid + minIncrement`, y falla si `status != 'ACTIVE'`.
6. **Ajustes administrativos (`economy_adjustments`)**:
   - Usuario normal no puede leer ni crear ajustes.
   - Admin con `canManageEconomy` o `canGrantRewards` puede crear `EMIT` o `BURN` con `reason` entre 4 y 240 caracteres, y nadie puede editarlo ni borrarlo después.

---

## 4. Paso 3: ejecutar pruebas locales sin tocar producción

### 4.1. Pruebas unitarias de Android (lógica de negocio y rangos)

Desde la raíz del proyecto:

```bash
./gradlew :app:testDebugUnitTest
```

Resultado esperado: `BUILD SUCCESSFUL` sin fallos en `EconomyCalculatorsTest` ni en el resto de pruebas.

### 4.2. Verificación de compilación Kotlin

```bash
./gradlew :app:compileDebugKotlin
```

Resultado esperado: `BUILD SUCCESSFUL`.

### 4.3. Pruebas de `firestore.rules` con el emulador local

Comprueba que `firebase.json` tenga **exactamente una** entrada en `"firestore"` con `"database": "ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190"` y puerto `8085`.

En la **terminal 1** (dejar abierta):

```bash
firebase emulators:start --only firestore
```

En la **terminal 2**:

```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

> **Error común:** si el emulador corre en otro puerto o faltó `FIRESTORE_EMULATOR_HOST`, las pruebas fallan por conexión rechazada. Si falla una regla específica, corrígela antes de pasar al despliegue.

---

## 5. Paso 4: desplegar `firestore.rules` a la base nombrada correcta

En sesiones automatizadas puede aparecer `The caller does not have permission` al desplegar reglas de forma remota. Haz el despliegue desde tu propia cuenta con permisos de propietario/editor en Firebase mediante cualquiera de estas dos opciones:

### Opción A — Firebase CLI (recomendada)

1. Inicia sesión con tu cuenta administradora:
   ```bash
   firebase login
   ```
2. Verifica el proyecto activo (reemplaza `<TU_PROJECT_ID>` si no está seleccionado):
   ```bash
   firebase projects:list
   firebase use <TU_PROJECT_ID>
   ```
3. Simula el despliegue para detectar errores de sintaxis antes de publicar:
   ```bash
   firebase deploy --only firestore:rules --dry-run
   ```
4. Si `--dry-run` termina sin errores, publica las reglas:
   ```bash
   firebase deploy --only firestore:rules
   ```

> `firebase.json` ya vincula `firestore.rules` a la base `ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190`, así que **no** se sobrescribirá `(default)`.

### Opción B — Firebase Console (manual)

1. Abre **Firebase Console → Build → Firestore Database**.
2. En el selector de base de datos (arriba), elige **`ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190`**.
   - **Cuidado:** verifica que no diga `(default)`.
3. Ve a la pestaña **Rules**.
4. Copia **íntegro** el contenido local de `firestore.rules` y pégalo reemplazando el anterior.
5. Pulsa **Publish** (Publicar) y confirma que no aparezcan errores de compilación.

---

## 6. Paso 5: índices de Firestore

Las consultas actuales en `app/src/main/java/com/example/data/remote/firebase/economy/` usan filtros simples (`whereEqualTo`) **o** un único `orderBy` por consulta:

- `economy_leaderboards`: `orderBy` por `lifetimeEarned`, `publicBalanceSort`, `collectiblesCount`, `giftedPointsTotal`, `seasonPoints` o `tradeVolumePoints`.
- `economy_ledger`: `orderBy("createdAtMs", DESC)`.
- `economy_adjustments`: `orderBy("createdAtMs", DESC)`.
- `auctions`: `orderBy("updatedAtMs", DESC)`.
- `point_gifts`: `whereEqualTo("receiverId", uid)`, `whereEqualTo("senderId", uid)` o `whereEqualTo("flaggedAnomaly", true)`.
- `poll_votes`, `event_entries`, `club_memberships`: `whereEqualTo("userId", uid)`.
- `auction_bids`: `whereEqualTo("auctionId", auctionId)`.

Por esta razón **no necesitas índices compuestos** por ahora (Firestore crea automáticamente los índices de un solo campo).

Si en el futuro combinas `.whereEqualTo(...)` con `.orderBy(...)` sobre otro campo distinto, el logcat de Android imprimirá un enlace directo `https://console.firebase.google.com/...` para crear el índice compuesto en la base `ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190`.

---

## 7. Paso 6: inicialización desde el panel de administración

Una vez publicadas las reglas, entra en la app **Grafeno ST** con la cuenta super administradora (`saoblood77@gmail.com`):

1. **Panel Admin → Economía → Parámetros**
   - Verifica y guarda `app_config/economy` al menos una vez para dejar persistidos los nuevos campos:
     - `giftMaxSingleAmount`, `giftDailySendCap`, `giftDailyReceiveCap`, `giftCooldownSeconds`, `giftAnomalyThreshold`.
     - `pollDefaultMaxVotes`.
     - `clubCreateCost`, `clubExpandSlotCost`.
     - `auctionMinIncrementPercent`: en la interfaz se edita como **entero de `1` a `50` (%)**, y se guarda en Firestore como fracción **`0.01` a `0.50`**. No edites ese campo manualmente en consola con valor `5` (sería 500%); usa `0.05` para 5%.
     - `activeSeasonId`: coincide con el ID de la temporada activa que crees.
2. **Panel Admin → Economía → Contenido**
   - Crea 1 temporada con estado `ACTIVE` (por ejemplo, `season_2025_q1` o el nombre que definas).
   - Publica las misiones iniciales (verifica que no haya incentivos de spam por comentarios).
   - Crea 1 votación comunitaria, 1 evento exclusivo y 1 subasta de prueba (si deseas probar pujas reales).
3. **Panel Admin → Economía → Inflación**
   - Confirma que carguen las métricas globales, la lista de regalos marcados por anomalía y el historial de ajustes sin errores `PERMISSION_DENIED`.

---

## 8. Paso 7: pruebas manuales de extremo a extremo (con 2 cuentas)

Prueba con la cuenta admin y con una cuenta normal secundaria (nunca usando autenticación anónima):

- [ ] **Perfil y comentarios**: aparece el rango económico correcto (según puntos históricos, no saldo actual), título equipado y color de nombre.
- [ ] **Gasto sin perder prestigio**: al comprar en la tienda o votar, baja el saldo disponible pero **no** baja el rango económico ni los puntos históricos.
- [ ] **Misiones**: reclamar una misión una vez otorga puntos y crea recibo en `mission_claims`; intentar reclamarla otra vez no duplica la recompensa.
- [ ] **Regalos P2P**:
  - Enviar dentro del límite funciona y actualiza `gift_limits/{dayKey}` y ambos historiales.
  - Enviar a uno mismo falla.
  - Enviar superando el tope diario o antes del cooldown se rechaza.
  - Superar `giftAnomalyThreshold` marca `flaggedAnomaly = true` y aparece en la pestaña `Inflación` del admin.
- [ ] **Votaciones**: el usuario no puede superar `maxVotesPerUser`.
- [ ] **Clubes**: crear club descuenta `clubCreateCost`, deja `membersCount == 1` y permite unirse/salir sin bajar de 1 miembro.
- [ ] **Subastas**: ofertar menos de la puja mínima siguiente se rechaza; ser superado devuelve puntos vía reembolso (`AUCTION_REFUND`); pausar/cerrar/cancelar desde admin cambia el estado correctamente.
- [ ] **Privacidad en Ajustes**: desactivar `Mostrar saldo públicamente` oculta el saldo en `public_profiles` / `economy_leaderboards` (`publicBalanceSort == 0`) y en el perfil público.
- [ ] **Borrado de cuenta**: verifica si en la app también se eliminan o limpian las nuevas subcolecciones del usuario (`economy_ledger`, `economy_wallet_ext`, `mission_claims`, `gift_limits`) si decides ampliar el flujo descrito en `BORRAR_CUENTA_GUIA.md`.

---

## 9. Tabla rápida de errores comunes y solución

| Síntoma / Error | Causa probable | Solución |
| --- | --- | --- |
| `The caller does not have permission` al desplegar reglas | Sesión o entorno sin rol IAM para publicar reglas en Firebase. | Ejecutar `firebase login` y `firebase deploy --only firestore:rules` localmente, o publicar desde Firebase Console. |
| `PERMISSION_DENIED` tras publicar reglas | Se publicó en `(default)` en lugar de `ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190`. | Repetir el despliegue verificando `database` en `firebase.json` y el selector superior en Console. |
| `PERMISSION_DENIED` en `economy_leaderboards` o `point_gifts` | `email_verified` falso en cuenta admin, o usuario sancionado (`blockAppAccess` / `blockStoreAccess`). | Revisar estado del usuario en `user_bans/{uid}` y usar cuenta verificada con Google Sign-In. |
| Incremento mínimo de subasta desproporcionado | Se editó `auctionMinIncrementPercent` en consola como `5` en vez de `0.05`. | Guardarlo siempre desde el panel admin o usar fracción decimal entre `0.01` y `0.50`. |
| `FAILED_PRECONDITION: requires an index` | Se añadió una consulta nueva combinando `whereEqualTo` + `orderBy` en campos distintos. | Crear el índice compuesto exacto en la base nombrada desde el enlace del error. |
| `firestore.test.js` pasa pero falla en producción | `firebase.json` tiene más de una base o el test no cubre la colección nueva. | Dejar una sola base en `firebase.json` y añadir los casos de la Sección 3. |

---

## 10. Checklist final para dar por cerrada la fase

- [ ] `./gradlew :app:testDebugUnitTest` → `BUILD SUCCESSFUL`.
- [ ] `./gradlew :app:compileDebugKotlin` → `BUILD SUCCESSFUL`.
- [ ] Endurecimiento de `list` en `point_gifts`, `poll_votes` y `event_entries` (Sección 2) aplicado o planificado antes del lanzamiento público.
- [ ] Nuevos casos de economía añadidos a `firestore.test.js` y pasando en emulador (`127.0.0.1:8085`).
- [ ] `firestore.rules` desplegado en `ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190` (no en `(default)`).
- [ ] `app_config/economy` guardado desde el panel admin con temporada activa y parámetros verificados.
- [ ] Flujo completo probado con 2 cuentas (admin + usuario normal) sin errores `PERMISSION_DENIED` ni duplicación de puntos.
