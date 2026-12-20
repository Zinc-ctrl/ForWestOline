package org.example.todolist;

import com.jayway.jsonpath.JsonPath;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;

import javax.crypto.SecretKey;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AuthSecurityIntegrationTest extends IntegrationTestSupport {

    @Value("${jwt.secret-key}")
    private String jwtSecret;

    @Test
    void frontendIsPublicAndProtectedApiRejectsMissingToken() throws Exception {
        HttpResponse<String> page = getPage("/");
        assertThat(page.statusCode()).isEqualTo(200);
        assertThat(page.body())
                .contains("<title>TodoList")
                .contains("id=\"login-form\"")
                .contains("src=\"/app.js\"");

        assertThat(getPage("/app.js").statusCode()).isEqualTo(200);
        assertThat(getPage("/styles.css").statusCode()).isEqualTo(200);
        assertThat(getPage("/favicon.svg").statusCode()).isEqualTo(200);

        assertError(request(HttpMethod.GET, "/user/info", null, null),
                401, "未登录或登录已失效");
        assertError(request(HttpMethod.GET, "/todo/list", null, null),
                401, "未登录或登录已失效");
        assertError(request(HttpMethod.POST, "/user/logout", null, null),
                401, "未登录或登录已失效");
    }

    @Test
    void registerLoginProfileAndNicknameFlow() throws Exception {
        HttpResponse<String> registerResponse = register("profile_user", PASSWORD);
        assertThat(registerResponse.statusCode()).isEqualTo(200);
        assertThat(JsonPath.<Integer>read(registerResponse.body(), "$.code")).isEqualTo(200);

        HttpResponse<String> loginResponse = login("profile_user", PASSWORD);
        assertThat(loginResponse.statusCode())
                .as("login response: %s", loginResponse.body())
                .isEqualTo(200);
        assertThat(JsonPath.<String>read(loginResponse.body(), "$.data.token")).isNotBlank();
        assertThat(JsonPath.<String>read(loginResponse.body(), "$.data.user.nickname"))
                .isEqualTo("默认用户");

        Map<String, Object> loginUser = JsonPath.read(loginResponse.body(), "$.data.user");
        assertThat(loginUser)
                .containsKeys("id", "username", "nickname")
                .doesNotContainKey("password");

        String token = JsonPath.read(loginResponse.body(), "$.data.token");

        HttpResponse<String> duplicate = register("profile_user", PASSWORD);
        assertError(duplicate, 409, "用户名已存在");

        HttpResponse<String> infoResponse = request(HttpMethod.GET, "/user/info", token, null);
        assertThat(infoResponse.statusCode()).isEqualTo(200);
        Map<String, Object> info = JsonPath.read(infoResponse.body(), "$.data");
        assertThat(info)
                .containsEntry("username", "profile_user")
                .doesNotContainKey("password");

        HttpResponse<String> nicknameResponse = request(HttpMethod.PUT, "/user/nickname", token,
                """
                {"nickname":"新的昵称"}
                """);
        assertThat(nicknameResponse.statusCode()).isEqualTo(200);
        assertThat(JsonPath.<String>read(nicknameResponse.body(), "$.data.nickname"))
                .isEqualTo("新的昵称");

        HttpResponse<String> infoAfterUpdate = request(HttpMethod.GET, "/user/info", token, null);
        assertThat(JsonPath.<String>read(infoAfterUpdate.body(), "$.data.nickname"))
                .isEqualTo("新的昵称");

        assertError(request(HttpMethod.PUT, "/user/nickname", token,
                        """
                        {"nickname":"   "}
                        """),
                400, "昵称不能为空");
    }

    @Test
    void loginFailureUsesSameMessageForUnknownUserAndWrongPassword() throws Exception {
        assertThat(register("login_case", PASSWORD).statusCode()).isEqualTo(200);

        HttpResponse<String> wrongPassword = login("login_case", "wrongPassword1");
        HttpResponse<String> unknownUser = login("unknown_user", "wrongPassword1");

        assertError(wrongPassword, 401, "用户名或密码错误");
        assertError(unknownUser, 401, "用户名或密码错误");
        assertThat(JsonPath.<String>read(wrongPassword.body(), "$.msg"))
                .isEqualTo(JsonPath.read(unknownUser.body(), "$.msg"));
    }

    @Test
    void registrationAndLoginValidationRejectInvalidInput() throws Exception {
        String[] invalidRegistrations = {
                "{}",
                """
                {"username":"ab","password":"password123"}
                """,
                """
                {"username":"bad name","password":"password123"}
                """,
                """
                {"username":"valid_user","password":"short"}
                """,
                """
                {"username":"valid_user","password":"password123","nickname":"%s"}
                """.formatted("a".repeat(51))
        };

        for (String body : invalidRegistrations) {
            assertError(request(HttpMethod.POST, "/user/register", null, body),
                    400, null);
        }

        assertError(request(HttpMethod.POST, "/user/login", null,
                        """
                        {"username":"","password":""}
                        """),
                400, null);
    }

    @Test
    void logoutInvalidatesAllExistingTokens() throws Exception {
        Session firstSession = createSession("logout_user");
        Session secondSession = loginSession("logout_user", PASSWORD);

        assertThat(request(HttpMethod.GET, "/user/info", firstSession.token(), null).statusCode())
                .isEqualTo(200);

        HttpResponse<String> logoutResponse =
                request(HttpMethod.POST, "/user/logout", firstSession.token(), null);
        assertThat(logoutResponse.statusCode()).isEqualTo(200);
        assertThat(JsonPath.<Integer>read(logoutResponse.body(), "$.code")).isEqualTo(200);
        assertThat((Object) JsonPath.read(logoutResponse.body(), "$.data")).isNull();

        assertError(request(HttpMethod.GET, "/user/info", firstSession.token(), null),
                401, "未登录或登录已失效");
        assertError(request(HttpMethod.GET, "/user/info", secondSession.token(), null),
                401, "未登录或登录已失效");

        Session refreshed = loginSession("logout_user", PASSWORD);
        assertThat(request(HttpMethod.GET, "/user/info", refreshed.token(), null).statusCode())
                .isEqualTo(200);
    }

    @Test
    void passwordChangeInvalidatesOldTokensAndOldPassword() throws Exception {
        Session firstSession = createSession("password_user");
        Session secondSession = loginSession("password_user", PASSWORD);
        String newPassword = "newPassword456";

        assertError(request(HttpMethod.PUT, "/user/password", firstSession.token(),
                        """
                        {"oldPassword":"notThePassword","newPassword":"%s"}
                        """.formatted(newPassword)),
                400, "原密码错误");

        assertThat(request(HttpMethod.GET, "/user/info", firstSession.token(), null).statusCode())
                .isEqualTo(200);

        HttpResponse<String> changeResponse =
                request(HttpMethod.PUT, "/user/password", firstSession.token(),
                        """
                        {"oldPassword":"%s","newPassword":"%s"}
                        """.formatted(PASSWORD, newPassword));
        assertThat(changeResponse.statusCode()).isEqualTo(200);

        assertError(request(HttpMethod.GET, "/user/info", firstSession.token(), null),
                401, "未登录或登录已失效");
        assertError(request(HttpMethod.GET, "/user/info", secondSession.token(), null),
                401, "未登录或登录已失效");

        assertError(login("password_user", PASSWORD), 401, "用户名或密码错误");
        assertThat(login("password_user", newPassword).statusCode()).isEqualTo(200);
    }

    @Test
    void expiredAndMalformedTokensAreRejected() throws Exception {
        Session session = createSession("expired_user");

        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        String expiredToken = Jwts.builder()
                .subject(String.valueOf(session.userId()))
                .claim("ver", 0)
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(key)
                .compact();

        assertError(request(HttpMethod.GET, "/user/info", expiredToken, null),
                401, "未登录或登录已失效");
        assertError(request(HttpMethod.GET, "/user/info", "not-a-jwt", null),
                401, "未登录或登录已失效");
    }
}
