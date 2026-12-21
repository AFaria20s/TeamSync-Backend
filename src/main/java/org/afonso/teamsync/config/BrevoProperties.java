package org.afonso.teamsync.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "brevo")
public class BrevoProperties {
    private String apiKey;
    private String senderEmail;
    private String senderName = "TeamSync";
    private String frontendUrl = "http://localhost:5173";
}
