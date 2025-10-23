package com.example.learning.application.port.in.response;

import com.example.learning.domain.task.Task;
import com.example.learning.domain.task.TaskStatus;

import java.time.LocalDateTime;

/**
 * TaskResponse - 응답 DTO
 *
 * 도메인 객체를 외부에 노출하지 않고 필요한 정보만 전달
 * - 도메인 모델과 외부 표현의 분리
 * - 변경에 대한 영향 최소화
 */
public record TaskResponse(
    String id,
    String title,
    String description,
    TaskStatus status,
    LocalDateTime createdAt,
    LocalDateTime completedAt
) {
    /**
     * 도메인 객체로부터 Response 생성
     */
    public static TaskResponse from(Task task) {
        return new TaskResponse(
            task.getId().getValue(),
            task.getTitle().getValue(),
            task.getDescription().getValue(),
            task.getStatus(),
            task.getCreatedAt(),
            task.getCompletedAt()
        );
    }
}
