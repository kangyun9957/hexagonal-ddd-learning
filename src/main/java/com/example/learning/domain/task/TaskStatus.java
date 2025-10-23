package com.example.learning.domain.task;

/**
 * TaskStatus - Enum Value Object
 *
 * 작업의 상태를 표현하는 열거형입니다.
 * - PENDING: 대기 중
 * - IN_PROGRESS: 진행 중
 * - COMPLETED: 완료됨
 */
public enum TaskStatus {
    PENDING("대기 중"),
    IN_PROGRESS("진행 중"),
    COMPLETED("완료됨");

    private final String description;

    TaskStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    /**
     * 완료 상태인지 확인
     */
    public boolean isCompleted() {
        return this == COMPLETED;
    }

    /**
     * 상태 전환 가능 여부 확인
     */
    public boolean canTransitionTo(TaskStatus newStatus) {
        return switch (this) {
            case PENDING -> newStatus == IN_PROGRESS || newStatus == COMPLETED;
            case IN_PROGRESS -> newStatus == COMPLETED;
            case COMPLETED -> false; // 완료된 작업은 상태 변경 불가
        };
    }
}
