package com.example.learning.application.port.in;

/**
 * CreateTaskCommand - Command 객체
 *
 * Use Case의 입력 파라미터를 캡슐화합니다.
 * - 불변 객체 (record 사용)
 * - 검증 로직 포함 가능
 */
public record CreateTaskCommand(
    String title,
    String description
) {
    public CreateTaskCommand {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title is required");
        }
    }
}
