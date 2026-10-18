package com.papertrade.api.controller;

import com.papertrade.api.model.RegisterUserRequest;
import com.papertrade.api.model.RegisterUserResponse;
import com.papertrade.api.security.SecurityUtils;
import com.papertrade.api.service.UserRegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserRegistrationService userRegistrationService;

    public UserController(UserRegistrationService userRegistrationService) {
        this.userRegistrationService = userRegistrationService;
    }

    @PostMapping
    public ResponseEntity<RegisterUserResponse> register(@Valid @RequestBody RegisterUserRequest request) {
        Long adminUserId = SecurityUtils.currentUserId();
        RegisterUserResponse response = userRegistrationService.register(request, adminUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
