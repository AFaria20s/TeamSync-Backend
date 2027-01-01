package org.afonso.teamsync.service;

import lombok.RequiredArgsConstructor;
import org.afonso.exceptions.ResourceNotFoundException;
import org.afonso.teamsync.dto.ResultBatchRequest;
import org.afonso.teamsync.dto.ResultRequest;
import org.afonso.teamsync.dto.ResultResponse;
import org.afonso.teamsync.entity.Athlete;
import org.afonso.teamsync.entity.Competition;
import org.afonso.teamsync.entity.Result;
import org.afonso.teamsync.entity.TeamDiscipline;
import org.afonso.teamsync.entity.TeamDisciplineId;
import org.afonso.teamsync.repository.AthleteRepository;
import org.afonso.teamsync.repository.CompetitionRepository;
import org.afonso.teamsync.repository.ResultRepository;
import org.afonso.teamsync.repository.TeamDisciplineRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class ResultService {
    private final ResultRepository repo;
    private final AthleteRepository athleteRepo;
    private final CompetitionRepository competitionRepo;
    private final TeamDisciplineRepository teamDisciplineRepo;

    @Transactional(readOnly = true)
    public List<ResultResponse> getAllFromTeam(UUID teamId) {
        return repo.findAllByAthlete_Team_Id(teamId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Competition> getCompetitionsFromTeam(UUID teamId) {
        List<UUID> disciplineIds = teamDisciplineRepo.findAllByIdTeamId(teamId).stream()
                .map(TeamDiscipline::getId)
                .map(TeamDisciplineId::getDisciplineId)
                .toList();
        if (disciplineIds.isEmpty()) return List.of();
        return competitionRepo.findAllByDiscipline_IdIn(disciplineIds);
    }

    @Transactional(readOnly = true)
    public ResultResponse getById(UUID id, UUID teamId) {
        return repo.findByIdAndAthlete_Team_Id(id, teamId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Result not found or does not belong to your team"));
    }

    public ResultResponse create(ResultRequest request, UUID teamId) {
        Result result = new Result();
        applyRequest(result, request, teamId);
        return toResponse(repo.save(result));
    }

    public List<ResultResponse> createBatch(ResultBatchRequest request, UUID teamId) {
        List<UUID> athleteIds = request.getAthleteResults().stream()
                .map(ResultBatchRequest.AthleteResult::getAthleteId)
                .toList();
        if (new HashSet<>(athleteIds).size() != athleteIds.size()) {
            throw new IllegalArgumentException("Athlete IDs must be unique");
        }
        Competition competition = findCompetition(request.getCompetitionId(), teamId);
        Map<UUID, Athlete> athletesById = athleteRepo
                .findAllByIdInAndTeam_Id(athleteIds, teamId)
                .stream()
                .collect(Collectors.toMap(Athlete::getId, Function.identity()));
        if (athletesById.size() != athleteIds.size()) {
            throw new ResourceNotFoundException("One or more athletes were not found in your team");
        }

        List<Result> results = request.getAthleteResults().stream()
                .map(athleteResult -> {
                    Result result = new Result();
                    result.setAthlete(athletesById.get(athleteResult.getAthleteId()));
                    result.setCompetition(competition);
                    result.setPosition(athleteResult.getPosition());
                    result.setFinishTime(athleteResult.getFinishTime());
                    result.setPoints(athleteResult.getPoints());
                    result.setDnf(Boolean.TRUE.equals(athleteResult.getDnf()));
                    result.setDescription(request.getDescription());
                    return result;
                })
                .toList();
        return repo.saveAll(results).stream().map(this::toResponse).toList();
    }

    public ResultResponse update(UUID id, ResultRequest request, UUID teamId) {
        Result result = repo.findByIdAndAthlete_Team_Id(id, teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Result not found or does not belong to your team"));
        applyRequest(result, request, teamId);
        return toResponse(repo.save(result));
    }

    public void delete(UUID id, UUID teamId) {
        Result result = repo.findByIdAndAthlete_Team_Id(id, teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Result not found or does not belong to your team"));
        repo.delete(result);
    }

    private void applyRequest(Result result, ResultRequest request, UUID teamId) {
        Athlete athlete = athleteRepo.findByIdAndTeam_Id(request.getAthleteId(), teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Athlete not found or does not belong to your team"));
        Competition competition = findCompetition(request.getCompetitionId(), teamId);
        result.setAthlete(athlete);
        result.setCompetition(competition);
        result.setPosition(request.getPosition());
        result.setFinishTime(request.getFinishTime());
        result.setPoints(request.getPoints());
        result.setDnf(request.getDnf());
        result.setDescription(request.getDescription());
    }

    private Competition findCompetition(UUID competitionId, UUID teamId) {
        Competition competition = competitionRepo.findById(competitionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Competition not found or does not belong to your team"));
        TeamDisciplineId teamDisciplineId = new TeamDisciplineId();
        teamDisciplineId.setTeamId(teamId);
        teamDisciplineId.setDisciplineId(competition.getDiscipline().getId());
        if (!teamDisciplineRepo.existsById(teamDisciplineId)) {
            throw new ResourceNotFoundException("Competition not found or does not belong to your team");
        }
        return competition;
    }

    private ResultResponse toResponse(Result result) {
        return new ResultResponse(
                result.getId(),
                result.getAthlete().getId(),
                result.getAthlete().getName(),
                result.getCompetition().getId(),
                result.getCompetition().getName(),
                result.getPosition(),
                result.getFinishTime() == null ? null : result.getFinishTime().toString(),
                result.getPoints(),
                result.getDnf(),
                result.getDescription(),
                result.getCreatedAt()
        );
    }
}
