# Guía práctica de Firestore Security Rules

Esta guía explica cómo escribir, validar, probar y desplegar reglas de seguridad en Cloud Firestore (`firestore.rules`) sin introducir brechas de seguridad ni errores de evaluación. Está alineada con la estructura actual de este proyecto.

---

## 1. Principio base: denegar todo por defecto (Zero-Trust)

Las reglas de Firestore son la última barrera de seguridad del backend. Cualquier cliente modificado puede saltarse las validaciones de la app Android y enviar peticiones directas a Firestore.

Por eso todo archivo `firestore.rules` debe empezar cerrando todo:

```rules
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    // Red de seguridad global: todo cerrado hasta abrirlo explícitamente.
    match /{document=**} {
      allow read, write: if false;
    }
  }
}
```

> Si varias reglas `match` coinciden con la misma ruta, Firestore permite el acceso si **al menos una** devuelve `true`. Por eso nunca debes dejar una regla amplia abierta en otra parte del archivo.

---

## 2. Anatomía recomendada de `firestore.rules`

Organiza el archivo en tres capas claras para que sea fácil de auditar y mantener:

1. **Helpers globales**:
   - `isSignedIn()`: verifica `request.auth != null`.
   - `isOwner(userId)`: verifica `isSignedIn() && request.auth.uid == userId`.
   - `incoming()`: atajo para `request.resource.data` (estado final tras escribir).
   - `existing()`: atajo para `resource.data` (documento actual antes de escribir).
   - Validadores de formato: `isValidId(id)`, `isValidTimestamp(ts)`, `isValidHexColor(hex)`.
   - Control de acceso por rol/sanción (si aplica), siempre desde documentos o claims protegidos.
2. **Validadores de esquema por entidad**:
   - Una función `hasOnly<Entidad>Keys(data)` con lista blanca exacta de campos permitidos.
   - Una función `isValid<Entidad>(data, ...)` que comprueba tipos, longitudes, rangos, enums y campos obligatorios/opcionales.
3. **Bloques `match` explícitos por colección**:
   - Separa `get`, `list`, `create`, `update` y `delete` en lugar de usar `allow read, write:` genérico cuando tengan reglas distintas.

### Ejemplo base seguro

```rules
function isSignedIn() {
  return request.auth != null;
}

function isOwner(userId) {
  return isSignedIn() && request.auth.uid == userId;
}

function isValidTimestamp(ts) {
  return ts is timestamp && ts <= request.time;
}

function hasOnlyNoteKeys(data) {
  return data.keys().hasOnly([
    'userId', 'title', 'content', 'createdAt', 'updatedAt'
  ]);
}

function isValidNote(data, userId) {
  return hasOnlyNoteKeys(data) &&
         data.userId is string && data.userId == userId &&
         data.title is string && data.title.size() >= 1 && data.title.size() <= 80 &&
         data.content is string && data.content.size() <= 2000 &&
         isValidTimestamp(data.createdAt) &&
         isValidTimestamp(data.updatedAt);
}

match /users/{userId}/notes/{noteId} {
  allow get, list: if isOwner(userId);
  allow create: if isOwner(userId) && isValidNote(request.resource.data, userId);
  allow update: if isOwner(userId) &&
                   isValidNote(request.resource.data, userId) &&
                   request.resource.data.userId == resource.data.userId &&
                   request.resource.data.createdAt == resource.data.createdAt;
  allow delete: if isOwner(userId);
}
```

---

## 3. Qué SÍ hacer

1. **Separar operaciones de lectura y escritura**
   - `read` = `get` + `list`.
   - `write` = `create` + `update` + `delete`.
   - Usa `get` para lectura por ID y `list` para consultas/colecciones.
2. **Validar identidad + propiedad o rol**
   - Toda colección privada debe comprobar `request.auth != null` y `request.auth.uid == userId` (o rol verificado en el servidor).
   - Si usas correo de administrador en reglas, exige `request.auth.token.email_verified == true` y compara en minúsculas (`.lower()`).
3. **Usar lista blanca de campos (`keys().hasOnly([...])`)**
   - Impide que un cliente inyecte campos arbitrarios o basura para inflar documentos.
   - Al añadir un campo nuevo en Kotlin (por ejemplo, `commentBannerType`, `commentBannerValue`, `equippedCommentBannerId`), actualízalo en `hasOnly...Keys(...)` en el mismo cambio.
4. **Validar tipos, tamaños, rangos y enums**
   - Strings: `is string && x.size() >= min && x.size() <= max`.
   - Números: `is int` o `is number`, con cotas mínima y máxima.
   - Listas: `is list && x.size() <= max`.
   - Enums: `x in ['AVATAR', 'BANNER', 'COMMENT_BANNER', 'FRAME', 'BUNDLE']`.
   - Mapas anidados: validar `is map`, `keys().hasOnly(...)` y cada subcampo.
5. **Proteger campos inmutables en `update`**
   - Verifica que `userId`, `createdAt`, `authorId` o IDs clave no cambien:
     `request.resource.data.createdAt == resource.data.createdAt`.
   - Para impedir que el cliente toque campos de sistema/rol, usa `diff(resource.data).affectedKeys()`.
6. **Manejar campos opcionales con seguridad**
   - Usa `data.get('campoOpcional', valorDefault)` o `!('campoOpcional' in data) || <validación>`.
   - Así evitas errores al leer documentos antiguos que aún no tienen un campo recién añadido.
7. **Usar timestamps del servidor**
   - En Android: `FieldValue.serverTimestamp()`.
   - En reglas: `ts is timestamp && ts <= request.time`.
   - En pruebas JS con emulador: `new Date(Date.now() - 5000)` (un poco en el pasado).
8. **Mantener paridad 1:1 entre código, esquema, reglas y pruebas**
   - Mismos nombres exactos (sensibles a mayúsculas/minúsculas) en:
     - Modelos Kotlin / mapas enviados a Firestore.
     - `firebase-blueprint.json`.
     - `firestore.rules`.
     - `firestore.test.js`.
9. **Optimizar el presupuesto de expresiones y lecturas**
   - Firestore impone un máximo de **1000 expresiones** por evaluación de regla y un límite de lecturas `get()`/`exists()` por petición.
   - Usa variables locales con `let` para evitar recalcular expresiones largas.
   - Usa `math.abs(x) <= 1.0` en lugar de `x >= -1.0 && x <= 1.0` cuando estés cerca del límite.
   - Denormaliza datos necesarios (por ejemplo `userId`, `memberUids`) en subcolecciones frecuentes para evitar `get()` extra al documento padre.
10. **Controlar el tamaño máximo de documento**
    - Firestore limita cada documento a **1 MiB**. Si almacenas cadenas grandes (data URIs o listas crecientes), pon límites estrictos con `.size()` que dejen margen.
11. **Apuntar siempre a la base de datos correcta**
    - En este proyecto la base es nombrada (`ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190`).
    - Usa ese mismo ID en `firebase.json` y en `FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))`.

---

## 4. Qué NO hacer (errores comunes)

1. **NO dejar reglas abiertas ni temporales en producción**
   - Nunca uses `allow read, write: if true;` ni condiciones por fecha de caducidad olvidadas.
2. **NO asumir que las reglas filtran resultados (`Rules are not filters`)**
   - Si tu regla `allow list` exige `resource.data.userId == request.auth.uid`, una consulta sin `.whereEqualTo("userId", uid)` fallará con `PERMISSION_DENIED` aunque todos los documentos pertenezcan al usuario.
3. **NO debilitar las reglas para "arreglar" un `PERMISSION_DENIED`**
   - Antes de abrir permisos, revisa: ruta exacta, filtros de la consulta, campos enviados (¿sobra o falta uno?), tipo (`Int` vs `Long` vs `Double`), y `createdAt`/`updatedAt`.
4. **NO usar `createdAt == request.time`**
   - Con `FieldValue.serverTimestamp()` y latencia/transformaciones, `==` suele provocar falsos rechazos. Usa `ts is timestamp && ts <= request.time`.
5. **NO acceder directamente a campos opcionales**
   - Escribir `data.commentBannerValue.size()` sobre un documento viejo sin ese campo falla la regla por propiedad inexistente. Usa `data.get('commentBannerValue', '').size()`.
6. **NO confiar en el cliente para valores críticos**
   - No permitas que un usuario edite su propio campo `role`, `isAdmin`, `banned`, `points` o `pricePoints` sin una validación estricta del servidor o colección separada de solo lectura para usuarios.
7. **NO usar `request.resource.data` en `delete` ni `resource.data` en `create`**
   - En `create` no existe documento previo (`resource == null`).
   - En `delete` no existe documento entrante (`request.resource == null`).
8. **NO usar el parámetro `get()` innecesariamente en listas**
   - Llamar `get(...)` dentro de un `allow list` tiene límites estrictos y encarece cada lectura. Resuélvelo guardando los atributos de autorización dentro del propio documento o en la ruta.
9. **NO mezclar varias bases en `firebase.json` en pruebas de emulador**
   - Si `firebase.json` declara `(default)` y además una base nombrada o falta el `database` correcto, el emulador puede terminar evaluando contra una configuración distinta y permitir lecturas/escrituras por error.
10. **NO pasar `null` en mapas Kotlin cuando la regla no admite `null`**
    - Filtra campos opcionales nulos (`.filterValues { it != null }`) o acéptalos explícitamente en la regla. En general, omitir la clave opcional es más limpio.
11. **NO escribir reglas para `@DocumentId`**
    - El ID del documento vive en la ruta (`{docId}`), no debe duplicarse como campo `"id"` si tu modelo usa `@DocumentId`. Si tu esquema sí guarda `"itemId"` o `"userId"`, valida que coincida con la ruta (`data.itemId == itemId`).
12. **NO olvidar que en `update`, `request.resource.data` ya incluye los campos no modificados**
    - Incluso en una actualización parcial (ej. `update("title", "Nuevo")`), `request.resource.data` contiene el documento **resultante completo**. Por eso las validaciones sobre campos obligatorios siguen funcionando, y las de inmutabilidad (`== resource.data.campo`) también.
13. **NO usar `FirebaseFirestore.getInstance()` sin ID de base en este proyecto**
    - La app usa una base nombrada; llamar la versión sin parámetros apunta a `(default)` y falla o queda desincronizado de tus reglas.
14. **NO desplegar cambios sin probar casos negativos**
    - Probar solo el "camino feliz" no detecta fugas de datos. Siempre prueba accesos sin sesión, entre usuarios distintos, con campos extra y con valores fuera de rango.

---

## 5. Flujo paso a paso para cambiar reglas sin cometer errores

Sigue este orden cada vez que agregues o modifiques una colección o un campo:

1. **Diseñar el cambio de datos**
   - Define ruta, campos, tipos, valores permitidos, límites de tamaño y quién puede `get`, `list`, `create`, `update` y `delete`.
2. **Actualizar `firebase-blueprint.json` y los modelos Kotlin**
   - Asegúrate de que los nombres exactos de campos y enums coincidan 1:1.
3. **Editar `firestore.rules`**
   - Agrega el campo a `hasOnly...Keys(...)` si existe.
   - Agrega la validación de tipo/tamaño/enum (usando `.get(...)` si habrá documentos antiguos sin ese campo).
   - Comprueba si afecta `create`, `update`, `delete`, `get` o `list`.
4. **Actualizar `firestore.test.js`**
   - Incluye al menos:
     - Lectura/escritura válida del propietario o rol autorizado (`assertSucceeds`).
     - Acceso denegado sin autenticación (`assertFails`).
     - Acceso denegado de otro usuario distinto (`assertFails`).
     - Campo extra no permitido en `hasOnly` (`assertFails`).
     - Tipo incorrecto, string demasiado largo, enum inválido (`assertFails`).
     - Intento de cambiar campo inmutable (`userId`, `createdAt`) en `update` (`assertFails`).
     - Documento antiguo sin campo opcional nuevo (si añadiste un campo opcional).
5. **Ejecutar pruebas contra el emulador local**
   - Verifica que `firebase.json` tenga **una sola** entrada de base con el `database` exacto del proyecto (`ai-studio-android-platiun-31f4b40f-7cdb-40de-8dd2-c290c2786190`) y puerto `8085`.
   - Ejecuta el emulador de Firestore en otra terminal:
     ```bash
     firebase emulators:start --only firestore
     ```
   - Ejecuta los tests de reglas:
     ```bash
     FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
     ```
6. **Compilar la app y revisar que las queries coincidan**
   - Ejecuta `./gradlew :app:compileDebugKotlin`.
   - Confirma que cada `.whereEqualTo(...)` / `.orderBy(...)` respete lo que exige `allow list`.
7. **Desplegar las reglas a la base correcta**
   - Con Firebase CLI (con cuenta con permisos sobre el proyecto):
     ```bash
     firebase deploy --only firestore:rules
     ```
   - Alternativa manual: abrir **Firebase Console → Firestore Database → elegir la base nombrada → pestaña Rules → pegar `firestore.rules` → Publicar**.

---

## 6. Reglas útiles para los casos más comunes de esta app

### A. Perfil público (todos leen, solo el dueño edita su propio documento)

- `get` y `list` públicos solo para campos no sensibles (nunca correos, tokens ni datos privados en `public_profiles`).
- `create` y `update` solo si `isOwner(userId)` (y usuario no sancionado si aplica).
- Campos de rol/verificación (`adminIdentity`, `badges` protegidos) validados para que el usuario común no pueda autoasignárselos.
- Nuevos campos opcionales (ej. `commentBannerType`, `commentBannerValue`, `equippedCommentBannerId`) siempre validados con `.get(..., default)`.

### B. Catálogo de tienda (todos leen, solo admin escribe)

- `allow get, list: if true;` (o `isSignedIn()` si solo aplica dentro de sesión).
- `allow create, update, delete: if isAdmin();` (verificado por `isSuperAdmin()` o `admin_roles/{uid}` activo).
- Validar `category in [...]`, `pricePoints >= 0`, límites de texto y que los campos de sub-mapas (como `bundleConfig`) solo existan cuando correspondan.

### C. Contadores y puntos del usuario

- Evitar que un usuario arbitre valores imposibles: validar rangos razonables (`>= 0`, `<= tope`).
- Para operaciones económicas críticas en producción (compras, premios, balances), lo más seguro es mover la escritura a un backend de confianza (Cloud Functions / servidor propio) y dejar al cliente solo lectura.

### D. Comentarios / publicaciones de usuarios

- `authorId` / `userId` debe coincidir con `request.auth.uid` en `create` y no puede cambiar en `update`.
- Limitar longitud del texto para evitar abuso de almacenamiento.
- Para borrar o moderar comentarios ajenos, exigir rol de moderador/admin.

---

## 7. Checklist rápido antes de publicar

- [ ] Existe `match /{document=**} { allow read, write: if false; }` al inicio.
- [ ] Ninguna colección tiene `if true` en `write`.
- [ ] Cada `create`/`update` valida `keys().hasOnly(...)`, tipos, longitudes y enums.
- [ ] Los campos opcionales nuevos usan `.get('campo', default)` o `!('campo' in data)`.
- [ ] `update` bloquea cambios en `userId` y `createdAt`.
- [ ] Todos los timestamps usan `is timestamp && x <= request.time` (nunca `==`).
- [ ] No se llama a `resource.data` en `create` ni a `request.resource.data` en `delete`.
- [ ] Las consultas `list` en Kotlin incluyen los filtros que exige la regla.
- [ ] `firestore.test.js` cubre casos positivos y negativos y pasa al 100% en emulador.
- [ ] El despliegue apunta a la base nombrada correcta, no a `(default)`.

---

## 8. Diagnóstico rápido de errores frecuentes

| Error o síntoma | Causa más común | Solución |
| --- | --- | --- |
| `PERMISSION_DENIED` en `list` aunque los datos son del usuario | Falta `.whereEqualTo("userId", uid)` en la query | Alinear la consulta con la condición del `allow list` |
| `PERMISSION_DENIED` tras añadir un campo en Kotlin | El campo no está en `hasOnly...Keys(...)` o su tipo no coincide | Actualizar `hasOnly` y el validador en `firestore.rules` |
| `PERMISSION_DENIED` solo en documentos viejos | La regla accede directo a un campo nuevo que aún no existe | Usar `data.get('campo', default)` o `!('campo' in data)` |
| `PERMISSION_DENIED` al guardar `createdAt`/`updatedAt` | Se usó `== request.time` o `Timestamp.now()` del dispositivo | Usar `FieldValue.serverTimestamp()` y `<= request.time` |
| `Maximum expression count exceeded` | Demasiadas condiciones o funciones anidadas (límite: 1000) | Usar `let`, `math.abs(...)` y reducir `get()` duplicados |
| `The caller does not have permission` al desplegar | La cuenta o entorno actual no tiene rol IAM para publicar reglas | Desplegar con Firebase CLI autenticado o desde Firebase Console |
| Las pruebas parecen pasar siempre | El emulador apunta a otra base o hay dos entradas en `firebase.json` | Dejar solo una base con el `database` ID exacto en `firebase.json` |
