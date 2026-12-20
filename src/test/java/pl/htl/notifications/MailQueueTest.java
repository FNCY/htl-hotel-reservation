package pl.htl.notifications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import pl.htl.common.HtlProperties;
import pl.htl.offer.RoomCategory;
import pl.htl.reservations.ReservationNotice;
import pl.htl.support.MutableClock;

/**
 * US08, kryterium 3: przy niedostępnym SMTP pierwsza próba i 3 ponowienia co 5 minut.
 */
class MailQueueTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2027-01-10T08:00:00Z"), ZoneId.of("UTC"));
    private final JavaMailSender sender = mock(JavaMailSender.class);
    private final MailQueue queue = new MailQueue(sender, clock, new HtlProperties("Europe/Warsaw", null, null,
            new HtlProperties.Mail("rezerwacje@htl.example", 3, 5), null));

    @Test
    void sendsQueuedMessage() {
        queue.enqueue("jan@example.com", "Temat", "Treść");
        queue.sendDue();

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(captor.capture());
        assertThat(captor.getValue().getTo()).containsExactly("jan@example.com");
        assertThat(captor.getValue().getFrom()).isEqualTo("rezerwacje@htl.example");
        assertThat(queue.pendingCount()).isZero();
    }

    @Test
    void retriesThreeTimesEveryFiveMinutesThenGivesUp() {
        doThrow(new MailSendException("SMTP niedostępny")).when(sender).send(any(SimpleMailMessage.class));
        queue.enqueue("jan@example.com", "Temat", "Treść");

        queue.sendDue();
        verify(sender, times(1)).send(any(SimpleMailMessage.class));

        clock.advance(Duration.ofMinutes(4));
        queue.sendDue();
        verify(sender, times(1)).send(any(SimpleMailMessage.class));

        for (int retry = 1; retry <= 3; retry++) {
            clock.advance(Duration.ofMinutes(5));
            queue.sendDue();
            verify(sender, times(1 + retry)).send(any(SimpleMailMessage.class));
        }
        assertThat(queue.pendingCount()).isZero();

        clock.advance(Duration.ofMinutes(5));
        queue.sendDue();
        verify(sender, times(4)).send(any(SimpleMailMessage.class));
    }

    @Test
    void confirmationContainsRequiredDetails() {
        ReservationNotice notice = new ReservationNotice(ReservationNotice.Type.POTWIERDZENIE, "jan@example.com",
                "HTL-2027-00001", "104", RoomCategory.DWUOSOBOWY, LocalDate.of(2027, 1, 17),
                LocalDate.of(2027, 1, 20), new BigDecimal("900.00"),
                ZonedDateTime.of(2027, 1, 15, 14, 0, 0, 0, ZoneId.of("Europe/Warsaw")));

        String body = ReservationMailListener.body(notice);

        assertThat(ReservationMailListener.subject(notice)).isEqualTo("Potwierdzenie rezerwacji HTL-2027-00001");
        assertThat(body).contains("HTL-2027-00001", "104", "DWUOSOBOWY", "17.01.2027", "20.01.2027",
                "900.00 PLN", "Bezpłatne anulowanie: do 15.01.2027 14:00");
    }
}
