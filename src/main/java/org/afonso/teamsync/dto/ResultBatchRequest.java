package org.afonso.teamsync.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
public class ResultBatchRequest {
    @NotNull(message = "Competition is required")
    private UUID competitionId;

    @NotEmpty(message = "At least one athlete result is required")
    private List<@NotNull @Valid AthleteResult> athleteResults;

    @Size(max = 2000, message = "Description cannot exceed 2000 characters")
    private String description;

    @Getter
    @Setter
    public static class AthleteResult {
        @NotNull(message = "Athlete is required")
        private UUID athleteId;

        @Min(value = 1, message = "Position must be at least 1")
        private Integer position;

        private Duration finishTime;

        @DecimalMin(value = "0.0", message = "Points cannot be negative")
        private BigDecimal points;

        private Boolean dnf;
    }
}
