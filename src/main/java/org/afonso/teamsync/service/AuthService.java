package org.afonso.teamsync.service;

import lombok.RequiredArgsConstructor;
import org.afonso.teamsync.dto.RegisterRequest;
import org.afonso.teamsync.dto.RegisterResponse;
import org.afonso.teamsync.entity.Manager;
import org.afonso.teamsync.entity.Team;
import org.afonso.teamsync.repository.ManagerRepository;
import org.afonso.teamsync.repository.TeamRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final TeamRepository teamRepo;
    private final ManagerRepository managerRepo;
    private final PasswordEncoder passwordEncoder;
    private final EmailVerificationSender emailVerificationSender;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        // verify if email is already registered
        String email = normaliseEmail(request.getEmail());
        if (managerRepo.existsByEmail(email)) {
            throw new RuntimeException("Email already in use");
        }

        // create team
        Team team = new Team();
        team.setName(request.getTeamName());
        teamRepo.save(team);

        // create manager and encrypt password using BCrypt
        Manager manager = new Manager();
        manager.setName(request.getManagerName());
        manager.setEmail(email);
        manager.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        manager.setTeam(team);
        String verificationToken = issueVerificationToken(manager);
        managerRepo.save(manager);

        emailVerificationSender.sendVerificationEmail(manager.getEmail(), manager.getName(), verificationToken);

        return new RegisterResponse("Check your email to verify your account.");
    }

    @Transactional
    public void verifyEmail(String token) {
        String tokenHash = hashToken(token);
        Manager manager = managerRepo.findByVerificationTokenHash(tokenHash)
                .orElseThrow(() -> new EmailVerificationException("Invalid or expired verification link."));

        if (manager.getVerificationTokenExpiresAt() == null
                || !manager.getVerificationTokenExpiresAt().isAfter(Instant.now())) {
            throw new EmailVerificationException("Invalid or expired verification link.");
        }

        manager.setEmailVerified(true);
        manager.setVerificationTokenHash(null);
        manager.setVerificationTokenExpiresAt(null);
        managerRepo.save(manager);
    }

    @Transactional
    public void resendVerificationEmail(String emailAddress) {
        managerRepo.findByEmail(normaliseEmail(emailAddress))
                .filter(manager -> !manager.isEmailVerified())
                .ifPresent(manager -> {
                    if (manager.getVerificationEmailSentAt() != null
                            && manager.getVerificationEmailSentAt().isAfter(Instant.now().minus(Duration.ofMinutes(1)))) {
                        return;
                    }
                    String verificationToken = issueVerificationToken(manager);
                    managerRepo.save(manager);
                    emailVerificationSender.sendVerificationEmail(
                            manager.getEmail(), manager.getName(), verificationToken);
                });
    }

    private String issueVerificationToken(Manager manager) {
        byte[] tokenBytes = new byte[32];
        secureRandom.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        manager.setVerificationTokenHash(hashToken(token));
        manager.setVerificationTokenExpiresAt(Instant.now().plus(Duration.ofHours(24)));
        manager.setVerificationEmailSentAt(Instant.now());
        return token;
    }

    private String hashToken(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private String normaliseEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
