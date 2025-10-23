package com.example.learning.application.port.in;

import com.example.learning.application.port.in.response.TaskResponse;

/**
 * GetTaskQuery - Inbound Port (Query)
 *
 * CQRS 패턴: Command와 Query 분리
 * - Query는 시스템 상태를 변경하지 않음
 * - 조회 전용 인터페이스
 */
public interface GetTaskQuery {

    /**
     * 작업 ID로 작업 조회
     *
     * @param taskId 작업 ID
     * @return 작업 정보
     */
    TaskResponse getTask(String taskId);
}
