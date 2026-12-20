package org.example.todolist.controller;

import jakarta.validation.Valid;
import org.example.todolist.common.Result;
import org.example.todolist.dto.LoginRequest;
import org.example.todolist.dto.LoginVO;
import org.example.todolist.dto.RegisterRequest;
import org.example.todolist.dto.UpdateNicknameRequest;
import org.example.todolist.dto.UpdatePasswordRequest;
import org.example.todolist.dto.UserDTO;
import org.example.todolist.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterRequest request) {
        userService.register(request);
        return Result.success(null);
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return Result.success(userService.login(request));
    }

    @GetMapping("/info")
    public Result<UserDTO> getUserInfo() {
        return Result.success(userService.getUserInfo());
    }

    @PutMapping("/nickname")
    public Result<UserDTO> updateNickname(@Valid @RequestBody UpdateNicknameRequest request) {
        return Result.success(userService.updateNickname(request));
    }

    @PutMapping("/password")
    public Result<Void> updatePassword(@Valid @RequestBody UpdatePasswordRequest request) {
        userService.updatePassword(request);
        return Result.success(null);
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        userService.logout();
        return Result.success(null);
    }
}
