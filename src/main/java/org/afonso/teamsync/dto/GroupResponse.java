package org.afonso.teamsync.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Set;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class GroupResponse {
    private UUID id;
    private String name;
    private UUID competitionId;
    private Set<UUID> athleteIds;
}
