package com.example.sharemebackend.services;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.sharemebackend.dto.users.*;
import com.example.sharemebackend.entity.User;
import com.example.sharemebackend.entity.UserFollows;
import com.example.sharemebackend.entity.UserRole;
import com.example.sharemebackend.entity.UserStatus;
import com.example.sharemebackend.exception.DuplicateException;
import com.example.sharemebackend.mappers.PostLikesMapper;
import com.example.sharemebackend.mappers.PostSavesMapper;
import com.example.sharemebackend.mappers.UserFollowsMapper;
import com.example.sharemebackend.mappers.UsersMapper;
import com.example.sharemebackend.messaging.MessageService;
import com.example.sharemebackend.notifications.payloads.FollowNotificationPayload;
import com.example.sharemebackend.security.CurrentUser;
import com.example.sharemebackend.security.CurrentUserProvider;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class UsersService {
    private final UsersMapper usersMapper;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUserProvider;
    private final PostLikesMapper postLikesMapper;
    private final PostSavesMapper postSavesMapper;
    private final UserFollowsMapper userFollowsMapper;
    private final MessageService messageService;

    public UsersService(
            UsersMapper usersMapper,
            PasswordEncoder passwordEncoder,
            CurrentUserProvider currentUserProvider,
            PostLikesMapper postLikesMapper,
            PostSavesMapper postSavesMapper,
            UserFollowsMapper userFollowsMapper,
            MessageService messageService
    ) {
        this.usersMapper = usersMapper;
        this.passwordEncoder = passwordEncoder;
        this.currentUserProvider = currentUserProvider;
        this.postLikesMapper = postLikesMapper;
        this.postSavesMapper = postSavesMapper;
        this.userFollowsMapper = userFollowsMapper;
        this.messageService = messageService;
    }

    public UserResponse createUser(@NonNull UserCreateRequest request) {
        LocalDateTime now = LocalDateTime.now();

        if (isDuplicate(request.username(), "username")) {
            throw new DuplicateException("用户名");
        }

        if (isDuplicate(request.email(), "email")) {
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
                .eq(UserFollows::getFollowerId, currentUser.id()));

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

    public UserDetailResponse getUserDetail(Long userId) {
        User targetUser = usersMapper.selectById(userId);
        CurrentUser currentUser = currentUserProvider.getCurrentUserOrNull();
        if (targetUser == null || targetUser.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "当前用户不存在");
        }

        // 粉丝多少
        long followersCount = userFollowsMapper.selectCount(new LambdaQueryWrapper<UserFollows>()
                .eq(UserFollows::getFollowingId, userId));
        // 关注多少
        long followingCount = userFollowsMapper.selectCount(new LambdaQueryWrapper<UserFollows>()
                .eq(UserFollows::getFollowerId, userId));
        Boolean isFollowing = null;
        if (currentUser != null) {
            isFollowing = userFollowsMapper.exists(new LambdaQueryWrapper<UserFollows>()
                    .eq(UserFollows::getFollowingId, userId)
                    .eq(UserFollows::getFollowerId, currentUser.id())
            );
        }

        return new UserDetailResponse(
                targetUser.getUsername(),
                targetUser.getNickname(),
                targetUser.getBio(),
                followersCount,
                followingCount,
                isFollowing
        );
    }

    // 关注or取消关注
    @Transactional
    public FollowActionResponse followOrUnfollow(Long followingId, FollowActions action) {
        long followerId = currentUserProvider.getCurrentUser().id();
        LocalDateTime now = LocalDateTime.now();

        switch (action) {
            case FOLLOW -> {
                if(checkFollowing(followingId)){
                    throw new IllegalArgumentException("该用户已被关注");
                }
                if(!checkUserIsActive(followingId)){
                    throw new IllegalArgumentException("关注用户不可用");
                }
                UserFollows uf = new UserFollows(followerId, followingId, now);
                int row = userFollowsMapper.insert(uf);

                if (row != 1) {
                    throw new IllegalStateException("关注失败");
                }
                messageService.addNotificationMessage(new FollowNotificationPayload(followingId, followerId));
            }
            case UNFOLLOW -> {
               int deleted = userFollowsMapper.delete(new LambdaQueryWrapper<UserFollows>()
                        .eq(UserFollows::getFollowerId, followerId)
                        .eq(UserFollows::getFollowingId,followingId)
                );
                if (deleted != 1) {
                    throw new IllegalStateException("取消关注失败");
                }
            }
            default -> throw new IllegalArgumentException("不支持的follow操作");
        }
        return new FollowActionResponse(
                followingId,
                followerId,
                action
        );
    }

    // 查看字段里面有没有重复的
    private Boolean isDuplicate(
            String value,
            String fieldName
    ) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<User>();
        switch (fieldName) {
            case "email" -> queryWrapper.eq(User::getEmail, value);
            case "username" -> queryWrapper.eq(User::getUsername, value);
            default -> throw new IllegalArgumentException("检查重复字段错误:" + fieldName);
        }
        return usersMapper.exists(queryWrapper);
    }

    // 将entity转换成user的dto
    private UserResponse toUserResponse(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getNickname(), user.getAvatarUrl());
    }

    // 检查是否已经关注了
    private Boolean checkFollowing(Long followingId){
       long followerId = currentUserProvider.getCurrentUser().id();

       return userFollowsMapper.exists(new LambdaQueryWrapper<UserFollows>()
               .eq(UserFollows::getFollowingId,followingId)
               .eq(UserFollows::getFollowerId,followerId)
       );
    }
    // 检查用户是否可用
    private Boolean checkUserIsActive(Long userId){
        return usersMapper.exists(new LambdaQueryWrapper<User>()
                .eq(User::getId,userId)
                .eq(User::getStatus,"ACTIVE")
        );
    }
}
