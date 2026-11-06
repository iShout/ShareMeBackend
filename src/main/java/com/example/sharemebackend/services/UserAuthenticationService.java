package com.example.sharemebackend.services;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.sharemebackend.dto.LoginRequest;
import com.example.sharemebackend.dto.LoginResponse;
import com.example.sharemebackend.dto.users.MeDetailResponse;
import com.example.sharemebackend.entity.User;
import com.example.sharemebackend.entity.UserStatus;
import com.example.sharemebackend.exception.InvalidCredentialsException;
import com.example.sharemebackend.mappers.UsersMapper;
import com.example.sharemebackend.security.CurrentUser;
import com.example.sharemebackend.security.CurrentUserProvider;
import com.example.sharemebackend.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserAuthenticationService {
    private final PasswordEncoder passwordEncoder;
    private final UsersMapper usersMapper;
    private final JwtService jwtService;

    public UserAuthenticationService(
            PasswordEncoder passwordEncoder,
            UsersMapper usersMapper,
            JwtService jwtService

    ) {
        this.passwordEncoder = passwordEncoder;
        this.usersMapper = usersMapper;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        LambdaQueryWrapper<User> query = new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.username())
                .or()
                .eq(User::getEmail, request.username());
        User user = usersMapper.selectOne(query);

        if (user == null) {
            throw new InvalidCredentialsException();
        }

        if (UserStatus.DISABLED.equals(user.getStatus())) {
            throw new InvalidCredentialsException();
        }

        boolean pwdMatchRes = passwordEncoder.matches(request.password(), user.getPasswordHash());

        if (!pwdMatchRes) {
            throw new InvalidCredentialsException();
        }

        return jwtService.createAccessToken(user);
    }

}
