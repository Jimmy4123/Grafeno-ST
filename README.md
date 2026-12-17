# KoriAnime — Guía Técnica y Requisitos de Compilación

Aplicación Android nativa en Kotlin y Jetpack Compose con arquitectura modular (`core`, `domain`, `data`, `ui`) para exploración de catálogo, seguimiento local y reproducción multimedia híbrida (ExoPlayer HLS/MP4 y WebView embebido endurecido).

---

## 1. Requisitos del Entorno para Compilar

| Componente | Requisito / Versión exacta | Origen en el proyecto |
|---|---|---|
| **Sistema Operativo** | Linux, macOS o Windows (x86_64 / ARM64) | — |
| **JDK (Java Development Kit)** | **JDK 11** o superior (`JavaVersion.VERSION_11`) | `app/build.gradle.kts` |
| **Gradle Wrapper** | **Gradle 9.3.1** (`gradle-9.3.1-bin.zip`, `validateDistributionUrl=true`) | `gradle/wrapper/gradle-wrapper.properties` |
| **Android Gradle Plugin (AGP)** | **9.1.1** | `gradle/libs.versions.toml` |
| **Kotlin + Plugins** | **2.4.21** (`kotlin-compose`, `kotlin-serialization`, estilo `official`) | `gradle/libs.versions.toml`, `gradle.properties` |
| **KSP (Symbol Processing)** | **2.3.14** | `gradle/libs.versions.toml` |
| **Android Compile SDK** | **API 36 (minor 1)** (`platforms;android-36.1` / `android-36`) | `app/build.gradle.kts` |
| **Android Target SDK** | **API 36** | `app/build.gradle.kts` |
| **Android Min SDK** | **API 24** (Android 7.0 Nougat) | `app/build.gradle.kts` |
| **Secrets Gradle Plugin** | **2.0.1** (lee `.env` o respaldo `.env.example`) | `app/build.gradle.kts` |
| **Google Services Plugin** | **4.5.0** (modo opcional `missingGoogleServicesStrategy = WARN` y `googleServices.missing.passthrough=true`) | `app/build.gradle.kts`, `gradle.properties` |

### Variables de Entorno Necesarias

- **`ANDROID_SDK_ROOT`** (obligatoria): Ruta al Android SDK con la plataforma `android-36` y *build-tools* correspondientes instalados.
  - **Importante**: No crees un archivo `local.properties` en entornos CI/contenedor si ya está definido `ANDROID_SDK_ROOT`.
- **`JAVA_HOME`**: Apuntando a una instalación válida de JDK 11+ (ej. OpenJDK 17 o JDK 11).
- **Firma de Debug**: Automática mediante `debug.keystore` en la raíz del proyecto (`storePassword`/`keyPassword = android`, `keyAlias = androiddebugkey`).
- **Firma de Release** (solo para `assembleRelease` / `bundleRelease`):
  - `KEYSTORE_PATH`: Ruta al archivo `.jks` (por defecto `${rootDir}/my-upload-key.jks`).
  - `STORE_PASSWORD`: Contraseña del almacén de claves.
  - `KEY_PASSWORD`: Contraseña de la clave (`keyAlias = "upload"`).

### Parámetros de Rendimiento Gradle (`gradle.properties`)

- Heap JVM del daemon: `-Xmx4g -Dfile.encoding=UTF-8`
- Compilación en paralelo (`org.gradle.parallel=true`), caché de configuración y build activadas, máximo `4` workers (`org.gradle.workers.max=4`).
- Compilador Kotlin en proceso (`kotlin.compiler.execution.strategy=in-process`) para evitar fallos de conexión con el daemon de Kotlin en contenedores.
- `android.nonTransitiveRClass=true` para reducir el tamaño de la clase `R`.

---

## 2. Dependencias Activas del Proyecto

| Categoría | Artefactos | Versión |
|---|---|---|
| **Interfaz Jetpack Compose** | `androidx.compose:compose-bom`, `material3`, `ui`, `ui-graphics`, `ui-tooling-preview`, `material-icons-core`, `material-icons-extended`, `activity-compose` | BOM `2024.09.00` / Activity `1.10.1` |
| **Ciclo de Vida y Navegación** | `lifecycle-runtime-ktx`, `lifecycle-runtime-compose`, `lifecycle-viewmodel-compose`, `navigation-compose` | Lifecycle `2.8.7` / Navigation `2.8.9` |
| **Persistencia Local** | `room-runtime`, `room-ktx`, `room-compiler` (KSP), `datastore-preferences` | Room `2.7.0` / DataStore `1.1.7` |
| **Red, Scraping y Serialización** | `okhttp`, `kotlinx-serialization-json`, `kotlinx-coroutines-core`, `kotlinx-coroutines-android` | OkHttp `4.10.0` / Serialization `1.8.0` / Coroutines `1.10.2` |
| **Imágenes y Reproducción** | `coil-compose`, `media3-exoplayer`, `media3-exoplayer-hls`, `media3-datasource-okhttp`, `media3-ui-compose` | Coil `2.7.0` / Media3 `1.11.1` |
| **Pruebas Unitarias y JVM** | `junit`, `robolectric` (SDK 36), `kotlinx-coroutines-test`, `androidx.test:core`, `androidx.test.ext:junit`, `ui-test-junit4` | JUnit `4.13.2` / Robolectric `4.16.1` |

*(Nota: Las librerías no utilizadas permanecen comentadas en `app/build.gradle.kts` para minimizar el tamaño del APK).*

---

## 3. Comandos de Compilación y Verificación

Ejecutar desde la raíz del proyecto usando el wrapper incluido (`./gradlew`):

```bash
# 1. Ejecutar todas las pruebas unitarias y Robolectric (sin requerir emulador)
./gradlew :app:testDebugUnitTest

# 2. Compilar APK de depuración
./gradlew :app:assembleDebug

# 3. Ejecutar análisis estático Android Lint (opcional)
./gradlew :app:lintDebug

# 4. Generar paquete Android App Bundle de producción (requiere keystore y variables de firma)
./gradlew :app:bundleRelease
```

---

## 4. Arquitectura y Política de Seguridad

```text
app/src/main/java/com/example/
├── core/
│   ├── concurrency/     # AppDispatchers (IO y Compute acotados)
│   ├── monitoring/      # RuntimeMetricsMonitor (CPU, Heap JVM/Nativo, hilos)
│   └── network/         # AnimeAv1HttpClient + UrlSecurity (HTTPS público estricto)
├── domain/model/        # Modelos inmutables de catálogo, filtros, fuentes y telemetría
├── data/
│   ├── local/           # Room Database (v4 con migraciones 1->4), DAOs y DataStore
│   ├── scraper/         # AnimeAv1RemoteDataSource y NuxtHtmlParser
│   ├── player/          # ServerPrewarmEngine (sondeo paralelo y salud de servidores)
│   └── repository/      # AnimeRepository (fuente única de verdad)
└── ui/
    ├── navigation/      # Rutas tipadas (@Serializable) y dock flotante de 5 pestañas
    ├── screens/         # Home, Buscador, Mi Lista, Actividad, Ajustes, Detalle, Player
    └── theme/           # Paletas dinámicas Ártico, tipografía local (.ttf) y componentes
```

### Política de Seguridad de Red y WebView

- **Solo HTTPS público**: Preferencias, cliente HTTP (`AnimeAv1HttpClient`), cadena de redirecciones, parser HTML, reproductor embebido e intents externos exigen esquema `https://` y rechazan hosts locales, loopback (`localhost`, `127.0.0.0/8`, `::1`), enlace-local (`169.254.0.0/16`) y rangos privados RFC 1918/ULA.
- **Reproductor WebView endurecido**: Bloquea contenido mixto (`MIXED_CONTENT_NEVER_ALLOW`), deshabilita `allowFileAccess` y `allowContentAccess`, bloquea navegación hacia esquemas peligrosos (`javascript:`, `file:`, `content:`, `intent:`, `http:`, `data:`, `blob:`) y sanea atributos antes de cargar embeds.
- **Slugs validados**: Todo identificador de serie/película interpolado en rutas `/media/{slug}` pasa validación estricta `[a-zA-Z0-9_-]` para impedir manipulación de rutas o parámetros.
