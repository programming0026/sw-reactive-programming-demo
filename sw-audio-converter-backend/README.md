# SW Reactive Audio Converter

API REST reactiva construida con **Spring Boot WebFlux** para convertir archivos de audio entre formatos. La conversión usa un FFmpeg embebido (mediante JAVE) y el progreso se transmite en tiempo real con **Server-Sent Events (SSE)**.

## Tecnologías

| Tecnología | Versión |
|---|---|
| Java | 21 |
| Spring Boot | 4.2.0 |
| Spring WebFlux / Project Reactor | con Spring Boot |
| Spring Boot Actuator | con Spring Boot |
| JAVE — Java Audio Video Encoder (`jave-all-deps`, FFmpeg embebido) | 3.5.0 |
| springdoc-openapi WebFlux UI | 3.2.1 |
| Lombok | con Spring Boot |
| JUnit 5 + Mockito + `WebTestClient` | con Spring Boot |

## Formatos soportados

| Formato | Códec | Tasa de bits | Canales / Frecuencia de muestreo |
|---|---|---|---|
| `mp3` | `libmp3lame` | 128 kbps | 2 canales · 44.1 kHz |
| `wav` | `pcm_s16le` | sin pérdida | 2 canales · 44.1 kHz |
| `ogg` | `libvorbis` | 128 kbps | 2 canales · 44.1 kHz |
| `aac` | `aac` | 128 kbps | 2 canales · 44.1 kHz |
| `flac` | `flac` | sin pérdida | 2 canales · 44.1 kHz |
| `wma` | `wmav2` | 128 kbps | 2 canales · 44.1 kHz |

El parámetro `format` no distingue mayúsculas de minúsculas y se recortan los espacios (`" MP3 "` se acepta).

## Estructura del proyecto

El backend sigue una **arquitectura limpia (hexagonal)**: las dependencias apuntan siempre hacia el dominio.

```
sw-audio-converter-backend/
├── src/main/java/com/juniverse/converter/
│   ├── SwfReactiveConverterApplication.java       # Punto de entrada de Spring Boot
│   ├── domain/                                    # Reglas de negocio, sin dependencias de Spring
│   │   ├── exception/
│   │   │   ├── AudioConversionException.java      # Excepción de dominio
│   │   │   └── ErrorCode.java                     # CONVERSION_FAILED, INVALID_FORMAT, FILE_PROCESSING_ERROR
│   │   └── model/
│   │       ├── AudioFormat.java                   # Formatos soportados; AudioFormat.from(texto) valida
│   │       ├── AudioFileName.java                 # Nombre de archivo saneado (sin rutas ni caracteres peligrosos)
│   │       ├── DownloadEntry.java                 # Archivo convertido + caducidad de su token (record)
│   │       ├── ConversionEvent.java               # Interfaz sellada: ConversionProgress | ConversionCompleted
│   │       ├── ConversionProgress.java            # Porcentaje de avance (record)
│   │       └── ConversionCompleted.java           # Nombre del archivo + token de descarga (record)
│   ├── application/                               # Casos de uso y puertos
│   │   ├── model/ConvertedAudio.java              # Archivo listo para enviar (nombre, tamaño, contenido)
│   │   ├── port/in/                               # Lo que ofrece la aplicación
│   │   │   ├── ConvertAudioUseCase.java
│   │   │   ├── DownloadConvertedAudioUseCase.java
│   │   │   └── AudioUpload.java                   # Archivo recibido, independiente de WebFlux
│   │   ├── port/out/                              # Lo que la aplicación necesita
│   │   │   ├── AudioEncoder.java                  # Codificar (Flux de progreso)
│   │   │   ├── TempDirectoryGateway.java          # Crear y borrar directorios temporales
│   │   │   ├── FileContentReader.java             # Leer el archivo y borrarlo al terminar
│   │   │   └── DownloadTokenStore.java            # Tokens de descarga de un solo uso
│   │   └── service/
│   │       ├── ConvertAudioService.java           # Orquesta la conversión y la limpieza
│   │       └── DownloadConvertedAudioService.java # Consume el token y entrega el archivo
│   ├── infrastructure/                            # Adaptadores de los puertos de salida
│   │   ├── config/                                # CorsConfig (CORS de /audio/**), OpenApiConfig
│   │   ├── encoding/
│   │   │   ├── JaveAudioEncoder.java              # AudioEncoder con JAVE / FFmpeg embebido
│   │   │   ├── AudioAttributesFactory.java        # Códec, bitrate, canales y frecuencia por formato
│   │   │   ├── EncodingProgressListener.java      # Callbacks de JAVE → progreso (máx. 1 cada 500 ms)
│   │   │   └── MediaLogFormatter.java             # Tiempos, tamaños y barra de progreso para los logs
│   │   └── storage/
│   │       ├── LocalTempDirectoryGateway.java     # Crear, borrar con seguridad y purga programada
│   │       ├── RecursiveDeleteVisitor.java        # Borrado recursivo sin seguir enlaces simbólicos
│   │       ├── DataBufferFileContentReader.java   # Streaming del archivo y borrado al terminar
│   │       └── InMemoryDownloadTokenStore.java    # Tokens en memoria con caducidad
│   └── presentation/web/                          # Adaptador de entrada (HTTP)
│       ├── AudioConverterController.java          # Endpoints de /api/audio
│       ├── GlobalExceptionHandler.java            # Excepciones → estado HTTP
│       ├── dto/ErrorResponseDTO.java              # Cuerpo del error (record)
│       ├── mapper/ConversionEventMapper.java      # ConversionEvent → ServerSentEvent
│       ├── mapper/DownloadResponseMapper.java     # ConvertedAudio → ResponseEntity de descarga
│       └── upload/FilePartAudioUpload.java        # FilePart → AudioUpload
├── src/main/resources/application.properties
├── src/test/java/...                              # Pruebas por capa, en los mismos paquetes
├── Dockerfile                                     # Construcción en dos etapas (Maven → Temurin JRE 21)
├── .dockerignore                                  # Excluye target/, .idea/ y archivos de Git del contexto
└── pom.xml
```

## Arquitectura

```mermaid
classDiagram
    direction LR
    namespace presentation {
        class AudioConverterController {
            <<RestController>>
        }
        class ConversionEventMapper
        class DownloadResponseMapper
        class FilePartAudioUpload
        class GlobalExceptionHandler
    }
    namespace application {
        class ConvertAudioUseCase {
            <<interface>>
            +convert(AudioUpload, String) Mono~ConvertedAudio~
            +convertWithProgress(AudioUpload, String) Flux~ConversionEvent~
        }
        class DownloadConvertedAudioUseCase {
            <<interface>>
            +download(String) Mono~ConvertedAudio~
        }
        class ConvertAudioService
        class DownloadConvertedAudioService
        class AudioUpload {
            <<interface>>
        }
        class AudioEncoder {
            <<interface>>
            +encode(Path, Path, AudioFormat) Flux~Double~
        }
        class TempDirectoryGateway {
            <<interface>>
        }
        class FileContentReader {
            <<interface>>
        }
        class DownloadTokenStore {
            <<interface>>
        }
    }
    namespace domain {
        class AudioFormat {
            <<enumeration>>
            +from(String) AudioFormat
        }
        class AudioFileName
        class ConversionEvent {
            <<sealed interface>>
        }
        class AudioConversionException
        class ErrorCode {
            <<enumeration>>
        }
    }
    namespace infrastructure {
        class JaveAudioEncoder
        class LocalTempDirectoryGateway
        class DataBufferFileContentReader
        class InMemoryDownloadTokenStore
    }
    AudioConverterController --> ConvertAudioUseCase
    AudioConverterController --> DownloadConvertedAudioUseCase
    AudioConverterController --> ConversionEventMapper
    AudioConverterController --> DownloadResponseMapper
    AudioConverterController ..> FilePartAudioUpload
    FilePartAudioUpload ..|> AudioUpload
    ConvertAudioService ..|> ConvertAudioUseCase
    DownloadConvertedAudioService ..|> DownloadConvertedAudioUseCase
    ConvertAudioService --> AudioEncoder
    ConvertAudioService --> TempDirectoryGateway
    ConvertAudioService --> FileContentReader
    ConvertAudioService --> DownloadTokenStore
    ConvertAudioService ..> AudioFormat
    ConvertAudioService ..> AudioFileName
    ConvertAudioService ..> ConversionEvent
    DownloadConvertedAudioService --> DownloadTokenStore
    DownloadConvertedAudioService --> TempDirectoryGateway
    DownloadConvertedAudioService --> FileContentReader
    JaveAudioEncoder ..|> AudioEncoder
    LocalTempDirectoryGateway ..|> TempDirectoryGateway
    DataBufferFileContentReader ..|> FileContentReader
    DataBufferFileContentReader --> TempDirectoryGateway
    InMemoryDownloadTokenStore ..|> DownloadTokenStore
    InMemoryDownloadTokenStore --> TempDirectoryGateway
    AudioFormat ..> AudioConversionException
    AudioConversionException --> ErrorCode
    GlobalExceptionHandler ..> AudioConversionException
```

```mermaid
sequenceDiagram
    autonumber
    actor C as Client
    participant Ctrl as AudioConverterController
    participant UC as ConvertAudioService
    participant TDS as TempDirectoryGateway
    participant Enc as AudioEncoder (JAVE / FFmpeg)
    participant Store as DownloadTokenStore
    participant Rdr as FileContentReader

    C->>Ctrl: POST /api/audio/convert/stream?format=mp3
    Ctrl->>UC: convertWithProgress(upload, format)
    UC->>UC: AudioFormat.from(format)
    Note over UC: INVALID_FORMAT (400) if not supported
    UC->>TDS: create()
    UC->>UC: save upload as input-name
    UC->>Enc: encode(input, output, format) on boundedElastic
    loop every 500 ms or more
        Enc-->>UC: progress(percentage)
        UC-->>Ctrl: ConversionProgress
        Ctrl-->>C: event: progress
    end
    UC->>TDS: delete(input)
    UC->>Store: register(outputPath)
    UC-->>Ctrl: ConversionCompleted
    Ctrl-->>C: event: complete {filename, downloadToken}
    C->>Ctrl: GET /api/audio/download/{token}
    Ctrl->>UC: DownloadConvertedAudioService.download(token)
    UC->>Store: retrieve(token) (removes it)
    UC->>Rdr: readAndDelete(output, tempDir)
    Ctrl-->>C: 200 converted file (streamed)
    Rdr->>TDS: deleteAsync(tempDir) when the body finishes
```

El conjunto completo de diagramas —diagrama de clases UML completo, diagrama de componentes, diagramas de secuencia de cada endpoint, actividad de la conversión, ciclo de vida del token, manejo de errores y despliegue con Docker— está en la sección **[Diagramas](../README.md#diagramas)** del README principal.

### Reglas de dependencia

- `domain` no depende de nada del proyecto.
- `application` solo depende de `domain`. Define los puertos (`port/in` y `port/out`) y los implementa con casos de uso.
- `infrastructure` y `presentation` dependen de `application`, nunca al revés: los casos de uso reciben sus colaboradores por constructor, como interfaces (inversión de dependencias).
- Cada puerto tiene una sola responsabilidad (`AudioEncoder`, `TempDirectoryGateway`, `FileContentReader` y `DownloadTokenStore` son interfaces pequeñas) y se puede sustituir sin tocar los casos de uso, por ejemplo guardar los tokens en Redis en lugar de en memoria.
- No hay clases anidadas: lo que antes eran `ErrorCode`, `ProgressListener` y el visitante de borrado son clases de primer nivel.

### Notas de diseño

- **E/S sin bloqueo**: todos los endpoints devuelven `Mono` o `Flux`. El trabajo que bloquea (crear el directorio temporal, codificar con JAVE, buscar el token) se envía a `Schedulers.boundedElastic()`.
- **Progreso como `Flux`**: `JaveAudioEncoder` convierte el `EncoderProgressListener` de JAVE, basado en retrollamadas, en un `Flux<Double>` con `Flux.create`, limitado a un valor cada 500 ms (más el 100 % final). Usa `subscribeOn(boundedElastic, false)` para que las llamadas `request(n)` aguas abajo no queden detrás de la llamada bloqueante `encode()`; de lo contrario, los eventos de progreso solo llegarían al cliente al terminar la conversión.
- **Cancelación**: si el cliente se desconecta, `sink.onCancel` llama a `Encoder.abortEncoding()` para detener FFmpeg y se borra el directorio temporal.
- **Archivos temporales seguros**: las cargas y los resultados se guardan en `~/.audio-converter/audio-converter-*` en lugar de un directorio con escritura pública (SonarQube S5443). Los nombres de archivo subidos se sanean (se quitan segmentos de ruta, caracteres de control y comillas) y la carga se guarda como `input-<nombre>`, de modo que nunca puede salir del directorio temporal ni chocar con el resultado.
- **Tokens de descarga de un solo uso y con caducidad**: `InMemoryDownloadTokenStore` asocia un UUID aleatorio con la ruta del resultado en un `ConcurrentHashMap`; `retrieve` elimina la entrada, así que un token solo sirve una vez, y los tokens caducan según `audio-converter.download-ttl`.
- **Limpieza de archivos temporales**: cada archivo temporal se borra en cuanto deja de hacer falta, con una purga programada como red de seguridad; véase [Limpieza de archivos temporales](#limpieza-de-archivos-temporales).
- **Errores consistentes**: `GlobalExceptionHandler` convierte cada excepción en un `ErrorResponseDTO`; las excepciones inesperadas devuelven un mensaje genérico sin revelar detalles internos.

## Endpoints de la API

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/api/audio/convert` | Convierte y devuelve el archivo directamente |
| `POST` | `/api/audio/convert/stream` | Convierte y transmite el progreso por SSE |
| `GET` | `/api/audio/download/{token}` | Descarga el resultado de una conversión con progreso |

### `POST /api/audio/convert`

Convierte un archivo de audio y lo devuelve como descarga binaria directa.

**Petición** — `multipart/form-data`

| Parámetro | Tipo | Descripción |
|---|---|---|
| `file` | Archivo (parte) | Archivo de audio que se convierte |
| `format` | String (**parámetro de consulta**) | Formato de destino (`mp3`, `wav`, `ogg`, `aac`, `flac`, `wma`) |

**Respuesta** — `200 OK`, `application/octet-stream`, con `Content-Disposition: attachment; filename="<nombre>.<formato>"`. El archivo se transmite y se borra del servidor una vez enviada la respuesta.

---

### `POST /api/audio/convert/stream`

Convierte un archivo de audio y transmite el progreso en tiempo real por SSE.

**Petición** — `multipart/form-data` con la parte `file` y `format` como parámetro de consulta.

**Respuesta** — `text/event-stream`

```
event:progress
data:{"progress":25.4}

event:progress
data:{"progress":75.0}

event:complete
data:{"filename":"audio.wav","downloadToken":"550e8400-e29b-41d4-a716-446655440000"}
```

Al recibir el evento `complete`, use el `downloadToken` para obtener el archivo.

> La API `EventSource` del navegador solo admite `GET`, así que los clientes deben leer este flujo con `fetch` + `ReadableStream` (véase el ejemplo más abajo).

---

### `GET /api/audio/download/{token}`

Descarga el archivo convertido con el token del evento `complete` de SSE.

> Los tokens son de **un solo uso** y **caducan** a los 10 minutos por defecto. El archivo se borra del servidor cuando termina la descarga (o falla o se cancela). Reutilizar un token o usar uno caducado devuelve `500 FILE_PROCESSING_ERROR`.

**Respuesta** — `200 OK`, `application/octet-stream`.

## Respuestas de error

Todos los errores tienen esta estructura:

```json
{
  "errorCode": "CONVERSION_FAILED",
  "message": "Descriptive error message",
  "timestamp": "2026-10-22T10:15:30"
}
```

| Estado HTTP | Código de error | Causa |
|---|---|---|
| `400` | `INVALID_FORMAT` | Formato de destino no soportado |
| `422` | `CONVERSION_FAILED` | Falló el codificador o el archivo subido no es audio válido |
| `500` | `FILE_PROCESSING_ERROR` | Error al crear el directorio temporal o guardar la carga, o token de descarga inválido, caducado o ya usado |
| `500` | `INTERNAL_ERROR` | Error inesperado del servidor (mensaje genérico) |

## Configuración

| Ajuste | Dónde | Valor |
|---|---|---|
| Puerto del servidor | `server.port` en `application.properties` | `8888` |
| CORS | `CorsConfig` | `/api/**`, orígenes `http://localhost:*`, métodos `GET POST PUT DELETE OPTIONS`, expone `Content-Disposition`, permite credenciales |
| Directorio temporal | `audio-converter.temp-dir` | `${user.home}/.audio-converter` |
| Vigencia del token de descarga | `audio-converter.download-ttl` | `PT10M` |
| Inactividad antes de purgar un directorio temporal | `audio-converter.temp-max-age` | `PT1H` |
| Intervalo de la tarea de limpieza | `audio-converter.cleanup-interval` | `PT5M` |
| Límite de frecuencia del progreso | `EncodingProgressListener` | 500 ms |
| Opciones de la JVM (Docker) | Variable de entorno `JAVA_OPTS` leída por el `ENTRYPOINT` del `Dockerfile` | `-XX:MaxRAMPercentage=75` |
| Zona horaria (Docker) | `TZ` en el `Dockerfile` | `America/Mexico_City` |

Las propiedades `audio-converter.*` están en `application.properties` y se pueden reemplazar con variables de entorno (por ejemplo `AUDIO_CONVERTER_DOWNLOAD_TTL=PT30M`). Las duraciones usan el formato ISO-8601.

Para servir el frontend desde un dominio distinto de `localhost`, agregue su origen en `CorsConfig`.

## Limpieza de archivos temporales

Cada conversión trabaja en su propio directorio `~/.audio-converter/audio-converter-<aleatorio>/`, que se elimina en cuanto deja de hacer falta:

| Momento | Qué se borra |
|---|---|
| Termina la conversión | El archivo de entrada subido |
| Se envía la respuesta de `/convert` (o falla o se cancela) | Todo el directorio temporal |
| Se envía la respuesta de `/download/{token}` (o falla o se cancela) | Todo el directorio temporal |
| Falla la carga o la conversión | Todo el directorio temporal |
| El cliente se desconecta durante la conversión | Se aborta FFmpeg y se borra todo el directorio temporal |
| El token no se descarga dentro de `download-ttl` | El resultado y su directorio (`InMemoryDownloadTokenStore.evictExpired`, cada `cleanup-interval`) |
| Cualquier directorio `audio-converter-*` sin actividad de archivos durante `temp-max-age` | El directorio (`LocalTempDirectoryGateway.purgeStaleDirectories`, cada `cleanup-interval` y al arrancar); cubre caídas, reinicios y respuestas abandonadas |

`LocalTempDirectoryGateway` borra de forma segura:

- Solo elimina rutas **dentro** del directorio base configurado, y nunca el directorio base.
- No sigue enlaces simbólicos (se elimina el enlace, nunca su destino).
- Se ejecuta en `boundedElastic`, por lo que nunca bloquea el bucle de eventos de Netty.
- Un archivo que no se puede eliminar se registra en el log en lugar de hacer fallar la petición; la purga programada lo reintenta después.
- La purga considera la fecha de modificación más reciente del directorio **y de sus archivos**, así que una conversión larga que aún está escribiendo su resultado nunca se elimina.

Véase el [diagrama de estados de archivos temporales y token](../README.md#7-estados-archivos-temporales-y-token-de-descarga).

## Primeros pasos

### Requisitos previos

- Java 21 o superior
- Maven 3.8 o superior

**No** hace falta instalar FFmpeg: `jave-all-deps` incluye binarios nativos para Windows, Linux y macOS.

### Ejecutar

```bash
mvn spring-boot:run
```

### Compilar

```bash
mvn clean package
java -jar target/sw-audio-converter-backend-1.0.0.jar
```

### Docker

El `Dockerfile` tiene dos etapas:

1. **Compilación:** `maven:3.9-eclipse-temurin-21` descarga las dependencias y empaqueta el jar sin ejecutar las pruebas.
2. **Ejecución:** `eclipse-temurin:21-jre` con `curl` instalado, un usuario sin privilegios (`spring`, uid 1001) y su directorio `~/.audio-converter` para los archivos temporales. Expone el puerto 8888 y define un `HEALTHCHECK` que consulta `/api/management/health`.

```bash
docker build -t sw-reactive-audio-converter .
docker run -d --name audio-converter -p 8888:8888 sw-reactive-audio-converter
docker ps    # la columna STATUS pasa de "starting" a "healthy"
```

Variables de entorno del contenedor:

| Variable | Qué hace | Valor por defecto |
|---|---|---|
| `JAVA_OPTS` | Opciones de la JVM (por ejemplo `-Xmx512m`). Al definirla reemplaza el valor por defecto | `-XX:MaxRAMPercentage=75` |
| `TZ` | Zona horaria del contenedor | `America/Mexico_City` |

```bash
docker run -p 8888:8888 -e JAVA_OPTS="-Xmx512m" -e TZ=UTC sw-reactive-audio-converter
```

Si el puerto 8888 ya está ocupado en tu máquina, publica otro: `-p 18090:8888` y usa `http://localhost:18090/api/...`. Los archivos temporales viven dentro del contenedor y se borran con él; si quieres conservarlos, monta un volumen en `/home/spring/.audio-converter`.

Para ejecutarlo junto con el frontend, use el `docker-compose.yml` de la [raíz del repositorio](../README.md).

### Documentación de la API

| Recurso | URL |
|---|---|
| Swagger UI | http://localhost:8888/api/swagger-ui.html |
| OpenAPI JSON | http://localhost:8888/api/v3/api-docs |
| Verificación de salud (Actuator) | http://localhost:8888/api/management/health |

## Ejemplos de uso

### Convertir directamente (curl)

```bash
curl -X POST "http://localhost:8888/api/audio/convert?format=wav" \
  -F "file=@song.mp3" \
  --output song.wav
```

### Transmitir el progreso (curl)

```bash
curl -N -X POST "http://localhost:8888/api/audio/convert/stream?format=ogg" \
  -F "file=@song.mp3"

# después, con el token del evento "complete":
curl -OJ http://localhost:8888/api/audio/download/<downloadToken>
```

### Transmitir el progreso (JavaScript)

```javascript
const formData = new FormData();
formData.append('file', audioFile);

const response = await fetch('http://localhost:8888/api/audio/convert/stream?format=wav', {
  method: 'POST',
  body: formData,
});

const reader = response.body.getReader();
const decoder = new TextDecoder();
let buffer = '';

while (true) {
  const { done, value } = await reader.read();
  if (done) break;
  buffer += decoder.decode(value, { stream: true });

  const events = buffer.split('\n\n');
  buffer = events.pop(); // conserva el evento incompleto para el siguiente fragmento

  for (const raw of events) {
    const event = raw.match(/^event:(.*)$/m)?.[1].trim();
    const data = JSON.parse(raw.match(/^data:(.*)$/m)[1]);

    if (event === 'complete') {
      window.location.href = `http://localhost:8888/api/audio/download/${data.downloadToken}`;
    } else {
      console.log(`Progreso: ${data.progress}%`);
    }
  }
}
```

## Ejecutar las pruebas

```bash
mvn test
```

Las pruebas usan `WebTestClient.bindToController()` y Mockito; no se levanta el contexto de la aplicación.

| Clase de prueba | Qué cubre |
|---|---|
| `AudioConverterControllerTest` | Casos de uso y adaptadores de archivos temporales reales con el codificador simulado: 400 con formatos no soportados, 422 si falla la conversión, 200 con archivo, formato sin distinguir mayúsculas, 500 ante errores inesperados, argumentos que recibe el codificador, eventos SSE `progress`/`complete` y propagación de errores, archivos temporales borrados tras éxito, fallo o descarga, tokens de un solo uso, mismo formato de origen y destino |
| `AudioFormatTest` | Formatos soportados aceptados (sin distinguir mayúsculas ni espacios), rechazo con `INVALID_FORMAT` y lista de formatos válidos |
| `AudioFileNameTest` | Saneado del nombre (rutas, comillas, puntos iniciales, nulo) y cambio de extensión |
| `LocalTempDirectoryGatewayTest` | Creación sync y async (con error de E/S traducido a `FILE_PROCESSING_ERROR`), borrado recursivo y asíncrono, rechazo de rutas fuera del directorio base, purga solo de directorios inactivos |
| `DataBufferFileContentReaderTest` | Streaming del archivo con borrado del directorio al terminar o al cancelar |
| `InMemoryDownloadTokenStoreTest` | Tokens de un solo uso, los tokens caducados borran su archivo, expulsión programada |
| `JaveAudioEncoderTest` | Entrada inexistente o directorio rechazada con `CONVERSION_FAILED` |
| `DownloadResponseMapperTest` / `ConversionEventMapperTest` | Cabeceras de descarga y eventos SSE |
| `GlobalExceptionHandlerTest` | Estado que corresponde a cada `ErrorCode`, cuerpos no nulos, 500 genérico sin detalles internos |
| `AudioConversionExceptionTest` | Constructores, causa y valores de `ErrorCode` |

## Limitaciones conocidas

- **Los tokens están en memoria**: los tokens de descarga pendientes se pierden al reiniciar la aplicación y no se comparten entre instancias (sus archivos los elimina la purga programada).
- **Si falta el parámetro `format`** se devuelve `500 INTERNAL_ERROR` en lugar de `400`, porque la `ServerWebInputException` de Spring cae en el manejador de excepciones genérico.
- **Errores después de iniciar el flujo**: una vez enviado el primer evento `progress`, un fallo posterior no puede cambiar el estado HTTP; el flujo simplemente termina sin un evento `complete`.
- **El límite de carga es de 1 GB por parte** (`spring.webflux.multipart.max-disk-usage-per-part`); no hay un límite de tamaño total de la petición ni de duración de la conversión.
