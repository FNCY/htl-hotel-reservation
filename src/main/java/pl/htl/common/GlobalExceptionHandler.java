package pl.htl.common;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Zamienia wyjątki na odpowiedzi JSON z właściwym kodem HTTP. Nie ujawnia stack trace ani szczegółów bazy.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Wyjątki domenowe.
     *
     * @param ex wyjątek
     * @return odpowiedź z kodem wyjątku
     */
    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ApiError> handleDomain(DomainException ex) {
        ApiError body = new ApiError(ex.getStatus().value(), ex.getMessage(), List.of());
        return ResponseEntity.status(ex.getStatus()).body(body);
    }

    /**
     * Naruszenie ograniczenia bazy, np. dwa równoległe zapisy tego samego numeru pokoju.
     * Zwraca 409 zamiast 500 i nie ujawnia treści błędu bazy.
     *
     * @param ex wyjątek
     * @return odpowiedź 409
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleConstraint(DataIntegrityViolationException ex) {
        LOG.warn("Naruszenie ograniczenia bazy danych");
        ApiError body = new ApiError(HttpStatus.CONFLICT.value(), "Dane kolidują z istniejącym rekordem", List.of());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    /**
     * Błędy walidacji DTO: podświetlenie wymaganych pól (US07).
     *
     * @param ex wyjątek walidacji
     * @return odpowiedź 400 z listą pól
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
        List<String> fields = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField())
                .distinct()
                .sorted()
                .toList();
        ApiError body = new ApiError(HttpStatus.BAD_REQUEST.value(), "Niepoprawne dane formularza", fields);
        return ResponseEntity.badRequest().body(body);
    }

    /**
     * Brakujące lub nieczytelne parametry żądania.
     *
     * @param ex wyjątek
     * @return odpowiedź 400
     */
    @ExceptionHandler({
        HttpMessageNotReadableException.class,
        MissingServletRequestParameterException.class,
        MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ApiError> handleBadInput(Exception ex) {
        LOG.debug("Niepoprawne żądanie: {}", ex.getClass().getSimpleName());
        ApiError body = new ApiError(HttpStatus.BAD_REQUEST.value(), "Niepoprawne żądanie", List.of());
        return ResponseEntity.badRequest().body(body);
    }
}
