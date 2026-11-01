package com.example.sharemebackend.controller;

import com.example.sharemebackend.dto.users.UserCreateRequest;
import com.example.sharemebackend.dto.users.UserResponse;
import com.example.sharemebackend.services.UsersService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
public class UserController {
    private final UsersService usersService;

    public UserController(
            UsersService usersService
    ){
        this.usersService = usersService;
    }

    @RequestMapping("/create")
    public UserResponse createUser(
            @Valid @RequestBody
            UserCreateRequest request
    ){
        return usersService.createUser(request);
    }
}
