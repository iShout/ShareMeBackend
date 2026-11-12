package com.example.sharemebackend.controller;

import com.example.sharemebackend.dto.images.ImageReadResult;
import com.example.sharemebackend.dto.users.*;
import com.example.sharemebackend.services.ImageSavingService;
import com.example.sharemebackend.services.UsersService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/user")
public class UserController {
    private final UsersService usersService;
    private final ImageSavingService imageSavingService;

    public UserController(
            UsersService usersService,
            ImageSavingService imageSavingService
    ){
        this.usersService = usersService;
        this.imageSavingService = imageSavingService;
    }

    @PostMapping("/create")
    public UserResponse createUser(
            @Valid @RequestBody
            UserCreateRequest request
    ){
        return usersService.createUser(request);
    }

    @GetMapping("/{id}/avatar")
    public ResponseEntity<Resource> loadAvatar(
            @PathVariable("id") Long id
    ){
        ImageReadResult result =  this.imageSavingService.loadAvatar(id);
        return ResponseEntity.ok()
                .contentType(
                        MediaTypeFactory.getMediaType(result.resource())
                                .orElse(MediaType.APPLICATION_OCTET_STREAM)
                )
                .cacheControl(result.cacheControl())
                .eTag(result.etag())
                .varyBy(HttpHeaders.AUTHORIZATION)
                .body(result.resource());
    }

    @PostMapping(
            value = "/uploadAvatar",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public UploadAvatarResponse uploadAvatar (
            @RequestParam("file")MultipartFile file
            ){
        return imageSavingService.uploadAvatar(file);
    }

    @GetMapping("/meDetail")
    public MeDetailResponse getMeDetail(){
        return usersService.getMeDetail();
    }

    @GetMapping("/{id}/detail")
    public UserDetailResponse getUserDetail(
            @PathVariable("id")
            Long id
    ){
        return usersService.getUserDetail(id);
    }

    //关注
    @PutMapping("/{id}/follow")
    public FollowActionResponse follow(
            @PathVariable("id")
            Long followingId
    ){
        return usersService.followOrUnfollow(followingId,FollowActions.FOLLOW);
    }

    //取关
    @DeleteMapping("/{id}/unfollow")
    public FollowActionResponse unfollow(
            @PathVariable("id")
            Long followingId
    ){
        return usersService.followOrUnfollow(followingId,FollowActions.UNFOLLOW);
    }
}
