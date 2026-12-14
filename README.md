# Audio Converter

Conversor de audio entre MP3, WAV, OGG, AAC, FLAC y WMA con progreso en tiempo real. Está formado por dos proyectos reactivos, ambos con **arquitectura limpia**:

| Proyecto | Descripción | Puerto |
|---|---|---|
| [`sw-audio-converter-backend`](sw-audio-converter-backend) | API REST reactiva (Spring Boot WebFlux + FFmpeg embebido con JAVE) que convierte y transmite el progreso por SSE | 8888 |
| [`sw-audio-converter-frontend`](sw-audio-converter-frontend) | Portal web reactivo (Spring Boot 4.2.0 WebFlux + Thymeleaf) que consume la API | 8889 |

La carpeta [`img`](img) contiene las capturas del portal, que se muestran en la sección [Capturas del portal](#capturas-del-portal).

```
Navegador ──► frontend :8889 ──► backend :8888
              (WebFlux/Thymeleaf)   (WebFlux + FFmpeg)
```

El navegador solo habla con el frontend; es el frontend quien llama a la API.

## Contenido

- [Capturas del portal](#capturas-del-portal)
- [Levantar todo con Docker Compose](#levantar-todo-con-docker-compose)
- [Ejecución sin Docker](#ejecución-sin-docker)
- [Diagramas](#diagramas)

## Capturas del portal

| 1. Inicio | 2. Archivo y formato elegidos |
|:---:|:---:|
| <img src="img/01-inicio.png" alt="Pantalla de inicio con la zona para soltar el archivo y los formatos de salida" width="460"> | <img src="img/02-archivo-y-formato.png" alt="Archivo seleccionado y formato MP3 elegido, con el botón Convertir audio activo" width="460"> |
| Zona para arrastrar o elegir el archivo y los seis formatos de salida. El botón está desactivado hasta elegir ambos. | El archivo elegido muestra su nombre y tamaño; el formato igual al del archivo (WAV) queda deshabilitado. |

| 3. Progreso | 4. Completado |
|:---:|:---:|
| <img src="img/03-progreso.png" alt="Conversión en curso con una barra de progreso al 40 por ciento y el botón Cancelar" width="460"> | <img src="img/04-completado.png" alt="Mensaje de conversión completada con el archivo descargado automáticamente" width="460"> |
| La barra avanza con los eventos SSE del backend. **Cancelar** aborta la petición y detiene FFmpeg. | Al recibir el evento `complete` el navegador descarga el archivo con el token de un solo uso. |

| 5. Error | 6. Móvil |
|:---:|:---:|
| <img src="img/05-error.png" alt="Pantalla de error con el mensaje y el código CONVERSION_FAILED" width="460"> | <img src="img/06-movil.png" alt="Vista del portal en un teléfono, con los formatos en tres columnas" width="230"> |
| Muestra el mensaje y el código devuelto por la API (aquí `CONVERSION_FAILED`) y permite intentar de nuevo. | El diseño es responsivo: los formatos se acomodan en tres columnas. |

## Levantar todo con Docker Compose

Requisito: Docker con Compose.

```bash
docker compose up -d --build
docker compose ps        # espere a que ambos estén "healthy"
```

Abra **http://localhost:8889**.

| Recurso | URL |
|---|---|
| Portal | http://localhost:8889 |
| Salud del frontend | http://localhost:8889/management/health |
| Swagger UI de la API | http://localhost:8888/api/swagger-ui.html |
| Salud de la API | http://localhost:8888/api/management/health |

Para detener y borrar los contenedores:

```bash
docker compose down
```

### Qué configura el compose

- Una red privada (`audio-net`); el frontend usa `http://backend:8888/api` para llegar a la API.
- El frontend espera a que el backend esté saludable antes de iniciar. El backend ya trae `spring.webflux.multipart.max-disk-usage-per-part=1GB` en su `application.properties`; el frontend limita las cargas a 200 MB.
- Los puertos publicados se cambian editando la parte izquierda de `ports` (por ejemplo `"9090:8889"`).

## Ejecución sin Docker

Con Java 21 y Maven, en dos terminales:

```bash
cd sw-audio-converter-backend && mvn spring-boot:run
cd sw-audio-converter-frontend && mvn spring-boot:run
```

Más detalles en el README de cada proyecto: [backend](sw-audio-converter-backend/README.md) y [frontend](sw-audio-converter-frontend/README.md).

## Diagramas

Los diagramas están en [Mermaid](https://mermaid.js.org/), que GitHub muestra directamente.

1. [Componentes](#1-componentes)
2. [Clases del backend](#2-clases-del-backend)
3. [Clases del frontend](#3-clases-del-frontend)
4. [Secuencia: conversión con progreso](#4-secuencia-conversión-con-progreso-sse)
5. [Secuencia: conversión directa](#5-secuencia-conversión-directa)
6. [Actividad: conversión](#6-actividad-conversión)
7. [Estados: archivos temporales y token de descarga](#7-estados-archivos-temporales-y-token-de-descarga)
8. [Manejo de errores](#8-manejo-de-errores)
9. [Despliegue con Docker](#9-despliegue-con-docker)

### 1. Componentes

Las flechas de dependencia apuntan siempre hacia el dominio. Los adaptadores (`infrastructure`, `presentation`) dependen de los puertos de `application`, nunca al revés.

```mermaid
flowchart LR
    Browser["Navegador<br/>fetch + ReadableStream"]

    subgraph FE["sw-audio-converter-frontend :8889"]
        direction TB
        FEP["presentation/web<br/>controladores, DTO, mapper SSE"]
        FEA["application<br/>casos de uso y puertos"]
        FED["domain<br/>modelo y errores"]
        FEI["infrastructure<br/>WebClient, parser, traductor de errores"]
        FEP --> FEA
        FEI --> FEA
        FEA --> FED
    end

    subgraph BE["sw-audio-converter-backend :8888"]
        direction TB
        BEP["presentation/web<br/>controlador, mappers, manejo de errores"]
        BEA["application<br/>casos de uso y puertos"]
        BED["domain<br/>AudioFormat, AudioFileName, eventos"]
        BEI["infrastructure<br/>JAVE, directorios temporales, tokens"]
        BEP --> BEA
        BEI --> BEA
        BEA --> BED
    end

    FS[("Disco<br/>~/.audio-converter")]
    FF["FFmpeg embebido<br/>JAVE"]

    Browser -->|"HTTP + SSE"| FEP
    FEI -->|"HTTP + SSE (WebClient)"| BEP
    BEI --> FS
    BEI --> FF
```

### 2. Clases del backend

```mermaid
classDiagram
    direction LR
    namespace presentation {
        class AudioConverterController {
            <<RestController>>
            +convertAudio(FilePart, String) Mono~ResponseEntity~
            +convertAudioWithProgress(FilePart, String) Flux~ServerSentEvent~
            +downloadConvertedFile(String) Mono~ResponseEntity~
        }
        class ConversionEventMapper {
            +toServerSentEvent(ConversionEvent) ServerSentEvent
        }
        class DownloadResponseMapper {
            +toResponse(ConvertedAudio) ResponseEntity
        }
        class FilePartAudioUpload
        class GlobalExceptionHandler {
            <<RestControllerAdvice>>
        }
        class ErrorResponseDTO {
            <<record>>
            String errorCode
            String message
            LocalDateTime timestamp
        }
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
        class AudioUpload {
            <<interface>>
            +filename() String
            +transferTo(Path) Mono~Void~
        }
        class ConvertedAudio {
            <<record>>
            String filename
            long sizeBytes
            Flux~DataBuffer~ content
        }
        class ConvertAudioService
        class DownloadConvertedAudioService
        class AudioEncoder {
            <<interface>>
            +encode(Path, Path, AudioFormat) Flux~Double~
        }
        class TempDirectoryGateway {
            <<interface>>
            +create() Mono~Path~
            +delete(Path)
            +deleteAsync(Path)
        }
        class FileContentReader {
            <<interface>>
            +readAndDelete(Path, Path) Flux~DataBuffer~
        }
        class DownloadTokenStore {
            <<interface>>
            +register(Path) String
            +retrieve(String) Optional~Path~
        }
    }
    namespace domain {
        class AudioFormat {
            <<enumeration>>
            MP3
            WAV
            OGG
            AAC
            FLAC
            WMA
            +from(String) AudioFormat
            +extension() String
        }
        class AudioFileName {
            +of(String) AudioFileName
            +value() String
            +withExtension(AudioFormat) String
        }
        class ConversionEvent {
            <<sealed interface>>
        }
        class ConversionProgress {
            <<record>>
            double percentage
        }
        class ConversionCompleted {
            <<record>>
            String filename
            String downloadToken
        }
        class DownloadEntry {
            <<record>>
            Path path
            Instant expiresAt
            +isExpired(Instant) boolean
        }
        class AudioConversionException {
            -ErrorCode errorCode
        }
        class ErrorCode {
            <<enumeration>>
            CONVERSION_FAILED
            INVALID_FORMAT
            FILE_PROCESSING_ERROR
        }
    }
    namespace infrastructure {
        class JaveAudioEncoder {
            <<Component>>
        }
        class AudioAttributesFactory
        class EncodingProgressListener
        class MediaLogFormatter
        class LocalTempDirectoryGateway {
            <<Component>>
            +purgeStaleDirectories()
        }
        class RecursiveDeleteVisitor
        class DataBufferFileContentReader {
            <<Component>>
        }
        class InMemoryDownloadTokenStore {
            <<Component>>
            +evictExpired()
        }
    }

    AudioConverterController --> ConvertAudioUseCase
    AudioConverterController --> DownloadConvertedAudioUseCase
    AudioConverterController --> ConversionEventMapper
    AudioConverterController --> DownloadResponseMapper
    AudioConverterController ..> FilePartAudioUpload
    FilePartAudioUpload ..|> AudioUpload
    GlobalExceptionHandler ..> AudioConversionException
    GlobalExceptionHandler ..> ErrorResponseDTO

    ConvertAudioService ..|> ConvertAudioUseCase
    DownloadConvertedAudioService ..|> DownloadConvertedAudioUseCase
    ConvertAudioService --> AudioEncoder
    ConvertAudioService --> TempDirectoryGateway
    ConvertAudioService --> FileContentReader
    ConvertAudioService --> DownloadTokenStore
    ConvertAudioService ..> AudioFormat
    ConvertAudioService ..> AudioFileName
    ConvertAudioService ..> ConvertedAudio
    DownloadConvertedAudioService --> DownloadTokenStore
    DownloadConvertedAudioService --> TempDirectoryGateway
    DownloadConvertedAudioService --> FileContentReader

    ConversionProgress ..|> ConversionEvent
    ConversionCompleted ..|> ConversionEvent
    AudioFormat ..> AudioConversionException
    AudioConversionException --> ErrorCode

    JaveAudioEncoder ..|> AudioEncoder
    JaveAudioEncoder ..> AudioAttributesFactory
    JaveAudioEncoder ..> EncodingProgressListener
    EncodingProgressListener ..> MediaLogFormatter
    LocalTempDirectoryGateway ..|> TempDirectoryGateway
    LocalTempDirectoryGateway ..> RecursiveDeleteVisitor
    DataBufferFileContentReader ..|> FileContentReader
    DataBufferFileContentReader --> TempDirectoryGateway
    InMemoryDownloadTokenStore ..|> DownloadTokenStore
    InMemoryDownloadTokenStore --> TempDirectoryGateway
    InMemoryDownloadTokenStore o-- DownloadEntry
```

### 3. Clases del frontend

```mermaid
classDiagram
    direction LR
    namespace presentation {
        class ConversionApiController {
            <<RestController>>
            +convert(FilePart, String) Flux~ServerSentEvent~
            +download(String, String) Mono~ResponseEntity~
        }
        class ConverterPageController {
            +index(Model) String
        }
        class ConversionEventMapper {
            +toServerSentEvent(ConversionEvent) ServerSentEvent
            +toServerSentEvent(ConversionException) ServerSentEvent
        }
        class ApiExceptionHandler {
            <<RestControllerAdvice>>
        }
        class FileNames {
            +sanitize(String) String
        }
    }
    namespace application {
        class ConvertAudioUseCase {
            <<interface>>
            +convert(AudioSource, AudioFormat) Flux~ConversionEvent~
        }
        class DownloadConvertedAudioUseCase {
            <<interface>>
            +download(String) Mono~Flux~
        }
        class ConvertAudioService
        class DownloadConvertedAudioService
        class AudioConversionGateway {
            <<interface>>
            +convert(AudioSource, AudioFormat) Flux~ConversionEvent~
        }
        class ConvertedAudioGateway {
            <<interface>>
            +fetch(String) Mono~Flux~
        }
    }
    namespace domain {
        class AudioFormat {
            <<enumeration>>
            +fromExtension(String) Optional
            +fromFileName(String) Optional
        }
        class AudioSource {
            <<record>>
            String fileName
            Flux~DataBuffer~ content
        }
        class ConversionEvent {
            <<sealed interface>>
        }
        class ConversionProgress {
            <<record>>
            double percentage
        }
        class ConversionResult {
            <<record>>
            String fileName
            String downloadToken
        }
        class ConversionException {
            -String errorCode
        }
        class ErrorCodes {
            <<constants>>
            INVALID_FORMAT
            SAME_FORMAT
            BACKEND_UNAVAILABLE
            STREAM_INTERRUPTED
            UNEXPECTED_RESPONSE
        }
    }
    namespace infrastructure {
        class WebClientAudioConversionGateway
        class WebClientConvertedAudioGateway
        class BackendPayloadParser
        class BackendErrorTranslator
        class BackendProperties
        class UploadProperties
        class WebClientConfig
    }

    ConversionApiController --> ConvertAudioUseCase
    ConversionApiController --> DownloadConvertedAudioUseCase
    ConversionApiController --> ConversionEventMapper
    ConversionApiController ..> FileNames
    ConverterPageController --> UploadProperties
    ApiExceptionHandler ..> ConversionException

    ConvertAudioService ..|> ConvertAudioUseCase
    DownloadConvertedAudioService ..|> DownloadConvertedAudioUseCase
    ConvertAudioService --> AudioConversionGateway
    DownloadConvertedAudioService --> ConvertedAudioGateway
    ConvertAudioService ..> AudioFormat
    ConvertAudioService ..> AudioSource

    ConversionProgress ..|> ConversionEvent
    ConversionResult ..|> ConversionEvent
    ConversionException ..> ErrorCodes

    WebClientAudioConversionGateway ..|> AudioConversionGateway
    WebClientConvertedAudioGateway ..|> ConvertedAudioGateway
    WebClientAudioConversionGateway --> BackendPayloadParser
    WebClientAudioConversionGateway --> BackendErrorTranslator
    WebClientAudioConversionGateway --> BackendProperties
    WebClientConvertedAudioGateway --> BackendErrorTranslator
    BackendErrorTranslator --> BackendPayloadParser
    WebClientConfig --> BackendProperties
```

### 4. Secuencia: conversión con progreso (SSE)

```mermaid
sequenceDiagram
    autonumber
    actor U as Usuario
    participant B as Navegador
    participant FC as FE-ConversionApiController
    participant FG as FE-WebClientAudioConversionGateway
    participant BC as BE-AudioConverterController
    participant UC as BE-ConvertAudioService
    participant TDS as TempDirectoryGateway
    participant ENC as AudioEncoder (JAVE / FFmpeg)
    participant TS as DownloadTokenStore

    U->>B: Elige archivo y formato
    B->>FC: POST /api/convert?format=wav (multipart)
    FC->>FC: Valida el formato (INVALID_FORMAT)
    FC->>FG: convert(AudioSource, AudioFormat), ConvertAudioService valida SAME_FORMAT
    FG->>BC: POST /audio/convert/stream?format=wav (streaming)
    BC->>UC: convertWithProgress(upload, format)
    UC->>UC: AudioFormat.from(format)
    UC->>TDS: create()
    UC->>UC: Guarda la carga como input-nombre
    UC->>ENC: encode(input, output, format)
    loop cada 500 ms o más
        ENC-->>UC: porcentaje
        UC-->>BC: ConversionProgress
        BC-->>FG: event: progress
        FG-->>FC: ConversionProgress
        FC-->>B: event: progress
        B-->>U: Barra de progreso
    end
    UC->>TDS: delete(input)
    UC->>TS: register(output)
    TS-->>UC: token
    UC-->>BC: ConversionCompleted
    BC-->>FG: event: complete
    FG-->>FC: ConversionResult
    FC-->>B: event: complete
    B->>FC: GET /api/download/token
    FC->>BC: GET /audio/download/token
    BC->>TS: retrieve(token)
    TS-->>BC: ruta, el token se consume
    BC-->>FC: archivo en streaming
    FC-->>B: archivo en streaming
    Note over BC,TDS: El directorio temporal se borra al terminar el streaming
```

### 5. Secuencia: conversión directa

`POST /api/audio/convert` del backend devuelve el archivo en la misma respuesta, sin token.

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant Ctrl as AudioConverterController
    participant UC as ConvertAudioService
    participant TDS as TempDirectoryGateway
    participant ENC as AudioEncoder
    participant RDR as FileContentReader
    participant MAP as DownloadResponseMapper

    C->>Ctrl: POST /api/audio/convert?format=mp3
    Ctrl->>UC: convert(upload, format)
    UC->>UC: AudioFormat.from(format)
    Note over UC: INVALID_FORMAT (400) si no es soportado
    UC->>TDS: create()
    UC->>UC: Guarda la carga como input-nombre
    UC->>ENC: encode(input, output, format)
    ENC-->>UC: progreso, se descarta
    UC->>TDS: delete(input)
    UC->>RDR: readAndDelete(output, tempDir)
    UC-->>Ctrl: ConvertedAudio
    Ctrl->>MAP: toResponse(audio)
    MAP-->>Ctrl: 200 con Content-Disposition
    Ctrl-->>C: Archivo en streaming
    RDR->>TDS: deleteAsync(tempDir) al terminar, fallar o cancelar
```

### 6. Actividad: conversión

```mermaid
flowchart TD
    A([Solicitud con archivo y formato]) --> B{"AudioFormat.from<br/>¿formato soportado?"}
    B -- No --> E1["INVALID_FORMAT<br/>HTTP 400"]
    B -- Sí --> C["Crear directorio temporal"]
    C -->|Falla E/S| E3["FILE_PROCESSING_ERROR<br/>HTTP 500"]
    C --> D["Guardar la carga como input-nombre"]
    D -->|Falla| E3
    D --> F{"¿La entrada existe<br/>y es un archivo?"}
    F -- No --> E2["CONVERSION_FAILED<br/>HTTP 422"]
    F -- Sí --> G["Codificar con JAVE<br/>emitir progreso"]
    G -->|El cliente cancela| X["Abortar FFmpeg"]
    G -->|Falla el codificador| E2
    G -->|Argumento inválido| E3
    G --> H["Borrar input"]
    H --> I{"¿Endpoint?"}
    I -->|"/convert"| J["Responder el archivo<br/>y borrar el directorio al terminar"]
    I -->|"/convert/stream"| K["Registrar token<br/>emitir evento complete"]
    E1 --> Z([Fin])
    E2 --> L["Borrar directorio temporal"]
    E3 --> L
    X --> L
    L --> Z
    J --> Z
    K --> Z
```

### 7. Estados: archivos temporales y token de descarga

```mermaid
stateDiagram-v2
    [*] --> DirectorioCreado: create
    DirectorioCreado --> Convirtiendo: carga guardada
    Convirtiendo --> Fallida: error del codificador
    Convirtiendo --> Cancelada: el cliente se desconecta
    Convirtiendo --> ResultadoListo: conversión completada

    ResultadoListo --> Respondiendo: endpoint convert
    ResultadoListo --> TokenActivo: endpoint convert stream, register

    TokenActivo --> Respondiendo: download con token válido, se consume
    TokenActivo --> TokenCaducado: pasa download-ttl, 10 min
    TokenCaducado --> Eliminado: evictExpired o retrieve

    Respondiendo --> Eliminado: streaming termina, falla o se cancela
    Fallida --> Eliminado: deleteAsync
    Cancelada --> Eliminado: deleteAsync

    DirectorioCreado --> Eliminado: purgeStaleDirectories, sin actividad en temp-max-age
    Convirtiendo --> Eliminado: purgeStaleDirectories, reinicio o caída

    Eliminado --> [*]
```

### 8. Manejo de errores

```mermaid
flowchart LR
    subgraph BE["Backend: GlobalExceptionHandler"]
        direction TB
        X1["INVALID_FORMAT"] --> S400["400 Bad Request"]
        X2["CONVERSION_FAILED"] --> S422["422 Unprocessable Content"]
        X3["FILE_PROCESSING_ERROR<br/>incluye token inválido o usado"] --> S500["500 Internal Server Error"]
        X4["Cualquier otra excepción"] --> S500G["500 INTERNAL_ERROR<br/>mensaje genérico"]
    end

    subgraph FE["Frontend: ApiExceptionHandler y evento SSE error"]
        direction TB
        Y1["INVALID_FORMAT / SAME_FORMAT"] --> T400["400"]
        Y4["CONVERSION_FAILED, del backend"] --> T422["422"]
        Y5["Cualquier otro código"] --> T500["500"]
        Y2["BACKEND_UNAVAILABLE"] --> T502["502 Bad Gateway"]
        Y3["STREAM_INTERRUPTED / UNEXPECTED_RESPONSE"] --> TSSE["Evento SSE error<br/>o JSON antes de iniciar el flujo"]
    end

    BE -->|"JSON errorCode, message, timestamp"| FE
    FE -->|"JSON o evento error"| UI["Pantalla de error<br/>con el código recibido"]
```

El backend devuelve siempre `{"errorCode","message","timestamp"}`. El frontend traduce esas respuestas (`BackendErrorTranslator`) y las que ocurren cuando el flujo ya empezó se envían al navegador como evento SSE `error`, porque el estado HTTP ya no se puede cambiar.

### 9. Despliegue con Docker

```mermaid
flowchart TB
    User["Usuario<br/>navegador"]

    subgraph Host["Máquina anfitriona"]
        subgraph Net["Red audio-net, docker compose"]
            subgraph FEC["Contenedor audio-converter-frontend"]
                FEA["sw-audio-converter-frontend<br/>eclipse-temurin:21-jre<br/>usuario spring"]
            end
            subgraph BEC["Contenedor audio-converter-backend"]
                BEA["sw-audio-converter-backend<br/>eclipse-temurin:21-jre<br/>usuario spring"]
                VOL[("/home/spring/.audio-converter<br/>archivos temporales")]
            end
        end
    end

    User -->|"localhost:8889"| FEA
    FEA -->|"http://backend:8888/api"| BEA
    BEA --- VOL
    User -.->|"localhost:8888<br/>Swagger UI, opcional"| BEA
```

| Contenedor | Imagen | Puerto | Healthcheck |
|---|---|---|---|
| `audio-converter-backend` | `sw-audio-converter-backend` | `8888` | `/api/management/health` |
| `audio-converter-frontend` | `sw-audio-converter-frontend` | `8889` | `/management/health` |

El frontend arranca solo cuando el backend está `healthy` (`depends_on` con `condition: service_healthy`). Los archivos temporales viven dentro del contenedor del backend y se borran con él; para conservarlos, monte un volumen en `/home/spring/.audio-converter`.
