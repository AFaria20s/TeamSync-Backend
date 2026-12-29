package org.afonso.teamsync.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class JwtServiceTest {
    private JwtService service;
    private UserDetails user;
    @BeforeEach
    void setup() {
        service = new JwtService();
        ReflectionTestUtils.setField(service, "secret", "a-strong-test-secret-that-is-at-least-thirty-two-bytes-long");
        ReflectionTestUtils.setField(service, "expiration", 60000L);
        user = User.withUsername("manager@example.com").password("hash").authorities("ROLE_MANAGER").build();
    }

    @Test
    void generatesTokenAndExtractsUsername() {
        var token = service.generateToken(user);
        assertThat(service.extractUsername(token)).isEqualTo("manager@example.com");
        assertThat(service.isTokenValid(token, user)).isTrue();
    }

    @Test
    void includesExtraClaimsAndRejectsOtherUser() {
        var token = service.generateToken(Map.of("team", "demo"), user);
        assertThat(service.isTokenValid(token, User.withUsername("other@example.com").password("x").authorities("ROLE_MANAGER").build())).isFalse();
        assertThat(service.isTokenValid(token, user)).isTrue();
    }

    @Test
    void extractsTeamIdClaim() {
        var teamId = java.util.UUID.randomUUID();
        var token = service.generateToken(Map.of("team_id", teamId.toString()), user);

        assertThat(service.extractTeamId(token)).isEqualTo(teamId);
        assertThat(service.extractTeamId(service.generateToken(user))).isNull();
    }
}
