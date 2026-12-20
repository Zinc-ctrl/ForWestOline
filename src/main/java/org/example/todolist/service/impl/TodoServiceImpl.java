package org.example.todolist.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.example.todolist.common.BusinessException;
import org.example.todolist.dto.TodoContentRequest;
import org.example.todolist.dto.TodoCreateRequest;
import org.example.todolist.dto.TodoDTO;
import org.example.todolist.entity.Todo;
import org.example.todolist.mapper.TodoMapper;
import org.example.todolist.service.TodoService;
import org.example.todolist.util.UserContext;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TodoServiceImpl extends ServiceImpl<TodoMapper, Todo> implements TodoService {

    @Override
    public TodoDTO addTodo(TodoCreateRequest request) {
        Long userId = requireUserId();
        Todo todo = new Todo();
        todo.setUserId(userId);
        todo.setTitle(request.title().trim());
        todo.setDescription(request.description());
        todo.setIsDone(0);

        if (!this.save(todo)) {
            throw new BusinessException(500, "创建待办失败，请稍后重试");
        }

        //返回刚创建的待办
        return toDTO(getOwnedTodoOrThrow(todo.getId(), userId));
    }

    @Override
    public List<TodoDTO> listAllTodo() {
        Long userId = requireUserId();
        return this.lambdaQuery()
                .eq(Todo::getUserId, userId)
                .orderByDesc(Todo::getCreateTime)
                .orderByDesc(Todo::getId)
                .list()
                .stream()
                .map(this::toDTO)
                .toList();
    }

    @Override
    public TodoDTO getOneTodo(Long id) {
        validateId(id);
        return toDTO(getOwnedTodoOrThrow(id, requireUserId()));
    }

    @Override
    public TodoDTO updateContent(TodoContentRequest request) {
        validateId(request.id());
        Long userId = requireUserId();
        String title = request.title().trim();

        boolean updated = this.lambdaUpdate()
                .eq(Todo::getId, request.id())
                .eq(Todo::getUserId, userId)
                .set(Todo::getTitle, title)
                .set(Todo::getDescription, request.description())
                .update();

        if (!updated && getOwnedTodoOrNull(request.id(), userId) == null) {
            throw new BusinessException(404, "找不到这条待办");
        }
        return toDTO(getOwnedTodoOrThrow(request.id(), userId));
    }

    @Override
    public TodoDTO updateDone(Long id, Integer isDone) {
        validateId(id);
        validateIsDone(isDone);
        Long userId = requireUserId();

        boolean updated = this.lambdaUpdate()
                .eq(Todo::getId, id)
                .eq(Todo::getUserId, userId)
                .set(Todo::getIsDone, isDone)
                .update();

        if (!updated && getOwnedTodoOrNull(id, userId) == null) {
            throw new BusinessException(404, "找不到这条待办");
        }
        return toDTO(getOwnedTodoOrThrow(id, userId));
    }

    @Override
    public void deleteTodo(Long id) {
        validateId(id);
        Long userId = requireUserId();

        LambdaQueryWrapper<Todo> wrapper = new LambdaQueryWrapper<Todo>()
                .eq(Todo::getId, id)
                .eq(Todo::getUserId, userId);
        if (!this.remove(wrapper)) {
            throw new BusinessException(404, "找不到这条待办");
        }
    }

    //拿记录或抛异常
    private Todo getOwnedTodoOrThrow(Long id, Long userId) {
        Todo todo = getOwnedTodoOrNull(id, userId);
        if (todo == null) {
            throw new BusinessException(404, "找不到这条待办");
        }
        return todo;
    }

    //从数据库拿用户的待办记录
    private Todo getOwnedTodoOrNull(Long id, Long userId) {
        return this.lambdaQuery()
                .eq(Todo::getId, id)
                .eq(Todo::getUserId, userId)
                .one();
    }

    //从上下文拿用户id
    private Long requireUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "未登录或登录已失效");
        }
        return userId;
    }

    //id有效性
    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new BusinessException(400, "待办ID必须为正数");
        }
    }

    //完成状态有效性
    private void validateIsDone(Integer isDone) {
        if (isDone == null || (isDone != 0 && isDone != 1)) {
            throw new BusinessException(400, "完成状态只能是0或1");
        }
    }

    //待办实体转数据传输对象
    private TodoDTO toDTO(Todo todo) {
        return new TodoDTO(
                todo.getId(),
                todo.getTitle(),
                todo.getDescription(),
                todo.getIsDone(),
                todo.getCreateTime(),
                todo.getUpdateTime()
        );
    }
}
