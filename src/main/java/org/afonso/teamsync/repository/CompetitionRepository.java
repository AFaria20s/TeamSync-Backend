package org.afonso.teamsync.repository;

import org.afonso.teamsync.entity.Competition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;
import java.util.Collection;
import java.util.List;

@Repository
public interface CompetitionRepository extends JpaRepository<Competition, UUID> {
    List<Competition> findAllByDiscipline_IdIn(Collection<UUID> disciplineIds);
}
