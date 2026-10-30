package com.example.sharemebackend.services;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.sharemebackend.dto.users.UserCreateRequest;
import com.example.sharemebackend.dto.users.UserResponse;
import com.example.sharemebackend.entity.User;
import com.example.sharemebackend.entity.UserRole;
import com.example.sharemebackend.entity.UserStatus;
import com.example.sharemebackend.exception.DuplicateException;
import com.example.sharemebackend.mappers.UsersMapper;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class UsersService {
    private final UsersMapper usersMapper;

    public UsersService (
            UsersMapper usersMapper
    ){
        this.usersMapper = usersMapper;
    }

    public UserResponse createUser(@NonNull UserCreateRequest request){
        LocalDateTime now = LocalDateTime.now();

        if(isDuplicate(request.username(),"username")){
            throw new DuplicateException("用户名");
        }

        if(isDuplicate(request.email(),"email")){
            throw new DuplicateException("Email");
        }

        User newUser = new User(
                request.username(),
                request.password(),
                request.email(),
                request.nickname(),
                null,
                UserStatus.ACTIVE,
                null,
                now,
                UserRole.USER,
                null
        );

        int row = usersMapper.insert(newUser);

        if (row != 1) {
            throw new IllegalStateException("创建用户失败");
        }
        // usersMapper.insert(newUser);会把自增的id自动返回给newUser
        return toUserResponse(newUser);

    }

    // 查看字段里面有没有重复的
    private Boolean isDuplicate(
            String value,
            String fieldName
    ){
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<User>();
        switch (fieldName){
            case "email" -> queryWrapper.eq(User::getEmail,value);
            case "username" -> queryWrapper.eq(User::getUsername,value);
            default -> throw new IllegalArgumentException("检查重复字段错误:"+fieldName);
        }
        return usersMapper.exists(queryWrapper);
    }

    // 将entity转换成user的dto
    private UserResponse toUserResponse(User user){
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getNickname(),user.getAvatarUrl());
    }
}
