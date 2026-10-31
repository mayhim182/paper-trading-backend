package com.papertrade.api.service.user;

import com.papertrade.api.domain.User;
import com.papertrade.api.domain.UserProfile;
import com.papertrade.api.enums.BrokerageType;
import com.papertrade.api.enums.Role;
import com.papertrade.api.enums.TransactionType;
import com.papertrade.api.enums.UserStatus;
import com.papertrade.api.exception.DuplicateUsernameException;
import com.papertrade.api.exception.EmptyPatchRequestException;
import com.papertrade.api.exception.InvalidBrokerageException;
import com.papertrade.api.exception.UserNotFoundException;
import com.papertrade.api.logging.UserAuditLog;
import com.papertrade.api.model.request.PatchUserRequest;
import com.papertrade.api.model.request.RegisterUserRequest;
import com.papertrade.api.model.response.RealisedPnlSummaryResponse;
import com.papertrade.api.model.response.RegisterUserResponse;
import com.papertrade.api.model.response.UserDetailResponse;
import com.papertrade.api.model.response.UserListResponse;
import com.papertrade.api.model.response.UserResponse;
import com.papertrade.api.repository.TransactionRepository;
import com.papertrade.api.repository.UserProfileRepository;
import com.papertrade.api.repository.UserRepository;
import com.papertrade.api.user.BrokeragePolicy;
import com.papertrade.api.user.query.UserListQuery;
import com.papertrade.api.user.query.UserListQueryParser;
import com.papertrade.api.user.query.UserListQueryValidator;
import com.papertrade.api.user.query.UserListSortMapper;
import com.papertrade.api.user.query.UserSpecificationBuilder;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserAuditLog userAuditLog;
    private final UserSpecificationBuilder userSpecificationBuilder;
    private final UserListQueryParser userListQueryParser;
    private final UserListQueryValidator userListQueryValidator;
    private final TransactionRepository transactionRepository;
    private final UserHoldingService userHoldingService;
    private final Clock clock;

    public UserService(
            UserRepository userRepository,
            UserProfileRepository userProfileRepository,
            PasswordEncoder passwordEncoder,
            UserAuditLog userAuditLog,
            UserSpecificationBuilder userSpecificationBuilder,
            UserListQueryParser userListQueryParser,
            UserListQueryValidator userListQueryValidator,
            TransactionRepository transactionRepository,
            UserHoldingService userHoldingService,
            Clock clock) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.userAuditLog = userAuditLog;
        this.userSpecificationBuilder = userSpecificationBuilder;
        this.userListQueryParser = userListQueryParser;
        this.userListQueryValidator = userListQueryValidator;
        this.transactionRepository = transactionRepository;
        this.userHoldingService = userHoldingService;
        this.clock = clock;
    }

    @Transactional
    public RegisterUserResponse register(RegisterUserRequest request, Long onboardedByAdminId) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            userAuditLog.registrationRejected(username, "username_taken");
            throw new DuplicateUsernameException(username);
        }

        BrokerageType brokerageType = BrokeragePolicy.resolveType(request.brokerageType());
        BigDecimal brokerageValue = BrokeragePolicy.resolveValue(request.brokerageValue());
        try {
            BrokeragePolicy.validate(brokerageType, brokerageValue);
        } catch (InvalidBrokerageException ex) {
            userAuditLog.registrationRejected(username, "invalid_brokerage");
            throw ex;
        }

        Instant onboardingDate = Instant.now();
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(Role.USER);
        user.setOnboardedBy(onboardedByAdminId);
        user.setOnboardingDate(onboardingDate);
        user = userRepository.save(user);

        UserStatus status = request.status() != null ? request.status() : UserStatus.active;
        UserProfile profile = new UserProfile();
        profile.setUser(user);
        profile.setFirstName(request.firstName().trim());
        profile.setLastName(request.lastName().trim());
        profile.setDateOfBirth(request.dateOfBirth());
        profile.setContactNumber(normalizeOptional(request.contactNumber()));
        profile.setEmail(normalizeOptional(request.email()));
        profile.setStatus(status);
        profile.setBrokerageType(brokerageType);
        profile.setBrokerageValue(brokerageValue);
        userProfileRepository.save(profile);

        userAuditLog.userOnboarded(user.getUserId(), user.getUsername(), onboardedByAdminId);

        return toResponse(user, profile);
    }

    @Transactional
    public RegisterUserResponse patchUser(Long userId, PatchUserRequest request, Long updatedByAdminId) {
        if (!request.hasAnyUpdate()) {
            throw new EmptyPatchRequestException();
        }

        User user = userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        UserProfile profile = userProfileRepository
                .findByUser_UserId(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        // A partial brokerage update must still satisfy the rules when combined with the stored half,
        // e.g. raising only the value above 100 on a PERCENTAGE user.
        if (request.brokerageType() != null || request.brokerageValue() != null) {
            BrokeragePolicy.validate(
                    request.brokerageType() != null ? request.brokerageType() : profile.getBrokerageType(),
                    request.brokerageValue() != null ? request.brokerageValue() : profile.getBrokerageValue());
        }

        List<String> updatedFields = new ArrayList<>();
        if (request.password() != null) {
            user.setPassword(passwordEncoder.encode(request.password()));
            updatedFields.add("password");
        }
        if (request.firstName() != null) {
            profile.setFirstName(request.firstName().trim());
            updatedFields.add("firstName");
        }
        if (request.lastName() != null) {
            profile.setLastName(request.lastName().trim());
            updatedFields.add("lastName");
        }
        if (request.dateOfBirth() != null) {
            profile.setDateOfBirth(request.dateOfBirth());
            updatedFields.add("dateOfBirth");
        }
        if (request.contactNumber() != null) {
            profile.setContactNumber(normalizeOptional(request.contactNumber()));
            updatedFields.add("contactNumber");
        }
        if (request.email() != null) {
            profile.setEmail(normalizeOptional(request.email()));
            updatedFields.add("email");
        }
        if (request.status() != null) {
            profile.setStatus(request.status());
            updatedFields.add("status");
        }
        if (request.brokerageType() != null) {
            profile.setBrokerageType(request.brokerageType());
            updatedFields.add("brokerageType");
        }
        if (request.brokerageValue() != null) {
            profile.setBrokerageValue(request.brokerageValue());
            updatedFields.add("brokerageValue");
        }

        userRepository.save(user);
        userProfileRepository.save(profile);
        userAuditLog.userUpdated(userId, updatedByAdminId, String.join(",", updatedFields));

        return toResponse(user, profile);
    }

    @Transactional(readOnly = true)
    public UserDetailResponse getUserById(Long userId, Long requestedByAdminId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        UserProfile profile = userProfileRepository
                .findByUser_UserId(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        user.setProfile(profile);
        userAuditLog.userViewed(userId, requestedByAdminId);
        return new UserDetailResponse(toUserResponse(user), userHoldingService.getUnrealisedPnlSummary(userId));
    }

    @Transactional(readOnly = true)
    public RealisedPnlSummaryResponse getRealisedPnlSummary(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
        Instant now = clock.instant();
        Instant startOfTodayUtc = LocalDate.ofInstant(now, ZoneOffset.UTC)
                .atStartOfDay()
                .toInstant(ZoneOffset.UTC);

        return new RealisedPnlSummaryResponse(
                userId,
                sumRealisedPnl(userId, startOfTodayUtc, now),
                sumRealisedPnl(userId, now.minusSeconds(7L * 24 * 60 * 60), now),
                sumRealisedPnl(userId, now.minusSeconds(30L * 24 * 60 * 60), now),
                sumRealisedPnl(userId, now.minusSeconds(365L * 24 * 60 * 60), now));
    }

    @Transactional(readOnly = true)
    public UserListResponse listUsers(HttpServletRequest request, int page, int size, Long requestedByAdminId) {
        UserListQuery query = userListQueryParser.parse(request, page, size);
        userListQueryValidator.validate(query);
        Specification<User> specification = userSpecificationBuilder.build(query);
        Pageable pageable = PageRequest.of(query.page(), query.size(), UserListSortMapper.toSort(query.sorts()));
        Page<User> pageResult = userRepository.findAll(specification, pageable);
        userAuditLog.usersListed(requestedByAdminId, query.page(), query.size(), pageResult.getTotalElements(), query.filters().size());
        List<UserResponse> content = pageResult.getContent().stream().map(this::toUserResponse).toList();
        return new UserListResponse(content, pageResult.getNumber(), pageResult.getSize(), pageResult.getTotalElements(), pageResult.getTotalPages());
    }

    private UserResponse toUserResponse(User user) {
        UserProfile profile = user.getProfile();
        return new UserResponse(
                user.getUserId(),
                user.getUsername(),
                user.getRole(),
                profile != null ? profile.getFirstName() : null,
                profile != null ? profile.getLastName() : null,
                profile != null ? profile.getEmail() : null,
                profile != null ? profile.getContactNumber() : null,
                profile != null ? profile.getDateOfBirth() : null,
                user.getOnboardingDate(),
                user.getOnboardedBy(),
                profile != null ? profile.getStatus() : null,
                profile != null ? profile.getBrokerageType() : null,
                profile != null ? profile.getBrokerageValue() : null);
    }

    private static RegisterUserResponse toResponse(User user, UserProfile profile) {
        return new RegisterUserResponse(
                user.getUserId(),
                user.getUsername(),
                user.getRole(),
                user.getOnboardedBy(),
                user.getOnboardingDate(),
                profile.getFirstName(),
                profile.getLastName(),
                profile.getDateOfBirth(),
                profile.getContactNumber(),
                profile.getEmail(),
                profile.getStatus(),
                profile.getBrokerageType(),
                profile.getBrokerageValue());
    }

    private static String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private BigDecimal sumRealisedPnl(Long userId, Instant fromInclusive, Instant toInclusive) {
        BigDecimal total = transactionRepository.sumRealisedPnlForUserSellsBetween(
                userId, TransactionType.SELL, fromInclusive, toInclusive);
        if (total == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }
}
