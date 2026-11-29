package ru.mephi.ozerov.learningplatform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetup;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import ru.mephi.ozerov.learningplatform.config.MailSettings;
import ru.mephi.ozerov.learningplatform.mail.EmailNotifier;
import ru.mephi.ozerov.learningplatform.mail.SmtpEmailSender;

@DisplayName("Отправка через SMTP")
class SmtpEmailSenderTest {

    @Test
    @DisplayName("JavaMailSender доставляет письмо на SMTP-сервер")
    void deliversThroughSmtp() throws Exception {
        GreenMail greenMail = new GreenMail(new ServerSetup(0, "127.0.0.1", ServerSetup.PROTOCOL_SMTP));
        greenMail.start();
        try {
            JavaMailSenderImpl sender = new JavaMailSenderImpl();
            sender.setHost("127.0.0.1");
            sender.setPort(greenMail.getSmtp().getPort());
            MailSettings settings = new MailSettings(true, false, "noreply@test.local");

            new SmtpEmailSender(sender, settings).send("student@test.local", "Новое задание", "Текст письма");

            MimeMessage[] messages = greenMail.getReceivedMessages();
            assertThat(messages).hasSize(1);
            assertThat(messages[0].getAllRecipients()[0].toString()).isEqualTo("student@test.local");
            assertThat(messages[0].getSubject()).isEqualTo("Новое задание");
        } finally {
            greenMail.stop();
        }
    }

    @Test
    @DisplayName("сбой SMTP не выбрасывается наружу: учебная операция уже сохранена")
    void smtpFailureDoesNotPropagate() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        doThrow(new MailSendException("smtp down")).when(mailSender).send(any(SimpleMailMessage.class));
        SmtpEmailSender smtp = new SmtpEmailSender(mailSender, new MailSettings(true, false, "noreply@test.local"));

        @SuppressWarnings("unchecked")
        ObjectProvider<SmtpEmailSender> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(smtp);

        EmailNotifier notifier = new EmailNotifier(new MailSettings(true, true, "noreply@test.local"), provider);
        notifier.send("student@test.local", "Оценка", "80 из 100");

        assertThat(notifier.captured()).hasSize(1);
    }
}
