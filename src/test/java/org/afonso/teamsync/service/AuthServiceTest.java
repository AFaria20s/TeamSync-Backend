package org.afonso.teamsync.service;

import org.afonso.teamsync.dto.RegisterRequest;
import org.afonso.teamsync.dto.RegisterResponse;
import org.afonso.teamsync.entity.Manager;
import org.afonso.teamsync.entity.Team;
import org.afonso.teamsync.repository.ManagerRepository;
import org.afonso.teamsync.repository.TeamRepository;
import org.springframework.test.util.ReflectionTestUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private TeamRepository teamRepo;

    @Mock
    private ManagerRepository managerRepo;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private BrevoEmailService emailService;

    @InjectMocks
    private AuthService authService;

    @org.junit.jupiter.api.BeforeEach
    void setFrontendUrl() {
        ReflectionTestUtils.setField(authService, "frontendUrl", "http://localhost:5173");
    }

    @Test
    void registerShouldCreateUnverifiedManagerAndSendVerificationEmail() {
        RegisterRequest request = request("Ana Silva", "ana@example.com", "plain-password", "Team One");
        when(managerRepo.existsByEmail("ana@example.com")).thenReturn(false);
        when(teamRepo.save(any(Team.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(managerRepo.save(any(Manager.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(passwordEncoder.encode("plain-password")).thenReturn("encoded-password");
        RegisterResponse response = authService.register(request);

        ArgumentCaptor<Team> teamCaptor = ArgumentCaptor.forClass(Team.class);
        ArgumentCaptor<Manager> managerCaptor = ArgumentCaptor.forClass(Manager.class);
        verify(teamRepo).save(teamCaptor.capture());
        verify(managerRepo).save(managerCaptor.capture());

        Team savedTeam = teamCaptor.getValue();
        Manager savedManager = managerCaptor.getValue();
        assertThat(savedTeam.getName()).isEqualTo("Team One");
        assertThat(savedManager.getName()).isEqualTo("Ana Silva");
        assertThat(savedManager.getEmail()).isEqualTo("ana@example.com");
        assertThat(savedManager.getPasswordHash()).isEqualTo("encoded-password");
        assertThat(savedManager.getTeam()).isSameAs(savedTeam);
        assertThat(savedManager.isEmailVerified()).isFalse();
        assertThat(savedManager.getEmailVerificationToken()).isNotBlank();
        assertThat(response.getMessage()).contains("Check your email");
        verify(passwordEncoder).encode("plain-password");
        verify(emailService).sendVerificationEmail(
                org.mockito.ArgumentMatchers.eq("ana@example.com"),
                org.mockito.ArgumentMatchers.eq("Ana Silva"),
                org.mockito.ArgumentMatchers.contains("/verify-email?token="));
    }

    @Test
    void registerShouldRejectDuplicateEmailBeforeCreatingAnyEntities() {
        RegisterRequest request = request("Ana Silva", "existing@example.com", "plain-password", "Team One");
        when(managerRepo.existsByEmail("existing@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Email already in use");

        verify(teamRepo, never()).save(any(Team.class));
        verify(managerRepo, never()).save(any(Manager.class));
        verifyNoInteractions(passwordEncoder, emailService);
    }

    @Test
    void registerShouldRejectNullRequestBeforeCallingDependencies() {
        assertThatThrownBy(() -> authService.register(null))
                .isInstanceOf(NullPointerException.class);

        verifyNoInteractions(teamRepo, managerRepo, passwordEncoder, emailService);
    }

    @Test
    void registerShouldStopWhenTeamCannotBeSaved() {
        RegisterRequest request = request("Ana Silva", "ana@example.com", "plain-password", "Team One");
        RuntimeException persistenceFailure = new RuntimeException("team persistence failed");
        when(managerRepo.existsByEmail("ana@example.com")).thenReturn(false);
        when(teamRepo.save(any(Team.class))).thenThrow(persistenceFailure);

        assertThatThrownBy(() -> authService.register(request))
                .isSameAs(persistenceFailure);

        verify(teamRepo).save(any(Team.class));
        verify(managerRepo, never()).save(any(Manager.class));
        verifyNoInteractions(passwordEncoder, emailService);
    }

    @Test
    void registerShouldStopBeforeSavingManagerWhenPasswordEncodingFails() {
        RegisterRequest request = request("Ana Silva", "ana@example.com", "plain-password", "Team One");
        RuntimeException encodingFailure = new RuntimeException("password encoding failed");
        when(managerRepo.existsByEmail("ana@example.com")).thenReturn(false);
        when(teamRepo.save(any(Team.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(passwordEncoder.encode("plain-password")).thenThrow(encodingFailure);

        assertThatThrownBy(() -> authService.register(request))
                .isSameAs(encodingFailure);

        verify(teamRepo).save(any(Team.class));
        verify(passwordEncoder).encode("plain-password");
        verify(managerRepo, never()).save(any(Manager.class));
        verifyNoInteractions(emailService);
    }

    @Test
    void registerShouldPassNullEmailToDuplicateCheckAndPreserveRequestValues() {
        RegisterRequest request = request("Ana Silva", null, "plain-password", "Team One");
        when(managerRepo.existsByEmail(null)).thenReturn(false);
        when(teamRepo.save(any(Team.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(managerRepo.save(any(Manager.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(passwordEncoder.encode("plain-password")).thenReturn("encoded-password");

        RegisterResponse response = authService.register(request);

        ArgumentCaptor<Manager> managerCaptor = ArgumentCaptor.forClass(Manager.class);
        verify(managerRepo).existsByEmail(null);
        verify(managerRepo).save(managerCaptor.capture());
        assertThat(managerCaptor.getValue().getEmail()).isNull();
        assertThat(response.getMessage()).contains("Check your email");
    }

    @Test
    void verifyEmailMarksManagerVerifiedAndClearsTokenAndExpiry() {
        Manager manager = new Manager();
        manager.setEmailVerificationExpiresAt(java.time.Instant.now().plusSeconds(3600));
        manager.setEmailVerificationToken("token");
        when(managerRepo.findByEmailVerificationToken("token")).thenReturn(java.util.Optional.of(manager));
        when(managerRepo.save(manager)).thenReturn(manager);

        authService.verifyEmail("token");

        assertThat(manager.isEmailVerified()).isTrue();
        assertThat(manager.getEmailVerificationToken()).isNull();
        assertThat(manager.getEmailVerificationExpiresAt()).isNull();
        verify(managerRepo).save(manager);
    }

    @Test
    void verifyEmailRejectsUnknownAndExpiredTokens() {
        when(managerRepo.findByEmailVerificationToken("missing")).thenReturn(java.util.Optional.empty());
        assertThatThrownBy(() -> authService.verifyEmail("missing"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid or expired");

        Manager expired = new Manager();
        expired.setEmailVerificationExpiresAt(java.time.Instant.now().minusSeconds(1));
        when(managerRepo.findByEmailVerificationToken("expired")).thenReturn(java.util.Optional.of(expired));
        assertThatThrownBy(() -> authService.verifyEmail("expired"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid or expired");
        verify(managerRepo, never()).save(expired);
    }

    @Test
    void resendVerificationOnlySendsForUnverifiedManager() {
        Manager manager = new Manager();
        manager.setName("Ana");
        manager.setEmail("ana@example.com");
        manager.setEmailVerified(false);
        when(managerRepo.findByEmail("ana@example.com")).thenReturn(java.util.Optional.of(manager));
        when(managerRepo.save(manager)).thenReturn(manager);

        authService.resendVerification("ana@example.com");

        assertThat(manager.getEmailVerificationToken()).isNotBlank();
        assertThat(manager.getEmailVerificationExpiresAt()).isAfter(java.time.Instant.now());
        verify(emailService).sendVerificationEmail(
                org.mockito.ArgumentMatchers.eq("ana@example.com"),
                org.mockito.ArgumentMatchers.eq("Ana"),
                org.mockito.ArgumentMatchers.contains("/verify-email?token="));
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
