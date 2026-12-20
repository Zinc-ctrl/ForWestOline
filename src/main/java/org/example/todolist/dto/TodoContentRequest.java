package org.example.todolist.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record TodoContentRequest(
        @NotNull(message = "待办ID不能为空")
        @Positive(message = "待办ID必须为正数")
        Long id,

        @NotBlank(message = "待办标题不能为空")
        @Size(max = 200, message = "待办标题不能超过200个字符")
        String title,

        @Size(max = 500, message = "待办内容不能超过500个字符")
        String description
) {
}
