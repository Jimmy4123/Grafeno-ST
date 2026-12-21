# Guía pendiente de endurecimiento de `firestore.rules`

Este documento detalla los puntos de seguridad en `firestore.rules` que **ya quedaron corregidos** y los que **requieren cambios coordinados en cliente o Cloud Functions** para cerrarse sin romper la app.

---

## 1. Cambios ya aplicados en `firestore.rules`

- `isValidPublicProfileUpdate` (`firestore.rules:449`): cambiado `!isBanned(request.auth.uid)` por `!isAppBlocked(request.auth.uid)` para cubrir bloqueos granulares.
- `economy_ledger/{entryId}`: `GIFT_RECEIVED` cruzado ahora exige que exista en la misma transacción un documento `point_gifts/{referenceId}` con `senderId == request.auth.uid`, `receiverId == userId` y `amountPoints == amountDelta`. `AUCTION_REFUND` cruzado exige que `auctions/{referenceId}` tenga antes al usuario como `highestBidderId` con `currentBid == amountDelta` y después a `request.auth.uid`.
- `economy_leaderboards/{userId}`: eliminada la rama que permitía a otro usuario sobrescribir `availableBalance` y `publicBalanceSort`.
- `point_gifts`, `poll_votes`, `event_entries`: `allow list` restringido al dueño / participantes / admins.
- `community_polls/{pollId}`: añadido control de que `options` sea lista del mismo tamaño y `totalVotes` sea entero.
- `community_clubs/{clubId}`: `membersCount` `+1`/`-1` ahora exige creación o borrado atómico de `club_memberships/{clubId}__{uid}` en la misma transacción.
- `club_memberships/{membershipId}`: eliminado `MODERATOR` y exigido que `OWNER` coincida con `ownerId` de `community_clubs/{clubId}` creado en la misma transacción (`getAfter`).
- `auctions/{auctionId}` y `auction_bids/{bidId}`: añadida validación de expiración (`endsAtMs`), tipo/tope de `currentBid`, longitud de `highestBidderName` y verificación cruzada `getAfter` entre puja y subasta.

---

## 2. Qué falta cerrar y cómo hacerlo paso a paso

### A. `economy_wallet_ext` y `gift_limits` (escrituras cruzadas de otro usuario)
**Problema actual:**
- `users/{userId}/economy_wallet_ext/state` permite que un usuario no dueño cree el documento o sume `+10000` (`giftsReceivedPoints`) / `+500000` (`auctionRefundPoints`) sin enlazarlo al ID del regalo o subasta.
- `users/{userId}/gift_limits/{dayKey}` permite que otro usuario rellene `receivedPointsToday = 50000` o cree el documento con `sentPointsToday = 25000` (DoS del límite diario).

**Pasos exactos (opción sin backend):**
1. En `app/src/main/java/com/example/data/remote/firebase/economy/EconomySocialRepository.kt`:
   - En `sendGift(...)`, al actualizar `rWalletRef` y `rLimitRef`, añade el campo `"lastGiftId" to giftId`.
   - En `placeBid(...)`, al actualizar `prevWalletRef`, añade el campo `"lastAuctionId" to auctionId`.
2. En `firestore.rules`, dentro de `match /economy_wallet_ext/{docId}`:
   - En `allow create` y `allow update`, exige que cualquier rama no-dueño y no-admin verifique:
     - Para regalos: `existsAfter(/databases/$(database)/documents/point_gifts/$(incoming().lastGiftId))` y que `senderId == request.auth.uid`, `receiverId == userId` y `amountPoints == (incoming().giftsReceivedPoints - existing().giftsReceivedPoints)`.
     - Para reembolsos: `exists(/databases/$(database)/documents/auctions/$(incoming().lastAuctionId))` y que `highestBidderId == userId`, `currentBid == (incoming().auctionRefundPoints - existing().auctionRefundPoints)` y `getAfter(...).data.highestBidderId == request.auth.uid`.
   - Añade `'lastGiftId'` y `'lastAuctionId'` a `keys().hasOnly(...)` y `affectedKeys().hasOnly(...)`.
3. En `firestore.rules`, dentro de `match /gift_limits/{dayKey}`:
   - En `allow create` para no-dueño: exige `incoming().sentPointsToday == 0` y que `incoming().lastGiftId` exista en `point_gifts` creado en la misma transacción (`existsAfter`) con `receiverId == userId` y `amountPoints == incoming().receivedPointsToday`.
   - En `allow update` para no-dueño: exige `incoming().lastGiftId` con `existsAfter`, `senderId == request.auth.uid`, `receiverId == userId` y `amountPoints == (incoming().receivedPointsToday - existing().receivedPointsToday)`.

---

### B. `store_wallet`, `point_claims`, `economy_wallet_ext` (saldos autoritativos)
**Problema actual:**
- No existen Cloud Functions en el proyecto, así que el cliente calcula el saldo y escribe `lifetimeEarnedPoints`, `extraEarnedPoints` y `ownedItemIds`.
- Las reglas solo pueden poner topes máximos (`<= 10_000_000`), no demostrar que el usuario vio realmente cada episodio ni que pagó el precio correcto.

**Solución correcta (requiere Cloud Functions / Admin SDK):**
1. Crear funciones HTTPS Callable en Firebase Functions (`purchaseStoreItem`, `claimEpisodeReward`, `claimMissionReward`, `sendPointGift`, `placeAuctionBid`, `votePoll`, `joinEvent`).
2. Dentro de cada función, usar una transacción de Admin SDK que:
   - Lea `store_cosmetics/{itemId}.pricePoints`, `point_claims/state`, `economy_wallet_ext/state`, `admin_grants/{uid}` y `store_wallet/state`.
   - Calcule `availableBalance` en servidor y rechace si es insuficiente.
   - Escriba el cambio de saldo, recibo y entrada de `economy_ledger` de forma atómica.
3. Una vez migrado el cliente a llamar a esas funciones, cambiar en `firestore.rules`:
   - `allow create, update: if false;` en `store_wallet`, `point_claims`, `purchase_receipts`, `economy_ledger`, `economy_wallet_ext`, `mission_claims`, `gift_limits`, `point_gifts`, `poll_votes`, `event_entries`, `auction_bids`.
   - Mantener solo `allow get`/`allow list` para el dueño y admins autorizados.

---

### C. `community_polls/{pollId}` (integridad de votos por opción)
**Problema actual:**
- Como `options` es un `list` en Firestore Rules, no se puede iterar para comprobar que solo una opción subió exactamente en `totalVotes - existing().totalVotes`.

**Pasos exactos:**
1. Cambiar el esquema de `community_polls/{pollId}` para guardar contadores en un mapa `optionVotesById: { [optionId]: number }` (o mover el voto a la Cloud Function `votePoll`).
2. En `firestore.rules`, verificar en `allow update` que:
   - `incoming().optionVotesById.diff(existing().optionVotesById).affectedKeys().size() == 1`
   - La única clave modificada coincida con `optionId` de `poll_votes/{pollId}__{uid}` (`getAfter`).
   - El incremento sea igual a `incoming().totalVotes - existing().totalVotes`.

---

### D. `episode_comments/{commentId}` (`repliesCount`)
**Problema actual:**
- En `allow update`, el campo `repliesCount` se puede subir/bajar en `1` sin crear ni borrar la respuesta porque el ID de la respuesta es aleatorio y no queda referenciado en el comentario padre.

**Pasos exactos:**
1. En `EpisodeCommentsRepository.kt`:
   - En `postComment`, añadir `"lastReplyId" to commentId` al `batch.update(parentRef, ...)`.
   - En `deleteComment`, añadir `"lastReplyId" to safeId` al `batch.update(parentRef, ...)`.
   - *(Y usar transacción en `deleteComment` y `toggleLike` en Fase 2).*
2. En `firestore.rules`, en el helper `isValidEpisodeCommentUpdate` (líneas ~989–996):
   - Permitir `'lastReplyId'` en `changed.hasOnly(['repliesCount', 'lastReplyId', 'updatedAt'])`.
   - Para `+1`: exigir `existsAfter(/databases/$(database)/documents/episode_comments/$(d.lastReplyId)) && getAfter(...).data.parentCommentId == commentId && getAfter(...).data.authorId == uid`.
   - Para `-1`: exigir `exists(/databases/$(database)/documents/episode_comments/$(d.lastReplyId)) && !existsAfter(/databases/$(database)/documents/episode_comments/$(d.lastReplyId)) && get(...).data.parentCommentId == commentId`.

---

### E. `admin_security_alerts/{alertId}` (spam de alertas `GIFT_SPIKE`)
**Pasos exactos:**
1. Quitar la condición `|| (isSignedIn() && !isAppBlocked(request.auth.uid) && incoming().category == 'GIFT_SPIKE')` en `firestore.rules:2213`.
2. Generar las alertas `GIFT_SPIKE` desde la Cloud Function `sendPointGift` (con Admin SDK) en lugar de desde el cliente.

---

### F. Borrado de cuenta > 500 documentos y colecciones inmutables
**Problema actual:**
- Un lote (`WriteBatch`) de Firestore admite máximo 500 operaciones. En `FirestoreSyncRepository.kt` ahora se evita truncar y se lanza un error explícito si `refsToDelete.size >= 500`, para no dejar documentos huérfanos imborrables.
- Las colecciones `point_gifts`, `poll_votes`, `event_entries` y `auction_bids` tienen `allow delete: if false;`.

**Solución correcta:**
1. Crear una Cloud Function `deleteAccountData` autenticada que:
   - Borre en lotes paginados de 400 todas las subcolecciones de `users/{uid}` (incluyendo `economy_ledger`, `purchase_receipts`, `mission_claims`, `gift_limits`, etc.).
   - Anonimice o borre `point_gifts`, `poll_votes`, `event_entries` y `auction_bids` del usuario según retención legal.
   - Borre `users/{uid}` al final y, si procede, `auth().deleteUser(uid)`.

---

## 3. Cómo probar y desplegar las reglas

1. Actualizar `firestore.test.js` añadiendo casos negativos para:
   - `list` de `point_gifts`, `poll_votes` y `event_entries` sin filtro de dueño (debe fallar).
   - `create` en `club_memberships` con `role: 'OWNER'` sin ser dueño del club (debe fallar).
   - `update` en `economy_leaderboards/{otroUid}` (debe fallar).
   - `create` en `economy_ledger` de otro usuario con `GIFT_RECEIVED` sin `point_gifts` en la misma transacción (debe fallar).
2. Ejecutar las pruebas locales con el emulador de Firestore:
   ```bash
   firebase emulators:exec --only firestore "node --test firestore.test.js"
   ```
3. Desplegar únicamente reglas cuando todas las pruebas pasen:
   ```bash
   firebase deploy --only firestore:rules
   ```
