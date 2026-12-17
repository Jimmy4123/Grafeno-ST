# Guía Técnica Completa: Scraping de `animeav1.com` y Reproducción en `WebView`

Documentación técnica secuencial, autocontenida y portable (aplicable a proyectos **Kotlin/Android**, **Web/Node.js** o cualquier cliente HTTP) para implementar de principio a fin la navegación del sitio, extracción del catálogo con todos sus filtros, obtención de detalles, películas, OVAs, episodios y fuentes de video, y la reproducción segura en `WebView` o reproductor nativo.

> **Alcance y principio de compatibilidad:** Todo el flujo descrito respeta controles de acceso estándar (HTTPS público, cabeceras de navegación legítimas, gestión de sesiones y detección limpia de bloqueos `403`/`429` o retos anti-bot sin intentar evadir DRM ni protecciones de seguridad).

---

## Índice

1. [Arquitectura General y Flujo Secuencial (End-to-End)](#1-arquitectura-general-y-flujo-sequencial-end-to-end)
2. [Paso 1 — Capa de Red, Seguridad y Manejo de Bloqueos](#2-paso-1--capa-de-red-seguridad-y-manejo-de-bloqueos)
3. [Paso 2 — Navegación Web, Rutas y Sistema Completo de Filtros](#3-paso-2--navegación-web-rutas-y-sistema-completo-de-filtros)
4. [Paso 3 — Extracción del Catálogo: Pipeline de Parsers en 3 Niveles](#4-paso-3--extracción-del-catálogo-pipeline-de-parsers-en-3-niveles)
5. [Paso 4 — Extracción de Ficha Técnica, Películas, OVAs y Episodios](#5-paso-4--extracción-de-ficha-técnica-películas-ovas-y-episodios)
6. [Paso 5 — Extracción de Fuentes de Video, Audios (`SUB`/`DUB`) y Sondeo de Servidores](#6-paso-5--extracción-de-fuentes-de-video-audios-subdub-y-sondeo-de-servidores)
7. [Paso 6 — Reproductor `WebView` Endurecido y Reproducción Nativa (`.m3u8`/`.mp4`)](#7-paso-6--reproductor-webview-endurecido-y-reproducción-nativa-m3u8mp4)
8. [Contratos de Datos Portables y Checklist de Implementación](#8-contratos-de-datos-portables-y-checklist-de-implementación)
9. [Diagnóstico Rápido y Solución de Problemas](#9-diagnóstico-rápido-y-solución-de-problemas)

---

## 1. Arquitectura General y Flujo Secuencial (End-to-End)

`animeav1.com` es una aplicación web construida con **Nuxt (SSR — Server-Side Rendering)**. Cuando solicitas una URL por HTTP `GET`, el servidor devuelve un documento HTML completo que ya contiene:

1. **Bloques de hidratación JavaScript / JSON SSR** incrustados en `<script>` (con propiedades como `results`, `pagination`, `episodes`, `embeds`, `downloads`).
2. **Payload indexado `<script id="__NUXT_DATA__">`** (formato nativo de Nuxt 3 donde los objetos referencian valores por su índice dentro de un array JSON plano).
3. **HTML semántico renderizado** dentro de `<main>` y tarjetas `<article>` (útil como tercer nivel de respaldo).

```text
┌────────────────────────────────────────────────────────────────────────────┐
│ PASO 1: CONSTRUIR URL Y PETICIÓN HTTP SEGURA                               │
│  • Normalizar dominio público HTTPS (https://animeav1.com)                 │
│  • Validar slug (^[a-zA-Z0-9][a-zA-Z0-9_-]{0,119}$)                        │
│  • Enviar User-Agent, Accept, Accept-Language, Referer y cookies           │
└─────────────────────────────────────┬──────────────────────────────────────┘
                                      │
                                      ▼
┌────────────────────────────────────────────────────────────────────────────┐
│ PASO 2: CLASIFICAR RESPUESTA HTTP                                          │
│  • 200 OK       ──► Pasar cuerpo HTML al Pipeline de Parsers               │
│  • 404 / 410    ──► Activar cascada de fallback (películas/OVAs/ep. 0)     │
│  • 403 / 429    ──► Bloqueo anti-bot / Cloudflare (detener y reportar)     │
│  • 408 / 5xx    ──► Reintento acotado (backoff breve, máx. 1 reintento)    │
└─────────────────────────────────────┬──────────────────────────────────────┘
                                      │ HTML SSR
                                      ▼
┌────────────────────────────────────────────────────────────────────────────┐
│ PASO 3: PIPELINE DE PARSERS EN 3 NIVELES (NuxtHtmlParser)                  │
│  1. Literales JS balanceados (tokens results:, episodes:, embeds:)         │
│  2. Fallback JSON indexado (<script id="__NUXT_DATA__">)                   │
│  3. Fallback HTML acotado (<main> -> <article> / <a href="/media/...">)    │
└─────────────────────────────────────┬──────────────────────────────────────┘
                                      │ Lista de AnimeSummary / AnimeDetail /
                                      │ EpisodeSources (SUB, DUB, Descargas)
                                      ▼
┌────────────────────────────────────────────────────────────────────────────┐
│ PASO 4: SONDEO PARALELO Y RANKING DE SERVIDORES                            │
│  • Detectar si la URL es stream directo (.m3u8 / .mp4) o iframe embed      │
│  • Sondear en paralelo con Range: bytes=0-511 y timeout corto (3.5-4s)      │
│  • Ordenar por salud, latencia, preferencia y relegar último recurso       │
└─────────────────────────────────────┬──────────────────────────────────────┘
                                      │
                   ┌──────────────────┴──────────────────┐
                   ▼                                     ▼
┌─────────────────────────────────────┐ ┌────────────────────────────────────┐
│ REPRODUCTOR NATIVO (DirectStream)   │ │ WEBVIEW ENDURECIDO (WebEmbed)      │
│  • Android: Media3 ExoPlayer +      │ │  • Wrapper HTML via                │
│    OkHttpDataSource (headers)       │ │    loadDataWithBaseURL(refererBase)│
│  • Web: <video> + HLS.js            │ │  • Bloqueo popups y esquemas no    │
│                                     │ │    HTTPS + Fullscreen CustomView   │
│                                     │ │  • Failover automático si 404/410  │
└─────────────────────────────────────┘ └────────────────────────────────────┘
```

---

## 2. Paso 1 — Capa de Red, Seguridad y Manejo de Bloqueos

Antes de extraer una sola línea de HTML, toda petición debe pasar por una capa de red predecible que evite bloqueos innecesarios y proteja al cliente frente a redirecciones maliciosas (SSRF) o esquemas peligrosos.

### 2.1. Validación estricta de URLs y prevención de SSRF

Cualquier URL recibida desde configuración, HTML scrapeado o embeds de terceros debe validarse con estas reglas antes de abrir un socket o cargarse en un `WebView`:

1. **Solo `https://` público:** Rechaza `http://`, `file://`, `javascript:`, `content://`, `intent://`, `data:` y `blob:` (salvo `blob:`/`data:` internos dentro del propio reproductor MSE del `WebView`, nunca como URL principal de navegación).
2. **Sin credenciales embebidas:** Rechazar URLs con `usuario:contraseña@host`.
3. **Bloqueo de hosts privados/locales:**
   - Nombres prohibidos: `localhost`, `*.localhost`, `*.local`, `*.internal`, `*.localdomain`, `*.lan`, `*.home`, `*.arpa`, nombres sin punto (ej. `intranet`).
   - Rangos IPv4 prohibidos: `0.0.0.0/8`, `10.0.0.0/8`, `100.64.0.0/10` (CGNAT), `127.0.0.0/8` (loopback), `169.254.0.0/16` (link-local y metadatos cloud), `172.16.0.0/12`, `192.168.0.0/16`, `224.0.0.0/4` (multicast/reservado).
   - Rangos IPv6 prohibidos: loopback (`::1`), link-local, site-local, multicast y ULA (`fc00::/7`).
   - **Validación también en DNS:** El resolver DNS debe filtrar las IPs devueltas por el sistema para impedir ataques de *DNS rebinding* hacia redes internas.
4. **Sanitización de `slug`:** Todo identificador extraído o pasado a `/media/{slug}` debe cumplir estrictamente:
   ```regex
   ^[a-zA-Z0-9][a-zA-Z0-9_-]{0,119}$
   ```
   Si llega una URL completa (ej. `https://animeav1.com/media/one-piece?foo=1`), primero se valida el dominio y se extrae únicamente el segmento posterior a `/media/`, descartando rutas relativas (`..`), barras invertidas (`\`), query strings o fragmentos (`#`).

### 2.2. Cabeceras HTTP y gestión de cookies

Los servidores con CDN/WAF rechazan peticiones con cabeceras vacías de librería (`okhttp/4.x`, `python-requests`, `node-fetch` sin `User-Agent`). Envía siempre cabeceras equivalentes a una navegación real:

| Cabecera | Valor recomendado | Propósito |
|---|---|---|
| `User-Agent` | `Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36` | Identidad coherente entre cliente HTTP, ExoPlayer y `WebView` |
| `Accept` | `text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8` | Solicitar el documento SSR completo |
| `Accept-Language` | `es-ES,es;q=0.9,en-US;q=0.8,en;q=0.7` | Mantener consistencia regional en español |
| `Upgrade-Insecure-Requests` | `1` | Indicar navegación estándar HTTPS |
| `Sec-Fetch-Dest` | `document` | Metadato de navegación moderno |
| `Sec-Fetch-Mode` | `navigate` | Metadato de navegación moderno |
| `Sec-Fetch-Site` | `same-origin` (si hay `Referer`) o `none` | Coherencia con el origen |
| `Referer` | `https://animeav1.com/catalogo` o `https://animeav1.com/media/{slug}` | Indispensable en peticiones internas y embeds |
| `Cache-Control` | `no-cache` (solo al forzar recarga manual) | Saltar caché HTTP local cuando el usuario refresca |

**Recomendaciones de transporte y concurrencia:**
- **CookieJar en memoria:** Guarda cookies por dominio y respeta su fecha de expiración (`expiresAt`).
- **Timeouts acotados:** Conexión `10 s`, lectura `15 s`, escritura `10 s`. Para sondeo de servidores de video, timeout estricto de `3.0–3.5 s`.
- **Concurrencia controlada:** Máximo `24` peticiones totales y `6` simultáneas por mismo host para evitar saturar el socket pool o disparar límites de tasa (*rate limiting*).
- **Redirecciones:** Permitir redirecciones HTTPS→HTTPS (`followRedirects = true`, `followSslRedirects = false`) verificando la URL destino en un interceptor antes de proceder.

### 2.3. Clasificación de códigos HTTP y retos anti-bot

```text
Respuesta HTTP
  ├── 404 / 410 ──► ScraperException.NotFound
  │                   (en episodios dispara fallback a /media/{slug} o /0)
  ├── 403 / 429 ──► ScraperException.Blocked (posible WAF / rate limit)
  ├── 503 + "cf-browser-verification"
  │   o "Just a moment..." + ("cloudflare" | "_cf_chl_opt")
  │             ──► ScraperException.Blocked (reto JS Cloudflare)
  ├── 408 / >=500 ─► Esperar 350 ms -> 1 reintento -> si falla, Error de red
  └── 200..299  ──► Éxito: devolver cuerpo HTML para parsing
```

> **Importante:** Ante un `403`, `429` o reto Cloudflare (`Just a moment...`), no intentes forzar peticiones en bucle ni ejecutar técnicas evasivas. Detén la secuencia, informa al usuario claramente del bloqueo temporal o permite cambiar el dominio espejo configurado.

---

## 3. Paso 2 — Navegación Web, Rutas y Sistema Completo de Filtros

Toda la navegación pública del sitio se resuelve mediante 3 rutas base deterministas:

| Funcionalidad | Ruta exacta | Referer recomendado |
|---|---|---|
| Catálogo, búsqueda y filtros | `GET {baseUrl}/catalogo?...` | `{baseUrl}/catalogo` |
| Ficha de anime y episodios | `GET {baseUrl}/media/{slug}` | `{baseUrl}/catalogo` |
| Reproductor de episodio | `GET {baseUrl}/media/{slug}/{numero}` | `{baseUrl}/media/{slug}` |
| Carátula (respaldo por ID) | `GET https://cdn.animeav1.com/covers/{id}.jpg` | `{baseUrl}/` |

### 3.1. Construcción de la URL del catálogo (`/catalogo`)

La ruta `{baseUrl}/catalogo` acepta los siguientes parámetros *query* opcionales. Si un filtro está en valor "Todos / Predeterminado", **no se añade** el parámetro a la URL:

| Parámetro Query | Tipo | Descripción | Ejemplo |
|---|---|---|---|
| `search` | `String` | Búsqueda por texto (título o palabra clave, `.trim()`) | `?search=frieren` |
| `category` | `String` | Tipo de formato (Series, Películas, OVAs, ONAs, Especiales) | `?category=movie` |
| `genre` | `String` | Slug exacto de género | `?genre=ciencia-ficcion` |
| `status` | `String` | Estado de emisión | `?status=emision` |
| `minYear` y `maxYear` | `Int` | Año exacto de estreno (se envían ambos con el mismo valor) | `?minYear=2024&maxYear=2024` |
| `order` | `String` | Criterio de ordenación | `?order=popular` |
| `page` | `Int` | Número de página (solo se añade si `page > 1`) | `?page=2` |

**Ejemplo de URL combinada:**
```text
https://animeav1.com/catalogo?category=movie&genre=fantasia&status=finalizado&minYear=2023&maxYear=2023&order=score&page=1
```
*(Como `page == 1`, el parámetro `page` se omite en la URL final).*

### 3.2. Catálogo completo de valores de filtros

#### A) Categorías / Formatos (`category`)

| Etiqueta UI | `categoryId` interno | Parámetro `category` |
|---|---|---|
| Todo | `0` | *(omitir parámetro)* |
| TV Anime / Series | `1` | `tv-anime` |
| Películas | `2` | `movie` |
| OVAs | `3` | `ova` |
| Especiales | `4` | `special` |
| ONAs | `5` | `ona` |

#### B) Estados de emisión (`status`)

| Etiqueta UI | Parámetro `status` |
|---|---|
| Todos | *(omitir parámetro)* |
| En emisión | `emision` |
| Finalizado | `finalizado` |
| Próximamente | `proximamente` |

#### C) Criterios de ordenación (`order`)

| Etiqueta UI | Parámetro `order` |
|---|---|
| Predeterminado | *(omitir parámetro)* |
| Populares | `popular` |
| Puntuación | `score` |
| Últimos estrenos | `latest_releases` |
| Últimos agregados | `latest_added` |
| Título (A–Z) | `title` |

#### D) Lista completa de géneros (`genre`) — 27 géneros

| Género | Parámetro `genre` | Género | Parámetro `genre` |
|---|---|---|---|
| Acción | `accion` | Mecha | `mecha` |
| Aventura | `aventura` | Militar | `militar` |
| Ciencia Ficción | `ciencia-ficcion` | Misterio | `misterio` |
| Comedia | `comedia` | Música | `musica` |
| Deportes | `deportes` | Psicológico | `psicologico` |
| Drama | `drama` | Romance | `romance` |
| Ecchi | `ecchi` | Seinen | `seinen` |
| Escolar | `escolares` | Shoujo | `shoujo` |
| Fantasía | `fantasia` | Shounen | `shounen` |
| Harem | `harem` | Slice of Life | `recuentos-de-la-vida` |
| Histórico | `historico` | Sobrenatural | `sobrenatural` |
| Isekai | `isekai` | Suspenso | `suspenso` |
| Josei | `josei` | Terror | `terror` |
| Magia | `magia` | — | — |

#### E) Años (`minYear` / `maxYear`)

Rango recomendado en UI: desde el año actual (ej. `2026`) descendiendo hasta `1985`. Al seleccionar un año `Y`, se envían `minYear=Y` y `maxYear=Y`.

### 3.3. Regla de integridad post-parseo

En ocasiones un servidor SSR puede devolver resultados cacheados o de fallback donde algún filtro no se aplicó estrictamente en la capa de presentación. Tras parsear y deduplicar por `slug`:
- Si existe filtro de `category` y hay coincidencias con `item.categoryId == filter.category.categoryId`, conserva ese subconjunto.
- Aplica la misma verificación defensiva para `year` y `status` (`emisi`, `finaliz`, `próxim`/`proxim`) solo cuando el filtrado produce una lista no vacía (para no vaciar resultados válidos si el HTML omitió ese metadato en la tarjeta).
- Si el orden pedido es `title` o `score`, reordena determinísticamente en cliente; si es `popular`, `latest_added` o `latest_releases` desde payload estructurado, respeta el orden enviado por el servidor.

---

## 4. Paso 3 — Extracción del Catálogo: Pipeline de Parsers en 3 Niveles

No dependas únicamente de selectores CSS (`div.card`, `h2.title`): los compiladores frontend cambian clases CSS en cada despliegue. En su lugar, implementa un pipeline escalonado de **3 capas de resiliencia**.

```text
HTML de /catalogo
   │
   ▼
[Capa 1] Buscar array JS balanceado tras tokens:
         "results:", "searchResults:", "catalog:" (o "latest:", "media:", "animes:" si no hay filtros)
   │ ¿Encontrado y contiene "slug" y "title"?
   ├── SÍ ─► Dividir objetos de primer nivel {...} -> parseAnimeSummaryObject()
   └── NO ─► [Capa 2] Buscar <script id="__NUXT_DATA__">
                │ ¿Array JSON válido con claves results/searchResults/catalog?
                ├── SÍ ─► Resolver índices enteros en el array plano
                └── NO ─► [Capa 3] Aislar <main> (quitar header/nav/aside/footer/script/style)
                             └─► Extraer tarjetas <article> o enlaces <a href="/media/{slug}">
```

### 4.1. Capa 1: Extractor de bloques balanceados y aislamiento de objetos

Los datos SSR de Nuxt dentro de `<script>` suelen venir como **literales JavaScript** (claves sin comillas como `results:[{id:123,slug:"frieren",...}]`), no como JSON estricto.

#### Regla crítica #1: Delimitadores balanceados (no usar regex `.*?]`)
Para extraer un array `[...]` o un objeto `{...}` después de un token (como `results:` o `"results":`):
1. Localiza el token en el HTML y avanza saltando espacios en blanco hasta encontrar `[` (o `{`).
2. Recorre carácter a carácter llevando:
   - `depth` (incrementa con `[` / `{`, decrementa con `]` / `}`).
   - `inQuote` (`"` o `'`) para ignorar corchetes/llaves dentro de textos.
   - `escaped` (`\`) para no cerrar comillas escapadas como `\"`.
3. Cuando `depth == 0`, devuelve el substring exacto.

#### Regla crítica #2: `stripNestedContainers()` (evitar colisiones con objetos anidados)
Dentro de un objeto anime existe un sub-objeto `category:{id:2,name:"Película",slug:"movie"}`. Si buscas `slug:` con un simple `indexOf` sobre el texto completo del objeto, podrías leer `"movie"` en vez del `slug` real del anime.
- **Solución:** Antes de leer propiedades escalares (`id`, `slug`, `title`, `score`, `status`, `year`), sustituye todo contenido interior de `{...}` y `[...]` de profundidad `>= 2` manteniendo solo el primer nivel (`depth <= 1`).
- Filtra además cualquier slug reservado de categoría (`tv-anime`, `movie`, `ova`, `ona`, `special`, `pelicula`, `serie`).

#### Implementación de referencia (Kotlin portable)

```kotlin
fun extractBalancedBlockAfterToken(
    source: String,
    token: String,
    openChar: Char,
    closeChar: Char,
): String? {
    var searchFrom = 0
    while (searchFrom < source.length) {
        val tokenIdx = source.indexOf(token, startIndex = searchFrom)
        if (tokenIdx < 0) return null
        var i = tokenIdx + token.length
        while (i < source.length && source[i].isWhitespace()) i++
        if (i < source.length && source[i] == openChar) {
            val endIdx = findMatchingDelimiter(source, i, openChar, closeChar)
            if (endIdx > i) return source.substring(i, endIdx + 1)
        }
        searchFrom = tokenIdx + token.length
    }
    return null
}

fun findMatchingDelimiter(text: String, startIdx: Int, openChar: Char, closeChar: Char): Int {
    var depth = 0
    var inQuote: Char? = null
    var escaped = false
    for (i in startIdx until text.length) {
        val c = text[i]
        if (escaped) { escaped = false; continue }
        if (inQuote != null) {
            if (c == '\\') escaped = true else if (c == inQuote) inQuote = null
            continue
        }
        when (c) {
            '"', '\'' -> inQuote = c
            openChar -> depth++
            closeChar -> {
                depth--
                if (depth == 0) return i
            }
        }
    }
    return -1
}
```

#### Equivalente portable en JavaScript / TypeScript (Node.js o Web)

```ts
export function extractBalancedBlockAfterToken(
  source: string,
  token: string,
  openChar: "[" | "{",
  closeChar: "]" | "}"
): string | null {
  let searchFrom = 0;
  while (searchFrom < source.length) {
    const tokenIdx = source.indexOf(token, searchFrom);
    if (tokenIdx < 0) return null;
    let i = tokenIdx + token.length;
    while (i < source.length && /\s/.test(source[i])) i++;
    if (source[i] === openChar) {
      let depth = 0;
      let inQuote: string | null = null;
      let escaped = false;
      for (let j = i; j < source.length; j++) {
        const c = source[j];
        if (escaped) { escaped = false; continue; }
        if (inQuote) {
          if (c === "\\") escaped = true;
          else if (c === inQuote) inQuote = null;
          continue;
        }
        if (c === '"' || c === "'") inQuote = c;
        else if (c === openChar) depth++;
        else if (c === closeChar) {
          depth--;
          if (depth === 0) return source.slice(i, j + 1);
        }
      }
    }
    searchFrom = tokenIdx + token.length;
  }
  return null;
}
```

#### Campos extraídos por cada tarjeta del catálogo (`AnimeSummary`)
- `slug`: propiedad `"slug"` sanitizada (obligatoria).
- `title`: propiedad `"title"` con secuencias JS desescapadas (`\u002F`, `\"`, `\n`) (obligatoria).
- `id`: propiedad `"id"` (string o entero; si no existe, `"0"`).
- `synopsis`: propiedad `"synopsis"` (opcional).
- `categoryId` y `categoryName`: leídos desde `categoryId` o el sub-objeto `category: { id, name }`.
- `malId`: entero `malId` (MyAnimeList ID si está presente).
- `score`, `status`, `year`: leídos del nivel raíz; si `year` no aparece directo, se busca un año `1970–2039` en `airedFrom`, `startDate`, `releaseDate`, `aired` o `createdAt`.
- `genres`: array de strings `genres: ["Acción", ...]` o array de objetos `genres: [{ name: "Acción" }]`.
- `posterUrl`: busca en orden las claves `poster`, `cover`, `image`, `thumbnail`, `banner`; si no hay clave directa, busca `https://cdn.animeav1.com/covers/...`; como último recurso construye `https://cdn.animeav1.com/covers/{id}.jpg` (si `id` es numérico) o `{baseUrl}/covers/{id}.jpg`.

#### Paginación (`PaginationInfo`)
1. Busca el objeto balanceado tras `pagination:` o `"pagination":`.
2. Lee `currentPage` (defecto `1`), `recordsPerPage` (defecto `20`), `totalPages` (defecto `1`), `totalRecords` (defecto `items.size`).

### 4.2. Capa 2: Parser de `<script id="__NUXT_DATA__">`

Cuando Nuxt 3 serializa en JSON indexado (`<script id="__NUXT_DATA__" type="application/json">[...]</script>`):
1. Parsea el contenido como un array JSON `arr`.
2. Busca primero objetos contenedores dentro de `arr` que tengan las claves `results`, `searchResults`, `catalog` (y `latest` solo si no hay filtros activos).
3. El valor asociado a cada clave suele ser un entero `idx`. Resuelve `resolveNuxtIndex(arr, raw)`: si `raw` es un entero válido dentro de `0 until arr.length`, devuelve `arr[raw]`; si no, devuelve `raw` tal cual.
4. Para cada elemento de esa lista resuelta, vuelve a resolver `slug`, `title`, `id`, `synopsis`, `category` (`id`, `name`), `malId`, `score`, `status`, `year` y `poster` con `resolveNuxtIndex`.

### 4.3. Capa 3: Fallback HTML acotado (`<main>`)

Si ninguna de las dos capas estructuradas produjo resultados:
1. Aísla únicamente el contenido de `<main>...</main>` (si existe).
2. Elimina bloques `<script>`, `<style>`, `<header>`, `<nav>`, `<aside>` y `<footer>` para no mezclar recomendaciones de barra lateral ni enlaces de menú.
3. Extrae cada `<article>...</article>` (o en su defecto enlaces `<a href=".../media/([a-z0-9-]+)">...</a>`).
4. Dentro de cada tarjeta:
   - Título: primer `<h1>–<h4>` limpio de etiquetas, o atributo `alt="..."` de `<img>`, o el `slug` formateado.
   - Carátula: `<img data-src="..." | src="...">` validado a HTTPS público (respaldo `{baseUrl}/covers/{slug}.jpg`).
   - Metadatos en texto plano: categoría (`AnimeCategory.fromRawLabelOrSlug`), puntuación (`\b([0-9]\.\d{1,2})\b` en `1.0..10.0`), año (`\b(19[89]\d|20[0-3]\d)\b`) y estado (`En emisión`, `Finalizado`, `Próximamente`).
   - Paginación HTML: busca el máximo `N` en coincidencias `[?&]page=(\d+)` (`1..500`).

---

## 5. Paso 4 — Extracción de Ficha Técnica, Películas, OVAs y Episodios

Al seleccionar un título, se solicita `GET {baseUrl}/media/{cleanSlug}` con `Referer: {baseUrl}/catalogo`.

### 5.1. Aislamiento del objeto detalle (`mediaScope`)

La página `/media/{slug}` contiene listas relacionadas en el pie o barras laterales. Para extraer exactamente la ficha de la obra:
1. Busca el token `episodesCount:` (muy específico de la ficha principal) o en su defecto `slug:"{cleanSlug}"`.
2. Retrocede con `findEnclosingObjectStart` hasta la `{` que abre ese objeto y extrae el bloque `{...}` balanceado completo (`mediaScope`).
3. Aplica `stripNestedContainers(mediaScope)` para obtener `topLevelScope` y extraer sin colisiones: `id` (o `mediaId`), `slug` (protegiendo siempre `cleanFallbackSlug` si apareciera un slug de categoría), `title` (respaldo: `<h1>` o `<title>` sin sufijo `—` / `|`), `synopsis` (respaldo: `<meta name="description">`), `episodesCount`, `score`, `votes`, `malId`, `status`.
4. Extrae `category` (`id`, `name`) y `genres` directamente desde `mediaScope`.
5. Resuelve `posterUrl`: claves `poster/cover/image/thumbnail/banner` → `<meta property="og:image">` → `https://cdn.animeav1.com/covers/{id}.jpg`.

### 5.2. Extracción del listado de episodios

1. Busca el array balanceado tras `episodes:` o `"episodes":`.
2. Cada objeto contiene `id` y `number` (o `num`), en cualquier orden de propiedades:
   ```regex
   \{[^}]*?(?:id|"id")\s*:\s*(\d+)[^}]*?(?:number|num|"number"|"num")\s*:\s*(\d+)[^}]*?\}
   ```
   *(y la expresión inversa por si `number` precede a `id`)*.
3. Filtra `number >= 0`, deduplica por `number` y ordena ascendentemente.
4. **Fallback HTML:** Si no hay bloque JS `episodes:`, busca enlaces `href="/media/[^/"']+/(\d+)"` con `number > 0`.

### 5.3. Particularidad de Películas, OVAs y Especiales (Cascada de 3 rutas)

En `animeav1.com`, las series episódicas usan `/media/{slug}/{numero}`, pero **las películas, OVAs de 1 parte o especiales** suelen alojar sus servidores directamente en la página raíz `/media/{slug}` o en `/media/{slug}/0`. Por ello, la extracción de fuentes debe ejecutar esta cascada automática:

```text
1. GET /media/{slug}/{episodio}  (Referer: /media/{slug})
   ├── 200 OK y tiene embeds ──► Devolver EpisodeSources
   ├── 200 OK pero SIN embeds ─► Intentar GET /media/{slug}
   └── 404 NotFound ───────────► 2. Intentar GET /media/{slug} (Películas / OVAs)
                                    ├── Tiene embeds ──► Devolver EpisodeSources
                                    └── Sin embeds y episodio == 1
                                        └─► 3. Intentar GET /media/{slug}/0 (Especiales)
```

---

## 6. Paso 5 — Extracción de Fuentes de Video, Audios (`SUB`/`DUB`) y Sondeo de Servidores

### 6.1. Extracción de `embeds` y `downloads`

En el HTML del episodio (o raíz de película), busca dos objetos balanceados principales:
1. `embeds:` (o `"embeds":`): dentro de él busca arrays `SUB:` / `"SUB":` y `DUB:` / `"DUB":`.
2. `downloads:` (o `"downloads":`): dentro de él busca arrays `SUB:` / `"SUB":` y `DUB:` / `"DUB":`.

Cada elemento dentro de esos arrays es un objeto con `{ server: "...", url: "https://..." }`:
- `server`: nombre del host/servidor (ej. `"HLS"`, `"PDrain"`, `"MP4Upload"`, `"Mega"`, `"UPNShare"`).
- `url`: URL del embed o archivo, validada obligatoriamente como **HTTPS público**.

**Fallback si `embeds` está vacío:** Busca cualquier `<iframe src="https://...">` o `<iframe data-src="https://...">` en el HTML y asigna el nombre del servidor según el dominio (`zilla-networks` → `HLS`, `pixeldrain` → `PDrain`, `uns.bio`/`upn` → `UPNShare`, `mp4upload` → `MP4Upload`, `mega.nz` → `Mega`, resto → `Embed`).

### 6.2. Prioridad de servidores y detección de streams directos

Orden recomendado de preferencia (`ServerPriority`):
1. `HLS` (rank `0`, score base `0.92`)
2. `PDrain` / `PixelDrain` (rank `1`, score base `0.85`)
3. `MP4Upload` (rank `2`, score base `0.78`)
4. `StreamWish`, `FileMoon`, `YourUpload`, `VOE` (rank `3`, score base `0.70`)
5. `Mega` (rank `4`, score base `0.65`)
6. `TeraBox` (rank `5`, score base `0.58`)
7. Otros desconocidos (rank `50`, score base `0.55`)
8. **Último recurso (`LAST_RESORT_RANK = 999`):** `UPNShare` / `upn` / dominios `uns.bio` (score `0.10`), relegados siempre al final para que no se auto-seleccionen mientras queden servidores primarios activos.

**Resolución de URL por cada fuente (`resolveAndProbeSource`):**
- **Caso A — Stream directo (`.m3u8` o `.mp4`):**
  Se sondea la URL con `GET` + cabecera `Range: bytes=0-511`, `User-Agent` y `Referer: {baseUrl}/` (timeout `3.5 s`).
  - Si responde `200..399` o `416`: se marca como `READY` y se reproduce en **reproductor nativo** (`DirectStream`).
  - Si falla (`404`/`410`): se marca `UNHEALTHY`.
- **Caso B — Reproductor Embed (`iframe`):**
  **No modifiques ni reescribas la URL del embed.** Sondea la URL con `Range: bytes=0-511` únicamente para medir latencia y detectar enlaces muertos (`404` / `410`).
  - Si responde `404` o `410`: se marca `UNHEALTHY` (aún seleccionable manualmente por el usuario si lo desea, pero excluido de la auto-selección).
  - Para cualquier otro estado (incluido `200`, `403` al probe sin JS, o timeout `408`): se prepara como `EMBED_READY` (`WebEmbed`) manteniendo la `embedUrl` exacta y las cabeceras (`User-Agent` y `Referer`), porque muchos embeds solo cargan correctamente dentro de un navegador real (`WebView`).

*(Opcional para extracción directa en HTML de players propios):* Si inspeccionas HTML de un reproductor propio (no `#EXTM3U`), puedes buscar `.m3u8`/`.mp4` en propiedades JS `file:"..."`, `sources:[{file:"..."}]`, `<source src="...">` o cadenas Base64 en `atob("...")`, además de convertir URLs `pixeldrain.com/u/{id}` a `https://pixeldrain.com/api/file/{id}`.

### 6.3. Sondeo paralelo, precalentamiento y failover

- Lanza los sondeos de todos los servidores de la pista activa (`SUB` o `DUB`) en paralelo con `withTimeoutOrNull(4000 ms)` por servidor.
- Emite actualizaciones progresivas a la UI para iniciar la reproducción en cuanto el primer servidor primario válido esté listo, sin esperar a los servidores lentos.
- **Precalentamiento silencioso:** Cuando el usuario supera el `35 %` (o `20 s`) de reproducción nativa, o `15 s` activos en `WebView`, pre-extrae en segundo plano el episodio `N + 1` y precalienta el DNS de sus hosts.
- **Cooldown de servidores caídos:** Si un servidor devuelve `404`/`410` o error de reproducción, guárdalo con `cooldownUntil = ahora + 2 minutos` para priorizar espejos sanos en siguientes episodios.

---

## 7. Paso 6 — Reproductor `WebView` Endurecido y Reproducción Nativa (`.m3u8`/`.mp4`)

Esta es la parte más delicada en apps de streaming: cargar directamente `webView.loadUrl(embedUrl)` falla con frecuencia por falta de `Referer`, sufre de popups publicitarios agresivos, permite redirecciones fuera de la app (`intent://`) o rompe el botón de pantalla completa.

### 7.1. Por qué usar un Wrapper HTML con `loadDataWithBaseURL`

En lugar de navegar directo a la URL del host de video, se construye un documento HTML minimalista en memoria con un `<iframe>` ocupando el `100 %` del viewport y se carga mediante:

```kotlin
webView.loadDataWithBaseURL(
    refererBase,      // ej. "https://animeav1.com/" -> establece el Origin / Referer esperado
    iframeDocument,   // HTML con <iframe src="..." referrerpolicy="origin">
    "text/html",
    "UTF-8",
    refererBase
)
```

**Ventajas clave:**
1. El `<iframe>` hereda exactamente `refererBase` como `Referer` (controlado por `referrerpolicy="origin"`), evitando errores `403 Hotlink/Referer` en los servidores de video.
2. El reproductor queda fijado con `position: fixed; inset: 0; width: 100%; height: 100%; border: 0; background: #000` sin márgenes ni scroll accidental.
3. Antes de interpolar `embedUrl` en el HTML, se valida como HTTPS público y se escapan `&`, `"`, `'`, `<` y `>` para evitar inyección HTML.

### 7.2. Flujo interno del `WebView`

```text
embedUrl (HTTPS público)
   │
   ▼
Escapar caracteres HTML + generar wrapper <html><iframe src="..." referrerpolicy="origin"></html>
   │
   ▼
webView.loadDataWithBaseURL(refererBase, html, "text/html", "UTF-8", refererBase)
   │
   ├──► shouldInterceptRequest(req)
   │      ├── scheme == "blob" | "data" ──► Permitir (segmentos MSE / HLS en memoria)
   │      ├── HTTPS público válido ───────► Permitir
   │      └── http / file / IP privada ───► Bloquear con HTTP 403 vacío
   │
   ├──► shouldOverrideUrlLoading(req)
   │      ├── HTTPS público válido ───────► Permitir navegación dentro del frame
   │      └── intent://, javascript:, http:// ──► Retornar true (bloquear salto externo)
   │
   ├──► webChromeClient.onCreateWindow() ──► Retornar false (bloquear popups/anuncios)
   │
   ├──► webChromeClient.onShowCustomView() ─► Montar View en FrameLayout + Landscape
   │
   └──► onReceivedHttpError()
          └── Si req.url == embedUrl y code en {404, 410} ─► Disparar failover al siguiente servidor
```

### 7.3. Configuración completa y endurecida de `WebView` (Kotlin / Jetpack Compose)

Este código implementa el 100 % de la configuración probada en producción:

```kotlin
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EmbedIframeWebView(
    embedUrl: String,
    headers: Map<String, String>,
    isFullscreen: Boolean,
    onBack: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onLoaded: () -> Unit,
    onEmbedHttpError: (Int) -> Unit,
) {
    val context = LocalContext.current
    val refererBase = remember(headers) {
        UrlSecurity.normalizePublicBaseUrl(headers["Referer"])?.let { "$it/" }
            ?: "https://animeav1.com/"
    }

    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var didTriggerError by remember(embedUrl) { mutableStateOf(false) }

    val webView = remember {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setBackgroundColor(android.graphics.Color.BLACK)

            // 1. Cookies de sesión y de terceros necesarias para reproductores CDN
            val targetWebView = this
            CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(targetWebView, true)
            }

            // 2. Ajustes de motor web endurecidos
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                mediaPlaybackRequiresUserGesture = false
                setSupportMultipleWindows(true)          // junto a onCreateWindow=false bloquea popups
                javaScriptCanOpenWindowsAutomatically = false
                loadWithOverviewMode = true
                useWideViewPort = true
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                headers["User-Agent"]?.let { userAgentString = it }
            }

            // 3. Bloqueo de ventanas emergentes + Pantalla completa nativa HTML5
            webChromeClient = object : WebChromeClient() {
                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: android.os.Message?,
                ): Boolean = false // Bloquea popups publicitarios

                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view == null) return
                    customFullscreenView = view
                    customViewCallback = callback
                    if (!isFullscreen) onToggleFullscreen()
                }

                override fun onHideCustomView() {
                    customViewCallback?.onCustomViewHidden()
                    customFullscreenView = null
                    customViewCallback = null
                }
            }

            // 4. Control de navegación, esquemas y detección de 404/410 para failover
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val target = request?.url?.toString()
                    return !UrlSecurity.isPublicHttpsUrl(target)
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): WebResourceResponse? {
                    val uri = request?.url ?: return null
                    val scheme = uri.scheme?.lowercase().orEmpty()
                    if (scheme == "blob" || scheme == "data") return null
                    if (!UrlSecurity.isPublicHttpsUrl(uri.toString())) {
                        return WebResourceResponse(
                            "text/plain",
                            "utf-8",
                            403,
                            "Blocked",
                            emptyMap(),
                            ByteArrayInputStream(ByteArray(0)),
                        )
                    }
                    return null
                }

                override fun onReceivedHttpError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    errorResponse: WebResourceResponse?,
                ) {
                    val code = errorResponse?.statusCode ?: return
                    val reqUrl = request?.url?.toString().orEmpty()
                    if (!didTriggerError && reqUrl == embedUrl && (code == 404 || code == 410)) {
                        didTriggerError = true
                        onEmbedHttpError(code)
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    if (!didTriggerError) onLoaded()
                }
            }
        }
    }

    // 5. Carga del wrapper HTML con iframe a pantalla completa
    LaunchedEffect(embedUrl, refererBase) {
        didTriggerError = false
        val safeEmbedUrl = UrlSecurity.validatePublicHttpsUrl(embedUrl)
        if (safeEmbedUrl == null) {
            didTriggerError = true
            onEmbedHttpError(400)
            return@LaunchedEffect
        }
        val escapedSrc = safeEmbedUrl
            .replace("&", "&amp;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

        val iframeDocument = """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
              <style>
                * { margin: 0; padding: 0; box-sizing: border-box; }
                html, body { width: 100%; height: 100%; background: #000; overflow: hidden; }
                iframe { position: fixed; inset: 0; width: 100%; height: 100%; border: 0; display: block; }
              </style>
            </head>
            <body>
              <iframe
                id="embed-player-frame"
                src="$escapedSrc"
                allowfullscreen
                webkitallowfullscreen
                mozallowfullscreen
                allow="autoplay; fullscreen; encrypted-media; picture-in-picture; accelerometer; gyroscope"
                referrerpolicy="origin">
              </iframe>
            </body>
            </html>
        """.trimIndent()

        webView.loadDataWithBaseURL(refererBase, iframeDocument, "text/html", "UTF-8", refererBase)
    }

    // 6. Liberación obligatoria de memoria para evitar fugas (RAM/GPU)
    DisposableEffect(webView) {
        onDispose {
            customViewCallback?.onCustomViewHidden()
            customFullscreenView = null
            customViewCallback = null
            webView.stopLoading()
            webView.removeAllViews()
            webView.destroy()
        }
    }

    // 7. Renderizado en Compose (normal o CustomView en pantalla completa)
    Box(modifier = Modifier.fillMaxSize()) {
        val activeCustomView = customFullscreenView
        if (activeCustomView != null) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                        (activeCustomView.parent as? ViewGroup)?.removeView(activeCustomView)
                        addView(
                            activeCustomView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            ),
                        )
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())
        }
    }
}
```

#### Notas críticas para Android XML (`View`) y Rotación
- Si usas Android tradicional (`Fragment`/`Activity` sin Compose), conserva exactamente las mismas propiedades de `WebSettings`, `CookieManager`, `WebChromeClient` y `WebViewClient`.
- En el `AndroidManifest.xml`, asegúrate de tener `<uses-permission android:name="android.permission.INTERNET" />` y que tu `Activity` soporte cambios de orientación sin recrear el `WebView`:
  ```xml
  android:configChanges="orientation|screenSize|screenLayout|keyboardHidden"
  ```
- Al activar `isFullscreen`, solicita `ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE`, y restaura `ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED` al salir o en `onDispose`.

#### Equivalente para Proyectos Web (`<iframe>`)

En una aplicación Web que muestre el reproductor embebido:
```html
<div style="position:relative;width:100%;aspect-ratio:16/9;background:#000;overflow:hidden;">
  <iframe
    src="https://servidor-embed.example/e/abc123"
    style="position:absolute;inset:0;width:100%;height:100%;border:0;"
    allowfullscreen
    allow="autoplay; fullscreen; encrypted-media; picture-in-picture"
    referrerpolicy="no-referrer-when-downgrade">
  </iframe>
</div>
```
*(Nota en Web: muchos hosts de video de terceros prohíben el atributo `sandbox` mediante scripts de detección o bloquean la reproducción si falta `allow-same-origin` + `allow-scripts`; comprueba las políticas CSP/CORS del host concreto y no cargues iframes cuyo origen no hayas validado como HTTPS público).*

### 7.4. Reproducción Nativa para Streams Directos (`.m3u8` / `.mp4`)

Cuando `resolveAndProbeSource` confirma una URL directa (`.m3u8` o `.mp4`), evita el `WebView` y usa reproducción nativa:
- **En Android (Media3 ExoPlayer):**
  - Crea un `OkHttpDataSource.Factory(okHttpClient)` inyectando `User-Agent` y `Referer` en `setDefaultRequestProperties(headers)`.
  - Si es `.m3u8`: usa `MimeTypes.APPLICATION_M3U8` con `HlsMediaSource.Factory(okHttpFactory)`.
  - Si es `.mp4`: usa `ProgressiveMediaSource.Factory(okHttpFactory)`.
  - Configura `DefaultLoadControl` con buffers equilibrados (ej. `minBufferMs = 15_000`, `maxBufferMs = 45_000`, `bufferForPlaybackMs = 1_000`, `bufferForPlaybackAfterRebufferMs = 2_000`).
  - En `Player.Listener.onPlayerError`, dispara `onStreamFailed(...)` para conmutar automáticamente al siguiente servidor disponible (*failover*).
  - En `onDispose`, persiste la posición actual (`currentPosition`) y llama obligatoriamente a `exoPlayer.release()`.
- **En Web:** Usa `<video controls playsinline>` para `.mp4` directo o **HLS.js** (`Hls.isSupported()`) para listas `.m3u8` (recordando que en navegadores Web los streams de terceros requieren cabeceras CORS válidas del CDN de origen).

---

## 8. Contratos de Datos Portables y Checklist de Implementación

### 8.1. Modelos JSON equivalentes (para cualquier lenguaje)

```json
{
  "CatalogFilterQuery": {
    "query": "frieren",
    "category": "tv-anime",
    "genre": "fantasia",
    "year": 2023,
    "status": "finalizado",
    "sortOrder": "score",
    "page": 1
  },
  "CatalogPage": {
    "items": [
      {
        "id": "1042",
        "slug": "sousou-no-frieren",
        "title": "Sousou no Frieren",
        "synopsis": "...",
        "categoryId": 1,
        "categoryName": "TV Anime",
        "malId": 52991,
        "posterUrl": "https://cdn.animeav1.com/covers/1042.jpg",
        "score": 9.3,
        "status": "Finalizado",
        "genres": ["Aventura", "Drama", "Fantasía"],
        "year": 2023
      }
    ],
    "pagination": {
      "currentPage": 1,
      "recordsPerPage": 20,
      "totalPages": 1,
      "totalRecords": 1
    }
  },
  "EpisodeSources": {
    "subEmbeds": [{ "server": "HLS", "url": "https://...", "audioType": "SUB", "isDownload": false }],
    "dubEmbeds": [],
    "subDownloads": [{ "server": "PDrain", "url": "https://...", "audioType": "SUB", "isDownload": true }],
    "dubDownloads": []
  }
}
```

### 8.2. Checklist de implementación paso a paso

- [ ] **Seguridad de URLs:** Validar HTTPS público, bloquear IPs privadas/loopback/metadata y sanitizar `slug` con regex estricto.
- [ ] **Cliente HTTP:** Configurar `User-Agent`, `Accept`, `Accept-Language`, `Referer`, `Sec-Fetch-*`, cookie jar en memoria y timeouts (`10s/15s`).
- [ ] **Gestión de errores HTTP:** Distinguir `404/410` (NotFound), `403/429`/Cloudflare (Blocked) y `408/5xx` (1 reintento con `350 ms` de pausa).
- [ ] **Constructor de `/catalogo`:** Mapear `search`, `category`, `genre`, `status`, `minYear`/`maxYear`, `order` y `page > 1`.
- [ ] **Parsers SSR en 3 capas:** Implementar delimitadores balanceados + `stripNestedContainers()`, parser de `__NUXT_DATA__` y fallback HTML acotado a `<main>`.
- [ ] **Detalle y cascada de episodios:** Aislar el objeto detalle en `/media/{slug}` y aplicar la cascada `/media/{slug}/{ep}` → `/media/{slug}` → `/media/{slug}/0` para películas, OVAs y especiales.
- [ ] **Sondeo paralelo:** Sondear servidores con `Range: bytes=0-511` (`3.5–4 s`), priorizar por salud/latencia y relegar último recurso.
- [ ] **Reproductor `WebView`:** Usar wrapper HTML con `loadDataWithBaseURL(refererBase, ...)`, habilitar JS/DOM/cookies de terceros, bloquear popups (`onCreateWindow = false`), filtrar esquemas no HTTPS en `shouldOverrideUrlLoading`/`shouldInterceptRequest`, soportar `onShowCustomView` y liberar con `destroy()`.

---

## 9. Diagnóstico Rápido y Solución de Problemas

| Síntoma | Causa probable | Solución |
|---|---|---|
| El servidor embed carga en blanco o da `403` en `WebView` | Falta `Referer` válido o faltan cookies de terceros | Usar `loadDataWithBaseURL` con `https://animeav1.com/` como `baseUrl`, `referrerpolicy="origin"` y `setAcceptThirdPartyCookies(..., true)` |
| Se abren pestañas de publicidad o la app salta a Chrome / Play Store | No se bloquearon `window.open` o esquemas `intent://` | Retornar `false` en `WebChromeClient.onCreateWindow` y bloquear en `shouldOverrideUrlLoading` toda URL que no sea HTTPS público |
| El botón de pantalla completa del iframe no hace nada | Falta implementar `CustomView` en `WebChromeClient` | Implementar `onShowCustomView` y `onHideCustomView` montando la `View` recibida en un `FrameLayout` a pantalla completa |
| Películas u OVAs devuelven `404` en `/media/{slug}/1` | Las entradas de episodio único alojan sus embeds en la página raíz | Ejecutar el fallback automático hacia `/media/{slug}` y, si es episodio `1`, hacia `/media/{slug}/0` |
| El `slug` extraído del detalle es `"tv-anime"` o `"movie"` | El parser leyó el `slug` dentro del sub-objeto `category` | Aplicar `stripNestedContainers()` antes de leer propiedades del nivel raíz y descartar slugs reservados de categoría |
| El catálogo devuelve animes del menú o barra lateral al filtrar | El fallback HTML leyó fuera de `<main>` | Aislar `<main>` y eliminar `<header>`, `<nav>`, `<aside>`, `<footer>`, `<script>` y `<style>` antes de buscar `<article>` |
| Respuesta `403`, `429` o `"Just a moment..."` | Límite de tasa o reto anti-bot activo en el dominio | Reducir concurrencia, respetar caché HTTP, verificar cabeceras estándar y mostrar estado de bloqueo sin reintentos agresivos |
| Fuga de memoria o audio sonando tras cerrar el reproductor | El `WebView` o `ExoPlayer` no se destruyó al salir de la pantalla | Invocar `webView.stopLoading()`, `removeAllViews()`, `destroy()` y `exoPlayer.release()` en `onDispose` / `onDestroy` |
