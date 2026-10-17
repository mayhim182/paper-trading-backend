package com.papertrade.api.security;

import com.papertrade.api.domain.UserStatus;
import com.papertrade.api.repository.UserProfileRepository;
import com.papertrade.api.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AppUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;

    public AppUserDetailsService(UserRepository userRepository, UserProfileRepository userProfileRepository) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return userRepository
                .findByUsername(username)
                .map(user -> {
                    UserStatus status = userProfileRepository
                            .findByUser_UserId(user.getUserId())
                            .map(profile -> profile.getStatus())
                            .orElse(UserStatus.inactive);
                    return new AppUserDetails(user, status);
                })
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }
}
