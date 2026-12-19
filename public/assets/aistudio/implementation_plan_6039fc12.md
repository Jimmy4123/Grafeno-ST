# Evolución y Endurecimiento del Panel de Administración

Plan técnico para ampliar la consola de administración con un buzón unificado de reportes, gestión de roles por plantillas con ajustes individuales, lectura de saldos y desglose de puntos, programación de eventos, códigos canjeables, alertas internas de seguridad y refuerzo completo de autorización en reglas de servidor y repositorios.

## Revisión de Usuario y Decisiones Críticas

> [!IMPORTANT]
> Confirma el correo de Super Admin antes de ejecutar: actualmente tanto las reglas de seguridad como la política de acceso fijan `saoblood77@gmail.com` como cuenta raíz, mientras que tu sesión de entorno muestra `escobarjimmy777@gmail.com`. Por defecto se mantendrá `saoblood77@gmail.com` intacto para evitar bloqueos accidentales salvo que indiques reemplazarlo o añadir otro administrador.

- **Decisión confirmada — Buzón de Reportes:** Soportará cuatro categorías unificadas: comentarios, perfiles de usuario, episodios o streams rotos, y soporte general, todas con filtros combinados.
- **Decisión confirmada — Sistema de Roles:** Plantillas de rol reutilizables (con nombre personalizado y conjunto de permisos) asignables a cualquier cuenta, más la posibilidad de ajustar permisos puntuales por usuario.
- **Decisión confirmada — Saldos de Puntos:** Los administradores con permiso de regalos o moderación podrán leer el saldo disponible y el desglose completo de puntos de cada usuario (bienvenida, episodios, series completadas, guardados, rachas/comentarios, bonus admin y gastado).
- **Decisión confirmada — Módulos adicionales:** Programación de eventos con fechas de inicio/fin y vista previa en vivo, panel de avisos y alertas internas de seguridad, y cola de códigos canjeables para regalos.
- **Elección recomendada por defecto:** La consola conservará su sistema visual flotante traslúcido con controles accesibles (`48.dp` mínimos), pero se dividirá en módulos cohesivos por pestaña para evitar archivos extensos y facilitar su mantenimiento.

---

## 1. Visión General y Concepto Central

- **Qué resuelve:** Centraliza la operación de la comunidad en una consola modular que cubre ciclo de vida de eventos, economía configurable, entrega y auditoría de recompensas, moderación profunda de cuentas, atención de reportes multi-origen, delegación granular de permisos y monitoreo de seguridad.
- **Público objetivo:** Super Admin y administradores delegados (moderadores de comunidad, editores de eventos, gestores de economía y soporte técnico), cada uno viendo únicamente las secciones autorizadas por su rol activo.
- **Valor principal:** Elimina puntos ciegos operativos (saldos invisibles, reportes dispersos, eventos sin vigencia) y cierra brechas reales de escalada de privilegios, suplantación de auditoría, abuso de alias reservados y manipulación de saldos en cliente.

---

## 2. Experiencia de Usuario y Diseño Visual

### Flujos clave de usuario

1. **Buzón de Reportes (nueva pestaña en la píldora inferior):**
   - Contadores rápidos por estado (`Abiertos`, `En revisión`, `Resueltos`, `Descartados`).
   - Filtros por tipo (`Todos`, `Comentarios`, `Perfiles`, `Episodios rotos`, `Soporte`), prioridad (`Baja`, `Normal`, `Alta`, `Urgente`), estado y búsqueda por texto, usuario o ID.
   - Al abrir un reporte se muestra el contexto completo (captura textual del comentario, perfil reportado, slug/episodio y servidor afectado, o mensaje de soporte) y acciones directas según permisos: marcar en revisión, resolver con nota interna, descartar, eliminar comentario, o saltar al expediente de la cuenta.
   - Flujo de envío habilitado para usuarios desde comentarios (existente), perfiles públicos, pantalla de reproductor/detalle de episodio (reportar enlace caído) y ajustes (soporte general).

2. **Eventos (programación y vista previa):**
   - Filtros por estado operativo (`Activos ahora`, `Programados`, `Pausados`, `Expirados`).
   - Editor con plantillas rápidas, selector de audiencia (`Todos`, `Solo registrados`, `Nuevos`), prioridad de orden, fecha/hora de inicio y expiración opcional, botón/CTA opcional (ir a Tienda, Perfil o un anime), y **vista previa en tiempo real** del banner exactamente como lo verá el usuario.
   - Validación automática de rango de fechas (fin mayor que inicio) y filtrado automático en la app para que los eventos programados no aparezcan antes de tiempo ni sigan visibles al expirar.

3. **Regalos y Códigos Canjeables:**
   - Vista unificada del saldo real de cada cuenta al seleccionarla: `Disponible`, `Total ganado`, `Actividad`, `Bonus admin` y `Gastado`, junto con su lista de cosméticos regalados y la opción de **revocar ítems específicos**.
   - Segmentación de entrega: cuenta individual, selección múltiple, solo staff/roles activos, o toda la comunidad (con confirmación explícita y límite de seguridad por lote).
   - Nueva subsección **Códigos canjeables**: crear códigos con puntos bonus y/o cosméticos incluidos, límite de usos totales, fecha de expiración, estado activo/pausado y consulta de canjes realizados. Los usuarios podrán canjearlos desde su perfil con validación atómica contra doble uso.
   - Atajos de paquetes predefinidos (pack de bienvenida, compensación de caída, set estacional).

4. **Cuentas (expediente y moderación profunda):**
   - Filtros rápidos (`Todas`, `Activas`, `Suspendidas`, `Staff`, `Con bonus`, `Con reportes`) y ordenamiento (`Recientes`, `Más puntos`, `Más episodios`, `Más reportes`).
   - Tarjeta de **Expediente de Cuenta** desplegable con avatar, `@handle`, estado de verificación, UID copiable, resumen completo de puntos, cantidad de cosméticos propios/regalados, reportes recibidos y emitidos, advertencias internas acumuladas y estado de sanción.
   - Acciones directas: emitir advertencia formal (sin banear), aplicar/levantar suspensión (temporal o permanente con opción de ocultar perfil), forzar cambio de `@handle`, añadir notas internas visibles solo para staff, y enviar regalo rápido.
   - Historial unificado de sanciones (activas y expiradas) en lugar de mostrar solo baneos vigentes.

5. **Economía ampliada:**
   - Nuevos parámetros configurables y validados en rango seguro:
     - Recompensas base: bono de bienvenida, por episodio visto, por serie completada, por guardar en lista.
     - Nuevos disparadores y control: recompensa por primer comentario del día (con tope diario de comentarios premiados), bono por racha diaria consecutiva (3/7 días), multiplicador global de evento (`1.0x` a `3.0x`) con interruptor rápido, costo base de cambio de alias opcional y tope máximo de regalo individual para admins delegados.
     - Controles anti-abuso: minutos mínimos vistos antes de premiar episodio, enfriamiento entre recompensas y límite diario global.
   - Simulador en vivo de progresión: estima cuántos días y episodios requiere un usuario para desbloquear un cosmético esencial, destacado o limitado con la configuración actual.

6. **Roles y Permisos (plantillas + ajustes por cuenta):**
   - Dos subvistas claras: **Plantillas de rol** (crear, renombrar, duplicar, editar color/etiqueta y eliminar plantillas reutilizables como `Moderador`, `Editor de Eventos`, `Gestor de Tienda`, `Soporte`) y **Asignaciones** (buscador de usuarios sin límite visual de 15 cuentas, selección de plantilla base e interruptores de ajuste fino por usuario).
   - Catálogo de permisos granulares ampliado:
     - `Catálogo de tienda`
     - `Eventos y anuncios`
     - `Economía y multiplicadores`
     - `Regalos y códigos canjeables`
     - `Moderación de cuentas y alias`
     - `Gestión de buzón de reportes`
     - `Personalización de identidad`
     - `Lectura de auditoría y alertas`
   - Matriz visual de quién tiene qué acceso dentro del panel y protección explícita que impide que cualquier delegado modifique roles, se auto-desbanee o intervenga al Super Admin.

7. **Auditoría y Alertas Internas de Seguridad:**
   - Vista combinada con pestaña de **Alertas de seguridad** (detección automática en consola de intentos de acciones sensibles, picos de regalos, baneos masivos, cuentas con múltiples reportes abiertos, cambios de economía y códigos cercanos a agotarse) y **Registro de auditoría** filtrable por acción, actor y rango de fecha.

### Identidad visual y movimiento

- **Dirección estética:** Mantenemos el lenguaje oscuro traslúcido existente con píldora superior de indicadores (`KPIs` incluyendo badge de reportes abiertos), píldora inferior flotante con scroll horizontal suave y tarjetas de vidrio con bordes sutiles por categoría.
- **Paleta semántica:** Reutiliza los tokens del tema activo (`primaryAccent`, `glassSurfaceElevated`, `glassBorder`) y acentos semánticos consistentes (`BadgeAmber` para roles/regalos/economía, `BadgeEmerald` para resueltos/activos, `ErrorRed` para sanciones y alertas críticas).
- **Tipografía y densidad:** Escala tipográfica Material 3 existente con jerarquía clara entre encabezados de sección, métricas numéricas tabulares y etiquetas compactas de filtro.
- **Interacción y accesibilidad:** Todos los controles interactivos mantienen área táctil mínima de `48.dp`, `contentDescription` significativos, `testTag` en `snake_case`, estados vacíos con icono guía y transiciones cortas con `AnimatedContent`/`animateColorAsState`. La píldora superior e inferior respetan `statusBarsPadding` y `navigationBarsPadding`.

---

## 3. Decisiones Clave de Producto y Compromisos

- **Buzón unificado (`moderation_reports`) con compatibilidad hacia atrás**
  - *Enfoque elegido:* Incorporar una colección unificada `moderation_reports` que soporte reportes de `COMMENT`, `PROFILE`, `EPISODE` y `SUPPORT`, manteniendo lectura combinada de los `comment_reports` existentes para no perder historial ni romper reportes previos.
  - *Por qué:* Permite filtros rápidos por tipo, prioridad y estado en una sola bandeja sin migraciones destructivas.
  - *Alternativa descartada:* Crear cuatro colecciones separadas (complicaría la ordenación, paginación y filtros en Firestore).

- **Permisos efectivos mediante rol delegado + techo de seguridad en reglas**
  - *Enfoque elegido:* Las plantillas de rol (`admin_role_templates`) definen configuraciones reutilizables; al asignarlas a un usuario se materializa el documento `admin_roles/{uid}` con los permisos efectivos finales (plantilla + ajustes puntuales).
  - *Por qué:* Las reglas de Firestore evalúan en un solo `get()` los permisos exactos del usuario sin encadenar lecturas adicionales ni acercarse al límite de expresiones del servidor.
  - *Alternativa descartada:* Resolver herencia en tiempo de ejecución en reglas de Firestore (mayor latencia y mayor riesgo de inconsistencia si se edita una plantilla).

- **Lectura administrativa de saldos sin exponer datos privados a otros usuarios**
  - *Enfoque elegido:* Autorizar lectura `get`/`list` a administradores con `canGrantRewards` o `canModerateUsers` sobre `store_wallet` y `point_claims` de cualquier usuario, manteniendo estrictamente bloqueado el acceso entre usuarios normales y manteniendo las subcolecciones privadas (`saved_anime`, `watch_history`, `playback_sessions`, `users`) cerradas solo al dueño.
  - *Por qué:* Cumple la decisión de mostrar el desglose exacto de puntos en Regalos y Cuentas sin publicar el historial de compras de forma abierta.

- **Códigos canjeables con registro por usuario anti-duplicado**
  - *Enfoque elegido:* Cada código (`redeem_codes/{code}`) mantiene contador atómico de usos y subcolección/registro de canjes (`code_redemptions/{code}_{uid}`) validado dentro de transacción y reglas.
  - *Por qué:* Evita condiciones de carrera y bloquea que una misma cuenta canjee dos veces el mismo código.

- **Modularización de la consola administrativa**
  - *Enfoque elegido:* Separar cada pestaña en un componente independiente enfocado y de tamaño manejable, manteniendo estado compartido y validación en el ViewModel y repositorios.
  - *Por qué:* Reduce el riesgo de regresiones, facilita auditorías de código y mejora la mantenibilidad del proyecto abierto.

---

## 4. Arquitectura Técnica y Estrategia de Datos

### Diagrama de arquitectura y flujo de datos

```text
┌─────────────────────────────────────────────────────────────────────────┐
│                    Capa de Presentación (Jetpack Compose)               │
│                                                                         │
│  ┌──────────────────────┐   ┌────────────────────────────────────────┐  │
│  │  Consola Admin       │   │  Puntos de entrada de usuario          │  │
│  │  • Píldora KPI +Nav  │   │  • Perfil (canjear código, reportar)   │  │
│  │  • Catálogo          │   │  • Reproductor (reportar episodio)     │  │
│  │  • Eventos (+Preview)│   │  • Comentarios (reportar comentario)   │  │
│  │  • Regalos (+Códigos)│   │  • Ajustes (soporte general)           │  │
│  │  • Cuentas (+Notas)  │   └───────────────────┬────────────────────┘  │
│  │  • Reportes (Buzón)  │                       │                       │
│  │  • Economía (+Simul.)│                       │                       │
│  │  • Roles (+Plantill.)│                       │                       │
│  │  • Alertas/Auditoría │                       │                       │
│  └──────────┬───────────┘                       │                       │
└─────────────┼───────────────────────────────────┼───────────────────────┘
              ▼                                   ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                       Capa de Estado (ViewModels)                       │
│  • Gating reactivo por AdminAccessState (solo abre listeners permitidos)│
│  • Filtrado/ordenamiento fuera del hilo UI (AppDispatchers.compute)     │
│  • Validación preventiva y estados Result<T> / mensajes sin bloqueo     │
└─────────────────────────────────┬───────────────────────────────────────┘
                                  ▼
┌─────────────────────────────────────────────────────────────────────────┐
│               Capa de Repositorios (Transacciones Atómicas)             │
│  • AdminControlRepository       • CommunityProfileRepository            │
│  • ModerationReportsRepository  • EpisodeCommentsRepository             │
│  • Verificación estricta de IDs, identidad del actor y límites          │
└─────────────────────────────────┬───────────────────────────────────────┘
                                  ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                 Cloud Firestore + Reglas Zero-Trust                     │
│  • global_events        • admin_role_templates  • admin_roles           │
│  • moderation_reports   • comment_reports       • user_warnings         │
│  • redeem_codes         • code_redemptions      • admin_security_alerts │
│  • admin_grants         • user_bans             • app_config            │
│  • users/{uid}/{store_wallet, point_claims} (dueño + admin autorizado)  │
└─────────────────────────────────────────────────────────────────────────┘
```

### Modelo de datos clave

- **`GlobalEventAnnouncement` (ampliado):** Añade `startsAtMs`, `endsAtMs`, `priority`, `targetAudience` (`ALL`, `SIGNED_IN`, `NEW_USERS`), `ctaType` (`NONE`, `STORE`, `PROFILE`, `ANIME`) y `ctaTarget`.
- **`EconomyConfig` (ampliado):** Suma `pointsPerComment`, `dailyCommentRewardCap`, `streak3DayBonus`, `streak7DayBonus`, `globalMultiplier`, `multiplierActive`, `minWatchMinutesForReward`, `handleChangeCost` y `delegatedMaxSingleGift`.
- **`ModerationReport` (nuevo):** `reportId`, `type` (`COMMENT`, `PROFILE`, `EPISODE`, `SUPPORT`), `targetId`, `targetLabel`, `contextRef`, `reporterId`, `reporterHandle`, `reason`, `details`, `priority` (`LOW`, `NORMAL`, `HIGH`, `URGENT`), `status` (`OPEN`, `IN_REVIEW`, `RESOLVED`, `DISMISSED`), `resolutionNote`, `resolvedBy`, `resolvedAtMs`, `createdAtMs`.
- **`AdminRoleTemplate` (nuevo):** `templateId`, `name`, `description`, `accentColorHex`, conjunto booleano de las 8 capacidades granulares y metadatos de actualización.
- **`AdminRoleRecord` (ampliado):** Añade `templateId`, `templateName`, `canManageReports` y `canViewAuditLogs` (manteniendo compatibilidad con documentos anteriores mediante valores por defecto).
- **`UserModerationNote` / `UserWarning` (nuevo):** Advertencias formales y notas internas por cuenta (`warningId`, `userId`, `kind`: `WARNING`/`INTERNAL_NOTE`, `reason`, `issuedBy`, `acknowledged`, `createdAtMs`).
- **`RedeemCode` y `CodeRedemption` (nuevo):** Código en mayúsculas normalizado, `bonusPoints`, `itemIds`, `maxUses`, `usedCount`, `expiresAtMs`, `active`, `note`; y comprobante único `{code}_{uid}` que impide canje duplicado.
- **`AdminSecurityAlert` (nuevo):** Alertas automáticas estructuradas (`alertId`, `severity`, `category`, `summary`, `actorUid`, `targetId`, `acknowledged`, `createdAtMs`).

### Endurecimiento de seguridad y cierre de brechas detectadas

Durante la revisión del esquema y las reglas actuales se identificaron varios vectores de abuso que serán reforzados tanto en `firestore.rules` como en los repositorios:

1. **Bloqueo de auto-privilegios y escalada en regalos y moderación:** Un administrador delegado con permiso de regalos ya no podrá otorgarse puntos o cosméticos a sí mismo ni superar el tope por operación (`delegatedMaxSingleGift`). Un moderador no podrá banear, advertir ni cambiar el `@handle` del Super Admin ni de otra cuenta con rol delegado activo.
2. **Integridad del actor y marcas de tiempo en auditoría:** Toda creación de eventos, catálogo, economía, regalos, sanciones y logs exigirá que la identidad del actor (`createdBy`, `updatedBy`, `bannedBy`, `actorUid`, `actorEmail`) coincida con el token autenticado y restringirá `createdAtMs` para impedir fijar registros falsos en el futuro. Se usará ID único con entropía en logs de auditoría para evitar colisiones en acciones simultáneas.
3. **Protección de perfiles públicos y alias reservados:** La creación y actualización de `public_profiles` aplicará la misma lista de `@handle` reservados que la colección `usernames`, evitando suplantación de nombres de staff o del sistema, y restringirá etiquetas reservadas en insignias.
4. **Control de economía y compras del usuario:** Se acotarán los incrementos permitidos en `point_claims` y se validará consistencia en transacciones de `store_wallet` y `redeem_codes` (sin permitir reducir `spentPoints`, falsificar contadores ni reutilizar códigos ya canjeados). También se endurecerá la actualización de `repliesCount` en comentarios para evitar alteraciones arbitrarias.
5. **Defensa en profundidad en repositorios y pruebas:** Las operaciones de regalo y canje pasarán a `runTransaction` para eliminar condiciones de carrera; la consola dejará de invocar lecturas a `admin_roles` desde cuentas no Super Admin; y se actualizará y ejecutará la suite `firestore.test.js` cubriendo explícitamente todos los intentos de acceso indebido, auto-regalo, suplantación de actor y bypass de permisos antes de compilar.

### Mapa de interacciones y estados

- Cada pantalla de administración valida permisos en tres capas: ocultación en interfaz (según `AdminAccessState`), verificación previa en `AdminConsoleViewModel` y repositorio (`requireCapability` + validación de IDs), y cumplimiento estricto en las reglas de Firestore.
- Los errores de red, permiso o colisión se capturan y muestran de forma clara mediante el sistema de notificaciones flotantes sin bloquear ni cerrar la sesión.
- Todos los cambios de eventos, economía, roles, regalos, códigos, sanciones, advertencias y resolución de reportes registran automáticamente una entrada inmutable en auditoría y, cuando corresponda, una alerta de seguridad interna.
