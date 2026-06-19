package com.accountsystem.controller;

import com.accountsystem.common.Result;
import com.accountsystem.dto.*;
import com.accountsystem.entity.User;
import com.accountsystem.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    
    private final UserService userService;
    
    public AuthController(UserService userService) {
        this.userService = userService;
    }
    
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = userService.login(request);
        return Result.success("登录成功", response);
    }
    
    @PostMapping("/register")
    public Result<UserDTO> register(@Valid @RequestBody RegisterRequest request) {
        UserDTO user = userService.register(request);
        return Result.success("注册成功", user);
    }
    
    @GetMapping("/info")
    public Result<UserDTO> getUserInfo(@AuthenticationPrincipal User currentUser) {
        UserDTO user = userService.getUserInfo(currentUser.getId());
        return Result.success(user);
    }
    
    @PutMapping("/profile")
    public Result<UserDTO> updateProfile(@AuthenticationPrincipal User currentUser,
                                         @Valid @RequestBody UpdateUserRequest request) {
        UserDTO user = userService.updateUser(currentUser.getId(), request);
        return Result.success("更新成功", user);
    }
    
    @PutMapping("/password")
    public Result<Void> changePassword(@AuthenticationPrincipal User currentUser,
                                       @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(currentUser.getId(), request);
        return Result.success("密码修改成功", null);
    }
}
