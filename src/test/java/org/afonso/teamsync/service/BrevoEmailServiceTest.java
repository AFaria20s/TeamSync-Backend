package org.afonso.teamsync.service;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.*;

class BrevoEmailServiceTest {

    @Test
    void refusesToSendWhenConfigurationIsMissing() {
        var service = new BrevoEmailService();
        ReflectionTestUtils.setField(service, "apiKey", "");
        ReflectionTestUtils.setField(service, "senderEmail", "");
        assertThatThrownBy(() -> service.sendVerificationEmail("to@example.com", "Name", "https://site/verify"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Brevo is not configured");
    }

    @Test
    void missingSenderEmailAlsoPreventsNetworkCall() {
        var service = new BrevoEmailService();
        ReflectionTestUtils.setField(service, "apiKey", "key");
        ReflectionTestUtils.setField(service, "senderEmail", "");
        assertThatThrownBy(() -> service.sendVerificationEmail("to@example.com", "Name", "https://site/verify"))
                .isInstanceOf(IllegalStateException.class);
    }
}
