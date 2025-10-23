package com.example.learning.domain.task.event;

import com.example.learning.domain.common.DomainEvent;
import com.example.learning.domain.task.TaskId;
import com.example.learning.domain.task.TaskTitle;

import java.time.LocalDateTime;

/**
 * TaskCreatedEvent - 작업 생성 이벤트
 *
 * 새로운 Task가 생성되었을 때 발행되는 도메인 이벤트
 */
public record TaskCreatedEvent(
    TaskId taskId,
    TaskTitle title,
    LocalDateTime occurredOn
) implements DomainEvent {

    public TaskCreatedEvent {
        if (taskId == null) {
            throw new IllegalArgumentException("TaskId is required");
        }
        if (title == null) {
            throw new IllegalArgumentException("Title is required");
        }
        if (occurredOn == null) {
            throw new IllegalArgumentException("OccurredOn is required");
        }
    }
}
