package com.example.learning.infrastructure.event;

import com.example.learning.domain.task.event.TaskCompletedEvent;
import com.example.learning.domain.task.event.TaskCreatedEvent;
import com.example.learning.domain.task.event.TaskStartedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * TaskEventListener - 도메인 이벤트 리스너
 *
 * 발행된 도메인 이벤트를 처리합니다.
 * - @EventListener: Spring의 이벤트 리스닝
 * - @Async: 비동기 처리 (선택적)
 * - 사이드 이펙트 처리: 알림, 로깅, 통계 등
 */
@Component
public class TaskEventListener {

    private static final Logger log = LoggerFactory.getLogger(TaskEventListener.class);

    @EventListener
    @Async
    public void handleTaskCreated(TaskCreatedEvent event) {
        log.info("Task created: {} - {} at {}",
            event.taskId().getValue(),
            event.title().getValue(),
            event.occurredOn()
        );

        // 추가 처리 예시:
        // - 알림 발송
        // - 통계 업데이트
        // - 외부 시스템 연동
    }

    @EventListener
    @Async
    public void handleTaskStarted(TaskStartedEvent event) {
        log.info("Task started: {} at {}",
            event.taskId().getValue(),
            event.occurredOn()
        );
    }

    @EventListener
    @Async
    public void handleTaskCompleted(TaskCompletedEvent event) {
        log.info("Task completed: {} at {}",
            event.taskId().getValue(),
            event.occurredOn()
        );

        // 추가 처리 예시:
        // - 완료 알림 발송
        // - 보상 지급
        // - 다음 단계 작업 트리거
    }
}
