# SW Audio Converter Frontend

Portal web para convertir archivos de audio entre MP3, WAV, OGG, AAC, FLAC y WMA con seguimiento de progreso en tiempo real. Es el cliente de la API [`sw-audio-converter-backend`](../sw-audio-converter-backend) y sigue el diseño de las imágenes de la carpeta [`img`](../img).

Está construido con **Spring Boot WebFlux** (reactivo, sobre Netty) y **Thymeleaf**, igual que el backend en su modelo de ejecución.

## Tecnologías

| Tecnología | Versión |
|---|---|
| Java | 21 |
| Spring Boot (WebFlux, WebClient, Actuator) | 4.2.0 |
| Thymeleaf | con Spring Boot |
| JavaScript (módulos ES, sin dependencias) | — |
| Maven | 3.8 o superior |
| Spotless (Google Java Format) | 2.43.0 |

## Cómo funciona

El navegador **nunca** habla con la API; solo lo hace este servidor, por lo que no se necesita CORS. El servidor no guarda estado ni archivos: el archivo fluye del navegador a la API.

```
Navegador ──POST /api/convert (multipart)──► frontend ──POST /audio/convert/stream──► backend
Navegador ◄── SSE: progress / complete / error ◄──────── frontend ◄──── SSE ──────── backend
Navegador ──GET /api/download/{token}──► frontend ──GET /audio/download/{token}──► backend
```

1. El usuario suelta o elige un archivo y un formato; el JavaScript valida extensión y tamaño.
2. `fetch` envía el archivo a `POST /api/convert?format=mp3`. El servidor lo reenvía a la API **en streaming** con `WebClient` y devuelve los eventos SSE `progress`, `complete` o `error`.
3. El navegador lee el flujo (con `fetch` + `ReadableStream`, porque `EventSource` solo admite `GET`) y dibuja la barra de progreso.
4. Con el evento `complete`, el navegador inicia la descarga desde `GET /api/download/{token}`, que el servidor transmite sin cargar el archivo en memoria.
5. Al cancelar, el navegador aborta la petición; la cancelación se propaga hasta la API, que detiene FFmpeg y borra sus archivos temporales.

Pantallas: inicio, archivo y formato seleccionados, progreso, completado y error (con el código devuelto por la API). El diseño es responsivo (ver `img/06-movil.png`).

### Endpoints del servidor

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/` | Página del conversor |
| `POST` | `/api/convert?format=` | Convierte (`multipart/form-data`, parte `file`) y emite SSE |
| `GET` | `/api/download/{token}?filename=` | Descarga el resultado (token de un solo uso) |
| `GET` | `/management/health` | Estado de salud (igual que el backend) |

Los errores previos al inicio del flujo se devuelven como JSON `{"errorCode","message"}` con su estado HTTP (`400` formato inválido, `502` API no disponible...). Los errores posteriores llegan como evento SSE `error`.

## Arquitectura

Arquitectura limpia: las dependencias apuntan siempre hacia el dominio.

```
src/main/java/com/juniverse/audioconverter/
├── domain/                  # Modelo y reglas, sin lógica de framework
│   ├── model/               # AudioFormat, AudioSource, ConversionEvent (sellado), ConversionProgress, ConversionResult
│   └── exception/           # ConversionException, ErrorCodes
├── application/             # Casos de uso
│   ├── port/in/             # ConvertAudioUseCase, DownloadConvertedAudioUseCase
│   ├── port/out/            # AudioConversionGateway, ConvertedAudioGateway
│   └── service/             # Implementación de los casos de uso
├── infrastructure/          # Adaptadores
│   ├── backend/             # WebClient hacia la API, parser de payloads, traductor de errores
│   └── config/              # Propiedades y WebClient
└── presentation/web/        # ConversionApiController, ConverterPageController, ConversionEventMapper,
                             # ApiExceptionHandler, FileNames y los DTO (ProgressResponse, CompleteResponse, ErrorResponse)

src/main/resources/
├── templates/index.html     # Página Thymeleaf
├── static/css/              # Estilos
├── static/js/               # Módulos: sse-reader, converter-api, converter-view, audio-converter
└── messages.properties      # Textos en español
```

Regla de dependencia: `domain` no depende de nada; `application` solo depende de `domain` y define los puertos (`port/in` los que ofrece, `port/out` los que necesita); `infrastructure` y `presentation` dependen de `application`, nunca al revés. Los servicios reciben sus gateways por constructor como interfaces, por lo que el transporte (hoy `WebClient`) se puede cambiar sin tocar los casos de uso.

El backend sigue la misma estructura (véase su [README](../sw-audio-converter-backend/README.md)). Los diagramas UML de ambos proyectos —componentes, clases, secuencia, actividad, estados, errores y despliegue— están en la sección **[Diagramas](../README.md#diagramas)** del README de la raíz.

Principios aplicados: SOLID (cada clase tiene una sola responsabilidad y se depende de interfaces), sin clases anidadas, todas con modificador de acceso explícito, y código, nombres y comentarios en inglés.

## Requisitos previos

- Java 21 y Maven 3.8+
- La API `sw-audio-converter-backend` en ejecución (por defecto en `http://localhost:8888/api`)

> **Tamaño de archivos:** el backend ya permite cargas de hasta 1 GB por parte (`spring.webflux.multipart.max-disk-usage-per-part=1GB` en su `application.properties`), así que el límite efectivo es el de este portal (`audio-converter.upload.max-file-size`, 200 MB por defecto).

## Ejecutar

```bash
mvn spring-boot:run
```

Abra **http://localhost:8889**.

### Compilar

```bash
mvn clean package
java -jar target/sw-audio-converter-frontend-1.0.0.jar
```

### Pruebas

```bash
mvn test
```

Cubren `AudioFormat` (`AudioFormatTest`), el caso de uso de conversión (`ConvertAudioServiceTest`), el parser de la API, incluidos los errores enmarcados como SSE (`BackendPayloadParserTest`), y los endpoints con `WebTestClient` (`ConversionApiControllerTest`).

### Formato del código

El proyecto usa [Spotless](https://github.com/diffplug/spotless) con Google Java Format. `mvn verify` falla si el código no está formateado; para formatearlo:

```bash
mvn spotless:apply
```

## Configuración

Se define en `application.properties` y se puede reemplazar con variables de entorno.

| Propiedad | Variable de entorno | Valor por defecto |
|---|---|---|
| `server.port` | `SERVER_PORT` | `8889` |
| `audio-converter.backend.base-url` | `AUDIO_CONVERTER_BACKEND_BASE_URL` | `http://localhost:8888/api` |
| `audio-converter.backend.connect-timeout` | `AUDIO_CONVERTER_BACKEND_CONNECT_TIMEOUT` | `5s` |
| `audio-converter.upload.max-file-size` | `AUDIO_CONVERTER_UPLOAD_MAX_FILE_SIZE` | `200MB` |
| `audio-converter.upload.allowed-extensions` | `AUDIO_CONVERTER_UPLOAD_ALLOWED_EXTENSIONS` | `mp3,wav,ogg,aac,flac,wma,m4a,opus` |

Salud de la aplicación: `GET /management/health` (`management.endpoints.web.base-path=/management`, igual que el backend, que la sirve en `/api/management/health`).

## Docker

```bash
docker build -t sw-audio-converter-frontend .
docker run -d --name audio-converter-frontend -p 8889:8889 \
  -e AUDIO_CONVERTER_BACKEND_BASE_URL=http://host.docker.internal:8888/api \
  sw-audio-converter-frontend
```

El `Dockerfile` tiene dos etapas: compilación con `maven:3.9-eclipse-temurin-21` y ejecución con `eclipse-temurin:21-jre`, con un usuario sin privilegios (`spring`), `HEALTHCHECK` sobre `/management/health` (mismos intervalos que el backend) y el puerto 8889 expuesto.

| Variable | Qué hace | Valor por defecto |
|---|---|---|
| `AUDIO_CONVERTER_BACKEND_BASE_URL` | URL de la API | `http://host.docker.internal:8888/api` |
| `JAVA_OPTS` | Opciones de la JVM | `-XX:MaxRAMPercentage=75` |
| `TZ` | Zona horaria | `America/Mexico_City` |

**Frontend y backend en contenedores:** use el `docker-compose.yml` de la [raíz del repositorio](../README.md), que los conecta en la misma red.

En Linux, para usar `host.docker.internal` agregue `--add-host=host.docker.internal:host-gateway`.
