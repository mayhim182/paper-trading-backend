package com.papertrade.api.model.request;

import com.papertrade.api.enums.BrokerageType;
import com.papertrade.api.enums.UserStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PatchUserRequest(
        @Size(min = 8, max = 128)
        String password,

        @Size(max = 255)
        String firstName,

        @Size(max = 255)
        String lastName,

        @Past
        LocalDate dateOfBirth,

        @Size(max = 64)
        String contactNumber,

        @Email
        @Size(max = 255) String email,

        UserStatus status,

        BrokerageType brokerageType,

        @DecimalMin("0")
        @Digits(integer = 15, fraction = 4)
        BigDecimal brokerageValue
) {

    public boolean hasAnyUpdate() {
        return password != null || firstName != null || lastName != null || dateOfBirth != null || contactNumber != null || email != null || status != null
                || brokerageType != null || brokerageValue != null;
    }
}
