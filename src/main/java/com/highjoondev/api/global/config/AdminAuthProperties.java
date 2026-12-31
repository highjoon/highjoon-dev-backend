package com.highjoondev.api.global.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("highjoon-dev.admin")
public record AdminAuthProperties(String googleClientId, String email) {}
