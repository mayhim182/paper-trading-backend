package com.papertrade.api.purse;

import com.papertrade.api.domain.User;
import com.papertrade.api.domain.UserPurse;
import com.papertrade.api.purse.dto.PurseSummaryResponse;
import com.papertrade.api.purse.dto.PurseTransactionResponse;
import com.papertrade.api.repository.UserPurseRepository;
import com.papertrade.api.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserPurseService {

    private final UserRepository userRepository;
    private final UserPurseRepository userPurseRepository;

    public UserPurseService(UserRepository userRepository, UserPurseRepository userPurseRepository) {
        this.userRepository = userRepository;
        this.userPurseRepository = userPurseRepository;
    }

    @Transactional(readOnly = true)
    public PurseSummaryResponse getSummary(Long userId) {
        User user = requireUser(userId);
        List<UserPurse> entries = userPurseRepository.findByUserIdOrderByPurseEntryIdAsc(userId);

        if (entries.isEmpty()) {
            return new PurseSummaryResponse(user.getUserId(), user.getUsername(), BigDecimal.ZERO, null, 0);
        }

        UserPurse latest = entries.get(entries.size() - 1);
        return new PurseSummaryResponse(
                user.getUserId(),
                user.getUsername(),
                latest.getBalance(),
                latest.getUpdatedAt(),
                entries.size());
    }

    @Transactional(readOnly = true)
    public List<PurseTransactionResponse> getTransactions(Long userId) {
        requireUser(userId);
        return userPurseRepository.findByUserIdOrderByPurseEntryIdAsc(userId).stream()
                .map(this::toTransactionResponse)
                .toList();
    }

    private User requireUser(Long userId) {
        return userRepository
                .findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private PurseTransactionResponse toTransactionResponse(UserPurse entry) {
        return new PurseTransactionResponse(
                entry.getPurseEntryId(),
                entry.getUserId(),
                entry.getInitiatorId(),
                entry.getTransactionId(),
                entry.getTransactionType(),
                entry.getAmount(),
                entry.getBalance(),
                entry.getComment(),
                entry.getStatus(),
                entry.getUpdatedAt());
    }
}
