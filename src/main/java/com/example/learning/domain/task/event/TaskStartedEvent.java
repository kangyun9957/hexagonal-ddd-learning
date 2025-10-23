package com.example.learning.domain.task.event;

import com.example.learning.domain.common.DomainEvent;
import com.example.learning.domain.task.TaskId;

import java.time.LocalDateTime;

/**
 * TaskStartedEvent - 작업 시작 이벤트
 *
 * Task가 시작되었을 때 발행되는 도메인 이벤트
 */
public record TaskStartedEvent(
    TaskId taskId,
    LocalDateTime occurredOn
) implements DomainEvent {

    public TaskStartedEvent {
        if (taskId == null) {
            throw new IllegalArgumentException("TaskId is required");
        }
        if (occurredOn == null) {
            throw new IllegalArgumentException("OccurredOn is required");
        }
    }
}
