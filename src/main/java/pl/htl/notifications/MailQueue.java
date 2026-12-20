package pl.htl.notifications;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pl.htl.common.HtlProperties;

/**
 * Kolejka wiadomości e-mail z ponawianiem (US08, kryterium 3): po nieudanej próbie system ponawia wysyłkę
 * 3 razy co 5 minut, a po ostatniej porażce zapisuje błąd w dzienniku aplikacji.
 * Kolejka działa w pamięci: wiadomości oczekujące giną przy restarcie (ograniczenie MVP).
 */
@Component
public class MailQueue {

    private static final Logger LOG = LoggerFactory.getLogger(MailQueue.class);

    private final JavaMailSender sender;
    private final Clock clock;
    private final HtlProperties.Mail settings;
    private final List<PendingMail> pending = new ArrayList<>();

    /**
     * Tworzy kolejkę.
     *
     * @param sender klient SMTP
     * @param clock zegar
     * @param properties parametry aplikacji
     */
    public MailQueue(JavaMailSender sender, Clock clock, HtlProperties properties) {
        this.sender = sender;
        this.clock = clock;
        this.settings = properties.mail();
    }

    /**
     * Dodaje wiadomość do wysłania przy najbliższym przebiegu.
     *
     * @param to adresat
     * @param subject temat
     * @param body treść
     */
    public synchronized void enqueue(String to, String subject, String body) {
        pending.add(new PendingMail(to, subject, body, 0, clock.instant()));
    }

    /**
     * Wysyła wiadomości, których termin minął. Przebieg co 10 sekund mieści się w limicie 60 sekund z US08.
     */
    @Scheduled(fixedDelayString = "${htl.mail.poll-interval-ms:10000}")
    public void sendDue() {
        for (PendingMail mail : takeDue(clock.instant())) {
            attempt(mail);
        }
    }

    /**
     * Liczba wiadomości oczekujących.
     *
     * @return liczba wiadomości
     */
    public synchronized int pendingCount() {
        return pending.size();
    }

    private synchronized List<PendingMail> takeDue(Instant now) {
        List<PendingMail> due = pending.stream().filter(m -> !m.nextAttemptAt().isAfter(now)).toList();
        pending.removeAll(due);
        return due;
    }

    private void attempt(PendingMail mail) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(settings.from());
            message.setTo(mail.to());
            message.setSubject(mail.subject());
            message.setText(mail.body());
            sender.send(message);
        } catch (MailException ex) {
            handleFailure(mail, ex);
        }
    }

    private void handleFailure(PendingMail mail, MailException ex) {
        int failures = mail.failures() + 1;
        if (failures > settings.maxRetries()) {
            LOG.error("Nie wysłano wiadomości \"{}\" po {} próbach: {}", mail.subject(), failures, ex.getMessage());
            return;
        }
        Instant next = clock.instant().plus(Duration.ofMinutes(settings.retryDelayMinutes()));
        LOG.warn("Wysyłka \"{}\" nieudana (próba {}), ponowienie o {}", mail.subject(), failures, next);
        synchronized (this) {
            pending.add(new PendingMail(mail.to(), mail.subject(), mail.body(), failures, next));
        }
    }

    private record PendingMail(String to, String subject, String body, int failures, Instant nextAttemptAt) {
    }
}
