package co.labahia.api.config;

import co.labahia.api.domain.exception.RecursoDuplicadoException;
import co.labahia.api.domain.exception.RecursoNoEncontradoException;
import co.labahia.api.domain.exception.ReglaNegocioException;
import co.labahia.api.domain.exception.StockInsuficienteException;
import co.labahia.api.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Traduce las excepciones a respuestas JSON con un formato único. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RecursoNoEncontradoException.class)
    ResponseEntity<ErrorResponse> noEncontrado(RuntimeException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage(), req, List.of());
    }

    @ExceptionHandler({RecursoDuplicadoException.class, StockInsuficienteException.class})
    ResponseEntity<ErrorResponse> conflicto(RuntimeException ex, HttpServletRequest req) {
        return error(HttpStatus.CONFLICT, ex.getMessage(), req, List.of());
    }

    @ExceptionHandler(ReglaNegocioException.class)
    ResponseEntity<ErrorResponse> reglaNegocio(RuntimeException ex, HttpServletRequest req) {
        return error(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage(), req, List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorResponse> validacion(MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<String> detalles = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage()).toList();
        return error(HttpStatus.BAD_REQUEST, "Datos de entrada inválidos.", req, detalles);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<ErrorResponse> jsonInvalido(Exception ex, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, "El JSON o un parámetro no tiene el formato esperado.", req, List.of());
    }

    private static ResponseEntity<ErrorResponse> error(HttpStatus status, String mensaje, HttpServletRequest req,
                                                       List<String> detalles) {
        return ResponseEntity.status(status).body(new ErrorResponse(status.value(), status.name(), mensaje,
                req.getRequestURI(), OffsetDateTime.now(), detalles));
    }
}
