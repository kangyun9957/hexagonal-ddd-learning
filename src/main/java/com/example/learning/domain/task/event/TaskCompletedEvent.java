package com.example.learning.domain.task.event;

import com.example.learning.domain.common.DomainEvent;
import com.example.learning.domain.task.TaskId;

import java.time.LocalDateTime;

/**
 * TaskCompletedEvent - 작업 완료 이벤트
 *
 * Task가 완료되었을 때 발행되는 도메인 이벤트
 * 다른 바운디드 컨텍스트나 외부 시스템에서 구독할 수 있습니다.
 */
public record TaskCompletedEvent(
    TaskId taskId,
    LocalDateTime occurredOn
) implements DomainEvent {

    public TaskCompletedEvent {
        if (taskId == null) {
            throw new IllegalArgumentException("TaskId is required");
        }
        if (occurredOn == null) {
            throw new IllegalArgumentException("OccurredOn is required");
        }
    }
}
