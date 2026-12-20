package org.example.todolist.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TodoCreateRequest(
        @NotBlank(message = "待办标题不能为空")
        @Size(max = 200, message = "待办标题不能超过200个字符")
        String title,

        @Size(max = 500, message = "待办内容不能超过500个字符")
        String description
) {
}
