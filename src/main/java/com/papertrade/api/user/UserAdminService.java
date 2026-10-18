package com.papertrade.api.user;

import com.papertrade.api.domain.User;
import com.papertrade.api.domain.UserProfile;
import com.papertrade.api.enums.UserStatus;
import com.papertrade.api.repository.UserProfileRepository;
import com.papertrade.api.repository.UserRepository;
import com.papertrade.api.user.dto.UserListItemResponse;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserAdminService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;

    public UserAdminService(UserRepository userRepository, UserProfileRepository userProfileRepository) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
    }

    @Transactional(readOnly = true)
    public List<UserListItemResponse> listUsers() {
        return userRepository.findAll(Sort.by("userId")).stream().map(this::toListItem).toList();
    }

    private UserListItemResponse toListItem(User user) {
        UserStatus status = userProfileRepository
                .findByUser_UserId(user.getUserId())
                .map(UserProfile::getStatus)
                .orElse(UserStatus.inactive);
        return new UserListItemResponse(user.getUserId(), user.getUsername(), user.getRole(), status);
    }
}
