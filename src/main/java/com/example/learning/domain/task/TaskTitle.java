package com.example.learning.domain.task;

import java.io.Serializable;
import java.util.Objects;

/**
 * TaskTitle - Value Object
 *
 * 작업 제목을 표현하는 Value Object입니다.
 * 비즈니스 규칙:
 * - 제목은 1자 이상 200자 이하
 * - null이나 빈 문자열 불가
 */
public class TaskTitle implements Serializable {
    private static final int MIN_LENGTH = 1;
    private static final int MAX_LENGTH = 200;

    private final String value;

    private TaskTitle(String value) {
        validate(value);
        this.value = value.trim();
    }

    public static TaskTitle of(String value) {
        return new TaskTitle(value);
    }

    private void validate(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Task title cannot be null or empty");
        }

        String trimmed = value.trim();
        if (trimmed.length() < MIN_LENGTH || trimmed.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                String.format("Task title must be between %d and %d characters", MIN_LENGTH, MAX_LENGTH)
            );
        }
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TaskTitle taskTitle = (TaskTitle) o;
        return Objects.equals(value, taskTitle.value);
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
