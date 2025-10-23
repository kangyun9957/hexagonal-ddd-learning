package com.example.learning.application.port.in;

/**
 * CompleteTaskCommand - Command 객체
 *
 * 작업 완료 명령을 표현
 */
public record CompleteTaskCommand(String taskId) {
    public CompleteTaskCommand {
        if (taskId == null || taskId.isBlank()) {
            throw new IllegalArgumentException("TaskId is required");
        }
    }
}
