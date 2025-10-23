package com.example.learning.application.service;

import com.example.learning.domain.task.TaskId;

/**
 * TaskNotFoundException - 비즈니스 예외
 *
 * 작업을 찾을 수 없을 때 발생하는 예외
 * - 애플리케이션 레이어의 예외
 * - 외부에서 적절히 처리 (예: HTTP 404 응답)
 */
public class TaskNotFoundException extends RuntimeException {

    private final TaskId taskId;

    public TaskNotFoundException(TaskId taskId) {
        super(String.format("Task not found: %s", taskId.getValue()));
        this.taskId = taskId;
    }

    public TaskId getTaskId() {
        return taskId;
    }
}
