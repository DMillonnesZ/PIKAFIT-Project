package com.pikafit.usuario.shared.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Convierte cualquier error en una respuesta con el formato único (ErrorResponse). Nunca expone detalles técnicos:
 * lo inesperado responde un mensaje genérico y el detalle queda en el registro del servidor.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger REGISTRO = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String GENERAL = "general";

    private final Clock reloj;

    public GlobalExceptionHandler(Clock reloj) {
        this.reloj = reloj;
    }

    @ExceptionHandler(NegocioException.class)
    ResponseEntity<ErrorResponse> negocio(NegocioException error, HttpServletRequest peticion) {
        return responder(error.getEstado(), error.getCodigo(), error.getMessage(), peticion, error.getErrores());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorResponse> cuerpoInvalido(MethodArgumentNotValidException error, HttpServletRequest peticion) {
        Map<String, List<String>> errores = new LinkedHashMap<>();
        for (FieldError campo : error.getBindingResult().getFieldErrors()) {
            agregar(errores, aSnakeCase(campo.getField()), campo.getDefaultMessage());
        }
        error.getBindingResult().getGlobalErrors()
                .forEach(global -> agregar(errores, GENERAL, global.getDefaultMessage()));
        return datosInvalidos(peticion, errores);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ResponseEntity<ErrorResponse> parametrosInvalidos(HandlerMethodValidationException error,
                                                      HttpServletRequest peticion) {
        Map<String, List<String>> errores = new LinkedHashMap<>();
        error.getParameterValidationResults().forEach(resultado -> {
            String nombre = resultado.getMethodParameter().getParameterName();
            resultado.getResolvableErrors().forEach(detalle -> agregar(
                    errores, nombre == null ? GENERAL : aSnakeCase(nombre), detalle.getDefaultMessage()));
        });
        return datosInvalidos(peticion, errores);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<ErrorResponse> parametroFaltante(MissingServletRequestParameterException error,
                                                    HttpServletRequest peticion) {
        return datosInvalidos(peticion, Map.of(error.getParameterName(), List.of("Este dato es obligatorio.")));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    ResponseEntity<ErrorResponse> archivoFaltante(MissingServletRequestPartException error,
                                                  HttpServletRequest peticion) {
        return datosInvalidos(peticion, Map.of(error.getRequestPartName(), List.of("Adjunta el archivo.")));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ErrorResponse> tipoIncorrecto(MethodArgumentTypeMismatchException error,
                                                 HttpServletRequest peticion) {
        return datosInvalidos(peticion, Map.of(aSnakeCase(error.getName()), List.of("El valor no es válido.")));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorResponse> cuerpoIlegible(HttpMessageNotReadableException error, HttpServletRequest peticion) {
        return responder(HttpStatus.BAD_REQUEST, "PETICION_INVALIDA", Mensajes.PETICION_INVALIDA, peticion, Map.of());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ErrorResponse> tipoDeContenido(HttpMediaTypeNotSupportedException error,
                                                  HttpServletRequest peticion) {
        return responder(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "PETICION_INVALIDA", Mensajes.PETICION_INVALIDA,
                peticion, Map.of());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ErrorResponse> metodo(HttpRequestMethodNotSupportedException error, HttpServletRequest peticion) {
        return responder(HttpStatus.METHOD_NOT_ALLOWED, "METODO_NO_PERMITIDO", Mensajes.METODO_NO_PERMITIDO,
                peticion, Map.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ErrorResponse> rutaInexistente(NoResourceFoundException error, HttpServletRequest peticion) {
        return responder(HttpStatus.NOT_FOUND, "NO_ENCONTRADO", Mensajes.NO_ENCONTRADO, peticion, Map.of());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ErrorResponse> archivoGrande(MaxUploadSizeExceededException error, HttpServletRequest peticion) {
        return responder(HttpStatus.PAYLOAD_TOO_LARGE, "ARCHIVO_MUY_GRANDE", Mensajes.ARCHIVO_MUY_GRANDE,
                peticion, Map.of());
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ErrorResponse> sinSesion(AuthenticationException error, HttpServletRequest peticion) {
        return responder(HttpStatus.UNAUTHORIZED, "NO_AUTENTICADO", Mensajes.NO_AUTENTICADO, peticion, Map.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ErrorResponse> sinPermiso(AccessDeniedException error, HttpServletRequest peticion) {
        return responder(HttpStatus.FORBIDDEN, "SIN_PERMISO", Mensajes.SIN_PERMISO, peticion, Map.of());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponse> inesperado(Exception error, HttpServletRequest peticion) {
        REGISTRO.error("Error no controlado en {} {}", peticion.getMethod(), peticion.getRequestURI(), error);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, "ERROR_INTERNO", Mensajes.ERROR_INTERNO, peticion, Map.of());
    }

    private ResponseEntity<ErrorResponse> datosInvalidos(HttpServletRequest peticion,
                                                         Map<String, List<String>> errores) {
        return responder(HttpStatus.BAD_REQUEST, "DATOS_INVALIDOS", Mensajes.DATOS_INVALIDOS, peticion, errores);
    }

    private ResponseEntity<ErrorResponse> responder(HttpStatus estado, String codigo, String mensaje,
                                                    HttpServletRequest peticion, Map<String, List<String>> errores) {
        ErrorResponse cuerpo = new ErrorResponse(
                Instant.now(reloj).truncatedTo(ChronoUnit.SECONDS).toString(),
                estado.value(),
                estado.getReasonPhrase(),
                mensaje,
                peticion.getRequestURI(),
                codigo,
                errores);
        return ResponseEntity.status(estado).body(cuerpo);
    }

    private static void agregar(Map<String, List<String>> errores, String campo, String mensaje) {
        errores.computeIfAbsent(campo, clave -> new ArrayList<>()).add(mensaje);
    }

    /** Los errores usan el mismo nombre de campo que el JSON (fechaFin → fecha_fin). */
    static String aSnakeCase(String nombre) {
        return nombre.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
    }
}
