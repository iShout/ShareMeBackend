package com.example.sharemebackend.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserProvider {
    public CurrentUser getCurrentUser(){
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if(!(authentication instanceof JwtAuthenticationToken jwtAuthentication)){
            throw new IllegalStateException("当前请求不存在已验证的JWT身份");
        }

        Jwt jwt = jwtAuthentication.getToken();

        Long userId = Long.valueOf(jwt.getSubject());

        String username = jwt.getClaimAsString("username");
        String email = jwt.getClaimAsString("email");
        String nickname = jwt.getClaimAsString("nickname");

        return new CurrentUser(userId,username,email,nickname);
    }

    public CurrentUser getCurrentUserOrNull() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            return getCurrentUser();
        }

        return null;
    }
}
