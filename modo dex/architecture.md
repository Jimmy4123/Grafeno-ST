# Arquitectura — Modo DEX

## Principio de aislamiento
- Las pantallas verticales existentes no importan `com.example.modo_dex.*`.
- Los únicos puntos de integración con la app anfitriona son:
  - `MainActivity.kt` (invoca `DexEntryPoint` y `SmartDexTransitionController` para alternar `DexShell` y la UI móvil compartiendo el mismo `ViewModelStoreOwner`, sin recrear la `Activity`).
  - `SettingsScreen.kt` (fila opcional `Modo DeX` que ejecuta el cambio inmediato de entorno sin abrir diálogos de configuración).
  - `DexSideRail.kt` (acción rápida `Móvil` para volver al modo vertical en un toque/clic y redirigir a `Inicio`).
  - `PlayerScreen.kt`, `PlayerHudOverlay.kt` y `EmbedIframeWebView.kt` (contrato genérico `PlayerExternalHudState` + `LocalPlayerHudExternalConfig`, sin importar `modo_dex`, reutilizando el mismo motor `ExoPlayer`/`WebView` y el mismo HUD visual adaptado a D-pad/TV/DeX).
  - En el catálogo (`Inicio`, `Buscar`, `Mi Lista → Guardados`), pulsar una tarjeta abre la ficha completa (`DexDetailScreen`) con pila de retorno; en `Continuar viendo` e `Historial` se reanuda directamente en el reproductor.
- Las preferencias de Modo DEX residen en un DataStore propio (`dex_mode_preferences`) para no sincronizar ajustes de TV sobre un teléfono móvil vía Firestore.

## Flujo de resolución (`DexModeResolver`)
1. `FORCE_ON` → Activo (`TV_10FT` si `isTelevision`, si no `DEX_DESKTOP`, o `profileOverride`).
2. `FORCE_OFF` → Inactivo (`MobilePortrait`).
3. `autoDetectTv && isTelevision` → `TV_10FT` (`AUTO_TV`).
4. `autoDetectDex && (isDeskMode || (hasExternalDisplay && isLandscape))` → `DEX_DESKTOP` (`AUTO_DEX`).
5. Coincidencia de `landscapePolicy` (por defecto `ALWAYS_LANDSCAPE`) → `DEX_DESKTOP` (`widthDp >= 840`) o `LANDSCAPE_COMPACT` (`AUTO_LANDSCAPE`).
6. Resto → `MobilePortrait`.

Al pulsar el botón de cambio directo, `manualPolicyForToggle()` limpia el override a `AUTO` si el entorno actual ya coincide con el modo elegido, de modo que futuras rotaciones sigan reaccionando de forma automática.

## Transición inteligente (`SmartDexTransitionController` + `DexTransitionOverlay`)
- Arranque en frío: aplica el entorno detectado directamente en `Idle` (sin pantalla intermedia).
- Cambio en ejecución: `Idle → Exiting → Loading → Entering → Idle`.
  - Bloquea pulsaciones duplicadas mientras la transición está activa.
  - Si hay rotación automática a mitad de una transición automática, reconcilia al terminar sin dejar overlays atascados.
  - Recuperación ante `ON_STOP` para evitar bloqueos de ciclo de vida.
- `DexTransitionOverlay` usa estética oscura translúcida con acento violeta sutil (`"Preparando tu espacio"`), desactiva blur/movimiento infinito en `reducedMotion` o `isLowRamDevice`, y avanza de `Loading` a `Entering` cuando el `Inicio` destino dibuja su primer frame y `HomeViewModel` tiene datos/estado resuelto (con límite de seguridad ante red colgada).

## ADRs
- [ADR 001 — Aislamiento por paquete sin módulo Gradle extra](adr/001-aislamiento-sin-modulo-gradle.md)
- [ADR 002 — Perfiles diferenciados TV vs DeX](adr/002-perfiles-tv-vs-dex.md)
- [ADR 003 — Estrategia de foco con Compose BOM 2024.09](adr/003-estrategia-foco-compose-2024.md)
- [ADR 004 — Política de comentarios ocultos en horizontal](adr/004-politica-comentarios-horizontal.md)
- [ADR 005 — Presupuesto de rendimiento para TVs de baja RAM](adr/005-presupuesto-rendimiento-tv.md)
