package com.papertrade.api.purse;

import com.papertrade.api.purse.dto.PurseSummaryResponse;
import com.papertrade.api.purse.dto.PurseTransactionResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users/{userId}/purse")
public class UserPurseController {

    private final UserPurseService userPurseService;

    public UserPurseController(UserPurseService userPurseService) {
        this.userPurseService = userPurseService;
    }

    @GetMapping
    public PurseSummaryResponse getPurseSummary(@PathVariable Long userId) {
        return userPurseService.getSummary(userId);
    }

    @GetMapping("/transactions")
    public List<PurseTransactionResponse> getPurseTransactions(@PathVariable Long userId) {
        return userPurseService.getTransactions(userId);
    }
}
