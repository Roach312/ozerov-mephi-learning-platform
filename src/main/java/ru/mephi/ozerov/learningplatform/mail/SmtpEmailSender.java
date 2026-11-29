package ru.mephi.ozerov.learningplatform.mail;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import ru.mephi.ozerov.learningplatform.config.MailSettings;

@Component
@ConditionalOnBean(JavaMailSender.class)
@RequiredArgsConstructor
public class SmtpEmailSender {

    private final JavaMailSender mailSender;
    private final MailSettings settings;

    public void send(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(settings.from());
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
    }
}
