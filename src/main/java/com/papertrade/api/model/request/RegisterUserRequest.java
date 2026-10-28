package com.papertrade.api.model.request;

import com.papertrade.api.enums.BrokerageType;
import com.papertrade.api.enums.UserStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record RegisterUserRequest(

        @NotBlank
        @Size(min = 3, max = 255)
        String username,

        @NotBlank
        @Size(min = 8, max = 128)
        String password,

        @NotBlank
        @Size(max = 255)
        String firstName,

        @NotBlank
        @Size(max = 255)
        String lastName,

        @NotNull
        @Past
        LocalDate dateOfBirth,

        @Size(max = 64)
        String contactNumber,

        @Email
        @Size(max = 255)
        String email,

        UserStatus status,

        BrokerageType brokerageType,

        @DecimalMin("0")
        @Digits(integer = 15, fraction = 4)
        BigDecimal brokerageValue
) {}