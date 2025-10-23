package com.example.learning.domain.task;

import java.io.Serializable;
import java.util.Objects;

/**
 * TaskDescription - Value Object
 *
 * 작업 설명을 표현하는 Value Object입니다.
 * - 선택적 필드 (null 허용)
 * - 최대 1000자
 */
public class TaskDescription implements Serializable {
    private static final int MAX_LENGTH = 1000;

    private final String value;

    private TaskDescription(String value) {
        if (value != null && value.trim().length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                String.format("Task description cannot exceed %d characters", MAX_LENGTH)
            );
        }
        this.value = value != null ? value.trim() : null;
    }

    public static TaskDescription of(String value) {
        return new TaskDescription(value);
    }

    public static TaskDescription empty() {
        return new TaskDescription(null);
    }

    public String getValue() {
        return value;
    }

    public boolean isEmpty() {
        return value == null || value.isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TaskDescription that = (TaskDescription) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value != null ? value : "";
    }
}
