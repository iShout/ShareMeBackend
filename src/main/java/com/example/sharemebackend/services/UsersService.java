package com.example.sharemebackend.services;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.sharemebackend.dto.users.MeDetailResponse;
import com.example.sharemebackend.dto.users.UserCreateRequest;
import com.example.sharemebackend.dto.users.UserResponse;
import com.example.sharemebackend.entity.User;
import com.example.sharemebackend.entity.UserFollows;
import com.example.sharemebackend.entity.UserRole;
import com.example.sharemebackend.entity.UserStatus;
import com.example.sharemebackend.exception.DuplicateException;
import com.example.sharemebackend.mappers.PostLikesMapper;
import com.example.sharemebackend.mappers.PostSavesMapper;
import com.example.sharemebackend.mappers.UserFollowsMapper;
import com.example.sharemebackend.mappers.UsersMapper;
import com.example.sharemebackend.security.CurrentUser;
import com.example.sharemebackend.security.CurrentUserProvider;
import org.jspecify.annotations.NonNull;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class UsersService {
    private final UsersMapper usersMapper;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUserProvider;
    private final PostLikesMapper postLikesMapper;
    private final PostSavesMapper postSavesMapper;
    private final UserFollowsMapper userFollowsMapper;

    public UsersService (
            UsersMapper usersMapper,
            PasswordEncoder passwordEncoder,
            CurrentUserProvider currentUserProvider,
            PostLikesMapper postLikesMapper,
            PostSavesMapper postSavesMapper,
            UserFollowsMapper userFollowsMapper
    ){
        this.usersMapper = usersMapper;
        this.passwordEncoder = passwordEncoder;
        this.currentUserProvider = currentUserProvider;
        this.postLikesMapper = postLikesMapper;
        this.postSavesMapper = postSavesMapper;
        this.userFollowsMapper = userFollowsMapper;
    }

    public UserResponse createUser(@NonNull UserCreateRequest request){
        LocalDateTime now = LocalDateTime.now();

        if(isDuplicate(request.username(),"username")){
            throw new DuplicateException("用户名");
        }

        if(isDuplicate(request.email(),"email")){
            throw new DuplicateException("Email");
        }

        User newUser = new User();
        newUser.setUsername(request.username());
        newUser.setEmail(request.email());
        newUser.setPasswordHash(passwordEncoder.encode(request.password()));
        newUser.setNickname(request.nickname());
        newUser.setStatus(UserStatus.ACTIVE);
        newUser.setCreatedAt(now);
        newUser.setRole(UserRole.USER);

        int row = usersMapper.insert(newUser);

        if (row != 1) {
            throw new IllegalStateException("创建用户失败");
        }
        // usersMapper.insert(newUser);会把自增的id自动返回给newUser
        return toUserResponse(newUser);

    }

    public MeDetailResponse getMeDetail() {
        CurrentUser currentUser = currentUserProvider.getCurrentUser();

        User userFull = usersMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getId, currentUser.id()));
        long likesCount = postLikesMapper.countReceivedLikes(currentUser.id());
        long savesCount = postSavesMapper.countPostSaves(currentUser.id());
        // 粉丝多少
        long followersCount = userFollowsMapper.selectCount(new LambdaQueryWrapper<UserFollows>()
                .eq(UserFollows::getFollowingId, currentUser.id()));
        // 关注多少
        long followingCount = userFollowsMapper.selectCount(new LambdaQueryWrapper<UserFollows>()
                .eq(UserFollows::getFollowerId,currentUser.id()));

        return new MeDetailResponse(
                userFull.getUsername(),
                userFull.getEmail(),
                userFull.getNickname(),
                userFull.getBio(),
                savesCount,
                likesCount,
                followersCount,
                followingCount
        );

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
