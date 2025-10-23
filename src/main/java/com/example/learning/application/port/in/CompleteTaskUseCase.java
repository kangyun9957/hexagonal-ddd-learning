package com.example.learning.application.port.in;

/**
 * CompleteTaskUseCase - Inbound Port
 *
 * 작업 완료 처리를 위한 Use Case
 */
public interface CompleteTaskUseCase {

    /**
     * 작업 완료 처리
     *
     * @param command 작업 완료 명령
     */
    void completeTask(CompleteTaskCommand command);
}
