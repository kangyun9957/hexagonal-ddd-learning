package com.example.learning.interfaces.rest;

import com.example.learning.application.port.in.CompleteTaskUseCase;
import com.example.learning.application.port.in.CreateTaskUseCase;
import com.example.learning.application.port.in.GetTaskQuery;
import com.example.learning.application.port.in.response.TaskResponse;
import com.example.learning.application.service.TaskNotFoundException;
import com.example.learning.domain.task.TaskId;
import com.example.learning.domain.task.TaskStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * TaskControllerTest - REST API 통합 테스트
 *
 * Spring MVC 테스트를 통한 컨트롤러 계층 검증
 * - HTTP 요청/응답 검증
 * - JSON 직렬화/역직렬화 검증
 * - 예외 처리 검증
 */
@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CreateTaskUseCase createTaskUseCase;

    @MockBean
    private CompleteTaskUseCase completeTaskUseCase;

    @MockBean
    private GetTaskQuery getTaskQuery;

    @Test
    @DisplayName("POST /api/v1/tasks - 작업 생성 성공")
    void createTask() throws Exception {
        // Given
        Map<String, String> request = new HashMap<>();
        request.put("title", "새 작업");
        request.put("description", "작업 설명");

        TaskId taskId = TaskId.generate();
        when(createTaskUseCase.createTask(any())).thenReturn(taskId);

        // When & Then
        mockMvc.perform(post("/api/v1/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.taskId").value(taskId.getValue()))
            .andExpect(jsonPath("$.message").exists());

        verify(createTaskUseCase, times(1)).createTask(any());
    }

    @Test
    @DisplayName("POST /api/v1/tasks - 제목이 없으면 400 Bad Request")
    void createTaskWithoutTitle() throws Exception {
        // Given
        Map<String, String> request = new HashMap<>();
        request.put("description", "설명만 있음");

        // When & Then
        mockMvc.perform(post("/api/v1/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Validation Error"));

        verify(createTaskUseCase, never()).createTask(any());
    }

    @Test
    @DisplayName("GET /api/v1/tasks/{taskId} - 작업 조회 성공")
    void getTask() throws Exception {
        // Given
        String taskId = "task-123";
        TaskResponse response = new TaskResponse(
            taskId,
            "작업 제목",
            "작업 설명",
            TaskStatus.PENDING,
            LocalDateTime.now(),
            null
        );

        when(getTaskQuery.getTask(taskId)).thenReturn(response);

        // When & Then
        mockMvc.perform(get("/api/v1/tasks/{taskId}", taskId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(taskId))
            .andExpect(jsonPath("$.title").value("작업 제목"))
            .andExpect(jsonPath("$.status").value("PENDING"));

        verify(getTaskQuery, times(1)).getTask(taskId);
    }

    @Test
    @DisplayName("GET /api/v1/tasks/{taskId} - 존재하지 않는 작업 조회 시 404 Not Found")
    void getTaskNotFound() throws Exception {
        // Given
        String taskId = "non-existent";
        when(getTaskQuery.getTask(taskId))
            .thenThrow(new TaskNotFoundException(TaskId.of(taskId)));

        // When & Then
        mockMvc.perform(get("/api/v1/tasks/{taskId}", taskId))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Task Not Found"))
            .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    @DisplayName("POST /api/v1/tasks/{taskId}/complete - 작업 완료 성공")
    void completeTask() throws Exception {
        // Given
        String taskId = "task-123";
        doNothing().when(completeTaskUseCase).completeTask(any());

        // When & Then
        mockMvc.perform(post("/api/v1/tasks/{taskId}/complete", taskId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.taskId").value(taskId))
            .andExpect(jsonPath("$.message").exists());

        verify(completeTaskUseCase, times(1)).completeTask(any());
    }

    @Test
    @DisplayName("POST /api/v1/tasks/{taskId}/complete - 이미 완료된 작업은 400 Bad Request")
    void completeAlreadyCompletedTask() throws Exception {
        // Given
        String taskId = "task-123";
        doThrow(new IllegalStateException("Task is already completed"))
            .when(completeTaskUseCase).completeTask(any());

        // When & Then
        mockMvc.perform(post("/api/v1/tasks/{taskId}/complete", taskId))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Business Rule Violation"));
    }
}
