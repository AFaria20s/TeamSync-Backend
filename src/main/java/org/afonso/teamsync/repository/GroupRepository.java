package org.afonso.teamsync.repository;

import org.afonso.teamsync.entity.Group;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GroupRepository extends JpaRepository<Group, UUID> {
    List<Group> findAllByTeam_Id(UUID teamId);
    Optional<Group> findByIdAndTeam_Id(UUID id, UUID teamId);
}
