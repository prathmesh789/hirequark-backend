package com.hirequark.backend.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final URI BREVO_ENDPOINT = URI.create("https://api.brevo.com/v3/smtp/email");

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final HttpClient httpClient;
    private final String brevoApiKey;
    private final String brevoSenderEmail;
    private final String brevoSenderName;
    private final boolean mailEnabled;
    private final String smtpFromEmail;

    public EmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${hirequark.brevo.api-key:}") String brevoApiKey,
            @Value("${hirequark.brevo.sender-email:}") String brevoSenderEmail,
            @Value("${hirequark.brevo.sender-name:HireQuark}") String brevoSenderName,
            @Value("${hirequark.mail.enabled:false}") boolean mailEnabled,
            @Value("${spring.mail.username:}") String smtpFromEmail) {
        this.mailSenderProvider = mailSenderProvider;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.brevoApiKey = brevoApiKey == null ? "" : brevoApiKey.trim();
        this.brevoSenderEmail = brevoSenderEmail == null ? "" : brevoSenderEmail.trim();
        this.brevoSenderName = (brevoSenderName == null || brevoSenderName.isBlank()) ? "HireQuark" : brevoSenderName.trim();
        this.mailEnabled = mailEnabled;
        this.smtpFromEmail = smtpFromEmail == null ? "" : smtpFromEmail.trim();
    }

    /**
     * Sends a 6-digit 2FA OTP email via Brevo HTTPS API (preferred on free cloud hosts where SMTP ports are blocked)
     * or via SMTP when configured. Returns true if an external email was delivered, false if console/demo fallback was used.
     */
    public boolean sendOtpEmail(String toEmail, String fullName, String otpCode, String purpose) {
        String subject = "HireQuark — Your 6-Digit Verification Code (" + purpose + ")";

        if (!brevoApiKey.isBlank() && !brevoSenderEmail.isBlank()) {
            if (sendViaBrevoApi(toEmail, fullName, otpCode, purpose, subject)) {
                return true;
            }
            log.warn("[HireQuark Mail] Brevo API delivery failed for {}; falling back to console log.", toEmail);
        }

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailEnabled && mailSender != null && !smtpFromEmail.isBlank()) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(smtpFromEmail);
                message.setTo(toEmail);
                message.setSubject(subject);
                message.setText(buildPlainTextBody(fullName, otpCode, purpose));
                mailSender.send(message);
                log.info("[HireQuark Mail] Sent 2FA OTP via SMTP to {} ({})", toEmail, purpose);
                return true;
            } catch (Exception ex) {
                log.error("[HireQuark Mail] SMTP send failed for {}: {}", toEmail, ex.getMessage());
            }
        }

        // Dev / demo fallback when no external mail provider is configured
        log.info("==============================================================");
        log.info("[HireQuark 2FA OTP - CONSOLE FALLBACK] Purpose : {}", purpose);
        log.info("[HireQuark 2FA OTP - CONSOLE FALLBACK] To      : {}", toEmail);
        log.info("[HireQuark 2FA OTP - CONSOLE FALLBACK] OTP Code: {}", otpCode);
        log.info("[HireQuark 2FA OTP - CONSOLE FALLBACK] Expires : 5 minutes");
        log.info("==============================================================");
        return false;
    }

    private boolean sendViaBrevoApi(String toEmail, String fullName, String otpCode, String purpose, String subject) {
        String safeName = (fullName == null || fullName.isBlank()) ? "User" : fullName;
        String htmlBody = "<div style=\"font-family:system-ui,-apple-system,Segoe UI,sans-serif;max-width:480px;margin:0 auto;padding:24px;color:#0f172a;\">"
                + "<h2 style=\"color:#2563eb;margin-top:0;\">HireQuark Verification Code</h2>"
                + "<p>Hello " + escapeHtml(safeName) + ",</p>"
                + "<p>Your 6-digit 2FA verification code for <strong>" + escapeHtml(purpose) + "</strong> is:</p>"
                + "<div style=\"font-size:28px;font-weight:700;letter-spacing:6px;background:#f8fafc;border:1px solid #cbd5e1;border-radius:8px;padding:14px 20px;text-align:center;margin:16px 0;\">"
                + escapeHtml(otpCode)
                + "</div>"
                + "<p style=\"color:#475569;font-size:14px;\">This code expires in 5 minutes. If you did not request this, you can safely ignore this email.</p>"
                + "<p style=\"color:#475569;font-size:13px;\">— HireQuark Security Team</p>"
                + "</div>";

        String payload = "{"
                + "\"sender\":{\"name\":" + jsonString(brevoSenderName) + ",\"email\":" + jsonString(brevoSenderEmail) + "},"
                + "\"to\":[{\"email\":" + jsonString(toEmail) + ",\"name\":" + jsonString(safeName) + "}],"
                + "\"subject\":" + jsonString(subject) + ","
                + "\"htmlContent\":" + jsonString(htmlBody) + ","
                + "\"textContent\":" + jsonString(buildPlainTextBody(safeName, otpCode, purpose))
                + "}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(BREVO_ENDPOINT)
                .timeout(Duration.ofSeconds(15))
                .header("accept", "application/json")
                .header("content-type", "application/json")
                .header("api-key", brevoApiKey)
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info("[HireQuark Mail] Sent 2FA OTP via Brevo HTTPS API to {} ({})", toEmail, purpose);
                return true;
            }
            log.error("[HireQuark Mail] Brevo API returned HTTP {}: {}", response.statusCode(), response.body());
            return false;
        } catch (Exception ex) {
            log.error("[HireQuark Mail] Brevo API error for {}: {}", toEmail, ex.getMessage());
            return false;
        }
    }

    private String buildPlainTextBody(String fullName, String otpCode, String purpose) {
        return "Hello " + fullName + ",\n\n"
                + "Your HireQuark 6-digit 2FA verification code for " + purpose + " is:\n\n"
                + "    " + otpCode + "\n\n"
                + "This code expires in 5 minutes. If you did not request this, please ignore this email.\n\n"
                + "— HireQuark Security Team";
    }

    private String jsonString(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(value.length() + 16);
        sb.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    private String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
