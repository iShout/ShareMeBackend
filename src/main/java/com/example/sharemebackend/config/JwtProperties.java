package com.example.sharemebackend.config;


import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        String issuer,
        String secret,
        Duration accessTokenTtl
) {
    public JwtProperties {
        if(!StringUtils.hasText(issuer)){
            throw new IllegalArgumentException("app.jwt.issuer 不能为空");
        }

        if (!StringUtils.hasText(secret)) {
            throw new IllegalArgumentException(
                    "app.jwt.secret 不能为空"
            );
        }

        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException(
                    "app.jwt.secret 至少需要32字节"
            );
        }

        if (accessTokenTtl == null
                || accessTokenTtl.isZero()
                || accessTokenTtl.isNegative()) {
            throw new IllegalArgumentException(
                    "app.jwt.access-token-ttl 必须大于0"
            );
        }
    }
}
