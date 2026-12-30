package org.afonso.teamsync.repository;

import org.afonso.teamsync.entity.TeamDiscipline;
import org.afonso.teamsync.entity.TeamDisciplineId;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface TeamDisciplineRepository extends JpaRepository<TeamDiscipline, TeamDisciplineId> {
    List<TeamDiscipline> findAllByIdTeamId(UUID teamId);
}
