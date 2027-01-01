package org.afonso.teamsync.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ResultResponse(
        UUID id,
        UUID athleteId,
        String athleteName,
        UUID competitionId,
        String competitionName,
        Integer position,
        String finishTime,
        BigDecimal points,
        Boolean dnf,
        String description,
        Instant createdAt
) {
}
