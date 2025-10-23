package com.example.learning.domain.common;

import java.time.LocalDateTime;

/**
 * DomainEvent - 도메인 이벤트 인터페이스
 *
 * 도메인에서 발생한 중요한 비즈니스 사건을 표현합니다.
 * - 과거형으로 명명 (예: TaskCreated, TaskCompleted)
 * - 불변 객체
 * - 이벤트 발생 시각 포함
 */
public interface DomainEvent {
    /**
     * 이벤트 발생 시각
     */
    LocalDateTime occurredOn();

    /**
     * 이벤트 타입
     */
    default String eventType() {
        return this.getClass().getSimpleName();
    }
}
