package org.example.todolist.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.example.todolist.common.BusinessException;
import org.example.todolist.dto.LoginRequest;
import org.example.todolist.dto.LoginVO;
import org.example.todolist.dto.RegisterRequest;
import org.example.todolist.dto.UpdateNicknameRequest;
import org.example.todolist.dto.UpdatePasswordRequest;
import org.example.todolist.dto.UserDTO;
import org.example.todolist.entity.User;
import org.example.todolist.mapper.UserMapper;
import org.example.todolist.service.UserService;
import org.example.todolist.util.JwtUtil;
import org.example.todolist.util.UserContext;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public UserServiceImpl(PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public void register(RegisterRequest request) {
        if (this.lambdaQuery()
                .eq(User::getUsername, request.username())
                .one() != null) {
            throw new BusinessException(409, "用户名已存在");
        }

        User user = new User();
        user.setUsername(request.username());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setNickname(normalizeNickname(request.nickname()));
        user.setTokenVersion(0);

        try {
            if (!this.save(user)) {
                throw new BusinessException(500, "注册失败，请稍后重试");
            }
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(409, "用户名已存在");
        }
    }

    @Override
    public LoginVO login(LoginRequest request) {
        User dbUser = this.lambdaQuery()
                .eq(User::getUsername, request.username())
                .one();
        if (dbUser == null
                || !passwordEncoder.matches(request.password(), dbUser.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }

        int tokenVersion = dbUser.getTokenVersion() == null ? 0 : dbUser.getTokenVersion();
        String token = jwtUtil.generateToken(dbUser.getId(), tokenVersion);

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setUser(toDTO(dbUser));
        return vo;
    }

    @Override
    public UserDTO getUserInfo() {
        return toDTO(requireCurrentUser());
    }

    @Override
    public UserDTO updateNickname(UpdateNicknameRequest request) {
        User user = requireCurrentUser();
        String nickname = request.nickname().trim();//记录类，取昵称，删空格
        if (nickname.isEmpty()) {
            throw new BusinessException(400, "昵称不能为空");
        }

        boolean updated = this.lambdaUpdate()
                .eq(User::getId, user.getId())
                .set(User::getNickname, nickname)
                .update();
        if (!updated) {
            throw new BusinessException(500, "修改失败，请稍后重试");
        }

        user.setNickname(nickname);
        return toDTO(user);
    }

    @Override
    public void updatePassword(UpdatePasswordRequest request) {
        User user = requireCurrentUser();
        if (!passwordEncoder.matches(request.oldPassword(), user.getPassword())) {
            throw new BusinessException(400, "原密码错误");
        }

        boolean updated = this.lambdaUpdate()
                .eq(User::getId, user.getId())
                .set(User::getPassword, passwordEncoder.encode(request.newPassword()))
                .setSql("token_version = COALESCE(token_version, 0) + 1")
                .update();
        if (!updated) {
            throw new BusinessException(500, "修改密码失败，请稍后重试");
        }
    }

    @Override
    public void logout() {
        Long userId = requireUserId();
        boolean updated = this.lambdaUpdate()
                .eq(User::getId, userId)
                .setSql("token_version = COALESCE(token_version, 0) + 1")
                .update();
        if (!updated) {
            throw new BusinessException(401, "退出失败，请重新登录");
        }
    }

    //从数据库取出请求需要的用户
    private User requireCurrentUser() {
        Long userId = requireUserId();
        User user = this.getById(userId);
        if (user == null) {
            throw new BusinessException(401, "未登录或登录已失效");
        }
        return user;
    }

    //从上下文拿用户id
    private Long requireUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "未登录或登录已失效");
        }
        return userId;
    }

    //默认昵称
    private String normalizeNickname(String nickname) {
        if (nickname == null || nickname.isBlank()) {
            return "默认用户";
        }
        return nickname.trim();
    }

    //用户实体类转换为数据传输对象
    private UserDTO toDTO(User user) {
        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setNickname(user.getNickname());
        return dto;
    }
}
