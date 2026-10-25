package com.papertrade.api.service.trade;

import com.papertrade.api.domain.Asset;
import com.papertrade.api.domain.Transaction;
import com.papertrade.api.domain.User;
import com.papertrade.api.enums.TransactionType;
import com.papertrade.api.exception.UserNotFoundException;
import com.papertrade.api.model.response.PagedListResponse;
import com.papertrade.api.model.response.TradeListResponse;
import com.papertrade.api.model.response.TransactionResponse;
import com.papertrade.api.repository.AssetRepository;
import com.papertrade.api.repository.TransactionRepository;
import com.papertrade.api.repository.UserRepository;
import com.papertrade.api.trade.query.TradeListQuery;
import com.papertrade.api.trade.query.TradeListQueryParser;
import com.papertrade.api.trade.query.TradeListQueryValidator;
import com.papertrade.api.trade.query.TradeListSortMapper;
import com.papertrade.api.trade.query.TradeSpecificationBuilder;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TradeQueryService {

    private static final List<TransactionType> ASSET_TRADE_TYPES = List.of(TransactionType.BUY, TransactionType.SELL);
    private static final List<TransactionType> SELL_ONLY = List.of(TransactionType.SELL);

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final AssetRepository assetRepository;
    private final TradeListQueryParser tradeListQueryParser;
    private final TradeListQueryValidator tradeListQueryValidator;
    private final TradeSpecificationBuilder tradeSpecificationBuilder;

    public TradeQueryService(
            TransactionRepository transactionRepository,
            UserRepository userRepository,
            AssetRepository assetRepository,
            TradeListQueryParser tradeListQueryParser,
            TradeListQueryValidator tradeListQueryValidator,
            TradeSpecificationBuilder tradeSpecificationBuilder) {
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
        this.assetRepository = assetRepository;
        this.tradeListQueryParser = tradeListQueryParser;
        this.tradeListQueryValidator = tradeListQueryValidator;
        this.tradeSpecificationBuilder = tradeSpecificationBuilder;
    }

    @Transactional(readOnly = true)
    public TradeListResponse listAll(HttpServletRequest request, int page, int size) {
        TradeListQuery query = tradeListQueryParser.parse(request, page, size);
        tradeListQueryValidator.validate(query, null);
        return list(query, null);
    }

    @Transactional(readOnly = true)
    public TradeListResponse listForUser(Long userId, HttpServletRequest request, int page, int size) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
        TradeListQuery query = tradeListQueryParser.parse(request, page, size);
        tradeListQueryValidator.validate(query, userId);
        return list(query, userId);
    }

    private TradeListResponse list(TradeListQuery query, Long scopedUserId) {
        Page<Transaction> result = transactionRepository.findAll(
                tradeSpecificationBuilder.build(query, scopedUserId),
                PageRequest.of(query.page(), query.size(), TradeListSortMapper.toSort(query.sorts())));
        return toListResponse(result);
    }

    @Transactional(readOnly = true)
    public PagedListResponse<TransactionResponse> listForUserInRange(
            Long userId, java.time.Instant from, java.time.Instant to, int page, int size) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
        Page<Transaction> result = transactionRepository
                .findByUserIdAndTransactionTypeInAndTimestampBetweenOrderByTimestampAsc(
                        userId, ASSET_TRADE_TYPES, from, to, PageRequest.of(page, size));
        return toPagedListResponse(result, userId);
    }

    @Transactional(readOnly = true)
    public PagedListResponse<TransactionResponse> listSellsForUserInRange(
            Long userId, java.time.Instant from, java.time.Instant to, int page, int size) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
        Page<Transaction> result = transactionRepository
                .findByUserIdAndTransactionTypeInAndTimestampBetweenOrderByTimestampAsc(
                        userId, SELL_ONLY, from, to, PageRequest.of(page, size));
        return toPagedListResponse(result, userId);
    }

    private PagedListResponse<TransactionResponse> toPagedListResponse(Page<Transaction> result, Long userId) {
        Map<Long, Asset> assets = assetRepository.findAll().stream().collect(Collectors.toMap(Asset::getAssetId, Function.identity()));
        String username = userRepository.findById(userId).map(User::getUsername).orElse(null);
        List<TransactionResponse> content = result.getContent().stream()
                .map(t -> TradeExecutionService.toResponse(
                        t,
                        t.getAssetId() != null && assets.get(t.getAssetId()) != null
                                ? assets.get(t.getAssetId()).getAssetName()
                                : null,
                        username))
                .toList();
        return new PagedListResponse<>(
                content,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages());
    }

    private TradeListResponse toListResponse(Page<Transaction> result) {
        Map<Long, Asset> assets = assetRepository.findAll().stream().collect(Collectors.toMap(Asset::getAssetId, Function.identity()));
        Set<Long> userIds = result.getContent().stream().map(Transaction::getUserId).collect(Collectors.toSet());
        Map<Long, String> usernames = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getUserId, User::getUsername));
        List<TransactionResponse> content = result.getContent().stream()
                .map(t -> TradeExecutionService.toResponse(
                        t,
                        t.getAssetId() != null && assets.get(t.getAssetId()) != null
                                ? assets.get(t.getAssetId()).getAssetName()
                                : null,
                        usernames.get(t.getUserId())))
                .toList();
        return new TradeListResponse(
                content, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }
}
