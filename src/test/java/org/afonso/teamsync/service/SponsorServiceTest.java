package org.afonso.teamsync.service;

import org.afonso.exceptions.ResourceNotFoundException;
import org.afonso.teamsync.dto.SponsorRequest;
import org.afonso.teamsync.entity.Sponsor;
import org.afonso.teamsync.repository.SponsorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SponsorServiceTest {
    @Mock
    private SponsorRepository repo;
    @InjectMocks
    private SponsorService service;

    @Test
    void listLookupCreateAndDelete() {
        var tid = UUID.randomUUID();
        var sid = UUID.randomUUID();
        var s = new Sponsor();
        when(repo.findAllByTeam_Id(tid)).thenReturn(List.of(s));
        assertThat(service.getAllFromTeam(tid)).containsExactly(s);
        when(repo.findByIdAndTeam_Id(sid, tid)).thenReturn(Optional.of(s));
        assertThat(service.getById(sid, tid)).isSameAs(s);
        var r = new SponsorRequest();
        r.setName("Partner");
        r.setEmail("p@example.com");
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        var created = service.create(r, tid);
        assertThat(created.getName()).isEqualTo("Partner");
        assertThat(created.getEmail()).isEqualTo("p@example.com");
        assertThat(created.getTeam().getId()).isEqualTo(tid);
        service.delete(sid, tid);
        verify(repo).delete(s);
    }

    @Test
    void updateOnlyChangesProvidedFields() {
        var id = UUID.randomUUID();
        var tid = UUID.randomUUID();
        var s = new Sponsor();
        s.setName("Old");
        s.setEmail("keep@example.com");
        when(repo.findByIdAndTeam_Id(id, tid)).thenReturn(Optional.of(s));
        when(repo.save(s)).thenReturn(s);
        var r = new SponsorRequest();
        r.setName("New");
        assertThat(service.update(id, r, tid)).isSameAs(s);
        assertThat(s.getName()).isEqualTo("New");
        assertThat(s.getEmail()).isEqualTo("keep@example.com");
    }

    @Test
    void getUpdateAndDeleteThrowWhenMissing() {
        var id = UUID.randomUUID();
        var tid = UUID.randomUUID();
        when(repo.findByIdAndTeam_Id(id, tid)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getById(id, tid)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.update(id, new SponsorRequest(), tid))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.delete(id, tid)).isInstanceOf(ResourceNotFoundException.class);
    }
}
