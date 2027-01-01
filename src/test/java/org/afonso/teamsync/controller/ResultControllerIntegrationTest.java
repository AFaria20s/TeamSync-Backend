package org.afonso.teamsync.controller;

import org.afonso.teamsync.entity.*;
import org.afonso.teamsync.repository.*;
import org.afonso.teamsync.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ResultControllerIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private TeamRepository teamRepository;
    @Autowired private ManagerRepository managerRepository;
    @Autowired private DisciplineRepository disciplineRepository;
    @Autowired private TeamDisciplineRepository teamDisciplineRepository;
    @Autowired private AthleteRepository athleteRepository;
    @Autowired private CompetitionRepository competitionRepository;
    @Autowired private ResultRepository resultRepository;

    private Team team;
    private Athlete athlete;
    private Competition competition;
    private Team foreignTeam;
    private Athlete foreignAthlete;
    private Competition foreignCompetition;
    private String token;

    @BeforeEach
    void setUp() {
        team = saveTeam("Local team");
        athlete = saveAthlete(team, "Rider One");
        competition = saveCompetition(team, "Local race");

        foreignTeam = saveTeam("Other team");
        foreignAthlete = saveAthlete(foreignTeam, "Rider Two");
        foreignCompetition = saveCompetition(foreignTeam, "Other race");

        Manager manager = new Manager();
        manager.setTeam(team);
        manager.setName("Team manager");
        manager.setEmail("manager-" + UUID.randomUUID() + "@example.com");
        manager.setPasswordHash("test-password-hash");
        manager.setEmailVerified(true);
        manager = managerRepository.saveAndFlush(manager);
        token = jwtService.generateToken(Map.of("team_id", team.getId().toString()), manager);
    }

    @Test
    void resultEndpointsRequireJwtAuthentication() throws Exception {
        UUID id = UUID.randomUUID();
        String body = requestBody(athlete.getId(), competition.getId());

        mockMvc.perform(get("/api/results")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/results").header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/results/competitions")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/results/{id}", id)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/results").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/results/batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchRequestBody(competition.getId(), athlete.getId())))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/results/{id}", id).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/results/{id}", id)).andExpect(status().isUnauthorized());
        String mismatchedTeamToken = "Bearer " + jwtService.generateToken(
                Map.of("team_id", foreignTeam.getId().toString()),
                managerRepository.findByEmail(tokenUsername()).orElseThrow());
        mockMvc.perform(get("/api/results").header("Authorization", mismatchedTeamToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void managerCanCreateReadUpdateAndDeleteOnlyTeamResults() throws Exception {
        String body = requestBody(athlete.getId(), competition.getId());
        String created = mockMvc.perform(post("/api/results")
                        .header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.athleteName").value("Rider One"))
                .andExpect(jsonPath("$.competitionName").value("Local race"))
                .andExpect(jsonPath("$.finishTime").value("PT3M12.5S"))
                .andExpect(jsonPath("$.description").value("Race day notes"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        UUID id = UUID.fromString(created.replaceFirst(".*\"id\":\"([^\"]+)\".*", "$1"));

        mockMvc.perform(get("/api/results").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id.toString()));
        mockMvc.perform(get("/api/results/{id}", id).header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
        mockMvc.perform(get("/api/results/competitions").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(competition.getId().toString()));

        String updated = requestBody(athlete.getId(), competition.getId())
                .replace("\"position\": 4", "\"position\": 2")
                .replace("\"points\": 18.5", "\"points\": 25.0");
        mockMvc.perform(put("/api/results/{id}", id)
                        .header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updated))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.position").value(2))
                .andExpect(jsonPath("$.points").value(25.0))
                .andExpect(jsonPath("$.description").value("Race day notes"));

        mockMvc.perform(delete("/api/results/{id}", id).header("Authorization", bearer()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/results/{id}", id).header("Authorization", bearer()))
                .andExpect(status().isNotFound());
    }

    @Test
    void managerCanCreateResultsForSeveralAthletesWithOneDescription() throws Exception {
        Athlete secondAthlete = saveAthlete(team, "Rider Two");
        Athlete thirdAthlete = saveAthlete(team, "Rider Three");
        String body = """
                {
                  "competitionId": "%s",
                  "athleteResults": [
                    {
                      "athleteId": "%s",
                      "position": 1,
                      "finishTime": "PT2M10S",
                      "points": 30,
                      "dnf": false
                    },
                    {
                      "athleteId": "%s",
                      "position": 8,
                      "finishTime": "PT2M17S",
                      "points": 12.5,
                      "dnf": false
                    },
                    {
                      "athleteId": "%s",
                      "dnf": true
                    }
                  ],
                  "description": "Wet-course result notes"
                }
                """.formatted(
                competition.getId(),
                athlete.getId(),
                secondAthlete.getId(),
                thirdAthlete.getId());

        mockMvc.perform(post("/api/results/batch")
                        .header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].description").value("Wet-course result notes"))
                .andExpect(jsonPath("$[1].description").value("Wet-course result notes"))
                .andExpect(jsonPath("$[2].description").value("Wet-course result notes"))
                .andExpect(jsonPath("$[0].position").value(1))
                .andExpect(jsonPath("$[1].position").value(8))
                .andExpect(jsonPath("$[0].finishTime").value("PT2M10S"))
                .andExpect(jsonPath("$[1].points").value(12.5))
                .andExpect(jsonPath("$[0].dnf").value(false))
                .andExpect(jsonPath("$[2].dnf").value(true));

        mockMvc.perform(get("/api/results").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void batchResultCreationDoesNotSaveAnyResultsForAnUnknownAthlete() throws Exception {
        String body = """
                {
                  "competitionId": "%s",
                  "athleteResults": [
                    {"athleteId": "%s", "position": 1},
                    {"athleteId": "%s", "position": 2}
                  ],
                  "description": "Race notes"
                }
                """.formatted(competition.getId(), athlete.getId(), foreignAthlete.getId());

        mockMvc.perform(post("/api/results/batch")
                        .header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/results").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void managerCannotUseAnotherTeamsAthleteCompetitionOrResult() throws Exception {
        Result foreignResult = new Result();
        foreignResult.setAthlete(foreignAthlete);
        foreignResult.setCompetition(foreignCompetition);
        foreignResult.setPosition(1);
        foreignResult = resultRepository.saveAndFlush(foreignResult);

        mockMvc.perform(post("/api/results")
                        .header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(foreignAthlete.getId(), competition.getId())))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/results")
                        .header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(athlete.getId(), foreignCompetition.getId())))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/results/{id}", foreignResult.getId()).header("Authorization", bearer()))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/results/{id}", foreignResult.getId()).header("Authorization", bearer()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/results").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/api/results/competitions").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    private Team saveTeam(String name) {
        Team value = new Team();
        value.setName(name);
        return teamRepository.saveAndFlush(value);
    }

    private Athlete saveAthlete(Team owner, String name) {
        Athlete value = new Athlete();
        value.setTeam(owner);
        value.setName(name);
        value.setEmail(UUID.randomUUID() + "@example.com");
        value.setPasswordHash("test-password-hash");
        return athleteRepository.saveAndFlush(value);
    }

    private Competition saveCompetition(Team owner, String name) {
        Discipline discipline = new Discipline();
        discipline.setName(name + " discipline");
        discipline = disciplineRepository.saveAndFlush(discipline);

        TeamDisciplineId id = new TeamDisciplineId();
        id.setTeamId(owner.getId());
        id.setDisciplineId(discipline.getId());
        TeamDiscipline relation = new TeamDiscipline();
        relation.setId(id);
        relation.setTeam(owner);
        relation.setDiscipline(discipline);
        teamDisciplineRepository.saveAndFlush(relation);

        Competition value = new Competition();
        value.setName(name);
        value.setCompetitionDate(java.time.LocalDate.now());
        value.setDiscipline(discipline);
        return competitionRepository.saveAndFlush(value);
    }

    private String requestBody(UUID athleteId, UUID competitionId) {
        return """
                {
                  "athleteId": "%s",
                  "competitionId": "%s",
                  "position": 4,
                  "finishTime": "PT3M12.5S",
                  "points": 18.5,
                  "dnf": false,
                  "description": "Race day notes"
                }
                """.formatted(athleteId, competitionId);
    }

    private String batchRequestBody(UUID competitionId, UUID athleteId) {
        return """
                {
                  "competitionId": "%s",
                  "athleteResults": [
                    {"athleteId": "%s", "dnf": false}
                  ],
                  "description": "Race notes"
                }
                """.formatted(competitionId, athleteId);
    }

    private String bearer() {
        return "Bearer " + token;
    }

    private String tokenUsername() {
        return jwtService.extractUsername(token);
    }
}
