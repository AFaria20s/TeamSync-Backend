package org.afonso.teamsync.service;

import org.afonso.teamsync.dto.ManagerRequest;
import org.afonso.teamsync.entity.Manager;
import org.afonso.teamsync.repository.ManagerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ManagerServiceTest {
    @Mock
    private ManagerRepository repo;
    @Mock
    private PasswordEncoder encoder;
    @Mock
    private SupabaseStorageService storage;
    @InjectMocks
    private ManagerService service;

    @Test
    void listAndLookup() {
        var id = UUID.randomUUID();
        var m = new Manager();
        when(repo.findByTeamId(id)).thenReturn(List.of(m));
        assertThat(service.getAllByTeam(id)).containsExactly(m);
        when(repo.findById(id)).thenReturn(Optional.of(m));
        assertThat(service.getById(id)).isSameAs(m);
    }

    @Test
    void updateEncodesPasswordAndChangesFields() {
        var id = UUID.randomUUID();
        var m = new Manager();
        when(repo.findById(id)).thenReturn(Optional.of(m));
        when(repo.save(m)).thenReturn(m);
        when(encoder.encode("new")).thenReturn("hash");
        var r = new ManagerRequest();
        r.setName("A");
        r.setPassword("new");
        var response = service.update(id, r);
        assertThat(m.getName()).isEqualTo("A");
        assertThat(m.getPasswordHash()).isEqualTo("hash");
        assertThat(response).isNotNull();
    }

    @Test
    void blankPasswordIsIgnored() {
        var id = UUID.randomUUID();
        var m = new Manager();
        m.setPasswordHash("old");
        when(repo.findById(id)).thenReturn(Optional.of(m));
        when(repo.save(m)).thenReturn(m);
        var r = new ManagerRequest();
        r.setPassword(" ");
        service.update(id, r);
        assertThat(m.getPasswordHash()).isEqualTo("old");
        verifyNoInteractions(encoder);
    }

    @Test
    void profilePictureUploadAndRemovalDelegateToStorage() {
        var id = UUID.randomUUID();
        var m = new Manager();
        when(repo.findById(id)).thenReturn(Optional.of(m));
        when(storage.uploadManagerProfilePicture(eq(id), any())).thenReturn("https://img");
        when(repo.save(m)).thenReturn(m);
        var file = new MockMultipartFile("file", "p.png", "image/png", new byte[]{1});
        service.updateProfilePicture(id, file);
        assertThat(m.getProfilePicUrl()).isEqualTo("https://img");
        service.removeProfilePicture(id);
        assertThat(m.getProfilePicUrl()).isNull();
        verify(storage).deleteManagerProfilePicture(id);
    }

    @Test
    void lookupThrowsWhenMissing() {
        var id = UUID.randomUUID();
        when(repo.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getById(id))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Manager not found");
    }
}
