package com.example.learning.domain.task;

import com.example.learning.domain.common.AggregateRoot;
import com.example.learning.domain.task.event.TaskCompletedEvent;
import com.example.learning.domain.task.event.TaskCreatedEvent;
import com.example.learning.domain.task.event.TaskStartedEvent;

import java.time.LocalDateTime;

/**
 * Task - Aggregate Root
 *
 * DDD의 핵심 개념인 Aggregate Root입니다.
 * - 일관성 경계(Consistency Boundary): Task 내부의 모든 변경은 이 객체를 통해서만 가능
 * - 불변식(Invariant) 보호: 비즈니스 규칙을 항상 유지
 * - 도메인 이벤트 발행: 상태 변경 시 이벤트 생성
 */
public class Task extends AggregateRoot<TaskId> {
    private TaskTitle title;
    private TaskDescription description;
    private TaskStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;

    // JPA를 위한 기본 생성자 (protected)
    protected Task() {
    }

    /**
     * Task 생성 팩토리 메서드
     * - 새로운 Task는 항상 PENDING 상태로 시작
     * - 생성 시점에 TaskCreatedEvent 발행
     */
    public static Task create(TaskTitle title, TaskDescription description) {
        if (title == null) {
            throw new IllegalArgumentException("Task title is required");
        }

        Task task = new Task();
        task.id = TaskId.generate();
        task.title = title;
        task.description = description != null ? description : TaskDescription.empty();
        task.status = TaskStatus.PENDING;
        task.createdAt = LocalDateTime.now();

        // 도메인 이벤트 발행
        task.registerEvent(new TaskCreatedEvent(task.id, task.title, task.createdAt));

        return task;
    }

    /**
     * 기존 Task 재구성 (Repository에서 로드할 때 사용)
     */
    public static Task reconstruct(
        TaskId id,
        TaskTitle title,
        TaskDescription description,
        TaskStatus status,
        LocalDateTime createdAt,
        LocalDateTime completedAt
    ) {
        Task task = new Task();
        task.id = id;
        task.title = title;
        task.description = description;
        task.status = status;
        task.createdAt = createdAt;
        task.completedAt = completedAt;
        return task;
    }

    /**
     * 작업 시작
     * - PENDING -> IN_PROGRESS 전환
     * - 비즈니스 규칙: PENDING 상태에서만 시작 가능
     */
    public void start() {
        if (!status.canTransitionTo(TaskStatus.IN_PROGRESS)) {
            throw new IllegalStateException(
                String.format("Cannot start task in %s status", status)
            );
        }

        this.status = TaskStatus.IN_PROGRESS;
        registerEvent(new TaskStartedEvent(this.id, LocalDateTime.now()));
    }

    /**
     * 작업 완료
     * - 모든 상태에서 COMPLETED로 전환 가능 (COMPLETED 제외)
     * - 완료 시점 기록
     */
    public void complete() {
        if (status.isCompleted()) {
            throw new IllegalStateException("Task is already completed");
        }

        if (!status.canTransitionTo(TaskStatus.COMPLETED)) {
            throw new IllegalStateException(
                String.format("Cannot complete task in %s status", status)
            );
        }

        this.status = TaskStatus.COMPLETED;
        this.completedAt = LocalDateTime.now();

        registerEvent(new TaskCompletedEvent(this.id, this.completedAt));
    }

    /**
     * 제목 변경
     * - 완료된 작업은 수정 불가
     */
    public void changeTitle(TaskTitle newTitle) {
        if (status.isCompleted()) {
            throw new IllegalStateException("Cannot modify completed task");
        }
        if (newTitle == null) {
            throw new IllegalArgumentException("Task title is required");
        }
        this.title = newTitle;
    }

    /**
     * 설명 변경
     * - 완료된 작업은 수정 불가
     */
    public void changeDescription(TaskDescription newDescription) {
        if (status.isCompleted()) {
            throw new IllegalStateException("Cannot modify completed task");
        }
        this.description = newDescription != null ? newDescription : TaskDescription.empty();
    }

    // Getters
    public TaskTitle getTitle() {
        return title;
    }

    public TaskDescription getDescription() {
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

    public boolean isCompleted() {
        return status.isCompleted();
    }
}
