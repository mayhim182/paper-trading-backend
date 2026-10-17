package com.papertrade.api.security;

import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsChecker;
import org.springframework.stereotype.Component;

@Component
public class AccountStatusVerifier {

    private final UserDetailsChecker userDetailsChecker = new AccountStatusUserDetailsChecker();

    public void verify(UserDetails userDetails) {
        userDetailsChecker.check(userDetails);
    }
}
