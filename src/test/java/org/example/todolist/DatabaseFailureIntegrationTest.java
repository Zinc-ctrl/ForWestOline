package org.example.todolist;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;

import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:todo_test_db_failure;MODE=MySQL;DATABASE_TO_LOWER=TRUE;NON_KEYWORDS=USER;DB_CLOSE_DELAY=-1"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class DatabaseFailureIntegrationTest extends IntegrationTestSupport {

    @Test
    void databaseFailureReturnsFailureInsteadOfFakeSuccess() throws Exception {
        Session session = createSession("db_failure_user");
        jdbcTemplate.execute("DROP TABLE todo");

        HttpResponse<String> createResponse = request(HttpMethod.POST, "/todo", session.token(),
                """
                {"title":"数据库失败场景","description":"表已被删除"}
                """);
        assertError(createResponse, 500, "数据库操作失败");
        assertThat(createResponse.body()).doesNotContain("\"code\":200");

        HttpResponse<String> listResponse =
                request(HttpMethod.GET, "/todo/list", session.token(), null);
        assertError(listResponse, 500, "数据库操作失败");
    }
}
