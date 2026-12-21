package org.afonso.teamsync.service;

import lombok.RequiredArgsConstructor;
import org.afonso.teamsync.config.BrevoProperties;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BrevoEmailVerificationSender implements EmailVerificationSender {
    private final BrevoProperties properties;

    @Override
    public void sendVerificationEmail(String recipient, String managerName, String token) {
        if (!StringUtils.hasText(properties.getApiKey()) || !StringUtils.hasText(properties.getSenderEmail())) {
            throw new EmailDeliveryException("Email verification is not configured. Set BREVO_API_KEY and BREVO_SENDER_EMAIL.");
        }

        String verificationUrl = UriComponentsBuilder.fromUriString(properties.getFrontendUrl())
                .path("/verify-email")
                .queryParam("token", token)
                .build()
                .encode()
                .toUriString();

        String safeName = managerName == null || managerName.isBlank() ? "there" : managerName;
        String html = """
                <!doctype html>
                <html><body style=\"font-family:Arial,sans-serif;color:#111318;line-height:1.5\">
                <h1>Confirm your TeamSync email</h1>
                <p>Hello %s,</p>
                <p>Confirm your email address to activate your TeamSync account.</p>
                <p><a href=\"%s\" style=\"display:inline-block;padding:12px 20px;background:#2d5bff;color:#ffffff;text-decoration:none;border-radius:6px\">Verify email</a></p>
                <p>This link expires in 24 hours. If you did not create this account, you can ignore this email.</p>
                </body></html>
                """.formatted(escapeHtml(safeName), verificationUrl);

        Map<String, Object> payload = Map.of(
                "sender", Map.of("name", properties.getSenderName(), "email", properties.getSenderEmail()),
                "to", List.of(Map.of("email", recipient, "name", safeName)),
                "subject", "Confirm your TeamSync email",
                "htmlContent", html,
                "textContent", "Confirm your TeamSync email: " + verificationUrl + " (expires in 24 hours)."
        );

        try {
            RestClient.builder().baseUrl("https://api.brevo.com/v3").build()
                    .post()
                    .uri("/smtp/email")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("api-key", properties.getApiKey())
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            throw new EmailDeliveryException("We could not send the verification email. Please try again later.", exception);
        }
    }

    private String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
