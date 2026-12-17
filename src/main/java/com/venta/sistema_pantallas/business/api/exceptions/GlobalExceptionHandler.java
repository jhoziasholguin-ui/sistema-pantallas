package com.venta.sistema_pantallas.business.api.exceptions;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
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
            AuditoriaNoEncontradaException.class,
            ModeloNoEncontradoException.class,
            RecursoNoEncontradoException.class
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
            AuditoriaEstadoInvalidoException.class,
            ConflictoNegocioException.class
    })
    public ResponseEntity<ApiErrorDto> manejarConflicto(
            RuntimeException ex, HttpServletRequest request) {
        return construirRespuesta(HttpStatus.CONFLICT, ex.getMessage(), request, null);
    }

    @ExceptionHandler(
            AccessDeniedException.class
    )
    public ResponseEntity<ApiErrorDto> manejarAccesoDenegado(
            AccessDeniedException ex, HttpServletRequest request) {
        return construirRespuesta(HttpStatus.FORBIDDEN, "No tiene permisos para esta operación", request, null);
    }
    @ExceptionHandler(
            BadCredentialsException.class
    )
    public ResponseEntity<ApiErrorDto> manejarCredencialesInvalidas(
            BadCredentialsException ex, HttpServletRequest request) {
        return construirRespuesta(HttpStatus.UNAUTHORIZED, "Credenciales inválidas", request, null);
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiErrorDto> manejarUsuarioInactivo(
            DisabledException ex, HttpServletRequest request) {
        return construirRespuesta(HttpStatus.FORBIDDEN, "El usuario se encuentra inactivo", request, null);
    }

    @ExceptionHandler(
            DataIntegrityViolationException.class
    )
    public ResponseEntity<ApiErrorDto> manejarViolacionRestriccionDatos(
            DataIntegrityViolationException ex, HttpServletRequest request) {
        return construirRespuesta(HttpStatus.CONFLICT, "La operación viola una restricción de datos (registro duplicado o en uso)", request, null);
    }

    // ---------- 400: la petición está mal hecha ----------
    @ExceptionHandler({
            ProductoRepetidoException.class,
            IllegalArgumentException.class,
            ReglaNegocioException.class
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