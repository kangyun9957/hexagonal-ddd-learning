package com.example.learning.application.port.out;

import com.example.learning.domain.task.Task;
import com.example.learning.domain.task.TaskId;

import java.util.Optional;

/**
 * TaskPersistencePort - Outbound Port (출력 포트)
 *
 * 헥사고날 아키텍처에서 애플리케이션 코어에서 외부로 나가는 인터페이스
 * - 도메인 레이어가 인프라스트럭처에 의존하지 않도록 추상화
 * - 구현체는 Infrastructure 레이어에서 제공
 */
public interface TaskPersistencePort {

    /**
     * 작업 저장
     *
     * @param task 저장할 작업
     * @return 저장된 작업
     */
    Task save(Task task);

    /**
     * 작업 조회
     *
     * @param taskId 작업 ID
     * @return 조회된 작업 (Optional)
     */
    Optional<Task> findById(TaskId taskId);

    /**
     * 작업 존재 여부 확인
     *
     * @param taskId 작업 ID
     * @return 존재 여부
     */
    boolean existsById(TaskId taskId);
}
