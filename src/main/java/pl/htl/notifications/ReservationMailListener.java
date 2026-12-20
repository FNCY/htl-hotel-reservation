package pl.htl.notifications;

import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import pl.htl.reservations.ReservationNotice;

/**
 * Po zatwierdzeniu transakcji przygotowuje wiadomość dla klienta (US08, US11). Wycofana transakcja
 * nie wysyła wiadomości.
 */
@Component
public class ReservationMailListener {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final MailQueue queue;

    /**
     * Tworzy odbiorcę zdarzeń.
     *
     * @param queue kolejka wiadomości
     */
    public ReservationMailListener(MailQueue queue) {
        this.queue = queue;
    }

    /**
     * Dodaje wiadomość do kolejki.
     *
     * @param notice zdarzenie rezerwacji
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ReservationNotice notice) {
        queue.enqueue(notice.email(), subject(notice), body(notice));
    }

    static String subject(ReservationNotice n) {
        return switch (n.type()) {
            case POTWIERDZENIE -> "Potwierdzenie rezerwacji " + n.number();
            case ANULOWANIE -> "Anulowanie rezerwacji " + n.number();
        };
    }

    static String body(ReservationNotice n) {
        String header = n.type() == ReservationNotice.Type.POTWIERDZENIE
                ? "Dziękujemy za rezerwację."
                : "Rezerwacja została anulowana. Termin wrócił do oferty hotelu.";
        return header + "\n\n"
                + "Numer rezerwacji: " + n.number() + "\n"
                + "Pokój: " + n.roomNumber() + " (" + n.category() + ")\n"
                + "Przyjazd: " + DATE.format(n.checkIn()) + ", od godz. 14:00\n"
                + "Wyjazd: " + DATE.format(n.checkOut()) + "\n"
                + "Kwota pobytu: " + n.total().toPlainString() + " PLN, płatna w recepcji\n"
                + "Bezpłatne anulowanie: do " + DATE_TIME.format(n.freeCancellationUntil())
                + " (czas polski). Później anulowanie tylko przez recepcję.\n";
    }
}
