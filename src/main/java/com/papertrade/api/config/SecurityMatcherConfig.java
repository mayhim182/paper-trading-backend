package com.papertrade.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration
public class SecurityMatcherConfig {

    @Bean
    RequestMatcher publicEndpointsMatcher() {
        return new OrRequestMatcher(
                new AntPathRequestMatcher("/auth/login", HttpMethod.POST.name()),
                new AntPathRequestMatcher("/error"));
    }
}
