package ru.mephi.ozerov.learningplatform.mail;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import ru.mephi.ozerov.learningplatform.config.MailSettings;

/**
 * Письма уходят через SMTP, только если {@code app.mail.enabled=true}.
 * Ошибка доставки не откатывает учебную операцию: к этому моменту транзакция уже зафиксирована.
 * {@code app.mail.capture=true} сохраняет копии в памяти — так интеграционные тесты проверяют текст.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailNotifier {

    private final MailSettings settings;
    private final ObjectProvider<SmtpEmailSender> smtp;
    private final List<SentEmail> captured = new CopyOnWriteArrayList<>();

    public void send(String to, String subject, String body) {
        if (settings.capture()) {
            captured.add(new SentEmail(to, subject, body));
        }
        if (!settings.enabled()) {
            log.info("Письмо не отправлено (app.mail.enabled=false): to={} subject={}", to, subject);
            return;
        }
        SmtpEmailSender sender = smtp.getIfAvailable();
        if (sender == null) {
            log.error("SMTP не настроен (задайте spring.mail.host), письмо для {} не отправлено", to);
            return;
        }
        try {
            sender.send(to, subject, body);
            log.info("Письмо отправлено: to={} subject={}", to, subject);
        } catch (RuntimeException ex) {
            log.error("Не удалось отправить письмо to={} subject={}", to, subject, ex);
        }
    }

    public List<SentEmail> captured() {
        return List.copyOf(captured);
    }

    public void clear() {
        captured.clear();
    }
}
