package org.afonso.teamsync.controller;

import org.afonso.teamsync.dto.RegisterRequest;
import org.afonso.teamsync.dto.RegisterResponse;
import org.afonso.teamsync.dto.LoginRequest;
import org.afonso.teamsync.dto.LoginResponse;
import org.afonso.teamsync.entity.Manager;
import org.afonso.teamsync.entity.Team;
import org.afonso.teamsync.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.argThat;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserDetailsService userDetailsService;

    @Mock
    private org.afonso.teamsync.security.JwtService jwtService;

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    @Test
    void registerShouldReturnCreatedResponse() {
        RegisterRequest request = new RegisterRequest();
        RegisterResponse response = new RegisterResponse("jwt-token");
        when(authService.register(request)).thenReturn(response);

        ResponseEntity<RegisterResponse> result = authController.register(request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getBody()).isSameAs(response);
        verify(authService).register(request);
    }

    @Test
    void loginIncludesAuthenticatedManagerTeamInJwtClaims() {
        UUID teamId = UUID.randomUUID();
        Team team = new Team();
        team.setId(teamId);
        Manager manager = new Manager();
        manager.setTeam(team);
        LoginRequest request = new LoginRequest();
        request.setEmail("manager@example.com");
        request.setPassword("password");

        when(userDetailsService.loadUserByUsername(request.getEmail())).thenReturn(manager);
        when(jwtService.generateToken(any(), eq(manager))).thenReturn("signed-token");

        LoginResponse response = authController.login(request);

        assertThat(response.getToken()).isEqualTo("signed-token");
        verify(jwtService).generateToken(argThat(claims -> teamId.toString().equals(claims.get("team_id"))), eq(manager));
    }
}
