package com.papertrade.api.service;

import com.papertrade.api.domain.User;
import com.papertrade.api.domain.UserProfile;
import com.papertrade.api.enums.Role;
import com.papertrade.api.enums.UserStatus;
import com.papertrade.api.exception.DuplicateUsernameException;
import com.papertrade.api.exception.EmptyPatchRequestException;
import com.papertrade.api.exception.UserNotFoundException;
import com.papertrade.api.logging.UserAuditLog;
import com.papertrade.api.model.PatchUserRequest;
import com.papertrade.api.model.RegisterUserRequest;
import com.papertrade.api.model.RegisterUserResponse;
import com.papertrade.api.model.UpdateUserRequest;
import com.papertrade.api.model.UserListResponse;
import com.papertrade.api.model.UserResponse;
import com.papertrade.api.repository.UserProfileRepository;
import com.papertrade.api.repository.UserRepository;
import com.papertrade.api.user.query.UserListQuery;
import com.papertrade.api.user.query.UserListQueryParser;
import com.papertrade.api.user.query.UserListQueryValidator;
import com.papertrade.api.user.query.UserListSortMapper;
import com.papertrade.api.user.query.UserSpecificationBuilder;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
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

    public UserService(
            UserRepository userRepository,
            UserProfileRepository userProfileRepository,
            PasswordEncoder passwordEncoder,
            UserAuditLog userAuditLog,
            UserSpecificationBuilder userSpecificationBuilder,
            UserListQueryParser userListQueryParser,
            UserListQueryValidator userListQueryValidator) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.userAuditLog = userAuditLog;
        this.userSpecificationBuilder = userSpecificationBuilder;
        this.userListQueryParser = userListQueryParser;
        this.userListQueryValidator = userListQueryValidator;
    }

    @Transactional
    public RegisterUserResponse register(RegisterUserRequest request, Long onboardedByAdminId) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            userAuditLog.registrationRejected(username, "username_taken");
            throw new DuplicateUsernameException(username);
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

        userRepository.save(user);
        userProfileRepository.save(profile);
        userAuditLog.userUpdated(userId, updatedByAdminId, String.join(",", updatedFields));

        return toResponse(user, profile);
    }

    @Transactional(readOnly = true)
    public RegisterUserResponse getUser(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        UserProfile profile = userProfileRepository
                .findByUser_UserId(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        return toResponse(user, profile);
    }

    @Transactional
    public RegisterUserResponse replaceUser(Long userId, UpdateUserRequest request, Long updatedByAdminId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        UserProfile profile = userProfileRepository
                .findByUser_UserId(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        user.setPassword(passwordEncoder.encode(request.password()));
        profile.setFirstName(request.firstName().trim());
        profile.setLastName(request.lastName().trim());
        profile.setDateOfBirth(request.dateOfBirth());
        profile.setContactNumber(normalizeOptional(request.contactNumber()));
        profile.setEmail(normalizeOptional(request.email()));
        profile.setStatus(request.status());

        userRepository.save(user);
        userProfileRepository.save(profile);
        userAuditLog.userUpdated(userId, updatedByAdminId, "full_replace");

        return toResponse(user, profile);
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
                profile != null ? profile.getStatus() : null);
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
                profile.getStatus());
    }

    private static String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
