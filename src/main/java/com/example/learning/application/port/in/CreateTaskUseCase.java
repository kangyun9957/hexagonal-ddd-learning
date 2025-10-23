package com.example.learning.application.port.in;

import com.example.learning.domain.task.TaskId;

/**
 * CreateTaskUseCase - Inbound Port (입력 포트)
 *
 * 헥사고날 아키텍처에서 애플리케이션 코어로 들어오는 인터페이스
 * - 외부(Controller, CLI 등)에서 작업 생성 요청
 * - Use Case 인터페이스로 비즈니스 의도를 명확히 표현
 */
public interface CreateTaskUseCase {

    /**
     * 새로운 작업 생성
     *
     * @param command 작업 생성 명령
     * @return 생성된 작업의 ID
     */
    TaskId createTask(CreateTaskCommand command);
}
