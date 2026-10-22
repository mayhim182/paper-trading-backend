package com.papertrade.api.controller;

import com.papertrade.api.model.PatchUserRequest;
import com.papertrade.api.model.RegisterUserRequest;
import com.papertrade.api.model.RegisterUserResponse;
import com.papertrade.api.model.UserListResponse;
import com.papertrade.api.model.UserResponse;
import com.papertrade.api.security.SecurityUtils;
import com.papertrade.api.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.papertrade.api.model.UpdateUserRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserListResponse listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        return userService.listUsers(request, page, size, SecurityUtils.currentUserId());
    }

    @GetMapping("/{userId}")
    public UserResponse getUserById(@PathVariable Long userId) {
        return userService.getUserById(userId, SecurityUtils.currentUserId());
    }

    @PostMapping
    public ResponseEntity<RegisterUserResponse> createUser(@Valid @RequestBody RegisterUserRequest request) {
        Long adminUserId = SecurityUtils.currentUserId();
        RegisterUserResponse response = userService.register(request, adminUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterUserResponse> register(@Valid @RequestBody RegisterUserRequest request) {
        Long adminUserId = SecurityUtils.currentUserId();
        RegisterUserResponse response = userService.register(request, adminUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{userId}")
    public RegisterUserResponse replaceUser(
            @PathVariable Long userId, @Valid @RequestBody UpdateUserRequest request) {
        return userService.replaceUser(userId, request, SecurityUtils.currentUserId());
    }

    @PatchMapping("/{userId}")
    public RegisterUserResponse patchUser(@PathVariable Long userId, @Valid @RequestBody PatchUserRequest request) {
        Long adminUserId = SecurityUtils.currentUserId();
        return userService.patchUser(userId, request, adminUserId);
    }
}
