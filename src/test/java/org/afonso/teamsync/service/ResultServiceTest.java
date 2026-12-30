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
    @Mock
    private CompetitionRepository competitionRepo;
    @Mock
    private TeamDisciplineRepository teamDisciplineRepo;
    @InjectMocks
    private ResultService service;

    @Test
    void listLookupCreateAndDeleteAreTeamScoped() {
        var tid = UUID.randomUUID();
        var rid = UUID.randomUUID();
        var aid = UUID.randomUUID();
        var cid = UUID.randomUUID();
        var athlete = new Athlete();
        athlete.setId(aid);
        athlete.setName("Rider");
        var discipline = new Discipline();
        discipline.setId(UUID.randomUUID());
        var competition = new Competition();
        competition.setId(cid);
        competition.setName("Race");
        competition.setDiscipline(discipline);
        var result = new Result();
        result.setId(rid);
        result.setAthlete(athlete);
        result.setCompetition(competition);
        when(repo.findAllByAthlete_Team_Id(tid)).thenReturn(List.of(result));
        assertThat(service.getAllFromTeam(tid)).singleElement()
                .satisfies(response -> {
                    assertThat(response.id()).isEqualTo(rid);
                    assertThat(response.athleteName()).isEqualTo("Rider");
                    assertThat(response.competitionName()).isEqualTo("Race");
                });
        when(repo.findByIdAndAthlete_Team_Id(rid, tid)).thenReturn(Optional.of(result));
        assertThat(service.getById(rid, tid).id()).isEqualTo(rid);
        var r = new ResultRequest();
        r.setAthleteId(aid);
        r.setCompetitionId(cid);
        r.setPosition(2);
        r.setPoints(BigDecimal.TEN);
        r.setDnf(false);
        when(athleteRepo.findByIdAndTeam_Id(aid, tid)).thenReturn(Optional.of(athlete));
        when(competitionRepo.findById(cid)).thenReturn(Optional.of(competition));
        when(teamDisciplineRepo.existsById(any())).thenReturn(true);
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        var created = service.create(r, tid);
        assertThat(created.athleteId()).isEqualTo(aid);
        assertThat(created.position()).isEqualTo(2);
        assertThat(created.points()).isEqualByComparingTo("10");
        service.delete(rid, tid);
        verify(repo).delete(result);
    }

    @Test
    void updateChangesProvidedFieldsAndAthlete() {
        var tid = UUID.randomUUID();
        var rid = UUID.randomUUID();
        var aid = UUID.randomUUID();
        var cid = UUID.randomUUID();
        var old = new Athlete();
        var next = new Athlete();
        var discipline = new Discipline();
        discipline.setId(UUID.randomUUID());
        var competition = new Competition();
        competition.setId(cid);
        competition.setDiscipline(discipline);
        var result = new Result();
        result.setAthlete(old);
        result.setPosition(5);
        when(repo.findByIdAndAthlete_Team_Id(rid, tid)).thenReturn(Optional.of(result));
        when(athleteRepo.findByIdAndTeam_Id(aid, tid)).thenReturn(Optional.of(next));
        when(competitionRepo.findById(cid)).thenReturn(Optional.of(competition));
        when(teamDisciplineRepo.existsById(any())).thenReturn(true);
        when(repo.save(result)).thenReturn(result);
        var r = new ResultRequest();
        r.setPosition(1);
        r.setAthleteId(aid);
        r.setCompetitionId(cid);
        var updated = service.update(rid, r, tid);
        assertThat(updated.position()).isEqualTo(1);
        assertThat(updated.competitionId()).isEqualTo(cid);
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
