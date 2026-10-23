package com.papertrade.api.holding;

import com.papertrade.api.holding.dto.HoldingResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users/{userId}/holdings")
public class UserHoldingController {

    private final UserHoldingService userHoldingService;

    public UserHoldingController(UserHoldingService userHoldingService) {
        this.userHoldingService = userHoldingService;
    }

    @GetMapping
    public List<HoldingResponse> getHoldings(@PathVariable Long userId) {
        return userHoldingService.getHoldings(userId);
    }
}
