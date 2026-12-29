package org.afonso.teamsync.service;

import org.afonso.exceptions.ResourceNotFoundException;
import org.afonso.teamsync.dto.CompetitionRequest;
import org.afonso.teamsync.entity.*;
import org.afonso.teamsync.repository.CompetitionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CompetitionServiceTest {
    @Mock
    private CompetitionRepository repo;
    @InjectMocks
    private CompetitionService service;

    @Test
    void listLookupAndMissingLookup() {
        var c = new Competition();
        var id = UUID.randomUUID();
        when(repo.findAll()).thenReturn(List.of(c));
        assertThat(service.getAll()).containsExactly(c);
        when(repo.findById(id)).thenReturn(Optional.of(c));
        assertThat(service.getById(id)).isSameAs(c);
        when(repo.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getById(id)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createUpdateAndDelete() {
        var did = UUID.randomUUID();
        var r = new CompetitionRequest();
        r.setName("Meet");
        r.setLocation("Porto");
        r.setCompetitionDate(LocalDate.of(2026, 5, 1));
        r.setDisciplineId(did);
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        var c = service.create(r);
        assertThat(c.getName()).isEqualTo("Meet");
        assertThat(c.getDiscipline().getId()).isEqualTo(did);
        var id = UUID.randomUUID();
        when(repo.findById(id)).thenReturn(Optional.of(c));
        var u = new CompetitionRequest();
        u.setName("Updated");
        service.update(id, u);
        assertThat(c.getName()).isEqualTo("Updated");
        service.delete(id);
        verify(repo).delete(c);
    }

    @Test
    void updateAndDeleteThrowWhenMissing() {
        var id = UUID.randomUUID();
        when(repo.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.update(id, new CompetitionRequest()))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(ResourceNotFoundException.class);
    }
}
