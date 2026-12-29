package org.afonso.teamsync.repository;

import org.afonso.teamsync.entity.TeamDiscipline;
import org.afonso.teamsync.entity.TeamDisciplineId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeamDisciplineRepository extends JpaRepository<TeamDiscipline, TeamDisciplineId> {
}
