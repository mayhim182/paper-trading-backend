package com.papertrade.api.service;

import com.papertrade.api.config.PaperTradeProperties;
import com.papertrade.api.exception.InvalidUserListQueryException;
import com.papertrade.api.exception.UserNotFoundException;
import com.papertrade.api.model.response.HoldingResponse;
import com.papertrade.api.model.response.PagedListResponse;
import com.papertrade.api.model.response.PurseTransactionResponse;
import com.papertrade.api.report.UserPurseReportMapper;
import com.papertrade.api.repository.UserPurseRepository;
import com.papertrade.api.repository.UserRepository;
import com.papertrade.api.service.trade.TradeQueryService;
import com.papertrade.api.service.user.UserHoldingService;
import com.papertrade.api.model.response.TransactionResponse;
import com.papertrade.api.model.response.HoldingListResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private final UserRepository userRepository;
    private final UserPurseRepository userPurseRepository;
    private final UserPurseReportMapper purseMapper;
    private final TradeQueryService tradeQueryService;
    private final UserHoldingService userHoldingService;
    private final PaperTradeProperties properties;

    public ReportService(
            UserRepository userRepository,
            UserPurseRepository userPurseRepository,
            UserPurseReportMapper purseMapper,
            TradeQueryService tradeQueryService,
            UserHoldingService userHoldingService,
            PaperTradeProperties properties) {
        this.userRepository = userRepository;
        this.userPurseRepository = userPurseRepository;
        this.purseMapper = purseMapper;
        this.tradeQueryService = tradeQueryService;
        this.userHoldingService = userHoldingService;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public PagedListResponse<PurseTransactionResponse> purseReport(
            Long userId, Instant from, Instant to, int page, int size) {
        requireUser(userId);
        validatePagination(page, size);
        var pageResult = userPurseRepository.findByUserIdAndUpdatedAtBetweenOrderByPurseEntryIdAsc(
                userId, from, to, PageRequest.of(page, size));
        var content = pageResult.getContent().stream().map(purseMapper::toResponse).toList();
        return new PagedListResponse<>(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages());
    }

    @Transactional(readOnly = true)
    public PagedListResponse<TransactionResponse> transactionReport(
            Long userId, Instant from, Instant to, int page, int size) {
        requireUser(userId);
        validatePagination(page, size);
        return tradeQueryService.listForUserInRange(userId, from, to, page, size);
    }

    @Transactional(readOnly = true)
    public PagedListResponse<HoldingResponse> holdingsReport(
            Long userId, HttpServletRequest request, int page, int size) {
        requireUser(userId);
        HoldingListResponse list = userHoldingService.listHoldings(userId, request, page, size);
        return new PagedListResponse<>(
                list.content(), list.page(), list.size(), list.totalElements(), list.totalPages());
    }

    @Transactional(readOnly = true)
    public PagedListResponse<TransactionResponse> realisedPnlReport(
            Long userId, Instant from, Instant to, int page, int size) {
        requireUser(userId);
        validatePagination(page, size);
        return tradeQueryService.listSellsForUserInRange(userId, from, to, page, size);
    }

    private void requireUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
    }

    private void validatePagination(int page, int size) {
        int maxPageSize = properties.getUserList().getMaxPageSize();
        if (page < 0) {
            throw new InvalidUserListQueryException("Page index must be greater than or equal to 0");
        }
        if (size < 1 || size > maxPageSize) {
            throw new InvalidUserListQueryException("Page size must be between 1 and " + maxPageSize);
        }
    }
}
