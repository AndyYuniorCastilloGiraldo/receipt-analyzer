package com.receiptanalyzer.notification.email;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Properties;

import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

class ReceiptlyMailServiceTest {

    private JavaMailSender mailSender;
    private ObjectProvider<JavaMailSender> mailSenderProvider;
    private MimeMessage message;
    private ReceiptlyMailService mailService;

    @BeforeEach
    void setUp() {
        mailSender = mock(JavaMailSender.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        mailSenderProvider = provider;
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);
        mailService = new ReceiptlyMailService(
                mailSenderProvider,
                "receiptly@example.com",
                "configured",
                "Receiptly <receiptly@example.com>",
                "https://receiptly.example",
                "prod");
    }

    @Test
    void sendsVerificationEmailUsingConfiguredPublicOriginAndEscapesHtml() throws Exception {
        assertEquals(
                "https://receiptly.example/auth/verify?token=token%2Bvalue",
                mailService.createActionUrl("/auth/verify", "token+value"));

        mailService.sendVerificationEmail(
                "client@example.com",
                "<Cliente>",
                "/auth/verify",
                "token+value");

        assertEquals("Confirma tu correo para Receiptly", message.getSubject());
        assertEquals(
                "client@example.com",
                ((InternetAddress) message.getRecipients(Message.RecipientType.TO)[0]).getAddress());
        String content = readHtmlContent(message);
        assertTrue(
                content.contains("https://receiptly.example/auth/verify?token=token%2Bvalue"),
                "The configured public origin and encoded token must appear in the message.");
        assertTrue(content.contains("&lt;Cliente&gt;"));
        verify(mailSender).send(message);
    }

    @Test
    void rendersPasswordRecoveryAndPasswordChangeTemplates() throws Exception {
        mailService.sendPasswordRecoveryEmail(
                "client@example.com",
                "Receipt Client",
                "/auth/recover",
                "single-use-token");
        assertEquals("Recupera el acceso a tu cuenta Receiptly", message.getSubject());
        assertTrue(readHtmlContent(message).contains("Recuperar acceso"));

        message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);
        mailService.sendPasswordChangedConfirmation("client@example.com", "Receipt Client");

        assertEquals("Se cambió la contraseña de tu cuenta Receiptly", message.getSubject());
        assertTrue(readHtmlContent(message).contains("Tu contraseña fue actualizada"));
    }

    @Test
    void escapesSecurityNoticeContentBeforeRendering() throws Exception {
        mailService.sendSecurityNotice(
                "client@example.com",
                "Receipt Client",
                "<img src=x onerror=alert(1)>");

        String content = readHtmlContent(message);
        assertTrue(
                content.contains("&lt;img src=x onerror=alert(1)&gt;"),
                "Security event markup must be escaped in the message.");
        assertTrue(
                !content.contains("<img src=x onerror=alert(1)>"),
                "Security event markup must not become executable HTML.");
    }

    @Test
    void rejectsExternalAndMalformedActionPaths() {
        assertThrows(
                IllegalArgumentException.class,
                () -> mailService.createActionUrl("//attacker.example/path", "token"));
        assertThrows(
                IllegalArgumentException.class,
                () -> mailService.createActionUrl("https://attacker.example/path", "token"));
        assertThrows(
                IllegalArgumentException.class,
                () -> mailService.createActionUrl("/auth/verify?next=https://attacker.example", "token"));
    }

    @Test
    void requiresHttpsPublicOriginInProduction() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ReceiptlyMailService(
                        mailSenderProvider,
                        "receiptly@example.com",
                        "configured",
                        "Receiptly <receiptly@example.com>",
                        "http://receiptly.example",
                        "prod"));
    }

    @Test
    void refusesToSendWhenSmtpCredentialsAreNotConfigured() {
        ReceiptlyMailService unconfigured = new ReceiptlyMailService(
                mailSenderProvider,
                "",
                "",
                "",
                "http://localhost:4200",
                "local");

        assertThrows(
                IllegalStateException.class,
                () -> unconfigured.sendPasswordChangedConfirmation(
                        "client@example.com",
                        "Receipt Client"));
        verify(mailSender, never()).send(message);
    }

    private String readHtmlContent(MimeMessage message) throws Exception {
        message.saveChanges();
        return readHtmlContent((Part) message);
    }

    private String readHtmlContent(Part part) throws Exception {
        Object content = part.getContent();
        if (content instanceof Multipart multipart) {
            StringBuilder result = new StringBuilder();
            for (int index = 0; index < multipart.getCount(); index++) {
                result.append(readHtmlContent(multipart.getBodyPart(index)));
            }
            return result.toString();
        }
        return part.isMimeType("text/html") ? content.toString() : "";
    }
}
