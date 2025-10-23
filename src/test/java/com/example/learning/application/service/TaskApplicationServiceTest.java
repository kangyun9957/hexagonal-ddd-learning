package com.example.learning.application.service;

import com.example.learning.application.port.in.CompleteTaskCommand;
import com.example.learning.application.port.in.CreateTaskCommand;
import com.example.learning.application.port.in.response.TaskResponse;
import com.example.learning.application.port.out.EventPublisherPort;
import com.example.learning.application.port.out.TaskCachePort;
import com.example.learning.application.port.out.TaskPersistencePort;
import com.example.learning.domain.task.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * TaskApplicationServiceTest - 애플리케이션 서비스 단위 테스트
 *
 * Mock을 사용하여 서비스 로직을 테스트합니다.
 * - Use Case 흐름 검증
 * - Port 호출 검증
 * - 도메인 이벤트 발행 검증
 */
@ExtendWith(MockitoExtension.class)
class TaskApplicationServiceTest {

    @Mock
    private TaskPersistencePort taskPersistencePort;

    @Mock
    private TaskCachePort taskCachePort;

    @Mock
    private EventPublisherPort eventPublisherPort;

    @InjectMocks
    private TaskApplicationService taskApplicationService;

    private Task sampleTask;

    @BeforeEach
    void setUp() {
        sampleTask = Task.create(
            TaskTitle.of("샘플 작업"),
            TaskDescription.of("샘플 설명")
        );
    }

    @Test
    @DisplayName("작업 생성 시 DB에 저장하고 캐시에 저장하며 이벤트를 발행한다")
    void createTask() {
        // Given
        CreateTaskCommand command = new CreateTaskCommand("새 작업", "설명");
        when(taskPersistencePort.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        TaskId taskId = taskApplicationService.createTask(command);

        // Then
        assertThat(taskId).isNotNull();

        // DB 저장 검증
        verify(taskPersistencePort, times(1)).save(any(Task.class));

        // 캐시 저장 검증
        verify(taskCachePort, times(1)).put(any(Task.class));

        // 이벤트 발행 검증
        verify(eventPublisherPort, atLeastOnce()).publish(any());
    }

    @Test
    @DisplayName("작업 완료 시 도메인 로직을 실행하고 결과를 저장한다")
    void completeTask() {
        // Given
        TaskId taskId = sampleTask.getId();
        CompleteTaskCommand command = new CompleteTaskCommand(taskId.getValue());

        when(taskPersistencePort.findById(taskId)).thenReturn(Optional.of(sampleTask));
        when(taskPersistencePort.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        taskApplicationService.completeTask(command);

        // Then
        // 작업 조회 검증
        verify(taskPersistencePort, times(1)).findById(taskId);

        // 작업 저장 검증
        ArgumentCaptor<Task> taskCaptor = ArgumentCaptor.forClass(Task.class);
        verify(taskPersistencePort, times(1)).save(taskCaptor.capture());

        Task savedTask = taskCaptor.getValue();
        assertThat(savedTask.getStatus()).isEqualTo(TaskStatus.COMPLETED);
        assertThat(savedTask.getCompletedAt()).isNotNull();

        // 캐시 갱신 검증
        verify(taskCachePort, times(1)).put(any(Task.class));

        // 이벤트 발행 검증
        verify(eventPublisherPort, atLeastOnce()).publish(any());
    }

    @Test
    @DisplayName("존재하지 않는 작업을 완료하려고 하면 예외가 발생한다")
    void completeNonExistentTask() {
        // Given
        String nonExistentId = "non-existent-id";
        CompleteTaskCommand command = new CompleteTaskCommand(nonExistentId);

        when(taskPersistencePort.findById(any(TaskId.class))).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> taskApplicationService.completeTask(command))
            .isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    @DisplayName("작업 조회 시 캐시가 있으면 캐시에서 조회한다")
    void getTaskFromCache() {
        // Given
        TaskId taskId = sampleTask.getId();
        when(taskCachePort.get(taskId)).thenReturn(Optional.of(sampleTask));

        // When
        TaskResponse response = taskApplicationService.getTask(taskId.getValue());

        // Then
        assertThat(response.id()).isEqualTo(taskId.getValue());
        assertThat(response.title()).isEqualTo(sampleTask.getTitle().getValue());

        // 캐시 조회 검증
        verify(taskCachePort, times(1)).get(taskId);

        // DB는 조회하지 않음
        verify(taskPersistencePort, never()).findById(any());
    }

    @Test
    @DisplayName("작업 조회 시 캐시가 없으면 DB에서 조회하고 캐시에 저장한다")
    void getTaskFromDatabaseWhenCacheMiss() {
        // Given
        TaskId taskId = sampleTask.getId();
        when(taskCachePort.get(taskId)).thenReturn(Optional.empty());
        when(taskPersistencePort.findById(taskId)).thenReturn(Optional.of(sampleTask));

        // When
        TaskResponse response = taskApplicationService.getTask(taskId.getValue());

        // Then
        assertThat(response.id()).isEqualTo(taskId.getValue());

        // 캐시 조회 검증
        verify(taskCachePort, times(1)).get(taskId);

        // DB 조회 검증
        verify(taskPersistencePort, times(1)).findById(taskId);

        // 캐시 저장 검증
        verify(taskCachePort, times(1)).put(sampleTask);
    }

    @Test
    @DisplayName("존재하지 않는 작업을 조회하면 예외가 발생한다")
    void getTaskNotFound() {
        // Given
        String nonExistentId = "non-existent-id";
        when(taskCachePort.get(any(TaskId.class))).thenReturn(Optional.empty());
        when(taskPersistencePort.findById(any(TaskId.class))).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> taskApplicationService.getTask(nonExistentId))
            .isInstanceOf(TaskNotFoundException.class);
    }
}
