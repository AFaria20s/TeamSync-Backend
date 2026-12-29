package org.afonso.teamsync.service;

import org.afonso.exceptions.ResourceNotFoundException;
import org.afonso.teamsync.dto.DisciplineRequest;
import org.afonso.teamsync.entity.Discipline;
import org.afonso.teamsync.repository.DisciplineRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DisciplineServiceTest {
    @Mock
    private DisciplineRepository repo;
    @InjectMocks
    private DisciplineService service;

    @Test
    void listAndLookup() {
        var d = new Discipline();
        var id = UUID.randomUUID();
        when(repo.findAll()).thenReturn(List.of(d));
        assertThat(service.getAll()).containsExactly(d);
        when(repo.findById(id)).thenReturn(Optional.of(d));
        assertThat(service.getById(id)).isSameAs(d);
        when(repo.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getById(id)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createUpdateDelete() {
        var req = new DisciplineRequest();
        req.setName("Rowing");
        req.setDescription("Water");
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        var d = service.create(req);
        assertThat(d.getName()).isEqualTo("Rowing");
        assertThat(d.getDescription()).isEqualTo("Water");
        var id = UUID.randomUUID();
        when(repo.findById(id)).thenReturn(Optional.of(d));
        var update = new DisciplineRequest();
        update.setName("Sailing");
        service.update(id, update);
        assertThat(d.getName()).isEqualTo("Sailing");
        service.delete(id);
        verify(repo).delete(d);
    }

    @Test
    void updateAndDeleteThrowWhenMissing() {
        var id = UUID.randomUUID();
        when(repo.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.update(id, new DisciplineRequest()))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(ResourceNotFoundException.class);
    }
}
