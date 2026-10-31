package com.papertrade.api.controller;

import com.papertrade.api.model.response.HoldingListResponse;
import com.papertrade.api.model.request.PatchUserRequest;
import com.papertrade.api.model.request.RegisterUserRequest;
import com.papertrade.api.model.response.RegisterUserResponse;
import com.papertrade.api.model.response.UserListResponse;
import com.papertrade.api.model.response.UserDetailResponse;
import com.papertrade.api.model.response.PurseSummaryResponse;
import com.papertrade.api.model.response.PurseTransactionResponse;
import com.papertrade.api.model.response.RealisedPnlSummaryResponse;
import com.papertrade.api.security.SecurityUtils;
import com.papertrade.api.service.purse.UserPurseService;
import com.papertrade.api.service.user.UserHoldingService;
import com.papertrade.api.service.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;
    private final UserHoldingService userHoldingService;
    private final UserPurseService userPurseService;

    public UserController(
            UserService userService, UserHoldingService userHoldingService, UserPurseService userPurseService) {
        this.userService = userService;
        this.userHoldingService = userHoldingService;
        this.userPurseService = userPurseService;
    }

    @GetMapping
    public UserListResponse listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        return userService.listUsers(request, page, size, SecurityUtils.currentUserId());
    }

    @GetMapping("/{userId}")
    public UserDetailResponse getUserById(@PathVariable Long userId) {
        return userService.getUserById(userId, SecurityUtils.currentUserId());
    }

    @GetMapping("/{userId}/holdings")
    public HoldingListResponse listHoldings(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        return userHoldingService.listHoldings(userId, request, page, size);
    }

    @GetMapping("/{userId}/realised-pnl")
    public RealisedPnlSummaryResponse getRealisedPnlSummary(@PathVariable Long userId) {
        return userService.getRealisedPnlSummary(userId);
    }

    @GetMapping("/{userId}/purse")
    public PurseSummaryResponse getPurseSummary(@PathVariable Long userId) {
        return userPurseService.getSummary(userId);
    }

    @GetMapping("/{userId}/purse/transactions")
    public List<PurseTransactionResponse> getPurseTransactions(@PathVariable Long userId) {
        return userPurseService.getTransactions(userId);
    }

    @PostMapping
    public ResponseEntity<RegisterUserResponse> register(@Valid @RequestBody RegisterUserRequest request) {
        Long adminUserId = SecurityUtils.currentUserId();
        RegisterUserResponse response = userService.register(request, adminUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/{userId}")
    public RegisterUserResponse patchUser(@PathVariable Long userId, @Valid @RequestBody PatchUserRequest request) {
        Long adminUserId = SecurityUtils.currentUserId();
        return userService.patchUser(userId, request, adminUserId);
    }
}
