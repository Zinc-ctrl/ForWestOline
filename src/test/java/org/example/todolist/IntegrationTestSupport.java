package org.example.todolist;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class IntegrationTestSupport {

    protected static final String PASSWORD = "password123";

    @Value("${local.server.port}")
    protected int port;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    protected final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @BeforeEach
    void resetDatabase() {
        jdbcTemplate.update("DELETE FROM todo");
        jdbcTemplate.update("DELETE FROM user");
    }

    protected HttpResponse<String> request(HttpMethod method,
                                           String path,
                                           String token,
                                           String body) throws Exception {
        return send(method, path, token, body, "application/json");
    }

    protected HttpResponse<String> getPage(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri(path))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "text/html,application/xhtml+xml")
                .GET()
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> send(HttpMethod method,
                                      String path,
                                      String token,
                                      String body,
                                      String accept) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", accept);

        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            builder.header("Content-Type", "application/json");
            builder.method(method.name(), HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        } else {
            builder.method(method.name(), HttpRequest.BodyPublishers.noBody());
        }
        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    protected HttpResponse<String> register(String username, String password) throws Exception {
        return request(HttpMethod.POST, "/user/register", null,
                """
                {"username":"%s","password":"%s"}
                """.formatted(username, password));
    }

    protected HttpResponse<String> register(String username, String password, String nickname) throws Exception {
        return request(HttpMethod.POST, "/user/register", null,
                """
                {"username":"%s","password":"%s","nickname":"%s"}
                """.formatted(username, password, nickname));
    }

    protected HttpResponse<String> login(String username, String password) throws Exception {
        return request(HttpMethod.POST, "/user/login", null,
                """
                {"username":"%s","password":"%s"}
                """.formatted(username, password));
    }

    protected Session createSession(String username) throws Exception {
        HttpResponse<String> registerResponse = register(username, PASSWORD);
        assertThat(registerResponse.statusCode())
                .as("register response: %s", registerResponse.body())
                .isEqualTo(200);
        return loginSession(username, PASSWORD);
    }

    protected Session loginSession(String username, String password) throws Exception {
        HttpResponse<String> response = login(username, password);
        assertThat(response.statusCode())
                .as("login response: %s", response.body())
                .isEqualTo(200);

        String token = JsonPath.read(response.body(), "$.data.token");
        Number userId = JsonPath.read(response.body(), "$.data.user.id");
        return new Session(token, userId.longValue());
    }

    protected String loginToken(String username, String password) throws Exception {
        return loginSession(username, password).token();
    }

    protected long createTodo(String token, String title) throws Exception {
        HttpResponse<String> response = request(HttpMethod.POST, "/todo", token,
                """
                {"title":"%s","description":"测试待办内容"}
                """.formatted(title));
        assertThat(response.statusCode())
                .as("create todo response: %s", response.body())
                .isEqualTo(200);
        Number id = JsonPath.read(response.body(), "$.data.id");
        return id.longValue();
    }

    protected void assertError(HttpResponse<String> response, int status, String message) {
        assertThat(response.statusCode())
                .as("HTTP status, body: %s", response.body())
                .isEqualTo(status);
        assertThat(JsonPath.<Integer>read(response.body(), "$.code"))
                .as("response body: %s", response.body())
                .isEqualTo(status);
        if (message != null) {
            assertThat(JsonPath.<String>read(response.body(), "$.msg"))
                    .isEqualTo(message);
        }
        assertThat(response.body()).contains("\"data\":null");
    }

    protected record Session(String token, long userId) {
    }
}
