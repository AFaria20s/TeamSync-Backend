package org.afonso.teamsync.service;

import lombok.RequiredArgsConstructor;
import org.afonso.exceptions.ResourceNotFoundException;
import org.afonso.teamsync.dto.GroupRequest;
import org.afonso.teamsync.dto.GroupResponse;
import org.afonso.teamsync.entity.*;
import org.afonso.teamsync.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GroupService {
    private final GroupRepository groupRepo;
    private final CompetitionRepository competitionRepo;
    private final AthleteRepository athleteRepo;
    private final TeamDisciplineRepository teamDisciplineRepo;

    @Transactional(readOnly = true)
    public List<GroupResponse> getAll(UUID teamId) {
        return groupRepo.findAllByTeam_Id(teamId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public GroupResponse getById(UUID id, UUID teamId) {
        return toResponse(findGroup(id, teamId));
    }

    @Transactional
    public GroupResponse create(GroupRequest request, UUID teamId) {
        Group group = new Group();
        group.setTeam(team(teamId));
        apply(group, request, teamId, true);
        return toResponse(groupRepo.save(group));
    }

    @Transactional
    public GroupResponse update(UUID id, GroupRequest request, UUID teamId) {
        Group group = findGroup(id, teamId);
        apply(group, request, teamId, false);
        return toResponse(groupRepo.save(group));
    }

    @Transactional
    public void delete(UUID id, UUID teamId) {
        groupRepo.delete(findGroup(id, teamId));
    }

    private void apply(Group group, GroupRequest request, UUID teamId, boolean creating) {
        if (request.getName() != null) group.setName(request.getName());
        if (request.getCompetitionId() != null) {
            Competition competition = competitionRepo.findById(request.getCompetitionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Competition not found or does not belong to your team"));
            TeamDisciplineId membership = new TeamDisciplineId();
            membership.setTeamId(teamId);
            membership.setDisciplineId(competition.getDiscipline().getId());
            if (!teamDisciplineRepo.existsById(membership)) {
                throw new ResourceNotFoundException("Competition not found or does not belong to your team");
            }
            group.setCompetition(competition);
        } else if (creating) {
            throw new IllegalArgumentException("competitionId is required");
        }

        if (request.getAthleteIds() != null) {
            Set<UUID> requestedIds = request.getAthleteIds();
            List<Athlete> athletes = requestedIds.isEmpty()
                    ? List.of()
                    : athleteRepo.findAllByIdInAndTeam_Id(requestedIds, teamId);
            if (athletes.size() != requestedIds.size()) {
                throw new ResourceNotFoundException("One or more athletes were not found in your team");
            }
            group.setAthletes(athletes.stream().collect(Collectors.toSet()));
        }
    }

    private Group findGroup(UUID id, UUID teamId) {
        return groupRepo.findByIdAndTeam_Id(id, teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found or does not belong to your team"));
    }

    private Team team(UUID teamId) {
        Team team = new Team();
        team.setId(teamId);
        return team;
    }

    private GroupResponse toResponse(Group group) {
        return new GroupResponse(group.getId(), group.getName(), group.getCompetition().getId(),
                group.getAthletes().stream().map(Athlete::getId).collect(Collectors.toSet()));
    }
}
