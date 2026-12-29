package org.afonso.teamsync.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;
import java.util.UUID;

@Getter
@Setter
public class GroupRequest {
    @NotBlank
    @Size(max = 150)
    private String name;

    @NotNull
    private UUID competitionId;

    private Set<UUID> athleteIds = Set.of();
}
