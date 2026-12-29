package org.afonso.teamsync.service;

import org.afonso.exceptions.ResourceNotFoundException;
import org.afonso.teamsync.dto.GroupRequest;
import org.afonso.teamsync.entity.Athlete;
import org.afonso.teamsync.entity.Competition;
import org.afonso.teamsync.entity.Discipline;
import org.afonso.teamsync.entity.Group;
import org.afonso.teamsync.repository.AthleteRepository;
import org.afonso.teamsync.repository.CompetitionRepository;
import org.afonso.teamsync.repository.GroupRepository;
import org.afonso.teamsync.repository.TeamDisciplineRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GroupServiceTest {
    @Mock private GroupRepository groupRepo;
    @Mock private CompetitionRepository competitionRepo;
    @Mock private AthleteRepository athleteRepo;
    @Mock private TeamDisciplineRepository teamDisciplineRepo;
    @InjectMocks private GroupService service;

    @Test
    void createsListsReadsUpdatesAndDeletesGroupsForTeam() {
        UUID teamId = UUID.randomUUID();
        UUID competitionId = UUID.randomUUID();
        UUID athleteId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Competition competition = competition(competitionId);
        Athlete athlete = new Athlete();
        athlete.setId(athleteId);
        GroupRequest create = request("Junior", competitionId, Set.of(athleteId));

        when(competitionRepo.findById(competitionId)).thenReturn(Optional.of(competition));
        when(teamDisciplineRepo.existsById(any())).thenReturn(true);
        when(athleteRepo.findAllByIdInAndTeam_Id(Set.of(athleteId), teamId)).thenReturn(List.of(athlete));
        when(groupRepo.save(any(Group.class))).thenAnswer(invocation -> {
            Group saved = invocation.getArgument(0);
            saved.setId(groupId);
            return saved;
        });

        var created = service.create(create, teamId);
        assertThat(created.getId()).isEqualTo(groupId);
        assertThat(created.getName()).isEqualTo("Junior");
        assertThat(created.getCompetitionId()).isEqualTo(competitionId);
        assertThat(created.getAthleteIds()).containsExactly(athleteId);

        Group stored = new Group();
        stored.setId(groupId);
        stored.setName("Junior");
        stored.setCompetition(competition);
        stored.setAthletes(Set.of(athlete));
        when(groupRepo.findAllByTeam_Id(teamId)).thenReturn(List.of(stored));
        when(groupRepo.findByIdAndTeam_Id(groupId, teamId)).thenReturn(Optional.of(stored));
        assertThat(service.getAll(teamId)).hasSize(1);
        assertThat(service.getById(groupId, teamId).getId()).isEqualTo(groupId);

        GroupRequest update = request("Senior", competitionId, Set.of());
        var updated = service.update(groupId, update, teamId);
        assertThat(updated.getName()).isEqualTo("Senior");
        assertThat(updated.getAthleteIds()).isEmpty();

        service.delete(groupId, teamId);
        verify(groupRepo).delete(stored);
    }

    @Test
    void rejectsGroupsCompetitionsAndAthletesOutsideAuthenticatedTeam() {
        UUID teamId = UUID.randomUUID();
        UUID otherTeamGroupId = UUID.randomUUID();
        UUID competitionId = UUID.randomUUID();
        UUID athleteId = UUID.randomUUID();

        when(groupRepo.findByIdAndTeam_Id(otherTeamGroupId, teamId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getById(otherTeamGroupId, teamId))
                .isInstanceOf(ResourceNotFoundException.class);

        Competition competition = competition(competitionId);
        when(competitionRepo.findById(competitionId)).thenReturn(Optional.of(competition));
        when(teamDisciplineRepo.existsById(any())).thenReturn(false);
        assertThatThrownBy(() -> service.create(request("Group", competitionId, Set.of()), teamId))
                .isInstanceOf(ResourceNotFoundException.class);

        when(teamDisciplineRepo.existsById(any())).thenReturn(true);
        when(athleteRepo.findAllByIdInAndTeam_Id(Set.of(athleteId), teamId)).thenReturn(List.of());
        assertThatThrownBy(() -> service.create(request("Group", competitionId, Set.of(athleteId)), teamId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void rejectsUpdateAndDeleteWhenGroupDoesNotBelongToTeam() {
        UUID teamId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        when(groupRepo.findByIdAndTeam_Id(groupId, teamId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.update(groupId, request("New", null, null), teamId))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.delete(groupId, teamId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private static GroupRequest request(String name, UUID competitionId, Set<UUID> athleteIds) {
        GroupRequest request = new GroupRequest();
        request.setName(name);
        request.setCompetitionId(competitionId);
        request.setAthleteIds(athleteIds);
        return request;
    }

    private static Competition competition(UUID id) {
        Discipline discipline = new Discipline();
        discipline.setId(UUID.randomUUID());
        Competition competition = new Competition();
        competition.setId(id);
        competition.setDiscipline(discipline);
        return competition;
    }
}
