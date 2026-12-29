package org.afonso.teamsync.security;

import org.afonso.teamsync.entity.Manager;
import org.afonso.teamsync.repository.ManagerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserDetailsServiceImplTest {
    @Mock
    private ManagerRepository repo;
    @InjectMocks
    private UserDetailsServiceImpl service;

    @Test
    void returnsManagerFoundByEmail() {
        var manager = new Manager();
        manager.setEmail("a@example.com");
        when(repo.findByEmail("a@example.com")).thenReturn(Optional.of(manager));
        assertThat(service.loadUserByUsername("a@example.com")).isSameAs(manager);
    }

    @Test
    void throwsWhenEmailIsUnknown() {
        when(repo.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.loadUserByUsername("missing@example.com"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("Manager not found: missing@example.com");
    }
}
