package org.afonso.teamsync.service;

import org.afonso.exceptions.ResourceNotFoundException;
import org.afonso.teamsync.dto.StaffRoleRequest;
import org.afonso.teamsync.entity.*;
import org.afonso.teamsync.repository.StaffRoleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StaffRoleServiceTest {
    @Mock
    private StaffRoleRepository repo;
    @InjectMocks
    private StaffRoleService service;

    @Test
    void listAndCreateAssignTeamAndRequestFields() {
        var tid = UUID.randomUUID();
        var role = new StaffRole();
        when(repo.findAllByTeam_Id(tid)).thenReturn(List.of(role));
        assertThat(service.getAllRolesFromTeam(tid)).containsExactly(role);
        var r = new StaffRoleRequest();
        r.setName("Coach");
        r.setDescription("Training");
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        var saved = service.create(r, tid);
        assertThat(saved.getName()).isEqualTo("Coach");
        assertThat(saved.getDescription()).isEqualTo("Training");
        assertThat(saved.getTeam().getId()).isEqualTo(tid);
    }

    @Test
    void updateAndDeleteTeamScopedRole() {
        var id = UUID.randomUUID();
        var tid = UUID.randomUUID();
        var role = new StaffRole();
        when(repo.findByIdAndTeam_Id(id, tid)).thenReturn(Optional.of(role));
        when(repo.save(role)).thenReturn(role);
        var r = new StaffRoleRequest();
        r.setName("Updated");
        assertThat(service.update(id, r, tid)).isSameAs(role);
        assertThat(role.getName()).isEqualTo("Updated");
        service.delete(id, tid);
        verify(repo).delete(role);
    }

    @Test
    void updateAndDeleteThrowWhenRoleNotInTeam() {
        var id = UUID.randomUUID();
        var tid = UUID.randomUUID();
        when(repo.findByIdAndTeam_Id(id, tid)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.update(id, new StaffRoleRequest(), tid))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.delete(id, tid)).isInstanceOf(ResourceNotFoundException.class);
    }
}
