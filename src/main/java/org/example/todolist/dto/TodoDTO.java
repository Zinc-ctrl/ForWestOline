package org.example.todolist.dto;

import java.time.LocalDateTime;

public record TodoDTO(
        Long id,
        String title,
        String description,
        Integer isDone,
        LocalDateTime createTime,
        LocalDateTime updateTime
) {
}
