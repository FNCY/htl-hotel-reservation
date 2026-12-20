package pl.htl.common;

import java.util.List;

/**
 * Jednolity format odpowiedzi błędu API.
 *
 * @param status kod HTTP
 * @param message komunikat dla użytkownika
 * @param fields nazwy pól, które nie przeszły walidacji
 */
public record ApiError(int status, String message, List<String> fields) {

    /**
     * Kopiuje listę pól, aby rekord był niezmienny.
     */
    public ApiError {
        fields = List.copyOf(fields);
    }
}
