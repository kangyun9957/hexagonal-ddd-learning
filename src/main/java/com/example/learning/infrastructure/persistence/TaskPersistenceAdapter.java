package com.example.learning.infrastructure.persistence;

import com.example.learning.application.port.out.TaskPersistencePort;
import com.example.learning.domain.task.Task;
import com.example.learning.domain.task.TaskId;
import com.example.learning.infrastructure.persistence.jpa.TaskJpaEntity;
import com.example.learning.infrastructure.persistence.jpa.TaskJpaRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * TaskPersistenceAdapter - Outbound Port 구현체
 *
 * 헥사고날 아키텍처의 Adapter 패턴입니다.
 * - TaskPersistencePort 인터페이스 구현
 * - 도메인 객체와 JPA 엔티티 변환
 * - Infrastructure 레이어에 위치
 */
@Component
public class TaskPersistenceAdapter implements TaskPersistencePort {

    private final TaskJpaRepository jpaRepository;

    public TaskPersistenceAdapter(TaskJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Task save(Task task) {
        // 1. 도메인 객체 -> JPA 엔티티 변환
        TaskJpaEntity entity = TaskJpaEntity.from(task);

        // 2. JPA를 통한 저장
        TaskJpaEntity savedEntity = jpaRepository.save(entity);

        // 3. JPA 엔티티 -> 도메인 객체 변환
        return savedEntity.toDomain();
    }

    @Override
    public Optional<Task> findById(TaskId taskId) {
        return jpaRepository.findById(taskId.getValue())
            .map(TaskJpaEntity::toDomain);
    }

    @Override
    public boolean existsById(TaskId taskId) {
        return jpaRepository.existsById(taskId.getValue());
    }
}
