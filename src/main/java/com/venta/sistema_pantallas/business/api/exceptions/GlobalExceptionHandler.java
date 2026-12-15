package com.venta.sistema_pantallas.business.api.exceptions;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ---------- 404: algo que se busca no existe ----------
    @ExceptionHandler({
            ProductoPantallaNoEncontradoException.class,
            ClienteNoEncontradoException.class,
            ProveedorNoEncontradoException.class,
            IngresoNoEncontradoException.class,
            ServicioInstalacionNoEncontradoException.class,
            CompatibilidadNoEncontradaException.class,
<<<<<<< Updated upstream
            AuditoriaNoEncontradaException.class,
            ModeloNoEncontradoException.class
=======
            AuditoriaNoEncontradaException.class
>>>>>>> Stashed changes
    })
    public ResponseEntity<ApiErrorDto> manejarNoEncontrado(
            RuntimeException ex, HttpServletRequest request) {
        return construirRespuesta(HttpStatus.NOT_FOUND, ex.getMessage(), request, null);
    }

    // ---------- 409: choca con algo que ya existe o con el estado actual ----------
    @ExceptionHandler({
            SkuDuplicadoException.class,
            DniRucDuplicadoException.class,
            RazonSocialDuplicadaException.class,
            DocumentoDuplicadoException.class,
            StockInsuficienteException.class,
            CompatibilidadDuplicadaException.class,
            RucDuplicadoException.class,
            ProveedorInactivoException.class,
            AuditoriaEstadoInvalidoException.class
    })
    public ResponseEntity<ApiErrorDto> manejarConflicto(
            RuntimeException ex, HttpServletRequest request) {
        return construirRespuesta(HttpStatus.CONFLICT, ex.getMessage(), request, null);
    }

    // ---------- 400: la petición está mal hecha ----------
    @ExceptionHandler({
            ProductoRepetidoException.class,
            IllegalArgumentException.class
    })
    public ResponseEntity<ApiErrorDto> manejarSolicitudInvalida(
            RuntimeException ex, HttpServletRequest request) {
        return construirRespuesta(HttpStatus.BAD_REQUEST, ex.getMessage(), request, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorDto> manejarValidaciones(
            MethodArgumentNotValidException ex, HttpServletRequest request) {

        Map<String, String> detalles = new HashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            detalles.put(fieldError.getField(), fieldError.getDefaultMessage());
        }

        return construirRespuesta(HttpStatus.BAD_REQUEST,
                "Los datos enviados no son válidos", request, detalles);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorDto> manejarJsonInvalido(
            HttpMessageNotReadableException ex, HttpServletRequest request) {
        return construirRespuesta(HttpStatus.BAD_REQUEST,
                "El JSON contiene datos inválidos o tiene un formato incorrecto", request, null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorDto> manejarTipoInvalido(
            MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        return construirRespuesta(HttpStatus.BAD_REQUEST,
                "El parámetro '" + ex.getName() + "' tiene un valor inválido", request, null);
    }

    // ---------- 500: lo que nadie esperaba ----------
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorDto> manejarErrorGeneral(
            Exception ex, HttpServletRequest request) {
        log.error("Error inesperado en {}", request.getRequestURI(), ex);
        return construirRespuesta(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error interno en el servidor", request, null);
    }

    // ---------- Ayudante: único lugar donde se arma el error ----------
    private ResponseEntity<ApiErrorDto> construirRespuesta(
            HttpStatus status, String mensaje,
            HttpServletRequest request, Map<String, String> detalles) {

        ApiErrorDto error = new ApiErrorDto(
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                mensaje,
                request.getRequestURI(),
                detalles
        );

        return ResponseEntity.status(status).body(error);
    }
}