package com.example.sharemebackend.controller;


import com.example.sharemebackend.dto.LoginRequest;
import com.example.sharemebackend.dto.LoginResponse;
import com.example.sharemebackend.security.CurrentUser;
import com.example.sharemebackend.security.CurrentUserProvider;
import com.example.sharemebackend.services.UserAuthenticationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final UserAuthenticationService userAuthenticationService;
    private final CurrentUserProvider currentUserProvider;

    public AuthController(
            UserAuthenticationService userAuthenticationService,
            CurrentUserProvider currentUserProvider
    ){
        this.userAuthenticationService = userAuthenticationService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping("/login")
    public LoginResponse login(
            @Valid @RequestBody
            LoginRequest request
    ){
        return userAuthenticationService.login(request);
    }

    @GetMapping("/me")
    public CurrentUser getMe(){
        return currentUserProvider.getCurrentUser();
    }


}
