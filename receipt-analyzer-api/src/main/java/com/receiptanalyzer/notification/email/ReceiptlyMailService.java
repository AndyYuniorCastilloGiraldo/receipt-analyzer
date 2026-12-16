package com.receiptanalyzer.notification.email;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Pattern;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;

@Service
public class ReceiptlyMailService {

    private static final Pattern TEMPLATE_PLACEHOLDER = Pattern.compile("\\{\\{[A-Z_]+}}");

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String mailUsername;
    private final String mailPassword;
    private final String mailFrom;
    private final URI publicBaseUri;
    private final boolean productionProfile;

    public ReceiptlyMailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${spring.mail.username:}") String mailUsername,
            @Value("${spring.mail.password:}") String mailPassword,
            @Value("${app.mail.from:}") String mailFrom,
            @Value("${app.public-url:http://localhost:4200}") String publicUrl,
            @Value("${spring.profiles.active:}") String activeProfiles) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailUsername = mailUsername;
        this.mailPassword = mailPassword;
        this.mailFrom = mailFrom;
        this.publicBaseUri = parsePublicBaseUri(publicUrl);
        this.productionProfile = java.util.Arrays.stream(activeProfiles.split(","))
                .map(String::trim)
                .anyMatch("prod"::equals);

        if (productionProfile && !"https".equalsIgnoreCase(publicBaseUri.getScheme())) {
            throw new IllegalArgumentException("APP_PUBLIC_URL must use HTTPS in the production profile.");
        }
    }

    public void sendVerificationEmail(
            String recipient,
            String recipientName,
            String verificationPath,
            String token) {
        String actionUrl = createActionUrl(verificationPath, token);
        send(
                recipient,
                "Confirma tu correo para Receiptly",
                "verification.html",
                Map.of(
                        "RECIPIENT_NAME", safeName(recipientName),
                        "ACTION_URL", actionUrl,
                        "PUBLIC_URL", publicBaseUri.toString()));
    }

    public void sendPasswordRecoveryEmail(
            String recipient,
            String recipientName,
            String recoveryPath,
            String token) {
        String actionUrl = createActionUrl(recoveryPath, token);
        send(
                recipient,
                "Recupera el acceso a tu cuenta Receiptly",
                "password-recovery.html",
                Map.of(
                        "RECIPIENT_NAME", safeName(recipientName),
                        "ACTION_URL", actionUrl,
                        "PUBLIC_URL", publicBaseUri.toString()));
    }

    public void sendPasswordChangedConfirmation(String recipient, String recipientName) {
        send(
                recipient,
                "Se cambió la contraseña de tu cuenta Receiptly",
                "password-changed.html",
                Map.of(
                        "RECIPIENT_NAME", safeName(recipientName),
                        "PUBLIC_URL", publicBaseUri.toString()));
    }

    public void sendSecurityNotice(String recipient, String recipientName, String securityEvent) {
        if (securityEvent == null || securityEvent.isBlank()) {
            throw new IllegalArgumentException("A security event description is required.");
        }
        send(
                recipient,
                "Aviso de seguridad en tu cuenta Receiptly",
                "security-notice.html",
                Map.of(
                        "RECIPIENT_NAME", safeName(recipientName),
                        "SECURITY_EVENT", securityEvent.trim(),
                        "PUBLIC_URL", publicBaseUri.toString()));
    }

    public String createActionUrl(String relativePath, String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("An email action token is required.");
        }
        if (relativePath == null
                || !relativePath.startsWith("/")
                || relativePath.startsWith("//")
                || relativePath.contains("\\")
                || relativePath.contains("..")) {
            throw new IllegalArgumentException("Email action paths must be local absolute paths.");
        }

        URI pathUri = URI.create(relativePath);
        if (pathUri.isAbsolute()
                || pathUri.getRawAuthority() != null
                || pathUri.getRawQuery() != null
                || pathUri.getRawFragment() != null) {
            throw new IllegalArgumentException(
                    "Email action paths must not include an origin, query, or fragment.");
        }

        return publicBaseUri + relativePath + "?token="
                + URLEncoder.encode(token, StandardCharsets.UTF_8);
    }

    private void send(
            String recipient,
            String subject,
            String templateName,
            Map<String, String> values) {
        ensureSmtpConfigured();
        try {
            JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
            if (mailSender == null) {
                throw new IllegalStateException(
                        "Gmail SMTP is unavailable. Configure MAIL_HOST and MAIL_PORT.");
            }
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    true,
                    StandardCharsets.UTF_8.name());
            helper.setFrom(parseAddress(mailFrom));
            helper.setTo(parseAddress(recipient));
            helper.setSubject(subject);
            helper.setText(plainText(subject, values), renderTemplate(templateName, values));
            mailSender.send(message);
        } catch (MessagingException exception) {
            throw new IllegalStateException("Receiptly email could not be composed.", exception);
        }
    }

    private void ensureSmtpConfigured() {
        if (mailUsername.isBlank() || mailPassword.isBlank() || mailFrom.isBlank()) {
            throw new IllegalStateException(
                    "Gmail SMTP is not configured. Set MAIL_USERNAME, MAIL_PASSWORD, and MAIL_FROM.");
        }
    }

    private InternetAddress parseAddress(String address) throws MessagingException {
        InternetAddress parsed = new InternetAddress(address, true);
        parsed.validate();
        return parsed;
    }

    private String renderTemplate(String templateName, Map<String, String> values) {
        String template;
        try (var inputStream = new ClassPathResource("templates/email/" + templateName).getInputStream()) {
            template = StreamUtils.copyToString(inputStream, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException("Receiptly email template could not be loaded.", exception);
        }

        for (Map.Entry<String, String> value : values.entrySet()) {
            template = template.replace(
                    "{{" + value.getKey() + "}}",
                    escapeHtml(value.getValue()));
        }
        if (TEMPLATE_PLACEHOLDER.matcher(template).find()) {
            throw new IllegalStateException("Receiptly email template contains an unresolved placeholder.");
        }
        return template;
    }

    private String plainText(String subject, Map<String, String> values) {
        StringBuilder text = new StringBuilder(subject)
                .append("\n\nHola ")
                .append(safeName(values.get("RECIPIENT_NAME")))
                .append(",\n\n");
        if (values.containsKey("ACTION_URL")) {
            text.append("Continúa desde este enlace:\n")
                    .append(values.get("ACTION_URL"))
                    .append("\n\n");
        }
        if (values.containsKey("SECURITY_EVENT")) {
            text.append(values.get("SECURITY_EVENT")).append("\n\n");
        }
        text.append("Ingresa a Receiptly: ")
                .append(values.get("PUBLIC_URL"))
                .append("\n\nSi no reconoces esta actividad, revisa la seguridad de tu cuenta.");
        return text.toString();
    }

    private String safeName(String name) {
        return name == null || name.isBlank() ? "allí" : name.trim();
    }

    private String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private URI parsePublicBaseUri(String publicUrl) {
        URI uri = URI.create(publicUrl);
        String scheme = uri.getScheme();
        if (scheme == null
                || (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme))
                || uri.getHost() == null
                || uri.getUserInfo() != null
                || (uri.getPath() != null && !uri.getPath().isEmpty() && !"/".equals(uri.getPath()))
                || uri.getRawQuery() != null
                || uri.getRawFragment() != null) {
            throw new IllegalArgumentException("APP_PUBLIC_URL must be an HTTP(S) origin without a path or credentials.");
        }
        return URI.create(scheme.toLowerCase() + "://" + uri.getRawAuthority());
    }
}
