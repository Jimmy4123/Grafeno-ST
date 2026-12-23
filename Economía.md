# Prompt exhaustivo para finalizar Economía y Prestigio en Firebase (Grafeno ST)

Usa este documento como **prompt directo** en tu espacio de código donde Firebase sí está disponible. Asume que Firebase debería estar habilitado, **pero primero comprueba y configura todo lo que falte** antes de desplegar reglas o probar transacciones reales.

---

## Prompt listo para copiar y pegar

> Actúa como ingeniero senior de Android (Kotlin + Jetpack Compose + Firebase Firestore). Acabamos de implementar en el código cliente y de dominio la mejora integral de **Economía y Prestigio** de **Grafeno ST** (motor macroeconómico con índices automáticos acotados por admin, ventajas reales por rango/prestigio, quema real de comisiones P2P, gating por rango en misiones/subastas, compra atómica en tienda y corrección de alertas antifraude).
>
> **Regla crítica:** Este espacio de código tiene acceso a Firebase. Antes de modificar reglas o ejecutar pruebas, **verifica** el estado real de configuración de Firebase; si falta cualquier pieza (configuración de app, base de datos, Auth Google Sign-In, reglas, índices o emulador), **configúrala primero** sin inventar valores ni usar `signInAnonymously()`.
>
> Mantén cumplimiento estricto con Google Play Creator Program (puntos virtuales obtenidos por actividad, sin apuestas ni pagos con dinero real, sin cajas de botín, sin anuncios) y no introduzcas referencias a marcas de terceros.
>
> ### Fase 1 — Auditoría y configuración previa de Firebase
> 1. Comprueba y, si falta algo, configura/aprovisiona:
>    - `app/google-services.json` o `firebase_applet_config.xml` (sin `project_id` placeholder como `remixed-project-id`).
>    - Base de datos Firestore activa y coincidente con el ID usado por el cliente (`firestore_database_id` o `(default)`).
>    - Autenticación Google Sign-In con Credential Manager (`GetSignInWithGoogleOption`, `default_web_client_id`). **Prohibido** `signInAnonymously()`.
>    - `firebase.json`, `.firebaserc`, `firestore.rules`, `firestore.indexes.json` y `firebase-blueprint.json` sincronizados.
>    - Dependencias Gradle de Firebase BoM / Auth / Firestore y que `compileDebugKotlin` pase.
>    - Disponibilidad de `firebase-tools` y emulador local de Firestore (`firebase emulators:exec`) para probar reglas antes de desplegar.
> 2. Reporta brevemente qué estaba listo y qué tuviste que configurar.
>
> ### Fase 2 — Sincronización de `firestore.rules` y `firebase-blueprint.json`
> Audita el estado actual de `firestore.rules` y `firebase-blueprint.json` contra el código cliente ya modificado en:
> - `app/src/main/java/com/example/domain/model/economy/MacroEconomyEngine.kt`
> - `app/src/main/java/com/example/domain/model/economy/RankPerksModels.kt`
> - `app/src/main/java/com/example/domain/model/economy/EconomyCoreModels.kt`
> - `app/src/main/java/com/example/domain/model/economy/EconomyEngagementModels.kt`
> - `app/src/main/java/com/example/domain/model/economy/EconomySocialModels.kt`
> - `app/src/main/java/com/example/domain/model/ProfileModels.kt` (`EconomyConfig`)
> - `app/src/main/java/com/example/data/remote/firebase/AdminFirestoreModels.kt` (`EconomyConfigDoc`)
> - `app/src/main/java/com/example/data/remote/firebase/economy/EconomyFirestoreModels.kt`
> - `app/src/main/java/com/example/data/remote/firebase/economy/AdminEconomyOpsRepository.kt`
> - `app/src/main/java/com/example/data/remote/firebase/economy/EconomyEngagementRepository.kt`
> - `app/src/main/java/com/example/data/remote/firebase/economy/EconomySocialRepository.kt`
> - `app/src/main/java/com/example/data/remote/firebase/CommunityProfileRepository.kt` (`purchaseStoreItemTransaction`)
>
> Actualiza `firestore.rules` y `firebase-blueprint.json` aplicando **todos** estos cambios exactos:
>
> 1. **Documento de configuración macro (`app_config/economy` o la ruta usada por `AdminControlRepository`)**
>    Permitir y validar los 9 campos nuevos (en `hasOnly` / validación de tipos y rangos):
>    - `autoStabilizationEnabled`: `bool`
>    - `targetBurnRatio`: `number` en `[0.15, 0.70]`
>    - `minPriceMultiplier`: `number` en `[0.75, 1.05]`
>    - `maxPriceMultiplier`: `number` en `[minPriceMultiplier, 1.75]` y `>= 1.00`
>    - `minRewardMultiplier`: `number` en `[0.50, 1.00]`
>    - `maxRewardMultiplier`: `number` en `[minRewardMultiplier, 1.50]` y `>= 1.00`
>    - `baseP2pFeeRate`: `number` en `[0.0, 0.20]`
>    - `baseAuctionFeeRate`: `number` en `[0.0, 0.15]`
>    - `starterPriceProtection`: `bool`
>    - Solo escritura con capacidad admin (`canManageEconomy`).
>
> 2. **Ledger inmutable `/users/{userId}/economy_ledger/{entryId}`**
>    - Añadir a los `type` permitidos para el propietario (`isOwner(userId)` y `amountDelta <= 0`):
>      - `'TRANSFER_FEE'` (comisión P2P quemada en `sendGift`)
>      - `'AUCTION_FEE'` (comisión de subasta quemada al cierre si se implementa liquidación de subasta)
>    - Para `'GIFT_RECEIVED'` (creado por `senderId == request.auth.uid` en la cuenta del receptor):
>      - **Cambiar la validación del monto** para aceptar el monto neto real acreditado:
>        `let gift = getAfter(/databases/$(database)/documents/point_gifts/$(incoming().referenceId)).data;`
>        `gift.netAmountPoints == incoming().amountDelta` (o mantener fallback `gift.amountPoints - gift.feeBurned == incoming().amountDelta` para compatibilidad con regalos legacy donde `feeBurned == 0`).
>    - Para `'MISSION_REWARD'`:
>      - Actualmente exige `mission.rewardPoints == incoming().amountDelta`.
>      - **Actualizar** para tolerar la recompensa efectiva acotada (multiplicador macro + temporada + bonus rango):
>        `incoming().amountDelta >= 0 && incoming().amountDelta <= 10000` y validar contra `mission.rewardPoints` con un rango acotado por los límites de `economy` config (por ejemplo `floor(base * 0.5)` a `ceil(base * maxRewardMultiplier * 3.0 * 1.15)`), o bien calcularlo en Cloud Function (ver Fase 4).
>
> 3. **Billetera extendida `/users/{userId}/economy_wallet_ext/state`**
>    - En el `create`/`update` cruzado hecho por el remitente de un regalo (`GIFT_RECEIVED`):
>      - **Actualizar** el delta acreditado al receptor (`giftsReceivedPoints - existing.giftsReceivedPoints`) para que coincida con `gift.netAmountPoints` (y nunca exceda `gift.amountPoints`), con `feeBurned >= 0` y `netAmountPoints + feeBurned == amountPoints`.
>    - En `update` del propio usuario durante `purchaseStoreItemTransaction`:
>      - Confirmar que el incremento atómico de `tradeVolumePoints` y la creación simultánea de `economy_ledger` (`STORE_PURCHASE`), `store_wallet` y `purchase_receipts` funcionan dentro de la misma transacción.
>      - Añadir protección de rango de precio en `purchase_receipts` y `store_wallet.spentPoints` si las reglas validan `pricePoints == cosmetic.pricePoints`: permitir un precio efectivo acotado (mín. `65%` del precio base por descuentos de rango/deflación y máx. `175%` por inflación; `0` solo si es starter gratuito).
>
> 4. **Colección `/point_gifts/{giftId}`**
>    Permitir y validar los 3 campos nuevos:
>    - `feeBurned`: `int` >= 0 y `< amountPoints` (o `0` si `amountPoints == 1`)
>    - `netAmountPoints`: `int` >= 1 y `netAmountPoints + feeBurned == amountPoints`
>    - `anomalyReason`: `string` tamaño <= 240
>    - Verificar que `flaggedAnomaly` sea `bool` y que cuando `amountPoints >= giftAnomalyThresholdCfg()`, las reglas exijan `flaggedAnomaly == true` (evita que un cliente modificado oculte alertas antifraude).
>    - En `/users/{userId}/gift_limits/{dayKey}`:
>      - Permitir que `dailySendCap` efectivo escale según el rango si decides validarlo en reglas (hasta un máximo de `25000` o `baseDailyCap * 1.8`, usando los puntos históricos del perfil/leaderboard como cota superior).
>      - Para el receptor (`receivedPointsToday`), aceptar el incremento por `gift.netAmountPoints` (no solo `gift.amountPoints`).
>
> 5. **Colección `/economy_missions/{missionId}` y `/users/{userId}/mission_claims/{claimId}`**
>    - Añadir `minRankRequired` (`'BRONCE' | 'PLATA' | 'ORO' | 'PLATINO' | 'ELITE'`).
>    - Nunca persistir `isPreview == true` en Firestore (las misiones publicadas por admin siempre son reales).
>    - En `mission_claims`:
>      - Permitir que `rewardPoints` y `seasonPointsReward` reflejen los valores efectivos acotados (mismo límite seguro que en `economy_ledger`), verificando que la misión exista y `active == true`.
>      - Si `economy_leaderboards/{uid}` existe y `mission.minRankRequired != 'BRONCE'`, validar que el rango histórico del usuario cumpla el mínimo requerido.
>
> 6. **Colección `/auctions/{auctionId}` y `/auction_bids/{bidId}`**
>    - Añadir `minRankRequired` (`'BRONCE' | 'PLATA' | 'ORO' | 'PLATINO' | 'ELITE'`).
>    - En `placeBid` (`auction_bids` create / `auctions` update):
>      - Validar que el usuario cumpla `minRankRequired` (si `auction.minRankRequired != 'BRONCE'`, comprobar `economy_leaderboards/{uid}.lifetimeEarned` >= umbral del rango: Plata `1000`, Oro `5000`, Platino `15000`, Élite `40000`).
>      - Comprobar atomicidad del reembolso al líder desplazado (`auctionRefundPoints`, `AUCTION_REFUND` ledger) con `balanceAfter`/`lifetimeAfter` consistentes.
>
> 7. **Compatibilidad legacy (`store_wallet`, `point_claims`, `admin_grants`)**
>    - No rompas cuentas existentes ni colecciones legacy.
>    - Verifica que `UnifiedEconomySnapshot` sume correctamente `baseAvailablePoints` + `walletExt.netAvailableDelta` sin doble conteo de compras (`tradeVolumePoints` es solo métrica de volumen; el gasto de tienda vive en `store_wallet.spentPoints`).
>    - Verifica que **ninguna** transacción cliente pueda falsificar `adminEmitPoints`, `adminBurnPoints` ni saldos negativos.
>
> 8. **Snapshot macroeconómico opcional (`/economy_market/current`)**
>    - Crea el esquema opcional `/economy_market/current` (lectura pública para usuarios autenticados, escritura solo admin o Cloud Function programada) para cachear `cpiIndexPoints`, `priceIndexMultiplier`, `rewardDampingMultiplier`, `p2pTransferFeeRate`, `auctionBuyerFeeRate`, `burnRatio`, `giniCoefficient`, `topHolderShare`, `velocityEstimate`, `health` y `updatedAtMs`.
>    - Esto evita que cada cliente lea 150 documentos de `economy_leaderboards` al abrir el Hub de Economía cuando la comunidad crezca.
>
> ### Fase 3 — Índices compuestos (`firestore.indexes.json`)
> Comprueba y agrega si faltan:
> - `point_gifts`: `(flaggedAnomaly ASC, createdAtMs DESC)` (panel admin de alertas antifraude).
> - `point_gifts`: `(receiverId ASC, createdAtMs DESC)` y `(senderId ASC, createdAtMs DESC)`.
> - `economy_ledger`: `(userId ASC, createdAtMs DESC)` (ya subcolección; asegurar orden).
> - `auctions`: `(status ASC, endsAtMs ASC)`.
> - `auction_bids`: `(auctionId ASC, createdAtMs DESC)`.
> - `economy_leaderboards`: índices de ordenación existentes por `lifetimeEarned`, `prestigeScore`, `seasonPoints`, `collectiblesCount`, `giftedPointsTotal`, `publicBalanceSort`.
>
> ### Fase 4 — Pruebas reales en emulador (`firestore.test.js`) y seguridad
> Escribe o amplía `firestore.test.js` y ejecútalo con `firebase emulators:exec --only firestore` cubriendo como mínimo:
> 1. Denegación sin autenticación (`guest` / unauth) en todas las escrituras de economía.
> 2. Denegación cross-user (un usuario no puede editar `store_wallet`, `economy_wallet_ext` ni `economy_ledger` ajenos salvo las excepciones exactas de `GIFT_RECEIVED` y `AUCTION_REFUND`).
> 3. **Regalos P2P con quema de comisión**: envío con `feeBurned` + `netAmountPoints == amountPoints`, creación de `TRANSFER_FEE` en sender y `GIFT_RECEIVED` por `netAmountPoints` en receiver; fallo si el sender manipula `flaggedAnomaly: false` por encima del umbral o infla `netAmountPoints`.
> 4. **Compra atómica en tienda**: una transacción que escribe `store_wallet`, `purchase_receipts`, `economy_wallet_ext.tradeVolumePoints` y `economy_ledger` (`STORE_PURCHASE`); fallo si manipula el precio por debajo del 65% permitido.
> 5. **Misiones**: rechazo si la misión no existe (preview), rechazo por reclamo duplicado (`missionId__periodKey`), rechazo por rango insuficiente (`minRankRequired`), aceptación con recompensa efectiva dentro de cota.
> 6. **Subastas**: rechazo de puja por debajo del mínimo, rechazo de auto-sobrepuja, rechazo por rango insuficiente (`minRankRequired`), reembolso atómico al postor desplazado.
> 7. **Config macro**: rechazo de escritura no-admin, rechazo de `maxPriceMultiplier < minPriceMultiplier` o tasas fuera de rango.
>
> ### Fase 5 — Datos iniciales (seed) y hardening server-side opcional
> 1. Publica en Firestore (vía script admin o desde la pestaña **Admin → Economía → Contenido**) al menos:
>    - 1 temporada activa (`economy_seasons`)
>    - 4–6 misiones reales (`economy_missions`, **sin** `isPreview`) incluyendo al menos una de rango `PLATA` y una de rango `ORO`
>    - 1–2 votaciones (`community_polls`) y 1–2 eventos (`exclusive_events`)
>    - 1 subasta abierta (`BRONCE`) y 1 subasta rara (`ORO` o `PLATINO`)
>    - Parámetros macroeconómicos iniciales en `economy` (`autoStabilizationEnabled: true`, `targetBurnRatio: 0.38`, `baseP2pFeeRate: 0.06`, `baseAuctionFeeRate: 0.05`, `starterPriceProtection: true`).
> 2. *(Opcional recomendado para producción)* Propón Cloud Functions (2nd gen) para:
>    - Recalcular `/economy_market/current` periódicamente (ej. cada hora) sin depender del cliente.
>    - Liquidar subastas expiradas (`ENDED`) quemando la comisión `AUCTION_FEE` y acreditando el ítem al ganador.
>    - Validar claims de misiones y descuentos/comisiones del lado servidor como única fuente de autoridad.
>
> ### Fase 6 — Verificación final y despliegue
> 1. Ejecuta las pruebas unitarias Kotlin:
>    `./gradlew :app:testDebugUnitTest --tests "com.example.domain.model.economy.*"`
> 2. Ejecuta compilación completa de la app:
>    `./gradlew :app:compileDebugKotlin`
> 3. Ejecuta los tests de reglas en emulador de Firestore.
> 4. Despliega reglas e índices (`firebase deploy --only firestore:rules,firestore:indexes`).
> 5. Entrega un resumen técnico breve con: qué se verificó/configuró, cambios en reglas/índices, evidencia de salida de pruebas (JVM + emulador) y cualquier limitación pendiente.
