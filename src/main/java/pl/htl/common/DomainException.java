package pl.htl.common;

import org.springframework.http.HttpStatus;

/**
 * Wyjątek domenowy z przypisanym kodem HTTP. GlobalExceptionHandler zamienia go na odpowiedź JSON.
 */
public class DomainException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final HttpStatus status;

    /**
     * Tworzy wyjątek.
     *
     * @param status kod HTTP odpowiedzi
     * @param message komunikat dla użytkownika
     */
    public DomainException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    /**
     * Kod HTTP odpowiedzi.
     *
     * @return kod HTTP
     */
    public HttpStatus getStatus() {
        return status;
    }

    /**
     * 400: błędne dane wejściowe.
     *
     * @param message komunikat
     * @return wyjątek
     */
    public static DomainException badRequest(String message) {
        return new DomainException(HttpStatus.BAD_REQUEST, message);
    }

    /**
     * 401: nieprawidłowe dane logowania.
     *
     * @param message komunikat
     * @return wyjątek
     */
    public static DomainException unauthorized(String message) {
        return new DomainException(HttpStatus.UNAUTHORIZED, message);
    }

    /**
     * 404: zasób nie istnieje.
     *
     * @param message komunikat
     * @return wyjątek
     */
    public static DomainException notFound(String message) {
        return new DomainException(HttpStatus.NOT_FOUND, message);
    }

    /**
     * 409: konflikt z istniejącymi danymi.
     *
     * @param message komunikat
     * @return wyjątek
     */
    public static DomainException conflict(String message) {
        return new DomainException(HttpStatus.CONFLICT, message);
    }

    /**
     * 422: operacja niedozwolona przez regułę biznesową.
     *
     * @param message komunikat
     * @return wyjątek
     */
    public static DomainException rule(String message) {
        return new DomainException(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }

    /**
     * 423: konto czasowo zablokowane.
     *
     * @param message komunikat
     * @return wyjątek
     */
    public static DomainException locked(String message) {
        return new DomainException(HttpStatus.LOCKED, message);
    }
}
