package org.example.todolist;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TodoIntegrationTest extends IntegrationTestSupport {

    @Test
    void todoCrudFlowReturnsTimestampsAndNeverExposesOwnerField() throws Exception {
        Session session = createSession("todo_user");
        String token = session.token();

        HttpResponse<String> createResponse = request(HttpMethod.POST, "/todo", token,
                """
                {"title":"学习 HTTP","description":"整理状态码和请求方法"}
                """);
        assertThat(createResponse.statusCode())
                .as("create response: %s", createResponse.body())
                .isEqualTo(200);

        Map<String, Object> created = JsonPath.read(createResponse.body(), "$.data");
        Number idNumber = (Number) created.get("id");
        long todoId = idNumber.longValue();
        String createTime = (String) created.get("createTime");
        assertThat(created)
                .containsEntry("title", "学习 HTTP")
                .containsEntry("description", "整理状态码和请求方法")
                .containsEntry("isDone", 0)
                .doesNotContainKey("userId");
        assertThat(createTime).isNotBlank();
        assertThat((String) created.get("updateTime")).isNotBlank();

        HttpResponse<String> listResponse = request(HttpMethod.GET, "/todo/list", token, null);
        assertThat(listResponse.statusCode()).isEqualTo(200);
        List<Map<String, Object>> list = JsonPath.read(listResponse.body(), "$.data");
        assertThat(list).hasSize(1);
        assertThat(list.get(0))
                .containsEntry("title", "学习 HTTP")
                .doesNotContainKey("userId");

        HttpResponse<String> detailResponse = request(HttpMethod.GET, "/todo/" + todoId, token, null);
        assertThat(detailResponse.statusCode()).isEqualTo(200);
        assertThat(JsonPath.<String>read(detailResponse.body(), "$.data.title"))
                .isEqualTo("学习 HTTP");

        HttpResponse<String> updateResponse = request(HttpMethod.PUT, "/todo/content", token,
                """
                {"id":%d,"title":"学习 HTTP 状态码","description":"整理状态码和请求方法"}
                """.formatted(todoId));
        assertThat(updateResponse.statusCode())
                .as("update response: %s", updateResponse.body())
                .isEqualTo(200);
        Map<String, Object> updated = JsonPath.read(updateResponse.body(), "$.data");
        assertThat(updated)
                .containsEntry("title", "学习 HTTP 状态码")
                .containsEntry("isDone", 0)
                .doesNotContainKey("userId");
        assertThat(updated.get("createTime")).isEqualTo(createTime);
        assertThat((String) updated.get("updateTime")).isNotBlank();

        HttpResponse<String> doneResponse = request(HttpMethod.PUT,
                "/todo/done/" + todoId + "?isDone=1", token, null);
        assertThat(doneResponse.statusCode()).isEqualTo(200);
        assertThat(JsonPath.<Integer>read(doneResponse.body(), "$.data.isDone")).isEqualTo(1);

        HttpResponse<String> undoneResponse = request(HttpMethod.PUT,
                "/todo/done/" + todoId + "?isDone=0", token, null);
        assertThat(undoneResponse.statusCode()).isEqualTo(200);
        assertThat(JsonPath.<Integer>read(undoneResponse.body(), "$.data.isDone")).isEqualTo(0);

        HttpResponse<String> deleteResponse = request(HttpMethod.DELETE, "/todo/" + todoId, token, null);
        assertThat(deleteResponse.statusCode()).isEqualTo(200);
        assertThat((Object) JsonPath.read(deleteResponse.body(), "$.data")).isNull();

        HttpResponse<String> listAfterDelete = request(HttpMethod.GET, "/todo/list", token, null);
        assertThat(JsonPath.<List<Object>>read(listAfterDelete.body(), "$.data")).isEmpty();
        assertError(request(HttpMethod.GET, "/todo/" + todoId, token, null),
                404, "找不到这条待办");
    }

    @Test
    void contentEndpointOnlyChangesAllowedFields() throws Exception {
        Session owner = createSession("owner_user");
        Session other = createSession("other_user");
        long todoId = createTodo(owner.token(), "原始标题");

        HttpResponse<String> response = request(HttpMethod.PUT, "/todo/content", owner.token(),
                """
                {
                  "id":%d,
                  "title":"修改后的标题",
                  "description":"修改后的内容",
                  "userId":%d,
                  "isDone":1,
                  "createTime":"2000-01-01T00:00:00"
                }
                """.formatted(todoId, other.userId()));
        assertThat(response.statusCode()).isEqualTo(200);

        Map<String, Object> updated = JsonPath.read(response.body(), "$.data");
        assertThat(updated)
                .containsEntry("title", "修改后的标题")
                .containsEntry("isDone", 0)
                .doesNotContainKey("userId");

        HttpResponse<String> ownerList = request(HttpMethod.GET, "/todo/list", owner.token(), null);
        assertThat(JsonPath.<List<Map<String, Object>>>read(ownerList.body(), "$.data"))
                .extracting(item -> ((Number) item.get("id")).longValue())
                .contains(todoId);
        HttpResponse<String> otherList = request(HttpMethod.GET, "/todo/list", other.token(), null);
        assertThat(JsonPath.<List<Object>>read(otherList.body(), "$.data")).isEmpty();
    }

    @Test
    void crossUserOperationsAreRejectedAndDataRemainsUnchanged() throws Exception {
        Session alice = createSession("alice_user");
        Session bob = createSession("bob_user");
        long aliceTodoId = createTodo(alice.token(), "Alice 的待办");

        assertError(request(HttpMethod.GET, "/todo/" + aliceTodoId, bob.token(), null),
                404, "找不到这条待办");
        assertThat(JsonPath.<List<Object>>read(
                request(HttpMethod.GET, "/todo/list", bob.token(), null).body(), "$.data")).isEmpty();

        assertError(request(HttpMethod.PUT, "/todo/content", bob.token(),
                """
                {"id":%d,"title":"越权修改","description":"不应成功"}
                """.formatted(aliceTodoId)), 404, "找不到这条待办");

        assertError(request(HttpMethod.PUT, "/todo/done/" + aliceTodoId + "?isDone=1",
                bob.token(), null), 404, "找不到这条待办");

        assertError(request(HttpMethod.DELETE, "/todo/" + aliceTodoId, bob.token(), null),
                404, "找不到这条待办");

        HttpResponse<String> aliceList = request(HttpMethod.GET, "/todo/list", alice.token(), null);
        List<Map<String, Object>> todos = JsonPath.read(aliceList.body(), "$.data");
        assertThat(todos).hasSize(1);
        assertThat(todos.get(0))
                .containsEntry("title", "Alice 的待办")
                .containsEntry("isDone", 0);
    }

    @Test
    void invalidTodoRequestsReturnClearClientErrors() throws Exception {
        Session session = createSession("invalid_todo_user");
        String token = session.token();
        long todoId = createTodo(token, "有效待办");

        String[] invalidCreateBodies = {
                """
                {"title":"   "}
                """,
                """
                {"title":"%s"}
                """.formatted("标".repeat(201)),
                """
                {"title":"标题","description":"%s"}
                """.formatted("内".repeat(501))
        };
        for (String body : invalidCreateBodies) {
            assertError(request(HttpMethod.POST, "/todo", token, body), 400, null);
        }

        assertError(request(HttpMethod.POST, "/todo", token, "{\"title\":"), 400, "请求体格式错误");
        assertError(request(HttpMethod.PUT, "/todo/done/" + todoId + "?isDone=2", token, null),
                400, "完成状态只能是0或1");
        assertError(request(HttpMethod.PUT, "/todo/done/" + todoId + "?isDone=abc", token, null),
                400, null);
        assertError(request(HttpMethod.PUT, "/todo/done/" + todoId, token, null), 400, null);
        assertError(request(HttpMethod.PUT, "/todo/done/0?isDone=0", token, null),
                400, "待办ID必须为正数");
        assertError(request(HttpMethod.PUT, "/todo/content", token,
                        """
                        {"id":null,"title":"标题","description":"内容"}
                        """),
                400, null);
        assertError(request(HttpMethod.GET, "/todo/999999", token, null),
                404, "找不到这条待办");
        assertError(request(HttpMethod.PUT, "/todo/content", token,
                        """
                        {"id":999999,"title":"标题","description":"内容"}
                        """),
                404, "找不到这条待办");
        assertError(request(HttpMethod.PUT, "/todo/done/999999?isDone=1", token, null),
                404, "找不到这条待办");
        assertError(request(HttpMethod.DELETE, "/todo/999999", token, null),
                404, "找不到这条待办");
    }
}
