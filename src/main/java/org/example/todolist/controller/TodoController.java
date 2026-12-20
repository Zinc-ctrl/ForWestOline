package org.example.todolist.controller;

import jakarta.validation.Valid;
import org.example.todolist.common.Result;
import org.example.todolist.dto.TodoContentRequest;
import org.example.todolist.dto.TodoCreateRequest;
import org.example.todolist.dto.TodoDTO;
import org.example.todolist.service.TodoService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/todo")
public class TodoController {

    private final TodoService todoService;

    public TodoController(TodoService todoService) {
        this.todoService = todoService;
    }

    @PostMapping
    public Result<TodoDTO> addTodo(@Valid @RequestBody TodoCreateRequest request) {
        return Result.success(todoService.addTodo(request));
    }

    @GetMapping("/list")
    public Result<List<TodoDTO>> listAllTodo() {
        return Result.success(todoService.listAllTodo());
    }

    @GetMapping("/{id}")
    public Result<TodoDTO> getOneTodo(@PathVariable Long id) {
        return Result.success(todoService.getOneTodo(id));
    }

    @PutMapping("/content")
    public Result<TodoDTO> updateContent(@Valid @RequestBody TodoContentRequest request) {
        return Result.success(todoService.updateContent(request));
    }

    @PutMapping("/done/{id}")
    public Result<TodoDTO> updateDone(@PathVariable Long id,
                                      @RequestParam Integer isDone) {
        return Result.success(todoService.updateDone(id, isDone));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteTodo(@PathVariable Long id) {
        todoService.deleteTodo(id);
        return Result.success(null);
    }
}
