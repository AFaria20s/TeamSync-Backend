package org.afonso.teamsync.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
public class ManagerRequest {
    @NotBlank(message = "Name is required")
    private String name;

    private LocalDate birthDay;

    // Password is optional when updating other manager details.
    @Size(min = 6, message = "Password must be at least 6 characters long")
    private String password;

    @Size(max = 20, message = "Phone number must be at most 20 characters")
    private String phone;
    private UUID addressId;
}
