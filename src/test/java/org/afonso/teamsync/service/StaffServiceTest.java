package org.afonso.teamsync.service;

import org.afonso.exceptions.ResourceNotFoundException;
import org.afonso.teamsync.dto.StaffRequest;
import org.afonso.teamsync.entity.*;
import org.afonso.teamsync.repository.StaffRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StaffServiceTest {
    @Mock
    private StaffRepository repo;
    @Mock
    private PasswordEncoder encoder;
    @InjectMocks
    private StaffService service;

    @Test
    void listLookupAndCreateMapsFieldsAndRelations() {
        var tid = UUID.randomUUID();
        var sid = UUID.randomUUID();
        var aid = UUID.randomUUID();
        var r = new StaffRequest();
        r.setName("Sam");
        r.setEmail("sam@example.com");
        r.setPassword("pw");
        r.setStaffRoleId(sid);
        r.setAddressId(aid);
        when(repo.findAllByTeam_Id(tid)).thenReturn(List.of(new Staff()));
        assertThat(service.getAllFromTeam(tid)).hasSize(1);
        var known = new Staff();
        when(repo.getReferenceById(sid)).thenReturn(known);
        assertThat(service.getById(sid)).isSameAs(known);
        when(encoder.encode("pw")).thenReturn("hash");
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        var s = service.create(r, tid);
        assertThat(s.getName()).isEqualTo("Sam");
        assertThat(s.getPasswordHash()).isEqualTo("hash");
        assertThat(s.getTeam().getId()).isEqualTo(tid);
        assertThat(s.getStaffRole().getId()).isEqualTo(sid);
        assertThat(s.getAddress().getId()).isEqualTo(aid);
    }

    @Test
    void updateAndDeleteUseTeamScopedStaff() {
        var id = UUID.randomUUID();
        var tid = UUID.randomUUID();
        var s = new Staff();
        when(repo.findByIdAndTeam_Id(id, tid)).thenReturn(Optional.of(s));
        when(repo.save(s)).thenReturn(s);
        var r = new StaffRequest();
        r.setName("Changed");
        assertThat(service.update(id, r, tid)).isSameAs(s);
        assertThat(s.getName()).isEqualTo("Changed");
        service.delete(id, tid);
        verify(repo).delete(s);
    }

    @Test
    void updateAndDeleteThrowWhenMissing() {
        var id = UUID.randomUUID();
        var tid = UUID.randomUUID();
        when(repo.findByIdAndTeam_Id(id, tid)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.update(id, new StaffRequest(), tid))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.delete(id, tid)).isInstanceOf(ResourceNotFoundException.class);
    }
}
