package com.example.learning.interfaces.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * CreateTaskRequest - 작업 생성 요청 DTO
 *
 * API 요청 본문을 표현하는 DTO입니다.
 * - Bean Validation 사용
 * - 불변 객체 (record)
 */
public record CreateTaskRequest(
    @NotBlank(message = "Title is required")
    @Size(min = 1, max = 200, message = "Title must be between 1 and 200 characters")
    String title,

    @Size(max = 1000, message = "Description cannot exceed 1000 characters")
    String description
) {
}
