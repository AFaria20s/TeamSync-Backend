package org.afonso.teamsync.service;

import org.afonso.teamsync.dto.RegisterRequest;
import org.afonso.teamsync.dto.RegisterResponse;
import org.afonso.teamsync.entity.Manager;
import org.afonso.teamsync.entity.Team;
import org.afonso.teamsync.repository.ManagerRepository;
import org.afonso.teamsync.repository.TeamRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private TeamRepository teamRepo;
    @Mock private ManagerRepository managerRepo;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private EmailVerificationSender emailVerificationSender;
    @InjectMocks private AuthService authService;

    @Test
    void registerShouldCreateUnverifiedManagerAndSendANonPersistedToken() throws Exception {
        RegisterRequest request = request("Ana Silva", " ANA@Example.COM ", "plain-password", "Team One");
        when(managerRepo.existsByEmail("ana@example.com")).thenReturn(false);
        when(teamRepo.save(any(Team.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(managerRepo.save(any(Manager.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(passwordEncoder.encode("plain-password")).thenReturn("encoded-password");

        RegisterResponse response = authService.register(request);

        ArgumentCaptor<Manager> managerCaptor = ArgumentCaptor.forClass(Manager.class);
        ArgumentCaptor<String> tokenCaptor = ArgumentCaptor.forClass(String.class);
        verify(managerRepo).save(managerCaptor.capture());
        verify(emailVerificationSender).sendVerificationEmail(
                org.mockito.ArgumentMatchers.eq("ana@example.com"),
                org.mockito.ArgumentMatchers.eq("Ana Silva"), tokenCaptor.capture());

        Manager savedManager = managerCaptor.getValue();
        String rawToken = tokenCaptor.getValue();
        assertThat(savedManager.isEmailVerified()).isFalse();
        assertThat(savedManager.getVerificationTokenHash()).isEqualTo(sha256(rawToken));
        assertThat(savedManager.getVerificationTokenHash()).isNotEqualTo(rawToken);
        assertThat(savedManager.getVerificationTokenExpiresAt()).isAfter(Instant.now());
        assertThat(savedManager.getPasswordHash()).isEqualTo("encoded-password");
        assertThat(response.getMessage()).contains("Check your email");
    }

    @Test
    void verifyEmailShouldEnableManagerAndDiscardToken() throws Exception {
        String rawToken = "verification-token";
        Manager manager = new Manager();
        manager.setEmailVerified(false);
        manager.setVerificationTokenHash(sha256(rawToken));
        manager.setVerificationTokenExpiresAt(Instant.now().plusSeconds(60));
        when(managerRepo.findByVerificationTokenHash(sha256(rawToken))).thenReturn(Optional.of(manager));

        authService.verifyEmail(rawToken);

        assertThat(manager.isEmailVerified()).isTrue();
        assertThat(manager.getVerificationTokenHash()).isNull();
        assertThat(manager.getVerificationTokenExpiresAt()).isNull();
        verify(managerRepo).save(manager);
    }

    @Test
    void verifyEmailShouldRejectExpiredToken() throws Exception {
        String rawToken = "expired-token";
        Manager manager = new Manager();
        manager.setVerificationTokenExpiresAt(Instant.now().minusSeconds(1));
        when(managerRepo.findByVerificationTokenHash(sha256(rawToken))).thenReturn(Optional.of(manager));

        assertThatThrownBy(() -> authService.verifyEmail(rawToken))
                .isInstanceOf(EmailVerificationException.class);

        verify(managerRepo, never()).save(any(Manager.class));
    }

    @Test
    void resendShouldNotRevealUnknownEmailOrSendMessage() {
        when(managerRepo.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        authService.resendVerificationEmail("unknown@example.com");

        verifyNoInteractions(emailVerificationSender);
    }

    @Test
    void registerShouldRejectDuplicateEmailBeforeCreatingAnyEntities() {
        when(managerRepo.existsByEmail("existing@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request("Ana", "existing@example.com", "password", "Team")))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Email already in use");

        verify(teamRepo, never()).save(any(Team.class));
        verifyNoInteractions(emailVerificationSender);
    }

    private String sha256(String value) throws Exception {
        return java.util.HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    }

    private RegisterRequest request(String managerName, String email, String password, String teamName) {
        RegisterRequest request = new RegisterRequest();
        request.setManagerName(managerName);
        request.setEmail(email);
        request.setPassword(password);
        request.setTeamName(teamName);
        return request;
    }
}
