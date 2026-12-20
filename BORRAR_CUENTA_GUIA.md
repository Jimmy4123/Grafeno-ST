# Guía de finalización y mantenimiento: Borrar cuenta

Documento técnico para completar el despliegue, validar el flujo en producción y evitar regresiones en seguridad, datos o autenticación.

---

## 1. Estado actual de la implementación

El código de la app y las reglas de seguridad ya están implementados, compilados y verificados en emulador local.

| Componente | Archivo | Estado |
|---|---|---|
| Reglas de seguridad Firestore | `firestore.rules` | Actualizado y probado (24/24 tests en verde) |
| Pruebas de reglas | `firestore.test.js` | Test #24 agregado y pasando |
| Textos de interfaz (ES) | `app/src/main/res/values/strings.xml` | Completo |
| Re-autenticación con Google | `app/src/main/java/com/example/ui/auth/GoogleAuthHelper.kt` (`reauthenticateWithGoogle`) | Completo |
| Borrado en Firestore | `app/src/main/java/com/example/data/remote/firebase/FirestoreSyncRepository.kt` (`deleteAllUserCloudData`) | Completo |
| Coordinación de sesión y Room | `app/src/main/java/com/example/data/remote/firebase/FirestoreSyncCoordinator.kt` (`deleteAccountData`, `wipeLocalAccountData`) | Completo |
| Limpieza de DataStore | `app/src/main/java/com/example/data/local/UserPreferencesRepository.kt` (`wipeAllAccountLocalData`) | Completo |
| Exposición en repositorio | `app/src/main/java/com/example/data/repository/AnimeRepository.kt` (`deleteCloudAccountData`, `wipeAllLocalAccountData`) | Completo |
| Orquestación UI / Auth | `app/src/main/java/com/example/ui/screens/settings/SettingsViewModel.kt` (`deleteAccount`) | Completo |
| UI Zona de peligro y alerta | `app/src/main/java/com/example/ui/screens/settings/SettingsScreen.kt` | Completo |
| **Despliegue de reglas en Firebase** | **Proyecto remoto** | **PENDIENTE** (el entorno devolvió `The caller does not have permission`) |

---

## 2. Datos exactos del proyecto (verificar antes de ejecutar)

- **Project ID:** `gen-lang-client-0750337466` (definido en `app/google-services.json`)
- **Firestore Database ID:** `ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190` (definido en `firebase.json` y `app/src/main/res/values/firebase_applet_config.xml`)
- **Puerto del emulador local:** `127.0.0.1:8085` (definido en `firebase.json`)

> **Importante:** este proyecto usa una base de datos Firestore **con nombre propio**, no `(default)`. Al desplegar o revisar datos en Firebase Console, selecciona siempre `ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190`.

---

## 3. Pasos para terminar la implementación

### Paso 1 — Verificar las reglas en el emulador local (opcional pero recomendado)

Desde la raíz del proyecto:

```bash
firebase emulators:exec --only firestore 'FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js'
```

Resultado esperado: `pass 24`, `fail 0`, incluyendo:
- `Account deletion: standalone deletes of protected docs fail; atomic batch with users/{uid} succeeds for owner only`

### Paso 2 — Desplegar `firestore.rules` a Firebase

Opción A — **Desde Firebase CLI** (en tu máquina con cuenta que tenga rol *Owner* o *Firebase Rules Admin* sobre `gen-lang-client-0750337466`):

```bash
firebase login
firebase use gen-lang-client-0750337466
firebase deploy --only firestore:rules
```

Firebase CLI lee `firebase.json`, por lo que desplegará `firestore.rules` directamente sobre la base de datos `ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190`.

Opción B — **Desde Firebase Console (manual)**:

1. Abre Firebase Console → proyecto `gen-lang-client-0750337466`.
2. Ve a **Firestore Database**.
3. En el selector de base de datos, elige **`ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190`** (no `(default)`).
4. Entra a la pestaña **Rules** (Reglas).
5. Reemplaza el contenido con el archivo completo `firestore.rules` del repositorio.
6. Pulsa **Publish** (Publicar) y confirma que no haya errores de sintaxis.

### Paso 3 — Confirmar configuración de Firebase Authentication

En Firebase Console → **Authentication → Sign-in method**:
1. Verifica que **Google** esté habilitado.
2. Verifica en **Configuración del proyecto → Tus apps → Android** que estén registradas las huellas **SHA-1** y **SHA-256** del keystore con el que firmas la app que estás probando (si falta SHA-1, la re-autenticación con Google se cancelará y el borrado no avanzará).

### Paso 4 — Pruebas manuales extremo a extremo (con cuenta de prueba)

Ejecuta estas pruebas en este orden con una cuenta de Google secundaria (nunca con la cuenta de administrador):

1. **Cancelar re-autenticación (usuario con Google):**
   - Ve a **Ajustes → Zona de peligro → Borrar cuenta**.
   - Confirma que aparece el diálogo con el aviso de pérdida permanente.
   - Pulsa **Borrar cuenta** y cancela el selector de Google.
   - **Esperado:** aparece el mensaje de verificación cancelada; **no se borra ningún dato** en Firebase ni en local.

2. **Borrado completo (usuario con Google):**
   - Antes de borrar, crea datos de prueba: un anime en Mi Lista, un episodio visto, perfil público con `@usuario`, un comentario y al menos una compra o puntos.
   - Ejecuta **Ajustes → Zona de peligro → Borrar cuenta → Borrar cuenta**, selecciona la misma cuenta de Google.
   - **Esperado:**
     - Muestra progreso (`Borrando cuenta…`) y deshabilita los botones para evitar doble tap.
     - Vuelve atrás / cierra sesión y muestra aviso de éxito.
     - En **Firebase Auth → Users**, el usuario ya no existe.
     - En **Firestore (`ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190`)**, ya no existen:
       - `users/{uid}` ni sus subcolecciones (`saved_anime`, `watch_history`, `playback_sessions`, `store_wallet`, `point_claims`, `purchase_receipts`).
       - `public_profiles/{uid}` ni `public_profiles/{uid}/public_library`.
       - `usernames/{handleLower}` (el `@usuario` vuelve a estar libre).
       - `comment_rate_limits/{uid}`.
       - `community_cosmetics` y `episode_comments` con `authorId == uid`.
     - En la app local, Mi Lista, historial, sesiones, búsqueda, salud de servidores y perfil quedan vacíos.
     - Al volver a iniciar sesión con esa misma cuenta de Google, se crea como usuario nuevo desde cero.

3. **Borrado en modo local / invitado:**
   - Entra sin cuenta, agrega títulos a Mi Lista y mira un episodio.
   - Ve a **Ajustes → Zona de peligro → Borrar cuenta**.
   - **Esperado:** el diálogo muestra el texto de modo local (sin mencionar re-autenticación con Google). Al confirmar, limpia Room, DataStore, notificaciones y caché en disco.

4. **Verificar integridad anti-abuso:**
   - Con un usuario activo, comprobar que las reglas **siguen rechazando** un `delete()` aislado de `store_wallet/state`, `point_claims/state`, `purchase_receipts/{id}` o `comment_rate_limits/{uid}` (ya cubierto por el test #24).

### Paso 5 — (Opcional, recomendado para producción) Limpieza total en servidor

El cliente Android ya cubre todos los borrados permitidos por reglas, pero existen 3 limitaciones inherentes a ejecutar el borrado desde el cliente:

| Colección / Caso | Por qué el cliente no lo borra | Solución futura opcional (Cloud Function) |
|---|---|---|
| `episode_comments/{commentId}/likes/{uid}` | La subcolección tiene `allow list: if false;` | Trigger `functions.auth.user().onDelete` o callable con Admin SDK usando `collectionGroup('likes')` |
| Usuarios con **> 490 documentos** entre `store_wallet`, `point_claims`, `purchase_receipts` y `comment_rate_limits` | Límite máximo de 500 operaciones por `WriteBatch` en Firestore (el cliente usa `.take(490)`) | Borrado recursivo por lotes con `firestore.recursiveDelete(userDocRef)` en Admin SDK |
| `episode_comments` de un usuario **bloqueado/baneado** | Las reglas impiden `delete` si `isAppBlocked` o `isCommentBlocked` es verdadero | El Admin SDK en backend omite reglas de cliente si decides purgar contenido al borrar la cuenta |

Si en el futuro agregas una Cloud Function (`onDelete` o callable con Admin SDK), mantenla como **complemento**, no elimines las reglas atómicas actuales salvo que muevas el 100% del borrado al backend.

---

## 4. Qué SÍ se puede tocar y ajustar

| Área | Archivo | Qué es seguro cambiar |
|---|---|---|
| Textos / traducciones | `app/src/main/res/values/strings.xml` | Redacción de `settings_delete_account_*` manteniendo el aviso claro de irreversibilidad |
| Estilo visual de la tarjeta / diálogo | `app/src/main/java/com/example/ui/screens/settings/SettingsScreen.kt` | Espaciados, íconos o copy usando tokens de `MaterialTheme.colorScheme` / `KoriPalette` / `design.shapes` |
| Destino al finalizar el borrado | `SettingsScreen.kt` (`onDeleted`) / `MainActivity.kt` | Por ejemplo, navegar directamente a la pantalla de inicio de sesión o mostrar una pantalla de despedida |
| Confirmación reforzada (opcional) | `SettingsScreen.kt` | Pedir escribir `"ELIMINAR"` o el `@usuario` antes de habilitar el botón rojo `delete_account_confirm` |
| Nuevas subcolecciones de usuario | `FirestoreSyncRepository.kt` y `firestore.rules` | Si añades una nueva subcolección bajo `users/{uid}`, agrégala a la lista de borrado en `deleteAllUserCloudData` y actualiza los tests en `firestore.test.js` |
| Nuevas claves de DataStore por usuario | `UserPreferencesRepository.kt` | Si agregas nuevas `Preferences.Key` ligadas al usuario, añádelas dentro de `wipeAllAccountLocalData` |

---

## 5. Qué NO tocar (para evitar errores graves)

### A. Reglas de seguridad (`firestore.rules`)

1. **NO quites `exists(/databases/$(database)/documents/users/$(userId)) && !existsAfter(/databases/$(database)/documents/users/$(userId))`** en:
   - `/users/{userId}/store_wallet/{docId}` (líneas ~1119–1123)
   - `/users/{userId}/point_claims/{docId}` (líneas ~1170–1174)
   - `/users/{userId}/purchase_receipts/{receiptId}` (líneas ~1197–1201)
   - `/comment_rate_limits/{userId}` (líneas ~1733–1736)
   - *Motivo:* si lo quitas, cualquier usuario podrá borrar su historial de puntos, recibos o límite antispam sin borrar su cuenta (rompe los tests de seguridad y abre abuso económico).

2. **NO habilites borrado para usuarios normales** en colecciones de auditoría, moderación o antireplay:
   - `admin_grants`, `user_bans`, `admin_roles`, `user_warnings`, `admin_audit_logs`, `moderation_reports`, `code_redemptions`.
   - *Motivo:* permitir que un usuario borre `user_bans` o `code_redemptions` le permitiría evadir sanciones o reutilizar códigos promocionales.

3. **NO cambies la condición `docId == 'state'`** en `point_claims` ni `isValidId(...)` en el resto de colecciones.

### B. Flujo de borrado en Android

1. **NO muevas `reauthenticateWithGoogle(...)` después de `repository.deleteCloudAccountData(uid)`** en `SettingsViewModel.kt`.
   - *Motivo:* si el usuario no ha iniciado sesión recientemente, `activeUser.delete().await()` lanzará `FirebaseAuthRecentLoginRequiredException`. Si ya hubieras borrado Firestore, dejarías la cuenta huérfana y rota.

2. **NO quites `withContext(NonCancellable)`** alrededor de `activeUser.delete().await()`, `wipeAllLocalAccountData`, `clearCredentialState` y `signOut()`.
   - *Motivo:* al borrar o cerrar sesión, `MainActivity` recompone la pantalla por cambio de `currentUserId` y cancela `viewModelScope`; sin `NonCancellable` el borrado local quedaría incompleto.

3. **NO tragues `CancellationException`** en bloques `try/catch` (siempre relánzala antes de `catch (e: Exception)`).

4. **NO ejecutes `Firebase.auth.signOut()` si `activeUser.delete()` falló** (el código actual solo ejecuta `signOut()` cuando `deleteFailure == null`).

5. **NO elimines `sessionMutex.withLock` ni `stopListenersLocked()`** en `FirestoreSyncCoordinator.kt` (`deleteAccountData` y `wipeLocalAccountData`).
   - *Motivo:* evita que un `SnapshotListener` activo dispare errores `PERMISSION_DENIED` o re-escriba datos en Room mientras se elimina la cuenta.

6. **NO separes el `finalBatch` en `FirestoreSyncRepository.kt`** (líneas ~478–481) en borrados individuales.
   - *Motivo:* Firestore evalúa `!existsAfter(/users/{uid})` de forma atómica; si haces `.delete()` por separado, los subdocumentos fallarán con `PERMISSION_DENIED`.

7. **NO elimines `testTag`** (`settings_delete_account`, `delete_account_dialog`, `delete_account_cancel`, `delete_account_confirm`) ni bajes `heightIn(min = 48.dp)` en los controles interactivos.

8. **NO uses `signInAnonymously()` ni `signInWithEmailAndPassword()`**, ni reemplaces `GetSignInWithGoogleOption`.

### C. Configuración de proyecto y firma

1. **NO modifiques** `debug.keystore`, `debug.keystore.base64`, `signingConfigs`, `namespace` ni `applicationId` (rompe la firma esperada por Google Sign-In y Firebase).
2. **NO cambies** `firestore_database_id` en `firebase_applet_config.xml` ni el nombre de base de datos en `firebase.json`.
3. **NO crees ni edites** `local.properties`.
4. **NO subas claves privadas** o service accounts al repositorio; usa variables/secretos seguros si agregas lógica de backend.

---

## 6. Guía rápida de diagnóstico de errores

| Error | Causa más probable | Qué hacer |
|---|---|---|
| `The caller does not have permission` al desplegar reglas | La cuenta usada en CLI/entorno no tiene permisos IAM sobre `gen-lang-client-0750337466` | Desplegar desde una cuenta con rol *Owner* o *Firebase Rules Admin*, o pegar `firestore.rules` manualmente en Firebase Console |
| `PERMISSION_DENIED` al pulsar *Borrar cuenta* en la app | `firestore.rules` aún no está desplegado en `ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190` | Completar el Paso 2 asegurando elegir la base de datos con nombre (no `(default)`) |
| `Verificación cancelada. No se eliminó tu cuenta.` | Usuario cerró el selector de Google, o falta la huella SHA-1 del APK en Firebase | Si no fue cancelación voluntaria, agregar SHA-1/SHA-256 en Firebase Console y descargar de nuevo `google-services.json` |
| `ERROR_REQUIRES_RECENT_LOGIN` | La re-autenticación no se completó antes de `user.delete()` | Verificar que `reauthenticateWithGoogle` siga ejecutándose **antes** de `deleteCloudAccountData` y `activeUser.delete()` |
| El `@usuario` sigue ocupado tras borrar la cuenta | `usernames/{handleLower}` no se borró (handle distinto o error previo de red) | Verificar en Firestore `usernames/{handleLower}` que `userId` coincida con el `uid` eliminado y confirmar que `handleLower` está en `public_profiles/{uid}` |
| Quedan documentos en `purchase_receipts` después del borrado | El usuario tenía > 490 documentos protegidos | Implementar limpieza por Admin SDK (ver Paso 5) |
| Error de compilación al editar `SettingsScreen` | Import faltante o `Color` hardcodeado fuera de `KoriPalette`/`MaterialTheme` | Usar `KoriPalette.ErrorRed`, `MaterialTheme.colorScheme.onError`, `design.shapes.dialog`, y ejecutar build |
| El test #24 falla al editar reglas | Se alteró la condición atómica o el nombre de colección | Comparar con los bloques `allow delete` en `firestore.rules` y volver a correr `node --test firestore.test.js` |

---

## 7. Checklist final antes de liberar a usuarios

- [ ] `firebase emulators:exec --only firestore 'FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js'` → 24/24 en verde.
- [ ] `firestore.rules` publicado en la base `ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190`.
- [ ] Huellas SHA-1 / SHA-256 registradas en Firebase para la firma de release y debug.
- [ ] Prueba manual con cancelación de Google: **no** se borró nada.
- [ ] Prueba manual con cuenta Google de prueba: desaparece de Firebase Auth, desaparece de Firestore y se limpia el almacenamiento local.
- [ ] Prueba manual en modo invitado: limpia Room, DataStore, caché y notificaciones.
- [ ] Al volver a entrar con el mismo correo de Google, la cuenta arranca limpia.
- [ ] Build final compilado sin errores.
