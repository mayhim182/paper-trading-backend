package com.papertrade.api.service;

import com.papertrade.api.domain.User;
import com.papertrade.api.domain.UserPurse;
import com.papertrade.api.enums.Role;
import com.papertrade.api.model.response.HoldingResponse;
import com.papertrade.api.model.response.LeaderboardEntryResponse;
import com.papertrade.api.model.response.LeaderboardResponse;
import com.papertrade.api.repository.UserPurseRepository;
import com.papertrade.api.repository.UserRepository;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

import com.papertrade.api.service.user.UserHoldingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LeaderboardService {

    private final UserRepository userRepository;
    private final UserPurseRepository userPurseRepository;
    private final UserHoldingService userHoldingService;

    public LeaderboardService(
            UserRepository userRepository,
            UserPurseRepository userPurseRepository,
            UserHoldingService userHoldingService) {
        this.userRepository = userRepository;
        this.userPurseRepository = userPurseRepository;
        this.userHoldingService = userHoldingService;
    }

    @Transactional(readOnly = true)
    public LeaderboardResponse leaderboard(int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        List<LeaderboardEntryResponse> entries = userRepository.findAll().stream()
                .filter(user -> user.getRole() == Role.USER)
                .map(this::toEntry)
                .sorted(Comparator.comparing(LeaderboardEntryResponse::currentPurseBalance).reversed())
                .toList();

        int from = Math.min(page * safeSize, entries.size());
        int to = Math.min(from + safeSize, entries.size());
        List<LeaderboardEntryResponse> slice = entries.subList(from, to);
        int totalPages = entries.isEmpty() ? 0 : (int) Math.ceil((double) entries.size() / safeSize);

        return new LeaderboardResponse(slice, page, safeSize, entries.size(), totalPages);
    }

    private LeaderboardEntryResponse toEntry(User user) {
        BigDecimal balance = userPurseRepository
                .findFirstByUserIdOrderByPurseEntryIdDesc(user.getUserId())
                .map(UserPurse::getBalance)
                .orElse(BigDecimal.ZERO);
        List<HoldingResponse> holdings = userHoldingService.getHoldings(user.getUserId());
        BigDecimal invested = holdings.stream()
                .map(HoldingResponse::purchaseAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new LeaderboardEntryResponse(user.getUserId(), user.getUsername(), balance, invested);
    }
}
