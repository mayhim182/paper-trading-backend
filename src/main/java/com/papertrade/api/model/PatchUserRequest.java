package com.papertrade.api.model;

import com.papertrade.api.enums.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record PatchUserRequest(
        @Size(min = 8, max = 128)
        String password,

        @NotBlank
        @Size(max = 255)
        String firstName,

        @NotBlank
        @Size(max = 255)
        String lastName,

        @Past
        LocalDate dateOfBirth,

        @Size(max = 64)
        String contactNumber,

        @Email
        @Size(max = 255) String email,

        UserStatus status
) {

    public boolean hasAnyUpdate() {
        return password != null || firstName != null || lastName != null || dateOfBirth != null || contactNumber != null || email != null || status != null;
    }
}
