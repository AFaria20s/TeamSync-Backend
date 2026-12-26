package org.afonso.teamsync.service;

import lombok.RequiredArgsConstructor;
import org.afonso.teamsync.dto.RegisterRequest;
import org.afonso.teamsync.dto.RegisterResponse;
import org.afonso.teamsync.entity.Manager;
import org.afonso.teamsync.entity.Team;
import org.afonso.teamsync.repository.ManagerRepository;
import org.afonso.teamsync.repository.TeamRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final TeamRepository teamRepo;
    private final ManagerRepository managerRepo;
    private final PasswordEncoder passwordEncoder;
    private final BrevoEmailService emailService;

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        // verify if email is already registered
        if (managerRepo.existsByEmail((request.getEmail()))) {
            throw new IllegalArgumentException("Email already in use");
        }

        // create team
        Team team = new Team();
        team.setName(request.getTeamName());
        teamRepo.save(team);

        // create manager and encrypt password using BCrypt
        Manager manager = new Manager();
        manager.setName(request.getManagerName());
        manager.setEmail(request.getEmail());
        manager.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        manager.setTeam(team);
        String verificationToken = newVerificationToken();
        manager.setEmailVerified(false);
        manager.setEmailVerificationToken(verificationToken);
        manager.setEmailVerificationExpiresAt(Instant.now().plus(24, ChronoUnit.HOURS));
        managerRepo.save(manager);

        emailService.sendVerificationEmail(manager.getEmail(), manager.getName(), verificationLink(verificationToken));
        return new RegisterResponse("Registration complete. Check your email for a verification link.");
    }

    @Transactional
    public void verifyEmail(String token) {
        Manager manager = managerRepo.findByEmailVerificationToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Verification link is invalid or expired."));
        if (manager.getEmailVerificationExpiresAt() == null || manager.getEmailVerificationExpiresAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("Verification link is invalid or expired.");
        }
        manager.setEmailVerified(true);
        manager.setEmailVerificationToken(null);
        manager.setEmailVerificationExpiresAt(null);
        managerRepo.save(manager);
    }

    @Transactional
    public void resendVerification(String email) {
        managerRepo.findByEmail(email).filter(manager -> !manager.isEmailVerified()).ifPresent(manager -> {
            String token = newVerificationToken();
            manager.setEmailVerificationToken(token);
            manager.setEmailVerificationExpiresAt(Instant.now().plus(24, ChronoUnit.HOURS));
            managerRepo.save(manager);
            emailService.sendVerificationEmail(manager.getEmail(), manager.getName(), verificationLink(token));
        });
    }

    private String verificationLink(String token) {
        return frontendUrl.replaceAll("/$", "") + "/verify-email?token=" + token;
    }

    private String newVerificationToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
