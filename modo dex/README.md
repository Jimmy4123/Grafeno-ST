# Modo DEX — Grafeno ST

Arquitectura independiente y desacoplada para **Android TV / Google TV**, **Samsung DeX**, **entornos de escritorio** y **orientación horizontal**, manteniendo intacta la experiencia móvil vertical.

## Estructura
- **Código fuente:** `app/src/main/java/com/example/modo_dex/`
  - `core/`: configuración inmutable, `DexPreferencesStore` (DataStore local aislado), `DexModeResolver`, contratos y `DexEntryPoint`.
  - `platform/`: `DexEnvironmentDetector` (`UI_MODE_TYPE_TELEVISION`, `FEATURE_LEANBACK`, `UI_MODE_TYPE_DESK`, periféricos), `PlatformCapabilities`, `DexWindowMetrics`.
  - `performance/`: `DexPerformancePolicy` (`TV_LOW`, `TV_STANDARD`, `DESKTOP_STANDARD`, `DESKTOP_HIGH`), `DexRenderEffects`, `DexMediaBudget`.
  - `focus/`: `DexFocusModifiers`, `DexFocusMemory`, `DexFocusCoordinator`.
  - `navigation/`: `DexBackCoordinator`, `DexKeyDispatcher`.
  - `ux/`: `DpadSeekDebouncer` (300 ms), `CommentsPanelPolicy`, `PlaybackDirectFlowPolicy`, `ControlsAutoHideController`.
  - `ui/`: `components/`, `shell/` (`DexSideRail`, `DexShell`), `home/`, `collection/`, `detail/`, `settings/`.
  - `search/`: `DexSearchScreen`, `DexSearchKeyboard`, `DexFilterDrawer`.
  - `player/`: `DexPlayerHost` (coordinador de teclas/foco y `LocalPlayerHudExternalConfig` sobre el `PlayerHudOverlay` original), `DexPlayerSidePanels`.
- **Pruebas unitarias:** `app/src/test/java/com/example/modo_dex/`
- **Documentación y ADRs:** `modo dex/` (este directorio)

## Activación
Desde la app vertical: **Ajustes → Modo DEX**.
Desde el Modo DEX: riel lateral izquierdo → **Ajustes**.

Modos disponibles:
1. **Activación manual:** Automático / Siempre activo / Desactivado.
2. **Detección automática de TV:** `UI_MODE_TYPE_TELEVISION` o `FEATURE_LEANBACK`.
3. **Detección automática de Samsung DeX / Escritorio:** `UI_MODE_TYPE_DESK`.
4. **Orientación horizontal:** Nunca / Solo tablets (≥ 600 dp) / Siempre en horizontal.
5. **Perfil visual:** Automático / TV (10 pies) / DeX / Escritorio.
6. **Efectos adaptativos:** Automático según hardware / Rendimiento (sin blur) / Estándar.

## Comentarios en horizontal / TV / DeX
Por política explícita (`CommentsPanelPolicy`), los comentarios **nunca se abren automáticamente** en Modo DEX ni interfieren con la reproducción. El usuario puede abrirlos manualmente desde el botón **Comentarios** del HUD del reproductor o pulsando la tecla **`C`**.
