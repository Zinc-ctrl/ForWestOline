package org.example.todolist.service;

import com.baomidou.mybatisplus.spring.service.IService;
import org.example.todolist.dto.TodoContentRequest;
import org.example.todolist.dto.TodoCreateRequest;
import org.example.todolist.dto.TodoDTO;
import org.example.todolist.entity.Todo;

import java.util.List;

public interface TodoService extends IService<Todo> {
    TodoDTO addTodo(TodoCreateRequest request);
    List<TodoDTO> listAllTodo();
    TodoDTO getOneTodo(Long id);
    TodoDTO updateContent(TodoContentRequest request);
    TodoDTO updateDone(Long id, Integer isDone);
    void deleteTodo(Long id);
}
