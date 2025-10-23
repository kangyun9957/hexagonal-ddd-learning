package com.example.learning.infrastructure.persistence.jpa;

import com.example.learning.domain.task.*;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * TaskJpaEntity - JPA 엔티티
 *
 * Infrastructure 레이어의 영속성 모델입니다.
 * - 도메인 모델과 분리 (영속성 관심사 분리)
 * - JPA 어노테이션 사용
 * - 도메인 객체와의 변환 메서드 제공
 */
@Entity
@Table(name = "tasks")
public class TaskJpaEntity {

    @Id
    @Column(name = "task_id", length = 36)
    private String id;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TaskStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    // JPA 기본 생성자
    protected TaskJpaEntity() {
    }

    /**
     * 도메인 객체로부터 JPA 엔티티 생성
     */
    public static TaskJpaEntity from(Task task) {
        TaskJpaEntity entity = new TaskJpaEntity();
        entity.id = task.getId().getValue();
        entity.title = task.getTitle().getValue();
        entity.description = task.getDescription().getValue();
        entity.status = task.getStatus();
        entity.createdAt = task.getCreatedAt();
        entity.completedAt = task.getCompletedAt();
        return entity;
    }

    /**
     * JPA 엔티티를 도메인 객체로 변환
     */
    public Task toDomain() {
        return Task.reconstruct(
            TaskId.of(this.id),
            TaskTitle.of(this.title),
            this.description != null ? TaskDescription.of(this.description) : TaskDescription.empty(),
            this.status,
            this.createdAt,
            this.completedAt
        );
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }
}
