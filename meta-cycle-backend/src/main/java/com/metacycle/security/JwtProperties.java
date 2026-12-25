package com.metacycle.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "meta-cycle.jwt")
public record JwtProperties(String secret, long tokenValidityMinutes) {
}
