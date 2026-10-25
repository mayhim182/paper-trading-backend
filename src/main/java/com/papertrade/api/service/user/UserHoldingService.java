package com.papertrade.api.service.user;

import com.papertrade.api.domain.Asset;
import com.papertrade.api.domain.UserHolding;
import com.papertrade.api.exception.UserNotFoundException;
import com.papertrade.api.model.response.HoldingResponse;
import com.papertrade.api.model.response.PagedListResponse;
import com.papertrade.api.repository.AssetRepository;
import com.papertrade.api.repository.UserHoldingRepository;
import com.papertrade.api.repository.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserHoldingService {

    private final UserRepository userRepository;
    private final UserHoldingRepository userHoldingRepository;
    private final AssetRepository assetRepository;

    public UserHoldingService(
            UserRepository userRepository,
            UserHoldingRepository userHoldingRepository,
            AssetRepository assetRepository) {
        this.userRepository = userRepository;
        this.userHoldingRepository = userHoldingRepository;
        this.assetRepository = assetRepository;
    }

    @Transactional(readOnly = true)
    public List<HoldingResponse> getHoldings(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
        Map<Long, Asset> assets = assetRepository.findAll().stream().collect(Collectors.toMap(Asset::getAssetId, Function.identity()));
        return userHoldingRepository.findById_UserId(userId).stream()
                .map(h -> toResponse(h, assets.get(h.getId().getAssetId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public PagedListResponse<HoldingResponse> getHoldings(Long userId, int page, int size) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
        Map<Long, Asset> assets = assetRepository.findAll().stream().collect(Collectors.toMap(Asset::getAssetId, Function.identity()));
        Page<UserHolding> pageResult = userHoldingRepository.findById_UserId(userId, PageRequest.of(page, size));
        List<HoldingResponse> content = pageResult.getContent().stream()
                .map(h -> toResponse(h, assets.get(h.getId().getAssetId())))
                .toList();
        return new PagedListResponse<>(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages());
    }

    private HoldingResponse toResponse(UserHolding holding, Asset asset) {
        return new HoldingResponse(
                holding.getId().getUserId(),
                holding.getId().getAssetId(),
                asset != null ? asset.getAssetName() : null,
                holding.getQuantity(),
                holding.getPurchaseAmount(),
                holding.getUpdatedAt());
    }
}
