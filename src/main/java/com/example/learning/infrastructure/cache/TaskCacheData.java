package com.example.learning.infrastructure.cache;

import com.example.learning.domain.task.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

/**
 * TaskCacheData - Redis 캐시용 데이터 클래스
 *
 * Redis에 저장할 수 있는 형태로 변환된 데이터
 * - JSON 직렬화/역직렬화 지원
 * - 도메인 객체와 분리
 */
public class TaskCacheData {

    private final String id;
    private final String title;
    private final String description;
    private final TaskStatus status;
    private final LocalDateTime createdAt;
    private final LocalDateTime completedAt;

    @JsonCreator
    public TaskCacheData(
        @JsonProperty("id") String id,
        @JsonProperty("title") String title,
        @JsonProperty("description") String description,
        @JsonProperty("status") TaskStatus status,
        @JsonProperty("createdAt") LocalDateTime createdAt,
        @JsonProperty("completedAt") LocalDateTime completedAt
    ) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.status = status;
        this.createdAt = createdAt;
        this.completedAt = completedAt;
    }

    public static TaskCacheData from(Task task) {
        return new TaskCacheData(
            task.getId().getValue(),
            task.getTitle().getValue(),
            task.getDescription().getValue(),
            task.getStatus(),
            task.getCreatedAt(),
            task.getCompletedAt()
        );
    }

    public Task toDomain() {
        return Task.reconstruct(
            TaskId.of(id),
            TaskTitle.of(title),
            description != null ? TaskDescription.of(description) : TaskDescription.empty(),
            status,
            createdAt,
            completedAt
        );
    }

    // Getters for Jackson
    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }
}
