package com.example.learning.domain.task;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * TaskId - Value Object
 *
 * 도메인 주도 설계에서 식별자를 Value Object로 표현합니다.
 * - 불변성(Immutable): 한번 생성되면 변경 불가
 * - 자가 검증(Self-validation): 생성 시 유효성 검증
 * - 값 비교: equals/hashCode 기반 동등성 비교
 */
public class TaskId implements Serializable {
    private final String value;

    private TaskId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("TaskId cannot be null or empty");
        }
        this.value = value;
    }

    /**
     * 새로운 TaskId 생성 (UUID 기반)
     */
    public static TaskId generate() {
        return new TaskId(UUID.randomUUID().toString());
    }

    /**
     * 기존 값으로 TaskId 생성
     */
    public static TaskId of(String value) {
        return new TaskId(value);
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TaskId taskId = (TaskId) o;
        return Objects.equals(value, taskId.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
