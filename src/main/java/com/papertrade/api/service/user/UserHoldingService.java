package com.papertrade.api.service.user;

import com.papertrade.api.domain.Asset;
import com.papertrade.api.domain.UserHolding;
import com.papertrade.api.exception.UserNotFoundException;
import com.papertrade.api.holding.HoldingAggregator;
import com.papertrade.api.holding.HoldingListProcessor;
import com.papertrade.api.holding.query.HoldingListQuery;
import com.papertrade.api.holding.query.HoldingListQueryParser;
import com.papertrade.api.holding.query.HoldingListQueryValidator;
import com.papertrade.api.model.response.HoldingListResponse;
import com.papertrade.api.model.response.HoldingResponse;
import com.papertrade.api.model.response.UnrealisedPnlSummaryResponse;
import com.papertrade.api.repository.AssetRepository;
import com.papertrade.api.repository.UserHoldingRepository;
import com.papertrade.api.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserHoldingService {

    private final UserRepository userRepository;
    private final UserHoldingRepository userHoldingRepository;
    private final AssetRepository assetRepository;
    private final HoldingAggregator holdingAggregator;
    private final HoldingListProcessor holdingListProcessor;
    private final HoldingListQueryParser holdingListQueryParser;
    private final HoldingListQueryValidator holdingListQueryValidator;

    public UserHoldingService(
            UserRepository userRepository,
            UserHoldingRepository userHoldingRepository,
            AssetRepository assetRepository,
            HoldingAggregator holdingAggregator,
            HoldingListProcessor holdingListProcessor,
            HoldingListQueryParser holdingListQueryParser,
            HoldingListQueryValidator holdingListQueryValidator) {
        this.userRepository = userRepository;
        this.userHoldingRepository = userHoldingRepository;
        this.assetRepository = assetRepository;
        this.holdingAggregator = holdingAggregator;
        this.holdingListProcessor = holdingListProcessor;
        this.holdingListQueryParser = holdingListQueryParser;
        this.holdingListQueryValidator = holdingListQueryValidator;
    }

    @Transactional(readOnly = true)
    public List<HoldingResponse> getHoldings(Long userId) {
        requireUser(userId);
        return aggregateForUser(userId);
    }

    @Transactional(readOnly = true)
    public HoldingListResponse listHoldings(Long userId, HttpServletRequest request, int page, int size) {
        requireUser(userId);
        HoldingListQuery query = holdingListQueryParser.parse(request, page, size);
        holdingListQueryValidator.validate(query);
        return toListResponse(aggregateForUser(userId), query);
    }

    @Transactional(readOnly = true)
    public UnrealisedPnlSummaryResponse getUnrealisedPnlSummary(Long userId) {
        requireUser(userId);
        return holdingAggregator.summarise(aggregateForUser(userId));
    }

    private List<HoldingResponse> aggregateForUser(Long userId) {
        List<UserHolding> lots =
                userHoldingRepository.findByUserIdAndQuantityGreaterThan(userId, BigDecimal.ZERO);
        Set<Long> assetIds = lots.stream().map(UserHolding::getAssetId).collect(Collectors.toSet());
        Map<Long, Asset> assets = assetRepository.findAllById(assetIds).stream()
                .collect(Collectors.toMap(Asset::getAssetId, Function.identity()));
        return holdingAggregator.aggregate(userId, lots, assets);
    }

    private HoldingListResponse toListResponse(List<HoldingResponse> aggregated, HoldingListQuery query) {
        List<HoldingResponse> processed = holdingListProcessor.apply(aggregated, query);
        int from = Math.min(query.page() * query.size(), processed.size());
        int to = Math.min(from + query.size(), processed.size());
        List<HoldingResponse> slice = processed.subList(from, to);
        int totalPages = processed.isEmpty() ? 0 : (int) Math.ceil((double) processed.size() / query.size());
        return new HoldingListResponse(slice, query.page(), query.size(), processed.size(), totalPages);
    }

    private void requireUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
    }
}
