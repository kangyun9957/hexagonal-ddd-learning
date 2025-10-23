package com.example.learning.application.port.out;

import com.example.learning.domain.task.Task;
import com.example.learning.domain.task.TaskId;

import java.util.Optional;

/**
 * TaskCachePort - Outbound Port
 *
 * 캐시(Redis) 처리를 위한 포트
 * - 조회 성능 향상을 위한 캐싱 전략
 * - 구현체는 Infrastructure 레이어에서 제공
 */
public interface TaskCachePort {

    /**
     * 캐시에서 작업 조회
     *
     * @param taskId 작업 ID
     * @return 캐시된 작업 (Optional)
     */
    Optional<Task> get(TaskId taskId);

    /**
     * 작업을 캐시에 저장
     *
     * @param task 저장할 작업
     */
    void put(Task task);

    /**
     * 캐시에서 작업 삭제
     *
     * @param taskId 작업 ID
     */
    void evict(TaskId taskId);
}
