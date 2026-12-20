package org.example.todolist;

import org.example.todolist.common.BusinessException;
import org.example.todolist.dto.TodoCreateRequest;
import org.example.todolist.entity.Todo;
import org.example.todolist.mapper.TodoMapper;
import org.example.todolist.service.impl.TodoServiceImpl;
import org.example.todolist.util.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TodoServiceFailureTest {

    @AfterEach
    void clearUserContext() {
        UserContext.clear();
    }

    @Test
    void addTodoDoesNotReportSuccessWhenInsertReturnsZero() {
        TodoMapper mapper = mock(TodoMapper.class);
        TodoServiceImpl service = new TodoServiceImpl();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        when(mapper.insert(any(Todo.class))).thenReturn(0);

        UserContext.setUserId(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.addTodo(new TodoCreateRequest("测试标题", null)));

        assertThat(exception.getCode()).isEqualTo(500);
        assertThat(exception.getMessage()).isEqualTo("创建待办失败，请稍后重试");
        verify(mapper).insert(any(Todo.class));
    }
}
