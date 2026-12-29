package org.afonso.teamsync.service;

import org.afonso.exceptions.ResourceNotFoundException;
import org.afonso.teamsync.dto.ResultRequest;
import org.afonso.teamsync.entity.*;
import org.afonso.teamsync.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResultServiceTest {
    @Mock
    private ResultRepository repo;
    @Mock
    private AthleteRepository athleteRepo;
    @InjectMocks
    private ResultService service;

    @Test
    void listLookupCreateAndDeleteAreTeamScoped() {
        var tid = UUID.randomUUID();
        var rid = UUID.randomUUID();
        var aid = UUID.randomUUID();
        var athlete = new Athlete();
        var result = new Result();
        when(repo.findAllByAthlete_Team_Id(tid)).thenReturn(List.of(result));
        assertThat(service.getAllFromTeam(tid)).containsExactly(result);
        when(repo.findByIdAndAthlete_Team_Id(rid, tid)).thenReturn(Optional.of(result));
        assertThat(service.getById(rid, tid)).isSameAs(result);
        var r = new ResultRequest();
        r.setAthleteId(aid);
        r.setCompetitionId(UUID.randomUUID());
        r.setPosition(2);
        r.setPoints(BigDecimal.TEN);
        r.setDnf(false);
        when(athleteRepo.findByIdAndTeam_Id(aid, tid)).thenReturn(Optional.of(athlete));
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        var created = service.create(r, tid);
        assertThat(created.getAthlete()).isSameAs(athlete);
        assertThat(created.getPosition()).isEqualTo(2);
        assertThat(created.getPoints()).isEqualByComparingTo("10");
        service.delete(rid, tid);
        verify(repo).delete(result);
    }

    @Test
    void updateChangesProvidedFieldsAndAthlete() {
        var tid = UUID.randomUUID();
        var rid = UUID.randomUUID();
        var aid = UUID.randomUUID();
        var old = new Athlete();
        var next = new Athlete();
        var result = new Result();
        result.setAthlete(old);
        result.setPosition(5);
        when(repo.findByIdAndAthlete_Team_Id(rid, tid)).thenReturn(Optional.of(result));
        when(athleteRepo.findByIdAndTeam_Id(aid, tid)).thenReturn(Optional.of(next));
        when(repo.save(result)).thenReturn(result);
        var r = new ResultRequest();
        r.setPosition(1);
        r.setAthleteId(aid);
        assertThat(service.update(rid, r, tid)).isSameAs(result);
        assertThat(result.getAthlete()).isSameAs(next);
        assertThat(result.getPosition()).isEqualTo(1);
    }

    @Test
    void createUpdateAndDeleteThrowForMissingScopedEntities() {
        var tid = UUID.randomUUID();
        var id = UUID.randomUUID();
        when(athleteRepo.findByIdAndTeam_Id(id, tid)).thenReturn(Optional.empty());
        var r = new ResultRequest();
        r.setAthleteId(id);
        assertThatThrownBy(() -> service.create(r, tid)).isInstanceOf(ResourceNotFoundException.class);
        when(repo.findByIdAndAthlete_Team_Id(id, tid)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.update(id, new ResultRequest(), tid))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.delete(id, tid)).isInstanceOf(ResourceNotFoundException.class);
    }
}
