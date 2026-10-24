package com.papertrade.api.service;

import com.papertrade.api.exception.UserNotFoundException;
import com.papertrade.api.model.response.HoldingResponse;
import com.papertrade.api.model.response.PurseTransactionResponse;
import com.papertrade.api.report.UserPurseReportMapper;
import com.papertrade.api.repository.UserPurseRepository;
import com.papertrade.api.repository.UserRepository;
import com.papertrade.api.service.trade.TradeQueryService;
import com.papertrade.api.service.user.UserHoldingService;
import com.papertrade.api.model.response.TradeTransactionResponse;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private final UserRepository userRepository;
    private final UserPurseRepository userPurseRepository;
    private final UserPurseReportMapper purseMapper;
    private final TradeQueryService tradeQueryService;
    private final UserHoldingService userHoldingService;

    public ReportService(
            UserRepository userRepository,
            UserPurseRepository userPurseRepository,
            UserPurseReportMapper purseMapper,
            TradeQueryService tradeQueryService,
            UserHoldingService userHoldingService) {
        this.userRepository = userRepository;
        this.userPurseRepository = userPurseRepository;
        this.purseMapper = purseMapper;
        this.tradeQueryService = tradeQueryService;
        this.userHoldingService = userHoldingService;
    }

    @Transactional(readOnly = true)
    public List<PurseTransactionResponse> purseReport(Long userId, Instant from, Instant to) {
        requireUser(userId);
        return userPurseRepository
                .findByUserIdAndUpdatedAtBetweenOrderByPurseEntryIdAsc(userId, from, to)
                .stream()
                .map(purseMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TradeTransactionResponse> transactionReport(Long userId, Instant from, Instant to) {
        return tradeQueryService.listForUserInRange(userId, from, to);
    }

    @Transactional(readOnly = true)
    public List<HoldingResponse> holdingsReport(Long userId) {
        return userHoldingService.getHoldings(userId);
    }

    private void requireUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
    }
}
