package org.afonso.teamsync.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class BrevoEmailService {

    private final RestClient restClient = RestClient.builder().baseUrl("https://api.brevo.com/v3").build();

    @Value("${brevo.api-key:}")
    private String apiKey;

    @Value("${brevo.sender-email:}")
    private String senderEmail;

    @Value("${brevo.sender-name:TeamSync}")
    private String senderName;

    public void sendVerificationEmail(String recipientEmail, String recipientName, String verificationLink) {
        if (apiKey.isBlank() || senderEmail.isBlank()) {
            throw new IllegalStateException("Brevo is not configured. Set BREVO_API_KEY and BREVO_SENDER_EMAIL.");
        }
        String html = "<p>Hello " + escapeHtml(recipientName) + ",</p>"
                + "<p>Verify your TeamSync account by clicking the link below. The link expires in 24 hours.</p>"
                + "<p><a href=\"" + verificationLink + "\">Verify my email</a></p>"
                + "<p>If you did not create this account, you can ignore this email.</p>";
        restClient.post().uri("/smtp/email").header("api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "sender", Map.of("name", senderName, "email", senderEmail),
                        "to", List.of(Map.of("email", recipientEmail, "name", recipientName)),
                        "subject", "Verify your TeamSync email",
                        "htmlContent", html))
                .retrieve().toBodilessEntity();
    }

    private String escapeHtml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
