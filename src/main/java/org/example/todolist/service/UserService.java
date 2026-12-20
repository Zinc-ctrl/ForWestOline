package org.example.todolist.service;

import com.baomidou.mybatisplus.spring.service.IService;
import org.example.todolist.dto.LoginRequest;
import org.example.todolist.dto.LoginVO;
import org.example.todolist.dto.RegisterRequest;
import org.example.todolist.dto.UpdateNicknameRequest;
import org.example.todolist.dto.UpdatePasswordRequest;
import org.example.todolist.dto.UserDTO;
import org.example.todolist.entity.User;

public interface UserService extends IService<User> {
    void register(RegisterRequest request);
    LoginVO login(LoginRequest request);
    UserDTO getUserInfo();
    UserDTO updateNickname(UpdateNicknameRequest request);
    void updatePassword(UpdatePasswordRequest request);
    void logout();
}
