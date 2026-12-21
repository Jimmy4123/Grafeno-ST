# Guía técnica: Reglas de Firestore para Economía y Prestigio

> **Alcance:** Este documento detalla las brechas de seguridad detectadas en `firestore.rules` (sin modificarlo ni desplegarlo) y propone reglas reforzadas listas para aplicar manualmente desde la consola de Firebase o mediante despliegue controlado tras pruebas en el emulador local.

## 1. Resumen ejecutivo de hallazgos

Se auditó el bloque de economía en `firestore.rules` (líneas **1305–1480** y **2274–2505**). El archivo actual ya implementa una base sólida (`isValidEconomyLedgerEntry`, `isValidEconomyWalletExt`, `hasAdminCap`, `isAppBlocked`, `existsAfter`/`getAfter` parciales), pero existen **12 puntos críticos o medios** que permiten falsificar recompensas, eludir límites de `app_config/economy` o escribir fuera de ventana temporal.

| Colección | Líneas actuales | Severidad | Riesgo principal |
| :--- | :--- | :--- | :--- |
| `/users/{userId}/economy_ledger/{entryId}` | 1306–1353 | Alta | El dueño puede crear `MISSION_REWARD`/`EVENT_REWARD` o incluso `ADMIN_EMIT` si pasa `isValidEconomyLedgerEntry`, sin validar el documento origen. |
| `/users/{userId}/economy_wallet_ext/{docId}` | 1356–1428 | Alta | Un tercero en `create` puede fijar `seasonPoints` / `lifetimeFromMissionsEvents` no nulos; en `update`, `giftsReceivedPoints` y `auctionRefundPoints` no validan `existsAfter`/`getAfter`. |
| `/users/{userId}/mission_claims/{claimId}` | 1431–1450 | Alta | No valida `claimId == missionId + '__' + periodKey` ni que `rewardPoints` coincida con `/economy_missions/{missionId}`. |
| `/users/{userId}/gift_limits/{dayKey}` | 1453–1480 | Media | Límites fijos (`25000`/`50000`) en lugar de leer `app_config/economy`; falta enlace atómico con `point_gifts`. |
| `/economy_leaderboards/{userId}` | 2275–2290 | Alta | El usuario dueño puede publicar cualquier `lifetimeEarned`, `availableBalance`, `rank`, `prestigeScore` o `seasonPoints`. |
| `/point_gifts/{giftId}` | 2316–2339 | Media | Tope fijo `10000` en vez de `app_config/economy.giftMaxSingleAmount`; no valida enum `badgeType` ni `dayKey` ni `gift_limits`. |
| `/community_polls/{pollId}` | 2342–2361 | Alta | No valida `active`, ventana `startsAtMs`/`endsAtMs`, ni que `options[i].votesCount` solo aumente. |
| `/poll_votes/{voteId}` | 2364–2383 | Media | Tope fijo `votesCast <= 20` en lugar de `community_polls/{pollId}.maxVotesPerUser`. |
| `/exclusive_events/{eventId}` | 2386–2400 | Media | Permite incrementar `participantsCount` sin validar `active`, ventana temporal, `maxParticipants` ni `existsAfter(/event_entries/...)`. |
| `/community_clubs/{clubId}` | 2419–2446 | Media | `create` no exige membresía `OWNER` atómica; `update` de `maxMembers` no verifica cobro/delta; `join` no verifica `active` ni `membersCount < maxMembers`. |
| `/club_memberships/{membershipId}` | 2449–2464 | Media | `create` como `MEMBER` no exige incremento atómico de `membersCount` en `community_clubs/{clubId}`. |
| `/auctions/{auctionId}` | 2467–2490 | Alta | No valida `startsAtMs`, permite auto-sobreoferta (`highestBidderId == request.auth.uid`), ignora `auctionMinIncrementPercent` y no impide que `sellerId == request.auth.uid` oferte. |

---

## 2. Reglas propuestas por colección (listas para consola)

> Antes de pegar en consola, añade estas funciones auxiliares dentro de `service cloud.firestore { match /databases/{database}/documents { ... } }`:

```javascript
function economyCfg() {
  return get(/databases/$(database)/documents/app_config/economy).data;
}

function hasEconomyCfg() {
  return exists(/databases/$(database)/documents/app_config/economy);
}

function maxSingleGiftCfg() {
  return hasEconomyCfg() && ('giftMaxSingleAmount' in economyCfg())
    ? economyCfg().giftMaxSingleAmount
    : 10000;
}

function dailySendCapCfg() {
  return hasEconomyCfg() && ('giftDailySendCap' in economyCfg())
    ? economyCfg().giftDailySendCap
    : 25000;
}

function dailyReceiveCapCfg() {
  return hasEconomyCfg() && ('giftDailyReceiveCap' in economyCfg())
    ? economyCfg().giftDailyReceiveCap
    : 50000;
}

function minAuctionNextBid(existingData) {
  // En Firestore auctionMinIncrementPercent se guarda como fracción decimal (0.01..0.50, ej. 0.05 = 5%)
  let pct = hasEconomyCfg() && ('auctionMinIncrementPercent' in economyCfg())
    ? economyCfg().auctionMinIncrementPercent
    : 0.05;
  let rawPctInc = int(existingData.currentBid * pct);
  let pctInc = rawPctInc >= 1 ? rawPctInc : 1;
  let rawFixedInc = ('minIncrement' in existingData) ? existingData.minIncrement : 1;
  let fixedInc = rawFixedInc >= 1 ? rawFixedInc : 1;
  return existingData.currentBid + (pctInc > fixedInc ? pctInc : fixedInc);
}

function isWithinTimeWindow(docData) {
  let nowMs = request.time.toMillis();
  let afterStart = !('startsAtMs' in docData) || docData.startsAtMs == 0 || nowMs >= docData.startsAtMs;
  let beforeEnd = !('endsAtMs' in docData) || docData.endsAtMs == 0 || nowMs < docData.endsAtMs;
  return afterStart && beforeEnd;
}
```

### 2.1 `/users/{userId}/economy_ledger/{entryId}`

Restringe los tipos que el dueño puede registrar por sí mismo y exige evidencia documental (`existsAfter` / `getAfter`) para recompensas de misión:

```javascript
allow create: if isValidId(userId) &&
                 isValidId(entryId) &&
                 isSignedIn() &&
                 incoming().keys().hasOnly([
                   'entryId', 'userId', 'type', 'amountDelta', 'balanceAfter',
                   'lifetimeAfter', 'referenceId', 'note', 'seasonId',
                   'createdAtMs', 'createdAt', 'updatedAt'
                 ]) &&
                 isValidEconomyLedgerEntry(incoming(), entryId) &&
                 incoming().userId == userId &&
                 (
                   (
                     isOwner(userId) &&
                     !isAppBlocked(request.auth.uid) &&
                     incoming().type in [
                       'STORE_PURCHASE', 'POLL_VOTE', 'EVENT_ENTRY',
                       'GIFT_SENT', 'CLUB_CREATE', 'CLUB_EXPAND', 'AUCTION_BID'
                     ] &&
                     incoming().amountDelta <= 0
                   ) ||
                   (
                     isOwner(userId) &&
                     !isAppBlocked(request.auth.uid) &&
                     !isPointEarningBlocked(request.auth.uid) &&
                     incoming().type == 'MISSION_REWARD' &&
                     incoming().amountDelta >= 0 &&
                     incoming().amountDelta <= 5000 &&
                     exists(/databases/$(database)/documents/economy_missions/$(incoming().referenceId)) &&
                     get(/databases/$(database)/documents/economy_missions/$(incoming().referenceId)).data.rewardPoints == incoming().amountDelta
                   ) ||
                   (
                     incoming().type == 'GIFT_RECEIVED' &&
                     incoming().amountDelta > 0 &&
                     !isAppBlocked(request.auth.uid) &&
                     incoming().referenceId is string &&
                     isValidId(incoming().referenceId) &&
                     existsAfter(/databases/$(database)/documents/point_gifts/$(incoming().referenceId)) &&
                     !exists(/databases/$(database)/documents/point_gifts/$(incoming().referenceId)) &&
                     getAfter(/databases/$(database)/documents/point_gifts/$(incoming().referenceId)).data.senderId == request.auth.uid &&
                     getAfter(/databases/$(database)/documents/point_gifts/$(incoming().referenceId)).data.receiverId == userId &&
                     getAfter(/databases/$(database)/documents/point_gifts/$(incoming().referenceId)).data.amountPoints == incoming().amountDelta
                   ) ||
                   (
                     incoming().type == 'AUCTION_REFUND' &&
                     incoming().amountDelta > 0 &&
                     !isAppBlocked(request.auth.uid) &&
                     incoming().referenceId is string &&
                     isValidId(incoming().referenceId) &&
                     exists(/databases/$(database)/documents/auctions/$(incoming().referenceId)) &&
                     get(/databases/$(database)/documents/auctions/$(incoming().referenceId)).data.highestBidderId == userId &&
                     get(/databases/$(database)/documents/auctions/$(incoming().referenceId)).data.currentBid == incoming().amountDelta &&
                     getAfter(/databases/$(database)/documents/auctions/$(incoming().referenceId)).data.highestBidderId == request.auth.uid
                   ) ||
                   ((hasAdminCap('canManageEconomy') || hasAdminCap('canGrantRewards')) &&
                     incoming().type in ['ADMIN_EMIT', 'ADMIN_BURN', 'EVENT_REWARD', 'AUCTION_REFUND'])
                 );
```

### 2.2 `/users/{userId}/economy_wallet_ext/{docId}`

En `create` para terceros (receptor de regalo o reembolso de subasta), exigir que todos los campos ajenos arranquen en `0`/vacío:

```javascript
// Dentro de allow create:
(!isAppBlocked(request.auth.uid) &&
 incoming().extraEarnedPoints == 0 &&
 incoming().extraSpentPoints == 0 &&
 incoming().lifetimeFromMissionsEvents == 0 &&
 incoming().giftsSentPoints == 0 &&
 incoming().auctionEscrowPoints == 0 &&
 incoming().tradeVolumePoints == 0 &&
 incoming().adminEmitPoints == 0 &&
 incoming().adminBurnPoints == 0 &&
 incoming().seasonPoints == 0 &&
 incoming().equippedTitle == '' &&
 incoming().equippedNameColorHex == '' &&
 incoming().equippedCardStyleId == '' &&
 incoming().activeClubId == '' &&
 incoming().activeClubName == '' &&
 incoming().activeClubBadge == '')
```

En `update` para dueño y terceros:
- **Receptor de regalo (`!isOwner`)**: exige `incoming().giftsReceivedPoints - existing().giftsReceivedPoints <= maxSingleGiftCfg()` y `receivedGiftsCount == existing().receivedGiftsCount + 1` (y si agregas `lastGiftRefId` al modelo en el futuro, validar `existsAfter(/point_gifts/$(lastGiftRefId))`).
- **Reembolso de subasta (`!isOwner`)**: validar en la medida de lo posible con Cloud Functions (ver sección 4) porque Firestore rules sin `lastRefundAuctionId` no pueden vincular un contador agregado a una subasta concreta sin lectura adicional.

### 2.3 `/users/{userId}/mission_claims/{claimId}`

```javascript
allow create: if isValidId(userId) &&
                 isValidId(claimId) &&
                 isOwner(userId) &&
                 !isAppBlocked(request.auth.uid) &&
                 !isPointEarningBlocked(request.auth.uid) &&
                 incoming().claimId == claimId &&
                 incoming().userId == userId &&
                 incoming().missionId is string && isValidId(incoming().missionId) &&
                 incoming().periodKey is string && incoming().periodKey.size() >= 2 && incoming().periodKey.size() <= 40 &&
                 claimId == incoming().missionId + '__' + incoming().periodKey &&
                 exists(/databases/$(database)/documents/economy_missions/$(incoming().missionId)) &&
                 get(/databases/$(database)/documents/economy_missions/$(incoming().missionId)).data.active == true &&
                 incoming().rewardPoints == get(/databases/$(database)/documents/economy_missions/$(incoming().missionId)).data.rewardPoints &&
                 incoming().seasonPointsReward == get(/databases/$(database)/documents/economy_missions/$(incoming().missionId)).data.seasonPointsReward &&
                 isValidTimestamp(incoming().createdAt) &&
                 isValidTimestamp(incoming().updatedAt);
```

### 2.4 `/users/{userId}/gift_limits/{dayKey}`

Reemplazar los topes fijos `25000` / `50000` por `dailySendCapCfg()` y `dailyReceiveCapCfg()`, y exigir en `update` del receptor que solo pueda incrementar `receivedPointsToday` hasta `existing().receivedPointsToday + maxSingleGiftCfg()`:

```javascript
allow update: if isValidId(userId) && isValidId(dayKey) && isSignedIn() && !isAppBlocked(request.auth.uid) &&
                 incoming().userId == existing().userId &&
                 incoming().dayKey == existing().dayKey &&
                 (
                   (isOwner(userId) &&
                    incoming().sentPointsToday >= existing().sentPointsToday &&
                    incoming().sentPointsToday <= dailySendCapCfg() &&
                    (incoming().sentPointsToday - existing().sentPointsToday) <= maxSingleGiftCfg()) ||
                   (incoming().diff(existing()).affectedKeys().hasOnly(['receivedPointsToday', 'updatedAtMs', 'updatedAt']) &&
                    incoming().receivedPointsToday > existing().receivedPointsToday &&
                    (incoming().receivedPointsToday - existing().receivedPointsToday) <= maxSingleGiftCfg() &&
                    incoming().receivedPointsToday <= dailyReceiveCapCfg())
                 ) &&
                 isValidTimestamp(incoming().updatedAt);
```

### 2.5 `/point_gifts/{giftId}`

Añadir validación de `badgeType`, formato de `dayKey`, tope dinámico `maxSingleGiftCfg()` y verificación de actualización de `gift_limits`:

```javascript
incoming().amountPoints is int &&
incoming().amountPoints >= 1 &&
incoming().amountPoints <= maxSingleGiftCfg() &&
incoming().badgeType in ['RECOGNITION', 'THANK_YOU', 'MILESTONE', 'COLLECTOR_CHEER', 'SEASON_GIFT'] &&
incoming().dayKey is string &&
incoming().dayKey.matches('^[0-9]{4}-[0-9]{2}-[0-9]{2}$') &&
existsAfter(/databases/$(database)/documents/users/$(request.auth.uid)/gift_limits/$(incoming().dayKey))
```

### 2.6 `/community_polls/{pollId}` y `/poll_votes/{voteId}`

En `/community_polls/{pollId}` (`allow update` para usuarios):

```javascript
!isAppBlocked(request.auth.uid) &&
existing().active == true &&
isWithinTimeWindow(existing()) &&
incoming().diff(existing()).affectedKeys().hasOnly(['options', 'totalVotes', 'updatedAtMs', 'updatedAt']) &&
incoming().options is list &&
incoming().options.size() == existing().options.size() &&
incoming().totalVotes is int &&
incoming().totalVotes > existing().totalVotes &&
(incoming().totalVotes - existing().totalVotes) <= existing().maxVotesPerUser &&
existsAfter(/databases/$(database)/documents/poll_votes/$(pollId + '__' + request.auth.uid))
```

> Nota: Firestore Security Rules no soporta bucles dinámicos sobre `options[i]`; para verificar que ninguna opción individual disminuyó votos sin iterar, limita las encuestas a un máximo pequeño o valida el delta en una Cloud Function `onCall`.

En `/poll_votes/{voteId}`:

```javascript
exists(/databases/$(database)/documents/community_polls/$(incoming().pollId)) &&
get(/databases/$(database)/documents/community_polls/$(incoming().pollId)).data.active == true &&
isWithinTimeWindow(get(/databases/$(database)/documents/community_polls/$(incoming().pollId)).data) &&
incoming().votesCast <= get(/databases/$(database)/documents/community_polls/$(incoming().pollId)).data.maxVotesPerUser
```

### 2.7 `/exclusive_events/{eventId}` y `/event_entries/{entryId}`

En `/exclusive_events/{eventId}` (`allow update` para usuarios):

```javascript
!isAppBlocked(request.auth.uid) &&
existing().active == true &&
isWithinTimeWindow(existing()) &&
(!('maxParticipants' in existing()) || existing().maxParticipants == 0 || existing().participantsCount < existing().maxParticipants) &&
incoming().diff(existing()).affectedKeys().hasOnly(['participantsCount', 'updatedAtMs', 'updatedAt']) &&
incoming().participantsCount == existing().participantsCount + 1 &&
!exists(/databases/$(database)/documents/event_entries/$(eventId + '__' + request.auth.uid)) &&
existsAfter(/databases/$(database)/documents/event_entries/$(eventId + '__' + request.auth.uid))
```

### 2.8 `/community_clubs/{clubId}` y `/club_memberships/{membershipId}`

En `/community_clubs/{clubId}`:
- `create`: exigir `existsAfter(/databases/$(database)/documents/club_memberships/$(clubId + '__' + request.auth.uid))` y `getAfter(...).data.role == 'OWNER'`.
- `update` (dueño): separar edición de metadatos (`name`, `description`, `badgeLabel`, `accentColorHex`, `internalEventNote`) de expansión de cupos (`maxMembers == existing().maxMembers + 15` y `<= 500`).
- `update` (join): exigir `existing().active == true` y `existing().membersCount < existing().maxMembers`.

En `/club_memberships/{membershipId}`:
- `create` cuando `incoming().role == 'MEMBER'`: exigir `existsAfter(/community_clubs/$(clubId))`, `getAfter(...).data.membersCount == get(...).data.membersCount + 1` y `get(...).data.active == true`.

### 2.9 `/auctions/{auctionId}`

```javascript
!isAppBlocked(request.auth.uid) &&
existing().status == 'ACTIVE' &&
incoming().status == 'ACTIVE' &&
isWithinTimeWindow(existing()) &&
(!('sellerId' in existing()) || existing().sellerId != request.auth.uid) &&
existing().highestBidderId != request.auth.uid &&
incoming().highestBidderId == request.auth.uid &&
incoming().highestBidderName is string && incoming().highestBidderName.size() <= 40 &&
incoming().currentBid is int && incoming().currentBid <= 500000 &&
incoming().bidsCount == existing().bidsCount + 1 &&
(
  (existing().bidsCount == 0 && incoming().currentBid >= existing().startingBid) ||
  (existing().bidsCount > 0 && incoming().currentBid >= minAuctionNextBid(existing()))
) &&
incoming().diff(existing()).affectedKeys().hasOnly([
  'currentBid', 'highestBidderId', 'highestBidderName', 'bidsCount', 'updatedAtMs', 'updatedAt'
])
```

### 2.10 `/economy_leaderboards/{userId}`

El riesgo principal es que el usuario cliente escribe su propio documento de ranking (`lifetimeEarned`, `availableBalance`, `rank`, `prestigeScore`, `seasonPoints`). Mientras no exista una Cloud Function que proyecte este documento, añade al menos estas cotas en `allow update` para el dueño:
- `incoming().lifetimeEarned >= existing().lifetimeEarned` (el histórico no debe bajar por un cliente manipulado).
- `incoming().availableBalance <= incoming().lifetimeEarned` y `incoming().publicBalanceSort == (incoming().showBalancePublicly ? incoming().availableBalance : 0)`.
- Restringe las escrituras de cambio de `rank`, `prestigeScore` o saltos anómalos de `lifetimeEarned` a Cloud Functions con Admin SDK.

---

## 3. Índices compuestos recomendados en Firestore

Configurar en **Firebase Console → Firestore Database → Indexes**:

1. `point_gifts`: `receiverId` (ASC), `createdAtMs` (DESC)
2. `point_gifts`: `senderId` (ASC), `createdAtMs` (DESC)
3. `auction_bids`: `auctionId` (ASC), `amount` (DESC)
4. `economy_leaderboards`: `publicBalanceSort` (DESC), `showBalancePublicly` (ASC) *(si en el futuro filtras en servidor en lugar de en cliente)*
5. `poll_votes`: `userId` (ASC), `updatedAtMs` (DESC)
6. `event_entries`: `userId` (ASC), `createdAtMs` (DESC)

---

## 4. Operaciones que requieren Cloud Functions (no resolubles solo con Rules)

Las reglas de Firestore son declarativas y no ejecutan lógica server-side ni verificaciones criptográficas contra el historial completo de colecciones. Para integridad económica total en producción, migra gradualmente estas 4 acciones a Cloud Functions (`onCall` con App Check habilitado):

1. **`claimMission`**: verifica progreso real (episodios/colección/eventos/regalos) y escribe `mission_claims` + `economy_wallet_ext` + `economy_ledger` con Admin SDK.
2. **`sendGift`**: evita manipulación de contadores `giftsReceivedPoints` y calcula el `dayKey` UTC del servidor y la alerta `GIFT_SPIKE`.
3. **`placeBid` + cierre de subastas programado**: valida incremento porcentual, impide condiciones de carrera en el último segundo (anti-sniping opcional) y adjudica/reembolsa de forma autoritativa.
4. **Proyección de `/economy_leaderboards/{userId}`**: trigger `onDocumentWritten` en `users/{userId}/economy_wallet_ext/state` y perfil público, cerrando `allow write: if false` al cliente.

---

## 5. Checklist de pruebas en emulador (`firestore.test.js`)

Ejecutar tras aplicar las reglas antes de publicarlas en producción:

- [ ] **Ledger**: dueño puede crear `POLL_VOTE` negativo y `MISSION_REWARD` exacto a `economy_missions/{id}`, pero recibe `PERMISSION_DENIED` al crear `ADMIN_EMIT` o un `MISSION_REWARD` alterado.
- [ ] **Misiones**: rechaza `claimId` distinto de `{missionId}__{periodKey}`, misión con `active == false`, o `rewardPoints` distinto al catálogo.
- [ ] **Regalos**: rechaza auto-regalo, monto `> giftMaxSingleAmount`, `badgeType` inválido y `dayKey` malformado. Permite envío válido con `gift_limits` y `GIFT_RECEIVED` atómico.
- [ ] **Votaciones**: rechaza voto antes de `startsAtMs`, después de `endsAtMs`, con `active == false` o superando `maxVotesPerUser`.
- [ ] **Eventos**: rechaza inscripción si `participantsCount >= maxParticipants` o si falta `event_entries/{eventId}__{uid}` en la transacción.
- [ ] **Clubes**: rechaza `create` sin membresía `OWNER` en la misma transacción; rechaza `join` en club inactivo o lleno; permite `update` de nombre/descripción/insignia/color/nota solo al `ownerId`.
- [ ] **Subastas**: rechaza oferta antes de `startsAtMs`, después de `endsAtMs`, auto-sobreoferta del `highestBidderId`, oferta del `sellerId` y oferta menor a `minAuctionNextBid`.
- [ ] **Leaderboards**: rechaza `availableBalance > lifetimeEarned` y `publicBalanceSort != 0` cuando `showBalancePublicly == false`.
