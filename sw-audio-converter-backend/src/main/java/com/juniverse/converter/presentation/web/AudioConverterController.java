package com.juniverse.converter.presentation.web;

import com.juniverse.converter.application.port.in.ConvertAudioUseCase;
import com.juniverse.converter.application.port.in.DownloadConvertedAudioUseCase;
import com.juniverse.converter.presentation.web.dto.ErrorResponseDTO;
import com.juniverse.converter.presentation.web.mapper.ConversionEventMapper;
import com.juniverse.converter.presentation.web.mapper.DownloadResponseMapper;
import com.juniverse.converter.presentation.web.upload.FilePartAudioUpload;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * @author ajuarez
 */
@Tag(name = "Audio Converter", description = "Conversión de archivos de audio entre formatos")
@RestController
@RequestMapping("/audio")
@RequiredArgsConstructor
public class AudioConverterController {
  private final ConvertAudioUseCase convertAudioUseCase;
  private final DownloadConvertedAudioUseCase downloadConvertedAudioUseCase;
  private final ConversionEventMapper conversionEventMapper;
  private final DownloadResponseMapper downloadResponseMapper;

  /**
   * Converts the uploaded audio file and returns the result as a direct download.
   *
   * @param filePart the audio file to convert
   * @param format the target format (mp3, wav, ogg, aac, flac or wma; case-insensitive)
   * @return the converted file as an octet stream, or an error mapped by the global handler
   */
  @Operation(
      summary = "Convertir archivo de audio",
      description =
          "Recibe un archivo de audio y lo convierte al formato indicado. Retorna el archivo convertido como descarga directa.")
  @ApiResponse(
      responseCode = "200",
      description = "Archivo convertido exitosamente",
      content =
          @Content(
              mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
              schema = @Schema(type = "string", format = "binary")))
  @ApiResponse(
      responseCode = "400",
      description = "Formato de salida no soportado",
      content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
  @ApiResponse(
      responseCode = "422",
      description = "Error durante la conversión del archivo",
      content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
  @ApiResponse(
      responseCode = "500",
      description = "Error interno del servidor",
      content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
  @PostMapping(value = "/convert", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public Mono<ResponseEntity<Flux<DataBuffer>>> convertAudio(
      @Parameter(description = "Archivo de audio a convertir", required = true) @RequestPart("file")
          FilePart filePart,
      @Parameter(
              description = "Formato de salida (mp3, wav, ogg, aac, flac, wma)",
              required = true,
              example = "mp3")
          @RequestParam("format")
          String format) {

    return convertAudioUseCase
        .convert(new FilePartAudioUpload(filePart), format)
        .map(downloadResponseMapper::toResponse);
  }

  /**
   * Converts the uploaded audio file and reports the progress as Server-Sent Events. Emits {@code
   * progress} events while encoding and a final {@code complete} event with the download token.
   *
   * @param filePart the audio file to convert
   * @param format the target format (mp3, wav, ogg, aac, flac or wma; case-insensitive)
   * @return the stream of progress and completion events
   */
  @Operation(
      summary = "Convertir audio con progreso en tiempo real (SSE)",
      description =
          "Convierte un archivo de audio emitiendo el progreso via Server-Sent Events. "
              + "Eventos: 'progress' con {progress: 0-100} durante la conversión, "
              + "'complete' con {filename, downloadToken} al finalizar. "
              + "Usar el downloadToken en GET /api/audio/download/{token} para obtener el archivo.")
  @ApiResponse(
      responseCode = "200",
      description = "Stream SSE iniciado",
      content =
          @Content(
              mediaType = MediaType.TEXT_EVENT_STREAM_VALUE,
              schema =
                  @Schema(
                      type = "string",
                      example =
                          "event:progress\ndata:{\"progress\":50}\n\nevent:complete\ndata:{\"filename\":\"audio.wav\",\"downloadToken\":\"uuid\"}\n\n")))
  @ApiResponse(
      responseCode = "400",
      description = "Formato de salida no soportado",
      content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
  @ApiResponse(
      responseCode = "422",
      description = "Error durante la conversión del archivo",
      content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
  @ApiResponse(
      responseCode = "500",
      description = "Error interno del servidor",
      content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
  @PostMapping(
      value = "/convert/stream",
      consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
      produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public Flux<ServerSentEvent<Map<String, Object>>> convertAudioWithProgress(
      @Parameter(description = "Archivo de audio a convertir", required = true) @RequestPart("file")
          FilePart filePart,
      @Parameter(
              description = "Formato de salida (mp3, wav, ogg, aac, flac, wma)",
              required = true,
              example = "wav")
          @RequestParam("format")
          String format) {

    return convertAudioUseCase
        .convertWithProgress(new FilePartAudioUpload(filePart), format)
        .map(conversionEventMapper::toServerSentEvent);
  }

  /**
   * Downloads a converted file using the single-use token received in the {@code complete} event.
   * The file is deleted from the server when the download ends.
   *
   * @param token the download token
   * @return the converted file as an octet stream, or an error if the token is invalid, expired or
   *     already used
   */
  @Operation(
      summary = "Descargar archivo convertido",
      description =
          "Descarga el archivo de audio convertido usando el token obtenido del evento 'complete' del stream SSE. "
              + "El token es de un solo uso y el archivo se elimina del servidor al terminar la descarga.")
  @ApiResponse(
      responseCode = "200",
      description = "Archivo de audio convertido",
      content =
          @Content(
              mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
              schema = @Schema(type = "string", format = "binary")))
  @ApiResponse(
      responseCode = "500",
      description = "Token inválido, expirado o ya utilizado",
      content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
  @GetMapping("/download/{token}")
  public Mono<ResponseEntity<Flux<DataBuffer>>> downloadConvertedFile(
      @Parameter(
              description = "Token de descarga recibido en el evento 'complete' del SSE",
              required = true)
          @PathVariable
          String token) {

    return downloadConvertedAudioUseCase.download(token).map(downloadResponseMapper::toResponse);
  }
}
