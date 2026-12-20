package org.example.todolist.dto;

//数据传输对象
public class LoginVO {
    private String token;
    private UserDTO user;

    public String getToken() {
        return token;
    }
    public void setToken(String token) {
        this.token = token;
    }
    public UserDTO getUser() {
        return user;
    }
    public void setUser(UserDTO user) {
        this.user = user;
    }
}
