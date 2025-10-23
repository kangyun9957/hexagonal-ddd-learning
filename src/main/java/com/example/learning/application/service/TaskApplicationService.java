package com.example.learning.application.service;

import com.example.learning.application.port.in.*;
import com.example.learning.application.port.in.response.TaskResponse;
import com.example.learning.application.port.out.EventPublisherPort;
import com.example.learning.application.port.out.TaskCachePort;
import com.example.learning.application.port.out.TaskPersistencePort;
import com.example.learning.domain.common.DomainEvent;
import com.example.learning.domain.task.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * TaskApplicationService - 애플리케이션 서비스
 *
 * Use Case를 구현하는 서비스입니다.
 * 책임:
 * - 트랜잭션 관리 (@Transactional)
 * - 도메인 객체 조회 및 저장
 * - 도메인 이벤트 발행
 * - 포트를 통한 외부 시스템과의 통신
 *
 * 주의:
 * - 비즈니스 로직은 도메인 객체에 위임
 * - 애플리케이션 서비스는 오케스트레이션 역할만 수행
 */
@Service
@Transactional(readOnly = true)
public class TaskApplicationService implements CreateTaskUseCase, CompleteTaskUseCase, GetTaskQuery {

    private final TaskPersistencePort taskPersistencePort;
    private final TaskCachePort taskCachePort;
    private final EventPublisherPort eventPublisherPort;

    public TaskApplicationService(
        TaskPersistencePort taskPersistencePort,
        TaskCachePort taskCachePort,
        EventPublisherPort eventPublisherPort
    ) {
        this.taskPersistencePort = taskPersistencePort;
        this.taskCachePort = taskCachePort;
        this.eventPublisherPort = eventPublisherPort;
    }

    /**
     * 작업 생성 Use Case 구현
     */
    @Override
    @Transactional
    public TaskId createTask(CreateTaskCommand command) {
        // 1. Command를 도메인 Value Object로 변환
        TaskTitle title = TaskTitle.of(command.title());
        TaskDescription description = command.description() != null
            ? TaskDescription.of(command.description())
            : TaskDescription.empty();

        // 2. 도메인 객체 생성 (팩토리 메서드 사용)
        Task task = Task.create(title, description);

        // 3. 영속화 (Outbound Port 사용)
        Task savedTask = taskPersistencePort.save(task);

        // 4. 캐시 저장
        taskCachePort.put(savedTask);

        // 5. 도메인 이벤트 발행
        publishEvents(savedTask);

        return savedTask.getId();
    }

    /**
     * 작업 완료 Use Case 구현
     */
    @Override
    @Transactional
    public void completeTask(CompleteTaskCommand command) {
        // 1. 작업 ID 변환
        TaskId taskId = TaskId.of(command.taskId());

        // 2. 작업 조회 (없으면 예외)
        Task task = taskPersistencePort.findById(taskId)
            .orElseThrow(() -> new TaskNotFoundException(taskId));

        // 3. 도메인 로직 실행 (비즈니스 규칙은 도메인 객체가 담당)
        task.complete();

        // 4. 영속화
        Task completedTask = taskPersistencePort.save(task);

        // 5. 캐시 갱신
        taskCachePort.put(completedTask);

        // 6. 도메인 이벤트 발행
        publishEvents(completedTask);
    }

    /**
     * 작업 조회 Query 구현
     */
    @Override
    public TaskResponse getTask(String taskId) {
        TaskId id = TaskId.of(taskId);

        // 1. 캐시에서 먼저 조회 (Cache-Aside 패턴)
        Task task = taskCachePort.get(id)
            .orElseGet(() -> {
                // 2. 캐시 미스 시 DB에서 조회
                Task foundTask = taskPersistencePort.findById(id)
                    .orElseThrow(() -> new TaskNotFoundException(id));

                // 3. 조회한 데이터를 캐시에 저장
                taskCachePort.put(foundTask);

                return foundTask;
            });

        // 4. 도메인 객체를 Response DTO로 변환
        return TaskResponse.from(task);
    }

    /**
     * 도메인 이벤트 발행
     */
    private void publishEvents(Task task) {
        for (DomainEvent event : task.getDomainEvents()) {
            eventPublisherPort.publish(event);
        }
        task.clearDomainEvents();
    }
}
